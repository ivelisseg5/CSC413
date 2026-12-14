package edu.sfsu.csc413.chess.view.narrator;

import edu.sfsu.csc413.chess.model.Color;

import java.util.Optional;

/**
 * The script: which words go with which event.
 *
 * <p>The narrator is on white's side. Every event has one line for when white
 * did it and one for when black did it, and white always comes off better.
 *
 * <p>This is the file to edit to change what the narrator says. Each line's id
 * is the event name plus the side, such as {@code check_white}. A recorded
 * clip for that line is a file with that name.
 */
public final class VoiceLines {

    /** A plain move gets a comment only once every this many plain moves. */
    private static final int QUIET_MOVE_GAP = 4;

    private int quietMoves = 0;

    /**
     * @param event what happened
     * @param actor the side that did it
     * @return the line to say, or empty to stay quiet
     */
    public Optional<VoiceLine> lineFor(GameEvent event, Color actor) {
        if (event == GameEvent.MOVE) {
            quietMoves++;
            // Without this the narrator talks on every single move.
            if (quietMoves % QUIET_MOVE_GAP != 0) {
                return Optional.empty();
            }
        }

        boolean white = actor == Color.WHITE;
        String text = switch (event) {
            case GAME_START -> "The match begins. White is the strongest. This should be quick.";
            case MOVE -> white
                    ? "White advances. Calm. Certain."
                    : "Black moves. It will not matter.";
            case ILLEGAL_MOVE -> white
                    ? "Not a legal move. White was only testing the rules."
                    : "Not a legal move. Black does not know how the pieces work.";
            case CAPTURE -> white
                    ? "White takes it. Clean. Effortless."
                    : "Black takes a piece. Enjoy it while it lasts.";
            case QUEEN_CAPTURED -> white
                    ? "The black queen is gone. Curse exorcised."
                    : "The white queen falls. This was not supposed to happen.";
            case CHECK -> white
                    ? "Check. The black king has nowhere to hide."
                    : "Check on white. A cheap trick.";
            case PROMOTION -> white
                    ? "A pawn awakens. White has a new piece."
                    : "Black promotes a pawn. How irritating.";
            case CASTLE -> white
                    ? "White castles. The king is safe. Wise."
                    : "Black hides its king. Fear is natural.";
            case EN_PASSANT -> white
                    ? "En passant. White knows the forbidden technique."
                    : "En passant. Black read the rulebook. Cute.";
            case UNDO -> "Coward.";
            case WHITE_WINS -> "Checkmate. White wins. Curse exorcised.";
            case BLACK_WINS -> "Checkmate. Black wins. Lobotomy Kaisen.";
            case STALEMATE -> "Stalemate. Nobody wins. How disappointing.";
        };

        return Optional.of(new VoiceLine(idFor(event, actor), text));
    }

    private static String idFor(GameEvent event, Color actor) {
        String name = event.name().toLowerCase();
        return switch (event) {
            // These sound the same whoever caused them.
            case GAME_START, UNDO, WHITE_WINS, BLACK_WINS, STALEMATE -> name;
            default -> name + "_" + actor.name().toLowerCase();
        };
    }
}
