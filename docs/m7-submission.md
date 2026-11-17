Ivelisse Garcia </br>
CSC-413-01 </br>
11/09/2026 </br>

1. Groupmate: Ali Sobhy, github: asobhy04 </br>
</br>
2. I used Claude, Opus 5. Did not use coworking mode I just used the chat</br>
</br>
3. I generated 2 views I did one bordered and another pop-up window view titled NeonView.java. After compiling, to access the bordered view just type in "java -cp target/classes edu.sfsu.csc413.chess.Main bordered", the other one is "java -cp target/classes edu.sfsu.csc413.chess.Main neon"</br>
</br>
4. For each run I compiled the views first to see if there were any bugs, I did struggle a bit and got a few syntax errors but those were light fixes. I didn't use coworking mode with Claude I just used the chat</br>
</br>
5. The rule I added that mattered most was to render(game) prior to start(controller). This one is different from the session 17 notes version because my GameController.start() calls showMessage then render(game), then view.start(this). The windowed view gets rendered before the window loads in. The terminal view doesn't really need to get rendered. Swing view on the other hand builds the frame from the start, but if I tried that my controller would break. SwingView.java:85 and NeonView.java:128 both push the render onto the event thread and refresh() returns early while frame is still null in the NeonView on line 258. I added two "dont's" that weren't in the session 17 version, for example TextBoardRenderer and PieceGlyphs to the frozen list. The original names five classes, and an agent could read that as permission to edit the two it doesn't name. Breaking TextBoardRenderer would also break ConsoleView and EmojiView.</br>
</br>
6. Review Portion down below 

1-NeonView.java lines 333 and 341, legalTargets and isLegalDestination. Kept.

These are the two spots where the view could have cheated and worked out the rules itself. legalTargets takes game.legalMoves() and keeps the ones starting on the square I clicked. isLegalDestination asks whether any legal move runs from here to there. Neither one knows how a knight moves, or anything else about chess.

To check it I used the pinned knight test from section 4 of the session 17 notes. I set up a position where my knight was pinned to my king, clicked the knight, and nothing lit up. That is the right answer, and it happens because MoveGenerator already dropped those moves before the view ever saw the list. If the view had worked out the knight’s eight jumps on its own, like excerpt B in the notes, all eight would have lit up and two of them would have been illegal.

I kept it as written. A clean “kept” is worth pointing at here because of what happens later: when castling gets added to Game in a future milestone, this view will start highlighting castling without a single edit.

2-NeonView.java line 426, squareAt inside BoardPanel. Kept, after moving where it lives.

This is the only method that knows which way round the board is drawn. The mouse handler, the drawing loop, and the coordinate labels all go through it, so the Flip button is one boolean and none of those three can disagree with each other.

To check it I hit Flip, then clicked a piece near a corner and made sure the square that lit up was the one under my cursor rather than the one mirrored across the board. That mirroring is exactly the bug you get when the mouse handler and the drawing code use different orientations.

SwingView.java line 283 has the same method, but it is static and permanently set to White’s view. Flipping it would mean editing the mouse handler at line 319, the drawing loop at line 360, and both label lines at 409 and 413, and keeping all four consistent. That is the difference between a change I can make in one line and a change I would probably get wrong.

3-NeonView.java line 168, promotionChoice with a dialog. Kept.

A JOptionPane that asks which piece the pawn becomes. Section 5 of the session 17 notes is about this exact thing: run 2 in class refused to use a modal because its AGENTS.md said not to wait for input inside a click handler, which was the rule being read literally instead of as intended. A modal that asks one question keeps pumping events the whole time it is open. Waiting for the next move inside a click is the thing that actually freezes a window, and this view never does that.

To check it I walked a pawn to the eighth rank, picked Knight, and a knight appeared. I also closed the dialog with the X instead of choosing, and it falls back to a queen at line 176 rather than throwing. </br>
</br>
7. (this response also includes responses to 8 9 and 10 on the course website) BorderedView didn't have a "half-finished" move warning anywhere. Whereas SwingView and NeonView both had "private Position selected". For SwingView it was on line 77, for NeonView it was on line 114. BorderedView has no selection state at all because once a player types something it will continue that move unless the move is illegal. BorderedView doesn't ask if the moves are legal, whereas SwingView calls game.legalMoves() on lines 264 and 272. NeonView does the same on lines 334 and 342. BorderedView is very simple in comparison to SwingView and NeonView. Lastly, whenever there's a promotion, BorderedView requires a player to type in the letters (ex. which piece they want promoted and to what), whereas SwingView inherits the queen by default on line 232. NeonView overrides promotionCHoice with dialogue on 168, I thought it was very interesting seeing how each view handles promotions differently.</br>
</br>
8. (for question 11) BorderedView is the easiest by a long way. It's 130 lines, and changing how it looks means editing one string. It is also the one with the least to change. Between the two window views, NeonView is easier for two reasons. The colors were a lot more fun to work with personally. Whereas SwingView keeps six private static final Color fields at lines 55 through 60. NeonView has one Palette record at line 75 with a single instance at line 83, so every color is a named field in one place and the drawing code reads PALETTE.lightSquare() instead of LIGHT. Recoloring the whole board is one edit. I kept NeonView and BorderedView. To be fair to SwingView was good. It broke none of the rules, and its piece drawing, where the shape gets filled in one color and outlined in another so pieces read on both square colors.</br>
</br>
9. (for question 12) What I took from SwingView is how it draws a piece, at lines 425 through 462. Instead of picking a white glyph for white and a black glyph for black, it grabs one Unicode figure, pulls its outline out as a Shape, and then strokes that shape in one color and fills it in another. So the color of a piece comes from how it gets painted, not from which character was chosen. That is the fix for the problem in section 3 of the session 17 notes, where the wish run’s white pieces were hard to pick out on the light squares. I rewrote it for my own palette in NeonView.java, lines 536 through 580. The structure is the same. What changed is that the colors come out of the Palette record instead of being worked out inline, and I switched the outline on the blue pieces from near-white to near-black after actually looking at the board on a screen</br>
</br>
10. (for question 13) Had a few syntax errors here and there, but otherwise no harmful bugs. In NeonView on line 284 I set a debugger on squareCLicked() and at first I thought that selected would be null, piece would be the piece I clicked and ownPiece should be true. When going through the actual variables I saw for selected were e2, piece was null and ownPiece was false. I started off with the fools mate moves e2e4