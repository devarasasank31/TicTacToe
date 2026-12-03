package com.tictactoe.arena.dto;

import com.tictactoe.arena.model.Difficulty;
import com.tictactoe.arena.model.Game;
import com.tictactoe.arena.model.GameMode;
import com.tictactoe.arena.model.GameStatus;
import com.tictactoe.arena.model.Player;

import java.util.List;

/**
 * Authoritative snapshot of a match sent to the browser.
 * The board is serialised as a 3x3 matrix of {@code "" | "X" | "O"}.
 */
public class GameResponse {

    private String id;
    private GameMode mode;
    private Difficulty difficulty;
    private GameStatus status;
    private boolean finished;
    private Player currentPlayer;
    private String[][] board;
    private String playerXName;
    private String playerOName;
    private String winnerName;
    private int moveCount;
    private List<int[]> winningLine;

    public static GameResponse from(Game game) {
        GameResponse r = new GameResponse();
        r.id = game.getId();
        r.mode = game.getMode();
        r.difficulty = game.getDifficulty();
        r.status = game.getStatus();
        r.finished = game.getStatus().isTerminal();
        r.currentPlayer = game.getCurrentPlayer();

        Player[][] board = game.getBoard();
        r.board = new String[Game.SIZE][Game.SIZE];
        for (int row = 0; row < Game.SIZE; row++) {
            for (int col = 0; col < Game.SIZE; col++) {
                Player symbol = board[row][col];
                r.board[row][col] = symbol == null ? "" : symbol.glyph();
            }
        }

        r.playerXName = game.getPlayerXName();
        r.playerOName = game.getPlayerOName();
        r.winnerName = switch (game.getStatus()) {
            case X_WON -> game.getPlayerXName();
            case O_WON -> game.getPlayerOName();
            default -> null;
        };
        r.moveCount = game.moveCount();
        r.winningLine = game.getWinningLine().isEmpty() ? null : game.getWinningLine();
        return r;
    }

    public String getId() {
        return id;
    }

    public GameMode getMode() {
        return mode;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public GameStatus getStatus() {
        return status;
    }

    public boolean isFinished() {
        return finished;
    }

    public Player getCurrentPlayer() {
        return currentPlayer;
    }

    public String[][] getBoard() {
        return board;
    }

    public String getPlayerXName() {
        return playerXName;
    }

    public String getPlayerOName() {
        return playerOName;
    }

    public String getWinnerName() {
        return winnerName;
    }

    public int getMoveCount() {
        return moveCount;
    }

    public List<int[]> getWinningLine() {
        return winningLine;
    }
}
