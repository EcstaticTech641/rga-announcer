# rga-announcer User & Administrator Guide

**Version**: `1.0.3`  
**Specification Standard**: ASD-STE100 (Simplified Technical English)  
**Target Environment**: Java 25 | PaperMC 26.2  
**Architecture Standard**: Micro-Companion Architecture (CPMK)

This guide provides simple instructions for server administrators and players using `rga-announcer`.

---

## 1. Quick Start for Administrators

Follow these steps to deploy `rga-announcer`:

1. **Verify Requirements**:
   - Ensure the server runs PaperMC version 26.2 or newer (`api-version: '26.2'`).
   - Ensure Java 25 is installed.
   - Ensure `RonlabGameAssistant` (`rga-core`) is installed in the `plugins/` directory.

2. **Install Plugin**:
   - Copy `rga-announcer-1.0.3.jar` to `plugins/`.
   - Start the server.

3. **Configure Settings**:
   - Open `plugins/RonlabAnnouncer/config.yml`.
   - Add target lobby worlds to `scoreboard.allowed-worlds`.
   - Edit announcement toggles or Discord webhook settings.
   - Save the file.

---

## 2. CPMK Event Bus Integration & Scoreboard Guidelines

### 2.1 Event Bus Payload Architecture
`rga-announcer` communicates as a self-contained module strictly over the `rga-api` event bus:
- **`MinigameStartEvent`**: Dispatched by `rga-core` when a minigame match begins. `rga-announcer` listens for this payload to broadcast match start alerts (`[Spectate]`) and trigger Discord webhook notifications.
- **`MinigameConcludeEvent`**: Dispatched by `rga-core` when a minigame concludes. `rga-announcer` listens for this payload to broadcast victory cards (`[View Stats]`), mutate in-memory career stats, log statistics, and trigger Discord webhooks.

### 2.2 Allowed-Worlds Pattern & Scoreboard Rules
When creating or integrating sidebar scoreboards in CPMK minigames:
- **Allowed-Worlds Pattern**: Scoreboard visibility is bound strictly to `PlayerChangedWorldEvent` and `PlayerJoinEvent`, completely eliminating teleport timing race conditions.
- **Dynamic Session World Evaluation**: Dynamic session worlds (`session_<mode>_<timestamp>_<uuid>`) are automatically evaluated as non-hub worlds and unmounted unless explicitly matched in `allowed-worlds` (using exact names or wildcard patterns like `session_hub_*`).
- **Margin Number Suppression**: Use PaperMC's `objective.numberFormat(NumberFormat.blank())` across all sidebar scoreboards to suppress default red margin numbers.
- **Flicker-Free Periodic Ticker**: `ScoreboardTicker` updates sidebar lines every 20 ticks (1.0 second) without unregistering/re-registering Objective instances, skipping players in unrouted dynamic session worlds.
- **Teardown & Cleanup**: On `MinigameConcludeEvent` or transferring to non-allowed worlds, invoke `player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard())`.

---

## 3. Career Stats Caching (`CareerCacheManager`)

`rga-announcer` features a high-performance, non-blocking career stats engine:
- **Async Hydration**: Hydrates player career stats (wins, total games played, favorite game) from `RGAStatsProvider` asynchronously on player join.
- **Instant In-Memory Mutation**: Mutates player career stats instantly upon `MinigameConcludeEvent` for $O(1)$ reads without waiting for database writes.
- **Memory Safety**: Evicts player stats on `PlayerQuitEvent` to prevent memory leaks.

---

## 4. Player Features & Usage

### 4.1 Opting Out of Announcements
Players can turn off announcement alerts at any time.

- Execute command: `/rga alerts`
- Chat message returned: `[Ronlab] Game announcements turned OFF.`
- Execute command again to turn announcements back ON.

### 4.2 Spectating Active Matches
When a minigame starts, players in the Hub receive a message with a green **`[Spectate]`** button.

- Hover over the minigame name to view match details (Mode, Arena, Player Count).
- Click **`[Spectate]`** to execute `/rga spectate <arenaId>` and teleport to the match world.

### 4.3 Viewing Match Statistics
When a minigame concludes, players receive a message with a gold **`[View Stats]`** button.

- Click **`[View Stats]`** (or type `/rga alerts stats <arenaId>`).
- A private match summary card appears in your chat displaying winner, duration, and top player scores.

---

## 5. Configuration Reference (`config.yml`)

### Configuration Parameters
- **`hub-world-name`**: Default hub world identifier.
- **`scoreboard.allowed-worlds`**: Lowercased list of worlds where the Hub sidebar displays (supports exact names and wildcard patterns like `session_hub_*`). Dynamic session worlds (`session_*`) are unmounted by default unless explicitly matched.
- **`scoreboard.title`**: MiniMessage formatted title header for the Hub sidebar.
- **`scoreboard.lines`**: MiniMessage formatted list lines supporting `%player_name%`, `%vault_group%`, `%rga_minigame%`, `%rga_match_state%`, `%rga_stat_total_wins%`, `%rga_stat_games_played%`, `%rga_stat_favorite_game%`, and `%rga_active_lobbies%`.
- **`notifications.first-join-broadcast`**: Public network chat broadcast template when a new player joins for the first time.
- **`notifications.session-welcome`**: Private title, subtitle, and actionbar prompt sent on session first-join.
- **`discord.enabled`**: Enables or disables Discord webhook match notifications (`true` or `false`).
- **`discord.webhook-url`**: HTTP URL for the Discord channel webhook integration.
- **`announcements.enable-hub-interactive`**: Enables rich interactive Adventure components with hover/click options for Hub players.
- **`announcements.enable-smp-plaintext`**: Enables clean single-line text announcements for SMP/Creative world players.

---

## 6. PlaceholderAPI Reference

`rga-announcer` provides non-blocking PlaceholderAPI placeholders:

| Placeholder | Example Output | Description |
| :--- | :--- | :--- |
| `%rga_minigame%` | `Turf Wars` / `Hub` | Name of the player's active minigame or `Hub`. |
| `%rga_arena%` | `turf_map_01` / `Hub` | Name of the active arena world or `Hub`. |
| `%rga_player_count%` | `8` / `0` | Number of participants in the active match. |
| `%rga_match_state%` | `IN_GAME` / `HUB` | Current match state of the player. |
| `%rga_stat_total_wins%` | `42` | Total career minigame wins for the player. |
| `%rga_stat_games_played%` | `85` | Total minigame matches played by the player. |
| `%rga_stat_favorite_game%` | `Turf Wars` | Most played minigame for the player. |
| `%rga_active_lobbies%` | `3` | Total active minigame match instances across the network. |

---

## 7. Troubleshooting & FAQ

### Problem: Scoreboard stays visible in SMP or Minigame worlds.
- **Cause**: Ensure the target world name or wildcard pattern is NOT listed in `scoreboard.allowed-worlds` in `config.yml`. `DisplayManager` automatically unmounts scoreboards for dynamic session worlds (`session_<mode>_<timestamp>_<uuid>`) and any non-allowed worlds.

### Problem: Announcements do not appear in chat.
- **Cause 1**: You executed `/rga alerts` and opted out. Execute `/rga alerts` to turn alerts back ON.
- **Cause 2**: You are participating in an active minigame session. Active players do not receive broadcast spam.

---

## 8. Simple Discord RPC Client Setup Guide

Players can connect their Minecraft launcher client to **Simple Discord RPC** to display live minigame activity on their Discord Rich Presence.

### Step 1: Install Server Dependencies
- Ensure **PlaceholderAPI (PAPI)** is installed on the server plugins directory.
- `rga-announcer` automatically registers the `%rga%` expansion on server startup.

### Step 2: Configure Client Mod
- Install **Simple Discord RPC** on your client (CurseForge / Modrinth / Prism Launcher).
- Open the Simple RPC configuration editor or edit `config.json`:
  ```json
  "Line1": "Playing %rga_minigame%",
  "Line2": "Wins: %rga_stat_total_wins% | %rga_arena% (%rga_player_count% players)"
  ```
