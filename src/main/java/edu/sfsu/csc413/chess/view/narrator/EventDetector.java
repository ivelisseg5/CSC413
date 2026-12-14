package edu.sfsu.csc413.chess.view.narrator;

import edu.sfsu.csc413.chess.engine.Game;
import edu.sfsu.csc413.chess.engine.GameStatus;
import edu.sfsu.csc413.chess.model.Color;
import edu.sfsu.csc413.chess.model.Move;
import edu.sfsu.csc413.chess.model.PieceType;
import edu.sfsu.csc413.chess.view.PlayerAction;

import java.util.List;
import java.util.Optional;

/**
 * Works out what just happened by comparing the game now with the game the
 * last time it looked.
 *
 * <p>It only reads the game. It never changes it, and it works out no chess
 * rules: check and checkmate come from {@code game.status()}, and what a move
 * did comes from the {@link Move} in {@code game.history()}.
 *
 * <p>The trick is the length of the history:
 * <ul>
 *   <li>longer than last time: a move was played;
 *   <li>shorter: a move was taken back;
 *   <li>the same, and the player had asked for a move: it was refused.
 * </ul>
 */
public final class EventDetector {

    private int movesSeen = 0;
    private boolean started = false;

    /**
     * @param game       the game as it is now
     * @param lastAction what the player last asked for, or null if nothing yet
     * @return the event to narrate, or empty if nothing worth a comment happened
     */
    public Optional<GameEvent> detect(Game game, PlayerAction lastAction) {
        List<Move> history = game.history();
        int movesNow = history.size();
        int before = movesSeen;
        movesSeen = movesNow;

        if (movesNow > before) {
            GameEvent event = classify(history.get(movesNow - 1), game.status());
            if (!started) {
                started = true;
                // The opening line replaces the comment on a plain first move.
                if (event == GameEvent.MOVE) {
                    return Optional.of(GameEvent.GAME_START);
                }
            }
            return Optional.of(event);
        }
        if (movesNow < before) {
            return Optional.of(GameEvent.UNDO);
        }
        if (lastAction instanceof PlayerAction.Move) {
            return Optional.of(GameEvent.ILLEGAL_MOVE);
        }
        return Optional.empty();
    }

    /** Picks the single most dramatic thing that is true about this move. */
    private static GameEvent classify(Move move, GameStatus status) {
        if (status == GameStatus.CHECKMATE) {
            return move.moved().color() == Color.WHITE ? GameEvent.WHITE_WINS : GameEvent.BLACK_WINS;
        }
        if (status == GameStatus.STALEMATE) {
            return GameEvent.STALEMATE;
        }
        if (move.isCapture() && move.captured().type() == PieceType.QUEEN) {
            return GameEvent.QUEEN_CAPTURED;
        }
        if (move.isPromotion()) {
            return GameEvent.PROMOTION;
        }
        if (status == GameStatus.CHECK) {
            return GameEvent.CHECK;
        }
        if (move.isCastle()) {
            return GameEvent.CASTLE;
        }
        if (move.enPassant()) {
            return GameEvent.EN_PASSANT;
        }
        if (move.isCapture()) {
            return GameEvent.CAPTURE;
        }
        return GameEvent.MOVE;
    }
}
