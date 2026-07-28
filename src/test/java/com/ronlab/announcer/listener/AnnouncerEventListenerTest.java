package com.ronlab.announcer.listener;

import com.ronlab.announcer.manager.AlertsManager;
import com.ronlab.announcer.stats.SessionStatsManager;
import com.ronlab.rga.api.event.MinigameConcludeEvent;
import com.ronlab.rga.api.event.MinigameStartEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

public class AnnouncerEventListenerTest {

    private AnnouncerEventListener listener;

    @BeforeEach
    public void setUp() {
        AlertsManager alertsManager = new AlertsManager(Logger.getLogger("TestLogger"));
        SessionStatsManager statsManager = new SessionStatsManager();
        listener = new AnnouncerEventListener(alertsManager, statsManager, Logger.getLogger("TestLogger"));
    }

    @Test
    public void testIsHubWorldClassification() {
        assertTrue(listener.isHubWorld(null));
    }

    @Test
    public void testIsParticipantOrInMatchWorldNullPlayer() {
        assertFalse(listener.isParticipantOrInMatchWorld(null, "spleef-1", List.of(UUID.randomUUID())));
    }

    @Test
    public void testFailSafeOnNullEvents() {
        assertDoesNotThrow(() -> listener.onMinigameStart(null));
        assertDoesNotThrow(() -> listener.onMinigameConclude(null));
        assertDoesNotThrow(() -> listener.onGameRequestConclude(null));
    }

    @Test
    public void testFailSafeOnMalformedEventData() {
        MinigameStartEvent malformedStart = new MinigameStartEvent(null, null, null, null);
        assertDoesNotThrow(() -> listener.onMinigameStart(malformedStart));

        MinigameConcludeEvent malformedConclude = new MinigameConcludeEvent(null, null, null, null, null);
        assertDoesNotThrow(() -> listener.onMinigameConclude(malformedConclude));
    }
}
