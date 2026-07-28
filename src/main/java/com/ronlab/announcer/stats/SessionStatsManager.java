package com.ronlab.announcer.stats;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks minigame session start times and caches match conclusion statistics for interactive player queries.
 * <p>
 * Implements auto-eviction (TTL and capacity bounds) to prevent memory leaks over prolonged server runtimes.
 */
@NullMarked
public class SessionStatsManager {

    private static final long DEFAULT_TTL_MS = 60 * 60 * 1000L; // 1 hour TTL
    private static final int MAX_CACHED_MATCHES = 50;

    private final Map<String, Long> sessionStartTimes = new ConcurrentHashMap<>();
    private final Map<String, MatchStatsRecord> cachedMatchStats = new ConcurrentHashMap<>();

    /**
     * Record representing the cached statistics of a concluded match.
     */
    public record MatchStatsRecord(
            String minigameId,
            String minigameName,
            String worldName,
            @Nullable UUID winnerUuid,
            String winnerName,
            long durationSeconds,
            List<UUID> playerUuids,
            Map<UUID, Number> scores,
            long timestampMs
    ) {
        public MatchStatsRecord {
            playerUuids = List.copyOf(playerUuids);
            scores = Map.copyOf(scores);
        }
    }

    /**
     * Records the start timestamp for a minigame world/session.
     *
     * @param worldName world or session identifier
     */
    public void recordSessionStart(String worldName) {
        if (worldName == null || worldName.isBlank()) return;
        sessionStartTimes.put(worldName.toLowerCase().trim(), System.currentTimeMillis());
        cleanupStaleData();
    }

    /**
     * Calculates the duration of a session in seconds based on recorded start time.
     *
     * @param worldName world or session identifier
     * @return duration in seconds, or 0 if start time was not recorded
     */
    public long getSessionDurationSeconds(String worldName) {
        if (worldName == null || worldName.isBlank()) return 0L;
        Long startTime = sessionStartTimes.remove(worldName.toLowerCase().trim());
        if (startTime == null) return 0L;
        long elapsedMs = System.currentTimeMillis() - startTime;
        return Math.max(0L, elapsedMs / 1000L);
    }

    /**
     * Caches match conclusion stats and cleans up stale records.
     *
     * @param stats match statistics record
     */
    public void recordMatchStats(MatchStatsRecord stats) {
        cleanupStaleData();
        cachedMatchStats.put(stats.worldName().toLowerCase().trim(), stats);

        // Capacity eviction: remove oldest if exceeding limit
        if (cachedMatchStats.size() > MAX_CACHED_MATCHES) {
            String oldestKey = cachedMatchStats.entrySet().stream()
                    .min(Map.Entry.comparingByValue((a, b) -> Long.compare(a.timestampMs(), b.timestampMs())))
                    .map(Map.Entry::getKey)
                    .orElse(null);
            if (oldestKey != null) {
                cachedMatchStats.remove(oldestKey);
            }
        }
    }

    /**
     * Retrieves cached match statistics for a world or session identifier.
     *
     * @param worldName world or session identifier
     * @return cached stats or null if expired or not found
     */
    public @Nullable MatchStatsRecord getMatchStats(String worldName) {
        if (worldName == null || worldName.isBlank()) return null;
        cleanupStaleData();
        return cachedMatchStats.get(worldName.toLowerCase().trim());
    }

    /**
     * Evicts expired records exceeding the TTL.
     */
    public synchronized void cleanupStaleData() {
        long now = System.currentTimeMillis();

        // Evict start times older than 2 hours (orphaned sessions)
        sessionStartTimes.entrySet().removeIf(entry -> (now - entry.getValue()) > (2 * DEFAULT_TTL_MS));

        // Evict match stats older than TTL
        cachedMatchStats.entrySet().removeIf(entry -> (now - entry.getValue().timestampMs()) > DEFAULT_TTL_MS);
    }

    /**
     * Clears all session stats caches.
     */
    public void clearAll() {
        sessionStartTimes.clear();
        cachedMatchStats.clear();
    }
}
