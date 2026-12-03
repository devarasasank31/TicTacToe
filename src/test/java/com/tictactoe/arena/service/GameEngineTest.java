package com.tictactoe.arena.service;

import com.tictactoe.arena.exception.GameStateException;
import com.tictactoe.arena.exception.InvalidMoveException;
import com.tictactoe.arena.model.Game;
import com.tictactoe.arena.model.GameMode;
import com.tictactoe.arena.model.GameStatus;
import com.tictactoe.arena.model.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Rule enforcement: wins, draws, invalid moves, occupancy, turn order.
 */
class GameEngineTest {

    private GameEngine engine;
    private Game game;

    @BeforeEach
    void setUp() {
        engine = new GameEngine();
        game = new Game("test-game", GameMode.PLAYER_VS_PLAYER, null, "Alice", "Bob");
    }

    /** Places symbols directly, bypassing validation, for arrangement setup. */
    private void place(int r, int c, Player p) {
        game.getBoard()[r][c] = p;
    }

    // ------------------------------------------------------------ win lines

    @Test
    @DisplayName("horizontal win on row 1 is detected")
    void horizontalWinDetected() {
        place(0, 0, Player.X);
        place(0, 1, Player.X);
        place(0, 2, Player.X);

        var line = engine.findWinningLine(game.getBoard(), Player.X);
        assertNotNull(line, "top row should be a winning line");
        assertEquals(3, line.size());
        assertTrue(engine.hasWinner(game.getBoard()));
    }

    @Test
    @DisplayName("vertical win on column 3 is detected")
    void verticalWinDetected() {
        place(0, 2, Player.O);
        place(1, 2, Player.O);
        place(2, 2, Player.O);

        var line = engine.findWinningLine(game.getBoard(), Player.O);
        assertNotNull(line, "last column should be a winning line");
        assertFalse(engine.findWinningLine(game.getBoard(), Player.X) != null);
    }

    @Test
    @DisplayName("main diagonal win is detected")
    void mainDiagonalWinDetected() {
        place(0, 0, Player.X);
        place(1, 1, Player.X);
        place(2, 2, Player.X);

        assertNotNull(engine.findWinningLine(game.getBoard(), Player.X));
    }

    @Test
    @DisplayName("anti diagonal win is detected")
    void antiDiagonalWinDetected() {
        place(0, 2, Player.O);
        place(1, 1, Player.O);
        place(2, 0, Player.O);

        assertNotNull(engine.findWinningLine(game.getBoard(), Player.O));
    }

    @Test
    @DisplayName("no winner on a scattered board")
    void noFalsePositiveWinner() {
        place(0, 0, Player.X);
        place(0, 1, Player.O);
        place(1, 1, Player.X);
        place(2, 0, Player.O);

        assertFalse(engine.hasWinner(game.getBoard()));
        assertNull(engine.findWinningLine(game.getBoard(), Player.X));
    }

    // ---------------------------------------------------------------- draws

    @Test
    @DisplayName("a full board without a line is a draw")
    void drawDetected() {
        Player[][] board = {
                {Player.X, Player.O, Player.X},
                {Player.X, Player.O, Player.O},
                {Player.O, Player.X, Player.X}
        };
        assertTrue(engine.isBoardFull(board));
        assertFalse(engine.hasWinner(board));
        assertTrue(engine.isDraw(board));
    }

    @Test
    @DisplayName("a full board WITH a line is a win, not a draw")
    void fullBoardWithWinnerIsNotDraw() {
        Player[][] board = {
                {Player.X, Player.X, Player.X},
                {Player.O, Player.O, Player.X},
                {Player.X, Player.O, Player.O}
        };
        assertTrue(engine.isBoardFull(board));
        assertTrue(engine.hasWinner(board));
        assertFalse(engine.isDraw(board));
    }

    // -------------------------------------------------------- invalid moves

    @Test
    @DisplayName("move outside the 3x3 board is rejected")
    void outOfBoundsRejected() {
        assertThrows(InvalidMoveException.class,
                () -> engine.validateMove(game, 3, 0, Player.X));
        assertThrows(InvalidMoveException.class,
                () -> engine.validateMove(game, -1, 1, Player.X));
        assertThrows(InvalidMoveException.class,
                () -> engine.validateMove(game, 0, 9, Player.X));
    }

    @Test
    @DisplayName("occupied cell is rejected")
    void occupiedCellRejected() {
        engine.applyMove(game, 1, 1, Player.X);

        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> engine.applyMove(game, 1, 1, Player.O));
        assertTrue(ex.getMessage().contains("occupied"));
        assertEquals(Player.O, game.getCurrentPlayer(), "turn must not change on rejection");
    }

    @Test
    @DisplayName("move after the game finished is rejected")
    void moveAfterCompletionRejected() {
        engine.applyMove(game, 0, 0, Player.X);
        engine.applyMove(game, 1, 0, Player.O);
        engine.applyMove(game, 0, 1, Player.X);
        engine.applyMove(game, 1, 1, Player.O);
        engine.applyMove(game, 0, 2, Player.X); // X wins top row

        assertEquals(GameStatus.X_WON, game.getStatus());

        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> engine.applyMove(game, 2, 2, Player.O));
        assertTrue(ex.getMessage().contains("finished"));
    }

    @Test
    @DisplayName("acting out of turn is rejected")
    void wrongPlayerRejected() {
        InvalidMoveException ex = assertThrows(InvalidMoveException.class,
                () -> engine.validateMove(game, 0, 0, Player.O));
        assertTrue(ex.getMessage().contains("turn"));
    }

    @Test
    @DisplayName("null player is rejected")
    void nullPlayerRejected() {
        assertThrows(InvalidMoveException.class,
                () -> engine.validateMove(game, 0, 0, null));
    }

    // ------------------------------------------------------------ turn flow

    @Test
    @DisplayName("valid move passes the turn to the opponent")
    void validMovePassesTurn() {
        engine.applyMove(game, 2, 1, Player.X);
        assertEquals(Player.O, game.getCurrentPlayer());
        assertEquals(GameStatus.IN_PROGRESS, game.getStatus());
        assertEquals(1, game.moveCount());
        assertEquals(Player.X, game.symbolAt(2, 1));
    }

    @Test
    @DisplayName("winning move ends the game and records the winning line")
    void winningMoveEndsGame() {
        engine.applyMove(game, 1, 0, Player.X);
        engine.applyMove(game, 0, 0, Player.O);
        engine.applyMove(game, 1, 1, Player.X);
        engine.applyMove(game, 0, 1, Player.O);
        engine.applyMove(game, 1, 2, Player.X); // middle row

        assertEquals(GameStatus.X_WON, game.getStatus());
        assertTrue(game.getStatus().isTerminal());
        assertEquals(3, game.getWinningLine().size());
        assertEquals(Player.X, game.getStatus().winner());
    }

    @Test
    @DisplayName("ninth move without a line ends the game as a draw")
    void ninthMoveDrawEndsGame() {
        int[][] moves = {{0, 0}, {0, 1}, {0, 2}, {1, 1}, {1, 0}, {1, 2}, {2, 1}, {2, 0}, {2, 2}};
        Player[] order = {Player.X, Player.O, Player.X, Player.O, Player.X, Player.O, Player.X, Player.O, Player.X};
        for (int i = 0; i < moves.length; i++) {
            engine.applyMove(game, moves[i][0], moves[i][1], order[i]);
        }

        assertEquals(GameStatus.DRAW, game.getStatus());
        assertTrue(game.getStatus().isTerminal());
        assertNull(game.getStatus().winner());
        assertEquals(9, game.moveCount());
    }

    @Test
    @DisplayName("null game is reported as a state problem")
    void nullGameRejected() {
        assertThrows(GameStateException.class,
                () -> engine.validateMove(null, 0, 0, Player.X));
    }
}
