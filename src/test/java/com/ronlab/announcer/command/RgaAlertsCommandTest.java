package com.ronlab.announcer.command;

import com.ronlab.announcer.manager.AlertsManager;
import com.ronlab.announcer.stats.SessionStatsManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

public class RgaAlertsCommandTest {

    private AlertsManager alertsManager;
    private SessionStatsManager statsManager;
    private RgaAlertsCommand command;

    @BeforeEach
    public void setUp() {
        Logger logger = Logger.getLogger("CommandTestLogger");
        alertsManager = new AlertsManager(logger);
        statsManager = new SessionStatsManager();
        command = new RgaAlertsCommand(alertsManager, statsManager, logger);
    }

    @Test
    public void testPermission() {
        assertEquals("rga.alerts", command.permission());
    }

    @Test
    public void testSuggestions() {
        Collection<String> suggestionsEmpty = command.suggest(null, new String[]{""});
        assertTrue(suggestionsEmpty.contains("toggle"));
        assertTrue(suggestionsEmpty.contains("stats"));

        Collection<String> suggestionsSub = command.suggest(null, new String[]{"stats", "arena"});
        assertTrue(suggestionsSub.isEmpty());
    }

    @Test
    public void testAlertsToggleStateLogic() {
        UUID playerUuid = UUID.randomUUID();

        assertFalse(alertsManager.isOptedOut(playerUuid));
        boolean toggledOn = alertsManager.toggleAlerts(playerUuid);
        assertTrue(toggledOn);
        assertTrue(alertsManager.isOptedOut(playerUuid));

        boolean toggledOff = alertsManager.toggleAlerts(playerUuid);
        assertFalse(toggledOff);
        assertFalse(alertsManager.isOptedOut(playerUuid));
    }

    @Test
    public void testStatsRetrievalFromStatsManager() {
        String worldName = "arena-test-1";
        SessionStatsManager.MatchStatsRecord record = new SessionStatsManager.MatchStatsRecord(
                "rga:spleef",
                "Spleef",
                worldName,
                null,
                "TestWinner",
                45L,
                List.of(),
                java.util.Map.of(),
                System.currentTimeMillis()
        );
        statsManager.recordMatchStats(record);

        SessionStatsManager.MatchStatsRecord fetched = statsManager.getMatchStats(worldName);
        assertNotNull(fetched);
        assertEquals("Spleef", fetched.minigameName());
        assertEquals("TestWinner", fetched.winnerName());
    }
}
