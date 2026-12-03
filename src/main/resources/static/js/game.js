/* ==========================================================================
   TicTacToe Arena — gameplay screen
   Talks to the Java REST API: start / move / undo / restart / statistics.
   The server is the single source of truth for board, turn and result.
   ========================================================================== */
(function () {
    "use strict";

    const { $, $$, api, toast, sfx, esc, loadSettings, modeLabel } = window.TTT;

    if (!$("#board")) return; // not on the game page

    const HUMAN = "X";   // the browser always plays X
    const AI = "O";

    const state = {
        gameId: null,
        board: [],
        status: "IN_PROGRESS",
        currentPlayer: "X",
        finished: false,
        winningLine: null,
        mode: "PLAYER_VS_COMPUTER",
        difficulty: null,
        busy: false,
        startedAt: Date.now()
    };

    // ------------------------------------------------------------ session score
    function loadSessionScore() {
        try {
            return JSON.parse(sessionStorage.getItem("ttt.sessionScore")) || { x: 0, o: 0, d: 0 };
        } catch (e) {
            return { x: 0, o: 0, d: 0 };
        }
    }

    function bumpSessionScore(status) {
        const s = loadSessionScore();
        if (status === "X_WON") s.x++;
        else if (status === "O_WON") s.o++;
        else if (status === "DRAW") s.d++;
        sessionStorage.setItem("ttt.sessionScore", JSON.stringify(s));
        paintSessionScore(s);
    }

    function paintSessionScore(s) {
        const score = s || loadSessionScore();
        $("#score-x").textContent = score.x;
        $("#score-o").textContent = score.o;
        $("#score-draws").textContent = score.d;
    }

    // ------------------------------------------------------------- rendering
    function render() {
        // board cells
        $$(".cell").forEach((cell) => {
            const r = Number(cell.dataset.row);
            const c = Number(cell.dataset.col);
            const value = (state.board[r] && state.board[r][c]) || "";
            const hasMark = cell.dataset.value === value;
            cell.dataset.value = value;
            cell.classList.toggle("taken", value !== "");
            cell.classList.toggle("hoverable", value === "" && !state.finished && !state.busy);
            cell.disabled = value !== "" || state.finished || state.busy;
            if (!hasMark) {
                cell.innerHTML = value
                    ? '<span class="mark ' + value.toLowerCase() + '">' + value + "</span>"
                    : "";
            }
            // winning highlight
            const isWinner = state.winningLine &&
                state.winningLine.some((p) => p[0] === r && p[1] === c);
            cell.classList.toggle("winner-cell", Boolean(isWinner));
        });

        renderTurnIndicator();
        renderWinLine();
        updateControls();
    }

    function renderTurnIndicator() {
        const ind = $("#turn-indicator");
        const text = $("#turn-text");
        ind.classList.remove("thinking");

        if (state.finished) {
            if (state.status === "DRAW") {
                ind.innerHTML = '<span class="symbol" style="background:var(--amber);color:#3b2f00;">=</span><span id="turn-text">Draw game</span>';
            } else {
                const winner = state.status === "X_WON" ? "X" : "O";
                ind.innerHTML = '<span class="symbol ' + winner.toLowerCase() + '">' + winner + "</span>" +
                    '<span id="turn-text">' + esc(winnerName()) + " wins!</span>";
            }
            return;
        }

        if (state.busy && state.mode === "PLAYER_VS_COMPUTER" && state.currentPlayer === AI) {
            ind.classList.add("thinking");
            ind.innerHTML = '<span class="symbol o">O</span><span id="turn-text">Computer thinking' +
                '<span class="thinking-dots"><span></span><span></span><span></span></span></span>';
            return;
        }

        const turn = state.currentPlayer;
        const who = state.mode === "PLAYER_VS_COMPUTER" && turn === HUMAN
            ? "Your turn"
            : (state.mode === "PLAYER_VS_COMPUTER" ? "Computer's turn" : turn + "'s turn");
        ind.innerHTML = '<span class="symbol ' + turn.toLowerCase() + '">' + turn + "</span>" +
            '<span id="turn-text">' + who + " (" + turn + ")</span>";
    }

    function winnerName() {
        return state.status === "X_WON" ? state.playerXName : state.playerOName;
    }

    function renderWinLine() {
        const svg = $("#win-line");
        const line = svg.querySelector("line");
        if (!state.winningLine || state.winningLine.length < 3) {
            svg.hidden = true;
            return;
        }
        const wrap = $(".board-wrap");
        const cells = $$(".cell");
        const centers = state.winningLine.map(([r, c]) => {
            const cell = cells.find((el) => Number(el.dataset.row) === r && Number(el.dataset.col) === c);
            const wr = wrap.getBoundingClientRect();
            const cr = cell.getBoundingClientRect();
            return {
                x: ((cr.left - wr.left) + cr.width / 2) / wr.width * 100,
                y: ((cr.top - wr.top) + cr.height / 2) / wr.height * 100
            };
        });
        line.setAttribute("x1", centers[0].x);
        line.setAttribute("y1", centers[0].y);
        line.setAttribute("x2", centers[2].x);
        line.setAttribute("y2", centers[2].y);
        svg.hidden = false;
        // restart the draw animation
        line.style.animation = "none";
        void line.getBoundingClientRect();
        line.style.animation = "";
    }

    function updateControls() {
        const canUndo = !state.busy && state.moveCount > 0 && !state.finished;
        $("#undo-btn").disabled = !canUndo;
        $("#restart-btn").disabled = state.busy;
        $("#move-counter").textContent = (state.moveCount || 0) + " moves";

        const badge = $("#mode-badge");
        badge.textContent = state.mode === "PLAYER_VS_PLAYER"
            ? "PLAYER VS PLAYER"
            : "VS COMPUTER · " + (state.difficulty || "");
        badge.className = "badge " + (state.mode === "PLAYER_VS_PLAYER" ? "" : "cyan");

        const hint = $("#difficulty-hint");
        if (hint) {
            hint.textContent = state.difficulty === "HARD"
                ? " HARD uses the Minimax algorithm and cannot be defeated — a draw is your best result."
                : state.difficulty === "MEDIUM"
                    ? " MEDIUM blocks your threats and takes its wins."
                    : state.difficulty === "EASY" ? " EASY plays randomly." : "";
        }
    }

    function applySnapshot(snap) {
        state.board = snap.board;
        state.status = snap.status;
        state.currentPlayer = snap.currentPlayer;
        state.finished = snap.finished;
        state.winningLine = snap.winningLine;
        state.moveCount = snap.moveCount;
        state.playerXName = snap.playerXName;
        state.playerOName = snap.playerOName;
        state.mode = snap.mode;
        state.difficulty = snap.difficulty;
        render();

        if (state.finished && !state.resultShown) {
            state.resultShown = true;
            onGameFinished();
        }
    }

    // ------------------------------------------------------------- API calls
    async function startGame() {
        const settings = loadSettings();
        const payload = {
            mode: settings.mode,
            difficulty: settings.mode === "PLAYER_VS_COMPUTER" ? settings.difficulty : null,
            playerXName: settings.playerXName || null,
            playerOName: settings.playerOName || null
        };
        setBusy(true, "Starting match…");
        try {
            const snap = await api("/api/game/start", { method: "POST", body: payload });
            state.gameId = snap.id;
            state.resultShown = false;
            applySnapshot(snap);
            $("#label-x-side").textContent = snap.playerXName + " (X)";
            $("#label-o-side").textContent = snap.playerOName + " (O)";
            paintSessionScore();
            refreshScoreboard();
        } catch (e) {
            toast(e.message, "error");
            sfx.error();
            setTimeout(() => (window.location.href = "/"), 1400);
        } finally {
            setBusy(false);
        }
    }

    async function sendMove(row, col) {
        if (state.busy || state.finished) return;
        setBusy(true);
        try {
            const snap = await api("/api/game/" + state.gameId + "/move", {
                method: "POST",
                body: { row: row, column: col, player: HUMAN }
            });
            sfx.move(true);
            applySnapshot(snap);
        } catch (e) {
            sfx.error();
            toast(e.message, "error");
        } finally {
            setBusy(false);
        }
    }

    async function undo() {
        if (state.busy) return;
        setBusy(true);
        try {
            const snap = await api("/api/game/" + state.gameId + "/undo", { method: "POST" });
            state.resultShown = false;
            hideOverlay();
            sfx.undo();
            applySnapshot(snap);
            toast("Move undone", "success");
        } catch (e) {
            sfx.error();
            toast(e.message, "error");
        } finally {
            setBusy(false);
        }
    }

    async function restart() {
        if (state.busy) return;
        setBusy(true);
        try {
            const snap = await api("/api/game/" + state.gameId + "/restart", { method: "POST" });
            state.resultShown = false;
            hideOverlay();
            clearWinHighlight();
            sfx.click();
            applySnapshot(snap);
        } catch (e) {
            sfx.error();
            toast(e.message, "error");
        } finally {
            setBusy(false);
        }
    }

    function clearWinHighlight() {
        $$(".cell").forEach((c) => c.classList.remove("winner-cell"));
        $("#win-line").hidden = true;
    }

    function setBusy(busy, message) {
        state.busy = busy;
        if (message) $("#turn-text") && ($("#turn-text").textContent = message);
        render();
    }

    // ------------------------------------------------------------- scoreboard
    async function refreshScoreboard() {
        try {
            const s = await api("/api/statistics");
            const o = s.overall;
            $("#sb-total").textContent = o.totalGames;
            $("#sb-wins").textContent = o.playerWins;
            $("#sb-opponent").textContent = o.opponentWins;
            $("#sb-draws").textContent = o.draws;
            $("#sb-rate").textContent = o.winPercentage + "%";
            $("#sb-streak").textContent = o.currentStreak + " / " + o.bestStreak;
        } catch (e) {
            /* scoreboard silently keeps previous values */
        }
    }

    // ---------------------------------------------------------------- result
    function onGameFinished() {
        const isPvc = state.mode === "PLAYER_VS_COMPUTER";
        const card = $("#result-card");
        const icon = $("#result-icon");
        const title = $("#result-title");
        const subtitle = $("#result-subtitle");

        card.classList.remove("win", "draw");

        if (state.status === "DRAW") {
            card.classList.add("draw");
            icon.textContent = "=";
            title.textContent = "Draw game";
            subtitle.textContent = "Neither side could land three in a row.";
            sfx.draw();
        } else {
            const winner = state.status === "X_WON" ? "X" : "O";
            const humanWon = winner === HUMAN;
            const celebrate = !isPvc || humanWon;
            if (celebrate) {
                card.classList.add("win");
            }
            icon.textContent = winner;
            icon.style.color = winner === "X" ? "var(--x-color)" : "var(--o-color)";

            if (isPvc) {
                title.textContent = humanWon ? "Victory!" : "Defeat";
                subtitle.textContent = humanWon
                    ? "You outplayed the computer. Nicely done."
                    : esc(winnerName()) + " (the computer) takes the round.";
            } else {
                title.textContent = esc(winnerName()) + " wins!";
                subtitle.textContent = "Player " + winner + " completed three in a row.";
            }

            if (celebrate) {
                sfx.win();
                launchConfetti();
            } else {
                sfx.lose();
            }
        }

        $("#rs-moves").textContent = state.moveCount;
        $("#rs-mode").textContent = modeLabel(state.mode);
        $("#rs-diff").textContent = state.difficulty ? state.difficulty : "—";

        bumpSessionScore(state.status);
        refreshScoreboard();

        setTimeout(() => {
            $("#result-overlay").classList.add("show");
            $("#result-overlay").setAttribute("aria-hidden", "false");
        }, state.status === "DRAW" ? 350 : 750);
    }

    function hideOverlay() {
        $("#result-overlay").classList.remove("show");
        $("#result-overlay").setAttribute("aria-hidden", "true");
    }

    // --------------------------------------------------------------- confetti
    function launchConfetti() {
        const canvas = $("#confetti-canvas");
        const ctx2d = canvas.getContext("2d");
        if (!ctx2d) return;
        canvas.width = window.innerWidth;
        canvas.height = window.innerHeight;

        const colors = ["#8b5cf6", "#22d3ee", "#34d399", "#fbbf24", "#f87171", "#e879f9"];
        const particles = [];
        for (let i = 0; i < 160; i++) {
            particles.push({
                x: canvas.width / 2 + (Math.random() - 0.5) * 160,
                y: canvas.height * 0.32,
                vx: (Math.random() - 0.5) * 13,
                vy: Math.random() * -13 - 3,
                w: 6 + Math.random() * 7,
                h: 8 + Math.random() * 8,
                rot: Math.random() * Math.PI,
                vr: (Math.random() - 0.5) * 0.3,
                color: colors[(Math.random() * colors.length) | 0],
                life: 1
            });
        }

        const started = performance.now();
        function frame(now) {
            const elapsed = now - started;
            ctx2d.clearRect(0, 0, canvas.width, canvas.height);
            particles.forEach((p) => {
                p.vy += 0.32;
                p.x += p.vx;
                p.y += p.vy;
                p.vx *= 0.99;
                p.rot += p.vr;
                if (elapsed > 2200) p.life -= 0.02;
                if (p.life <= 0) return;
                ctx2d.save();
                ctx2d.globalAlpha = Math.max(0, p.life);
                ctx2d.translate(p.x, p.y);
                ctx2d.rotate(p.rot);
                ctx2d.fillStyle = p.color;
                ctx2d.fillRect(-p.w / 2, -p.h / 2, p.w, p.h);
                ctx2d.restore();
            });
            if (elapsed < 3600) {
                requestAnimationFrame(frame);
            } else {
                ctx2d.clearRect(0, 0, canvas.width, canvas.height);
            }
        }
        requestAnimationFrame(frame);
    }

    // ------------------------------------------------------------------ input
    $$(".cell").forEach((cell) => {
        cell.addEventListener("click", () => {
            if (state.busy || state.finished) return;
            if (state.mode === "PLAYER_VS_COMPUTER" && state.currentPlayer === AI) return;
            if (cell.dataset.value) {
                sfx.error();
                toast("That cell is occupied", "error");
                return;
            }
            sendMove(Number(cell.dataset.row), Number(cell.dataset.col));
        });
    });

    $("#undo-btn").addEventListener("click", undo);
    $("#restart-btn").addEventListener("click", restart);
    $("#exit-btn").addEventListener("click", () => {
        sfx.click();
        window.location.href = "/";
    });
    $("#play-again").addEventListener("click", restart);

    window.addEventListener("resize", () => {
        if (state.winningLine) renderWinLine();
    });

    // ------------------------------------------------------------------ start
    document.addEventListener("DOMContentLoaded", startGame);
})();
