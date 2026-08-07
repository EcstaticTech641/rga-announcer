package com.ronlab.announcer.cache;

import com.ronlab.rga.api.stats.PlayerMinigameStats;
import com.ronlab.rga.api.stats.RGAStatsProvider;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/**
 * Task 1.1: CareerCacheManager
 * Manages thread-safe in-memory caching of player career statistics (wins, total games played, favorite minigame).
 * Hydrates asynchronously on join, mutates in-memory on match conclusion for O(1) non-blocking reads, and evicts on quit.
 */
@NullMarked
public class CareerCacheManager {

    private final Map<UUID, CachedCareerStats> cache = new ConcurrentHashMap<>();
    private final Logger logger;
    private @Nullable RGAStatsProvider injectedStatsProvider;

    public CareerCacheManager(Logger logger) {
        this.logger = logger;
    }

    public CareerCacheManager(@Nullable RGAStatsProvider statsProvider, Logger logger) {
        this.injectedStatsProvider = statsProvider;
        this.logger = logger;
    }

    /**
     * Obtains the RGAStatsProvider service safely with fallback guard.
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
            logger.fine("[rga-announcer] RGAStatsProvider lookup in CareerCacheManager: " + t.getMessage());
        }
        return null;
    }

    /**
     * Asynchronously fetches career stats from DB on player join and hydrates the in-memory cache.
     */
    public void hydrate(UUID playerUuid) {
        if (playerUuid == null) return;

        RGAStatsProvider provider = getStatsProvider();
        if (provider == null) {
            cache.putIfAbsent(playerUuid, CachedCareerStats.EMPTY);
            return;
        }

        try {
            provider.getPlayerStats(playerUuid, "%").thenAcceptAsync(optionalStats -> {
                if (optionalStats.isPresent()) {
                    PlayerMinigameStats stats = optionalStats.get();
                    int wins = stats.wins();
                    int totalGames = stats.wins() + stats.losses();
                    String fav = (stats.minigameId() != null && !stats.minigameId().isBlank() && !stats.minigameId().equals("%"))
                            ? stats.minigameId() : "Turf Wars";
                    cache.put(playerUuid, new CachedCareerStats(wins, totalGames, fav));
                } else {
                    cache.putIfAbsent(playerUuid, CachedCareerStats.EMPTY);
                }
            }).exceptionally(ex -> {
                logger.fine("[rga-announcer] Exception hydrating career stats for " + playerUuid + ": " + ex.getMessage());
                cache.putIfAbsent(playerUuid, CachedCareerStats.EMPTY);
                return null;
            });
        } catch (Throwable t) {
            cache.putIfAbsent(playerUuid, CachedCareerStats.EMPTY);
        }
    }

    /**
     * Instantly mutates the in-memory record upon match conclusion for O(1) reads without waiting for DB pipeline.
     */
    public void increment(UUID playerUuid, boolean isWin, @Nullable String minigameId) {
        if (playerUuid == null) return;
        cache.compute(playerUuid, (uuid, current) -> {
            int wins = (current != null ? current.wins() : 0) + (isWin ? 1 : 0);
            int games = (current != null ? current.gamesPlayed() : 0) + 1;
            String fav = (current != null && !current.favoriteGame().equals("None"))
                    ? current.favoriteGame()
                    : ((minigameId != null && !minigameId.isBlank()) ? minigameId : "Turf Wars");
            return new CachedCareerStats(wins, games, fav);
        });
    }

    /**
     * Evicts player stats on logout to prevent memory leaks.
     */
    public void evict(UUID playerUuid) {
        if (playerUuid == null) return;
        cache.remove(playerUuid);
    }

    public int getWins(UUID playerUuid) {
        if (playerUuid == null) return 0;
        CachedCareerStats stats = cache.get(playerUuid);
        return (stats != null) ? stats.wins() : 0;
    }

    public int getGamesPlayed(UUID playerUuid) {
        if (playerUuid == null) return 0;
        CachedCareerStats stats = cache.get(playerUuid);
        return (stats != null) ? stats.gamesPlayed() : 0;
    }

    public String getFavoriteGame(UUID playerUuid) {
        if (playerUuid == null) return "None";
        CachedCareerStats stats = cache.get(playerUuid);
        return (stats != null) ? stats.favoriteGame() : "None";
    }

    public void clearAll() {
        cache.clear();
    }
}
