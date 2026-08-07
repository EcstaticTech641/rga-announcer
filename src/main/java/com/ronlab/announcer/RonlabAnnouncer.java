package com.ronlab.announcer;

import com.ronlab.announcer.cache.CareerCacheManager;
import com.ronlab.announcer.command.RgaAlertsCommand;
import com.ronlab.announcer.config.ConfigManager;
import com.ronlab.announcer.discord.DiscordWebhookBridge;
import com.ronlab.announcer.display.DisplayManager;
import com.ronlab.announcer.display.ScoreboardTicker;
import com.ronlab.announcer.listener.AnnouncerEventListener;
import com.ronlab.announcer.listener.SessionJoinListener;
import com.ronlab.announcer.manager.AlertsManager;
import com.ronlab.announcer.manager.NotificationManager;
import com.ronlab.announcer.papi.RGAPlaceholderExpansion;
import com.ronlab.announcer.papi.SessionStateRegistry;
import com.ronlab.announcer.stats.SessionStatsManager;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.util.List;

/**
 * Main plugin class for RonlabAnnouncer.
 */
@NullMarked
public class RonlabAnnouncer extends JavaPlugin {

    private @Nullable ConfigManager configManager;
    private @Nullable AlertsManager alertsManager;
    private @Nullable SessionStatsManager statsManager;
    private @Nullable DiscordWebhookBridge discordBridge;
    private @Nullable DisplayManager displayManager;
    private @Nullable NotificationManager notificationManager;
    private @Nullable SessionStateRegistry stateRegistry;
    private @Nullable CareerCacheManager careerCacheManager;
    private @Nullable ScoreboardTicker scoreboardTicker;
    private @Nullable RGAPlaceholderExpansion placeholderExpansion;
    private @Nullable File alertsFile;

    @Override
    public void onEnable() {
        try {
            if (!getDataFolder().exists()) {
                getDataFolder().mkdirs();
            }

            // Save default config.yml if missing
            saveDefaultConfig();

            // Load configuration
            configManager = new ConfigManager(getLogger());
            configManager.loadFromConfig(getConfig());

            // Initialize Discord webhook bridge
            discordBridge = new DiscordWebhookBridge(configManager, getLogger());

            // Initialize alerts.yml storage
            alertsFile = new File(getDataFolder(), "alerts.yml");
            alertsManager = new AlertsManager(getLogger());
            alertsManager.loadFromDisk(alertsFile);

            statsManager = new SessionStatsManager();
            careerCacheManager = new CareerCacheManager(getLogger());
            stateRegistry = new SessionStateRegistry();

            // Initialize DisplayManager & NotificationManager with cache and state registry
            displayManager = new DisplayManager(this, configManager, null, careerCacheManager, stateRegistry, getLogger());
            notificationManager = new NotificationManager(this, alertsManager, statsManager, configManager, discordBridge, getLogger());

            // Start ScoreboardTicker for 20-tick periodic flicker-free sidebar updates
            scoreboardTicker = new ScoreboardTicker(displayManager);
            scoreboardTicker.runTaskTimer(this, 20L, 20L);

            // Register minigame event listener
            getServer().getPluginManager().registerEvents(
                    new AnnouncerEventListener(alertsManager, statsManager, configManager, discordBridge, displayManager, notificationManager, stateRegistry, careerCacheManager, getLogger()),
                    this
            );

            // Register display manager world change listener
            getServer().getPluginManager().registerEvents(displayManager, this);

            // Register session join listener
            getServer().getPluginManager().registerEvents(
                    new SessionJoinListener(this, notificationManager, displayManager, null, careerCacheManager, getLogger()),
                    this
            );

            // Soft dependency check for PlaceholderAPI
            if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
                try {
                    placeholderExpansion = new RGAPlaceholderExpansion(stateRegistry, careerCacheManager);
                    placeholderExpansion.register();
                    getLogger().info("[rga-announcer] PlaceholderAPI detected! Registered %rga_minigame%, %rga_arena%, %rga_player_count%, %rga_match_state%, %rga_stat_total_wins%, %rga_stat_games_played%, %rga_stat_favorite_game%, %rga_active_lobbies%.");
                } catch (Throwable t) {
                    getLogger().warning("[rga-announcer] Failed to register PlaceholderAPI expansion: " + t.getMessage());
                }
            } else {
                getLogger().info("[rga-announcer] PlaceholderAPI soft dependency not detected; expansion skipped. Internal session tracking remains active.");
            }

            // Register BasicCommand via Paper LifecycleManager
            final AlertsManager finalAlertsManager = alertsManager;
            final SessionStatsManager finalStatsManager = statsManager;

            getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
                try {
                    Commands registrar = event.registrar();
                    RgaAlertsCommand command = new RgaAlertsCommand(finalAlertsManager, finalStatsManager, getLogger());
                    registrar.register("rga-alerts", "Toggle or view RGA announcement alerts", List.of("alerts"), command);
                } catch (Throwable t) {
                    getLogger().warning("[rga-announcer] Failed to register Brigadier command: " + t.getMessage());
                }
            });

            getLogger().info("[rga-announcer] RonlabAnnouncer successfully enabled!");
        } catch (Throwable t) {
            getLogger().severe("[rga-announcer] Critical error enabling RonlabAnnouncer: " + t.getMessage());
        }
    }

    @Override
    public void onDisable() {
        try {
            if (scoreboardTicker != null) {
                try {
                    scoreboardTicker.cancel();
                } catch (Throwable t) {
                    // Ignore cancel errors on shutdown
                }
            }
            if (careerCacheManager != null) {
                careerCacheManager.clearAll();
            }
            if (alertsManager != null && alertsFile != null) {
                alertsManager.saveToDisk(alertsFile);
            }
            if (statsManager != null) {
                statsManager.clearAll();
            }
            if (notificationManager != null) {
                notificationManager.clearSessionData();
            }
            if (stateRegistry != null) {
                stateRegistry.clearAll();
            }
            if (placeholderExpansion != null) {
                try {
                    placeholderExpansion.unregister();
                } catch (Throwable t) {
                    // Ignore unregister errors
                }
            }
            if (discordBridge != null) {
                discordBridge.shutdown();
            }
            getLogger().info("[rga-announcer] RonlabAnnouncer disabled.");
        } catch (Throwable t) {
            getLogger().warning("[rga-announcer] Error during plugin disable: " + t.getMessage());
        }
    }

    public @Nullable ConfigManager getConfigManager() {
        return configManager;
    }

    public @Nullable AlertsManager getAlertsManager() {
        return alertsManager;
    }

    public @Nullable SessionStatsManager getStatsManager() {
        return statsManager;
    }

    public @Nullable DiscordWebhookBridge getDiscordBridge() {
        return discordBridge;
    }

    public @Nullable DisplayManager getDisplayManager() {
        return displayManager;
    }

    public @Nullable NotificationManager getNotificationManager() {
        return notificationManager;
    }

    public @Nullable SessionStateRegistry getStateRegistry() {
        return stateRegistry;
    }

    public @Nullable CareerCacheManager getCareerCacheManager() {
        return careerCacheManager;
    }
}
