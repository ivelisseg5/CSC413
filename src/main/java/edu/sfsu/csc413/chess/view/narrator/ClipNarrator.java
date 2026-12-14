package edu.sfsu.csc413.chess.view.narrator;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.io.BufferedInputStream;
import java.io.InputStream;

/**
 * Speaks by playing a recording that was made ahead of time.
 *
 * <p>Each line's id is a file name. The line {@code check_white} plays
 * {@code src/main/resources/voice/check_white.wav}. If there is no file for a
 * line, this narrator stays quiet for that line and the game carries on. The
 * text still shows under the board.
 *
 * <p>The files must be WAV. Java can play WAV with nothing added to the
 * project; it cannot play MP3 on its own.
 *
 * <p>A new line cuts off the one before it, so the narrator never talks over
 * itself.
 */
public final class ClipNarrator implements Narrator {

    /** How long to let the last line finish when the game ends. */
    private static final long FINISH_WAIT_MILLIS = 8_000;

    private Clip current;

    @Override
    public synchronized void say(VoiceLine line) {
        stopCurrent();
        InputStream file = ClipNarrator.class.getResourceAsStream("/voice/" + line.id() + ".wav");
        if (file == null) {
            return;
        }
        try (AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(file))) {
            Clip clip = AudioSystem.getClip();
            clip.open(audio);
            clip.start();
            current = clip;
        } catch (Exception problem) {
            // No speakers, or a file Java cannot read. A silent narrator is
            // better than a crashed game.
            current = null;
        }
    }

    /** Lets the last line finish, so the winning line is not cut off as the program exits. */
    @Override
    public synchronized void close() {
        if (current == null) {
            return;
        }
        long remaining = (current.getMicrosecondLength() - current.getMicrosecondPosition()) / 1_000;
        try {
            Thread.sleep(Math.max(0, Math.min(remaining + 200, FINISH_WAIT_MILLIS)));
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        stopCurrent();
    }

    private void stopCurrent() {
        if (current != null) {
            current.stop();
            current.close();
            current = null;
        }
    }
}
