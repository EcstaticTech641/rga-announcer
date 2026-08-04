# rga-announcer

**Version**: `1.0.0-SNAPSHOT`  
**Specification Standard**: ASD-STE100 (Simplified Technical English)

`rga-announcer` is a companion plugin for **Ronlab Game Assistant (RGA)**. It formats chat announcements, displays hover tooltip cards, sends Discord Webhooks, and manages player alert preferences on PaperMC servers.

---

## 1. Description

The plugin performs the following tasks:
- Listens to minigame lifecycle events from `rga-api`.
- Formats interactive chat messages with hover cards and clickable buttons (`[Spectate]`, `[View Stats]`).
- Filters online players to prevent chat spam during active matches.
- Routes interactive components to Hub players and plain text to SMP/Creative players.
- Sends non-blocking Discord Webhook embed notifications.
- Manages player opt-out settings and saves data to `alerts.yml`.

---

## 2. Requirements

- **Minecraft Server**: PaperMC 26.2 or newer
- **Java Version**: Java 25 or newer
- **Core Dependency**: `RonlabGameAssistant` (`com.ronlab:rga-api:1.13.0-SNAPSHOT`)

---

## 3. Setup Directions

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

## 4. Commands and Permissions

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

## 5. Configuration File (`config.yml`)

```yaml
# rga-announcer configuration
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

---

## 6. Build from Source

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

## 7. License

This project is licensed under the Apache License 2.0. See the [LICENSE](LICENSE) file for details.
