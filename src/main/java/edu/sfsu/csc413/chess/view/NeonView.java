package edu.sfsu.csc413.chess.view;

import edu.sfsu.csc413.chess.engine.Game;
import edu.sfsu.csc413.chess.engine.GameStatus;
import edu.sfsu.csc413.chess.model.Move;
import edu.sfsu.csc413.chess.model.Piece;
import edu.sfsu.csc413.chess.model.PieceType;
import edu.sfsu.csc413.chess.model.Position;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A second window, in colour: pink light squares, dark purple dark squares,
 * red pieces for white and blue pieces for black.
 *
 * <p>It loads piece artwork from {@code /pieces/*.png} on the classpath when
 * any is there, and draws figures when none is. A button flips the board to
 * black's side, and a dialog offers the four promotion pieces rather than
 * always taking a queen.
 *
 * <p>Every colour is one field of {@link Palette}, so recolouring the board
 * is a one-line edit in {@link #PALETTE} rather than a search through the
 * drawing code.
 *
 * <p><strong>On legibility.</strong> Both sides are outlined in near-black,
 * which separates a piece from the pink squares and from the piece beside it.
 * On the dark purple squares that outline nearly disappears, so the fills
 * carry the work there: red and blue are far enough apart in hue to stay
 * apart. If either side ever looks muddy on the dark squares, brighten its
 * fill in {@link #PALETTE} rather than lightening its edge — a board where a
 * player has to squint to find their own pieces is a real defect, however
 * good the palette looks in a screenshot.
 *
 * <p>Like every view here it decides nothing about chess. Destinations come
 * from {@link Game#legalMoves()}, the result from {@link Game#status()}, and
 * every player action goes to {@link GameController#handle}. It never plays
 * or takes back a move itself.
 */
public class NeonView implements BoardView {

    /** Every colour the board uses, in one place. */
    record Palette(
            Color lightSquare, Color darkSquare,
            Color whiteFill, Color whiteEdge,
            Color blackFill, Color blackEdge,
            Color selected, Color target, Color lastMove, Color check,
            Color surround, Color label) {
    }

    static final Palette PALETTE = new Palette(
            new Color(0xF8, 0xC8, 0xDC),          // pink
            new Color(0x3B, 0x1E, 0x54),          // dark purple
            new Color(0xE2, 0x32, 0x3C),          // red: white's pieces
            new Color(0x24, 0x08, 0x12),          // near-black edge
            new Color(0x2E, 0x6D, 0xF0),          // blue: black's pieces
            new Color(0x0A, 0x12, 0x2A),          // near-black edge
            new Color(0xFF, 0xE1, 0x66, 190),     // selected square
            new Color(0x19, 0xC8, 0x8A, 170),     // legal destination
            new Color(0xFF, 0xB3, 0x4D, 110),     // the move just played
            new Color(0xFF, 0x2D, 0x55, 150),     // a king in check
            new Color(0x1A, 0x10, 0x24),          // around the board
            new Color(0xF0, 0xE6, 0xF6));         // file and rank labels

    private static final int SQUARE = 72;
    private static final int MARGIN = 24;

    /** Filled figures; the colour comes from how they are painted. */
    private static final String FIGURES = "♚♛♜♝♞♟";

    // ---- Swing state: touched only on the event thread --------------------

    private JFrame frame;
    private BoardPanel boardPanel;
    private JLabel statusLabel;
    private JLabel messageLabel;

    private GameController controller;
    /** The game as last handed to {@link #render}; null until then. */
    private Game game;
    /** The first square of a half-finished move, or null. */
    private Position selected;
    /** True once the game has ended: the window stays up, input stops. */
    private boolean finished;
    /** True to draw from black's side. Toggled by the Flip button. */
    private boolean flipped;
    /** The newest message, kept in case it arrives before the window exists. */
    private String lastMessage = " ";

    /** Piece artwork by key ("wQ", "bN"); a null value means "none on disk". */
    private final Map<String, Image> artwork = new HashMap<>();

    // ---- BoardView ---------------------------------------------------------

    @Override
    public void render(Game game) {
        // GameController.start renders once before calling start(), so this can
        // arrive on the main thread with no window yet. Everything is queued on
        // the event thread in order, so the window-building task sees it.
        onEventThread(() -> {
            this.game = game;
            refresh();
        });
    }

    @Override
    public void showMessage(String message) {
        onEventThread(() -> {
            lastMessage = message;
            if (messageLabel != null) {
                messageLabel.setText(message);
            }
        });
    }

    /** Builds the window and returns. It never waits for a move. */
    @Override
    public void start(GameController controller) {
        onEventThread(() -> {
            this.controller = controller;
            buildWindow();
            refresh();
        });
    }

    /**
     * Asks which piece a pawn becomes.
     *
     * <p>A modal dialog asking one question is the normal Swing way to do
     * this, and it is not the kind of waiting the event thread must avoid: it
     * keeps pumping events while it is up. Waiting for the <em>next move</em>
     * inside a click is the thing that freezes a window, and this view never
     * does that.
     */
    @Override
    public PieceType promotionChoice(Game game) {
        PieceType[] choices = { PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT };
        int picked = JOptionPane.showOptionDialog(frame,
                "Promote the pawn to:", "Promotion",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null,
                new String[] { "Queen", "Rook", "Bishop", "Knight" }, "Queen");

        // Closing the dialog returns CLOSED_OPTION; a queen is the sane default.
        return picked < 0 ? PieceType.QUEEN : choices[picked];
    }

    /** Called when the game ends or the player quits. */
    @Override
    public void close() {
        onEventThread(() -> {
            finished = true;
            selected = null;
            refresh();
        });
    }

    // ---- Building the window ------------------------------------------------

    private void buildWindow() {
        frame = new JFrame("Chess");

        // The window manager must not kill the game behind the controller's
        // back: closing is a Quit like any other, so the controller still
        // says goodbye and closes the view.
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                controller.handle(new PlayerAction.Quit());
                frame.dispose();
            }
        });

        boardPanel = new BoardPanel();

        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 17f));
        statusLabel.setForeground(PALETTE.label());

        messageLabel = new JLabel(lastMessage, SwingConstants.CENTER);
        messageLabel.setFont(messageLabel.getFont().deriveFont(14f));
        messageLabel.setForeground(PALETTE.label());

        JPanel top = new JPanel(new BorderLayout());
        top.setBackground(PALETTE.surround());
        top.setBorder(BorderFactory.createEmptyBorder(10, 12, 6, 12));
        top.add(statusLabel, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        buttons.setBackground(PALETTE.surround());
        buttons.add(button("Undo", () -> {
            selected = null;
            controller.handle(new PlayerAction.Undo());
        }));
        buttons.add(button("Flip", () -> {
            flipped = !flipped;
            refresh();
        }));
        buttons.add(button("Quit", () -> {
            controller.handle(new PlayerAction.Quit());
            frame.dispose();
        }));

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setBackground(PALETTE.surround());
        bottom.setBorder(BorderFactory.createEmptyBorder(6, 12, 12, 12));
        bottom.add(messageLabel, BorderLayout.CENTER);
        bottom.add(buttons, BorderLayout.SOUTH);

        frame.getContentPane().setBackground(PALETTE.surround());
        frame.add(top, BorderLayout.NORTH);
        frame.add(boardPanel, BorderLayout.CENTER);
        frame.add(bottom, BorderLayout.SOUTH);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(event -> action.run());
        return button;
    }

    /** Brings the labels and the board up to date with {@link #game}. */
    private void refresh() {
        if (frame == null || game == null) {
            return;   // render() before start(): drawn once the window exists
        }
        statusLabel.setText(statusText(game));
        boardPanel.repaint();
    }

    /** "White to move", "Black to move — check!", "Checkmate — White wins". */
    static String statusText(Game game) {
        String side = sideName(game);
        return switch (game.status()) {
            case IN_PROGRESS -> side + " to move";
            case CHECK -> side + " to move — check!";
            case CHECKMATE -> "Checkmate — " + opponentName(game) + " wins";
            case STALEMATE -> "Stalemate — the game is a draw";
        };
    }

    // ---- Clicks --------------------------------------------------------------

    /**
     * One click on one square. The first click picks up a piece of the side to
     * move; the second either names a legal destination, picks a different
     * piece, or is reported. Never loops, sleeps, or waits.
     */
    void squareClicked(Position square) {
        if (finished || controller == null) {
            return;
        }

        Game current = controller.game();
        Piece piece = current.board().pieceAt(square);
        boolean ownPiece = piece != null && piece.color() == current.sideToMove();

        if (selected == null) {
            if (ownPiece) {
                select(current, square);
            } else if (piece != null) {
                showMessage("It is " + sideName(current) + "'s turn.");
            }
            return;
        }

        if (square.equals(selected)) {
            selected = null;                      // click it again to put it down
            showMessage(" ");
        } else if (isLegalDestination(current, selected, square)) {
            String notation = selected.toString() + square;
            selected = null;
            // Four characters even for a promotion: the controller then asks
            // promotionChoice(), which opens the dialog above.
            controller.handle(new PlayerAction.Move(notation));
            return;                               // handle() already redrew
        } else if (ownPiece) {
            select(current, square);
        } else {
            showMessage("Not a legal move: '" + selected + square + "'.");
            selected = null;
        }
        refresh();
    }

    private void select(Game current, Position square) {
        if (legalTargets(current, square).isEmpty()) {
            selected = null;
            showMessage("That piece has no legal moves.");
        } else {
            selected = square;
            showMessage(" ");
        }
        refresh();
    }

    /** Every square the piece on {@code from} may legally reach. */
    private static List<Position> legalTargets(Game game, Position from) {
        return game.legalMoves().stream()
                .filter(move -> move.from().equals(from))
                .map(Move::to)
                .distinct()
                .toList();
    }

    private static boolean isLegalDestination(Game game, Position from, Position to) {
        return game.legalMoves().stream()
                .anyMatch(move -> move.from().equals(from) && move.to().equals(to));
    }

    // ---- Small helpers --------------------------------------------------------

    /*
        java.awt.Color took the name Color in this file, so the model's Color
        has to be written out in full. One helper keeps that in one line
        instead of scattering the full package name through the drawing code.
     */
    private static boolean isWhite(Piece piece) {
        return piece.color() == edu.sfsu.csc413.chess.model.Color.WHITE;
    }

    private static String sideName(Game game) {
        return game.sideToMove() == edu.sfsu.csc413.chess.model.Color.WHITE ? "White" : "Black";
    }

    private static String opponentName(Game game) {
        return game.sideToMove() == edu.sfsu.csc413.chess.model.Color.WHITE ? "Black" : "White";
    }

    private static void onEventThread(Runnable task) {
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
        } else {
            SwingUtilities.invokeLater(task);
        }
    }

    /**
     * Artwork for a piece, or null if none is installed.
     *
     * <p>Files live at {@code src/main/resources/pieces/} and are named by
     * colour and FEN letter: {@code wK.png}, {@code bQ.png}, and so on.
     * Maven copies that directory onto the classpath with no change to
     * {@code pom.xml}. A null is cached like any other answer, so a missing
     * file is looked for once rather than on every repaint.
     */
    private Image artworkFor(Piece piece) {
        String key = (isWhite(piece) ? "w" : "b") + piece.type().symbol();
        if (!artwork.containsKey(key)) {
            artwork.put(key, loadArtwork(key));
        }
        return artwork.get(key);
    }

    private Image loadArtwork(String key) {
        try (InputStream stream = NeonView.class.getResourceAsStream("/pieces/" + key + ".png")) {
            return stream == null ? null : ImageIO.read(stream);
        } catch (IOException unreadable) {
            return null;   // a broken file is the same as no file: draw instead
        }
    }

    // ---- Drawing ---------------------------------------------------------------

    /** The 8×8 board: draws from {@link #game}, and turns clicks into squares. */
    private final class BoardPanel extends JPanel {

        BoardPanel() {
            int side = SQUARE * Position.BOARD_SIZE + 2 * MARGIN;
            setPreferredSize(new Dimension(side, side));
            setBackground(PALETTE.surround());
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent event) {
                    int size = squareSize();
                    int column = Math.floorDiv(event.getX() - originX(size), size);
                    int row = Math.floorDiv(event.getY() - originY(size), size);
                    if (column >= 0 && column < Position.BOARD_SIZE
                            && row >= 0 && row < Position.BOARD_SIZE) {
                        squareClicked(squareAt(column, row));
                    }
                }
            });
        }

        /*
            The one place that knows which way round the board is. The mouse
            handler and the labels both come through here, so flipping is a
            single change rather than three that have to agree.
         */
        private Position squareAt(int column, int row) {
            int file = flipped ? Position.BOARD_SIZE - 1 - column : column;
            int rank = flipped ? row : Position.BOARD_SIZE - 1 - row;
            return new Position(file, rank);
        }

        private int squareSize() {
            int available = Math.min(getWidth(), getHeight()) - 2 * MARGIN;
            return Math.max(8, available / Position.BOARD_SIZE);
        }

        private int originX(int size) {
            return (getWidth() - size * Position.BOARD_SIZE) / 2;
        }

        private int originY(int size) {
            return (getHeight() - size * Position.BOARD_SIZE) / 2;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (game == null) {
                return;
            }

            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int size = squareSize();
            int x0 = originX(size);
            int y0 = originY(size);

            List<Move> history = game.history();
            Move last = history.isEmpty() ? null : history.get(history.size() - 1);
            GameStatus status = game.status();
            List<Position> targets = selected == null ? List.of() : legalTargets(game, selected);

            for (int row = 0; row < Position.BOARD_SIZE; row++) {
                for (int column = 0; column < Position.BOARD_SIZE; column++) {
                    Position square = squareAt(column, row);
                    int x = x0 + column * size;
                    int y = y0 + row * size;

                    // a1 is dark, so a square is light when file + rank is odd.
                    boolean light = (square.file() + square.rank()) % 2 == 1;
                    g.setColor(light ? PALETTE.lightSquare() : PALETTE.darkSquare());
                    g.fillRect(x, y, size, size);

                    if (last != null && (square.equals(last.from()) || square.equals(last.to()))) {
                        g.setColor(PALETTE.lastMove());
                        g.fillRect(x, y, size, size);
                    }
                    if (square.equals(selected)) {
                        g.setColor(PALETTE.selected());
                        g.fillRect(x, y, size, size);
                    }

                    Piece piece = game.board().pieceAt(square);
                    boolean kingInTrouble = piece != null
                            && piece.type() == PieceType.KING
                            && piece.color() == game.sideToMove()
                            && (status == GameStatus.CHECK || status == GameStatus.CHECKMATE);
                    if (kingInTrouble) {
                        g.setColor(PALETTE.check());
                        g.fillOval(x + 2, y + 2, size - 4, size - 4);
                    }
                    if (piece != null) {
                        drawPiece(g, piece, x, y, size);
                    }

                    if (targets.contains(square)) {
                        g.setColor(PALETTE.target());
                        if (piece == null) {
                            int dot = size / 4;
                            g.fillOval(x + (size - dot) / 2, y + (size - dot) / 2, dot, dot);
                        } else {
                            g.setStroke(new BasicStroke(Math.max(3f, size / 14f)));
                            g.drawOval(x + 3, y + 3, size - 6, size - 6);
                        }
                    }
                }
            }

            drawLabels(g, x0, y0, size);
            g.dispose();
        }

        /** File letters under the board and rank numbers beside it. */
        private void drawLabels(Graphics2D g, int x0, int y0, int size) {
            g.setColor(PALETTE.label());
            g.setFont(getFont().deriveFont(Font.BOLD, 13f));
            FontMetrics metrics = g.getFontMetrics();

            for (int i = 0; i < Position.BOARD_SIZE; i++) {
                String file = String.valueOf((char) ('a' + squareAt(i, 0).file()));
                int fx = x0 + i * size + (size - metrics.stringWidth(file)) / 2;
                g.drawString(file, fx, y0 + size * Position.BOARD_SIZE + metrics.getAscent() + 4);

                String rank = String.valueOf(squareAt(0, i).rank() + 1);
                int ry = y0 + i * size + (size + metrics.getAscent()) / 2 - 2;
                g.drawString(rank, x0 - metrics.stringWidth(rank) - 7, ry);
            }
        }

        /**
         * Draws one piece: the installed artwork if there is any, otherwise a
         * filled figure with a contrasting outline so it reads on pink and on
         * purple alike.
         */
        private void drawPiece(Graphics2D g, Piece piece, int x, int y, int size) {
            Image art = artworkFor(piece);
            if (art != null) {
                int inset = size / 12;
                g.drawImage(art, x + inset, y + inset, size - 2 * inset, size - 2 * inset, this);
                return;
            }

            Color fill = isWhite(piece) ? PALETTE.whiteFill() : PALETTE.blackFill();
            Color edge = isWhite(piece) ? PALETTE.whiteEdge() : PALETTE.blackEdge();
            float stroke = Math.max(1.5f, size / 26f);

            Font font = new Font(Font.SERIF, Font.PLAIN, Math.round(size * 0.78f));
            String glyph = String.valueOf(FIGURES.charAt(figureIndex(piece.type())));
            Shape shape;

            if (font.canDisplayUpTo(glyph) == -1) {
                shape = font.createGlyphVector(g.getFontRenderContext(), glyph).getOutline();
            } else {
                // No installed font has the chess figures: a lettered disc.
                int pad = size / 8;
                g.setColor(fill);
                g.fillOval(x + pad, y + pad, size - 2 * pad, size - 2 * pad);
                g.setColor(edge);
                g.setStroke(new BasicStroke(stroke));
                g.drawOval(x + pad, y + pad, size - 2 * pad, size - 2 * pad);
                shape = getFont().deriveFont(Font.BOLD, size * 0.4f)
                        .createGlyphVector(g.getFontRenderContext(),
                                String.valueOf(piece.type().symbol()))
                        .getOutline();
                fill = edge;   // the letter in the edge colour, on the disc
            }

            Rectangle2D bounds = shape.getBounds2D();
            Shape placed = AffineTransform.getTranslateInstance(
                            x + (size - bounds.getWidth()) / 2 - bounds.getX(),
                            y + (size - bounds.getHeight()) / 2 - bounds.getY())
                    .createTransformedShape(shape);

            g.setStroke(new BasicStroke(stroke * 2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(edge);
            g.draw(placed);
            g.setColor(fill);
            g.fill(placed);
        }

        private int figureIndex(PieceType type) {
            return switch (type) {
                case KING -> 0;
                case QUEEN -> 1;
                case ROOK -> 2;
                case BISHOP -> 3;
                case KNIGHT -> 4;
                case PAWN -> 5;
            };
        }
    }
}