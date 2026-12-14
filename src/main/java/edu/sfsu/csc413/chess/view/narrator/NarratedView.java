package edu.sfsu.csc413.chess.view.narrator;

import edu.sfsu.csc413.chess.engine.Game;
import edu.sfsu.csc413.chess.model.Color;
import edu.sfsu.csc413.chess.model.Move;
import edu.sfsu.csc413.chess.model.PieceType;
import edu.sfsu.csc413.chess.view.BoardView;
import edu.sfsu.csc413.chess.view.GameController;
import edu.sfsu.csc413.chess.view.PlayerAction;

import javax.swing.SwingUtilities;
import java.util.List;
import java.util.Optional;

/**
 * Adds a narrator to any other view, without changing that view.
 *
 * <p>This class is a wrapper. It holds a real view (the bordered board, for
 * now) and passes every call straight through to it. The controller thinks it
 * is talking to an ordinary view. On the way through, this class looks at what
 * just happened and, if it is worth a comment, shows the line under the board
 * and hands it to the {@link Narrator} to speak.
 *
 * <p>Nothing here changes the game. It only reads it.
 */
public final class NarratedView implements BoardView {

    private final BoardView inner;
    private final Narrator narrator;
    private final EventDetector detector = new EventDetector();
    private final VoiceLines lines = new VoiceLines();

    /** What the player last asked for. Remembered so a refused move can be spotted. */
    private PlayerAction lastAction;

    public NarratedView(BoardView inner, Narrator narrator) {
        this.inner = inner;
        this.narrator = narrator;
    }

    @Override
    public void render(Game game) {
        inner.render(game);

        Optional<GameEvent> event = detector.detect(game, lastAction);
        lastAction = null;
        if (event.isEmpty()) {
            return;
        }

        Optional<VoiceLine> line = lines.lineFor(event.get(), actorOf(event.get(), game));
        if (line.isPresent()) {
            inner.showMessage("NARRATOR: " + line.get().text());
            narrator.say(line.get());
        }
    }

    /** The side the line is about: whoever just moved, or whoever is being told off. */
    private static Color actorOf(GameEvent event, Game game) {
        if (event == GameEvent.ILLEGAL_MOVE || event == GameEvent.UNDO) {
            return game.sideToMove();
        }
        List<Move> history = game.history();
        return history.get(history.size() - 1).moved().color();
    }

    @Override
    public void showMessage(String message) {
        inner.showMessage(message);
    }

    @Override
    public void start(GameController controller) {
        inner.start(controller);
    }

    @Override
    public PlayerAction nextAction(Game game) {
        lastAction = inner.nextAction(game);
        return lastAction;
    }

    @Override
    public PieceType promotionChoice(Game game) {
        return inner.promotionChoice(game);
    }

    @Override
    public void close() {
        inner.close();
        // The narrator may take a few seconds to finish its last line. In a
        // window, close() runs on the thread that draws the window, and
        // waiting there would freeze it. So a window lets the line finish in
        // the background, while a terminal view simply waits.
        if (SwingUtilities.isEventDispatchThread()) {
            new Thread(narrator::close, "narrator-close").start();
        } else {
            narrator.close();
        }
    }
}
