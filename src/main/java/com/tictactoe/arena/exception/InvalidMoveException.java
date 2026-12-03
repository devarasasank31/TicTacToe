package com.tictactoe.arena.exception;

/**
 * Thrown when a requested move breaks a game rule
 * (out of bounds, occupied cell, wrong player, play after game over).
 * Maps to HTTP 409 Conflict.
 */
public class InvalidMoveException extends RuntimeException {

    public InvalidMoveException(String message) {
        super(message);
    }
}
