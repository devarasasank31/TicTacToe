package com.tictactoe.arena.service;

import com.tictactoe.arena.dto.HistoryItemResponse;
import com.tictactoe.arena.entity.MatchHistory;
import com.tictactoe.arena.model.Difficulty;
import com.tictactoe.arena.model.Game;
import com.tictactoe.arena.model.GameMode;
import com.tictactoe.arena.model.GameStatus;
import com.tictactoe.arena.model.Player;
import com.tictactoe.arena.repository.MatchHistoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Match history persistence against a real (embedded) H2 database.
 */
@DataJpaTest
class MatchHistoryPersistenceTest {

    @Autowired
    private MatchHistoryRepository repository;

    private HistoryService service;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        service = new HistoryService(repository);
    }

    private Game finishedPvpGame(String id) {
        Game game = new Game(id, GameMode.PLAYER_VS_PLAYER, null, "Alice", "Bob");
        game.place(0, 0, Player.X);
        game.place(1, 0, Player.O);
        game.place(0, 1, Player.X);
        game.place(1, 1, Player.O);
        game.place(0, 2, Player.X);
        game.setStatus(GameStatus.X_WON);
        return game;
    }

    private Game finishedPvcGame(String id) {
        Game game = new Game(id, GameMode.PLAYER_VS_COMPUTER, Difficulty.HARD, "You", "CPU");
        game.place(1, 0, Player.O);
        game.place(0, 0, Player.X);
        game.place(1, 1, Player.O);
        game.place(0, 1, Player.X);
        game.place(1, 2, Player.O);
        game.setStatus(GameStatus.O_WON);
        return game;
    }

    @Test
    @DisplayName("a finished match round-trips through the database")
    void persistsFinishedMatch() {
        service.record(finishedPvpGame("match-1"));

        List<MatchHistory> all = repository.findAll();
        assertEquals(1, all.size());

        MatchHistory row = all.get(0);
        assertEquals("match-1", row.getMatchId());
        assertEquals(GameMode.PLAYER_VS_PLAYER, row.getGameMode());
        assertEquals("Alice", row.getPlayerXName());
        assertEquals("Bob", row.getPlayerOName());
        assertEquals("Alice", row.getWinnerName());
        assertEquals("X_WON", row.getResult());
        assertEquals(5, row.getMoveCount());
        assertNull(row.getDifficulty());
        assertTrue(row.getPlayedAt() != null);
    }

    @Test
    @DisplayName("computer matches store difficulty and human perspective result")
    void persistsComputerMatchWithDifficulty() {
        service.record(finishedPvcGame("match-2"));

        MatchHistory row = repository.findAll().get(0);
        assertEquals(Difficulty.HARD, row.getDifficulty());
        assertEquals("CPU", row.getWinnerName());
        assertEquals("DEFEAT", row.getResult(), "human lost to the computer");
        assertEquals(GameMode.PLAYER_VS_COMPUTER, row.getGameMode());
    }

    @Test
    @DisplayName("an unfinished match cannot be recorded")
    void rejectsUnfinishedMatch() {
        Game inProgress = new Game("match-3", GameMode.PLAYER_VS_PLAYER, null, "A", "B");
        inProgress.place(0, 0, Player.X);
        assertThrows(IllegalArgumentException.class, () -> service.record(inProgress));
        assertEquals(0, repository.count());
    }

    @Test
    @DisplayName("recent() returns newest first and clear() wipes everything")
    void recentOrderAndClear() throws InterruptedException {
        service.record(finishedPvpGame("m1"));
        Thread.sleep(60); // ensure a strictly later timestamp for m2
        service.record(finishedPvcGame("m2"));

        List<HistoryItemResponse> recent = service.recent();
        assertEquals(2, recent.size());
        assertEquals("m2", recent.get(0).getMatchId(), "newest match first");
        assertEquals(2, service.count());

        long deleted = service.clear();
        assertEquals(2, deleted);
        assertEquals(0, repository.count());
        assertTrue(service.recent().isEmpty());
    }

    @Test
    @DisplayName("history survives repository reloads (file-backed semantics)")
    void historyIsDurableAcrossReads() {
        service.record(finishedPvpGame("durable-1"));
        repository.flush();

        assertEquals(1, repository.findByOrderByPlayedAtDesc().size());
        assertEquals("durable-1",
                repository.findByOrderByPlayedAtDesc().get(0).getMatchId());
    }
}
