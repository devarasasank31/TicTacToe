package com.tictactoe.arena.service;

import com.tictactoe.arena.exception.GameStateException;
import com.tictactoe.arena.exception.InvalidMoveException;
import com.tictactoe.arena.model.Game;
import com.tictactoe.arena.model.GameStatus;
import com.tictactoe.arena.model.Player;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The single authority on TicTacToe rules.
 *
 * <p>Every move arriving from a client passes through {@link #validateMove}
 * before it can touch the board, and every result is derived here after the
 * placement. The browser is never trusted to declare a winner, a legal
 * target or the player whose turn it is.</p>
 */
@Component
public class GameEngine {

    private static final int SIZE = Game.SIZE;

    private static final int[][] HORIZONTAL = {{0, 0, 0, 1, 0, 2}, {1, 0, 1, 1, 1, 2}, {2, 0, 2, 1, 2, 2}};
    private static final int[][] VERTICAL = {{0, 0, 1, 0, 2, 0}, {0, 1, 1, 1, 2, 1}, {0, 2, 1, 2, 2, 2}};
    private static final int[][] DIAGONAL = {{0, 0, 1, 1, 2, 2}, {0, 2, 1, 1, 2, 0}};

    /**
     * Validates a move against the board and turn order without mutating state.
     *
     * @param game   current match
     * @param row    target row (0-2)
     * @param column target column (0-2)
     * @param player symbol the client claims to be playing
     * @throws InvalidMoveException when any rule is broken
     */
    public void validateMove(Game game, int row, int column, Player player) {
        if (game == null) {
            throw new GameStateException("Game is not available");
        }
        if (row < 0 || row >= SIZE || column < 0 || column >= SIZE) {
            throw new InvalidMoveException(
                    "Cell (" + row + "," + column + ") is outside the 3x3 board");
        }
        if (game.getStatus().isTerminal()) {
            throw new InvalidMoveException(
                    "The game is already finished (" + game.getStatus() + ") - restart to play again");
        }
        if (player == null) {
            throw new InvalidMoveException("A move must declare a player");
        }
        if (player != game.getCurrentPlayer()) {
            throw new InvalidMoveException(
                    "It is " + game.getCurrentPlayer() + "'s turn, not " + player + "'s");
        }
        if (game.isCellOccupied(row, column)) {
            throw new InvalidMoveException(
                    "Cell (" + row + "," + column + ") is already occupied by "
                            + game.symbolAt(row, column));
        }
    }

    /**
     * Validates, places the symbol and then evaluates the match result.
     */
    public void applyMove(Game game, int row, int column, Player player) {
        validateMove(game, row, column, player);
        game.place(row, column, player);
        evaluate(game);
    }

    /**
     * Derives the authoritative status after a placement:
     * win first, then draw, otherwise pass the turn to the opponent.
     */
    private void evaluate(Game game) {
        Player mover = game.getCurrentPlayer();
        List<int[]> line = findWinningLine(game.getBoard(), mover);
        if (line != null) {
            game.setWinningLine(line);
            game.setStatus(mover == Player.X ? GameStatus.X_WON : GameStatus.O_WON);
            return;
        }
        if (isBoardFull(game.getBoard())) {
            game.setStatus(GameStatus.DRAW);
            return;
        }
        game.setCurrentPlayer(mover.opponent());
    }

    /**
     * Finds a line of three for the given player.
     *
     * @return the three winning cells {@code {{r,c},{r,c},{r,c}}} or {@code null}
     */
    public List<int[]> findWinningLine(Player[][] board, Player player) {
        for (int[] line : allLines()) {
            if (board[line[0]][line[1]] == player
                    && board[line[2]][line[3]] == player
                    && board[line[4]][line[5]] == player) {
                List<int[]> cells = new ArrayList<>(3);
                cells.add(new int[]{line[0], line[1]});
                cells.add(new int[]{line[2], line[3]});
                cells.add(new int[]{line[4], line[5]});
                return cells;
            }
        }
        return null;
    }

    /**
     * @return {@code true} when any player has completed a line of three.
     */
    public boolean hasWinner(Player[][] board) {
        return findWinningLine(board, Player.X) != null
                || findWinningLine(board, Player.O) != null;
    }

    /**
     * @return {@code true} when all nine cells carry a symbol.
     */
    public boolean isBoardFull(Player[][] board) {
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (board[r][c] == null) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * @return {@code true} when the board is full and nobody won.
     */
    public boolean isDraw(Player[][] board) {
        return !hasWinner(board) && isBoardFull(board);
    }

    private static int[][] allLines() {
        int[][] lines = new int[HORIZONTAL.length + VERTICAL.length + DIAGONAL.length][6];
        int i = 0;
        for (int[] line : HORIZONTAL) {
            lines[i++] = line;
        }
        for (int[] line : VERTICAL) {
            lines[i++] = line;
        }
        for (int[] line : DIAGONAL) {
            lines[i++] = line;
        }
        return lines;
    }
}
