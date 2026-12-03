package com.tictactoe.arena.dto;

import com.tictactoe.arena.model.Player;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Payload for {@code POST /api/game/{id}/move}.
 *
 * <p>The claimed player is always verified server-side against the
 * authoritative current player — the browser never decides the turn order.</p>
 */
public class MoveRequest {

    @NotNull(message = "row is required")
    @Min(value = 0, message = "row must be between 0 and 2")
    @Max(value = 2, message = "row must be between 0 and 2")
    private Integer row;

    @NotNull(message = "column is required")
    @Min(value = 0, message = "column must be between 0 and 2")
    @Max(value = 2, message = "column must be between 0 and 2")
    private Integer column;

    @NotNull(message = "player is required")
    private Player player;

    public MoveRequest() {
    }

    public MoveRequest(Integer row, Integer column, Player player) {
        this.row = row;
        this.column = column;
        this.player = player;
    }

    public Integer getRow() {
        return row;
    }

    public void setRow(Integer row) {
        this.row = row;
    }

    public Integer getColumn() {
        return column;
    }

    public void setColumn(Integer column) {
        this.column = column;
    }

    public Player getPlayer() {
        return player;
    }

    public void setPlayer(Player player) {
        this.player = player;
    }
}
