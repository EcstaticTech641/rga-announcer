package com.ronlab.announcer.papi;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * Immutable data record representing a player's current minigame session state for O(1) PAPI placeholder lookups.
 */
@NullMarked
public record PlayerSessionState(
        String minigameId,
        String minigameName,
        String arenaName,
        int playerCount,
        String matchState,
        long startTimeMs
) {
    public static final PlayerSessionState HUB_STATE = new PlayerSessionState(
            "rga:hub",
            "Hub",
            "Hub",
            0,
            "HUB",
            0L
    );

    public PlayerSessionState {
        Objects.requireNonNull(minigameId, "minigameId cannot be null");
        Objects.requireNonNull(minigameName, "minigameName cannot be null");
        Objects.requireNonNull(arenaName, "arenaName cannot be null");
        Objects.requireNonNull(matchState, "matchState cannot be null");
    }
}
