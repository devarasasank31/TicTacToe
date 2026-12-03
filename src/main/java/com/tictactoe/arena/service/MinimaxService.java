package com.tictactoe.arena.service;

import com.tictactoe.arena.model.Player;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Perfect-play TicTacToe via the Minimax algorithm.
 *
 * <p>From any board the search explores every reachable game tree and
 * returns a move that maximises the AI's score. With optimal play from
 * both sides the result is always a draw, so a human can never beat
 * {@code HARD} — at best they can draw it.</p>
 *
 * <p>Scoring convention (depth-preferred so the AI wins as fast as it can
 * and loses as slowly as it can):</p>
 * <ul>
 *   <li>AI wins &rarr; {@code 10 - depth}</li>
 *   <li>opponent wins &rarr; {@code depth - 10}</li>
 *   <li>draw &rarr; {@code 0}</li>
 * </ul>
 */
@Service
public class MinimaxService {

    private static final int WIN = 10;
    private static final int DRAW = 0;

    /**
     * Picks the optimal move for {@code ai} on the given board.
     * Equal-scoring moves are chosen at random so the AI varies its
     * opening without ever weakening its play.
     *
     * @param board current 3x3 board (not modified)
     * @param ai    the symbol the computer is playing
     * @return {@code {row, column}} of the chosen free cell
     */
    public int[] bestMove(Player[][] board, Player ai) {
        List<int[]> bestMoves = new ArrayList<>();
        int bestScore = Integer.MIN_VALUE;

        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                if (board[r][c] != null) {
                    continue;
                }
                Player[][] copy = copyOf(board);
                copy[r][c] = ai;
                int score = minimax(copy, false, ai, 1);
                if (score > bestScore) {
                    bestScore = score;
                    bestMoves.clear();
                    bestMoves.add(new int[]{r, c});
                } else if (score == bestScore) {
                    bestMoves.add(new int[]{r, c});
                }
            }
        }

        if (bestMoves.isEmpty()) {
            throw new IllegalStateException("No legal moves available for the AI");
        }
        return bestMoves.get(ThreadLocalRandom.current().nextInt(bestMoves.size()));
    }

    /**
     * Recursive game-tree search.
     *
     * @param aiTurn whether it is the maximising (AI) side to move
     * @return the best achievable score from this position
     */
    private int minimax(Player[][] board, boolean aiTurn, Player ai, int depth) {
        Player winner = winnerOf(board);
        if (winner == ai) {
            return WIN - depth;
        }
        if (winner != null) {
            return depth - WIN;
        }
        if (isFull(board)) {
            return DRAW;
        }

        Player current = aiTurn ? ai : ai.opponent();
        int best = aiTurn ? Integer.MIN_VALUE : Integer.MAX_VALUE;

        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                if (board[r][c] != null) {
                    continue;
                }
                board[r][c] = current;
                int score = minimax(board, !aiTurn, ai, depth + 1);
                board[r][c] = null;

                best = aiTurn ? Math.max(best, score) : Math.min(best, score);
            }
        }
        return best;
    }

    private static Player winnerOf(Player[][] board) {
        int[][] lines = {
                {0, 0, 0, 1, 0, 2}, {1, 0, 1, 1, 1, 2}, {2, 0, 2, 1, 2, 2},
                {0, 0, 1, 0, 2, 0}, {0, 1, 1, 1, 2, 1}, {0, 2, 1, 2, 2, 2},
                {0, 0, 1, 1, 2, 2}, {0, 2, 1, 1, 2, 0}
        };
        for (int[] line : lines) {
            Player a = board[line[0]][line[1]];
            if (a != null && a == board[line[2]][line[3]] && a == board[line[4]][line[5]]) {
                return a;
            }
        }
        return null;
    }

    private static boolean isFull(Player[][] board) {
        for (Player[] row : board) {
            for (Player cell : row) {
                if (cell == null) {
                    return false;
                }
            }
        }
        return true;
    }

    private static Player[][] copyOf(Player[][] board) {
        Player[][] copy = new Player[3][3];
        for (int r = 0; r < 3; r++) {
            copy[r] = board[r].clone();
        }
        return copy;
    }
}
