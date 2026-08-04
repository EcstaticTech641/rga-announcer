package com.ronlab.announcer.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.logging.Logger;

/**
 * Handles reading and caching configuration values from config.yml.
 * Provides read-only accessors with safe fallback defaults for missing or malformed entries.
 */
@NullMarked
public class ConfigManager {

    private boolean discordEnabled = false;
    private String discordWebhookUrl = "";
    private boolean hubInteractiveEnabled = true;
    private boolean smpPlaintextEnabled = true;

    private final Logger logger;

    public ConfigManager(Logger logger) {
        this.logger = logger;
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
            this.discordEnabled = config.getBoolean("discord.enabled", false);
        } catch (Throwable t) {
            logger.warning("[rga-announcer] Malformed 'discord.enabled' value in config.yml, defaulting to false.");
            this.discordEnabled = false;
        }

        try {
            String rawUrl = config.getString("discord.webhook-url", "");
            this.discordWebhookUrl = (rawUrl != null) ? rawUrl.trim() : "";
        } catch (Throwable t) {
            logger.warning("[rga-announcer] Malformed 'discord.webhook-url' value in config.yml, defaulting to empty.");
            this.discordWebhookUrl = "";
        }

        try {
            this.hubInteractiveEnabled = config.getBoolean("announcements.enable-hub-interactive", true);
        } catch (Throwable t) {
            logger.warning("[rga-announcer] Malformed 'announcements.enable-hub-interactive' in config.yml, defaulting to true.");
            this.hubInteractiveEnabled = true;
        }

        try {
            this.smpPlaintextEnabled = config.getBoolean("announcements.enable-smp-plaintext", true);
        } catch (Throwable t) {
            logger.warning("[rga-announcer] Malformed 'announcements.enable-smp-plaintext' in config.yml, defaulting to true.");
            this.smpPlaintextEnabled = true;
        }
    }

    private void applyDefaults() {
        this.discordEnabled = false;
        this.discordWebhookUrl = "";
        this.hubInteractiveEnabled = true;
        this.smpPlaintextEnabled = true;
    }

    /**
     * Returns true if Discord webhook integration is enabled.
     */
    public boolean isDiscordEnabled() {
        return discordEnabled;
    }

    /**
     * Returns the configured Discord webhook URL.
     */
    public String getDiscordWebhookUrl() {
        return discordWebhookUrl;
    }

    /**
     * Returns true if interactive announcements are enabled for Hub players.
     */
    public boolean isHubInteractiveEnabled() {
        return hubInteractiveEnabled;
    }

    /**
     * Returns true if subtle plain text announcements are enabled for SMP/Creative players.
     */
    public boolean isSmpPlaintextEnabled() {
        return smpPlaintextEnabled;
    }
}
