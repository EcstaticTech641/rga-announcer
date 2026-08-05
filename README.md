# rga-announcer

**Version**: `1.0.0-SNAPSHOT`  
**Specification Standard**: ASD-STE100 (Simplified Technical English)  
**Target Environment**: Java 25 | PaperMC 26.2  
**Architecture Standard**: Micro-Companion Architecture (CPMK)

`rga-announcer` is a companion plugin for **Ronlab Game Assistant (RGA)**. It formats chat announcements, displays hover tooltip cards, sends Discord Webhooks, and manages player alert preferences on PaperMC servers.

---

## 1. Description & Minigame Mechanics

The plugin operates as a self-contained CPMK companion module that performs the following tasks:
- **Event Bus Listening**: Listens strictly to CPMK event payloads (`MinigameStartEvent` and `MinigameConcludeEvent`) via `rga-api` without coupling to `rga-core` internals.
- **Interactive Component Formatting**: Formats interactive chat broadcasts with hover cards and clickable action buttons (`[Spectate]`, `[View Stats]`).
- **Contextual World Routing**: Routes rich interactive Adventure components to Hub players and clean single-line plain text to SMP/Creative players.
- **Participant Filtering**: Filters online players so active match participants are not spammed with broadcasts during matches.
- **Discord Webhook Bridge**: Sends non-blocking Discord Webhook embed notifications on match start and conclusion.
- **Alert Preference Storage**: Manages player opt-out settings persisted in `alerts.yml`.
- **Match Session Statistics**: Records match duration, scores, and winners for private `/rga alerts stats <arenaId>` queries.

---

## 2. CPMK Architectural Pillars & Integration Specs

### 2.1 Core Gameplay & Companion-Type Agnostic Design
- **100% Mechanics Retention**: `rga-announcer` preserves all native announcement, opt-out, and match tracking features.
- **Agnostic Event Bus Integration**: Operates independently of `rga-core` internal classes, communicating exclusively through `rga-api` events (`MinigameStartEvent` and `MinigameConcludeEvent`).

### 2.2 Baseline Structure & Scoreboard Provisioning Rules
- **Margin Number Suppression**: Sidebar scoreboards across all CPMK minigames apply PaperMC's `objective.numberFormat(NumberFormat.blank())` on sidebar lines to eliminate default red numbers.
- **Post-Teleport Assignment**: Scoreboard assignment (`player.setScoreboard(...)`) is executed strictly during post-teleport spawn phases to avoid client chunk-loading hangs.
- **Teardown & Cleanup**: On `MinigameConcludeEvent`, player scoreboards are reset (`player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard())`) and temporary objectives are unregistered.

### 2.3 Solo QA Developer Mode (`initialPlayerCount == 1`)
- When a minigame match starts with a single player (`initialPlayerCount == 1`), **Solo QA Developer Mode** is activated automatically.
- In Solo QA Mode, match win conditions freeze so developers and QA testers can continuously test map resets, pedestal/spawn vectors, time limits, fall thresholds, and arena mechanics without premature match conclusion.

---

## 3. Requirements

- **Minecraft Server**: PaperMC 26.2 or newer (`api-version: '26.2'`)
- **Java Version**: Java 25 or newer
- **Core Dependency**: `RonlabGameAssistant` (`com.ronlab:rga-api:1.13.0-SNAPSHOT`) configured under `dependencies.server.RonlabGameAssistant` (`required: true`, `join-classpath: true`)

---

## 4. Setup Directions

Follow these steps to install and configure `rga-announcer`:

1. **Download Plugin**: Build or download `rga-announcer-1.0.0-SNAPSHOT.jar`.
2. **Copy Jar File**: Place `rga-announcer-1.0.0-SNAPSHOT.jar` inside your server `plugins/` directory.
3. **Start Server**: Start the server to generate default configuration files (`config.yml` and `alerts.yml`).
4. **Configure Discord Webhook** *(Optional)*:
   - Open `plugins/RonlabAnnouncer/config.yml`.
   - Set `discord.enabled` to `true`.
   - Insert your Discord Webhook URL into `discord.webhook-url`.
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

discord:
  enabled: false
  webhook-url: "https://discord.com/api/webhooks/YOUR_WEBHOOK_URL"

announcements:
  enable-hub-interactive: true
  enable-smp-plaintext: true
```

### Parameter Reference

- `discord.enabled` (`boolean`): Set to `true` to send Discord Webhook messages. Default is `false`.
- `discord.webhook-url` (`string`): The HTTP URL of your Discord Webhook.
- `announcements.enable-hub-interactive` (`boolean`): Set to `true` to send interactive Adventure components to Hub players. Default is `true`.
- `announcements.enable-smp-plaintext` (`boolean`): Set to `true` to send single-line plain text messages to SMP/Creative players. Default is `true`.

### CPMK Companion Schema Parameters (Arena Reference)
- `pedestal/spawn vectors`: Coordinate vectors defining player spawn locations and winner pedestals.
- `time limits`: Duration limit in seconds for match sessions before automatic conclusion.
- `fall thresholds`: Y-level boundary thresholds triggering void reset or elimination.

---

## 7. Build from Source

### Requirements
- **Java Development Kit (JDK)**: Version 25
- **Apache Maven**: Version 3.9 or newer

### Build Command

Execute this command in the repository root:

```bash
mvn clean package
```

The compiled output file is created at:
`target/rga-announcer-1.0.0-SNAPSHOT.jar`

---

## 8. License

This project is licensed under the Apache License 2.0. See the [LICENSE](LICENSE) file for details.

