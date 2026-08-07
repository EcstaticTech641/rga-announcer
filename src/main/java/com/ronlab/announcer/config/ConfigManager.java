package com.ronlab.announcer.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Handles reading and caching configuration values from config.yml.
 * Provides read-only accessors with safe fallback defaults for missing or malformed entries.
 * Stores allowed worlds in a lowercase Set for O(1) case-insensitive lookups.
 */
@NullMarked
public class ConfigManager {

    private String hubWorldName = "world_hub";
    private String scoreboardTitle = "<gradient:#FF5555:#FFAA00><bold>RONLAB NETWORK</bold></gradient>";
    private Set<String> allowedWorlds = Set.of("world_hub", "hub", "lobby");
    private List<String> scoreboardLines = List.of(
            "<gray>----------------------</gray>",
            "<white>Player:</white> <yellow>%player_name%</yellow>",
            "<white>Rank:</white> <green>%vault_group%</green>",
            "",
            "<white>Minigame:</white> <gold>%rga_minigame%</gold>",
            "<white>Status:</white> <aqua>%rga_match_state%</aqua>",
            "<gray>----------------------</gray>",
            "<yellow>play.ronlab.site</yellow>"
    );

    private String firstJoinBroadcast = "<gold>[Ronlab]</gold> <yellow><player></yellow> joined Ronlab for the first time! Welcome!";
    private String sessionWelcomeTitle = "<gold>Welcome Back!</gold>";
    private String sessionWelcomeSubtitle = "<yellow>Opening menu with your RGA Compass...</yellow>";
    private String sessionWelcomeActionbar = "<gray>Type <yellow>/rga alerts</yellow> to toggle broadcast preferences.</gray>";

    private boolean discordEnabled = false;
    private String discordWebhookUrl = "";
    private boolean hubInteractiveEnabled = true;
    private boolean smpPlaintextEnabled = true;

    private final Logger logger;

    public ConfigManager(Logger logger) {
        this.logger = logger;
    }

    /**
     * Reloads configuration from the provided Bukkit plugin instance.
     */
    public void reload(@Nullable Plugin plugin) {
        if (plugin != null) {
            try {
                plugin.saveDefaultConfig();
                plugin.reloadConfig();
                loadFromConfig(plugin.getConfig());
            } catch (Throwable t) {
                logger.warning("[rga-announcer] Exception reloading configuration: " + t.getMessage());
            }
        }
    }

    /**
     * Loads parameters from the given FileConfiguration, applying safe fallbacks if errors occur.
     *
     * @param config the Bukkit FileConfiguration object
     */
    public void loadFromConfig(@Nullable FileConfiguration config) {
        if (config == null) {
            logger.warning("[rga-announcer] Configuration provided was null, applying default fallbacks.");
            applyDefaults();
            return;
        }

        try {
            String hub = config.getString("hub-world-name", "world_hub");
            this.hubWorldName = (hub != null && !hub.isBlank()) ? hub.trim() : "world_hub";
        } catch (Throwable t) {
            this.hubWorldName = "world_hub";
        }

        try {
            String title = config.getString("scoreboard.title", scoreboardTitle);
            this.scoreboardTitle = (title != null && !title.isBlank()) ? title : scoreboardTitle;
        } catch (Throwable t) {
            this.scoreboardTitle = "<gradient:#FF5555:#FFAA00><bold>RONLAB NETWORK</bold></gradient>";
        }

        try {
            List<String> worlds = config.getStringList("scoreboard.allowed-worlds");
            if (worlds != null && !worlds.isEmpty()) {
                this.allowedWorlds = worlds.stream().map(String::toLowerCase).collect(Collectors.toSet());
            } else {
                this.allowedWorlds = Set.of("world_hub", "hub", "lobby");
            }
        } catch (Throwable t) {
            logger.warning("[rga-announcer] Malformed 'scoreboard.allowed-worlds' in config.yml, applying defaults.");
            this.allowedWorlds = Set.of("world_hub", "hub", "lobby");
        }

        try {
            List<String> lines = config.getStringList("scoreboard.lines");
            if (lines != null && !lines.isEmpty()) {
                this.scoreboardLines = lines;
            }
        } catch (Throwable t) {
            logger.warning("[rga-announcer] Malformed 'scoreboard.lines' in config.yml, applying defaults.");
        }

        try {
            String fjb = config.getString("notifications.first-join-broadcast", firstJoinBroadcast);
            this.firstJoinBroadcast = (fjb != null && !fjb.isBlank()) ? fjb : firstJoinBroadcast;
        } catch (Throwable t) {
            this.firstJoinBroadcast = "<gold>[Ronlab]</gold> <yellow><player></yellow> joined Ronlab for the first time! Welcome!";
        }

        try {
            String swt = config.getString("notifications.session-welcome.title", sessionWelcomeTitle);
            this.sessionWelcomeTitle = (swt != null) ? swt : sessionWelcomeTitle;
        } catch (Throwable t) {
            this.sessionWelcomeTitle = "<gold>Welcome Back!</gold>";
        }

        try {
            String sws = config.getString("notifications.session-welcome.subtitle", sessionWelcomeSubtitle);
            this.sessionWelcomeSubtitle = (sws != null) ? sws : sessionWelcomeSubtitle;
        } catch (Throwable t) {
            this.sessionWelcomeSubtitle = "<yellow>Opening menu with your RGA Compass...</yellow>";
        }

        try {
            String swa = config.getString("notifications.session-welcome.actionbar", sessionWelcomeActionbar);
            this.sessionWelcomeActionbar = (swa != null) ? swa : sessionWelcomeActionbar;
        } catch (Throwable t) {
            this.sessionWelcomeActionbar = "<gray>Type <yellow>/rga alerts</yellow> to toggle broadcast preferences.</gray>";
        }

        try {
            this.discordEnabled = config.getBoolean("discord.enabled", false);
        } catch (Throwable t) {
            this.discordEnabled = false;
        }

        try {
            String rawUrl = config.getString("discord.webhook-url", "");
            this.discordWebhookUrl = (rawUrl != null) ? rawUrl.trim() : "";
        } catch (Throwable t) {
            this.discordWebhookUrl = "";
        }

        try {
            this.hubInteractiveEnabled = config.getBoolean("announcements.enable-hub-interactive", true);
        } catch (Throwable t) {
            this.hubInteractiveEnabled = true;
        }

        try {
            this.smpPlaintextEnabled = config.getBoolean("announcements.enable-smp-plaintext", true);
        } catch (Throwable t) {
            this.smpPlaintextEnabled = true;
        }
    }

    private void applyDefaults() {
        this.hubWorldName = "world_hub";
        this.scoreboardTitle = "<gradient:#FF5555:#FFAA00><bold>RONLAB NETWORK</bold></gradient>";
        this.allowedWorlds = Set.of("world_hub", "hub", "lobby");
        this.firstJoinBroadcast = "<gold>[Ronlab]</gold> <yellow><player></yellow> joined Ronlab for the first time! Welcome!";
        this.sessionWelcomeTitle = "<gold>Welcome Back!</gold>";
        this.sessionWelcomeSubtitle = "<yellow>Opening menu with your RGA Compass...</yellow>";
        this.sessionWelcomeActionbar = "<gray>Type <yellow>/rga alerts</yellow> to toggle broadcast preferences.</gray>";
        this.discordEnabled = false;
        this.discordWebhookUrl = "";
        this.hubInteractiveEnabled = true;
        this.smpPlaintextEnabled = true;
    }

    public String getHubWorldName() {
        return hubWorldName;
    }

    public String getScoreboardTitle() {
        return scoreboardTitle;
    }

    public Set<String> getAllowedWorlds() {
        return allowedWorlds;
    }

    public List<String> getScoreboardLines() {
        return scoreboardLines;
    }

    public String getFirstJoinBroadcast() {
        return firstJoinBroadcast;
    }

    public String getSessionWelcomeTitle() {
        return sessionWelcomeTitle;
    }

    public String getSessionWelcomeSubtitle() {
        return sessionWelcomeSubtitle;
    }

    public String getSessionWelcomeActionbar() {
        return sessionWelcomeActionbar;
    }

    public boolean isDiscordEnabled() {
        return discordEnabled;
    }

    public String getDiscordWebhookUrl() {
        return discordWebhookUrl;
    }

    public boolean isHubInteractiveEnabled() {
        return hubInteractiveEnabled;
    }

    public boolean isSmpPlaintextEnabled() {
        return smpPlaintextEnabled;
    }
}
