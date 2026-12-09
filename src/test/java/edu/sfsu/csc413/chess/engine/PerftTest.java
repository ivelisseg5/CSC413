package edu.sfsu.csc413.chess.engine;

import edu.sfsu.csc413.chess.model.Color;
import edu.sfsu.csc413.chess.model.Position;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The oracle this project could not write for itself.
 *
 * <p>Every count below is published and agreed by every serious engine, so a
 * wrong one proves a bug without anybody having to reason about chess. That is
 * what makes it different from the rest of the suite: the other tests assert
 * what we believe the rules are, and this one asserts what they actually are.
 *
 * <p><strong>The start position is the characterization test.</strong> It
 * passes before any rule changes, because no game reaches a castle or an en
 * passant capture within four moves. If it ever goes red, the change broke
 * something that already worked.
 *
 * <p><strong>Kiwipete is the red test.</strong> It is full of castling, en
 * passant and pins, so it fails until those rules exist. Depth 4 is left out
 * deliberately: it is over four million sequences and belongs in a benchmark
 * rather than a suite you run after every edit.
 *
 * <p>Position 3 is the subtle one. Its en passant captures would expose the
 * black king to the rook on b4 along rank 4, so they are all illegal — which
 * means depths 1 and 2 pass <em>both</em> before en passant exists and after
 * it is implemented correctly. If either of them turns red while the deeper
 * counts go green, en passant is being generated without the king-safety
 * filter catching what it uncovers.
 */
class PerftTest {

    private static final String START =
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
    private static final String KIWIPETE =
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1";

    @ParameterizedTest(name = "{0} at depth {2} has {3} sequences")
    @CsvSource({
            "start,     'rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1',                1,      20",
            "start,     'rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1',                2,     400",
            "start,     'rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1',                3,    8902",
            "start,     'rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1',                4,  197281",
            "kiwipete,  'r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1',    1,      48",
            "kiwipete,  'r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1',    2,    2039",
            "kiwipete,  'r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1',    3,   97862",
            "position3, '8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1',                               1,      14",
            "position3, '8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1',                               2,     191",
            "position3, '8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1',                               3,    2812",
            "position3, '8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1',                               4,   43238",
    })
    @DisplayName("perft matches the published count")
    void perftMatchesPublishedCount(String name, String fen, int depth, long expected) {
        assertEquals(expected, Perft.count(Fen.load(fen), depth),
                () -> name + " at depth " + depth + "; divide with Perft.divide to find the move");
    }

    @Test
    @DisplayName("perft leaves the game exactly as it found it")
    void perftRestoresTheGame() {
        Game game = Fen.load(KIWIPETE);

        String placement = game.board().toString();
        String castlingRights = game.board().castlingRights();
        Position enPassantSquare = game.board().enPassantSquare();
        Color sideToMove = game.sideToMove();
        int history = game.history().size();

        Perft.count(game, 2);

        assertEquals(placement, game.board().toString(), "the pieces moved back");
        assertEquals(castlingRights, game.board().castlingRights(), "the castling rights came back");
        assertEquals(enPassantSquare, game.board().enPassantSquare(), "the en passant square came back");
        assertEquals(sideToMove, game.sideToMove(), "the turn came back");
        assertEquals(history, game.history().size(), "the history is untouched");
    }

    @Test
    @DisplayName("divide accounts for the whole count")
    void divideSumsToTheTotal() {
        Game game = Fen.load(START);

        long total = Perft.divide(game, 3).values().stream().mapToLong(Long::longValue).sum();

        assertEquals(Perft.count(game, 3), total);
    }
}
