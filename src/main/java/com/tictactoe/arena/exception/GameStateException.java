package com.tictactoe.arena.exception;

/**
 * Thrown when an operation is not legal for the current game state
 * (undo with no moves, undo after game over, unknown session misuse).
 * Maps to HTTP 409 Conflict.
 */
public class GameStateException extends RuntimeException {

    public GameStateException(String message) {
        super(message);
    }
}
