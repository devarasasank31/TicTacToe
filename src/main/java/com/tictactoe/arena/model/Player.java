package com.tictactoe.arena.model;

/**
 * The two symbols that can occupy a cell on the board.
 */
public enum Player {

    X,
    O;

    /**
     * @return the symbol of the opposing player.
     */
    public Player opponent() {
        return this == X ? O : X;
    }

    /**
     * @return the display glyph for this player ({@code "X"} / {@code "O"}).
     */
    public String glyph() {
        return name();
    }
}
