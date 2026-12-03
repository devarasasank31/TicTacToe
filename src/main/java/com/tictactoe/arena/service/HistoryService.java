package com.tictactoe.arena.service;

import com.tictactoe.arena.dto.HistoryItemResponse;
import com.tictactoe.arena.entity.MatchHistory;
import com.tictactoe.arena.model.Game;
import com.tictactoe.arena.repository.MatchHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Persists finished matches and serves the history page.
 */
@Service
public class HistoryService {

    private final MatchHistoryRepository repository;

    public HistoryService(MatchHistoryRepository repository) {
        this.repository = repository;
    }

    /**
     * Records a terminal match. Safe to call only once per match —
     * {@code GameService} guards with the match's {@code recorded} flag.
     */
    @Transactional
    public MatchHistory record(Game game) {
        if (!game.getStatus().isTerminal()) {
            throw new IllegalArgumentException("Only finished matches can be recorded");
        }
        return repository.save(new MatchHistory(game, LocalDateTime.now()));
    }

    /** Newest first. */
    @Transactional(readOnly = true)
    public List<HistoryItemResponse> recent() {
        return repository.findByOrderByPlayedAtDesc().stream()
                .map(HistoryItemResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public long count() {
        return repository.count();
    }

    /** @return how many rows were removed. */
    @Transactional
    public long clear() {
        long rows = repository.count();
        repository.deleteAll();
        return rows;
    }
}
