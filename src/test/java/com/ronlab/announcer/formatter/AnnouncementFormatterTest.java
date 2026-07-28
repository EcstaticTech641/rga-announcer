package com.ronlab.announcer.formatter;

import com.ronlab.rga.api.event.MinigameConcludeEvent;
import com.ronlab.rga.api.event.MinigameStartEvent;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

public class AnnouncementFormatterTest {

    private final Logger logger = Logger.getLogger("TestLogger");

    @Test
    public void testFormatDuration() {
        assertEquals("0s", AnnouncementFormatter.formatDuration(0));
        assertEquals("45s", AnnouncementFormatter.formatDuration(45));
        assertEquals("1m 30s", AnnouncementFormatter.formatDuration(90));
        assertEquals("5m 0s", AnnouncementFormatter.formatDuration(300));
    }

    @Test
    public void testGetWinnerName() {
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();

        Map<UUID, Number> scores = Map.of(p1, 10, p2, 25);
        String winner = AnnouncementFormatter.getWinnerName(scores, List.of(p1, p2));

        // When offline in unit test without Bukkit server initialized, getPlayerName falls back to UUID substring
        assertNotNull(winner);
        assertNotEquals("N/A", winner);
    }

    @Test
    public void testNullEventHandling() {
        Component startComp = AnnouncementFormatter.buildStartBroadcast(null, logger);
        assertNotNull(startComp);

        Component concludeComp = AnnouncementFormatter.buildConcludeBroadcast(null, 60, logger);
        assertNotNull(concludeComp);

        Component plainStart = AnnouncementFormatter.buildPlainTextStart(null, logger);
        assertNotNull(plainStart);

        Component plainConclude = AnnouncementFormatter.buildPlainTextConclude(null, logger);
        assertNotNull(plainConclude);
    }

    @Test
    public void testEventWithNullFields() {
        MinigameStartEvent event = new MinigameStartEvent(null, null, null, null);
        Component startComp = AnnouncementFormatter.buildStartBroadcast(event, logger);
        assertNotNull(startComp);

        MinigameConcludeEvent concludeEvent = new MinigameConcludeEvent(null, null, null, null, null);
        Component concludeComp = AnnouncementFormatter.buildConcludeBroadcast(concludeEvent, 0, logger);
        assertNotNull(concludeComp);
    }
}
