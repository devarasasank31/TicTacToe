package com.tictactoe.arena.model;

/**
 * Computer opponent strength levels.
 */
public enum Difficulty {

    /** Random available cell. */
    EASY,

    /** Blocks immediate losses, takes immediate wins, prefers centre. */
    MEDIUM,

    /** Optimal Minimax play — theoretically unbeatable. */
    HARD
}
