package com.tictactoe.arena.controller;

import com.tictactoe.arena.dto.StatisticsResponse;
import com.tictactoe.arena.service.StatisticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Scoreboard endpoints.
 */
@RestController
@RequestMapping("/api/statistics")
public class StatisticsController {

    private final StatisticsService statisticsService;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping
    public StatisticsResponse statistics() {
        return statisticsService.getStatistics();
    }

    /** Reset all counters (the frontend asks for confirmation first). */
    @DeleteMapping
    public ResponseEntity<Map<String, Object>> reset() {
        long deleted = statisticsService.reset();
        return ResponseEntity.ok(Map.of("reset", true, "rowsCleared", deleted));
    }
}
