/* ==========================================================================
   TicTacToe Arena — shared frontend runtime
   Settings, theme, sound, toasts and the landing / history / statistics pages.
   Vanilla JavaScript only — no frameworks, no build step.
   ========================================================================== */
(function () {
    "use strict";

    // ------------------------------------------------------------------ utils
    const $ = (sel, root) => (root || document).querySelector(sel);
    const $$ = (sel, root) => Array.from((root || document).querySelectorAll(sel));

    const DEFAULTS = {
        mode: "PLAYER_VS_COMPUTER",
        difficulty: "MEDIUM",
        playerXName: "",
        playerOName: "",
        sound: true,
        theme: "dark"
    };

    function loadSettings() {
        try {
            const raw = localStorage.getItem("ttt.settings");
            return raw ? Object.assign({}, DEFAULTS, JSON.parse(raw)) : Object.assign({}, DEFAULTS);
        } catch (e) {
            return Object.assign({}, DEFAULTS);
        }
    }

    function saveSettings(patch) {
        const next = Object.assign(loadSettings(), patch || {});
        localStorage.setItem("ttt.settings", JSON.stringify(next));
        return next;
    }

    // ------------------------------------------------------------------ theme
    function applyTheme(theme) {
        document.documentElement.setAttribute("data-theme", theme);
        $$(".switch#theme-switch").forEach((el) => {
            el.classList.toggle("on", theme === "light");
            el.setAttribute("aria-checked", String(theme === "light"));
        });
    }

    function toggleTheme() {
        const next = loadSettings().theme === "light" ? "dark" : "light";
        saveSettings({ theme: next });
        applyTheme(next);
    }

    // ------------------------------------------------------------------ sound
    let audioCtx = null;
    function ctx() {
        if (!audioCtx) {
            const AC = window.AudioContext || window.webkitAudioContext;
            if (AC) audioCtx = new AC();
        }
        return audioCtx;
    }

    function tone(freq, duration, type, volume, delay) {
        const ac = ctx();
        if (!ac) return;
        const t0 = ac.currentTime + (delay || 0);
        const osc = ac.createOscillator();
        const gain = ac.createGain();
        osc.type = type || "sine";
        osc.frequency.setValueAtTime(freq, t0);
        gain.gain.setValueAtTime(0.0001, t0);
        gain.gain.exponentialRampToValueAtTime(volume || 0.12, t0 + 0.015);
        gain.gain.exponentialRampToValueAtTime(0.0001, t0 + duration);
        osc.connect(gain).connect(ac.destination);
        osc.start(t0);
        osc.stop(t0 + duration + 0.05);
    }

    const sfx = {
        enabled: () => loadSettings().sound,
        click() {
            if (!this.enabled()) return;
            tone(440, 0.06, "triangle", 0.08);
        },
        move(isX) {
            if (!this.enabled()) return;
            tone(isX ? 520 : 660, 0.1, "sine", 0.14);
        },
        win() {
            if (!this.enabled()) return;
            [523, 659, 784, 1047].forEach((f, i) => tone(f, 0.22, "triangle", 0.14, i * 0.12));
        },
        lose() {
            if (!this.enabled()) return;
            [392, 330, 262].forEach((f, i) => tone(f, 0.24, "sawtooth", 0.08, i * 0.14));
        },
        draw() {
            if (!this.enabled()) return;
            [440, 415].forEach((f, i) => tone(f, 0.2, "sine", 0.1, i * 0.16));
        },
        error() {
            if (!this.enabled()) return;
            tone(160, 0.16, "square", 0.07);
        },
        undo() {
            if (!this.enabled()) return;
            tone(620, 0.07, "triangle", 0.1);
            tone(420, 0.09, "triangle", 0.1, 0.07);
        }
    };

    function applySoundSwitch() {
        const on = loadSettings().sound;
        const sw = $("#sound-toggle");
        if (sw) {
            sw.classList.toggle("on", on);
            sw.setAttribute("aria-checked", String(on));
        }
    }

    // ----------------------------------------------------------------- toasts
    function toast(message, type) {
        const stack = $("#toast-stack");
        if (!stack) return;
        const el = document.createElement("div");
        el.className = "toast" + (type ? " " + type : "");
        el.textContent = message;
        stack.appendChild(el);
        setTimeout(() => {
            el.classList.add("out");
            setTimeout(() => el.remove(), 320);
        }, 3200);
    }

    // -------------------------------------------------------------------- api
    async function api(path, options) {
        const opts = Object.assign({ method: "GET" }, options || {});
        if (opts.body && typeof opts.body !== "string") {
            opts.headers = Object.assign({ "Content-Type": "application/json" }, opts.headers);
            opts.body = JSON.stringify(opts.body);
        }
        const res = await fetch(path, opts);
        let data = null;
        try {
            data = await res.json();
        } catch (e) {
            /* no body */
        }
        if (!res.ok) {
            const err = new Error((data && data.message) || ("Request failed (" + res.status + ")"));
            err.status = res.status;
            err.data = data;
            throw err;
        }
        return data;
    }

    // ------------------------------------------------------------- formatting
    function fmtDate(iso) {
        if (!iso) return "—";
        try {
            return new Date(iso).toLocaleString(undefined, {
                day: "2-digit", month: "short", year: "numeric",
                hour: "2-digit", minute: "2-digit"
            });
        } catch (e) {
            return iso;
        }
    }

    function modeLabel(mode) {
        return mode === "PLAYER_VS_PLAYER" ? "PvP" : "PvC";
    }

    function resultBadge(result) {
        if (result === "VICTORY" || result === "X_WON") return ["green", "Victory"];
        if (result === "DEFEAT" || result === "O_WON") return ["red", "Defeat"];
        if (result === "DRAW") return ["amber", "Draw"];
        return ["", result || "—"];
    }

    // ============================================================ LANDING PAGE
    function initLanding() {
        if (!$("#setup")) return;

        const settings = loadSettings();

        // mode selection
        const modeBtns = $$(".mode-option");
        function selectMode(mode) {
            modeBtns.forEach((b) => b.classList.toggle("selected", b.dataset.mode === mode));
            const pvc = mode === "PLAYER_VS_COMPUTER";
            $("#difficulty-block").style.display = pvc ? "" : "none";
            $("#label-x").textContent = pvc ? "Your name (X)" : "Player X name";
            $("#label-o").textContent = pvc ? "Opponent name (O)" : "Player O name";
            $("#name-x").placeholder = pvc ? "You" : "Player X";
            $("#name-o").placeholder = pvc ? "Computer" : "Player O";
            $("#setup-summary").textContent = pvc
                ? "You play X and move first — the AI answers as O."
                : "Two players share this screen — X moves first.";
            saveSettings({ mode: mode });
        }
        modeBtns.forEach((b) => b.addEventListener("click", () => {
            sfx.click();
            selectMode(b.dataset.mode);
        }));

        // difficulty pills
        $$(".pill[data-difficulty]").forEach((p) => p.addEventListener("click", () => {
            sfx.click();
            $$(".pill[data-difficulty]").forEach((x) => x.classList.remove("selected"));
            p.classList.add("selected");
            saveSettings({ difficulty: p.dataset.difficulty });
        }));

        // restore persisted choices
        selectMode(settings.mode);
        $$(".pill[data-difficulty]").forEach((p) =>
            p.classList.toggle("selected", p.dataset.difficulty === settings.difficulty));
        $("#name-x").value = settings.playerXName || "";
        $("#name-o").value = settings.playerOName || "";
        $("#name-x").addEventListener("change", () => saveSettings({ playerXName: $("#name-x").value }));
        $("#name-o").addEventListener("change", () => saveSettings({ playerOName: $("#name-o").value }));

        // start
        $("#start-game").addEventListener("click", () => {
            sfx.click();
            saveSettings({
                playerXName: $("#name-x").value.trim(),
                playerOName: $("#name-o").value.trim()
            });
            window.location.href = "/game";
        });

        // overview stats
        refreshOverview();
        refreshRecent();
    }

    async function refreshOverview() {
        try {
            const stats = await api("/api/statistics");
            const o = stats.overall;
            const set = (k, v) => {
                const el = $('[data-stat="' + k + '"]');
                if (el) el.textContent = v;
            };
            set("total", o.totalGames);
            set("wins", o.playerWins);
            set("losses", o.opponentWins);
            set("draws", o.draws);
            set("rate", o.winPercentage + "%");
            set("streak", o.bestStreak);
        } catch (e) {
            /* overview stays at zeros */
        }
    }

    async function refreshRecent() {
        const host = $("#recent-matches");
        if (!host) return;
        try {
            const data = await api("/api/history");
            const items = (data.items || []).slice(0, 5);
            if (!items.length) return;
            host.innerHTML = items.map((m, i) => {
                const [cls, label] = resultBadge(m.result);
                return (
                    '<div class="list-row" style="animation-delay:' + i * 0.05 + 's">' +
                    '<div><div class="names">' + esc(m.playerXName) + " vs " + esc(m.playerOName) + "</div>" +
                    '<div class="meta">' + modeLabel(m.gameMode) +
                    (m.difficulty ? " · " + m.difficulty : "") +
                    " · " + m.moveCount + " moves · " + fmtDate(m.playedAt) + "</div></div>" +
                    '<div style="text-align:right;"><span class="badge ' + cls + '">' + label + "</span>" +
                    '<div class="meta" style="margin-top:4px;">Winner: ' + esc(m.winnerName) + "</div></div></div>"
                );
            }).join("");
        } catch (e) {
            /* leave empty state */
        }
    }

    function esc(s) {
        return String(s == null ? "" : s)
            .replace(/&/g, "&amp;").replace(/</g, "&lt;")
            .replace(/>/g, "&gt;").replace(/"/g, "&quot;");
    }

    // =========================================================== HISTORY PAGE
    function initHistory() {
        const body = $("#history-body");
        if (!body) return;
        loadHistory();

        $("#clear-history").addEventListener("click", async () => {
            if (!window.confirm("Delete ALL match history? This cannot be undone.")) return;
            try {
                const res = await api("/api/history", { method: "DELETE" });
                toast("Cleared " + res.deleted + " matches", "success");
                loadHistory();
            } catch (e) {
                toast(e.message, "error");
            }
        });
    }

    async function loadHistory() {
        const body = $("#history-body");
        try {
            const data = await api("/api/history");
            const items = data.items || [];
            $("#history-count").textContent = items.length;
            $("#history-empty").hidden = items.length > 0;
            $("#history-table").style.display = items.length ? "" : "none";
            body.innerHTML = items.map((m) => {
                const [cls, label] = resultBadge(m.result);
                return "<tr>" +
                    '<td class="mono">' + esc(String(m.matchId).slice(0, 8)) + "</td>" +
                    "<td>" + modeLabel(m.gameMode) + "</td>" +
                    "<td>" + esc(m.playerXName) + " (X) vs " + esc(m.playerOName) + " (O)</td>" +
                    "<td><strong>" + esc(m.winnerName) + "</strong></td>" +
                    "<td>" + (m.difficulty ? m.difficulty : "—") + "</td>" +
                    '<td><span class="badge ' + cls + '">' + label + "</span></td>" +
                    "<td>" + m.moveCount + "</td>" +
                    '<td class="mono">' + fmtDate(m.playedAt) + "</td>" +
                    "</tr>";
            }).join("");
        } catch (e) {
            toast("Could not load history: " + e.message, "error");
        }
    }

    // ======================================================= STATISTICS PAGE
    function initStatistics() {
        if (!$("#ov-total")) return;
        loadStatistics();

        $("#reset-stats").addEventListener("click", async () => {
            if (!window.confirm("Reset ALL statistics counters? This cannot be undone.")) return;
            try {
                await api("/api/statistics", { method: "DELETE" });
                toast("Statistics reset", "success");
                loadStatistics();
            } catch (e) {
                toast(e.message, "error");
            }
        });
    }

    async function loadStatistics() {
        try {
            const s = await api("/api/statistics");
            fillRow("#ov", s.overall, true);
            fillRow("#pvp", s.byMode.PLAYER_VS_PLAYER, false);
            fillRow("#pvc", s.byMode.PLAYER_VS_COMPUTER, false);
        } catch (e) {
            toast("Could not load statistics: " + e.message, "error");
        }
    }

    function fillRow(prefix, row, isOverall) {
        if (!row) return;
        const set = (id, v) => {
            const el = $(prefix + "-" + id);
            if (el) el.textContent = v;
        };
        set("total", row.totalGames);
        set("wins", row.playerWins);
        set("opponent", row.opponentWins);
        set("draws", row.draws);
        set("rate", row.winPercentage + "%");
        set("best", row.bestStreak);
        if (isOverall) set("streak", row.currentStreak);
    }

    // ========================================================== GLOBAL WIRING
    function initGlobal() {
        applyTheme(loadSettings().theme);
        applySoundSwitch();

        $$("#theme-toggle").forEach((b) => b.addEventListener("click", () => {
            toggleTheme();
            sfx.click();
        }));

        const themeSwitch = $("#theme-switch");
        if (themeSwitch) themeSwitch.addEventListener("click", () => {
            toggleTheme();
            sfx.click();
        });

        const soundToggle = $("#sound-toggle");
        if (soundToggle) soundToggle.addEventListener("click", () => {
            const next = !loadSettings().sound;
            saveSettings({ sound: next });
            applySoundSwitch();
            if (next) sfx.click();
        });

        const soundBtn = $("#sound-btn");
        if (soundBtn) soundBtn.addEventListener("click", () => {
            const next = !loadSettings().sound;
            saveSettings({ sound: next });
            if (next) sfx.click();
            toast("Sound " + (next ? "enabled" : "muted"));
        });

        const resetHome = $("#reset-stats-home");
        if (resetHome) resetHome.addEventListener("click", async () => {
            if (!window.confirm("Reset ALL statistics counters?")) return;
            try {
                await api("/api/statistics", { method: "DELETE" });
                toast("Statistics reset", "success");
                refreshOverview();
            } catch (e) {
                toast(e.message, "error");
            }
        });
    }

    // --------------------------------------------------------------- bootstrap
    document.addEventListener("DOMContentLoaded", () => {
        initGlobal();
        initLanding();
        initHistory();
        initStatistics();
    });

    // shared surface for game.js
    window.TTT = {
        $, $$, api, toast, sfx, esc,
        loadSettings, saveSettings, applyTheme,
        fmtDate, modeLabel, resultBadge
    };
})();
