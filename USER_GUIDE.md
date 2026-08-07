# rga-announcer User & Administrator Guide

**Version**: `1.0.2`  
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
   - Copy `rga-announcer-1.0.2.jar` to `plugins/`.
   - Start the server.

3. **Configure Settings**:
   - Open `plugins/RonlabAnnouncer/config.yml`.
   - Edit announcement toggles or Discord webhook settings.
   - Save the file.

---

## 2. CPMK Event Bus Integration & Scoreboard Guidelines

### 2.1 Event Bus Payload Architecture
`rga-announcer` communicates as a self-contained module strictly over the `rga-api` event bus:
- **`MinigameStartEvent`**: Dispatched by `rga-core` when a minigame match begins. `rga-announcer` listens for this payload to broadcast match start alerts (`[Spectate]`) and trigger Discord webhook notifications.
- **`MinigameConcludeEvent`**: Dispatched by `rga-core` when a minigame concludes. `rga-announcer` listens for this payload to broadcast victory cards (`[View Stats]`), log statistics, and trigger Discord webhooks.

### 2.2 Scoreboard & Player Handling Rules
When creating or integrating sidebar scoreboards in CPMK minigames:
- **Margin Number Suppression**: Use PaperMC's `objective.numberFormat(NumberFormat.blank())` across all sidebar scoreboards to suppress default red margin numbers.
- **Post-Teleport Assignment**: Assign scoreboards (`player.setScoreboard(scoreboard)`) strictly during post-teleport spawn phases to avoid client chunk-loading hangs.
- **Teardown & Cleanup**: On `MinigameConcludeEvent`, invoke `player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard())` and unregister temporary scoreboard objectives.

---

## 3. Solo QA Developer Mode (`initialPlayerCount == 1`)

Server administrators and QA testers can run minigame testing in single-player mode:

- **Activation**: Triggers automatically whenever `initialPlayerCount == 1` at match start.
- **Freeze Win Conditions**: Standard minigame victory and conclude conditions are frozen during Solo QA Mode.
- **Continuous QA Testing**: Allows single developers to continuously test arena features, map resets, pedestal/spawn vectors, fall thresholds, time limits, and minigame mechanics without premature match termination.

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
- **`hub-world-name`**: The target Hub world name (e.g. `"world_hub"`) where the network sidebar scoreboard is mounted. Non-hub worlds completely unmount the sidebar.
- **`scoreboard.title`**: MiniMessage formatted title header for the Hub sidebar.
- **`scoreboard.lines`**: MiniMessage formatted list lines for the Hub sidebar supporting `%player_name%`, `%vault_group%`, `%rga_minigame%`, and `%rga_match_state%`.
- **`notifications.first-join-broadcast`**: Public network chat broadcast template when a new player joins for the first time.
- **`notifications.session-welcome`**: Private title, subtitle, and actionbar prompt sent on session first-join.
- **`discord.enabled`**: Enables or disables Discord webhook match notifications (`true` or `false`).
- **`discord.webhook-url`**: HTTP URL for the Discord channel webhook integration.
- **`announcements.enable-hub-interactive`**: Enables rich interactive Adventure components with hover/click options for Hub players.
- **`announcements.enable-smp-plaintext`**: Enables clean single-line text announcements for SMP/Creative world players.

### Arena Schema Parameters (Companion Reference)
- **`pedestal/spawn vectors`**: X, Y, Z coordinates defining spawn positions and winner pedestal locations.
- **`time limits`**: Maximum duration in seconds before automatic match conclusion.
- **`fall thresholds`**: Y-level boundary coordinates that trigger player void resets or elimination.

---

## 6. Discord Webhook Setup

Follow these steps to route minigame announcements to a Discord channel:

1. Open Discord channel settings.
2. Select **Integrations** -> **Webhooks** -> **New Webhook**.
3. Copy the Webhook URL.
4. Open `plugins/RonlabAnnouncer/config.yml`.
5. Set `discord.enabled` to `true`.
6. Paste the URL into `discord.webhook-url`:
   ```yaml
   discord:
     enabled: true
     webhook-url: "https://discord.com/api/webhooks/1234567890/EXAMPLE_TOKEN"
   ```
7. Restart the server or reload the plugin.

---

## 7. Troubleshooting & FAQ

### Problem: Announcements do not appear in chat.
- **Cause 1**: You executed `/rga alerts` and opted out. Execute `/rga alerts` to turn alerts back ON.
- **Cause 2**: You are participating in an active minigame session. Active players do not receive broadcast spam.
- **Cause 3**: `announcements.enable-hub-interactive` or `enable-smp-plaintext` is set to `false` in `config.yml`.

### Problem: Discord Webhook messages are not sending.
- **Cause 1**: `discord.enabled` is set to `false`.
- **Cause 2**: `discord.webhook-url` is empty or invalid.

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
  "Line2": "Arena: %rga_arena% (%rga_player_count% players)"
  ```

### Step 3: Available Placeholders
- `%rga_minigame%`: Shows `Turf Wars`, `Spleef`, or `Hub` when idle.
- `%rga_arena%`: Shows current arena map name or `Hub`.
- `%rga_player_count%`: Displays number of players in match.
- `%rga_match_state%`: Displays `IN_GAME` or `HUB`.


