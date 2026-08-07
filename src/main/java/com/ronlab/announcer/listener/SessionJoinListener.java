package com.ronlab.announcer.listener;

import com.ronlab.announcer.cache.CareerCacheManager;
import com.ronlab.announcer.display.DisplayManager;
import com.ronlab.announcer.manager.NotificationManager;
import com.ronlab.rga.api.stats.RGAStatsProvider;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Event listener capturing PlayerJoinEvent to trigger session welcome titles,
 * async career stats hydration, first-ever join announcements, and PlayerQuitEvent to evict cache records.
 */
@NullMarked
public class SessionJoinListener implements Listener {

    private final @Nullable Plugin plugin;
    private final NotificationManager notificationManager;
    private final @Nullable DisplayManager displayManager;
    private final @Nullable RGAStatsProvider statsProvider;
    private final @Nullable CareerCacheManager careerCacheManager;
    private final @Nullable Logger logger;
    private final Set<UUID> sessionPlayers = ConcurrentHashMap.newKeySet();

    public SessionJoinListener(NotificationManager notificationManager, DisplayManager displayManager, Logger logger) {
        this(null, notificationManager, displayManager, null, null, logger);
    }

    public SessionJoinListener(Plugin plugin, NotificationManager notificationManager, RGAStatsProvider statsProvider) {
        this(plugin, notificationManager, null, statsProvider, null, null);
    }

    public SessionJoinListener(@Nullable Plugin plugin, NotificationManager notificationManager, @Nullable DisplayManager displayManager, @Nullable RGAStatsProvider statsProvider, @Nullable CareerCacheManager careerCacheManager, @Nullable Logger logger) {
        this.plugin = plugin;
        this.notificationManager = notificationManager;
        this.displayManager = displayManager;
        this.statsProvider = statsProvider;
        this.careerCacheManager = careerCacheManager;
        this.logger = logger;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerJoin(PlayerJoinEvent event) {
        try {
            if (event == null || event.getPlayer() == null) return;
            Player player = event.getPlayer();
            UUID uuid = player.getUniqueId();

            // Task 1.1: Hydrate career stats in memory asynchronously
            if (careerCacheManager != null) {
                careerCacheManager.hydrate(uuid);
            }

            // 1. Uptime Session Welcome (Private Title/Actionbar)
            if (sessionPlayers.add(uuid)) {
                notificationManager.sendSessionWelcome(player);
            }

            // 2. Lifetime First-Ever Join Check & Immediate Profile Seeding
            RGAStatsProvider provider = (statsProvider != null) ? statsProvider : notificationManager.getStatsProvider();
            if (provider != null) {
                provider.playerExists(uuid).thenAccept(exists -> {
                    if (!exists) {
                        // Dispatch public first-join broadcast on main thread
                        if (plugin != null) {
                            Bukkit.getScheduler().runTask(plugin, () -> notificationManager.sendNetworkFirstJoinBroadcast(player));
                        } else {
                            notificationManager.sendNetworkFirstJoinBroadcast(player);
                        }

                        // Seed baseline 'global' profile so future checks return true immediately
                        try {
                            provider.recordMatchResult(uuid, "global", false, 0, 0, "{}");
                        } catch (Throwable t) {
                            if (logger != null) {
                                logger.fine("[rga-announcer] Exception seeding global stats record: " + t.getMessage());
                            }
                        }
                    }
                });
            }

            // 3. TabList and Hub sidebar presentation setup
            if (displayManager != null) {
                displayManager.updateHubScoreboardIfInHub(player);
            }
        } catch (Throwable t) {
            if (logger != null) {
                logger.warning("[rga-announcer] Exception in SessionJoinListener.onPlayerJoin: " + t.getMessage());
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        if (event == null || event.getPlayer() == null) return;
        UUID uuid = event.getPlayer().getUniqueId();
        sessionPlayers.remove(uuid);
        if (careerCacheManager != null) {
            careerCacheManager.evict(uuid);
        }
    }
}
