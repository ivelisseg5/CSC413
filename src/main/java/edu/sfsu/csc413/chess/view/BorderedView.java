package edu.sfsu.csc413.chess.view;

import edu.sfsu.csc413.chess.engine.Game;
import edu.sfsu.csc413.chess.model.Color;
import edu.sfsu.csc413.chess.model.Move;
import edu.sfsu.csc413.chess.model.Piece;
import edu.sfsu.csc413.chess.model.Position;

import java.io.PrintStream;
import java.util.List;
import java.util.Scanner;

/**
 * A terminal board inside a ruled box, always drawn from the side to move.
 *
 * <p>Two things make this more than a new glyph set for {@link ConsoleView}.
 * It has its own layout — box-drawing characters, a rank label on every row
 * and a file legend under the bottom edge — rather than calling
 * {@link TextBoardRenderer}. And its perspective is not fixed at construction:
 * {@link #render} reads {@link Game#sideToMove()} on every call and flips the
 * board, so it turns around between turns the way a physical board does
 * when two people share one.
 *
 * <p>Flipping inverts <em>both</em> axes. Turning a board around moves rank 1
 * to the top and also moves the a-file to the right; flipping only the ranks
 * is the classic bug, and it shows up as the king and queen appearing to
 * swap places.
 *
 * <p>Like every view here, it decides nothing about chess. It reads
 * {@code board()}, {@code sideToMove()}, {@code status()} and
 * {@code history()} from {@link Game}, and hands what the player typed to
 * {@link PlayerAction#parse}. It never plays a move; the controller does
 * that.
 */
public class BorderedView implements BoardView {

    private static final String TOP    = "┌───┬───┬───┬───┬───┬───┬───┬───┐";
    private static final String MIDDLE = "├───┼───┼───┼───┼───┼───┼───┼───┤";
    private static final String BOTTOM = "└───┴───┴───┴───┴───┴───┴───┴───┘";

    /** Three spaces: the width of " 8 ", so the box lines up under the ranks. */
    private static final String INDENT = "   ";

    private final PrintStream out;
    private final Scanner in;

    /** A view reading from standard input. */
    public BorderedView() {
        this(System.out, new Scanner(System.in));
    }

    /** Injectable streams, so a test can drive the view without a terminal. */
    public BorderedView(PrintStream out, Scanner in) {
        this.out = out;
        this.in = in;
    }

    @Override
    public void render(Game game) {
        // The perspective is read fresh every time, not stored: this is the
        // one view whose orientation follows the game rather than a choice
        // made when it was built.
        boolean flipped = game.sideToMove() == Color.BLACK;

        out.println();
        out.println(INDENT + TOP);

        for (int row = 0; row < Position.BOARD_SIZE; row++) {
            // Row 0 is the top line of the display. Whoever is to move sees
            // their own back rank at the bottom, so the ranks run the other
            // way for black.
            int rank = flipped ? row : Position.BOARD_SIZE - 1 - row;

            StringBuilder line = new StringBuilder();
            line.append(' ').append(rank + 1).append(" │");

            for (int column = 0; column < Position.BOARD_SIZE; column++) {
                int file = flipped ? Position.BOARD_SIZE - 1 - column : column;
                Piece piece = game.board().pieceAt(new Position(file, rank));
                line.append(' ').append(PieceGlyphs.LETTERS.glyphFor(piece)).append(" │");
            }

            out.println(line);
            out.println(INDENT + (row < Position.BOARD_SIZE - 1 ? MIDDLE : BOTTOM));
        }

        out.println(fileLegend(flipped));
        out.println();
        out.println(" " + game.sideToMove() + " to move  |  " + game.status() + lastMove(game));
    }

    @Override
    public void showMessage(String message) {
        out.println(message);
    }

    /**
     * A terminal is happy to be asked what to do next, so this view lets the
     * controller drive. A window would instead show itself and return.
     */
    @Override
    public void start(GameController controller) {
        controller.runLoop();
    }

    @Override
    public PlayerAction nextAction(Game game) {
        out.print("Your move (e.g. e2e4, 'undo', 'moves', 'quit'): ");
        out.flush();
        // End of input (a piped file running out, or Ctrl-D) means the player
        // is done, so it is treated exactly like typing "quit".
        return PlayerAction.parse(in.hasNextLine() ? in.nextLine() : "quit");
    }

    /** The file letters, centred under their columns, in display order. */
    private String fileLegend(boolean flipped) {
        StringBuilder legend = new StringBuilder(INDENT);
        for (int column = 0; column < Position.BOARD_SIZE; column++) {
            int file = flipped ? Position.BOARD_SIZE - 1 - column : column;
            legend.append("  ").append((char) ('a' + file)).append(' ');
        }
        return legend.toString();
    }

    /** The last move played, or nothing at all on the opening position. */
    private String lastMove(Game game) {
        List<Move> history = game.history();
        if (history.isEmpty()) {
            return "";
        }
        return "  |  last " + history.get(history.size() - 1);
    }
}
