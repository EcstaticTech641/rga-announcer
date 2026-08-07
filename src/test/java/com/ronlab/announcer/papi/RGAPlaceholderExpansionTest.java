package com.ronlab.announcer.papi;

import com.ronlab.announcer.cache.CareerCacheManager;
import com.ronlab.rga.api.event.MinigameStartEvent;
import org.bukkit.OfflinePlayer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

public class RGAPlaceholderExpansionTest {

    private SessionStateRegistry registry;
    private CareerCacheManager careerCacheManager;
    private RGAPlaceholderExpansion expansion;

    @BeforeEach
    public void setUp() {
        registry = new SessionStateRegistry();
        careerCacheManager = new CareerCacheManager(null, Logger.getLogger("ExpansionTestLogger"));
        expansion = new RGAPlaceholderExpansion(registry, careerCacheManager);
    }

    private OfflinePlayer createMockPlayer(UUID uuid) {
        return (OfflinePlayer) Proxy.newProxyInstance(
                OfflinePlayer.class.getClassLoader(),
                new Class<?>[]{OfflinePlayer.class},
                (proxy, method, args) -> {
                    if ("getUniqueId".equals(method.getName())) {
                        return uuid;
                    }
                    if ("getName".equals(method.getName())) {
                        return "TestPlayer";
                    }
                    return null;
                }
        );
    }

    @Test
    public void testExpansionMetadata() {
        assertEquals("rga", expansion.getIdentifier());
        assertEquals("Ronlab", expansion.getAuthor());
        assertEquals("1.0.3", expansion.getVersion());
        assertTrue(expansion.persist());
        assertTrue(expansion.canRegister());
    }

    @Test
    public void testPlaceholderRequestHubDefaults() {
        UUID uuid = UUID.randomUUID();
        OfflinePlayer mockPlayer = createMockPlayer(uuid);

        assertEquals("Hub", expansion.onRequest(mockPlayer, "minigame"));
        assertEquals("rga:hub", expansion.onRequest(mockPlayer, "minigame_id"));
        assertEquals("Hub", expansion.onRequest(mockPlayer, "arena"));
        assertEquals("0", expansion.onRequest(mockPlayer, "player_count"));
        assertEquals("HUB", expansion.onRequest(mockPlayer, "match_state"));
        assertEquals("0", expansion.onRequest(mockPlayer, "stat_total_wins"));
        assertEquals("0", expansion.onRequest(mockPlayer, "stat_games_played"));
        assertEquals("None", expansion.onRequest(mockPlayer, "stat_favorite_game"));
        assertEquals("0", expansion.onRequest(mockPlayer, "active_lobbies"));
        assertNotNull(expansion.onRequest(mockPlayer, "server_online"));
        assertNotNull(expansion.onRequest(mockPlayer, "server_max_players"));
        assertNull(expansion.onRequest(mockPlayer, "invalid_placeholder"));
    }

    @Test
    public void testPlaceholderRequestActiveMinigameAndCareerStats() {
        UUID uuid = UUID.randomUUID();
        OfflinePlayer mockPlayer = createMockPlayer(uuid);

        MinigameStartEvent startEvent = new MinigameStartEvent("rga:turfwars", "Turf Wars", "turf_map_3", List.of(uuid));
        registry.recordMinigameStart(startEvent);
        careerCacheManager.increment(uuid, true, "Turf Wars");

        assertEquals("Turf Wars", expansion.onRequest(mockPlayer, "minigame"));
        assertEquals("rga:turfwars", expansion.onRequest(mockPlayer, "minigame_id"));
        assertEquals("turf_map_3", expansion.onRequest(mockPlayer, "arena"));
        assertEquals("1", expansion.onRequest(mockPlayer, "player_count"));
        assertEquals("IN_GAME", expansion.onRequest(mockPlayer, "match_state"));
        assertEquals("1", expansion.onRequest(mockPlayer, "stat_total_wins"));
        assertEquals("1", expansion.onRequest(mockPlayer, "stat_games_played"));
        assertEquals("Turf Wars", expansion.onRequest(mockPlayer, "stat_favorite_game"));
        assertEquals("1", expansion.onRequest(mockPlayer, "active_lobbies"));
    }

    @Test
    public void testNullSafety() {
        assertEquals("", expansion.onRequest(null, "minigame"));
        assertEquals("0", expansion.onRequest(null, "active_lobbies"));
        assertNotNull(expansion.onRequest(null, "server_online"));
        assertNotNull(expansion.onRequest(null, "server_max_players"));
    }
}
