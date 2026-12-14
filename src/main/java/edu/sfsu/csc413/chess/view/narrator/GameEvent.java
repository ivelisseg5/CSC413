package edu.sfsu.csc413.chess.view.narrator;

/**
 * Something that just happened in the game that the narrator may comment on.
 *
 * <p>One player action produces at most one event: the most dramatic thing
 * that is true about it. A capture that also gives check is a CHECK, not both.
 * The order is decided in {@link EventDetector}.
 */
public enum GameEvent {
    /** The first move of the game was played. The music starts here. */
    GAME_START,
    /** An ordinary move: nothing taken, no check. */
    MOVE,
    /** The player typed something that is not a legal move. */
    ILLEGAL_MOVE,
    /** A piece other than a queen was taken. */
    CAPTURE,
    /** A queen was taken. */
    QUEEN_CAPTURED,
    /** The move put the other king in check. */
    CHECK,
    /** A pawn reached the last rank and became another piece. */
    PROMOTION,
    /** The king castled. */
    CASTLE,
    /** A pawn captured en passant. */
    EN_PASSANT,
    /** The last move was taken back. */
    UNDO,
    /** Checkmate, and white delivered it. */
    WHITE_WINS,
    /** Checkmate, and black delivered it. */
    BLACK_WINS,
    /** No legal moves and no check. A draw. */
    STALEMATE
}
