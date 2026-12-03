package com.tictactoe.arena.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Aggregated scoreboard row.
 *
 * <p>The id is {@code OVERALL}, {@code PLAYER_VS_PLAYER} or
 * {@code PLAYER_VS_COMPUTER}. {@code xWins} counts wins for the X side —
 * the human in computer matches — and drives the streak counters.</p>
 */
@Entity
@Table(name = "player_statistics")
public class PlayerStatistics {

    public static final String OVERALL = "OVERALL";

    @Id
    @Column(name = "scope", nullable = false, length = 40)
    private String scope;

    @Column(name = "total_games", nullable = false)
    private long totalGames;

    @Column(name = "x_wins", nullable = false)
    private long xWins;

    @Column(name = "o_wins", nullable = false)
    private long oWins;

    @Column(name = "draws", nullable = false)
    private long draws;

    /** Consecutive X (human) wins. */
    @Column(name = "current_streak", nullable = false)
    private long currentStreak;

    @Column(name = "best_streak", nullable = false)
    private long bestStreak;

    protected PlayerStatistics() {
        // JPA
    }

    public PlayerStatistics(String scope) {
        this.scope = scope;
    }

    public String getScope() {
        return scope;
    }

    public long getTotalGames() {
        return totalGames;
    }

    public long getXWins() {
        return xWins;
    }

    public long getOWins() {
        return oWins;
    }

    public long getDraws() {
        return draws;
    }

    public long getCurrentStreak() {
        return currentStreak;
    }

    public long getBestStreak() {
        return bestStreak;
    }

    /**
     * Folds one finished result into this row.
     *
     * @param xWon  true when X won, false for O win or draw
     * @param draw  true when the match ended in a draw
     */
    public void apply(boolean xWon, boolean draw) {
        totalGames++;
        if (xWon) {
            xWins++;
            currentStreak++;
            bestStreak = Math.max(bestStreak, currentStreak);
        } else if (draw) {
            draws++;
            currentStreak = 0;
        } else {
            oWins++;
            currentStreak = 0;
        }
    }

    /** Percentage of games won by X (0-100, one decimal). */
    public double winPercentage() {
        if (totalGames == 0) {
            return 0.0;
        }
        return Math.round(xWins * 1000.0 / totalGames) / 10.0;
    }
}
