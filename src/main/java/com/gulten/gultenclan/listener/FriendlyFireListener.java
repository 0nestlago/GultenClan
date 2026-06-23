package com.gulten.gultenclan.listener;

import com.gulten.gultenclan.GultenClan;
import com.gulten.gultenclan.manager.ClanManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

public class FriendlyFireListener implements Listener {

    private final GultenClan plugin;
    private final ClanManager clanManager;

    public FriendlyFireListener(GultenClan plugin, ClanManager clanManager) {
        this.plugin = plugin;
        this.clanManager = clanManager;
    }

    @EventHandler
    public void onPlayerDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        if (!(event.getDamager() instanceof Player)) return;

        Player victim = (Player) event.getEntity();
        Player attacker = (Player) event.getDamager();

        ClanManager.Clan victimClan = clanManager.getPlayerClan(victim.getUniqueId());
        ClanManager.Clan attackerClan = clanManager.getPlayerClan(attacker.getUniqueId());

        if (victimClan != null && attackerClan != null) {
            if (victimClan.id.equals(attackerClan.id)) {
                if (!victimClan.pvpEnabled) {
                    event.setCancelled(true);
                    attacker.sendMessage(plugin.getMessageManager().get("pvp-blocked"));
                }
            }
        }
    }
}
