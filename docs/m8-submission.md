# M8 submission

## 1. Group

Ivelisse Garcia (ivelisseg5)

Ali Sohby (asohby04)

## 2. Tools

Claude, with the Fable 5.2 model and Opus 5.

## 3. The gap

Before: The engine did not remember where certain pieces had moved, in this case it'd be the king & rook specifically. Nor did the engine know if a pawn had jumped two squares or not at the start of its turn. I figured I should change Board, Move, King, Pawn, MoveGenerator, BoardFactory and add Fen & Perft (as well as Perft test cases).

After: Fen & Perft are new files, Board, Move, King, Pawn and MoveGenerator changed instead. BoardFactory did not change at all since Fen was added instead.

## 4. Requests

**Request: Can you walk me through these instructions and how to break down the problem little by little? What are some possible bugs that could arise when trying to implement these new rules and which functions do we add these rules to?**

`King`'s javadoc says castling "depends on history (has either piece moved before?) and on king safety," and `Pawn`'s says en passant "depends on the previous move rather than on the current board."

Both of those are half-true, and the half that's wrong is the one that makes this tractable.

### These aren't history. They're position.

Castling rights and the en-passant square *arise* from history, but they're *stored* as position. FEN proves it: `rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1` — field 3 is castling rights, field 4 is the en-passant square. You can hand someone a FEN with no move history at all and they can play castling and en passant correctly from it.

Which means `Board` has been an incomplete position this whole time. It stores the placement field and nothing else. `Game` picked up side-to-move. The other two got dropped.

Put them on `Board` and something good happens: **`pseudoLegalMoves(Board board, Position from)` doesn't change.** The King asks `board.castlingRights()`, the Pawn asks `board.enPassantTarget()`, and the signature that five other piece classes implement stays exactly as it is. `MoveGenerator` keeps asking each piece for its own moves without ever knowing what kind it's holding.

The alternative — `Game` holds them and `MoveGenerator` adds castling itself — puts a king-specific rule in the generator and breaks the one property the whole design rests on.

### The bug that will eat your castling rights

This is the one I'd build the test for first.

`MoveGenerator.legalMoves` applies and undoes *every candidate move* to check king safety. So asking for the legal moves does this:

1. Candidate `e1f1` — a king move
2. `board.apply` → white's king moved → clear both white castling rights
3. `isInCheck` → no
4. `board.undo` → …and if undo doesn't restore those rights, white can never castle again

Not "after you move the king." After you *ask what moves are available*. Which happens on every render in some views. Your castling rights would evaporate before anyone touched a piece.

> `Piece.attacks` works by generating the move list and checking whether the target is in it. Once `King.pseudoLegalMoves` emits `e1g1`, `king.attacks(board, e1, g1)` returns true — and a king on e1 does not attack g1. It can't capture there.
>
> That corrupts `isAttacked`, which corrupts `isInCheck`, which corrupts the entire filter.
>
> It's the same shape as the override already sitting in `Pawn`:
>
> > "the inherited version answers 'can this piece move to that square', and for a pawn that is the wrong question."
>
> Castling is a second move that isn't an attack. Two of six pieces now need that override, which honestly makes the base implementation look like the special case.
>
> One trap to avoid while you're in there: don't put the attacked-square checks inside `King.pseudoLegalMoves`. `isAttacked` asks pieces for their moves, so a King that asks `isAttacked` while generating recurses forever.
>
> ### Where the transit-square rule goes
>
> Three castling conditions, and the existing filter only covers one of them.
>
> | Condition | Who catches it |
> | --- | --- |
> | Rights intact, squares between empty | `King`, from the board |
> | Doesn't land on an attacked square | Existing filter, free |
> | Not currently in check | **Nobody yet** |
> | Doesn't cross an attacked square | **Nobody yet** |
>
> The last two need `isAttacked`, which lives in `engine` and can't be reached from `model`. So they go in `MoveGenerator`, and its own javadoc justifies it:
>
> > "This class exists because of a question no single piece can answer… you may not leave your own king attacked. That rule needs the whole board."
>
> "The king may not pass through an attacked square" is another one of those. Same class, same reason.
>
> ### A test is going to break, and it tells you how to configure FEN
>
> `MoveGeneratorTest.asksOnlyTheGivenColour` uses `4k2r/8/8/8/8/8/8/R3K3` and asserts 15 white moves and 14 black.
>
> Look at that position: white king e1 with a rook on a1 and b1/c1/d1 empty. Black king e8 with a rook on h8 and f8/g8 empty. Both sides can castle. If `fromFen` infers rights from where the pieces are sitting, white gets a 16th move and black a 15th, and that test goes red.
>
> So: **a FEN with no castling field means no castling rights.** Every existing test stays green, and castling tests have to spell out `KQkq`, which is more honest anyway.
>
> Two related things while you're there. Keep `Board.toString()` emitting placement only — `BoardTest.toStringIsFenPlacement` asserts exactly `"4k3/2p5/8/8/8/8/8/R3K3"`. And notice that `legalMovesLeaveTheBoardAsFound` compares `board.toString()` before and after, which now only proves the *pieces* came back. It would pass even with the rights-destruction bug above. That oracle needs to widen.
>
> Incidentally, the FEN that test uses is `r3k2r/8/8/3pP3/8/8/8/R3K2R` — both castling setups and a pawn on e5 facing one on d5.

## 5. The first red

Before any rule changed, the start position passed at all four depths. Kiwipete gave 46, 1,865 and 86,585. The published numbers are 48, 2,039 and 97,862. Position 3 passed at depths 1 and 2, then gave 2,810 and 43,087 against 2,812 and 43,238. Kiwipete being short by 2 at depth 1 is white's two castles.

## 6. A bug perft found

It found one before I changed any rule. The start position gave 8,506 at depth 3. It should be 8,902. I counted under each first move. Eight of the twenty were wrong, and all eight were pawn moves that open a line for a bishop: b2, d2, e2 and g2, one square or two. The cause was in Bishop.java. It called steppingMoves where Rook and Queen call slidingMoves, so my bishop could only move one square. Changing that one word fixed the count. None of my 83 tests had caught it.

## 7. Review

Board.java line 118. On en passant, this takes the captured pawn off the square beside the capturing pawn. I checked it by removing the line. Position 3 at depth 2 went from 191 to 193. (Kept)

Board.java lines 152 to 155. Undo puts the castling note and the remembered square back. I checked it by removing each line in turn. The count stopped with an illegal move error both times. (Kept)

Board.java line 169. A rook captured on its home square loses its castling right. I removed the line and all eleven counts still passed, so perft does not cover it. I added CastlingRightsTest, which fails without the line. (Kept & added a test)

MoveGenerator, the castling safety check. The king may not castle out of check or across an attacked square. Without it, Kiwipete at depth 2 gave 2,043 instead of 2,039. (Added)

Board.java line 152. If undo is called with nothing on the pile, it quietly does nothing. I made it stop with an error instead and every test still passed, so nothing relies on the quiet version. (Kept)

## 8. Comparison

Both runs keep the castling note and the remembered square on the board. They differ on undo. My first plan put the old values on every move. The other run keeps them on a pile on the board. I would rather maintain the pile, because a move stays small and simple. The downside: apply and undo have to be called in matching pairs, and nothing checks that they are.

## How long it takes

All eleven counts together take about 1.4 seconds.
