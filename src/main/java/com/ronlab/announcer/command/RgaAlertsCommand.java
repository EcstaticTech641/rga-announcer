package com.ronlab.announcer.command;

import com.ronlab.announcer.formatter.AnnouncementFormatter;
import com.ronlab.announcer.manager.AlertsManager;
import com.ronlab.announcer.stats.SessionStatsManager;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NullMarked;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Paper BasicCommand implementation for /rga alerts (toggle and stats viewing).
 */
@NullMarked
public class RgaAlertsCommand implements BasicCommand {

    private final AlertsManager alertsManager;
    private final SessionStatsManager statsManager;
    private final Logger logger;

    public RgaAlertsCommand(AlertsManager alertsManager, SessionStatsManager statsManager, Logger logger) {
        this.alertsManager = alertsManager;
        this.statsManager = statsManager;
        this.logger = logger;
    }

    @Override
    public void execute(CommandSourceStack stack, String[] args) {
        CommandSender sender = stack.getSender();

        try {
            if (args.length > 0 && args[0].equalsIgnoreCase("stats")) {
                handleStats(sender, args);
                return;
            }

            // Default behavior: toggle alerts for executing player
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Component.text("Only players can toggle announcement alerts.", NamedTextColor.RED));
                return;
            }

            UUID uuid = player.getUniqueId();
            boolean isOptedOut = alertsManager.toggleAlerts(uuid);


            if (isOptedOut) {
                player.sendMessage(Component.text("[Ronlab] Game announcements turned OFF. Type ", NamedTextColor.RED)
                        .append(Component.text("/rga alerts", NamedTextColor.YELLOW))
                        .append(Component.text(" to turn back on.", NamedTextColor.RED)));
            } else {
                player.sendMessage(Component.text("[Ronlab] Game announcements turned ON.", NamedTextColor.GREEN));
            }
        } catch (Throwable t) {
            logger.warning("[rga-announcer] Exception executing /rga alerts command: " + t.getMessage());
            sender.sendMessage(Component.text("[Ronlab] An error occurred while processing alerts command.", NamedTextColor.RED));
        }
    }

    private void handleStats(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /rga alerts stats <arenaId>", NamedTextColor.RED));
            return;
        }

        String arenaId = args[1];
        SessionStatsManager.MatchStatsRecord stats = statsManager.getMatchStats(arenaId);

        if (stats == null) {
            sender.sendMessage(Component.text("[Ronlab] No statistics found or statistics expired for arena: " + arenaId, NamedTextColor.RED));
            return;
        }

        Component summary = AnnouncementFormatter.buildPrivateStatsSummary(
                stats.minigameName(),
                stats.worldName(),
                stats.winnerName(),
                stats.durationSeconds(),
                stats.scores()
        );

        sender.sendMessage(summary);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack stack, String[] args) {
        if (args.length <= 1) {
            return List.of("toggle", "stats");
        }
        return List.of();
    }

    @Override
    public String permission() {
        return "rga.alerts";
    }
}
