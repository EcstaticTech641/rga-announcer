package com.ronlab.announcer.manager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

public class AlertsManagerTest {

    private AlertsManager alertsManager;

    @BeforeEach
    public void setUp() {
        alertsManager = new AlertsManager(Logger.getLogger("TestLogger"));
    }

    @Test
    public void testToggleOptOut() {
        UUID player1 = UUID.randomUUID();

        assertFalse(alertsManager.isOptedOut(player1));

        boolean nowOptedOut = alertsManager.toggleOptOut(player1);
        assertTrue(nowOptedOut);
        assertTrue(alertsManager.isOptedOut(player1));

        boolean nowOptedIn = alertsManager.toggleOptOut(player1);
        assertFalse(nowOptedIn);
        assertFalse(alertsManager.isOptedOut(player1));
    }

    @Test
    public void testSetOptedOut() {
        UUID player1 = UUID.randomUUID();

        alertsManager.setOptedOut(player1, true);
        assertTrue(alertsManager.isOptedOut(player1));

        alertsManager.setOptedOut(player1, false);
        assertFalse(alertsManager.isOptedOut(player1));
    }

    @Test
    public void testPersistence(@TempDir Path tempDir) {
        File file = tempDir.resolve("alerts.yml").toFile();

        UUID player1 = UUID.randomUUID();
        UUID player2 = UUID.randomUUID();

        alertsManager.setOptedOut(player1, true);
        alertsManager.setOptedOut(player2, true);
        alertsManager.saveToDisk(file);

        assertTrue(file.exists());

        AlertsManager newManager = new AlertsManager(Logger.getLogger("TestLogger"));
        newManager.loadFromDisk(file);

        assertTrue(newManager.isOptedOut(player1));
        assertTrue(newManager.isOptedOut(player2));
        assertEquals(2, newManager.getOptedOutPlayers().size());
    }

    @Test
    public void testNullUuidHandling() {
        assertFalse(alertsManager.isOptedOut(null));
    }
}
