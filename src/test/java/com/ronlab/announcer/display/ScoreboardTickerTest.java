package com.ronlab.announcer.display;

import org.junit.jupiter.api.Test;

import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

public class ScoreboardTickerTest {

    @Test
    public void testScoreboardTickerRunNullSafety() {
        Logger logger = Logger.getLogger("ScoreboardTickerTestLogger");
        DisplayManager displayManager = new DisplayManager(null, logger);
        ScoreboardTicker ticker = new ScoreboardTicker(displayManager);

        assertDoesNotThrow(ticker::run);
    }
}
