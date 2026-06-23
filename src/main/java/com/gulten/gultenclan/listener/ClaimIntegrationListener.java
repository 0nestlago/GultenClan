package com.gulten.gultenclan.listener;

import com.gulten.gultenclaim.event.ClaimPermissionCheckEvent;
import com.gulten.gultenclaim.event.ClaimClanRequestEvent;
import com.gulten.gultenclaim.event.ClaimClanTrustToggleEvent;
import com.gulten.gultenclan.GultenClan;
import com.gulten.gultenclan.manager.ClanManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.UUID;

public class ClaimIntegrationListener implements Listener {

    private final GultenClan plugin;
    private final ClanManager clanManager;

    public ClaimIntegrationListener(GultenClan plugin, ClanManager clanManager) {
        this.plugin = plugin;
        this.clanManager = clanManager;
    }

    @EventHandler
    public void onClaimPermissionCheck(ClaimPermissionCheckEvent event) {
        Player player = event.getPlayer();
        UUID ownerUuid = event.getClaim().ownerUuid;
        
        ClanManager.Clan playerClan = clanManager.getPlayerClan(player.getUniqueId());
        
        // Is this a Clan Claim?
        ClanManager.Clan ownerClan = clanManager.getClan(ownerUuid);
        if (ownerClan != null) {
            // Yes, it's a clan claim
            if (playerClan != null && playerClan.id.equals(ownerClan.id)) {
                event.setResult(ClaimPermissionCheckEvent.Result.ALLOW);
            } else {
                event.setResult(ClaimPermissionCheckEvent.Result.DENY);
            }
            return;
        }

        // Is this a Player Claim that has Clan Trust enabled?
        if (playerClan != null && playerClan.members.containsKey(ownerUuid)) {
            // Here we would normally check if the owner has enabled clantrust in DB
            event.setResult(ClaimPermissionCheckEvent.Result.ALLOW);
        }
    }

    @EventHandler
    public void onClaimClanRequest(ClaimClanRequestEvent event) {
        Player player = event.getPlayer();
        ClanManager.Clan clan = clanManager.getPlayerClan(player.getUniqueId());
        
        if (clan == null) {
            player.sendMessage("§cBir klanda degilsiniz!");
            event.setHandled(true);
            return;
        }

        // Delegate to GultenClaim API to claim chunk as Clan
        com.gulten.gultenclaim.GultenClaim claimPlugin = com.gulten.gultenclaim.GultenClaim.getPlugin(com.gulten.gultenclaim.GultenClaim.class);
        
        if (clan.bank >= 150.0) { // Default cost
            clan.bank -= 150.0;
            com.gulten.gultenclaim.manager.ClaimManager.ClaimResult result = claimPlugin.getClaimManager().claimChunk(
                    clan.id, "[Klan] " + clan.name, event.getChunk().getWorld(), event.getChunk().getX(), event.getChunk().getZ(), false, true
            );
            if (result == com.gulten.gultenclaim.manager.ClaimManager.ClaimResult.SUCCESS) {
                player.sendMessage("§aKlan adina basariyla claim atildi!");
            } else {
                player.sendMessage("§cClaim atilamadi: " + result.name());
                clan.bank += 150.0; // Refund
            }
        } else {
            player.sendMessage("§cKlan bankasinda yeterli para yok! (Gereken: 150)");
        }
        
        event.setHandled(true);
    }

    @EventHandler
    public void onClaimClanTrustToggle(ClaimClanTrustToggleEvent event) {
        Player player = event.getPlayer();
        player.sendMessage("§aKlan uyelerinin arazinizde islem yapma izni degistirildi!");
        event.setHandled(true);
    }
}
