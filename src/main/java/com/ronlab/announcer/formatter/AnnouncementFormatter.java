package com.ronlab.announcer.formatter;

import com.ronlab.rga.api.event.MinigameConcludeEvent;
import com.ronlab.rga.api.event.MinigameStartEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Utility responsible for constructing Kyori Adventure components for announcements,
 * hover cards, and interactive buttons.
 */
@NullMarked
public class AnnouncementFormatter {

    private static final Component PREFIX = Component.text("[Ronlab] ", NamedTextColor.GOLD, TextDecoration.BOLD);

    /**
     * Builds full interactive broadcast component for MinigameStartEvent (for Hub players).
     */
    public static Component formatStartAnnouncement(@Nullable MinigameStartEvent event, @Nullable Logger logger) {
        return buildStartBroadcast(event, logger);
    }

    /**
     * Alias for {@link #formatStartAnnouncement(MinigameStartEvent, Logger)}.
     */
    public static Component buildStartBroadcast(@Nullable MinigameStartEvent event, @Nullable Logger logger) {
        try {
            String minigameName = (event != null && event.getMinigameName() != null && !event.getMinigameName().isBlank())
                    ? event.getMinigameName() : "Minigame";
            String arenaName = (event != null && event.getWorldName() != null && !event.getWorldName().isBlank())
                    ? event.getWorldName() : "Arena";
            List<UUID> players = (event != null && event.getPlayerUuids() != null) ? event.getPlayerUuids() : List.of();

            String hostName = getHostName(players);
            int playerCount = players.size();

            // Hover tooltip card
            Component hoverTooltip = Component.text()
                    .append(Component.text("★ Minigame Details ★\n", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD))
                    .append(Component.text("Mode: ", NamedTextColor.GRAY))
                    .append(Component.text(minigameName + "\n", NamedTextColor.AQUA))
                    .append(Component.text("Arena: ", NamedTextColor.GRAY))
                    .append(Component.text(arenaName + "\n", NamedTextColor.YELLOW))
                    .append(Component.text("Players: ", NamedTextColor.GRAY))
                    .append(Component.text(playerCount + " participant(s)", NamedTextColor.GREEN))
                    .build();

            // Interactive minigame name with hover card
            Component interactiveGameName = Component.text(minigameName, NamedTextColor.AQUA, TextDecoration.BOLD)
                    .hoverEvent(HoverEvent.showText(hoverTooltip));

            // Interactive [Spectate] button
            Component spectateButton = Component.text("[Spectate]", NamedTextColor.GREEN, TextDecoration.BOLD)
                    .clickEvent(ClickEvent.runCommand("/rga spectate " + arenaName))
                    .hoverEvent(HoverEvent.showText(Component.text("Click to spectate this match in " + arenaName, NamedTextColor.GREEN)));

            return Component.text()
                    .append(PREFIX)
                    .append(Component.text(hostName, NamedTextColor.WHITE))
                    .append(Component.text(" started a match of ", NamedTextColor.YELLOW))
                    .append(interactiveGameName)
                    .append(Component.text(" in ", NamedTextColor.YELLOW))
                    .append(Component.text(arenaName, NamedTextColor.WHITE))
                    .append(Component.text("! ", NamedTextColor.YELLOW))
                    .append(spectateButton)
                    .build();
        } catch (Throwable t) {
            if (logger != null) {
                logger.warning("[rga-announcer] Failed to format start broadcast: " + t.getMessage());
            }
            return PREFIX.append(Component.text("A minigame match has started!", NamedTextColor.YELLOW));
        }
    }

    /**
     * Builds full interactive broadcast component for MinigameConcludeEvent (for Hub players).
     */
    public static Component formatConcludeAnnouncement(@Nullable MinigameConcludeEvent event, long durationSeconds, @Nullable Logger logger) {
        return buildConcludeBroadcast(event, durationSeconds, logger);
    }

    /**
     * Alias for {@link #formatConcludeAnnouncement(MinigameConcludeEvent, long, Logger)}.
     */
    public static Component buildConcludeBroadcast(@Nullable MinigameConcludeEvent event, long durationSeconds, @Nullable Logger logger) {
        try {
            String minigameName = (event != null && event.getMinigameName() != null && !event.getMinigameName().isBlank())
                    ? event.getMinigameName() : "Minigame";
            String arenaName = (event != null && event.getWorldName() != null && !event.getWorldName().isBlank())
                    ? event.getWorldName() : "Arena";
            Map<UUID, Number> scores = (event != null && event.getScores() != null) ? event.getScores() : Map.of();
            List<UUID> players = (event != null && event.getPlayerUuids() != null) ? event.getPlayerUuids() : List.of();

            String winnerName = getWinnerName(scores, players);
            String formattedTime = formatDuration(durationSeconds);

            // Interactive [View Stats] button
            Component statsButton = Component.text("[View Stats]", NamedTextColor.GOLD, TextDecoration.BOLD)
                    .clickEvent(ClickEvent.runCommand("/rga alerts stats " + arenaName))
                    .hoverEvent(HoverEvent.showText(Component.text("Click to view full match statistics!", NamedTextColor.GOLD)));

            return Component.text()
                    .append(PREFIX)
                    .append(Component.text(minigameName, NamedTextColor.AQUA, TextDecoration.BOLD))
                    .append(Component.text(" in ", NamedTextColor.YELLOW))
                    .append(Component.text(arenaName, NamedTextColor.WHITE))
                    .append(Component.text(" concluded! Winner: ", NamedTextColor.YELLOW))
                    .append(Component.text(winnerName, NamedTextColor.GREEN, TextDecoration.BOLD))
                    .append(Component.text(" (" + formattedTime + "). ", NamedTextColor.GRAY))
                    .append(statsButton)
                    .build();
        } catch (Throwable t) {
            if (logger != null) {
                logger.warning("[rga-announcer] Failed to format conclude broadcast: " + t.getMessage());
            }
            return PREFIX.append(Component.text("A minigame match has concluded!", NamedTextColor.YELLOW));
        }
    }

    /**
     * Builds subtle single-line plain text start message for SMP/Creative players.
     */
    public static Component formatPlaintextStart(@Nullable MinigameStartEvent event, @Nullable Logger logger) {
        return buildPlainTextStart(event, logger);
    }

    /**
     * Alias for {@link #formatPlaintextStart(MinigameStartEvent, Logger)}.
     */
    public static Component buildPlainTextStart(@Nullable MinigameStartEvent event, @Nullable Logger logger) {
        try {
            String minigameName = (event != null && event.getMinigameName() != null && !event.getMinigameName().isBlank())
                    ? event.getMinigameName() : "Minigame";
            return Component.text("[Ronlab] A " + minigameName + " match just started.", NamedTextColor.GRAY);
        } catch (Throwable t) {
            return Component.text("[Ronlab] A minigame match just started.", NamedTextColor.GRAY);
        }
    }

    /**
     * Builds subtle single-line plain text conclusion message for SMP/Creative players.
     */
    public static Component formatPlaintextConclude(@Nullable MinigameConcludeEvent event, @Nullable Logger logger) {
        return buildPlainTextConclude(event, logger);
    }

    /**
     * Alias for {@link #formatPlaintextConclude(MinigameConcludeEvent, Logger)}.
     */
    public static Component buildPlainTextConclude(@Nullable MinigameConcludeEvent event, @Nullable Logger logger) {
        try {
            String minigameName = (event != null && event.getMinigameName() != null && !event.getMinigameName().isBlank())
                    ? event.getMinigameName() : "Minigame";
            String winnerName = (event != null) ? getWinnerName(event.getScores(), event.getPlayerUuids()) : "N/A";
            return Component.text("[Ronlab] " + minigameName + " match concluded. Winner: " + winnerName + ".", NamedTextColor.GRAY);
        } catch (Throwable t) {
            return Component.text("[Ronlab] A minigame match concluded.", NamedTextColor.GRAY);
        }
    }

    /**
     * Builds generic plain text announcement component.
     */
    public static Component formatPlaintextAnnouncement(@Nullable String message) {
        String content = (message != null && !message.isBlank()) ? message : "Announcement";
        return Component.text("[Ronlab] " + content, NamedTextColor.GRAY);
    }

    /**
     * Builds private summary stats card component for a player clicking [View Stats].
     */
    public static Component buildPrivateStatsSummary(String minigameName, String arenaName, String winnerName, long durationSeconds, Map<UUID, Number> scores) {
        String formattedTime = formatDuration(durationSeconds);

        TextComponent.Builder builder = Component.text()
                .append(Component.text("═══════════════════════════════════════\n", NamedTextColor.DARK_GRAY))
                .append(Component.text("       ★ MATCH STATISTICS SUMMARY ★      \n", NamedTextColor.GOLD, TextDecoration.BOLD))
                .append(Component.text("Minigame: ", NamedTextColor.GRAY))
                .append(Component.text(minigameName + "\n", NamedTextColor.AQUA))
                .append(Component.text("Arena: ", NamedTextColor.GRAY))
                .append(Component.text(arenaName + "\n", NamedTextColor.YELLOW))
                .append(Component.text("Winner: ", NamedTextColor.GRAY))
                .append(Component.text(winnerName + "\n", NamedTextColor.GREEN, TextDecoration.BOLD))
                .append(Component.text("Duration: ", NamedTextColor.GRAY))
                .append(Component.text(formattedTime + "\n", NamedTextColor.WHITE));

        if (scores != null && !scores.isEmpty()) {
            builder.append(Component.text("\nScores:\n", NamedTextColor.GRAY, TextDecoration.UNDERLINED));
            scores.entrySet().stream()
                    .sorted((e1, e2) -> Double.compare(e2.getValue().doubleValue(), e1.getValue().doubleValue()))
                    .limit(10)
                    .forEach(entry -> {
                        String name = getPlayerName(entry.getKey());
                        builder.append(Component.text(" • " + name + ": ", NamedTextColor.GRAY))
                               .append(Component.text(entry.getValue().toString() + "\n", NamedTextColor.YELLOW));
                    });
        }

        builder.append(Component.text("═══════════════════════════════════════", NamedTextColor.DARK_GRAY));
        return builder.build();
    }

    /**
     * Helper to resolve host player name.
     */
    public static String getHostName(List<UUID> players) {
        if (players != null && !players.isEmpty()) {
            UUID firstUuid = players.get(0);
            if (firstUuid != null) {
                return getPlayerName(firstUuid);
            }
        }
        return "Host";
    }

    /**
     * Helper to resolve winner player name from scores or player list.
     */
    public static String getWinnerName(Map<UUID, Number> scores, List<UUID> players) {
        if (scores != null && !scores.isEmpty()) {
            UUID winnerUuid = scores.entrySet().stream()
                    .max((e1, e2) -> Double.compare(e1.getValue().doubleValue(), e2.getValue().doubleValue()))
                    .map(Map.Entry::getKey)
                    .orElse(null);
            if (winnerUuid != null) {
                return getPlayerName(winnerUuid);
            }
        }
        if (players != null && !players.isEmpty() && players.get(0) != null) {
            return getPlayerName(players.get(0));
        }
        return "N/A";
    }

    /**
     * Helper to resolve player name by UUID, fallback to UUID string.
     */
    public static String getPlayerName(UUID uuid) {
        if (uuid == null) return "Unknown";
        try {
            if (Bukkit.getServer() != null) {
                Player player = Bukkit.getPlayer(uuid);
                if (player != null && player.isOnline()) {
                    return player.getName();
                }
                String offlineName = Bukkit.getOfflinePlayer(uuid).getName();
                if (offlineName != null && !offlineName.isBlank()) {
                    return offlineName;
                }
            }
        } catch (Throwable ignored) {}
        return uuid.toString().substring(0, 8);
    }

    /**
     * Formats duration in seconds into human readable string (e.g. 1m 23s or 45s).
     */
    public static String formatDuration(long seconds) {
        if (seconds <= 0) return "0s";
        long mins = seconds / 60;
        long secs = seconds % 60;
        if (mins > 0) {
            return mins + "m " + secs + "s";
        }
        return secs + "s";
    }
}
