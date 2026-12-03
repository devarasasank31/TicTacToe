package com.tictactoe.arena.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the Thymeleaf pages. All game data flows through the REST API —
 * these routes only deliver markup.
 */
@Controller
public class PageController {

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/game")
    public String game() {
        return "game";
    }

    @GetMapping("/history")
    public String history() {
        return "history";
    }

    @GetMapping("/statistics")
    public String statistics() {
        return "statistics";
    }
}
