package edu.sfsu.csc413.chess.engine;

import edu.sfsu.csc413.chess.model.Move;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Counts every sequence of legal moves of a given length from a position.
 *
 * <p>The counts for well-known positions are published, so a wrong count
 * proves a bug in the move rules.
 *
 * <p>Each move is played through {@link Game#play} and taken back with
 * {@link Game#undoLastMove}, so the game ends exactly as it started.
 */
public final class Perft {

    private Perft() {
    }

    /** The number of legal move sequences exactly {@code depth} moves long. */
    public static long count(Game game, int depth) {
        if (depth < 0) {
            throw new IllegalArgumentException("Depth must not be negative: " + depth);
        }
        if (depth == 0) {
            return 1;
        }

        // A copy, because playing a move changes what legalMoves() returns.
        List<Move> moves = List.copyOf(game.legalMoves());
        if (depth == 1) {
            return moves.size();
        }

        long total = 0;
        for (Move move : moves) {
            game.play(move);
            total += count(game, depth - 1);
            game.undoLastMove();
        }
        return total;
    }

    /**
     * The count under each first move. When a total is wrong, this is how the
     * move hiding the bug is found: compare against a trusted engine and the
     * line that differs is where to look. Stockfish prints the same shape with
     * {@code position fen <FEN>} then {@code go perft <depth>}.
     *
     * <p>Sorted by notation, so two runs can be diffed line by line.
     */
    public static Map<String, Long> divide(Game game, int depth) {
        if (depth < 1) {
            throw new IllegalArgumentException("Divide needs a depth of at least 1: " + depth);
        }
        Map<String, Long> counts = new LinkedHashMap<>();
        for (Move move : game.legalMoves().stream()
                .sorted(Comparator.comparing(Move::toString)).toList()) {
            game.play(move);
            counts.put(move.toString(), count(game, depth - 1));
            game.undoLastMove();
        }
        return counts;
    }
}
