package com.tictactoe.arena.dto;

import com.tictactoe.arena.model.Difficulty;
import com.tictactoe.arena.model.GameMode;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Payload for {@code POST /api/game/start}.
 */
public class StartGameRequest {

    @NotNull(message = "game mode is required")
    private GameMode mode;

    /** Required when mode is {@code PLAYER_VS_COMPUTER}. */
    private Difficulty difficulty;

    @Size(max = 24, message = "player name must be 24 characters or fewer")
    private String playerXName;

    @Size(max = 24, message = "player name must be 24 characters or fewer")
    private String playerOName;

    public StartGameRequest() {
    }

    public StartGameRequest(GameMode mode, Difficulty difficulty,
                            String playerXName, String playerOName) {
        this.mode = mode;
        this.difficulty = difficulty;
        this.playerXName = playerXName;
        this.playerOName = playerOName;
    }

    public GameMode getMode() {
        return mode;
    }

    public void setMode(GameMode mode) {
        this.mode = mode;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty;
    }

    public String getPlayerXName() {
        return playerXName;
    }

    public void setPlayerXName(String playerXName) {
        this.playerXName = playerXName;
    }

    public String getPlayerOName() {
        return playerOName;
    }

    public void setPlayerOName(String playerOName) {
        this.playerOName = playerOName;
    }
}
