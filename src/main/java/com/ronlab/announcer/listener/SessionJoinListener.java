package com.ronlab.announcer.listener;

import com.ronlab.announcer.display.DisplayManager;
import com.ronlab.announcer.manager.NotificationManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.jspecify.annotations.NullMarked;

import java.util.logging.Logger;

/**
 * Event listener that captures PlayerJoinEvent to trigger session welcome titles,
 * async first-ever join public chat announcements, and TabList/Sidebar setup.
 */
@NullMarked
public class SessionJoinListener implements Listener {

    private final NotificationManager notificationManager;
    private final DisplayManager displayManager;
    private final Logger logger;

    public SessionJoinListener(NotificationManager notificationManager, DisplayManager displayManager, Logger logger) {
        this.notificationManager = notificationManager;
        this.displayManager = displayManager;
        this.logger = logger;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerJoin(PlayerJoinEvent event) {
        try {
            if (event == null || event.getPlayer() == null) return;

            // Trigger dual-mode join notifications (session title + first-ever public chat)
            notificationManager.handlePlayerJoin(event.getPlayer());

            // Trigger TabList and Hub sidebar presentation setup
            displayManager.updateHubScoreboardIfInHub(event.getPlayer());
        } catch (Throwable t) {
            logger.warning("[rga-announcer] Exception in SessionJoinListener.onPlayerJoin: " + t.getMessage());
        }
    }
}
