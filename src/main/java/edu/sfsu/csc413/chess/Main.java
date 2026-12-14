package edu.sfsu.csc413.chess;

import edu.sfsu.csc413.chess.engine.Game;
import edu.sfsu.csc413.chess.view.AnsiView;
import edu.sfsu.csc413.chess.view.BoardView;
import edu.sfsu.csc413.chess.view.BorderedView;
import edu.sfsu.csc413.chess.view.CinematicView;
import edu.sfsu.csc413.chess.view.ConsoleView;
import edu.sfsu.csc413.chess.view.EmojiView;
import edu.sfsu.csc413.chess.view.GameController;
import edu.sfsu.csc413.chess.view.NeonView;
import edu.sfsu.csc413.chess.view.SwingView;
import edu.sfsu.csc413.chess.view.narrator.FishAudioNarrator;
import edu.sfsu.csc413.chess.view.narrator.NarratedView;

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
            case "ansi" -> new AnsiView();
            case "swing" -> new SwingView();
            case "cinematic" -> new CinematicView(new SwingView());
            case "narrated" -> new NarratedView(new NeonView(), new FishAudioNarrator());
            case "narrated-swing" -> new NarratedView(new SwingView(), new FishAudioNarrator());
            case "console" -> new ConsoleView();
            default -> new BorderedView();
        };
    }

    private Main() {
    }
}