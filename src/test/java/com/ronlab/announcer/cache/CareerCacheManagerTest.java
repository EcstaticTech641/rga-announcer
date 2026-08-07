package com.ronlab.announcer.cache;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

public class CareerCacheManagerTest {

    private CareerCacheManager cacheManager;
    private Logger logger;

    @BeforeEach
    public void setUp() {
        logger = Logger.getLogger("CareerCacheManagerTestLogger");
        cacheManager = new CareerCacheManager(null, logger);
    }

    @Test
    public void testDefaultStatsWhenEmpty() {
        UUID uuid = UUID.randomUUID();
        assertEquals(0, cacheManager.getWins(uuid));
        assertEquals(0, cacheManager.getGamesPlayed(uuid));
        assertEquals("None", cacheManager.getFavoriteGame(uuid));
    }

    @Test
    public void testIncrementWinAndGameCount() {
        UUID uuid = UUID.randomUUID();
        cacheManager.increment(uuid, true, "Turf Wars");

        assertEquals(1, cacheManager.getWins(uuid));
        assertEquals(1, cacheManager.getGamesPlayed(uuid));
        assertEquals("Turf Wars", cacheManager.getFavoriteGame(uuid));

        cacheManager.increment(uuid, false, "Turf Wars");
        assertEquals(1, cacheManager.getWins(uuid));
        assertEquals(2, cacheManager.getGamesPlayed(uuid));
    }

    @Test
    public void testEvictOnQuit() {
        UUID uuid = UUID.randomUUID();
        cacheManager.increment(uuid, true, "SumoGame");
        assertEquals(1, cacheManager.getWins(uuid));

        cacheManager.evict(uuid);
        assertEquals(0, cacheManager.getWins(uuid));
        assertEquals("None", cacheManager.getFavoriteGame(uuid));
    }

    @Test
    public void testNullSafety() {
        assertDoesNotThrow(() -> cacheManager.hydrate(null));
        assertDoesNotThrow(() -> cacheManager.increment(null, true, null));
        assertDoesNotThrow(() -> cacheManager.evict(null));
        assertEquals(0, cacheManager.getWins(null));
        assertEquals(0, cacheManager.getGamesPlayed(null));
        assertEquals("None", cacheManager.getFavoriteGame(null));
    }
}
