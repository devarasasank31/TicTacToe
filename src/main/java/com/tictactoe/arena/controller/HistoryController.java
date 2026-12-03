package com.tictactoe.arena.controller;

import com.tictactoe.arena.dto.HistoryItemResponse;
import com.tictactoe.arena.service.HistoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Read / clear endpoints for persisted match history.
 */
@RestController
@RequestMapping("/api/history")
public class HistoryController {

    private final HistoryService historyService;

    public HistoryController(HistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    public Map<String, Object> history() {
        List<HistoryItemResponse> items = historyService.recent();
        return Map.of("total", items.size(), "items", items);
    }

    @DeleteMapping
    public ResponseEntity<Map<String, Object>> clear() {
        long deleted = historyService.clear();
        return ResponseEntity.ok(Map.of("deleted", deleted));
    }
}
