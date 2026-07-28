package com.ronlab.announcer;


import com.ronlab.announcer.command.RgaAlertsCommand;
import com.ronlab.announcer.listener.AnnouncerEventListener;
import com.ronlab.announcer.manager.AlertsManager;
import com.ronlab.announcer.stats.SessionStatsManager;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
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

    private @Nullable AlertsManager alertsManager;
    private @Nullable SessionStatsManager statsManager;
    private @Nullable File alertsFile;

    @Override
    public void onEnable() {
        try {
            if (!getDataFolder().exists()) {
                getDataFolder().mkdirs();
            }

            alertsFile = new File(getDataFolder(), "alerts.yml");
            alertsManager = new AlertsManager(getLogger());
            alertsManager.loadFromDisk(alertsFile);

            statsManager = new SessionStatsManager();

            // Register event listener
            getServer().getPluginManager().registerEvents(
                    new AnnouncerEventListener(alertsManager, statsManager, getLogger()),
                    this
            );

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
            if (alertsManager != null && alertsFile != null) {
                alertsManager.saveToDisk(alertsFile);
            }
            if (statsManager != null) {
                statsManager.clearAll();
            }
            getLogger().info("[rga-announcer] RonlabAnnouncer disabled.");
        } catch (Throwable t) {
            getLogger().warning("[rga-announcer] Error during plugin disable: " + t.getMessage());
        }
    }

    public @Nullable AlertsManager getAlertsManager() {
        return alertsManager;
    }

    public @Nullable SessionStatsManager getStatsManager() {
        return statsManager;
    }
}
