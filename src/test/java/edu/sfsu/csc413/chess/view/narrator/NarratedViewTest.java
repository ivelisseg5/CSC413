package edu.sfsu.csc413.chess.view.narrator;

import edu.sfsu.csc413.chess.engine.Game;
import edu.sfsu.csc413.chess.view.BoardView;
import edu.sfsu.csc413.chess.view.GameController;
import edu.sfsu.csc413.chess.view.PlayerAction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plays scripted games through a {@link NarratedView} and checks which lines
 * the narrator was asked to say. No sound is involved: the narrator here only
 * writes down what it was given.
 */
class NarratedViewTest {

    /** A view that replays typed lines and shows nothing. */
    private static class ScriptedView implements BoardView {
        private final Deque<PlayerAction> script = new ArrayDeque<>();
        final List<String> messages = new ArrayList<>();

        ScriptedView(String... typed) {
            for (String line : typed) {
                script.add(PlayerAction.parse(line));
            }
        }

        @Override public void render(Game game) { }
        @Override public void showMessage(String message) { messages.add(message); }
        @Override public void start(GameController controller) { controller.runLoop(); }

        @Override
        public PlayerAction nextAction(Game game) {
            return script.isEmpty() ? new PlayerAction.Quit() : script.poll();
        }
    }

    /** A narrator that remembers the id of every line it was asked to say. */
    private static class RecordingNarrator implements Narrator {
        final List<String> said = new ArrayList<>();
        boolean closed;

        @Override public void say(VoiceLine line) { said.add(line.id()); }
        @Override public void close() { closed = true; }
    }

    private static RecordingNarrator play(String... typed) {
        RecordingNarrator narrator = new RecordingNarrator();
        NarratedView view = new NarratedView(new ScriptedView(typed), narrator);
        new GameController(new Game(), view).start();
        return narrator;
    }

    @Test
    @DisplayName("the first move gets the opening line, and checkmate names the winner")
    void foolsMate() {
        RecordingNarrator narrator = play("f2f3", "e7e5", "g2g4", "d8h4");
        assertEquals(List.of("game_start", "black_wins"), narrator.said);
        assertTrue(narrator.closed, "the narrator is told when the game ends");
    }

    @Test
    @DisplayName("a refused move and an undo each get a line")
    void illegalMoveAndUndo() {
        RecordingNarrator narrator = play("e2e4", "e7e6", "e4e6", "undo");
        assertEquals(List.of("game_start", "illegal_move_white", "undo"), narrator.said);
    }

    @Test
    @DisplayName("en passant, a capture and castling are told apart")
    void specialMoves() {
        RecordingNarrator narrator = play(
                "e2e4", "a7a6", "e4e5", "d7d5", "e5d6", "c7d6",
                "g1f3", "b8c6", "f1c4", "g8f6", "e1g1");
        // g1f3 is the fourth plain move of the game, so it is the one that gets a comment.
        assertEquals(List.of("game_start", "en_passant_white", "capture_black",
                "move_white", "castle_white"), narrator.said);
    }

    @Test
    @DisplayName("check and taking the queen each get their own line")
    void checkAndQueenCapture() {
        RecordingNarrator narrator = play("e2e4", "d7d5", "e4d5", "d8d5", "b1c3", "d5e5", "d1e2", "e5e2");
        assertEquals(List.of("game_start", "capture_white", "capture_black", "check_black",
                "queen_captured_black"), narrator.said);
    }

    @Test
    @DisplayName("the line is also shown as text under the board")
    void textIsShown() {
        ScriptedView inner = new ScriptedView("e2e4", "undo");
        new GameController(new Game(), new NarratedView(inner, new SilentNarrator())).start();
        assertTrue(inner.messages.contains("NARRATOR: Coward."), inner.messages.toString());
    }
}
