package com.tictactoe.arena.service;

import com.tictactoe.arena.dto.GameResponse;
import com.tictactoe.arena.dto.MoveRequest;
import com.tictactoe.arena.dto.StartGameRequest;
import com.tictactoe.arena.exception.GameNotFoundException;
import com.tictactoe.arena.exception.GameStateException;
import com.tictactoe.arena.model.Difficulty;
import com.tictactoe.arena.model.Game;
import com.tictactoe.arena.model.GameMode;
import com.tictactoe.arena.model.GameStatus;
import com.tictactoe.arena.model.Move;
import com.tictactoe.arena.model.Player;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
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
    private final HistoryService historyService;
    private final StatisticsService statisticsService;

    public GameService(GameEngine engine, AiService aiService,
                       HistoryService historyService, StatisticsService statisticsService) {
        this.engine = engine;
        this.aiService = aiService;
        this.historyService = historyService;
        this.statisticsService = statisticsService;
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
        synchronized (game) {
            engine.applyMove(game, request.getRow(), request.getColumn(), request.getPlayer());
            answerComputerTurnIfNeeded(game);
            recordIfFinished(game);
        }
        return GameResponse.from(game);
    }

    /** Persists a finished match exactly once (history + statistics). */
    private void recordIfFinished(Game game) {
        if (game.getStatus().isTerminal() && !game.isRecorded()) {
            historyService.record(game);
            statisticsService.record(game);
            game.setRecorded(true);
        }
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
     * Undoes the previous move.
     *
     * <p>Local games revert one move. In player-versus-computer mode the
     * human's move and the computer's reply are reverted together so the
     * human is always back to their own decision point. Undoing after the
     * match has finished is rejected — statistics for a finished match are
     * already final.</p>
     */
    public GameResponse undo(String id) {
        Game game = getGame(id);
        synchronized (game) {
            if (game.getStatus().isTerminal()) {
                throw new GameStateException(
                        "Cannot undo after the game has finished - start a new match instead");
            }
            if (game.getMoveHistory().isEmpty()) {
                throw new GameStateException("There are no moves to undo");
            }

            undoOneMove(game);

            // PvC: also revert the computer's reply so the player replays their turn.
            if (game.getMode() == GameMode.PLAYER_VS_COMPUTER
                    && !game.getMoveHistory().isEmpty()
                    && game.getCurrentPlayer() == Player.O) {
                undoOneMove(game);
            }
        }
        return GameResponse.from(game);
    }

    private void undoOneMove(Game game) {
        Move removed = game.removeLastMove();
        if (removed == null) {
            throw new GameStateException("There are no moves to undo");
        }
        game.setCurrentPlayer(removed.getPlayer());
        game.setStatus(GameStatus.IN_PROGRESS);
        game.setWinningLine(new ArrayList<>());
    }

    /**
     * Clears the board while keeping players, mode and difficulty.
     * A finished match has already been recorded to history/statistics.
     */
    public GameResponse restart(String id) {
        Game game = getGame(id);
        synchronized (game) {
            game.reset();
        }
        return GameResponse.from(game);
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
