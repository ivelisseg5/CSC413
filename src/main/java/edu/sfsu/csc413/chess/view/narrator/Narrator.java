package edu.sfsu.csc413.chess.view.narrator;

/**
 * Anything that can speak a line.
 *
 * <p>The rest of the program decides <em>what</em> to say and <em>when</em>.
 * A Narrator only decides <em>how</em>: stay silent, play a recording, or ask
 * a voice service to read it. That is why swapping the voice never touches the
 * game, the controller, or the view.
 *
 * <p>{@code say} must return straight away. The game should never wait for the
 * narrator to finish talking. If a new line arrives while an old one is still
 * playing, the narrator decides whether to cut the old one off.
 */
public interface Narrator {

    /** Speaks one line. Returns immediately. */
    void say(VoiceLine line);

    /** Called once when the game ends. Stop or finish any sound here. */
    default void close() {
    }
}
