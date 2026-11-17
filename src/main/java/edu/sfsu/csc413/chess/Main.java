package edu.sfsu.csc413.chess;

import edu.sfsu.csc413.chess.engine.Game;
import edu.sfsu.csc413.chess.view.BoardView;
import edu.sfsu.csc413.chess.view.BorderedView;
import edu.sfsu.csc413.chess.view.ConsoleView;
import edu.sfsu.csc413.chess.view.EmojiView;
import edu.sfsu.csc413.chess.view.GameController;
import edu.sfsu.csc413.chess.view.NeonView;

public final class Main {

    public static void main(String[] args) {

        // M7
        Game game = new Game();
        BoardView view = chooseView(args);

        new GameController(game, view).start();
    }

    /*
        The one place that names a concrete view. Declared as BoardView, the
        interface, so the controller never learns which it got -- that is the
        claim the architecture makes, and a new view costs one case here and
        one new file.
     */
    private static BoardView chooseView(String[] args) {
        String name = args.length > 0 ? args[0].toLowerCase() : "";

        return switch (name) {
            case "emoji" -> new EmojiView();
            case "bordered" -> new BorderedView();
            case "neon" -> new NeonView();
            default -> new ConsoleView();
        };
    }

    private Main() {
    }
}