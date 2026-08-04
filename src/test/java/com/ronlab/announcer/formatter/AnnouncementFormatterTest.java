package com.ronlab.announcer.formatter;

import com.ronlab.rga.api.event.MinigameConcludeEvent;
import com.ronlab.rga.api.event.MinigameStartEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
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

        assertNotNull(winner);
        assertNotEquals("N/A", winner);
    }

    @Test
    public void testFormatStartAnnouncementComponents() {
        UUID host = UUID.randomUUID();
        MinigameStartEvent event = new MinigameStartEvent("rga:spleef", "Spleef", "spleef-arena-1", List.of(host));

        Component startComp = AnnouncementFormatter.formatStartAnnouncement(event, logger);
        assertNotNull(startComp);

        String serialized = startComp.toString();
        assertTrue(serialized.contains("/rga spectate spleef-arena-1"));
        assertTrue(serialized.contains("Spleef"));
        assertTrue(serialized.contains("spleef-arena-1"));
    }

    @Test
    public void testFormatConcludeAnnouncementComponents() {
        UUID winner = UUID.randomUUID();
        MinigameConcludeEvent event = new MinigameConcludeEvent("rga:spleef", "Spleef", "spleef-arena-1", List.of(winner), Map.of(winner, 100));

        Component concludeComp = AnnouncementFormatter.formatConcludeAnnouncement(event, 90, logger);
        assertNotNull(concludeComp);

        String serialized = concludeComp.toString();
        assertTrue(serialized.contains("/rga alerts stats spleef-arena-1"));
        assertTrue(serialized.contains("Spleef"));
        assertTrue(serialized.contains("1m 30s"));
    }

    @Test
    public void testFormatPlaintextAnnouncement() {
        Component plainStart = AnnouncementFormatter.formatPlaintextStart(null, logger);
        assertNotNull(plainStart);

        Component plainConclude = AnnouncementFormatter.formatPlaintextConclude(null, logger);
        assertNotNull(plainConclude);

        Component genericPlain = AnnouncementFormatter.formatPlaintextAnnouncement("Test Custom Announcement");
        assertNotNull(genericPlain);
        assertTrue(genericPlain.toString().contains("Test Custom Announcement"));
    }

    @Test
    public void testNullEventHandling() {
        Component startComp = AnnouncementFormatter.formatStartAnnouncement(null, logger);
        assertNotNull(startComp);

        Component concludeComp = AnnouncementFormatter.formatConcludeAnnouncement(null, 60, logger);
        assertNotNull(concludeComp);
    }

    @Test
    public void testEventWithNullFields() {
        MinigameStartEvent event = new MinigameStartEvent(null, null, null, null);
        Component startComp = AnnouncementFormatter.formatStartAnnouncement(event, logger);
        assertNotNull(startComp);

        MinigameConcludeEvent concludeEvent = new MinigameConcludeEvent(null, null, null, null, null);
        Component concludeComp = AnnouncementFormatter.formatConcludeAnnouncement(concludeEvent, 0, logger);
        assertNotNull(concludeComp);
    }
}
