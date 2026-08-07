package com.ronlab.announcer.papi;

import com.ronlab.rga.api.event.MinigameConcludeEvent;
import com.ronlab.rga.api.event.MinigameStartEvent;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe registry mapping player UUIDs to active session states for O(1) PAPI queries.
 * Updated on MinigameStartEvent and cleared on MinigameConcludeEvent.
 */
@NullMarked
public class SessionStateRegistry {

    private final Map<UUID, PlayerSessionState> playerStates = new ConcurrentHashMap<>();

    /**
     * Updates active player states when a minigame match starts.
     */
    public void recordMinigameStart(MinigameStartEvent event) {
        if (event == null) return;

        String minigameId = (event.getMinigameId() != null) ? event.getMinigameId() : "rga:minigame";
        String minigameName = (event.getMinigameName() != null) ? event.getMinigameName() : "Minigame";
        String arenaName = (event.getWorldName() != null) ? event.getWorldName() : "Arena";
        List<UUID> players = (event.getPlayerUuids() != null) ? event.getPlayerUuids() : List.of();
        int count = players.size();

        PlayerSessionState inGameState = new PlayerSessionState(
                minigameId,
                minigameName,
                arenaName,
                count,
                "IN_GAME",
                System.currentTimeMillis()
        );

        for (UUID uuid : players) {
            if (uuid != null) {
                playerStates.put(uuid, inGameState);
            }
        }
    }

    /**
     * Resets player states when a minigame match concludes.
     */
    public void recordMinigameConclude(MinigameConcludeEvent event) {
        if (event == null) return;

        List<UUID> players = (event.getPlayerUuids() != null) ? event.getPlayerUuids() : List.of();
        for (UUID uuid : players) {
            if (uuid != null) {
                playerStates.remove(uuid);
            }
        }
    }

    /**
     * Retrieves the current session state for a player UUID in O(1) time.
     * Returns HUB_STATE if player is not currently in an active match.
     */
    public PlayerSessionState getState(@Nullable UUID uuid) {
        if (uuid == null) {
            return PlayerSessionState.HUB_STATE;
        }
        return playerStates.getOrDefault(uuid, PlayerSessionState.HUB_STATE);
    }

    /**
     * Returns the count of distinct active session instances currently running across the network.
     */
    public int getActiveSessionCount() {
        return (int) playerStates.values().stream()
                .map(PlayerSessionState::arenaName)
                .distinct()
                .count();
    }

    public void clearAll() {
        playerStates.clear();
    }

    public Map<UUID, PlayerSessionState> getPlayerStates() {
        return playerStates;
    }
}
