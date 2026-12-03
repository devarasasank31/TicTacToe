package com.tictactoe.arena.service;

import com.tictactoe.arena.exception.GameStateException;
import com.tictactoe.arena.exception.InvalidMoveException;
import com.tictactoe.arena.model.Game;
import com.tictactoe.arena.model.Player;
import org.springframework.stereotype.Component;

/**
 * The single authority on TicTacToe rules.
 *
 * <p>Every move arriving from a client passes through {@link #validateMove}
 * before it can touch the board. The browser is never trusted to declare
 * a winner, a legal target or the player whose turn it is.</p>
 */
@Component
public class GameEngine {

    private static final int SIZE = Game.SIZE;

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
     * Validates and then places the symbol on the board.
     * Result evaluation (win / draw) is layered on by {@code evaluate()}.
     */
    public void applyMove(Game game, int row, int column, Player player) {
        validateMove(game, row, column, player);
        game.place(row, column, player);
        evaluate(game);
    }

    /**
     * Re-evaluates status after a placement: win first, then draw,
     * otherwise pass the turn to the opponent.
     */
    private void evaluate(Game game) {
        // implemented in the win/draw detection step
    }
}
