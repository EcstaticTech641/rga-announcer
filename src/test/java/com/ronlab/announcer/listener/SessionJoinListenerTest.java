package com.ronlab.announcer.listener;

import com.ronlab.announcer.config.ConfigManager;
import com.ronlab.announcer.display.DisplayManager;
import com.ronlab.announcer.manager.AlertsManager;
import com.ronlab.announcer.manager.NotificationManager;
import com.ronlab.announcer.stats.SessionStatsManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

public class SessionJoinListenerTest {

    private SessionJoinListener listener;

    @BeforeEach
    public void setUp() {
        Logger logger = Logger.getLogger("SessionJoinListenerTestLogger");
        AlertsManager alertsManager = new AlertsManager(logger);
        SessionStatsManager statsManager = new SessionStatsManager();
        ConfigManager configManager = new ConfigManager(logger);
        NotificationManager notificationManager = new NotificationManager(null, alertsManager, statsManager, configManager, null, logger);
        DisplayManager displayManager = new DisplayManager(null, logger);

        listener = new SessionJoinListener(notificationManager, displayManager, logger);
    }

    @Test
    public void testFailSafeOnNullJoinEvent() {
        assertDoesNotThrow(() -> listener.onPlayerJoin(null));
    }
}
