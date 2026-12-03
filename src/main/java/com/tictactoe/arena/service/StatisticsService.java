package com.tictactoe.arena.service;

import com.tictactoe.arena.dto.StatisticsResponse;
import com.tictactoe.arena.entity.PlayerStatistics;
import com.tictactoe.arena.model.Game;
import com.tictactoe.arena.model.GameMode;
import com.tictactoe.arena.model.GameStatus;
import com.tictactoe.arena.repository.PlayerStatisticsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Maintains the persistent scoreboard.
 *
 * <p>Every finished match is folded into its mode row and the overall row.
 * No numbers are ever fabricated — everything is derived from real results.</p>
 */
@Service
public class StatisticsService {

    private final PlayerStatisticsRepository repository;

    public StatisticsService(PlayerStatisticsRepository repository) {
        this.repository = repository;
    }

    /**
     * Records one finished match into the mode row and the overall row.
     */
    @Transactional
    public void record(Game game) {
        if (!game.getStatus().isTerminal()) {
            throw new IllegalArgumentException("Only finished matches can be recorded");
        }
        boolean xWon = game.getStatus() == GameStatus.X_WON;
        boolean draw = game.getStatus() == GameStatus.DRAW;

        save(game.getMode().name(), xWon, draw);
        save(PlayerStatistics.OVERALL, xWon, draw);
    }

    private void save(String scope, boolean xWon, boolean draw) {
        PlayerStatistics stats = repository.findById(scope)
                .orElseGet(() -> new PlayerStatistics(scope));
        stats.apply(xWon, draw);
        repository.save(stats);
    }

    @Transactional(readOnly = true)
    public StatisticsResponse getStatistics() {
        PlayerStatistics overall = findOrCreate(PlayerStatistics.OVERALL);
        PlayerStatistics pvp = findOrCreate(GameMode.PLAYER_VS_PLAYER.name());
        PlayerStatistics pvc = findOrCreate(GameMode.PLAYER_VS_COMPUTER.name());
        return StatisticsResponse.of(overall, pvp, pvc);
    }

    private PlayerStatistics findOrCreate(String scope) {
        return repository.findById(scope).orElseGet(() -> new PlayerStatistics(scope));
    }

    /** @return how many rows were removed. */
    @Transactional
    public long reset() {
        long rows = repository.count();
        repository.deleteAll();
        return rows;
    }
}
