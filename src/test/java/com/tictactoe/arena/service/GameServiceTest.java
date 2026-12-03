package com.tictactoe.arena.service;

import com.tictactoe.arena.dto.GameResponse;
import com.tictactoe.arena.dto.MoveRequest;
import com.tictactoe.arena.dto.StartGameRequest;
import com.tictactoe.arena.exception.GameNotFoundException;
import com.tictactoe.arena.exception.GameStateException;
import com.tictactoe.arena.exception.InvalidMoveException;
import com.tictactoe.arena.model.Difficulty;
import com.tictactoe.arena.model.Game;
import com.tictactoe.arena.model.GameMode;
import com.tictactoe.arena.model.GameStatus;
import com.tictactoe.arena.model.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Session lifecycle: start, move, undo, restart and recording hooks.
 */
class GameServiceTest {

    private GameEngine engine;
    private AiService aiService;
    private HistoryService historyService;
    private StatisticsService statisticsService;
    private GameService service;

    @BeforeEach
    void setUp() {
        engine = new GameEngine();
        aiService = mock(AiService.class);
        historyService = mock(HistoryService.class);
        statisticsService = mock(StatisticsService.class);
        service = new GameService(engine, aiService, historyService, statisticsService);
    }

    private GameResponse startPvp() {
        return service.start(new StartGameRequest(GameMode.PLAYER_VS_PLAYER, null, "A", "B"));
    }

    private GameResponse startPvc(Difficulty difficulty) {
        return service.start(new StartGameRequest(GameMode.PLAYER_VS_COMPUTER, difficulty, "You", "CPU"));
    }

    private MoveRequest move(int r, int c, Player p) {
        return new MoveRequest(r, c, p);
    }

    /** Plays the five-move top-row victory for X on a PvP session. */
    private GameResponse playXWinsTopRow(String id) {
        service.move(id, move(0, 0, Player.X));
        service.move(id, move(1, 0, Player.O));
        service.move(id, move(0, 1, Player.X));
        service.move(id, move(1, 1, Player.O));
        return service.move(id, move(0, 2, Player.X));
    }

    // ---------------------------------------------------------------- start

    @Test
    @DisplayName("starting a PvP game creates a session with an empty board")
    void startCreatesSession() {
        GameResponse response = startPvp();
        assertNotNull(response.getId());
        assertEquals(GameMode.PLAYER_VS_PLAYER, response.getMode());
        assertEquals(GameStatus.IN_PROGRESS, response.getStatus());
        assertEquals(0, response.getMoveCount());
        assertEquals("A", response.getPlayerXName());
        assertNotNull(service.snapshot(response.getId()));
    }

    @Test
    @DisplayName("starting a computer game without difficulty is rejected")
    void startRequiresDifficultyForComputerMode() {
        StartGameRequest request = new StartGameRequest(GameMode.PLAYER_VS_COMPUTER, null, null, null);
        assertThrows(IllegalArgumentException.class, () -> service.start(request));
    }

    @Test
    @DisplayName("blank names fall back to sensible defaults")
    void defaultNamesApplied() {
        GameResponse pvc = service.start(new StartGameRequest(
                GameMode.PLAYER_VS_COMPUTER, Difficulty.EASY, "  ", null));
        assertEquals("You", pvc.getPlayerXName());
        assertEquals("Computer", pvc.getPlayerOName());

        GameResponse pvp = service.start(new StartGameRequest(
                GameMode.PLAYER_VS_PLAYER, null, null, "Bob"));
        assertEquals("Player X", pvp.getPlayerXName());
        assertEquals("Bob", pvp.getPlayerOName());
    }

    @Test
    @DisplayName("unknown game id raises not-found")
    void unknownGameRejected() {
        assertThrows(GameNotFoundException.class, () -> service.getGame("nope"));
        assertThrows(GameNotFoundException.class, () -> service.snapshot("nope"));
    }

    // ---------------------------------------------------------------- moves

    @Test
    @DisplayName("PvP moves alternate turns until a win, then record once")
    void pvpMoveFlowAndSingleRecording() {
        String id = startPvp().getId();
        GameResponse finished = playXWinsTopRow(id);

        assertEquals(GameStatus.X_WON, finished.getStatus());
        assertTrue(finished.isFinished());
        assertNotNull(finished.getWinningLine());
        assertEquals(3, finished.getWinningLine().size());
        assertEquals("A", finished.getWinnerName());
        verify(historyService, times(1)).record(any(Game.class));
        verify(statisticsService, times(1)).record(any(Game.class));
    }

    @Test
    @DisplayName("a finished game records history exactly once")
    void recordsOnlyOnce() {
        String id = startPvp().getId();
        playXWinsTopRow(id);

        verify(historyService, times(1)).record(any(Game.class));
        verify(statisticsService, times(1)).record(any(Game.class));
    }

    @Test
    @DisplayName("moves on an unknown session raise not-found")
    void moveOnUnknownSession() {
        assertThrows(GameNotFoundException.class,
                () -> service.move("ghost", move(0, 0, Player.X)));
    }

    @Test
    @DisplayName("illegal move surfaces the engine's rejection")
    void illegalMoveSurfacesError() {
        String id = startPvp().getId();
        service.move(id, move(0, 0, Player.X));
        assertThrows(InvalidMoveException.class, () -> service.move(id, move(0, 0, Player.O)));
        assertThrows(InvalidMoveException.class, () -> service.move(id, move(5, 5, Player.O)));
    }

    @Test
    @DisplayName("computer answers immediately in PvC mode")
    void computerAnswersInPvC() {
        when(aiService.chooseMove(any())).thenReturn(new int[]{1, 1});
        GameResponse started = startPvc(Difficulty.HARD);

        GameResponse after = service.move(started.getId(), move(0, 0, Player.X));

        assertEquals("O", after.getBoard()[1][1], "computer reply is on the board");
        assertEquals(Player.X, after.getCurrentPlayer(), "turn returns to the human");
        assertEquals(2, after.getMoveCount());
        verify(aiService, times(1)).chooseMove(any(Game.class));
    }

    @Test
    @DisplayName("no computer move once the human's move ends the game")
    void noComputerMoveAfterHumanWin() {
        // computer plays only bottom-row corners, never completing a line
        when(aiService.chooseMove(any()))
                .thenReturn(new int[]{2, 0})
                .thenReturn(new int[]{2, 2});
        GameResponse started = startPvc(Difficulty.MEDIUM);
        String id = started.getId();

        service.move(id, move(0, 0, Player.X));   // AI replies (2,0)
        service.move(id, move(0, 1, Player.X));   // AI replies (2,2)
        GameResponse finished = service.move(id, move(0, 2, Player.X)); // top row wins

        assertEquals(GameStatus.X_WON, finished.getStatus());
        verify(aiService, times(2)).chooseMove(any(Game.class));
    }

    @Test
    @DisplayName("draw in PvC records the match")
    void drawRecordsMatch() {
        // X O X / X O O / O X X — computer supplies every O
        when(aiService.chooseMove(any()))
                .thenReturn(new int[]{0, 1})
                .thenReturn(new int[]{1, 1})
                .thenReturn(new int[]{1, 2})
                .thenReturn(new int[]{2, 0});
        GameResponse started = startPvc(Difficulty.EASY);
        String id = started.getId();

        service.move(id, move(0, 0, Player.X));
        service.move(id, move(0, 2, Player.X));
        service.move(id, move(1, 0, Player.X));
        service.move(id, move(2, 1, Player.X));
        GameResponse finished = service.move(id, move(2, 2, Player.X));

        assertEquals(GameStatus.DRAW, finished.getStatus());
        verify(historyService, times(1)).record(any(Game.class));
        verify(statisticsService, times(1)).record(any(Game.class));
    }

    // ---------------------------------------------------------------- undo

    @Test
    @DisplayName("PvP undo reverts the last move and restores the turn")
    void undoRevertsLastMove() {
        String id = startPvp().getId();
        service.move(id, move(0, 0, Player.X));
        service.move(id, move(1, 1, Player.O));

        GameResponse undone = service.undo(id);
        assertEquals(1, undone.getMoveCount());
        assertEquals("", undone.getBoard()[1][1]);
        assertEquals(Player.O, undone.getCurrentPlayer(), "it is O's turn again");
    }

    @Test
    @DisplayName("PvC undo reverts the computer reply together with the human move")
    void undoRevertsPairInComputerMode() {
        when(aiService.chooseMove(any())).thenReturn(new int[]{1, 1});
        GameResponse started = startPvc(Difficulty.EASY);
        String id = started.getId();

        GameResponse afterTwo = service.move(id, move(0, 0, Player.X));
        assertEquals(2, afterTwo.getMoveCount());

        GameResponse undone = service.undo(id);
        assertEquals(0, undone.getMoveCount(), "both moves reverted");
        assertEquals("", undone.getBoard()[0][0]);
        assertEquals("", undone.getBoard()[1][1]);
        assertEquals(Player.X, undone.getCurrentPlayer(), "back to the human's decision");
    }

    @Test
    @DisplayName("undo with no moves is rejected")
    void undoWithNoMovesRejected() {
        String id = startPvp().getId();
        assertThrows(GameStateException.class, () -> service.undo(id));
    }

    @Test
    @DisplayName("undo after the game finished is rejected")
    void undoAfterFinishRejected() {
        String id = startPvp().getId();
        playXWinsTopRow(id);
        assertThrows(GameStateException.class, () -> service.undo(id));
    }

    @Test
    @DisplayName("undo on an unknown session raises not-found")
    void undoUnknownSession() {
        assertThrows(GameNotFoundException.class, () -> service.undo("ghost"));
    }

    // ------------------------------------------------------------- restart

    @Test
    @DisplayName("restart clears the board but keeps players and mode")
    void restartClearsBoard() {
        String id = startPvp().getId();
        service.move(id, move(0, 0, Player.X));
        service.move(id, move(1, 1, Player.O));

        GameResponse restarted = service.restart(id);
        assertEquals(0, restarted.getMoveCount());
        assertEquals(GameStatus.IN_PROGRESS, restarted.getStatus());
        assertEquals("A", restarted.getPlayerXName());
        assertEquals("B", restarted.getPlayerOName());
        assertFalse(restarted.isFinished());
        for (String[] row : restarted.getBoard()) {
            for (String cell : row) {
                assertEquals("", cell);
            }
        }
    }

    @Test
    @DisplayName("a rematch after restart can finish and records a second time")
    void rematchRecordsAgain() {
        String id = startPvp().getId();
        playXWinsTopRow(id);

        service.restart(id);
        playXWinsTopRow(id);

        verify(historyService, times(2)).record(any(Game.class));
        verify(statisticsService, times(2)).record(any(Game.class));
    }

    @Test
    @DisplayName("restart on an unknown session raises not-found")
    void restartUnknownSession() {
        assertThrows(GameNotFoundException.class, () -> service.restart("ghost"));
    }

    @Test
    @DisplayName("session counter reflects live games")
    void sessionCount() {
        int before = service.activeSessionCount();
        startPvp();
        startPvp();
        assertEquals(before + 2, service.activeSessionCount());
        Mockito.verifyNoInteractions(historyService);
    }
}
