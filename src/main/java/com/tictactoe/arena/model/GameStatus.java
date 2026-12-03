package com.tictactoe.arena.model;

/**
 * Lifecycle state of a single match.
 */
public enum GameStatus {

    /** The match is still playable. */
    IN_PROGRESS,

    /** Player {@code X} completed five-in-a-row style line of three. */
    X_WON,

    /** Player {@code O} completed a line of three. */
    O_WON,

    /** All nine cells are filled with no line of three. */
    DRAW;

    /**
     * @return {@code true} when no further moves may be accepted.
     */
    public boolean isTerminal() {
        return this == X_WON || this == O_WON || this == DRAW;
    }

    /**
     * @return the winning symbol, or {@code null} for a draw / ongoing game.
     */
    public Player winner() {
        return switch (this) {
            case X_WON -> Player.X;
            case O_WON -> Player.O;
            default -> null;
        };
    }
}
