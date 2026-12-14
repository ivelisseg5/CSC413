package edu.sfsu.csc413.chess.view.narrator;

/**
 * One thing the narrator says.
 *
 * @param id   a short name with no spaces, such as {@code check_white}. A
 *             narrator that plays recordings uses it as the file name.
 * @param text the words, shown under the board and spoken aloud.
 */
public record VoiceLine(String id, String text) {
}
