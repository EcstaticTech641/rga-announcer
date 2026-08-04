package com.ronlab.announcer.manager;

import org.bukkit.configuration.file.YamlConfiguration;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Manages player opt-out preferences for game announcement alerts.
 * <p>
 * Maintains a thread-safe set of player UUIDs who have opted out of broadcasts,
 * supporting asynchronous file persistence to local {@code alerts.yml}.
 */
@NullMarked
public class AlertsManager {

    private final Set<UUID> optedOutPlayers = ConcurrentHashMap.newKeySet();
    private final Logger logger;

    public AlertsManager(Logger logger) {
        this.logger = logger;
    }

    /**
     * Checks if the given player UUID is opted out of announcements.
     *
     * @param uuid player UUID to check
     * @return true if opted out, false otherwise
     */
    public boolean isOptedOut(@Nullable UUID uuid) {
        if (uuid == null) {
            return false;
        }
        return optedOutPlayers.contains(uuid);
    }

    /**
     * Toggles the opt-out status for the specified player UUID.
     * Alias for {@link #toggleOptOut(UUID)}.
     *
     * @param uuid player UUID to toggle
     * @return true if player is now opted out, false if player is now opted in
     */
    public boolean toggleAlerts(UUID uuid) {
        return toggleOptOut(uuid);
    }

    /**
     * Toggles the opt-out status for the specified player UUID.
     *
     * @param uuid player UUID to toggle
     * @return true if player is now opted out, false if player is now opted in
     */
    public boolean toggleOptOut(UUID uuid) {
        if (optedOutPlayers.contains(uuid)) {
            optedOutPlayers.remove(uuid);
            return false;
        } else {
            optedOutPlayers.add(uuid);
            return true;
        }
    }

    /**
     * Explicitly sets opt-out status for the specified player UUID.
     *
     * @param uuid   player UUID
     * @param optOut true to opt out, false to opt in
     */
    public void setOptedOut(UUID uuid, boolean optOut) {
        if (optOut) {
            optedOutPlayers.add(uuid);
        } else {
            optedOutPlayers.remove(uuid);
        }
    }

    /**
     * Returns an unmodifiable set of all currently opted-out player UUIDs.
     */
    public Set<UUID> getOptedOutPlayers() {
        return Collections.unmodifiableSet(optedOutPlayers);
    }

    /**
     * Loads opted-out player UUIDs from disk file.
     * Alias for {@link #loadFromDisk(File)}.
     *
     * @param file target alerts.yml file
     */
    public void loadOptOuts(File file) {
        loadFromDisk(file);
    }

    /**
     * Loads opted-out player UUIDs from the given YAML file.
     *
     * @param file target alerts.yml file
     */
    public synchronized void loadFromDisk(File file) {
        optedOutPlayers.clear();
        if (!file.exists()) {
            return;
        }

        try {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
            List<String> rawUuids = config.getStringList("opted-out");
            for (String raw : rawUuids) {
                if (raw == null || raw.isBlank()) continue;
                try {
                    optedOutPlayers.add(UUID.fromString(raw.trim()));
                } catch (IllegalArgumentException e) {
                    logger.warning("[rga-announcer] Skipping invalid UUID in alerts.yml: " + raw);
                }
            }
            logger.info("[rga-announcer] Loaded " + optedOutPlayers.size() + " opted-out player(s) from alerts.yml");
        } catch (Throwable t) {
            logger.log(Level.SEVERE, "[rga-announcer] Failed to load alerts.yml from disk", t);
        }
    }

    /**
     * Asynchronously saves currently opted-out player UUIDs to the given YAML file.
     *
     * @param file target alerts.yml file
     * @return CompletableFuture representing the async save operation
     */
    public CompletableFuture<Void> saveToDiskAsync(File file) {
        return CompletableFuture.runAsync(() -> saveToDisk(file));
    }

    /**
     * Synchronously saves currently opted-out player UUIDs to the given YAML file.
     *
     * @param file target alerts.yml file
     */
    public synchronized void saveToDisk(File file) {
        try {
            if (!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }

            YamlConfiguration config = new YamlConfiguration();
            List<String> rawUuids = optedOutPlayers.stream()
                    .map(UUID::toString)
                    .sorted()
                    .toList();
            config.set("opted-out", rawUuids);
            config.save(file);
            logger.info("[rga-announcer] Saved " + rawUuids.size() + " opted-out player(s) to alerts.yml");
        } catch (IOException e) {
            logger.log(Level.SEVERE, "[rga-announcer] Failed to save alerts.yml to disk", e);
        } catch (Throwable t) {
            logger.log(Level.SEVERE, "[rga-announcer] Unexpected error saving alerts.yml to disk", t);
        }
    }
}
