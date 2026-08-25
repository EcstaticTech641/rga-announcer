# rga-announcer

**Version**: `1.0.3`  
**Specification Standard**: ASD-STE100 (Simplified Technical English)  
**Target Environment**: Java 25 | PaperMC 26.2  
**Architecture Standard**: Micro-Companion Architecture (CPMK)

`rga-announcer` is a companion plugin for **Ronlab Game Assistant (RGA)**. It formats chat announcements, displays hover tooltip cards, sends Discord Webhooks, manages player alert preferences, and provides non-blocking career stats caching & dynamic scoreboards on PaperMC servers.

---

## 1. Description & Minigame Mechanics

The plugin operates as a self-contained CPMK companion module that performs the following tasks:
- **Event Bus Listening**: Listens strictly to CPMK event payloads (`MinigameStartEvent` and `MinigameConcludeEvent`) via `rga-api` without coupling to `rga-core` internals.
- **Interactive Component Formatting**: Formats interactive chat broadcasts with hover cards and clickable action buttons (`[Spectate]`, `[View Stats]`).
- **Contextual World Routing & Allowed-Worlds Scoreboards**: Mounts Hub sidebars exclusively in whitelisted `allowed-worlds` (supporting exact names and wildcard patterns like `session_hub_*`), evaluated deterministically on PaperMC `PlayerChangedWorldEvent`. Automatically identifies and unmounts scoreboards in dynamic session worlds (`session_<mode>_<timestamp>_<uuid>`).
- **Flicker-Free Scoreboard Ticker**: Updates sidebar lines every 20 ticks (1.0 second) without unregistering/re-registering Objective instances.
- **Non-Blocking Career Stats Cache (`CareerCacheManager`)**: Hydrates wins, games played, and favorite minigames asynchronously on join and mutates in-memory instantly on match conclusion for $O(1)$ reads.
- **Participant Filtering**: Filters online players so active match participants are not spammed with broadcasts during matches.
- **Discord Webhook Bridge**: Sends non-blocking Discord Webhook embed notifications on match start and conclusion.
- **Alert Preference Storage**: Manages player opt-out settings persisted in `alerts.yml`.
- **Match Session Statistics**: Records match duration, scores, and winners for private `/rga alerts stats <arenaId>` queries.

---

## 2. CPMK Architectural Pillars & Integration Specs

### 2.1 Core Gameplay & Companion-Type Agnostic Design
- **100% Mechanics Retention**: `rga-announcer` preserves all native announcement, opt-out, career stats, and match tracking features.
- **Agnostic Event Bus Integration**: Operates independently of `rga-core` internal classes, communicating exclusively through `rga-api` events (`MinigameStartEvent` and `MinigameConcludeEvent`).

### 2.2 Allowed-Worlds Pattern & Scoreboard Provisioning Rules
- **Allowed-Worlds Pattern**: Scoreboard visibility is bound strictly to `PlayerChangedWorldEvent` and `PlayerJoinEvent`, completely eliminating teleport timing race conditions.
- **Dynamic Session World Evaluation**: Dynamically generated session worlds (`session_<mode>_<timestamp>_<uuid>`) are automatically evaluated as non-hub worlds and unmounted unless explicitly matched in `scoreboard.allowed-worlds`.
- **Margin Number Suppression**: Sidebar scoreboards across all CPMK minigames apply PaperMC's `objective.numberFormat(NumberFormat.blank())` on sidebar lines to eliminate default red numbers.
- **Flicker-Free Periodic Refresh**: Line text changes are applied directly to objective score names without unregistering objective slots. `ScoreboardTicker` ignores dynamic session worlds unless explicitly routed.
- **Teardown & Cleanup**: On `MinigameConcludeEvent` or transferring to non-allowed worlds, player scoreboards are reset (`player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard())`).

### 2.3 Solo QA Developer Mode (`initialPlayerCount == 1`)
- When a minigame match starts with a single player (`initialPlayerCount == 1`), **Solo QA Developer Mode** is activated automatically.
- In Solo QA Mode, match win conditions freeze so developers and QA testers can continuously test map resets, pedestal/spawn vectors, time limits, fall thresholds, and arena mechanics without premature match conclusion.

---

## 3. Requirements

- **Minecraft Server**: PaperMC 26.2 or newer (`api-version: '26.2'`)
- **Java Version**: Java 25 or newer
- **Core Dependency**: `RonlabGameAssistant` (`com.ronlab:rga-api:1.13.1`) configured under `dependencies.server.RonlabGameAssistant` (`required: true`, `join-classpath: true`)

---

## 4. Setup Directions

Follow these steps to install and configure `rga-announcer`:

1. **Download Plugin**: Build or download `rga-announcer-1.0.3.jar`.
2. **Copy Jar File**: Place `rga-announcer-1.0.3.jar` inside your server `plugins/` directory.
3. **Start Server**: Start the server to generate default configuration files (`config.yml` and `alerts.yml`).
4. **Configure Allowed Worlds & Discord Webhook** *(Optional)*:
   - Open `plugins/RonlabAnnouncer/config.yml`.
   - Add target lobby world names to `scoreboard.allowed-worlds`.
   - Set `discord.enabled` to `true` and insert your Webhook URL into `discord.webhook-url`.
5. **Verify Installation**: Execute `/rga alerts` in-game to verify command responsiveness.

---

## 5. Commands and Permissions

### Commands

| Command | Syntax | Function |
| :--- | :--- | :--- |
| `/rga alerts` | `/rga alerts [toggle]` | Toggles announcement alerts for the executing player. |
| `/rga alerts stats` | `/rga alerts stats <arenaId>` | Displays private match statistics summary. |

### Permissions

| Permission Node | Description | Default Access |
| :--- | :--- | :--- |
| `rga.alerts` | Grants access to `/rga alerts` toggle and stats commands. | `true` (All Players) |
| `rga.alerts.admin` | Grants administrative control for announcer operations. | `op` (Operators) |

---

## 6. Configuration Schema (`config.yml`)

```yaml
# ==============================================================================
# RonlabAnnouncer Configuration Schema (PaperMC 26.2 / CPMK Standard)
# ==============================================================================

# Hub World Identifier - Default hub world name
hub-world-name: "world_hub"

# Dynamic Scoreboard Text (MiniMessage / Adventure Supported)
scoreboard:
  title: "<gradient:#FF5555:#FFAA00><bold>RONLAB NETWORK</bold></gradient>"
  allowed-worlds:
    - "world_hub"
    - "hub"
    - "lobby"
  lines:
    - "<gray>----------------------</gray>"
    - "<white>Player:</white> <yellow>%player_name%</yellow>"
    - "<white>Rank:</white> <green>%vault_group%</green>"
    - ""
    - "<white>Wins:</white> <gold>%rga_stat_total_wins%</gold>"
    - "<white>Played:</white> <aqua>%rga_stat_games_played%</aqua>"
    - "<white>Favorite:</white> <green>%rga_stat_favorite_game%</green>"
    - "<gray>----------------------</gray>"
    - "<yellow>play.ronlab.site</yellow>"

# Broadcast & Welcome Notifications
notifications:
  first-join-broadcast: "<prefix> <yellow><player></yellow> joined Ronlab for the first time! Welcome!"
  session-welcome:
    title: "<gold>Welcome Back!</gold>"
    subtitle: "<yellow>Opening menu with your RGA Compass...</yellow>"
    actionbar: "<gray>Type <yellow>/rga alerts</yellow> to toggle broadcast preferences.</gray>"

# Discord Webhook Settings
discord:
  enabled: true
  webhook-url: "https://discord.com/api/webhooks/YOUR_WEBHOOK_URL"
```

### Parameter Reference

- `hub-world-name` (`string`): The default Hub world name.
- `scoreboard.allowed-worlds` (`list`): Lowercased list of worlds where the Hub sidebar displays (supports exact names and wildcard patterns like `session_hub_*`). Dynamically spawned session worlds (`session_*`) are unmounted by default unless explicitly matched. All other worlds unmount the sidebar.
- `scoreboard.title` (`string`): MiniMessage formatted title for the Hub sidebar.
- `scoreboard.lines` (`list`): MiniMessage lines supporting `%player_name%`, `%vault_group%`, `%rga_minigame%`, `%rga_match_state%`, `%rga_stat_total_wins%`, `%rga_stat_games_played%`, `%rga_stat_favorite_game%`, and `%rga_active_lobbies%`.
- `notifications.first-join-broadcast` (`string`): Public network chat broadcast template when a new player joins for the first time.
- `notifications.session-welcome` (`object`): Private title, subtitle, and actionbar prompt sent on session first-join.
- `discord.enabled` (`boolean`): Set to `true` to send Discord Webhook messages. Default is `false`.
- `discord.webhook-url` (`string`): The HTTP URL of your Discord Webhook.

---

## 7. PlaceholderAPI & Simple Discord RPC Integration

`rga-announcer` provides an optional soft dependency integration with **PlaceholderAPI (PAPI)** to expose dynamic minigame session and career stats placeholders.

### Exposed Placeholders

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

## 8. Build from Source

### Requirements
- **Java Development Kit (JDK)**: Version 25
- **Apache Maven**: Version 3.9 or newer

### Build Command

Execute this command in the repository root:

```bash
mvn clean package
```

The compiled output file is created at:
`target/rga-announcer-1.0.3.jar`

---

## 9. License

This project is licensed under the Apache License 2.0. See the [LICENSE](LICENSE) file for details.
