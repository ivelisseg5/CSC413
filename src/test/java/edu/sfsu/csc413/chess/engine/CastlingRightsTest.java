package edu.sfsu.csc413.chess.engine;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * One rule the eleven perft counts do not cover.
 *
 * <p>A castling right is lost for good when the rook is captured on its home
 * square. The perft positions never notice if that is missing, because the
 * king also checks that a rook is really standing in the corner. It only goes
 * wrong when a second rook later moves into the same corner, so this test
 * builds exactly that.
 */
class CastlingRightsTest {

    @Test
    @DisplayName("a rook captured at home takes its castling right with it")
    void capturedRookLosesTheRight() {
        // White: king e1, rook h1, rook h5. Black: king a8, knight g3.
        Game game = Fen.load("k7/8/8/7R/8/6n1/8/4K2R b K - 0 1");

        play(game, "g3h1");   // the knight takes the rook on its home square
        play(game, "h5h1");   // white's other rook takes back and lands on h1
        play(game, "a8a7");   // any black move, so it is white's turn

        assertEquals("-", game.board().castlingRights());
        assertTrue(game.findLegalMove("e1g1").isEmpty(),
                "the rook on h1 is not the one that started there");
    }

    private static void play(Game game, String notation) {
        game.play(game.findLegalMove(notation).orElseThrow());
    }
}
