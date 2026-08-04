package com.ronlab.announcer.discord;

import com.ronlab.announcer.config.ConfigManager;
import com.ronlab.announcer.formatter.AnnouncementFormatter;
import com.ronlab.rga.api.event.MinigameConcludeEvent;
import com.ronlab.rga.api.event.MinigameStartEvent;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import java.util.logging.Logger;

/**
 * Non-blocking Discord Webhook bridge using Java 25 HttpClient for off-thread match notifications.
 */
@NullMarked
public class DiscordWebhookBridge {

    private static final int COLOR_START_GREEN = 3066993; // 0x2ECC71
    private static final int COLOR_CONCLUDE_GOLD = 15844367; // 0xF1C40F

    private final ConfigManager configManager;
    private final Logger logger;
    private final ExecutorService executor;
    private final HttpClient httpClient;

    public DiscordWebhookBridge(ConfigManager configManager, Logger logger) {
        this.configManager = configManager;
        this.logger = logger;
        this.executor = Executors.newFixedThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "rga-announcer-discord-worker");
            thread.setDaemon(true);
            return thread;
        });
        this.httpClient = HttpClient.newBuilder()
                .executor(this.executor)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    /**
     * Dispatches a match start embed notification to the configured Discord Webhook.
     * Guaranteed 0 ms main thread blocking via async offloading.
     */
    public CompletableFuture<Void> sendMatchStartEmbed(@Nullable MinigameStartEvent event) {
        if (!shouldSend()) {
            return CompletableFuture.completedFuture(null);
        }

        return CompletableFuture.runAsync(() -> {
            try {
                String webhookUrl = configManager.getDiscordWebhookUrl();
                String jsonPayload = buildStartJsonPayload(event);
                dispatchHttpRequest(webhookUrl, jsonPayload);
            } catch (Throwable t) {
                logger.fine("[rga-announcer] Handled Discord start webhook error: " + t.getMessage());
            }
        }, executor);
    }

    /**
     * Dispatches a match conclude embed notification to the configured Discord Webhook.
     * Guaranteed 0 ms main thread blocking via async offloading.
     */
    public CompletableFuture<Void> sendMatchConcludeEmbed(@Nullable MinigameConcludeEvent event, long durationSeconds) {
        if (!shouldSend()) {
            return CompletableFuture.completedFuture(null);
        }

        return CompletableFuture.runAsync(() -> {
            try {
                String webhookUrl = configManager.getDiscordWebhookUrl();
                String jsonPayload = buildConcludeJsonPayload(event, durationSeconds);
                dispatchHttpRequest(webhookUrl, jsonPayload);
            } catch (Throwable t) {
                logger.fine("[rga-announcer] Handled Discord conclude webhook error: " + t.getMessage());
            }
        }, executor);
    }

    private boolean shouldSend() {
        if (!configManager.isDiscordEnabled()) {
            return false;
        }
        String url = configManager.getDiscordWebhookUrl();
        return url != null && !url.isBlank() && url.startsWith("http");
    }

    private void dispatchHttpRequest(String webhookUrl, String jsonPayload) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(webhookUrl))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(5))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build();

            httpClient.sendAsync(request, HttpResponse.BodyHandlers.discarding())
                    .thenAccept(response -> {
                        if (response.statusCode() >= 400) {
                            logger.fine("[rga-announcer] Discord Webhook response status code: " + response.statusCode());
                        }
                    })
                    .exceptionally(throwable -> {
                        logger.fine("[rga-announcer] Discord Webhook request failed: " + throwable.getMessage());
                        return null;
                    });
        } catch (Throwable t) {
            logger.fine("[rga-announcer] Failed to construct Discord HttpRequest: " + t.getMessage());
        }
    }

    /**
     * Constructs JSON embed payload for MinigameStartEvent.
     */
    public String buildStartJsonPayload(@Nullable MinigameStartEvent event) {
        String minigameName = (event != null && event.getMinigameName() != null) ? event.getMinigameName() : "Minigame";
        String arenaName = (event != null && event.getWorldName() != null) ? event.getWorldName() : "Arena";
        List<UUID> players = (event != null && event.getPlayerUuids() != null) ? event.getPlayerUuids() : List.of();

        String hostName = AnnouncementFormatter.getHostName(players);
        int playerCount = players.size();

        return """
                {
                  "embeds": [
                    {
                      "title": "🎮 Minigame Match Started: %s",
                      "color": %d,
                      "fields": [
                        { "name": "Host", "value": "%s", "inline": true },
                        { "name": "Arena", "value": "%s", "inline": true },
                        { "name": "Players", "value": "%d participant(s)", "inline": true }
                      ],
                      "footer": { "text": "Ronlab Game Assistant Announcement Engine" }
                    }
                  ]
                }
                """.formatted(
                escapeJson(minigameName),
                COLOR_START_GREEN,
                escapeJson(hostName),
                escapeJson(arenaName),
                playerCount
        );
    }

    /**
     * Constructs JSON embed payload for MinigameConcludeEvent.
     */
    public String buildConcludeJsonPayload(@Nullable MinigameConcludeEvent event, long durationSeconds) {
        String minigameName = (event != null && event.getMinigameName() != null) ? event.getMinigameName() : "Minigame";
        String arenaName = (event != null && event.getWorldName() != null) ? event.getWorldName() : "Arena";
        Map<UUID, Number> scores = (event != null && event.getScores() != null) ? event.getScores() : Map.of();
        List<UUID> players = (event != null && event.getPlayerUuids() != null) ? event.getPlayerUuids() : List.of();

        String winnerName = AnnouncementFormatter.getWinnerName(scores, players);
        String formattedDuration = AnnouncementFormatter.formatDuration(durationSeconds);

        return """
                {
                  "embeds": [
                    {
                      "title": "🏆 Minigame Match Concluded: %s",
                      "color": %d,
                      "fields": [
                        { "name": "Winner", "value": "%s", "inline": true },
                        { "name": "Arena", "value": "%s", "inline": true },
                        { "name": "Duration", "value": "%s", "inline": true }
                      ],
                      "footer": { "text": "Ronlab Game Assistant Announcement Engine" }
                    }
                  ]
                }
                """.formatted(
                escapeJson(minigameName),
                COLOR_CONCLUDE_GOLD,
                escapeJson(winnerName),
                escapeJson(arenaName),
                escapeJson(formattedDuration)
        );
    }

    private String escapeJson(String input) {
        if (input == null) return "";
        return input.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    /**
     * Shuts down the background executor thread pool cleanly.
     */
    public void shutdown() {
        try {
            executor.shutdownNow();
        } catch (Throwable t) {
            // Ignore shutdown errors
        }
    }
}
