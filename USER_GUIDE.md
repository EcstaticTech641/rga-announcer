# rga-announcer User & Administrator Guide

**Version**: `1.0.0-SNAPSHOT`  
**Specification Standard**: ASD-STE100 (Simplified Technical English)

This guide provides simple instructions for server administrators and players using `rga-announcer`.

---

## 1. Quick Start for Administrators

Follow these steps to deploy `rga-announcer`:

1. **Verify Requirements**:
   - Ensure the server runs PaperMC version 26.2 or newer.
   - Ensure Java 25 is installed.
   - Ensure `RonlabGameAssistant` (`rga-plugin`) is installed in the `plugins/` directory.

2. **Install Plugin**:
   - Copy `rga-announcer-1.0.0-SNAPSHOT.jar` to `plugins/`.
   - Start the server.

3. **Configure Settings**:
   - Open `plugins/RonlabAnnouncer/config.yml`.
   - Edit announcement toggles or Discord webhook settings.
   - Save the file.

---

## 2. Player Features & Usage

### 2.1 Opting Out of Announcements
Players can turn off announcement alerts at any time.

- Execute command: `/rga alerts`
- Chat message returned: `[Ronlab] Game announcements turned OFF.`
- Execute command again to turn announcements back ON.

### 2.2 Spectating Active Matches
When a minigame starts, players in the Hub receive a message with a green **`[Spectate]`** button.

- Hover over the minigame name to view match details (Mode, Arena, Player Count).
- Click **`[Spectate]`** to execute `/rga spectate <arenaId>` and teleport to the match world.

### 2.3 Viewing Match Statistics
When a minigame concludes, players receive a message with a gold **`[View Stats]`** button.

- Click **`[View Stats]`** (or type `/rga alerts stats <arenaId>`).
- A private match summary card appears in your chat displaying winner, duration, and top player scores.

---

## 3. Discord Webhook Setup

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

## 4. Troubleshooting & FAQ

### Problem: Announcements do not appear in chat.
- **Cause 1**: You executed `/rga alerts` and opted out. Execute `/rga alerts` to turn alerts back ON.
- **Cause 2**: You are participating in an active minigame session. Active players do not receive broadcast spam.
- **Cause 3**: `announcements.enable-hub-interactive` or `enable-smp-plaintext` is set to `false` in `config.yml`.

### Problem: Discord Webhook messages are not sending.
- **Cause 1**: `discord.enabled` is set to `false`.
- **Cause 2**: `discord.webhook-url` is empty or invalid.
