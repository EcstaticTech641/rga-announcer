package com.ronlab.announcer.stats;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class SessionStatsManagerTest {

    private SessionStatsManager statsManager;

    @BeforeEach
    public void setUp() {
        statsManager = new SessionStatsManager();
    }

    @Test
    public void testSessionDurationCalculation() throws InterruptedException {
        String world = "arena-1";
        statsManager.recordSessionStart(world);

        Thread.sleep(50);

        long duration = statsManager.getSessionDurationSeconds(world);
        assertTrue(duration >= 0);
    }

    @Test
    public void testRecordAndRetrieveMatchStats() {
        String world = "spleef-arena";
        UUID winner = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();

        SessionStatsManager.MatchStatsRecord record = new SessionStatsManager.MatchStatsRecord(
                "rga:spleef",
                "Spleef",
                world,
                winner,
                "WinnerPlayer",
                120L,
                List.of(winner, player2),
                Map.of(winner, 10, player2, 5),
                System.currentTimeMillis()
        );

        statsManager.recordMatchStats(record);

        SessionStatsManager.MatchStatsRecord retrieved = statsManager.getMatchStats(world);
        assertNotNull(retrieved);
        assertEquals("Spleef", retrieved.minigameName());
        assertEquals("WinnerPlayer", retrieved.winnerName());
        assertEquals(120L, retrieved.durationSeconds());
    }

    @Test
    public void testCapacityEviction() {
        for (int i = 0; i < 60; i++) {
            String arena = "arena-" + i;
            SessionStatsManager.MatchStatsRecord record = new SessionStatsManager.MatchStatsRecord(
                    "rga:game",
                    "Game",
                    arena,
                    null,
                    "Player",
                    30L,
                    List.of(),
                    Map.of(),
                    System.currentTimeMillis() + i
            );
            statsManager.recordMatchStats(record);
        }

        // Oldest match (arena-0) should have been evicted due to max capacity of 50
        assertNull(statsManager.getMatchStats("arena-0"));
        // Recent match (arena-59) should be present
        assertNotNull(statsManager.getMatchStats("arena-59"));
    }
}
