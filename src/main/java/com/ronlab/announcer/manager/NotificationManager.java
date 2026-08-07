package com.ronlab.announcer.manager;

import com.ronlab.announcer.config.ConfigManager;
import com.ronlab.announcer.discord.DiscordWebhookBridge;
import com.ronlab.announcer.formatter.AnnouncementFormatter;
import com.ronlab.announcer.stats.SessionStatsManager;
import com.ronlab.rga.api.event.MinigameConcludeEvent;
import com.ronlab.rga.api.event.MinigameStartEvent;
import com.ronlab.rga.api.stats.RGAStatsProvider;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.logging.Logger;

/**
 * Manages player join notifications (dual-mode session welcome + async first-ever join public chat),
 * and contextual minigame start/conclude broadcasts with opt-out and hub world filtering.
 */
@NullMarked
public class NotificationManager {

    private final JavaPlugin plugin;
    private final AlertsManager alertsManager;
    private final SessionStatsManager statsManager;
    private final @Nullable ConfigManager configManager;
    private final @Nullable DiscordWebhookBridge discordBridge;
    private final Logger logger;

    // In-memory set tracking UUIDs that have joined during the current server session (wiped on disable)
    private final Set<UUID> sessionJoinedPlayers = new CopyOnWriteArraySet<>();

    private @Nullable RGAStatsProvider injectedStatsProvider;

    public NotificationManager(JavaPlugin plugin,
                                AlertsManager alertsManager,
                                SessionStatsManager statsManager,
                                @Nullable ConfigManager configManager,
                                @Nullable DiscordWebhookBridge discordBridge,
                                Logger logger) {
        this.plugin = plugin;
        this.alertsManager = alertsManager;
        this.statsManager = statsManager;
        this.configManager = configManager;
        this.discordBridge = discordBridge;
        this.logger = logger;
    }

    public NotificationManager(JavaPlugin plugin,
                                AlertsManager alertsManager,
                                SessionStatsManager statsManager,
                                @Nullable ConfigManager configManager,
                                @Nullable DiscordWebhookBridge discordBridge,
                                @Nullable RGAStatsProvider statsProvider,
                                Logger logger) {
        this(plugin, alertsManager, statsManager, configManager, discordBridge, logger);
        this.injectedStatsProvider = statsProvider;
    }

    /**
     * Fallback guard for obtaining RGAStatsProvider asynchronously or lazily from ServicesManager.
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
     * Handles dual-mode join notifications on PlayerJoinEvent:
     * Tier 1 (Session First-Join): Sends private welcome Title/ActionBar if joining for the first time this session.
     * Tier 2 (First Ever Join): Calls RGAStatsProvider.playerExists() async. If false, dispatches public chat welcome.
     */
    public void handlePlayerJoin(Player player) {
        if (player == null || !player.isOnline()) return;
        UUID uuid = player.getUniqueId();

        // Tier 1: Session First-Join (private Title/Subtitle/ActionBar)
        if (sessionJoinedPlayers.add(uuid)) {
            sendSessionWelcome(player);
        }

        // Tier 2: First Ever Join (Async DB check via RGAStatsProvider)
        RGAStatsProvider provider = getStatsProvider();
        if (provider != null) {
            try {
                provider.playerExists(uuid).thenAcceptAsync(exists -> {
                    if (!exists) {
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            sendNetworkFirstJoinBroadcast(player);
                        });
                        // Seed baseline 'global' profile so future checks return true immediately
                        provider.recordMatchResult(uuid, "global", false, 0, 0, "{}");
                    }
                }, runnable -> Bukkit.getScheduler().runTask(plugin, runnable)).exceptionally(ex -> {
                    logger.fine("[rga-announcer] Handled exception checking playerExists for " + player.getName() + ": " + ex.getMessage());
                    return null;
                });
            } catch (Throwable t) {
                logger.fine("[rga-announcer] Exception invoking playerExists: " + t.getMessage());
            }
        }
    }

    /**
     * Sends private session welcome Title, Subtitle, and ActionBar prompt to player.
     */
    public void sendSessionWelcome(Player player) {
        if (player == null || !player.isOnline()) return;

        String rawTitle = (configManager != null) ? configManager.getSessionWelcomeTitle() : "<gold>Welcome Back!</gold>";
        String rawSubtitle = (configManager != null) ? configManager.getSessionWelcomeSubtitle() : "<yellow>Opening menu with your RGA Compass...</yellow>";
        String rawActionbar = (configManager != null) ? configManager.getSessionWelcomeActionbar() : "<gray>Type <yellow>/rga alerts</yellow> to toggle broadcast preferences.</gray>";

        Component mainTitle = parseMiniMessage(rawTitle, Component.text("Welcome to Ronlab Network!", NamedTextColor.GOLD));
        Component subtitle = parseMiniMessage(rawSubtitle, Component.text("Opening menu with your RGA Compass...", NamedTextColor.YELLOW));
        Component actionbar = parseMiniMessage(rawActionbar, Component.text("Type /rga alerts to toggle broadcast preferences.", NamedTextColor.GRAY));

        Title titleTimes = Title.title(
                mainTitle,
                subtitle,
                Title.Times.times(Duration.ofMillis(500), Duration.ofMillis(3500), Duration.ofMillis(500))
        );

        player.showTitle(titleTimes);
        player.sendActionBar(actionbar);
    }

    /**
     * Dispatches public network first-join broadcast announcing a new player's first-ever join.
     */
    public void sendNetworkFirstJoinBroadcast(Player player) {
        if (player == null) return;

        String rawBroadcast = (configManager != null) ? configManager.getFirstJoinBroadcast() : "<gold>[Ronlab]</gold> <yellow><player></yellow> joined Ronlab for the first time! Welcome!";
        String formatted = rawBroadcast
                .replace("<prefix>", "<gold>[Ronlab]</gold>")
                .replace("<player>", player.getName());

        Component broadcastMsg = parseMiniMessage(formatted, Component.text("[Ronlab] Welcome " + player.getName() + " to the server for the first time!", NamedTextColor.YELLOW));
        Bukkit.broadcast(broadcastMsg);
    }

    private Component parseMiniMessage(String input, Component fallback) {
        try {
            return MiniMessage.miniMessage().deserialize(input);
        } catch (Throwable t) {
            return fallback;
        }
    }

    /**
     * Clears in-memory session join data on plugin disable.
     */
    public void clearSessionData() {
        sessionJoinedPlayers.clear();
    }

    /**
     * Processes MinigameStartEvent broadcasts with opt-out and world-scoped filters.
     */
    public void handleMinigameStart(MinigameStartEvent event) {
        if (event == null) return;

        String worldName = event.getWorldName();
        if (worldName != null && !worldName.isBlank()) {
            statsManager.recordSessionStart(worldName);
        }

        Component interactiveBroadcast = AnnouncementFormatter.formatStartAnnouncement(event, logger);
        Component plainTextBroadcast = AnnouncementFormatter.formatPlaintextStart(event, logger);

        if (discordBridge != null) {
            discordBridge.sendMatchStartEmbed(event);
        }

        List<UUID> matchPlayers = (event.getPlayerUuids() != null) ? event.getPlayerUuids() : List.of();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player == null || !player.isOnline()) continue;

            // 1. Opt-out filter
            if (alertsManager.isOptedOut(player.getUniqueId())) {
                continue;
            }

            // 2. Active participant filter
            if (isParticipantOrInMatchWorld(player, worldName, matchPlayers)) {
                continue;
            }

            // 3. World-scoped contextual formatting
            if (isHubWorld(player.getWorld())) {
                if (configManager == null || configManager.isHubInteractiveEnabled()) {
                    player.sendMessage(interactiveBroadcast);
                }
            } else {
                if (configManager == null || configManager.isSmpPlaintextEnabled()) {
                    player.sendMessage(plainTextBroadcast);
                }
            }
        }
    }

    /**
     * Processes MinigameConcludeEvent broadcasts with opt-out and world-scoped filters.
     */
    public void handleMinigameConclude(MinigameConcludeEvent event) {
        if (event == null) return;

        String worldName = (event.getWorldName() != null) ? event.getWorldName() : "Arena";
        long durationSeconds = statsManager.getSessionDurationSeconds(worldName);

        Map<UUID, Number> scores = (event.getScores() != null) ? event.getScores() : Map.of();
        List<UUID> matchPlayers = (event.getPlayerUuids() != null) ? event.getPlayerUuids() : List.of();
        String winnerName = AnnouncementFormatter.getWinnerName(scores, matchPlayers);

        SessionStatsManager.MatchStatsRecord matchRecord = new SessionStatsManager.MatchStatsRecord(
                (event.getMinigameId() != null) ? event.getMinigameId() : "rga:minigame",
                (event.getMinigameName() != null) ? event.getMinigameName() : "Minigame",
                worldName,
                null,
                winnerName,
                durationSeconds,
                matchPlayers,
                scores,
                System.currentTimeMillis()
        );
        statsManager.recordMatchStats(matchRecord);

        Component interactiveBroadcast = AnnouncementFormatter.formatConcludeAnnouncement(event, durationSeconds, logger);
        Component plainTextBroadcast = AnnouncementFormatter.formatPlaintextConclude(event, logger);

        if (discordBridge != null) {
            discordBridge.sendMatchConcludeEmbed(event, durationSeconds);
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player == null || !player.isOnline()) continue;

            // 1. Opt-out filter
            if (alertsManager.isOptedOut(player.getUniqueId())) {
                continue;
            }

            // 2. Active participant filter
            if (isParticipantOrInMatchWorld(player, worldName, matchPlayers)) {
                continue;
            }

            // 3. World-scoped contextual formatting
            if (isHubWorld(player.getWorld())) {
                if (configManager == null || configManager.isHubInteractiveEnabled()) {
                    player.sendMessage(interactiveBroadcast);
                }
            } else {
                if (configManager == null || configManager.isSmpPlaintextEnabled()) {
                    player.sendMessage(plainTextBroadcast);
                }
            }
        }
    }

    public boolean isParticipantOrInMatchWorld(Player player, @Nullable String matchWorldName, List<UUID> matchPlayers) {
        if (player == null) return false;
        if (matchPlayers != null && matchPlayers.contains(player.getUniqueId())) {
            return true;
        }
        if (matchWorldName != null && player.getWorld() != null) {
            return player.getWorld().getName().equalsIgnoreCase(matchWorldName);
        }
        return false;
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

    public Set<UUID> getSessionJoinedPlayers() {
        return sessionJoinedPlayers;
    }
}
