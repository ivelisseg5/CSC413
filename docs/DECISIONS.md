# Decisions

My chess program works out the allowed moves by looking at the board. Two rules can't be worked out that way. Castling needs to know the king and rook never moved. En passant needs to know a pawn jumped two squares on the move just before. The board only shows where pieces are now, but it doesn't seem to remember what they did earlier.

## 1. Castling rights

**Context.** A king that never moved looks the same as one that moved and came back. So the program could not tell if castling was allowed in the first place.

**Options.** (a) Put a "has moved" mark on every king and rook. (b) Keep one short note on the board that lists the castles still allowed, like `KQkq` using FEN notation (which seemed to be the more likely option in my opinion, a lot more readable and a lot simpler)

**Decision.** `castlingRights` in the `Board` class, `model/Board.java` line 24. After every move the board crosses letters off (line 164). If a king moves, both of that side's letters go. If a rook leaves its corner, that corner's letter goes. If a rook is captured in its corner, that letter goes too (line 169). I chose the note because saved positions are written the same way, so loading one is just copying the letters in.

**How we'd know it's wrong.** The Kiwipete test position must give 48 moves. Before castling existed it gave 46. Two moves deep it must give 2,039. When the king was allowed to castle out of check it gave 2,043. The captured-rook rule is different: I removed line 169 and all eleven counts still passed, so the counts do not cover it. `CastlingRightsTest` did and it failed without that line.

## 2. En passant

**Context.** En passant is only allowed on the turn right after an enemy pawn jumps two squares. A pawn that just jumped looks the same as one that has been there all game.

**Options.** (a) Put a "just jumped" mark on every pawn, and clear it on all the others after every move. (b) Have the board remember one square, the one that was jumped over, or nothing (FEN notation allows us to basically reference the square that was just skipped).

**Decision.** One square on the board. It is `enPassantSquare` in the `Board` class, `model/Board.java` line 27. The board sets it when a pawn moves two squares and clears it on every other move (line 198). That is what makes the capture last one turn only. The `Pawn` class adds the capture when the square diagonally ahead is empty and is that remembered square (`model/Pawn.java` line 70).

**How we'd know it's wrong.** The third test position must give 2,812 three moves deep and 43,238 four moves deep. When the captured pawn was not taken off the board, the two-moves-deep count went from 191 to 193.

## 3. Castle and en passant as a Move, and undo

**Context.** A move was a simple record: this piece went from here to there, and maybe took the piece that was there. A castle moves two pieces. En passant takes a pawn that is not on the landing square. And undo now has to put back the two remembered facts as well as the pieces.

**Options.** (a) Save a copy of the whole board before each move and swap it back on undo. Simplest to get right, but slower, and undo already worked by reversing the move, so it meant rewriting undo completely. (b) Add slots to every move for the old castling note and the old square. (c) Keep the move small and let the board keep a pile of the old values.

**Decision.** (c). In `model/Move.java` a move got one new yes/no slot, `enPassant`. A castle is not stored at all. A king that moves two squares sideways can only be a castle (line 84), so the board moves the rook too. For en passant, `capturedSquare()` (line 45) says where the taken pawn really stood. In `model/Board.java`, `apply` puts the old note and square on a pile before changing anything (line 108), and `undo` puts the pieces back and takes them off the pile (line 152). `Game.undoLastMove` did not change. It already called the board's undo.

**How we'd know it's wrong.** When undo did not put the castling note back, the count stopped with an "illegal move" error on Kiwipete two moves deep. When it did not put the square back, the same happened three moves deep. `PerftTest.perftRestoresTheGame` also checks the pieces, the note, the square, the turn and the history are all unchanged after a count.
