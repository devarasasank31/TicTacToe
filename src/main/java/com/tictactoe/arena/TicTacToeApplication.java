package com.tictactoe.arena;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the TicTacToe Arena application.
 *
 * <p>A premium browser-based TicTacToe game built with Spring Boot.
 * All game logic is validated on the Java backend; the browser only
 * renders state and forwards player intent.</p>
 */
@SpringBootApplication
public class TicTacToeApplication {

    public static void main(String[] args) {
        SpringApplication.run(TicTacToeApplication.class, args);
    }
}
