package com.ronlab.announcer.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
        assertFalse(configManager.isDiscordEnabled());
        assertEquals("", configManager.getDiscordWebhookUrl());
        assertTrue(configManager.isHubInteractiveEnabled());
        assertTrue(configManager.isSmpPlaintextEnabled());
    }

    @Test
    public void testLoadFromValidConfig() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("discord.enabled", true);
        config.set("discord.webhook-url", "https://discord.com/api/webhooks/test-url");
        config.set("announcements.enable-hub-interactive", false);
        config.set("announcements.enable-smp-plaintext", true);

        configManager.loadFromConfig(config);

        assertTrue(configManager.isDiscordEnabled());
        assertEquals("https://discord.com/api/webhooks/test-url", configManager.getDiscordWebhookUrl());
        assertFalse(configManager.isHubInteractiveEnabled());
        assertTrue(configManager.isSmpPlaintextEnabled());
    }

    @Test
    public void testLoadFromMissingKeys() {
        YamlConfiguration config = new YamlConfiguration();

        configManager.loadFromConfig(config);

        assertFalse(configManager.isDiscordEnabled());
        assertEquals("", configManager.getDiscordWebhookUrl());
        assertTrue(configManager.isHubInteractiveEnabled());
        assertTrue(configManager.isSmpPlaintextEnabled());
    }
}
