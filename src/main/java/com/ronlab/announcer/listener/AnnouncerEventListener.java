package com.ronlab.announcer.listener;

import com.ronlab.announcer.cache.CareerCacheManager;
import com.ronlab.announcer.config.ConfigManager;
import com.ronlab.announcer.discord.DiscordWebhookBridge;
import com.ronlab.announcer.display.DisplayManager;
import com.ronlab.announcer.formatter.AnnouncementFormatter;
import com.ronlab.announcer.manager.AlertsManager;
import com.ronlab.announcer.manager.NotificationManager;
import com.ronlab.announcer.papi.SessionStateRegistry;
import com.ronlab.announcer.stats.SessionStatsManager;
import com.ronlab.rga.api.event.MinigameConcludeEvent;
import com.ronlab.rga.api.event.MinigameStartEvent;
import com.ronlab.rga.api.event.RGAGameRequestConcludeEvent;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Event listener processing RGA minigame lifecycle events, career stats mutations, and broadcasting contextual announcements.
 */
@NullMarked
public class AnnouncerEventListener implements Listener {

    private final AlertsManager alertsManager;
    private final SessionStatsManager statsManager;
    private final @Nullable ConfigManager configManager;
    private final @Nullable DiscordWebhookBridge discordBridge;
    private final @Nullable DisplayManager displayManager;
    private final @Nullable NotificationManager notificationManager;
    private final @Nullable SessionStateRegistry stateRegistry;
    private final @Nullable CareerCacheManager careerCacheManager;
    private final Logger logger;

    public AnnouncerEventListener(AlertsManager alertsManager, SessionStatsManager statsManager, Logger logger) {
        this(alertsManager, statsManager, null, null, null, null, null, null, logger);
    }

    public AnnouncerEventListener(AlertsManager alertsManager, SessionStatsManager statsManager, @Nullable ConfigManager configManager, Logger logger) {
        this(alertsManager, statsManager, configManager, null, null, null, null, null, logger);
    }

    public AnnouncerEventListener(AlertsManager alertsManager, SessionStatsManager statsManager, @Nullable ConfigManager configManager, @Nullable DiscordWebhookBridge discordBridge, Logger logger) {
        this(alertsManager, statsManager, configManager, discordBridge, null, null, null, null, logger);
    }

    public AnnouncerEventListener(AlertsManager alertsManager, SessionStatsManager statsManager, @Nullable ConfigManager configManager, @Nullable DiscordWebhookBridge discordBridge, @Nullable DisplayManager displayManager, @Nullable NotificationManager notificationManager, Logger logger) {
        this(alertsManager, statsManager, configManager, discordBridge, displayManager, notificationManager, null, null, logger);
    }

    public AnnouncerEventListener(AlertsManager alertsManager, SessionStatsManager statsManager, @Nullable ConfigManager configManager, @Nullable DiscordWebhookBridge discordBridge, @Nullable DisplayManager displayManager, @Nullable NotificationManager notificationManager, @Nullable SessionStateRegistry stateRegistry, Logger logger) {
        this(alertsManager, statsManager, configManager, discordBridge, displayManager, notificationManager, stateRegistry, null, logger);
    }

    public AnnouncerEventListener(AlertsManager alertsManager, SessionStatsManager statsManager, @Nullable ConfigManager configManager, @Nullable DiscordWebhookBridge discordBridge, @Nullable DisplayManager displayManager, @Nullable NotificationManager notificationManager, @Nullable SessionStateRegistry stateRegistry, @Nullable CareerCacheManager careerCacheManager, Logger logger) {
        this.alertsManager = alertsManager;
        this.statsManager = statsManager;
        this.configManager = configManager;
        this.discordBridge = discordBridge;
        this.displayManager = displayManager;
        this.notificationManager = notificationManager;
        this.stateRegistry = stateRegistry;
        this.careerCacheManager = careerCacheManager;
        this.logger = logger;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMinigameStart(MinigameStartEvent event) {
        try {
            if (event == null) {
                logger.warning("[rga-announcer] Received null MinigameStartEvent");
                return;
            }

            if (displayManager != null) {
                displayManager.handleMinigameStart(event);
            }
            if (stateRegistry != null) {
                stateRegistry.recordMinigameStart(event);
            }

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
                if (player == null) continue;

                // 1. Opt-out check
                if (alertsManager.isOptedOut(player.getUniqueId())) {
                    continue;
                }

                // 2. Active participant filter: skip players inside active game session or world
                if (isParticipantOrInMatchWorld(player, worldName, matchPlayers)) {
                    continue;
                }

                // 3. Contextual formatting based on player world context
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
        } catch (Throwable t) {
            logger.warning("[rga-announcer] Handled exception in onMinigameStart: " + t.getMessage());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMinigameConclude(MinigameConcludeEvent event) {
        try {
            if (event == null) {
                logger.warning("[rga-announcer] Received null MinigameConcludeEvent");
                return;
            }

            if (displayManager != null) {
                displayManager.handleMinigameConclude(event);
            }
            if (stateRegistry != null) {
                stateRegistry.recordMinigameConclude(event);
            }

            String worldName = (event.getWorldName() != null) ? event.getWorldName() : "Arena";
            long durationSeconds = statsManager.getSessionDurationSeconds(worldName);

            Map<UUID, Number> scores = (event.getScores() != null) ? event.getScores() : Map.of();
            List<UUID> matchPlayers = (event.getPlayerUuids() != null) ? event.getPlayerUuids() : List.of();
            String winnerName = AnnouncementFormatter.getWinnerName(scores, matchPlayers);

            // Task 1.1: Mutate in-memory career stats instantly for O(1) reads
            if (careerCacheManager != null) {
                String gameId = (event.getMinigameId() != null && !event.getMinigameId().isBlank()) ? event.getMinigameId() : "Turf Wars";
                UUID winnerUuid = getWinnerUuid(scores);
                for (UUID playerUuid : matchPlayers) {
                    if (playerUuid != null) {
                        boolean isWin = (winnerUuid != null && winnerUuid.equals(playerUuid));
                        careerCacheManager.increment(playerUuid, isWin, gameId);
                    }
                }
            }

            // Record match stats for interactive [View Stats] query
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
                if (player == null) continue;

                // 1. Opt-out check
                if (alertsManager.isOptedOut(player.getUniqueId())) {
                    continue;
                }

                // 2. Active participant filter: skip players inside concluding match world/session
                if (isParticipantOrInMatchWorld(player, worldName, matchPlayers)) {
                    continue;
                }

                // 3. Contextual formatting based on player world context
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
        } catch (Throwable t) {
            logger.warning("[rga-announcer] Handled exception in onMinigameConclude: " + t.getMessage());
        }
    }

    private @Nullable UUID getWinnerUuid(Map<UUID, Number> scores) {
        if (scores == null || scores.isEmpty()) return null;
        UUID topPlayer = null;
        double maxScore = -Double.MAX_VALUE;
        for (Map.Entry<UUID, Number> entry : scores.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                double val = entry.getValue().doubleValue();
                if (val > maxScore) {
                    maxScore = val;
                    topPlayer = entry.getKey();
                }
            }
        }
        return topPlayer;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameRequestConclude(RGAGameRequestConcludeEvent event) {
        try {
            if (event == null) return;
            logger.info("[rga-announcer] Minigame conclude requested for " + event.getWorldName() + " (Reason: " + event.getReason() + ")");
        } catch (Throwable t) {
            logger.warning("[rga-announcer] Handled exception in onGameRequestConclude: " + t.getMessage());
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
}
