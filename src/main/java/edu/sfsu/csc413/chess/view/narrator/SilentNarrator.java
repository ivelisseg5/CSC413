package edu.sfsu.csc413.chess.view.narrator;

/**
 * A narrator with no voice. The line still appears as text under the board,
 * because {@link NarratedView} shows it; this class just makes no sound.
 *
 * <p>Useful for tests, and for playing somewhere quiet.
 */
public final class SilentNarrator implements Narrator {

    @Override
    public void say(VoiceLine line) {
        // Nothing to do. The text is already on screen.
    }
}
