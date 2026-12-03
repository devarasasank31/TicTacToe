package com.tictactoe.arena.service;

import com.tictactoe.arena.dto.StatisticsResponse;
import com.tictactoe.arena.entity.PlayerStatistics;
import com.tictactoe.arena.model.Difficulty;
import com.tictactoe.arena.model.Game;
import com.tictactoe.arena.model.GameMode;
import com.tictactoe.arena.model.GameStatus;
import com.tictactoe.arena.model.Player;
import com.tictactoe.arena.repository.PlayerStatisticsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Scoreboard calculation and persistence against a real H2 database.
 */
@DataJpaTest
class StatisticsServiceTest {

    @Autowired
    private PlayerStatisticsRepository repository;

    private StatisticsService service;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        service = new StatisticsService(repository);
    }

    private Game finished(GameMode mode, GameStatus status) {
        Game game = new Game("g-" + System.nanoTime(), mode,
                mode == GameMode.PLAYER_VS_COMPUTER ? Difficulty.MEDIUM : null, "P1", "P2");
        game.setStatus(status);
        return game;
    }

    @Test
    @DisplayName("wins, draws and losses are folded into the correct rows")
    void recordsResultsPerScope() {
        service.record(finished(GameMode.PLAYER_VS_COMPUTER, GameStatus.X_WON));   // human win
        service.record(finished(GameMode.PLAYER_VS_COMPUTER, GameStatus.O_WON));   // computer win
        service.record(finished(GameMode.PLAYER_VS_COMPUTER, GameStatus.DRAW));    // draw

        StatisticsResponse stats = service.getStatistics();

        assertEquals(3, stats.getOverall().getTotalGames());
        assertEquals(1, stats.getOverall().getPlayerWins());
        assertEquals(1, stats.getOverall().getOpponentWins());
        assertEquals(1, stats.getOverall().getDraws());

        assertEquals(3, stats.getByMode().get(GameMode.PLAYER_VS_COMPUTER).getTotalGames());
        assertEquals(0, stats.getByMode().get(GameMode.PLAYER_VS_PLAYER).getTotalGames());
    }

    @Test
    @DisplayName("win percentage is calculated from real results")
    void winPercentageCalculated() {
        service.record(finished(GameMode.PLAYER_VS_PLAYER, GameStatus.X_WON));
        service.record(finished(GameMode.PLAYER_VS_PLAYER, GameStatus.X_WON));
        service.record(finished(GameMode.PLAYER_VS_PLAYER, GameStatus.O_WON));

        StatisticsResponse stats = service.getStatistics();
        assertEquals(66.7, stats.getOverall().getWinPercentage(), 0.01);
        assertEquals(66.7,
                stats.getByMode().get(GameMode.PLAYER_VS_PLAYER).getWinPercentage(), 0.01);
    }

    @Test
    @DisplayName("winning streak tracks consecutive X wins and resets on loss")
    void streakTracking() {
        service.record(finished(GameMode.PLAYER_VS_COMPUTER, GameStatus.X_WON));
        service.record(finished(GameMode.PLAYER_VS_COMPUTER, GameStatus.X_WON));
        service.record(finished(GameMode.PLAYER_VS_COMPUTER, GameStatus.X_WON));
        assertEquals(3, service.getStatistics().getOverall().getCurrentStreak());
        assertEquals(3, service.getStatistics().getOverall().getBestStreak());

        service.record(finished(GameMode.PLAYER_VS_COMPUTER, GameStatus.O_WON));
        StatisticsResponse afterLoss = service.getStatistics();
        assertEquals(0, afterLoss.getOverall().getCurrentStreak(), "streak resets on loss");
        assertEquals(3, afterLoss.getOverall().getBestStreak(), "best streak preserved");

        service.record(finished(GameMode.PLAYER_VS_COMPUTER, GameStatus.X_WON));
        service.record(finished(GameMode.PLAYER_VS_COMPUTER, GameStatus.X_WON));
        StatisticsResponse rebuilt = service.getStatistics();
        assertEquals(2, rebuilt.getOverall().getCurrentStreak());
        assertEquals(3, rebuilt.getOverall().getBestStreak());
    }

    @Test
    @DisplayName("statistics survive across service instances (persisted state)")
    void persistedAcrossInstances() {
        service.record(finished(GameMode.PLAYER_VS_COMPUTER, GameStatus.X_WON));

        StatisticsService secondInstance = new StatisticsService(repository);
        assertEquals(1, secondInstance.getStatistics().getOverall().getTotalGames());
        assertEquals(1, secondInstance.getStatistics().getOverall().getPlayerWins());
    }

    @Test
    @DisplayName("reset wipes every scope")
    void resetClearsEverything() {
        service.record(finished(GameMode.PLAYER_VS_COMPUTER, GameStatus.X_WON));
        service.record(finished(GameMode.PLAYER_VS_PLAYER, GameStatus.O_WON));
        assertTrue(repository.count() >= 2);

        long rows = service.reset();
        assertTrue(rows >= 2);
        assertEquals(0, repository.count());
        assertEquals(0, service.getStatistics().getOverall().getTotalGames());
    }

    @Test
    @DisplayName("unfinished matches are rejected")
    void rejectsUnfinishedMatch() {
        Game inProgress = new Game("live", GameMode.PLAYER_VS_PLAYER, null, "A", "B");
        inProgress.place(0, 0, Player.X);
        assertThrows(IllegalArgumentException.class, () -> service.record(inProgress));
    }

    @Test
    @DisplayName("entity-level percentage math is correct")
    void entityWinPercentage() {
        PlayerStatistics stats = new PlayerStatistics("TEST");
        assertEquals(0.0, stats.winPercentage(), 0.001);
        stats.apply(true, false);
        stats.apply(false, false);
        assertEquals(50.0, stats.winPercentage(), 0.001);
    }
}
