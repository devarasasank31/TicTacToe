package com.tictactoe.arena.repository;

import com.tictactoe.arena.entity.MatchHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Spring Data repository for finished matches (H2 file database).
 */
public interface MatchHistoryRepository extends JpaRepository<MatchHistory, Long> {

    List<MatchHistory> findByOrderByPlayedAtDesc();
}
