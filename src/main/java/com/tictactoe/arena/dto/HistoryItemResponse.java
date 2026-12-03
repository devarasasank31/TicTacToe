package com.tictactoe.arena.dto;

import com.tictactoe.arena.entity.MatchHistory;
import com.tictactoe.arena.model.Difficulty;
import com.tictactoe.arena.model.GameMode;

import java.time.LocalDateTime;

/**
 * Read model for a single match history row.
 */
public class HistoryItemResponse {

    private String matchId;
    private GameMode gameMode;
    private String playerXName;
    private String playerOName;
    private String winnerName;
    private Difficulty difficulty;
    private String result;
    private int moveCount;
    private LocalDateTime playedAt;

    public static HistoryItemResponse from(MatchHistory history) {
        HistoryItemResponse item = new HistoryItemResponse();
        item.matchId = history.getMatchId();
        item.gameMode = history.getGameMode();
        item.playerXName = history.getPlayerXName();
        item.playerOName = history.getPlayerOName();
        item.winnerName = history.getWinnerName();
        item.difficulty = history.getDifficulty();
        item.result = history.getResult();
        item.moveCount = history.getMoveCount();
        item.playedAt = history.getPlayedAt();
        return item;
    }

    public String getMatchId() {
        return matchId;
    }

    public GameMode getGameMode() {
        return gameMode;
    }

    public String getPlayerXName() {
        return playerXName;
    }

    public String getPlayerOName() {
        return playerOName;
    }

    public String getWinnerName() {
        return winnerName;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public String getResult() {
        return result;
    }

    public int getMoveCount() {
        return moveCount;
    }

    public LocalDateTime getPlayedAt() {
        return playedAt;
    }
}
