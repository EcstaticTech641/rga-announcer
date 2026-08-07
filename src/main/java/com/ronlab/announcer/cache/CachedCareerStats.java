package com.ronlab.announcer.cache;

import org.jspecify.annotations.NullMarked;

import java.util.Objects;

/**
 * Immutable record representing cached career statistics for a player.
 */
@NullMarked
public record CachedCareerStats(int wins, int gamesPlayed, String favoriteGame) {

    public static final CachedCareerStats EMPTY = new CachedCareerStats(0, 0, "None");

    public CachedCareerStats {
        if (favoriteGame == null || favoriteGame.isBlank()) {
            favoriteGame = "None";
        }
    }
}
