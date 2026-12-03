package com.tictactoe.arena.service;

import com.tictactoe.arena.model.Difficulty;
import com.tictactoe.arena.model.Game;
import com.tictactoe.arena.model.Player;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Computer opponent dispatcher.
 *
 * <p>EASY picks a uniformly random free cell. MEDIUM takes any immediate
 * win, blocks any immediate loss, then falls back to centre &rarr; corner
 * &rarr; side heuristics. HARD delegates to {@link MinimaxService} and is
 * theoretically unbeatable.</p>
 */
@Service
public class AiService {

    private static final int[][] CENTRE = {{1, 1}};
    private static final int[][] CORNERS = {{0, 0}, {0, 2}, {2, 0}, {2, 2}};

    private final MinimaxService minimaxService;

    public AiService(MinimaxService minimaxService) {
        this.minimaxService = minimaxService;
    }

    /**
     * Chooses the computer's next move for the side whose turn it is.
     *
     * @param game match state (engine guarantees it is the AI's turn)
     * @return {@code {row, column}} of a free cell
     */
    public int[] chooseMove(Game game) {
        Player ai = game.getCurrentPlayer();
        Difficulty difficulty = game.getDifficulty();
        if (difficulty == null) {
            throw new IllegalStateException("Computer move requested without a difficulty");
        }
        return switch (difficulty) {
            case EASY -> randomMove(game);
            case MEDIUM -> mediumMove(game, ai);
            case HARD -> minimaxService.bestMove(game.getBoard(), ai);
        };
    }

    /** Uniform random free cell. */
    private int[] randomMove(Game game) {
        List<int[]> free = game.freeCells();
        if (free.isEmpty()) {
            throw new IllegalStateException("No free cells available");
        }
        return free.get(ThreadLocalRandom.current().nextInt(free.size()));
    }

    /**
     * Tactical play:
     * <ol>
     *   <li>win immediately if possible</li>
     *   <li>block the opponent's immediate win</li>
     *   <li>prefer centre, then a corner, then any side cell</li>
     * </ol>
     */
    private int[] mediumMove(Game game, Player ai) {
        Player opponent = ai.opponent();
        Player[][] board = game.getBoard();

        int[] win = firstTactical(board, ai);
        if (win != null) {
            return win;
        }
        int[] block = firstTactical(board, opponent);
        if (block != null) {
            return block;
        }
        int[] centre = firstFree(board, CENTRE);
        if (centre != null) {
            return centre;
        }
        int[] corner = firstFree(board, shuffledCorners());
        if (corner != null) {
            return corner;
        }
        return randomMove(game);
    }

    /** Returns the first cell where {@code player} would complete a line of three. */
    private int[] firstTactical(Player[][] board, Player player) {
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                if (board[r][c] == null && wouldWin(board, r, c, player)) {
                    return new int[]{r, c};
                }
            }
        }
        return null;
    }

    private boolean wouldWin(Player[][] board, int row, int column, Player player) {
        Player[][] copy = copy(board);
        copy[row][column] = player;
        return new GameEngine().findWinningLine(copy, player) != null;
    }

    private static Player[][] copy(Player[][] board) {
        Player[][] copy = new Player[3][3];
        for (int r = 0; r < 3; r++) {
            copy[r] = board[r].clone();
        }
        return copy;
    }

    private int[] firstFree(Player[][] board, int[][] candidates) {
        for (int[] cell : candidates) {
            if (board[cell[0]][cell[1]] == null) {
                return cell;
            }
        }
        return null;
    }

    private static int[][] shuffledCorners() {
        int[][] corners = {{0, 0}, {0, 2}, {2, 0}, {2, 2}};
        for (int i = corners.length - 1; i > 0; i--) {
            int j = ThreadLocalRandom.current().nextInt(i + 1);
            int[] tmp = corners[i];
            corners[i] = corners[j];
            corners[j] = tmp;
        }
        return corners;
    }
}
