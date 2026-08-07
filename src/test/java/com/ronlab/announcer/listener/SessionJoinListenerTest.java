package com.ronlab.announcer.listener;

import com.ronlab.announcer.config.ConfigManager;
import com.ronlab.announcer.display.DisplayManager;
import com.ronlab.announcer.manager.AlertsManager;
import com.ronlab.announcer.manager.NotificationManager;
import com.ronlab.announcer.stats.SessionStatsManager;
import com.ronlab.rga.api.stats.PlayerMinigameStats;
import com.ronlab.rga.api.stats.RGAStatsProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

public class SessionJoinListenerTest {

    private SessionJoinListener listener;

    @BeforeEach
    public void setUp() {
        Logger logger = Logger.getLogger("SessionJoinListenerTestLogger");
        AlertsManager alertsManager = new AlertsManager(logger);
        SessionStatsManager statsManager = new SessionStatsManager();
        ConfigManager configManager = new ConfigManager(logger);
        NotificationManager notificationManager = new NotificationManager(null, alertsManager, statsManager, configManager, null, logger);
        DisplayManager displayManager = new DisplayManager(null, logger);

        listener = new SessionJoinListener(notificationManager, displayManager, logger);
    }

    @Test
    public void testFailSafeOnNullJoinEvent() {
        assertDoesNotThrow(() -> listener.onPlayerJoin(null));
    }

    @Test
    public void testConstructorOverloads() {
        Logger logger = Logger.getLogger("SessionJoinListenerTestLogger");
        AlertsManager alertsManager = new AlertsManager(logger);
        SessionStatsManager statsManager = new SessionStatsManager();
        ConfigManager configManager = new ConfigManager(logger);
        NotificationManager notificationManager = new NotificationManager(null, alertsManager, statsManager, configManager, null, logger);

        AtomicBoolean recordSeeded = new AtomicBoolean(false);
        RGAStatsProvider mockProvider = new RGAStatsProvider() {
            @Override
            public CompletableFuture<Boolean> playerExists(UUID playerUuid) {
                return CompletableFuture.completedFuture(false);
            }

            @Override
            public void recordMatchResult(UUID playerUuid, String minigameId, boolean won, int kills, int deaths, String metadataJson) {
                if ("global".equalsIgnoreCase(minigameId)) {
                    recordSeeded.set(true);
                }
            }

            @Override
            public CompletableFuture<Optional<PlayerMinigameStats>> getPlayerStats(UUID playerUuid, String minigameId) {
                return CompletableFuture.completedFuture(Optional.empty());
            }

            @Override
            public CompletableFuture<List<PlayerMinigameStats>> getTopPlayers(String minigameId, int limit) {
                return CompletableFuture.completedFuture(List.of());
            }
        };

        SessionJoinListener customListener = new SessionJoinListener(null, notificationManager, mockProvider);
        assertNotNull(customListener);
    }
}
