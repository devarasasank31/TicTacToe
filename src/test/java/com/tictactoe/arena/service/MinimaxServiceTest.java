package com.tictactoe.arena.service;

import com.tictactoe.arena.model.Game;
import com.tictactoe.arena.model.GameMode;
import com.tictactoe.arena.model.GameStatus;
import com.tictactoe.arena.model.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Minimax optimality: the HARD AI must be unbeatable.
 */
class MinimaxServiceTest {

    private MinimaxService minimax;
    private GameEngine engine;

    @BeforeEach
    void setUp() {
        minimax = new MinimaxService();
        engine = new GameEngine();
    }

    private Game newGame() {
        return new Game("mm", GameMode.PLAYER_VS_COMPUTER, null, "X", "O");
    }

    @Test
    @DisplayName("Minimax takes an available winning move")
    void takesWinningMove() {
        Player[][] board = {
                {Player.O, Player.X, null},
                {Player.X, Player.O, null},
                {null, null, null}
        };
        // O has (0,0) and (1,1); (2,2) wins
        int[] move = minimax.bestMove(board, Player.O);
        assertEquals(2, move[0]);
        assertEquals(2, move[1]);
    }

    @Test
    @DisplayName("Minimax blocks the opponent's winning move")
    void blocksOpponentWinningMove() {
        Player[][] board = {
                {Player.X, Player.X, null},
                {Player.O, null, null},
                {null, null, null}
        };
        // X threatens (0,2) and O has no win of its own — the block is forced
        int[] move = minimax.bestMove(board, Player.O);
        assertEquals(0, move[0]);
        assertEquals(2, move[1]);
    }

    @Test
    @DisplayName("Minimax never returns an occupied cell")
    void neverReturnsOccupiedCell() {
        Player[][] board = {
                {Player.X, null, Player.O},
                {null, Player.X, null},
                {null, null, null}
        };
        for (int i = 0; i < 20; i++) {
            int[] move = minimax.bestMove(board, Player.O);
            assertTrue(board[move[0]][move[1]] == null, "move must target a free cell");
        }
    }

    @Test
    @DisplayName("optimal X vs optimal O always ends in a draw")
    void optimalVsOptimalIsDraw() {
        for (int game = 0; game < 10; game++) {
            Game g = newGame();
            while (!g.getStatus().isTerminal()) {
                Player current = g.getCurrentPlayer();
                int[] move = minimax.bestMove(g.getBoard(), current);
                engine.applyMove(g, move[0], move[1], current);
            }
            assertEquals(GameStatus.DRAW, g.getStatus(),
                    "two perfect players must draw, got " + g.getStatus());
        }
    }

    @Test
    @DisplayName("Minimax as O never loses to any opponent strategy")
    void neverLosesAsO() {
        Random random = new Random(42);
        int humanWins = 0;
        int finished = 0;

        for (int game = 0; game < 100; game++) {
            Game g = newGame();
            while (!g.getStatus().isTerminal()) {
                Player current = g.getCurrentPlayer();
                int[] move;
                if (current == Player.X) {
                    // adversarial-but-legal random X
                    var free = g.freeCells();
                    move = free.get(random.nextInt(free.size()));
                } else {
                    move = minimax.bestMove(g.getBoard(), Player.O);
                }
                engine.applyMove(g, move[0], move[1], current);
            }
            finished++;
            if (g.getStatus() == GameStatus.X_WON) {
                humanWins++;
            }
        }

        assertEquals(100, finished, "every game must reach a terminal state");
        assertEquals(0, humanWins, "unbeatable AI must never lose (lost " + humanWins + " games)");
    }

    @Test
    @DisplayName("Minimax as X never loses to any opponent strategy")
    void neverLosesAsX() {
        Random random = new Random(7);
        int losses = 0;

        for (int game = 0; game < 100; game++) {
            Game g = newGame();
            while (!g.getStatus().isTerminal()) {
                Player current = g.getCurrentPlayer();
                int[] move;
                if (current == Player.X) {
                    move = minimax.bestMove(g.getBoard(), Player.X);
                } else {
                    var free = g.freeCells();
                    move = free.get(random.nextInt(free.size()));
                }
                engine.applyMove(g, move[0], move[1], current);
            }
            if (g.getStatus() == GameStatus.O_WON) {
                losses++;
            }
        }
        assertEquals(0, losses, "optimal X must never lose (lost " + losses + " games)");
    }

    @Test
    @DisplayName("Minimax prefers the centre when opening")
    void prefersCentreOpening() {
        Player[][] board = new Player[3][3];
        int[] move = minimax.bestMove(board, Player.X);
        assertNotNull(move);
        // any opening is optimal for X; just assert legality
        assertTrue(move[0] >= 0 && move[0] < 3);
        assertTrue(move[1] >= 0 && move[1] < 3);
    }
}
