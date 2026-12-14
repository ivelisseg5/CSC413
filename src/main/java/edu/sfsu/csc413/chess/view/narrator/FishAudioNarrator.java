package edu.sfsu.csc413.chess.view.narrator;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Speaks in the Fish Audio narrator voice.
 *
 * <p>The first time a line is needed, this asks Fish Audio to read it and
 * saves the sound as a WAV file in the {@code voice/} folder. Every time
 * after that it plays the saved file, so a line is only ever paid for once
 * and replays with no delay and no internet.
 *
 * <p>The API key is read from the {@code FISH_API_KEY} environment variable.
 * It is never written in the code, because this repository is public. With no
 * key, lines that are already saved still play and the rest stay silent.
 *
 * <p>All the slow work happens on a background thread, so {@code say} returns
 * straight away and the game never waits for the voice.
 */
public final class FishAudioNarrator implements Narrator {

    /** The voice to use: the id at the end of the voice's page address on fish.audio. */
    private static final String VOICE_ID = "179b5cc736974d96913c7849d0bb68c5";
    private static final URI ENDPOINT = URI.create("https://api.fish.audio/v1/tts");
    private static final Path SAVED_CLIPS = Path.of("voice");
    /** How long to let the last line finish when the game ends. */
    private static final long FINISH_WAIT_SECONDS = 12;

    private final String apiKey = System.getenv("FISH_API_KEY");
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final ExecutorService worker = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "narrator-voice");
        thread.setDaemon(true);
        return thread;
    });

    /** Goes up by one for every line. A line that is no longer the newest is not played. */
    private volatile int newest = 0;
    private Clip playing;

    @Override
    public void say(VoiceLine line) {
        int mine = ++newest;
        worker.submit(() -> {
            try {
                Path file = fileFor(line);
                if (!Files.exists(file)) {
                    download(line, file);
                }
                // If the game has moved on while this was downloading, stay quiet.
                if (mine == newest && Files.exists(file)) {
                    play(file);
                }
            } catch (Exception problem) {
                // No internet, a bad key, no speakers. The text is still on
                // screen, and a silent narrator is better than a crashed game.
            }
        });
    }

    /**
     * The file name includes a number made from the words, so editing a line
     * in {@link VoiceLines} makes a new recording and the old one is ignored.
     */
    private static Path fileFor(VoiceLine line) {
        String stamp = Integer.toHexString(line.text().hashCode());
        return SAVED_CLIPS.resolve(line.id() + "-" + stamp + ".wav");
    }

    private void download(VoiceLine line, Path file) throws Exception {
        if (apiKey == null || apiKey.isBlank()) {
            return;
        }
        String body = "{\"text\":\"" + escape(line.text()) + "\","
                + "\"reference_id\":\"" + VOICE_ID + "\","
                + "\"format\":\"wav\"}";
        HttpRequest request = HttpRequest.newBuilder(ENDPOINT)
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() != 200) {
            System.err.println("Narrator voice: Fish Audio answered " + response.statusCode()
                    + " for '" + line.id() + "'");
            return;
        }
        Files.createDirectories(SAVED_CLIPS);
        Files.write(file, response.body());
    }

    /** Makes the words safe to put inside the request. */
    private static String escape(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
    }

    private synchronized void play(Path file) throws Exception {
        stopPlaying();
        try (AudioInputStream audio = AudioSystem.getAudioInputStream(file.toFile())) {
            Clip clip = AudioSystem.getClip();
            clip.open(audio);
            clip.start();
            playing = clip;
        }
    }

    private synchronized void stopPlaying() {
        if (playing != null) {
            playing.stop();
            playing.close();
            playing = null;
        }
    }

    private synchronized long millisLeft() {
        if (playing == null) {
            return 0;
        }
        return (playing.getMicrosecondLength() - playing.getMicrosecondPosition()) / 1_000;
    }

    /** Lets the last line finish, so the winning line is not cut off as the program exits. */
    @Override
    public void close() {
        worker.shutdown();
        try {
            worker.awaitTermination(FINISH_WAIT_SECONDS, TimeUnit.SECONDS);
            Thread.sleep(Math.min(millisLeft() + 200, FINISH_WAIT_SECONDS * 1_000));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        stopPlaying();
    }
}
