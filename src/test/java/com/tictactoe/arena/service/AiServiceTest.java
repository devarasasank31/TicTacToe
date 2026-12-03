package com.tictactoe.arena.service;

import com.tictactoe.arena.model.Difficulty;
import com.tictactoe.arena.model.Game;
import com.tictactoe.arena.model.GameMode;
import com.tictactoe.arena.model.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * EASY and MEDIUM computer opponents.
 */
class AiServiceTest {

    private AiService ai;
    private Game game;

    @BeforeEach
    void setUp() {
        ai = new AiService(new MinimaxService());
        game = new Game("ai-game", GameMode.PLAYER_VS_COMPUTER, Difficulty.MEDIUM, "You", "CPU");
    }

    private void setDifficulty(Difficulty difficulty) {
        game = new Game("ai-game", GameMode.PLAYER_VS_COMPUTER, difficulty, "You", "CPU");
    }

    private boolean free(Player[][] board, int r, int c) {
        return board[r][c] == null;
    }

    @Test
    @DisplayName("EASY always returns a free, in-bounds cell")
    void easyReturnsFreeCell() {
        setDifficulty(Difficulty.EASY);
        // X opens in the centre so only 8 cells remain
        game.getBoard()[1][1] = Player.X;

        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            int[] move = ai.chooseMove(game);
            assertEquals(2, move.length);
            assertTrue(move[0] >= 0 && move[0] < 3, "row in bounds");
            assertTrue(move[1] >= 0 && move[1] < 3, "column in bounds");
            assertTrue(free(game.getBoard(), move[0], move[1]), "cell must be free");
            seen.add(move[0] + "," + move[1]);
        }
        assertTrue(seen.size() > 1, "EASY should randomise, not repeat one cell");
    }

    @Test
    @DisplayName("MEDIUM takes an immediate winning move")
    void mediumTakesImmediateWin() {
        // O has (1,0) and (1,1); (1,2) completes the row
        game.getBoard()[1][0] = Player.O;
        game.getBoard()[1][1] = Player.O;
        game.getBoard()[0][0] = Player.X;
        game.setCurrentPlayer(Player.O);

        int[] move = ai.chooseMove(game);
        assertEquals(1, move[0]);
        assertEquals(2, move[1]);
    }

    @Test
    @DisplayName("MEDIUM blocks the opponent's immediate win")
    void mediumBlocksImmediateThreat() {
        // X threatens (0,2) to complete the top row
        game.getBoard()[0][0] = Player.X;
        game.getBoard()[0][1] = Player.X;
        game.getBoard()[2][2] = Player.O;
        game.setCurrentPlayer(Player.O);

        int[] move = ai.chooseMove(game);
        assertEquals(0, move[0], "must block row 0");
        assertEquals(2, move[1], "must block column 2");
    }

    @Test
    @DisplayName("MEDIUM blocks a vertical threat")
    void mediumBlocksVerticalThreat() {
        game.getBoard()[0][1] = Player.X;
        game.getBoard()[1][1] = Player.X;
        game.getBoard()[2][0] = Player.O;
        game.setCurrentPlayer(Player.O);

        int[] move = ai.chooseMove(game);
        assertEquals(2, move[0]);
        assertEquals(1, move[1]);
    }

    @Test
    @DisplayName("MEDIUM prefers the centre on an empty board")
    void mediumPrefersCentre() {
        game.setCurrentPlayer(Player.O);
        int[] move = ai.chooseMove(game);
        assertEquals(1, move[0]);
        assertEquals(1, move[1]);
    }

    @Test
    @DisplayName("MEDIUM falls back to a corner when centre is taken")
    void mediumFallsBackToCorner() {
        game.getBoard()[1][1] = Player.X;
        game.getBoard()[0][1] = Player.O;
        game.getBoard()[2][1] = Player.X;
        game.setCurrentPlayer(Player.O);

        int[] move = ai.chooseMove(game);
        boolean corner = (move[0] == 0 || move[0] == 2) && (move[1] == 0 || move[1] == 2);
        assertTrue(corner, "should pick a corner, got (" + move[0] + "," + move[1] + ")");
        assertTrue(free(game.getBoard(), move[0], move[1]));
    }

    @Test
    @DisplayName("chosen move is always legal on the current board")
    void chosenMoveIsAlwaysLegal() {
        setDifficulty(Difficulty.MEDIUM);
        game.getBoard()[0][0] = Player.X;
        game.getBoard()[1][1] = Player.O;
        game.getBoard()[0][1] = Player.X;
        game.setCurrentPlayer(Player.O);

        int[] move = ai.chooseMove(game);
        assertNotNull(move);
        assertTrue(free(game.getBoard(), move[0], move[1]));
    }
}
