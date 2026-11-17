# Instructions for coding agents

This is a chess engine built with MVC. The model and the controller are
written by hand and are finished. Your job is views only.

## Do

- Add views as new classes in `src/main/java/edu/sfsu/csc413/chess/view/`
  or a new package under it.
- Implement the `BoardView` interface. Read it, `ConsoleView`, and
  `PlayerAction` before writing anything.
- Read the game only through `Game`: `board()`, `sideToMove()`,
  `legalMoves()`, `status()`, `history()`, `isGameOver()`,
  `findLegalMove(String)`.
- Send every player action to the controller as a `PlayerAction`:
  `controller.handle(new PlayerAction.Move("e2e4"))`.
- Add one `case` to `Main.chooseView` so the new view can be chosen from
  the command line.
- Expect `render(game)` to be called once before `start(controller)`.
  `GameController.start` greets, renders, then hands over. A view that
  builds a window must build it in its constructor, not in `start`, or
  that first render has nothing to draw on.

## The views that already exist

Two views were generated for M7. They are not equal, and an agent asked to
change "the view" should ask which one.

- `BorderedView` (`bordered`) is the settled one. A terminal board inside a
  ruled box, drawn from whichever side is to move. It drives through
  `controller.runLoop()`, so it answers `nextAction`. Treat it as finished:
  change it only when asked for that view by name.
- `NeonView` (`neon`) is the Swing window, and it is experimental. Pink and
  purple squares, red and blue pieces, a Flip button, a promotion dialog, and
  optional PNG artwork loaded from `/pieces/` on the classpath. Its colours,
  layout, and artwork are expected to keep changing. Every colour is one
  field of its `Palette` record — recolour there, never in the drawing code.
  It is event-driven: `start` builds the window and returns, and it does not
  answer `nextAction`.

Both are new files added in M7, so both may be changed. The rules below
still apply to each.

## Don't

- Don't change anything in `model/`, `engine/`, or `factory/`.
- Don't change `BoardView`, `PlayerAction`, `GameController`,
  `ConsoleView`, `EmojiView`, `TextBoardRenderer`, or `PieceGlyphs`.
  Add new files instead.
- Don't change the existing `case` branches in `Main`, or its default.
  Add one.
- Don't call `game.play`, `game.undoLastMove`, or anything that changes
  the game. Only the controller changes the game.
- Don't work out a chess rule in the view. Legal moves come from
  `game.legalMoves()`; check and checkmate come from `game.status()`.
- Don't compare `game.status()` against a string. Compare the enum
  itself: `game.status() == GameStatus.CHECK`. A misspelled string
  compiles and never matches.
- Don't wait for the next move inside the window: a window's `start`
  builds the window and returns; it never calls `controller.runLoop()`.
  A modal dialog that asks one question, such as a promotion piece, is
  fine.
- Don't add dependencies to `pom.xml`. Swing is part of the JDK.

## Check your work

- `./mvnw test` passes, with no test changed or deleted.
- `git diff --stat` lists only new files under `view/` and `Main.java`.
- `grep -rn "game.play\|undoLastMove" src/main/java/.../view/` finds
  nothing in the new files.
- Run it. Play to checkmate. The tests cover the model and the
  controller, not the window.

## Stop and ask

If you think a file under "Don't" has to change, stop and explain why
instead of changing it.