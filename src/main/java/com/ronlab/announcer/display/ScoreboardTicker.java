package com.ronlab.announcer.display;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.jspecify.annotations.NullMarked;

/**
 * Task 1.3: ScoreboardTicker (Flicker-Free Periodic Update)
 * Executes every 20 ticks (1.0 second) to update Hub sidebar scoreboards
 * for online players in allowed worlds without unregistering Objective instances.
 */
@NullMarked
public class ScoreboardTicker extends BukkitRunnable {

    private final DisplayManager displayManager;

    public ScoreboardTicker(DisplayManager displayManager) {
        this.displayManager = displayManager;
    }

    @Override
    public void run() {
        try {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player != null && player.isOnline()) {
                    displayManager.tickHubScoreboard(player);
                }
            }
        } catch (Throwable t) {
            // Ignore execution glitches during server shutdown/reload
        }
    }
}
