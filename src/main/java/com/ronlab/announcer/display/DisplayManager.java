package com.ronlab.announcer.display;

import com.ronlab.announcer.config.ConfigManager;
import com.ronlab.rga.api.event.MinigameConcludeEvent;
import com.ronlab.rga.api.event.MinigameStartEvent;
import com.ronlab.rga.api.stats.RGAStatsProvider;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * 2.0 Architectural Pivot: Allowed-Worlds Pattern
 * Decouples scoreboard mounting from teleport timing and binds it strictly to state-verification events (PlayerChangedWorldEvent).
 * Paper fires PlayerChangedWorldEvent ONLY AFTER the player entity is fully in the new world.
 */
@NullMarked
public class DisplayManager implements Listener {

    private final JavaPlugin plugin;
    private final @Nullable ConfigManager configManager;
    private final Logger logger;
    private @Nullable RGAStatsProvider injectedStatsProvider;

    public DisplayManager(JavaPlugin plugin, Logger logger) {
        this(plugin, null, null, logger);
    }

    public DisplayManager(JavaPlugin plugin, @Nullable ConfigManager configManager, Logger logger) {
        this(plugin, configManager, null, logger);
    }

    public DisplayManager(JavaPlugin plugin, @Nullable ConfigManager configManager, @Nullable RGAStatsProvider statsProvider, Logger logger) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.injectedStatsProvider = statsProvider;
        this.logger = logger;
    }

    /**
     * Retrieves the RGAStatsProvider service asynchronously/lazily with a fallback guard.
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

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onJoin(PlayerJoinEvent event) {
        if (event == null || event.getPlayer() == null) return;
        applyScoreboard(event.getPlayer());
    }

    /**
     * Paper fires PlayerChangedWorldEvent ONLY AFTER the player entity is fully in the new world.
     * This is the ONLY safe place to evaluate scoreboard state, completely eliminating teleport timing race conditions.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        if (event == null || event.getPlayer() == null) return;
        applyScoreboard(event.getPlayer());
    }

    /**
     * Evaluates actual world state and mounts or unmounts the Hub scoreboard cleanly.
     */
    public void applyScoreboard(Player player) {
        if (player == null || !player.isOnline()) return;

        if (isHubWorld(player.getWorld())) {
            // Player is in an allowed Hub world -> Mount Hub Sidebar & TabList
            setupHubScoreboard(player);
            updateTabList(player);
        } else {
            // Player is in SMP, Creative, or Minigame -> Unmount Hub Sidebar
            Scoreboard mainScoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
            if (player.getScoreboard() != mainScoreboard) {
                try {
                    player.setScoreboard(mainScoreboard);
                } catch (Throwable t) {
                    logger.fine("[rga-announcer] Exception resetting scoreboard on world change for " + player.getName() + ": " + t.getMessage());
                }
            }
        }
    }

    /**
     * Renders TabList header and footer for a player.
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

        String rawTitle = (configManager != null) ? configManager.getScoreboardTitle() : "<gradient:#FF5555:#FFAA00><bold>RONLAB NETWORK</bold></gradient>";
        Component title;
        try {
            title = MiniMessage.miniMessage().deserialize(rawTitle);
        } catch (Throwable t) {
            title = Component.text("✦ RONLAB LOBBY ✦", NamedTextColor.GOLD, TextDecoration.BOLD);
        }

        Objective objective = board.registerNewObjective("rga_hub", Criteria.DUMMY, title);
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);

        // Enforce PaperMC number format blank to suppress legacy red numbers on sidebar
        try {
            objective.numberFormat(NumberFormat.blank());
        } catch (Throwable t) {
            logger.fine("[rga-announcer] Could not apply NumberFormat.blank(): " + t.getMessage());
        }

        List<String> rawLines = (configManager != null) ? configManager.getScoreboardLines() : List.of(
                "<gray>----------------------</gray>",
                "<white>Player:</white> <yellow>%player_name%</yellow>",
                "<white>Rank:</white> <green>%vault_group%</green>",
                "",
                "<white>Minigame:</white> <gold>%rga_minigame%</gold>",
                "<white>Status:</white> <aqua>%rga_match_state%</aqua>",
                "<gray>----------------------</gray>",
                "<yellow>play.ronlab.site</yellow>"
        );

        List<Component> formattedLines = new ArrayList<>();
        for (String rawLine : rawLines) {
            String line = rawLine
                    .replace("%player_name%", player.getName())
                    .replace("%vault_group%", "Player")
                    .replace("%rga_minigame%", "Hub")
                    .replace("%rga_match_state%", "HUB");
            try {
                formattedLines.add(MiniMessage.miniMessage().deserialize(line));
            } catch (Throwable t) {
                formattedLines.add(Component.text(line));
            }
        }

        for (int i = 0; i < formattedLines.size(); i++) {
            int score = formattedLines.size() - i;
            String lineName = "line_" + score;
            objective.getScore(lineName).customName(formattedLines.get(i));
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
        if (player != null && player.isOnline()) {
            applyScoreboard(player);
        }
    }

    public boolean isHubWorldName(@Nullable String worldName) {
        if (worldName == null || worldName.isBlank()) return true;
        String name = worldName.toLowerCase();
        Set<String> allowed = (configManager != null) ? configManager.getAllowedWorlds() : Set.of("world_hub", "hub", "lobby");
        if (allowed.contains(name)) {
            return true;
        }
        String configuredHub = (configManager != null) ? configManager.getHubWorldName().toLowerCase() : "world_hub";
        return name.equalsIgnoreCase(configuredHub) || name.equals("world") || name.equals("hub") || name.contains("hub") || name.endsWith("_hub");
    }

    public boolean isHubWorld(@Nullable World world) {
        if (world == null) return true;
        return isHubWorldName(world.getName());
    }
}
