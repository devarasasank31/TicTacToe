package com.tictactoe.arena.repository;

import com.tictactoe.arena.entity.PlayerStatistics;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data repository for scoreboard rows (H2 file database).
 */
public interface PlayerStatisticsRepository extends JpaRepository<PlayerStatistics, String> {
}
