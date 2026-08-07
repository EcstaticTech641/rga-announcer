package com.ronlab.announcer.papi;

import com.ronlab.rga.api.event.MinigameConcludeEvent;
import com.ronlab.rga.api.event.MinigameStartEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class SessionStateRegistryTest {

    private SessionStateRegistry registry;

    @BeforeEach
    public void setUp() {
        registry = new SessionStateRegistry();
    }

    @Test
    public void testDefaultHubStateWhenUnmapped() {
        PlayerSessionState state = registry.getState(UUID.randomUUID());
        assertNotNull(state);
        assertEquals("Hub", state.minigameName());
        assertEquals("rga:hub", state.minigameId());
        assertEquals("Hub", state.arenaName());
        assertEquals(0, state.playerCount());
        assertEquals("HUB", state.matchState());
    }

    @Test
    public void testRecordMinigameStartAndConclude() {
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        List<UUID> players = List.of(p1, p2);

        MinigameStartEvent startEvent = new MinigameStartEvent("rga:turfwars", "Turf Wars", "turf_arena_1", players);
        registry.recordMinigameStart(startEvent);

        PlayerSessionState p1State = registry.getState(p1);
        assertEquals("Turf Wars", p1State.minigameName());
        assertEquals("rga:turfwars", p1State.minigameId());
        assertEquals("turf_arena_1", p1State.arenaName());
        assertEquals(2, p1State.playerCount());
        assertEquals("IN_GAME", p1State.matchState());

        MinigameConcludeEvent concludeEvent = new MinigameConcludeEvent("rga:turfwars", "Turf Wars", "turf_arena_1", players, Map.of());
        registry.recordMinigameConclude(concludeEvent);

        PlayerSessionState p1StateAfter = registry.getState(p1);
        assertEquals("Hub", p1StateAfter.minigameName());
        assertEquals("HUB", p1StateAfter.matchState());
    }

    @Test
    public void testNullSafety() {
        assertDoesNotThrow(() -> registry.recordMinigameStart(null));
        assertDoesNotThrow(() -> registry.recordMinigameConclude(null));
        assertEquals(PlayerSessionState.HUB_STATE, registry.getState(null));
    }
}
