package com.tictactoe.arena.entity;

import com.tictactoe.arena.model.Difficulty;
import com.tictactoe.arena.model.Game;
import com.tictactoe.arena.model.GameMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * One finished match, persisted for the history page.
 */
@Entity
@Table(name = "match_history")
public class MatchHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * One row per finished match. {@code match_id} intentionally has no
     * unique constraint: a restarted session keeps its match id, so a
     * rematch legitimately produces a second row with the same id.
     * The auto-generated {@code id} remains the primary key.
     */
    @Column(name = "match_id", nullable = false, updatable = false)
    private String matchId;

    @Enumerated(EnumType.STRING)
    @Column(name = "game_mode", nullable = false, updatable = false)
    private GameMode gameMode;

    @Column(name = "player_x_name", nullable = false, updatable = false)
    private String playerXName;

    @Column(name = "player_o_name", nullable = false, updatable = false)
    private String playerOName;

    /** Winning player's name, or {@code "Draw"} for a drawn match. */
    @Column(name = "winner_name", nullable = false, updatable = false)
    private String winnerName;

    /** Null for player versus player matches. */
    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty", updatable = false)
    private Difficulty difficulty;

    /**
     * VICTORY / DEFEAT / DRAW from the human's perspective in
     * player-versus-computer matches; X_WON / O_WON / DRAW otherwise.
     */
    @Column(name = "result", nullable = false, updatable = false)
    private String result;

    @Column(name = "move_count", nullable = false, updatable = false)
    private int moveCount;

    @Column(name = "played_at", nullable = false, updatable = false)
    private LocalDateTime playedAt;

    protected MatchHistory() {
        // JPA
    }

    public MatchHistory(Game game, LocalDateTime playedAt) {
        this.matchId = game.getId();
        this.gameMode = game.getMode();
        this.playerXName = game.getPlayerXName();
        this.playerOName = game.getPlayerOName();
        this.moveCount = game.moveCount();
        this.difficulty = game.getDifficulty();
        this.playedAt = playedAt;
        this.result = resolveResult(game);
        this.winnerName = switch (game.getStatus()) {
            case X_WON -> game.getPlayerXName();
            case O_WON -> game.getPlayerOName();
            default -> "Draw";
        };
    }

    private static String resolveResult(Game game) {
        return switch (game.getStatus()) {
            case DRAW -> "DRAW";
            case X_WON -> switch (game.getMode()) {
                case PLAYER_VS_COMPUTER -> "VICTORY";
                case PLAYER_VS_PLAYER -> "X_WON";
            };
            case O_WON -> switch (game.getMode()) {
                case PLAYER_VS_COMPUTER -> "DEFEAT";
                case PLAYER_VS_PLAYER -> "O_WON";
            };
            default -> "IN_PROGRESS";
        };
    }

    public Long getId() {
        return id;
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
