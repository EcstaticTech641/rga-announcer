package com.ronlab.announcer.papi;

import com.ronlab.announcer.cache.CareerCacheManager;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * PlaceholderAPI expansion exposing non-blocking RGA placeholders:
 * %rga_minigame%, %rga_arena%, %rga_player_count%, %rga_match_state%,
 * %rga_stat_total_wins%, %rga_stat_games_played%, %rga_stat_favorite_game%, %rga_active_lobbies%,
 * %rga_server_online%, %rga_server_max_players%.
 */
@NullMarked
public class RGAPlaceholderExpansion extends PlaceholderExpansion {

    private final SessionStateRegistry registry;
    private final @Nullable CareerCacheManager careerCacheManager;

    public RGAPlaceholderExpansion(SessionStateRegistry registry) {
        this(registry, null);
    }

    public RGAPlaceholderExpansion(SessionStateRegistry registry, @Nullable CareerCacheManager careerCacheManager) {
        this.registry = registry;
        this.careerCacheManager = careerCacheManager;
    }

    @Override
    public String getIdentifier() {
        return "rga";
    }

    @Override
    public String getAuthor() {
        return "Ronlab";
    }

    @Override
    public String getVersion() {
        return "1.0.3";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public boolean canRegister() {
        return true;
    }

    @Override
    public @Nullable String onRequest(@Nullable OfflinePlayer player, String params) {
        if (params == null) {
            return "";
        }

        String param = params.toLowerCase();
        if ("active_lobbies".equals(param) || "active_sessions".equals(param)) {
            return String.valueOf(registry.getActiveSessionCount());
        }

        if ("server_online".equals(param) || "online".equals(param) || "online_players".equals(param)) {
            try {
                return String.valueOf(Bukkit.getOnlinePlayers().size());
            } catch (Throwable t) {
                return "0";
            }
        }

        if ("server_max_players".equals(param) || "max_players".equals(param)) {
            try {
                return String.valueOf(Bukkit.getMaxPlayers());
            } catch (Throwable t) {
                return "20";
            }
        }

        if (player == null) {
            return "";
        }

        UUID uuid = player.getUniqueId();
        PlayerSessionState state = registry.getState(uuid);

        return switch (param) {
            case "minigame", "minigame_name" -> state.minigameName();
            case "minigame_id" -> state.minigameId();
            case "arena", "arena_name" -> state.arenaName();
            case "player_count" -> String.valueOf(state.playerCount());
            case "match_state" -> state.matchState();
            case "stat_total_wins", "total_wins", "wins" -> String.valueOf(careerCacheManager != null ? careerCacheManager.getWins(uuid) : 0);
            case "stat_games_played", "games_played" -> String.valueOf(careerCacheManager != null ? careerCacheManager.getGamesPlayed(uuid) : 0);
            case "stat_favorite_game", "favorite_game" -> careerCacheManager != null ? careerCacheManager.getFavoriteGame(uuid) : "None";
            default -> null;
        };
    }
}
