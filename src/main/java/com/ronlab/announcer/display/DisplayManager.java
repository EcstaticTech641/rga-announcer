package com.ronlab.announcer.display;

import com.ronlab.announcer.cache.CareerCacheManager;
import com.ronlab.announcer.config.ConfigManager;
import com.ronlab.announcer.papi.PlayerSessionState;
import com.ronlab.announcer.papi.SessionStateRegistry;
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
 * Manages TabList presentation, Hub sidebar scoreboards, world transfer routing, and delayed post-teleport scoreboard unmounting.
 * Enforces PaperMC's objective.numberFormat(NumberFormat.blank()) on sidebar objectives to suppress margin numbers.
 */
@NullMarked
public class DisplayManager implements Listener {

    private final JavaPlugin plugin;
    private final @Nullable ConfigManager configManager;
    private final Logger logger;
    private @Nullable RGAStatsProvider injectedStatsProvider;
    private final @Nullable CareerCacheManager careerCacheManager;
    private final @Nullable SessionStateRegistry stateRegistry;

    public DisplayManager(JavaPlugin plugin, Logger logger) {
        this(plugin, null, null, null, null, logger);
    }

    public DisplayManager(JavaPlugin plugin, @Nullable ConfigManager configManager, Logger logger) {
        this(plugin, configManager, null, null, null, logger);
    }

    public DisplayManager(JavaPlugin plugin, @Nullable ConfigManager configManager, @Nullable RGAStatsProvider statsProvider, Logger logger) {
        this(plugin, configManager, statsProvider, null, null, logger);
    }

    public DisplayManager(JavaPlugin plugin, @Nullable ConfigManager configManager, @Nullable RGAStatsProvider statsProvider, @Nullable CareerCacheManager careerCacheManager, @Nullable SessionStateRegistry stateRegistry, Logger logger) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.injectedStatsProvider = statsProvider;
        this.careerCacheManager = careerCacheManager;
        this.stateRegistry = stateRegistry;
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
     * Periodic flicker-free update method executed by ScoreboardTicker every 20 ticks (1.0 second).
     * Modifies custom line names on the existing objective without unregistering or re-creating Objective instances.
     */
    public void tickHubScoreboard(Player player) {
        if (player == null || !player.isOnline()) return;
        if (!isHubWorld(player.getWorld())) return;

        Scoreboard board = player.getScoreboard();
        Objective objective = board.getObjective("rga_hub");
        if (objective == null || objective.getDisplaySlot() != DisplaySlot.SIDEBAR) {
            setupHubScoreboard(player);
            return;
        }

        updateObjectiveLines(player, objective);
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

        updateObjectiveLines(player, objective);
        player.setScoreboard(board);
    }

    private void updateObjectiveLines(Player player, Objective objective) {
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

        UUID uuid = player.getUniqueId();
        PlayerSessionState state = (stateRegistry != null) ? stateRegistry.getState(uuid) : PlayerSessionState.HUB_STATE;
        int wins = (careerCacheManager != null) ? careerCacheManager.getWins(uuid) : 0;
        int games = (careerCacheManager != null) ? careerCacheManager.getGamesPlayed(uuid) : 0;
        String fav = (careerCacheManager != null) ? careerCacheManager.getFavoriteGame(uuid) : "None";
        int activeLobbies = (stateRegistry != null) ? stateRegistry.getActiveSessionCount() : 0;

        int onlinePlayers = 0;
        int maxPlayers = 20;
        try {
            onlinePlayers = Bukkit.getOnlinePlayers().size();
            maxPlayers = Bukkit.getMaxPlayers();
        } catch (Throwable t) {
            onlinePlayers = 0;
            maxPlayers = 20;
        }

        boolean papiAvailable = false;
        try {
            papiAvailable = Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");
        } catch (Throwable t) {
            papiAvailable = false;
        }

        List<Component> formattedLines = new ArrayList<>();
        for (String rawLine : rawLines) {
            String line = rawLine
                    .replace("%player_name%", player.getName())
                    .replace("%vault_group%", "Player")
                    .replace("%rga_minigame%", state.minigameName())
                    .replace("%rga_match_state%", state.matchState())
                    .replace("%rga_stat_total_wins%", String.valueOf(wins))
                    .replace("%rga_stat_games_played%", String.valueOf(games))
                    .replace("%rga_stat_favorite_game%", fav)
                    .replace("%rga_active_lobbies%", String.valueOf(activeLobbies))
                    .replace("%rga_server_online%", String.valueOf(onlinePlayers))
                    .replace("%server_online%", String.valueOf(onlinePlayers))
                    .replace("%rga_server_max_players%", String.valueOf(maxPlayers))
                    .replace("%server_max_players%", String.valueOf(maxPlayers));

            if (papiAvailable) {
                try {
                    line = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, line);
                } catch (Throwable t) {
                    // Ignore PAPI exception
                }
            }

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

    public boolean isSessionWorldName(@Nullable String worldName) {
        if (worldName == null || worldName.isBlank()) return false;
        String name = worldName.toLowerCase();
        return name.startsWith("session_");
    }

    public boolean isHubWorldName(@Nullable String worldName) {
        if (worldName == null || worldName.isBlank()) return true;
        String name = worldName.toLowerCase();
        Set<String> allowed = (configManager != null) ? configManager.getAllowedWorlds() : Set.of("world_hub", "hub", "lobby");

        // 1. Explicit Routing / Whitelist evaluation (Exact match or Wildcard pattern)
        if (isWorldAllowed(name, allowed)) {
            return true;
        }

        // 2. Dynamic session world evaluation: session_<mode>_<timestamp>_<uuid>
        // Unless explicitly whitelisted in step 1, dynamic session world instances return false.
        if (isSessionWorldName(name)) {
            return false;
        }

        // 3. Fallback checks for static hub worlds
        String configuredHub = (configManager != null) ? configManager.getHubWorldName().toLowerCase() : "world_hub";
        return name.equalsIgnoreCase(configuredHub) || name.equals("world") || name.equals("hub") || name.contains("hub") || name.endsWith("_hub");
    }

    private boolean isWorldAllowed(String worldName, Set<String> allowedWorlds) {
        if (allowedWorlds.contains(worldName)) {
            return true;
        }
        for (String allowed : allowedWorlds) {
            if (allowed.contains("*")) {
                String[] parts = allowed.split("\\*", -1);
                StringBuilder regex = new StringBuilder("^");
                for (int i = 0; i < parts.length; i++) {
                    if (i > 0) {
                        regex.append(".*");
                    }
                    regex.append(java.util.regex.Pattern.quote(parts[i]));
                }
                regex.append("$");
                if (worldName.matches(regex.toString())) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean isHubWorld(@Nullable World world) {
        if (world == null) return true;
        return isHubWorldName(world.getName());
    }
}
