package com.tictactoe.arena.dto;

import com.tictactoe.arena.entity.PlayerStatistics;

/**
 * Scoreboard numbers for one scope (overall or a single game mode).
 */
public class StatisticsRowResponse {

    private long totalGames;
    private long playerWins;
    private long opponentWins;
    private long draws;
    private double winPercentage;
    private long currentStreak;
    private long bestStreak;

    public static StatisticsRowResponse from(PlayerStatistics stats) {
        StatisticsRowResponse row = new StatisticsRowResponse();
        row.totalGames = stats.getTotalGames();
        row.playerWins = stats.getXWins();
        row.opponentWins = stats.getOWins();
        row.draws = stats.getDraws();
        row.winPercentage = stats.winPercentage();
        row.currentStreak = stats.getCurrentStreak();
        row.bestStreak = stats.getBestStreak();
        return row;
    }

    public long getTotalGames() {
        return totalGames;
    }

    public long getPlayerWins() {
        return playerWins;
    }

    public long getOpponentWins() {
        return opponentWins;
    }

    public long getDraws() {
        return draws;
    }

    public double getWinPercentage() {
        return winPercentage;
    }

    public long getCurrentStreak() {
        return currentStreak;
    }

    public long getBestStreak() {
        return bestStreak;
    }
}
