package com.gulten.gultenclan.listener;

import com.gulten.gultenclan.GultenClan;
import com.gulten.gultenclan.manager.ClanManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDeathEvent;

public class ClanLevelListener implements Listener {

    private final GultenClan plugin;
    private final ClanManager clanManager;

    public ClanLevelListener(GultenClan plugin, ClanManager clanManager) {
        this.plugin = plugin;
        this.clanManager = clanManager;
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        if (event.getEntity().getKiller() != null) {
            int expAmount = plugin.getConfig().getInt("level.exp-sources.mob-kill", 5);
            ClanManager.Clan clan = clanManager.getPlayerClan(event.getEntity().getKiller().getUniqueId());
            if (clan != null) clanManager.addExp(clan, expAmount);
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Material type = event.getBlock().getType();
        if (type == Material.DIAMOND_ORE || type == Material.EMERALD_ORE
                || type == Material.DEEPSLATE_DIAMOND_ORE || type == Material.ANCIENT_DEBRIS) {
            int expAmount = plugin.getConfig().getInt("level.exp-sources.block-break", 1);
            ClanManager.Clan clan = clanManager.getPlayerClan(event.getPlayer().getUniqueId());
            if (clan != null) clanManager.addExp(clan, expAmount);
        }
    }
}
