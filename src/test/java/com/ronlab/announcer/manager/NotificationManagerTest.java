package com.ronlab.announcer.manager;

import com.ronlab.announcer.config.ConfigManager;
import com.ronlab.announcer.stats.SessionStatsManager;
import com.ronlab.rga.api.event.MinigameConcludeEvent;
import com.ronlab.rga.api.event.MinigameStartEvent;
import com.ronlab.rga.api.stats.PlayerMinigameStats;
import com.ronlab.rga.api.stats.RGAStatsProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

public class NotificationManagerTest {

    private NotificationManager notificationManager;
    private AlertsManager alertsManager;
    private SessionStatsManager statsManager;
    private ConfigManager configManager;
    private Logger logger;

    @BeforeEach
    public void setUp() {
        logger = Logger.getLogger("NotificationManagerTestLogger");
        alertsManager = new AlertsManager(logger);
        statsManager = new SessionStatsManager();
        configManager = new ConfigManager(logger);
        notificationManager = new NotificationManager(null, alertsManager, statsManager, configManager, null, logger);
    }

    @Test
    public void testSessionJoinTrackingAndClear() {
        UUID testUuid = UUID.randomUUID();
        assertTrue(notificationManager.getSessionJoinedPlayers().add(testUuid));
        assertFalse(notificationManager.getSessionJoinedPlayers().add(testUuid)); // duplicate add returns false

        notificationManager.clearSessionData();
        assertTrue(notificationManager.getSessionJoinedPlayers().isEmpty());
    }

    @Test
    public void testStatsProviderFallbackGuardWhenNull() {
        assertNull(notificationManager.getStatsProvider());
    }

    @Test
    public void testInjectedStatsProviderAndPlayerExists() {
        UUID newPlayerUuid = UUID.randomUUID();
        RGAStatsProvider mockProvider = new RGAStatsProvider() {
            @Override
            public void recordMatchResult(UUID playerUuid, String minigameId, boolean won, int kills, int deaths, String metadataJson) {}

            @Override
            public CompletableFuture<Optional<PlayerMinigameStats>> getPlayerStats(UUID playerUuid, String minigameId) {
                return CompletableFuture.completedFuture(Optional.empty());
            }

            @Override
            public CompletableFuture<List<PlayerMinigameStats>> getTopPlayers(String minigameId, int limit) {
                return CompletableFuture.completedFuture(List.of());
            }

            @Override
            public CompletableFuture<Boolean> playerExists(UUID playerUuid) {
                return CompletableFuture.completedFuture(false);
            }
        };

        NotificationManager managerWithStats = new NotificationManager(null, alertsManager, statsManager, configManager, null, mockProvider, logger);
        assertNotNull(managerWithStats.getStatsProvider());

        CompletableFuture<Boolean> future = managerWithStats.getStatsProvider().playerExists(newPlayerUuid);
        assertNotNull(future);
        assertFalse(future.join());
    }

    @Test
    public void testFailSafeOnNullEvents() {
        assertDoesNotThrow(() -> notificationManager.handlePlayerJoin(null));
        assertDoesNotThrow(() -> notificationManager.handleMinigameStart(null));
        assertDoesNotThrow(() -> notificationManager.handleMinigameConclude(null));
    }

    @Test
    public void testIsParticipantOrInMatchWorldNullPlayer() {
        assertFalse(notificationManager.isParticipantOrInMatchWorld(null, "spleef-1", List.of(UUID.randomUUID())));
    }
}
