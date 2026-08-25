package com.ronlab.announcer.display;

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

public class DisplayManagerTest {

    private DisplayManager displayManager;
    private Logger logger;

    @BeforeEach
    public void setUp() {
        logger = Logger.getLogger("DisplayManagerTestLogger");
        displayManager = new DisplayManager(null, logger);
    }

    @Test
    public void testStatsProviderFallbackGuardWhenNull() {
        assertNull(displayManager.getStatsProvider());
    }

    @Test
    public void testInjectedStatsProvider() {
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
        };

        DisplayManager managerWithStats = new DisplayManager(null, null, mockProvider, logger);
        assertNotNull(managerWithStats.getStatsProvider());
        assertEquals(mockProvider, managerWithStats.getStatsProvider());
    }

    @Test
    public void testIsHubWorldClassification() {
        assertTrue(displayManager.isHubWorld(null));
        assertTrue(displayManager.isHubWorldName("world_hub"));
        assertTrue(displayManager.isHubWorldName("hub"));
        assertTrue(displayManager.isHubWorldName("lobby"));
        assertFalse(displayManager.isHubWorldName("turf_arena_1"));
    }

    @Test
    public void testDynamicSessionWorldEvaluation() {
        assertTrue(displayManager.isSessionWorldName("session_bedwars_1700000000_12345678-1234-1234-1234-123456789abc"));
        assertTrue(displayManager.isSessionWorldName("session_hub_pvp_1700000000_12345678-1234-1234-1234-123456789abc"));
        assertFalse(displayManager.isSessionWorldName("world_hub"));
        assertFalse(displayManager.isSessionWorldName("hub"));

        // By default, dynamic session worlds must be evaluated as non-hub (unmount scoreboard)
        assertFalse(displayManager.isHubWorldName("session_bedwars_1700000000_12345678-1234-1234-1234-123456789abc"));
        // Even if mode name contains "hub", dynamic session world is NOT a hub unless explicitly whitelisted
        assertFalse(displayManager.isHubWorldName("session_hub_pvp_1700000000_12345678-1234-1234-1234-123456789abc"));
    }

    @Test
    public void testDynamicSessionWorldExplicitWildcardRouting() {
        com.ronlab.announcer.config.ConfigManager configManager = new com.ronlab.announcer.config.ConfigManager(logger);
        org.bukkit.configuration.file.YamlConfiguration yamlConfig = new org.bukkit.configuration.file.YamlConfiguration();
        yamlConfig.set("scoreboard.allowed-worlds", List.of("world_hub", "hub", "session_hub_*"));
        configManager.loadFromConfig(yamlConfig);

        DisplayManager managerWithConfig = new DisplayManager(null, configManager, logger);

        // Explicitly routed dynamic session world matches session_hub_* wildcard
        assertTrue(managerWithConfig.isHubWorldName("session_hub_pvp_1700000000_12345678-1234-1234-1234-123456789abc"));
        // Unrouted dynamic session world is still unmounted
        assertFalse(managerWithConfig.isHubWorldName("session_bedwars_1700000000_12345678-1234-1234-1234-123456789abc"));
    }

    @Test
    public void testFailSafeOnNullEvents() {
        assertDoesNotThrow(() -> displayManager.handleMinigameStart(null));
        assertDoesNotThrow(() -> displayManager.handleMinigameConclude(null));
        assertDoesNotThrow(() -> displayManager.onJoin(null));
        assertDoesNotThrow(() -> displayManager.onWorldChange(null));
        assertDoesNotThrow(() -> displayManager.applyScoreboard(null));
    }
}
