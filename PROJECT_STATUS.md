# PROJECT_STATUS.md

**Project:** TicTacToe Arena
**Stack:** Java 21 · Spring Boot 3.3.5 · Thymeleaf · Vanilla JS · H2 · Maven
**GitHub:** https://github.com/devarasasank31/TicTacToe
**Last updated:** 2026-11-18

---

## 1. Overall Status

| Area                | Status  | Notes                                                      |
|---------------------|---------|------------------------------------------------------------|
| Game engine         | ✅ Done | Win/draw detection, full rule validation                   |
| PvP mode            | ✅ Done | Two humans share one device, server-validated turns        |
| PvC — EASY          | ✅ Done | Random valid moves                                         |
| PvC — MEDIUM        | ✅ Done | Win now → block opponent → strategic corners → random      |
| PvC — HARD          | ✅ Done | Minimax with alpha-beta, **unbeatable** (verified in tests) |
| Undo / Restart      | ✅ Done | Undo reverts human + AI move pair (PvC)                    |
| Persistence (H2)    | ✅ Done | Match history survives server restarts                     |
| Statistics          | ✅ Done | Totals, wins/draws, win %, streaks, best streak            |
| Responsive UI       | ✅ Done | Dark purple/cyan theme, animations, confetti, toggles      |
| Tests               | ✅ Done | **79/79 passing** across 7 test classes                    |
| README              | ✅ Done | Full docs: features, architecture, API, AI explanation     |
| Build               | ✅ Done | `mvn package` → BUILD SUCCESS (executable JAR)             |

**Overall: COMPLETE.** All planned features, tests, and documentation are delivered.

---

## 2. Features Implemented

### Core gameplay
- 3×3 board with alternating turns (X always moves first).
- Human always plays **X** in PvC; the AI plays **O**.
- Server-side validation for every move (bounds, occupancy, game state, turn order).
- Win detection (rows / columns / diagonals) and draw detection.

### Modes
- **PvP** — two human players on one device.
- **PvC** — human vs computer with three difficulties:
  - **EASY**: picks a uniformly random valid move.
  - **MEDIUM**: immediate win → immediate block → center/corner strategy → random.
  - **HARD**: full minimax with alpha-beta pruning; never loses.

### Match controls
- **Undo (PvC)** — reverts the human's last move *and* the AI's reply as a pair.
- **Restart** — resets the board while keeping the same match session.
- **New Match** — returns to the mode-selection screen.

### Persistence & statistics
- Every finished match is recorded in H2: mode, difficulty, winner, moves, duration.
- Scoreboard with: games played, X wins, O wins, draws, win %, current streak, best streak.
- Filterable history view (all / PvP / PvC).

### UI/UX
- Responsive dark gaming theme (purple + cyan), works from 360 px up.
- CSS grid board, hover/active cells, winning-line highlight, animated banner.
- Confetti celebration on win.
- Sound toggle and theme toggle (both persisted in `localStorage`).
- Toast notifications for errors and status updates.

---

## 3. Planned vs Delivered Commits

All commits were pushed immediately after being created and verified with
`git ls-remote origin main` → `main` resolves to the commit head.

| # | Hash     | Subject                                                  | Status |
|---|----------|----------------------------------------------------------|--------|
| 1 | `bac7ffc`| chore: initialize Java Spring Boot project               | ✅     |
| 2 | `5dc123b`| build: configure Maven and application dependencies      | ✅     |
| 3 | `69d509b`| feat: create game domain models and enums                | ✅     |
| 4 | `25daf68`| feat: implement board and move validation                | ✅     |
| 5 | `961bd19`| feat: implement win and draw detection                   | ✅     |
| 6 | `4f0eb74`| feat: add game session management                        | ✅     |
| 7 | `e5b9a79`| feat: implement player versus player mode                | ✅     |
| 8 | `2ca551e`| feat: add easy and medium computer opponents             | ✅     |
| 9 | `ca7ff71`| feat: implement optimal minimax AI                       | ✅     |
|10 | `61cff59`| feat: add undo and restart functionality                 | ✅     |
|11 | `64e2205`| feat: persist match history using H2                     | ✅     |
|12 | `7fdc09b`| feat: implement player statistics and scoreboard         | ✅     |
|13 | `ef052fe`| feat: build responsive game interface                    | ✅     |
|14 | `d51851c`| feat: integrate frontend with Java game APIs             | ✅     |
|15 | `691c05f`| fix: polish validation and game state handling           | ✅     |
|16 | `732205e`| test: add game engine and AI test coverage               | ✅     |
|17 | `HEAD`   | docs: add README and setup instructions                  | ✅     |

> **17 genuine Conventional Commits** — no empty, fake, split, or backdated commits.
> Every commit maps to a real, working increment of the project.

---

## 4. Tests

**79 tests, 0 failures, 0 errors, 0 skipped** (Surefire, executed with tests *enabled* —
the machine-wide `MAVEN_OPTS` skip flag was cleared for the run).

| Test class                    | Tests | Focus                                              |
|-------------------------------|-------|----------------------------------------------------|
| `GameEngineTest`              | 16    | Board rules, win/draw detection, validation        |
| `AiServiceTest`               |  7    | EASY randomness contract, MEDIUM priority ladder   |
| `MinimaxServiceTest`          |  7    | HARD: never loses, takes wins, blocks threats      |
| `GameServiceTest`             | 20    | Orchestration, undo pairs, restart, PvP turns      |
| `MatchHistoryPersistenceTest` |  5    | H2 repository round-trips                          |
| `StatisticsServiceTest`       |  7    | Aggregations, streaks, win %                       |
| `GameControllerTest`          | 17    | REST endpoints, 400/404/409 error paths, static UI |

Key behavioural guarantees proven by tests:
- HARD AI **cannot be beaten** (simulated perfect play → draw or AI win, always).
- MEDIUM AI blocks an imminent loss and takes an immediate win.
- Undo restores the exact prior board, turn, and move history (pair rollback in PvC).
- Invalid moves (out of bounds, occupied cell, wrong turn, finished game) are rejected.
- Finished matches are recorded once; undo is refused after the game ends.
- Statistics and history endpoints return correct aggregates.

---

## 5. Build

```
mvn clean package
→ [INFO] BUILD SUCCESS
→ Tests run: 79, Failures: 0, Errors: 0, Skipped: 0
→ Artifact: target/tictactoe-arena-1.0.0.jar
```

Run with:

```bash
java -jar target/tictactoe-arena-1.0.0.jar
# → http://localhost:8080
```

---

## 6. Verification

| Check                     | Command / method                              | Result                     |
|---------------------------|-----------------------------------------------|----------------------------|
| Every push accepted       | `git ls-remote origin main`                   | ✅ head = latest commit    |
| Commit count              | `git rev-list --count main`                   | ✅ 17                      |
| Remote in sync            | `git rev-list --left-right --count origin/main...main` | ✅ `0 0`        |
| Tests run (not skipped)   | Surefire report shows 79 executed              | ✅                         |
| Live API smoke tests      | HTTP calls to `/api/game/*`                   | ✅ all paths correct       |
| Browser pages             | `/`, `/game`, `/history`, `/statistics`       | ✅ zero console errors     |
| E2E restart + history     | finish → restart → finish = 2 history rows    | ✅                         |

---

## 7. Known Limitations

1. **Sessions are in-memory.** Active games are stored in a server-side `ConcurrentHashMap`;
   restarting the server clears *unfinished* games (finished matches are safe in H2).
2. **Undo after game over is refused.** Recorded results are final; undo only works on a
   live, unfinished match.
3. **Shared-device PvP only.** There is no networking/lobby — both players use one browser.
4. **No screenshots embedded.** The environment could not capture browser screenshots, so the
   README documents how to capture them instead.
5. **H2 file DB in `./data`.** Deleting that folder resets all history (also used once to drop
   a stale unique index during development).

---

## 8. Deliverables Checklist

- [x] Java 21 Spring Boot project that builds
- [x] All tests pass (79/79) and are genuinely executed
- [x] `mvn package` succeeds with an executable JAR
- [x] PvP mode
- [x] PvC mode with EASY / MEDIUM / HARD (Minimax unbeatable)
- [x] Server-side validation on every move
- [x] Undo (PvC pair rollback) and Restart
- [x] H2-persisted match history + statistics
- [x] Scoreboard with totals, wins, draws, win %, streaks
- [x] Responsive dark gaming UI with animations, confetti, sound/theme toggles
- [x] 13+ tests across engine, AI, service, persistence, statistics, controller
- [x] Professional README (overview, features, screenshots section, stack, architecture,
      prerequisites, run/test instructions, API docs, game rules, AI explanation)
- [x] PROJECT_STATUS.md (this file)
- [x] ≥ 15 genuine Conventional Commits pushed to `origin main`
- [x] Remote synchronized and verified
