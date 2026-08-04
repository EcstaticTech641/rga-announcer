package com.ronlab.announcer.discord;

import com.ronlab.announcer.config.ConfigManager;
import com.ronlab.rga.api.event.MinigameConcludeEvent;
import com.ronlab.rga.api.event.MinigameStartEvent;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

public class DiscordWebhookBridgeTest {

    private ConfigManager configManager;
    private DiscordWebhookBridge discordBridge;
    private Logger logger;

    @BeforeEach
    public void setUp() {
        logger = Logger.getLogger("DiscordTestLogger");
        configManager = new ConfigManager(logger);
        discordBridge = new DiscordWebhookBridge(configManager, logger);
    }

    @AfterEach
    public void tearDown() {
        if (discordBridge != null) {
            discordBridge.shutdown();
        }
    }

    @Test
    public void testBuildStartJsonPayload() {
        UUID host = UUID.randomUUID();
        MinigameStartEvent event = new MinigameStartEvent("rga:spleef", "Spleef", "spleef-arena", List.of(host));

        String json = discordBridge.buildStartJsonPayload(event);
        assertNotNull(json);
        assertTrue(json.contains("Spleef"));
        assertTrue(json.contains("spleef-arena"));
        assertTrue(json.contains("3066993")); // Start green color
        assertTrue(json.contains("Host"));
    }

    @Test
    public void testBuildConcludeJsonPayload() {
        UUID winner = UUID.randomUUID();
        MinigameConcludeEvent event = new MinigameConcludeEvent("rga:spleef", "Spleef", "spleef-arena", List.of(winner), Map.of(winner, 100));

        String json = discordBridge.buildConcludeJsonPayload(event, 90);
        assertNotNull(json);
        assertTrue(json.contains("Spleef"));
        assertTrue(json.contains("spleef-arena"));
        assertTrue(json.contains("15844367")); // Conclude gold color
        assertTrue(json.contains("1m 30s"));
    }

    @Test
    public void testDisabledStateBypass() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.set("discord.enabled", false);
        config.set("discord.webhook-url", "https://discord.com/api/webhooks/dummy");
        configManager.loadFromConfig(config);

        CompletableFuture<Void> future = discordBridge.sendMatchStartEmbed(null);
        assertNotNull(future);
        // Completed future immediately when disabled
        future.get(1, TimeUnit.SECONDS);
    }

    @Test
    public void testEmptyUrlBypass() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.set("discord.enabled", true);
        config.set("discord.webhook-url", "");
        configManager.loadFromConfig(config);

        CompletableFuture<Void> future = discordBridge.sendMatchStartEmbed(null);
        assertNotNull(future);
        future.get(1, TimeUnit.SECONDS);
    }

    @Test
    public void testNullEventResilience() {
        assertDoesNotThrow(() -> {
            String jsonStart = discordBridge.buildStartJsonPayload(null);
            assertNotNull(jsonStart);

            String jsonConclude = discordBridge.buildConcludeJsonPayload(null, 0);
            assertNotNull(jsonConclude);
        });
    }
}
