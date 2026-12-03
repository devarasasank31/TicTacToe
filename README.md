# TicTacToe Arena

A premium, fully playable browser-based **TicTacToe** game built with **Java 21** and **Spring Boot 3**.
Every move is validated by the Java backend — the browser never decides who wins.

Challenge a friend locally, battle the computer across three difficulty levels, or try to
beat the **theoretically unbeatable Minimax AI**. Results, statistics and full match history
persist to a file-based H2 database.

**Repository:** https://github.com/devarasasank31/TicTacToe.git

---

## Features

- **Player vs Player** — two players on one screen, X always moves first
- **Player vs Computer** — three difficulties:
  - **EASY** — random legal moves
  - **MEDIUM** — takes immediate wins, blocks immediate threats, prefers centre → corners
  - **HARD** — full **Minimax** search, optimally unbeatable (a draw is the best a human can do)
- **Authoritative server-side rules** — occupancy, bounds, turn order, win/draw detection and
  game-over enforcement all live in Java (`GameEngine`); invalid moves return structured errors
- **Undo** — reverts one move in local games; reverts the human + computer pair in PvC mode
- **Restart / rematch** — clears the board while keeping players and difficulty
- **Scoreboard** — total games, wins, losses, draws, win %, current & best winning streaks
- **Match history** — match id, mode, player names, winner, difficulty, result and timestamp,
  persisted in H2 and browsable in the UI
- **Settings** — player names, difficulty, sound toggle, light/dark theme, statistics reset
  with confirmation
- **Animations** — cell pop-in, glowing X/O, animated winning line, turn indicator,
  computer-thinking dots, result overlay, score updates and **canvas confetti on victory**
- **Responsive** — works on mobile and desktop, dark gaming aesthetic (deep charcoal,
  purple + cyan accents)

## Screenshots

Run the app locally (see below) and capture:

| Screen | URL |
|--------|-----|
| Home / setup | `http://localhost:8080/` |
| Gameplay + result overlay | `http://localhost:8080/game` |
| Match history | `http://localhost:8080/history` |
| Scoreboard | `http://localhost:8080/statistics` |

> Drop the captures into `docs/screenshots/` (e.g. `home.png`, `game.png`, `history.png`,
> `statistics.png`) and link them here:
>
> `![Home](docs/screenshots/home.png)`

## Technology stack

| Layer | Technology |
|-------|------------|
| Language | Java 21 (records, sealed-style enums, switch expressions) |
| Framework | Spring Boot 3.3 — MVC, Validation, Data JPA, Thymeleaf |
| Build | Maven 3.9+ |
| Database | H2 (file-based, environment-configurable) |
| Tests | JUnit 5, Mockito, MockMvc, `@DataJpaTest` |
| Frontend | HTML5, CSS3, vanilla JavaScript, inline SVG icons (no frameworks) |

## Architecture

```
src/main/java/com/tictactoe/arena/
├── TicTacToeApplication.java      # entry point
├── controller/
│   ├── GameController.java        # /api/game/* lifecycle
│   ├── StatisticsController.java  # /api/statistics
│   ├── HistoryController.java     # /api/history
│   ├── HealthController.java      # /api/health
│   └── PageController.java        # Thymeleaf page routes
├── service/
│   ├── GameService.java           # sessions, orchestration, undo/restart, recording
│   ├── GameEngine.java            # THE rule authority: validation, win/draw detection
│   ├── AiService.java             # EASY / MEDIUM tactics + HARD dispatch
│   ├── MinimaxService.java        # optimal game-tree search
│   ├── StatisticsService.java     # scoreboard persistence
│   └── HistoryService.java        # match history persistence
├── model/                         # Game, GameStatus, GameMode, Difficulty, Player, Move
├── entity/                        # MatchHistory, PlayerStatistics (JPA)
├── repository/                    # Spring Data repositories
├── dto/                           # request/response payloads + ApiError
├── exception/                     # domain exceptions + GlobalExceptionHandler
└── config/                        # reserved for cross-cutting configuration

src/main/resources/
├── templates/                     # index, game, history, statistics (Thymeleaf)
└── static/
    ├── css/style.css              # full design system
    └── js/
        ├── main.js                # settings, theme, sound, toasts, non-game pages
        └── game.js                # gameplay screen ↔ REST API

src/test/java/                     # 79 tests across 7 suites
```

**Design rules**

1. Controllers are thin — no business logic outside `service/`.
2. `GameEngine` is the single source of truth for legality and results.
3. The frontend renders state and forwards intent; it never computes a winner.
4. Finished matches are recorded exactly once (guarded per game session).

## Prerequisites

- **JDK 21** — `java -version` must report 21+
- **Maven 3.9+** — `mvn -version`
- No Node.js, no TypeScript, no separate frontend server.

## Run

```bash
git clone https://github.com/devarasasank31/TicTacToe.git
cd TicTacToe
mvn spring-boot:run
# or
mvn -DskipTests package
java -jar target/tictactoe-arena-1.0.0.jar
```

Open **http://localhost:8080** .

### Environment configuration

| Variable | Default | Purpose |
|----------|---------|---------|
| `SERVER_PORT` | `8080` | HTTP port |
| `DATABASE_DIR` | `./data` | H2 file location |
| `DATABASE_URL` | `jdbc:h2:file:./data/tictactoe…` | full JDBC URL |
| `DATABASE_USER` / `DATABASE_PASSWORD` | `sa` / *(empty)* | credentials |
| `H2_CONSOLE_ENABLED` | `false` | enable `/h2-console` |
| `THEMELEAF_CACHE` | `true` | template caching |

The database lives in `./data/` and is git-ignored. Delete it to start with a clean slate.

## Tests

```bash
mvn test
```

79 tests, 0 failures across:

| Suite | Covers |
|-------|--------|
| `GameEngineTest` (16) | horizontal/vertical/both-diagonal wins, draw detection, full-board-with-winner, out-of-bounds, occupied cell, move after game over, wrong turn, null player, turn flow |
| `AiServiceTest` (7) | EASY randomness & legality, MEDIUM win-taking, horizontal/vertical blocking, centre preference, corner fallback |
| `MinimaxServiceTest` (7) | winning move taken, forced block, legal-only moves, optimal-vs-optimal draws, 100 games never losing as X, 100 games never losing as O |
| `GameServiceTest` (20) | start/validation/defaults, move flow, single recording, computer replies, undo (PvP pair/PvC), restart, rematch records again, not-found paths |
| `MatchHistoryPersistenceTest` (5) | full round-trip on H2, difficulty & result fields, unfinished-match rejection, ordering, clear |
| `StatisticsServiceTest` (7) | per-scope counts, win %, streak tracking/reset, cross-instance persistence, reset, unfinished rejection |
| `GameControllerTest` (17) | 201/200/400/404/409 contracts, bean validation, malformed JSON, enum serialisation, health |

> **Note:** if your shell exports `MAVEN_OPTS=-DskipTests=true`, clear it
> (`$env:MAVEN_OPTS=''` in PowerShell, `unset MAVEN_OPTS` in bash) so tests actually run.

## API documentation

Base URL: `http://localhost:8080` — JSON in/out.

| Method | Path | Description | Success | Errors |
|--------|------|-------------|---------|--------|
| `POST` | `/api/game/start` | start a match | `201` + `GameResponse` | `400` invalid/missing fields |
| `GET` | `/api/game/{id}` | authoritative snapshot | `200` | `404` unknown id |
| `POST` | `/api/game/{id}/move` | `{row, column, player}` | `200` (incl. AI reply in PvC) | `400` validation · `404` · `409` illegal move |
| `POST` | `/api/game/{id}/undo` | revert last move(s) | `200` | `404` · `409` nothing to undo / finished |
| `POST` | `/api/game/{id}/restart` | clear board, keep setup | `200` | `404` |
| `GET` | `/api/statistics` | scoreboard (overall + per mode) | `200` | — |
| `DELETE` | `/api/statistics` | reset counters | `200` | — |
| `GET` | `/api/history` | `{total, items[]}` newest first | `200` | — |
| `DELETE` | `/api/history` | clear history | `200 {deleted}` | — |
| `GET` | `/api/health` | liveness probe | `200 {status:"UP"}` | — |

**Start a computer match**

```http
POST /api/game/start
{"mode":"PLAYER_VS_COMPUTER","difficulty":"HARD","playerXName":"You","playerOName":"Computer"}
```

**Make a move** (human is always `X` in PvC)

```http
POST /api/game/{id}/move
{"row":0,"column":0,"player":"X"}
```

**Error envelope** (all failures)

```json
{ "timestamp": "…", "status": 409, "error": "Conflict",
  "message": "Cell (0,0) is already occupied by X",
  "fieldErrors": { "row": "row must be between 0 and 2" } }
```

`GameResponse` returns `id`, `mode`, `difficulty`, `status`, `finished`, `currentPlayer`,
`board` (3×3 of `""`/`"X"`/`"O"`), player names, `winnerName`, `moveCount` and `winningLine`.

## Game rules

- Standard **3×3** board; **X always moves first** (the human plays X in PvC).
- Win = three identical symbols in a row, column or diagonal.
- Draw = all nine cells filled with no line of three.
- Illegal and rejected with **409**: occupied cell, out-of-bounds (`400` if malformed/DTO-invalid),
  wrong player, any move after the game finished.
- **Undo** reverts one move in PvP; in PvC it reverts the computer's reply **and** the human's
  move together. Undo after a finished match is rejected — recorded results are final.
- **Restart** clears the board; names, mode and difficulty persist. A finished match is already
  stored, so a rematch is recorded as its own result.

## AI algorithm explanation

**EASY** — uniform random choice among free cells.

**MEDIUM** — a tactical heuristic applied in order:

1. take any cell that completes a line for the AI,
2. otherwise block the cell that would complete the opponent's line,
3. otherwise prefer the centre, then a random free corner, then any side cell.

**HARD — Minimax with depth-preferred scoring.** From the current position the search
replays every reachable game tree to its terminal state and maximises the AI's score:

| Outcome | Score |
|---------|-------|
| AI wins | `10 − depth` (win sooner = better) |
| opponent wins | `depth − 10` (lose later = better) |
| draw | `0` |

At each ply the AI maximises and the opponent minimises, so the returned move is optimal.
Because TicTacToe is a solved game with perfect play, **HARD can never lose** — against any
human strategy the result is a win or, at worst, a draw. Equal-scoring moves are chosen at
random so openings vary without weakening play. The unit suite proves this by playing 100
randomised games from each side and asserting **zero losses**, plus optimal-vs-optimal
games that always end drawn.

## License

Provided as-is for portfolio and educational use.
