package com.gulten.gultenclan.listener;

import com.gulten.gultenclan.GultenClan;
import com.gulten.gultenclan.manager.ClanManager;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class ClanChatListener implements Listener {

    private final GultenClan plugin;
    private final ClanManager clanManager;
    private final Set<UUID> clanChatToggled = new HashSet<>();

    public ClanChatListener(GultenClan plugin, ClanManager clanManager) {
        this.plugin = plugin;
        this.clanManager = clanManager;
    }

    public void toggleChat(Player player) {
        if (clanChatToggled.contains(player.getUniqueId())) {
            clanChatToggled.remove(player.getUniqueId());
            player.sendMessage(plugin.getMessageManager().get("chat-disabled"));
        } else {
            clanChatToggled.add(player.getUniqueId());
            player.sendMessage(plugin.getMessageManager().get("chat-enabled"));
        }
    }

    /**
     * Oyuncu klandan ayrıldığında veya atıldığında klan sohbet modunu sessizce kapatır.
     * Mesaj göndermek için online olması gerekmez.
     */
    public void removeClanChat(UUID playerUuid) {
        if (clanChatToggled.remove(playerUuid)) {
            Player online = plugin.getServer().getPlayer(playerUuid);
            if (online != null) {
                online.sendMessage(plugin.getMessageManager().get("chat-not-in-clan"));
            }
        }
    }

    @EventHandler(priority = org.bukkit.event.EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (!clanChatToggled.contains(player.getUniqueId())) return;

        // LOWEST priority ile iptal ediyoruz — DiscordSRV (NORMAL/HIGH) mesajı görmez
        event.setCancelled(true);

        ClanManager.Clan clan = clanManager.getPlayerClan(player.getUniqueId());
        if (clan == null) {
            clanChatToggled.remove(player.getUniqueId());
            player.sendMessage(plugin.getMessageManager().get("chat-not-in-clan"));
            return;
        }

        String message = PlainTextComponentSerializer.plainText().serialize(event.message());
        String format = plugin.getMessageManager().getPrefix() +
                "§8[§6Klan§8] §e" + player.getName() + "§8: §f" + message;

        for (UUID memberUuid : clan.members.keySet()) {
            Player member = Bukkit.getPlayer(memberUuid);
            if (member != null && member.isOnline()) {
                member.sendMessage(format);
            }
        }
    }
}
