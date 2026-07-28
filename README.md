# rga-announcer (Ronlab Game Assistant Announcement Companion)

A modern, fail-safe companion plugin for **Ronlab Game Assistant (RGA)** that delivers rich, interactive minigame announcements, hover tooltip cards, player alert preferences, and match statistics summaries on PaperMC servers.

---

## Overview

### **What It Does**
`rga-announcer` listens for RGA lifecycle events (`MinigameStartEvent`, `MinigameConcludeEvent`, `RGAGameRequestConcludeEvent`) and broadcasts formatted, contextual announcements to online players across the server network.

- **Interactive Start Announcements**: Displays minigame type, host player, arena name, an interactive **`[Spectate]`** button (`/rga spectate <arenaId>`), and a hover card showing Mode, Arena, and Player Count.
- **Interactive Conclusion Announcements**: Announces winner name, minigame type, match duration (e.g. `1m 30s`), and an interactive **`[View Stats]`** button (`/rga alerts stats <arenaId>`).
- **Smart Audience Filtering**: Automatically filters out players currently participating in active minigames (to prevent gameplay chat clutter), and formats messages based on player location:
  - **Hub Players**: Receive full interactive Kyori Adventure components (hover cards + click events).
  - **SMP / Creative Players**: Receive a subtle, single-line plain text announcement (e.g., `[Ronlab] A Spleef match just started.`).
- **Player Opt-Out System**: Allows players to toggle announcement alerts on or off via `/rga alerts` (or `/rga alerts toggle`), persisting choices to `alerts.yml`.
- **Private Match Summary**: Clicking `[View Stats]` displays a private, detailed match statistics summary in chat.

---

## Architecture & System Design

```
rga-announcer (com.ronlab.announcer)
├── RonlabAnnouncer          → Plugin lifecycle & Paper BasicCommand registration
├── manager/
│   └── AlertsManager        → Thread-safe Set<UUID> opt-out storage & alerts.yml persistence
├── stats/
│   └── SessionStatsManager  → Session start timestamps & TTL-bound match stats caching (max 50, 1h TTL)
├── formatter/
│   └── AnnouncementFormatter→ Kyori Adventure component builder & null-safe formatters
├── listener/
│   └── AnnouncerEventListener → Listens to RGA events with audience filtering & try-catch error boundaries
└── command/
    └── RgaAlertsCommand     → Implements Paper's BasicCommand interface for /rga alerts
```

---

## Technical Baseline

| Parameter | Value / Requirement | Rationale |
| :--- | :--- | :--- |
| **Java Baseline** | Java 25 (`bytecode target 25`) | Platform standardization |
| **Server Target** | Paper 26.2+ | Modern Paper API & Kyori Adventure compatibility |
| **RGA API Baseline** | `com.ronlab:rga-api:1.13.0-SNAPSHOT` | Access to minigame lifecycle events |
| **Plugin Meta** | `load: BEFORE`, `join-classpath: true` | Ensures core API classloader visibility |
| **Command Framework** | `io.papermc.paper.command.brigadier.BasicCommand` | Complies with modern Paper command standards |

---

## Commands & Permissions

### Commands

| Command | Usage | Description |
| :--- | :--- | :--- |
| `/rga alerts` | `/rga alerts [toggle]` | Toggles game announcement broadcasts for the executing player. |
| `/rga alerts stats` | `/rga alerts stats <arenaId>` | Views detailed private match statistics for a recent game session. |

> [!NOTE]
> `/rga-alerts` is also registered as an alias.

### Permissions

| Node | Description | Default |
| :--- | :--- | :--- |
| `rga.alerts` | Allows toggling alerts and viewing match stats (`/rga alerts`). | `true` (all players) |
| `rga.alerts.admin` | Wildcard administrative control for announcer features. | `op` |

---

## Rules of Engagement & Fail Safety

1. **Pure Presentation**: Handles chat formatting, hover tooltips, and click events only. Does not alter game state, player locations, or inventories.
2. **Robust Exception Handling**: All Kyori Adventure component building and event processing logic is wrapped in `try-catch` blocks. If an event payload has null or malformed data, it fails silently to the console logger and never throws an unhandled exception back to the Paper event dispatcher.
3. **Zero Core Modifications**: Decoupled from RGA Core, integrating exclusively via the `rga-api` module.
4. **Memory Leak Prevention**: `SessionStatsManager` includes automatic TTL eviction and capacity bounds to keep memory bounded during long server uptimes.

---

## Building from Source

### Requirements
- **Java**: 25 or later
- **Maven**: 3.9 or later
- **RGA API**: `com.ronlab:rga-api:1.13.0-SNAPSHOT` installed in local Maven repository or available via build path.

### Build Command
```bash
mvn clean package
```

The output JAR will be generated at `target/rga-announcer-1.0.0-SNAPSHOT.jar`. Place this JAR in your server's `plugins/` directory.

---

## License

See [LICENSE](LICENSE) file in repository.
