package com.tictactoe.arena.service;

import com.tictactoe.arena.dto.GameResponse;
import com.tictactoe.arena.dto.MoveRequest;
import com.tictactoe.arena.dto.StartGameRequest;
import com.tictactoe.arena.exception.GameNotFoundException;
import com.tictactoe.arena.model.Difficulty;
import com.tictactoe.arena.model.Game;
import com.tictactoe.arena.model.GameMode;
import com.tictactoe.arena.model.Player;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Owns the live match sessions and orchestrates gameplay.
 *
 * <p>Sessions are held in memory; finished matches are handed to the
 * persistence services (history + statistics) exactly once.</p>
 */
@Service
public class GameService {

    private final Map<String, Game> sessions = new ConcurrentHashMap<>();
    private final GameEngine engine;
    private final AiService aiService;

    public GameService(GameEngine engine, AiService aiService) {
        this.engine = engine;
        this.aiService = aiService;
    }

    /**
     * Creates a fresh match.
     *
     * <p>The human always plays {@code X} and moves first; in
     * player-versus-computer mode {@code O} is the Java AI.</p>
     */
    public GameResponse start(StartGameRequest request) {
        if (request.getMode() == GameMode.PLAYER_VS_COMPUTER
                && request.getDifficulty() == null) {
            throw new IllegalArgumentException(
                    "difficulty is required when playing against the computer");
        }

        String xName = defaultName(request.getPlayerXName(),
                request.getMode() == GameMode.PLAYER_VS_COMPUTER ? "You" : "Player X");
        String oName = defaultName(request.getPlayerOName(),
                request.getMode() == GameMode.PLAYER_VS_COMPUTER ? "Computer" : "Player O");

        Difficulty difficulty = request.getMode() == GameMode.PLAYER_VS_COMPUTER
                ? request.getDifficulty()
                : null;

        Game game = new Game(UUID.randomUUID().toString(), request.getMode(),
                difficulty, xName, oName);
        sessions.put(game.getId(), game);
        return GameResponse.from(game);
    }

    /**
     * Applies a human move to a live match.
     *
     * <p>The engine validates bounds, occupancy, turn order and game state
     * before anything is written. Returns the fresh authoritative snapshot.</p>
     */
    public GameResponse move(String id, MoveRequest request) {
        Game game = getGame(id);
        engine.applyMove(game, request.getRow(), request.getColumn(), request.getPlayer());
        answerComputerTurnIfNeeded(game);
        return GameResponse.from(game);
    }

    /**
     * In player-versus-computer mode the Java AI plays {@code O} and replies
     * immediately after the human's move while the match is still live.
     */
    private void answerComputerTurnIfNeeded(Game game) {
        if (game.getMode() != GameMode.PLAYER_VS_COMPUTER
                || game.getStatus().isTerminal()
                || game.getCurrentPlayer() != Player.O) {
            return;
        }
        int[] computerMove = aiService.chooseMove(game);
        engine.applyMove(game, computerMove[0], computerMove[1], Player.O);
    }

    /**
     * @throws GameNotFoundException when the id is unknown
     */
    public Game getGame(String id) {
        Game game = sessions.get(id);
        if (game == null) {
            throw new GameNotFoundException(id);
        }
        return game;
    }

    public GameResponse snapshot(String id) {
        return GameResponse.from(getGame(id));
    }

    public int activeSessionCount() {
        return sessions.size();
    }

    private static String defaultName(String value, String fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        return value.trim();
    }
}
