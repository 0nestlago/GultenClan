package com.gulten.gultenclan.listener;

import com.gulten.gultenclan.GultenClan;
import com.gulten.gultenclan.manager.ClanManager;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

public class PlaceholderAPIHook extends PlaceholderExpansion {

    private final GultenClan plugin;
    private final ClanManager clanManager;

    public PlaceholderAPIHook(GultenClan plugin, ClanManager clanManager) {
        this.plugin = plugin;
        this.clanManager = clanManager;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "gultenclan";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Gulten";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "";

        ClanManager.Clan clan = clanManager.getPlayerClan(player.getUniqueId());

        if (params.equalsIgnoreCase("has_clan")) {
            return clan != null ? "true" : "false";
        }

        if (clan == null) {
            return "";
        }

        switch (params.toLowerCase()) {
            case "name":
                return clan.name;
            case "tag":
                return clan.tag;
            case "level":
                return String.valueOf(clan.level);
            case "exp":
                return String.valueOf(clan.exp);
            case "bank":
                return String.valueOf(clan.bank);
            default:
                return null;
        }
    }
}
