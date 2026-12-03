package com.tictactoe.arena.controller;

import com.tictactoe.arena.dto.GameResponse;
import com.tictactoe.arena.dto.StartGameRequest;
import com.tictactoe.arena.exception.GameNotFoundException;
import com.tictactoe.arena.exception.GameStateException;
import com.tictactoe.arena.exception.GlobalExceptionHandler;
import com.tictactoe.arena.exception.InvalidMoveException;
import com.tictactoe.arena.model.Difficulty;
import com.tictactoe.arena.model.Game;
import com.tictactoe.arena.model.GameMode;
import com.tictactoe.arena.model.Player;
import com.tictactoe.arena.service.GameService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Controller contract: status codes, validation and error envelopes.
 */
@WebMvcTest(controllers = {GameController.class, HealthController.class})
@Import(GlobalExceptionHandler.class)
class GameControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private GameService gameService;

    private GameResponse sampleResponse() {
        return GameResponse.from(new Game("test-123", GameMode.PLAYER_VS_PLAYER,
                null, "Alice", "Bob"));
    }

    // --------------------------------------------------------------- health

    @Test
    @DisplayName("GET /api/health returns UP")
    void healthEndpoint() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    // ---------------------------------------------------------------- start

    @Test
    @DisplayName("POST /api/game/start returns 201 with the board")
    void startReturnsCreated() throws Exception {
        when(gameService.start(any())).thenReturn(sampleResponse());

        mvc.perform(post("/api/game/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"PLAYER_VS_PLAYER\",\"playerXName\":\"Alice\",\"playerOName\":\"Bob\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/game/test-123"))
                .andExpect(jsonPath("$.id").value("test-123"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.moveCount").value(0));
    }

    @Test
    @DisplayName("POST /api/game/start without mode returns 400 with field errors")
    void startMissingModeReturns400() throws Exception {
        mvc.perform(post("/api/game/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.mode").value("game mode is required"));
    }

    @Test
    @DisplayName("POST /api/game/start rejects an unknown mode value")
    void startUnknownModeReturns400() throws Exception {
        mvc.perform(post("/api/game/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"SOMETHING_ELSE\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("computer mode without difficulty returns 400 from the service")
    void startWithoutDifficultyReturns400() throws Exception {
        when(gameService.start(any())).thenThrow(
                new IllegalArgumentException("difficulty is required when playing against the computer"));

        mvc.perform(post("/api/game/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"PLAYER_VS_COMPUTER\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "difficulty is required when playing against the computer"));
    }

    // ------------------------------------------------------------------ get

    @Test
    @DisplayName("GET /api/game/{id} returns the snapshot")
    void getGameReturnsSnapshot() throws Exception {
        when(gameService.snapshot("test-123")).thenReturn(sampleResponse());

        mvc.perform(get("/api/game/test-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("test-123"))
                .andExpect(jsonPath("$.mode").value("PLAYER_VS_PLAYER"));
    }

    @Test
    @DisplayName("GET unknown game returns 404 with a consistent envelope")
    void getUnknownGameReturns404() throws Exception {
        when(gameService.snapshot("missing")).thenThrow(new GameNotFoundException("missing"));

        mvc.perform(get("/api/game/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("No game found with id 'missing'"));
    }

    // ----------------------------------------------------------------- move

    @Test
    @DisplayName("POST move with a valid body returns the updated snapshot")
    void moveReturnsUpdatedSnapshot() throws Exception {
        GameResponse response = sampleResponse();
        when(gameService.move(eq("test-123"), any())).thenReturn(response);

        mvc.perform(post("/api/game/test-123/move")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"row\":1,\"column\":1,\"player\":\"X\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("test-123"));
    }

    @Test
    @DisplayName("POST move with out-of-range coordinates returns 400")
    void moveOutOfRangeReturns400() throws Exception {
        mvc.perform(post("/api/game/test-123/move")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"row\":9,\"column\":0,\"player\":\"X\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.row").value("row must be between 0 and 2"));
    }

    @Test
    @DisplayName("POST move missing player returns 400")
    void moveMissingPlayerReturns400() throws Exception {
        mvc.perform(post("/api/game/test-123/move")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"row\":0,\"column\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.player").value("player is required"));
    }

    @Test
    @DisplayName("POST move with malformed JSON returns 400")
    void moveMalformedJsonReturns400() throws Exception {
        mvc.perform(post("/api/game/test-123/move")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed request body"));
    }

    @Test
    @DisplayName("rule violations return 409 with the engine's message")
    void ruleViolationReturns409() throws Exception {
        when(gameService.move(eq("test-123"), any()))
                .thenThrow(new InvalidMoveException("Cell (0,0) is already occupied by X"));

        mvc.perform(post("/api/game/test-123/move")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"row\":0,\"column\":0,\"player\":\"O\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Cell (0,0) is already occupied by X"));
    }

    // ------------------------------------------------------------ undo/restart

    @Test
    @DisplayName("POST undo returns the reverted snapshot")
    void undoReturnsSnapshot() throws Exception {
        when(gameService.undo("test-123")).thenReturn(sampleResponse());

        mvc.perform(post("/api/game/test-123/undo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("test-123"));
    }

    @Test
    @DisplayName("undo in an illegal state returns 409")
    void undoIllegalStateReturns409() throws Exception {
        when(gameService.undo("test-123"))
                .thenThrow(new GameStateException("There are no moves to undo"));

        mvc.perform(post("/api/game/test-123/undo"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("There are no moves to undo"));
    }

    @Test
    @DisplayName("POST restart returns a fresh board")
    void restartReturnsFreshBoard() throws Exception {
        when(gameService.restart("test-123")).thenReturn(sampleResponse());

        mvc.perform(post("/api/game/test-123/restart"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moveCount").value(0));
    }

    @Test
    @DisplayName("game modes and difficulties serialise as declared names")
    void enumsSerialisePredictably() throws Exception {
        when(gameService.start(any())).thenReturn(GameResponse.from(
                new Game("hc-1", GameMode.PLAYER_VS_COMPUTER, Difficulty.HARD, "You", "CPU")));

        mvc.perform(post("/api/game/start")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"PLAYER_VS_COMPUTER\",\"difficulty\":\"HARD\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mode").value("PLAYER_VS_COMPUTER"))
                .andExpect(jsonPath("$.difficulty").value("HARD"))
                .andExpect(jsonPath("$.board").isArray())
                .andExpect(jsonPath("$.board[0]").isArray());
    }

    @Test
    @DisplayName("X wins are reported with the winner name")
    void winnerNameExposed() throws Exception {
        Game finished = new Game("w-1", GameMode.PLAYER_VS_PLAYER, null, "Alice", "Bob");
        finished.place(0, 0, Player.X);
        finished.setStatus(com.tictactoe.arena.model.GameStatus.X_WON);
        when(gameService.snapshot("w-1")).thenReturn(GameResponse.from(finished));

        mvc.perform(get("/api/game/w-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finished").value(true))
                .andExpect(jsonPath("$.winnerName").value("Alice"))
                .andExpect(jsonPath("$.status").value("X_WON"));
    }
}
