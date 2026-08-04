package com.ronlab.announcer.manager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

public class AlertsManagerTest {

    private AlertsManager alertsManager;

    @BeforeEach
    public void setUp() {
        alertsManager = new AlertsManager(Logger.getLogger("TestLogger"));
    }

    @Test
    public void testToggleAlerts() {
        UUID player1 = UUID.randomUUID();

        assertFalse(alertsManager.isOptedOut(player1));

        boolean nowOptedOut = alertsManager.toggleAlerts(player1);
        assertTrue(nowOptedOut);
        assertTrue(alertsManager.isOptedOut(player1));

        boolean nowOptedIn = alertsManager.toggleAlerts(player1);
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
        newManager.loadOptOuts(file);

        assertTrue(newManager.isOptedOut(player1));
        assertTrue(newManager.isOptedOut(player2));
        assertEquals(2, newManager.getOptedOutPlayers().size());
    }

    @Test
    public void testAsyncPersistence(@TempDir Path tempDir) throws Exception {
        File file = tempDir.resolve("alerts.yml").toFile();

        UUID player1 = UUID.randomUUID();
        alertsManager.setOptedOut(player1, true);

        alertsManager.saveToDiskAsync(file).get(5, TimeUnit.SECONDS);

        assertTrue(file.exists());

        AlertsManager newManager = new AlertsManager(Logger.getLogger("TestLogger"));
        newManager.loadOptOuts(file);
        assertTrue(newManager.isOptedOut(player1));
    }

    @Test
    public void testConcurrentMutations() throws InterruptedException {
        int threadCount = 10;
        int operationsPerThread = 100;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        List<UUID> players = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            players.add(UUID.randomUUID());
        }

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                for (int j = 0; j < operationsPerThread; j++) {
                    UUID p = players.get(j % players.size());
                    alertsManager.toggleAlerts(p);
                }
            });
        }

        executor.shutdown();
        assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));

        assertDoesNotThrow(() -> alertsManager.getOptedOutPlayers().size());
    }

    @Test
    public void testNullUuidHandling() {
        assertFalse(alertsManager.isOptedOut(null));
    }
}
