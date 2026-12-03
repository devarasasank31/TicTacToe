package com.tictactoe.arena.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Aggregate root for a single TicTacToe match.
 *
 * <p>Holds the board, turn order, move history and result state.
 * All rule enforcement lives in {@code GameEngine}; this class only
 * stores and exposes state.</p>
 */
public class Game {

    public static final int SIZE = 3;

    private final String id;
    private final GameMode mode;
    private final Difficulty difficulty; // null for player vs player

    private String playerXName;
    private String playerOName;

    private final Player[][] board = new Player[SIZE][SIZE];
    private Player currentPlayer = Player.X;
    private GameStatus status = GameStatus.IN_PROGRESS;
    private final List<Move> moveHistory = new ArrayList<>();
    private List<int[]> winningLine = new ArrayList<>();
    private boolean recorded = false;

    public Game(String id, GameMode mode, Difficulty difficulty,
                String playerXName, String playerOName) {
        this.id = id;
        this.mode = mode;
        this.difficulty = difficulty;
        this.playerXName = playerXName;
        this.playerOName = playerOName;
    }

    // --- basic accessors ---------------------------------------------------

    public String getId() {
        return id;
    }

    public GameMode getMode() {
        return mode;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public String getPlayerXName() {
        return playerXName;
    }

    public String getPlayerOName() {
        return playerOName;
    }

    public void setPlayerXName(String playerXName) {
        this.playerXName = playerXName;
    }

    public void setPlayerOName(String playerOName) {
        this.playerOName = playerOName;
    }

    public Player getCurrentPlayer() {
        return currentPlayer;
    }

    public void setCurrentPlayer(Player currentPlayer) {
        this.currentPlayer = currentPlayer;
    }

    public GameStatus getStatus() {
        return status;
    }

    public void setStatus(GameStatus status) {
        this.status = status;
    }

    public Player[][] getBoard() {
        return board;
    }

    public Player symbolAt(int row, int column) {
        return board[row][column];
    }

    public boolean isCellOccupied(int row, int column) {
        return board[row][column] != null;
    }

    public List<Move> getMoveHistory() {
        return Collections.unmodifiableList(moveHistory);
    }

    /** Mutable access used only by {@code GameEngine}. */
    public List<Move> mutableMoveHistory() {
        return moveHistory;
    }

    public List<int[]> getWinningLine() {
        return winningLine;
    }

    public void setWinningLine(List<int[]> winningLine) {
        this.winningLine = winningLine;
    }

    public boolean isRecorded() {
        return recorded;
    }

    public void setRecorded(boolean recorded) {
        this.recorded = recorded;
    }

    // --- board helpers -----------------------------------------------------

    /**
     * @return every cell index pair that is still empty.
     */
    public List<int[]> freeCells() {
        List<int[]> free = new ArrayList<>(SIZE * SIZE);
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (board[r][c] == null) {
                    free.add(new int[]{r, c});
                }
            }
        }
        return free;
    }

    /**
     * Clears the board and restarts the match with X to move.
     * Player names, mode and difficulty are preserved.
     */
    public void reset() {
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                board[r][c] = null;
            }
        }
        currentPlayer = Player.X;
        status = GameStatus.IN_PROGRESS;
        moveHistory.clear();
        winningLine = new ArrayList<>();
        recorded = false;
    }

    /**
     * Places a symbol without any validation (validation is the engine's job).
     */
    public void place(int row, int column, Player player) {
        board[row][column] = player;
        moveHistory.add(new Move(row, column, player));
    }

    /**
     * Removes the most recent move from the board and history.
     *
     * @return the removed move, or {@code null} when history is empty.
     */
    public Move removeLastMove() {
        if (moveHistory.isEmpty()) {
            return null;
        }
        Move last = moveHistory.remove(moveHistory.size() - 1);
        board[last.getRow()][last.getColumn()] = null;
        return last;
    }

    public int moveCount() {
        return moveHistory.size();
    }
}
