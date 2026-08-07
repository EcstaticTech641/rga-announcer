package com.ronlab.announcer.display;

import com.ronlab.rga.api.event.MinigameConcludeEvent;
import com.ronlab.rga.api.event.MinigameStartEvent;
import com.ronlab.rga.api.stats.RGAStatsProvider;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Manages TabList presentation, Hub sidebar scoreboards, and delayed post-teleport scoreboard unmounting.
 * Enforces PaperMC's objective.numberFormat(NumberFormat.blank()) on sidebar objectives to suppress margin numbers.
 */
@NullMarked
public class DisplayManager {

    private final JavaPlugin plugin;
    private final Logger logger;
    private @Nullable RGAStatsProvider injectedStatsProvider;

    public DisplayManager(JavaPlugin plugin, Logger logger) {
        this.plugin = plugin;
        this.logger = logger;
    }

    public DisplayManager(JavaPlugin plugin, @Nullable RGAStatsProvider statsProvider, Logger logger) {
        this.plugin = plugin;
        this.injectedStatsProvider = statsProvider;
        this.logger = logger;
    }

    /**
     * Retrieves the RGAStatsProvider service asynchronously/lazily with a fallback guard.
     * Wrapped in requireNonNullElseGet to prevent NullPointerExceptions if rga-core is uninstalled or late-bound.
     */
    public @Nullable RGAStatsProvider getStatsProvider() {
        if (injectedStatsProvider != null) {
            return injectedStatsProvider;
        }
        try {
            RegisteredServiceProvider<RGAStatsProvider> provider = Bukkit.getServicesManager().getRegistration(RGAStatsProvider.class);
            if (provider != null) {
                return provider.getProvider();
            }
        } catch (Throwable t) {
            logger.fine("[rga-announcer] RGAStatsProvider registration look-up failed: " + t.getMessage());
        }
        return null;
    }

    /**
     * Renders TabList header and footer for a player.
     * Uses Adventure Component APIs and safe fallback text if RGAStatsProvider is null.
     */
    public void updateTabList(Player player) {
        if (player == null || !player.isOnline()) return;

        Component header = Component.text("✦ ", NamedTextColor.GOLD)
                .append(Component.text("RONLAB NETWORK", NamedTextColor.YELLOW, TextDecoration.BOLD))
                .append(Component.text(" ✦", NamedTextColor.GOLD));

        RGAStatsProvider provider = getStatsProvider();
        Component statsFooter;
        if (provider != null) {
            statsFooter = Component.text("Stats Engine: ", NamedTextColor.GRAY)
                    .append(Component.text("Active", NamedTextColor.GREEN));
        } else {
            statsFooter = Component.text("Stats Engine: ", NamedTextColor.GRAY)
                    .append(Component.text("Unavailable", NamedTextColor.RED));
        }

        Component footer = Component.text("Online: ", NamedTextColor.GRAY)
                .append(Component.text(Bukkit.getOnlinePlayers().size(), NamedTextColor.AQUA))
                .append(Component.text(" | ", NamedTextColor.DARK_GRAY))
                .append(statsFooter);

        player.sendPlayerListHeaderAndFooter(header, footer);
    }

    /**
     * Renders or updates the Hub sidebar scoreboard for a player.
     * Applies objective.numberFormat(NumberFormat.blank()) to eliminate legacy red numbers.
     */
    public void setupHubScoreboard(Player player) {
        if (player == null || !player.isOnline()) return;
        if (!isHubWorld(player.getWorld())) return;

        ScoreboardManager manager = Bukkit.getScoreboardManager();
        Scoreboard board = manager.getNewScoreboard();

        Component title = Component.text("✦ ", NamedTextColor.GOLD)
                .append(Component.text("RONLAB LOBBY", NamedTextColor.YELLOW, TextDecoration.BOLD))
                .append(Component.text(" ✦", NamedTextColor.GOLD));

        Objective objective = board.registerNewObjective("rga_hub", Criteria.DUMMY, title);
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);

        // Enforce PaperMC number format blank to suppress legacy red numbers on sidebar
        try {
            objective.numberFormat(NumberFormat.blank());
        } catch (Throwable t) {
            logger.fine("[rga-announcer] Could not apply NumberFormat.blank(): " + t.getMessage());
        }

        RGAStatsProvider provider = getStatsProvider();
        String statsStatus = (provider != null) ? "Active" : "Unavailable";
        NamedTextColor statsColor = (provider != null) ? NamedTextColor.GREEN : NamedTextColor.RED;

        List<Component> lines = List.of(
                Component.text(" ", NamedTextColor.WHITE),
                Component.text("Welcome, ", NamedTextColor.GRAY).append(Component.text(player.getName(), NamedTextColor.WHITE)),
                Component.text("  ", NamedTextColor.WHITE),
                Component.text("Status: ", NamedTextColor.GRAY).append(Component.text("In Hub", NamedTextColor.AQUA)),
                Component.text("Stats Engine: ", NamedTextColor.GRAY).append(Component.text(statsStatus, statsColor)),
                Component.text("   ", NamedTextColor.WHITE),
                Component.text("Play: ", NamedTextColor.GRAY).append(Component.text("/rga spectate", NamedTextColor.YELLOW)),
                Component.text("Alerts: ", NamedTextColor.GRAY).append(Component.text("/rga alerts", NamedTextColor.GOLD)),
                Component.text("    ", NamedTextColor.WHITE),
                Component.text("ronlab.com", NamedTextColor.DARK_GRAY)
        );

        for (int i = 0; i < lines.size(); i++) {
            int score = lines.size() - i;
            String lineName = "line_" + score;
            objective.getScore(lineName).customName(lines.get(i));
            objective.getScore(lineName).setScore(score);
        }

        player.setScoreboard(board);
    }

    /**
     * Handles scoreboard unmounting strictly 1-2 ticks post-teleport on MinigameStartEvent.
     * Scheduled on the main thread via Bukkit.getScheduler().runTaskLater(...) to prevent client chunk-loading ghost scoreboards.
     */
    public void handleMinigameStart(MinigameStartEvent event) {
        if (event == null) return;
        List<UUID> playerUuids = event.getPlayerUuids();
        if (playerUuids == null || playerUuids.isEmpty()) return;

        // Schedule delayed unmount on main thread (2 ticks post-teleport)
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Scoreboard mainScoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
            for (UUID uuid : playerUuids) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null && p.isOnline()) {
                    try {
                        p.setScoreboard(mainScoreboard);
                    } catch (Throwable t) {
                        logger.warning("[rga-announcer] Exception setting main scoreboard post-teleport for " + p.getName() + ": " + t.getMessage());
                    }
                }
            }
        }, 2L);
    }

    /**
     * Handles scoreboard unmounting and cleanup on MinigameConcludeEvent.
     */
    public void handleMinigameConclude(MinigameConcludeEvent event) {
        if (event == null) return;
        List<UUID> playerUuids = event.getPlayerUuids();
        if (playerUuids != null) {
            Scoreboard mainScoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
            for (UUID uuid : playerUuids) {
                Player p = Bukkit.getPlayer(uuid);
                if (p != null && p.isOnline()) {
                    try {
                        p.setScoreboard(mainScoreboard);
                        updateHubScoreboardIfInHub(p);
                    } catch (Throwable t) {
                        logger.warning("[rga-announcer] Exception resetting scoreboard on conclude for " + p.getName() + ": " + t.getMessage());
                    }
                }
            }
        }
    }

    public void updateHubScoreboardIfInHub(Player player) {
        if (player != null && player.isOnline() && isHubWorld(player.getWorld())) {
            setupHubScoreboard(player);
            updateTabList(player);
        }
    }

    public boolean isHubWorld(@Nullable World world) {
        if (world == null) return true;
        String name = world.getName().toLowerCase();
        if (name.equals("world") || name.equals("hub") || name.contains("hub") || name.endsWith("_hub")) {
            return true;
        }
        if (!Bukkit.getWorlds().isEmpty() && world.equals(Bukkit.getWorlds().get(0))) {
            return true;
        }
        return false;
    }
}
