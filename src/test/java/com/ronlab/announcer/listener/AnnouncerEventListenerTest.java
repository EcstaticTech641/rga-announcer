package com.ronlab.announcer.listener;

import com.ronlab.announcer.config.ConfigManager;
import com.ronlab.announcer.discord.DiscordWebhookBridge;
import com.ronlab.announcer.manager.AlertsManager;
import com.ronlab.announcer.stats.SessionStatsManager;
import com.ronlab.rga.api.event.MinigameConcludeEvent;
import com.ronlab.rga.api.event.MinigameStartEvent;
import com.ronlab.rga.api.event.RGAGameRequestConcludeEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

public class AnnouncerEventListenerTest {

    private AnnouncerEventListener listener;
    private AlertsManager alertsManager;
    private SessionStatsManager statsManager;
    private ConfigManager configManager;
    private DiscordWebhookBridge discordBridge;

    @BeforeEach
    public void setUp() {
        Logger logger = Logger.getLogger("EventListenerTestLogger");
        alertsManager = new AlertsManager(logger);
        statsManager = new SessionStatsManager();
        configManager = new ConfigManager(logger);
        discordBridge = new DiscordWebhookBridge(configManager, logger);
        listener = new AnnouncerEventListener(alertsManager, statsManager, configManager, discordBridge, logger);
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

        RGAGameRequestConcludeEvent malformedRequest = new RGAGameRequestConcludeEvent(null, null, null, null, null, null);
        assertDoesNotThrow(() -> listener.onGameRequestConclude(malformedRequest));
    }

    @Test
    public void testSessionStatsRecordingOnMinigameEvents() {
        String worldName = "spleef-match-world";
        MinigameStartEvent startEvent = new MinigameStartEvent("rga:spleef", "Spleef", worldName, List.of());
        listener.onMinigameStart(startEvent);

        MinigameConcludeEvent concludeEvent = new MinigameConcludeEvent("rga:spleef", "Spleef", worldName, List.of(), java.util.Map.of());
        listener.onMinigameConclude(concludeEvent);

        SessionStatsManager.MatchStatsRecord stats = statsManager.getMatchStats(worldName);
        assertNotNull(stats);
        assertEquals("Spleef", stats.minigameName());
        assertEquals(worldName, stats.worldName());
    }
}
