package com.ronlab.announcer.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

public class ConfigManagerTest {

    private ConfigManager configManager;
    private Logger logger;

    @BeforeEach
    public void setUp() {
        logger = Logger.getLogger("ConfigManagerTestLogger");
        configManager = new ConfigManager(logger);
    }

    @Test
    public void testLoadFromNullConfig() {
        assertDoesNotThrow(() -> configManager.loadFromConfig(null));
        assertEquals("world_hub", configManager.getHubWorldName());
        assertFalse(configManager.isDiscordEnabled());
        assertEquals("", configManager.getDiscordWebhookUrl());
        assertTrue(configManager.isHubInteractiveEnabled());
        assertTrue(configManager.isSmpPlaintextEnabled());
        assertNotNull(configManager.getScoreboardTitle());
        assertNotNull(configManager.getScoreboardLines());
        assertTrue(configManager.getAllowedWorlds().contains("world_hub"));
    }

    @Test
    public void testLoadFromValidConfig() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("hub-world-name", "lobby");
        config.set("scoreboard.title", "<gold>Custom Lobby</gold>");
        config.set("scoreboard.allowed-worlds", List.of("HUB", "LOBBY_MAIN"));
        config.set("scoreboard.lines", List.of("<yellow>Line 1</yellow>", "<green>Line 2</green>"));
        config.set("notifications.first-join-broadcast", "<prefix> <player> is new!");
        config.set("notifications.session-welcome.title", "<green>Welcome</green>");
        config.set("discord.enabled", true);
        config.set("discord.webhook-url", "https://discord.com/api/webhooks/test-url");
        config.set("announcements.enable-hub-interactive", false);
        config.set("announcements.enable-smp-plaintext", true);

        configManager.loadFromConfig(config);

        assertEquals("lobby", configManager.getHubWorldName());
        assertEquals("<gold>Custom Lobby</gold>", configManager.getScoreboardTitle());
        assertTrue(configManager.getAllowedWorlds().contains("hub"));
        assertTrue(configManager.getAllowedWorlds().contains("lobby_main"));
        assertEquals(2, configManager.getScoreboardLines().size());
        assertEquals("<prefix> <player> is new!", configManager.getFirstJoinBroadcast());
        assertEquals("<green>Welcome</green>", configManager.getSessionWelcomeTitle());
        assertTrue(configManager.isDiscordEnabled());
        assertEquals("https://discord.com/api/webhooks/test-url", configManager.getDiscordWebhookUrl());
        assertFalse(configManager.isHubInteractiveEnabled());
        assertTrue(configManager.isSmpPlaintextEnabled());
    }

    @Test
    public void testLoadFromMissingKeys() {
        YamlConfiguration config = new YamlConfiguration();

        configManager.loadFromConfig(config);

        assertEquals("world_hub", configManager.getHubWorldName());
        assertFalse(configManager.isDiscordEnabled());
        assertEquals("", configManager.getDiscordWebhookUrl());
        assertTrue(configManager.isHubInteractiveEnabled());
        assertTrue(configManager.isSmpPlaintextEnabled());
        assertTrue(configManager.getAllowedWorlds().contains("world_hub"));
    }
}
