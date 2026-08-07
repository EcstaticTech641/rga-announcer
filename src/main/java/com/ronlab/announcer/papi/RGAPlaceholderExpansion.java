package com.ronlab.announcer.papi;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/**
 * PlaceholderAPI expansion exposing %rga_minigame%, %rga_arena%, %rga_player_count%, and %rga_match_state%.
 * Reads from SessionStateRegistry in O(1) time without main-thread blocking or database queries.
 */
@NullMarked
public class RGAPlaceholderExpansion extends PlaceholderExpansion {

    private final SessionStateRegistry registry;

    public RGAPlaceholderExpansion(SessionStateRegistry registry) {
        this.registry = registry;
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
        return "1.0.2";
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
        if (player == null || params == null) {
            return "";
        }

        PlayerSessionState state = registry.getState(player.getUniqueId());

        return switch (params.toLowerCase()) {
            case "minigame", "minigame_name" -> state.minigameName();
            case "minigame_id" -> state.minigameId();
            case "arena", "arena_name" -> state.arenaName();
            case "player_count" -> String.valueOf(state.playerCount());
            case "match_state" -> state.matchState();
            default -> null;
        };
    }
}
