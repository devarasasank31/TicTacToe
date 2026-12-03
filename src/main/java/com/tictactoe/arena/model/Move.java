package com.tictactoe.arena.model;

import java.util.Objects;

/**
 * A single placed symbol on the board, recorded in chronological order.
 */
public final class Move {

    private final int row;
    private final int column;
    private final Player player;
    private final long timestamp;

    public Move(int row, int column, Player player) {
        this.row = row;
        this.column = column;
        this.player = Objects.requireNonNull(player, "player must not be null");
        this.timestamp = System.currentTimeMillis();
    }

    public int getRow() {
        return row;
    }

    public int getColumn() {
        return column;
    }

    public Player getPlayer() {
        return player;
    }

    public long getTimestamp() {
        return timestamp;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Move move)) {
            return false;
        }
        return row == move.row && column == move.column && player == move.player;
    }

    @Override
    public int hashCode() {
        return Objects.hash(row, column, player);
    }

    @Override
    public String toString() {
        return player + "(" + row + "," + column + ")";
    }
}
