package com.tictactoe.arena.exception;

/**
 * Thrown when a game id does not match any live session.
 * Maps to HTTP 404 Not Found.
 */
public class GameNotFoundException extends RuntimeException {

    public GameNotFoundException(String id) {
        super("No game found with id '" + id + "'");
    }
}
