package com.tictactoe.arena.controller;

import com.tictactoe.arena.dto.GameResponse;
import com.tictactoe.arena.dto.MoveRequest;
import com.tictactoe.arena.dto.StartGameRequest;
import com.tictactoe.arena.service.GameService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for match lifecycle. Move / undo / restart endpoints are added
 * alongside their gameplay features.
 */
@RestController
@RequestMapping("/api/game")
public class GameController {

    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    /** Starts a new match. Returns 201 with the initial board. */
    @PostMapping("/start")
    public ResponseEntity<GameResponse> start(@Valid @RequestBody StartGameRequest request) {
        GameResponse response = gameService.start(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .header("Location", "/api/game/" + response.getId())
                .body(response);
    }

    /**
     * Submits a player's move. The server re-validates everything —
     * occupancy, bounds, turn order and whether the match is still live.
     */
    @PostMapping("/{id}/move")
    public GameResponse move(@PathVariable String id,
                             @Valid @RequestBody MoveRequest request) {
        return gameService.move(id, request);
    }

    /** Fetches the authoritative state of a match. */
    @GetMapping("/{id}")
    public GameResponse get(@PathVariable String id) {
        return gameService.snapshot(id);
    }

    /**
     * Undoes the previous move (the human's move plus the AI's reply in
     * player-versus-computer mode). 409 when nothing can be undone.
     */
    @PostMapping("/{id}/undo")
    public GameResponse undo(@PathVariable String id) {
        return gameService.undo(id);
    }

    /** Clears the board for a rematch with the same players and difficulty. */
    @PostMapping("/{id}/restart")
    public GameResponse restart(@PathVariable String id) {
        return gameService.restart(id);
    }
}
