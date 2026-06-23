package com.gulten.gultenclan.manager;

import com.gulten.gultenclan.GultenClan;
import com.gulten.gultenclan.listener.ClanChatListener;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.*;

public class ClanManager {

    private final GultenClan plugin;

    // Klan chat listener referansı (geç enjeksiyon)
    private ClanChatListener chatListener;

    // Bellekte tutulan klanlar: ClanID -> Clan
    private final Map<UUID, Clan> clans = new LinkedHashMap<>();

    // Oyuncu UUID -> Clan ID
    private final Map<UUID, UUID> playerClans = new HashMap<>();

    // Davetler: davet edilen UUID -> Clan ID
    private final Map<UUID, UUID> pendingInvites = new HashMap<>();

    public ClanManager(GultenClan plugin) {
        this.plugin = plugin;
        loadData();
    }

    /** GultenClan.onEnable() tarafından çağrılır. */
    public void setChatListener(ClanChatListener listener) {
        this.chatListener = listener;
    }

    // ===================== VERİ YÜKLEME =====================

    private void loadData() {
        Map<UUID, Clan> loaded = plugin.getDatabaseManager().loadAllClans();
        clans.putAll(loaded);
        for (Clan clan : clans.values()) {
            for (UUID memberUuid : clan.members.keySet()) {
                playerClans.put(memberUuid, clan.id);
            }
        }
        plugin.getLogger().info("Toplam " + clans.size() + " klan yüklendi.");
    }

    // ===================== KLAN SORGULARI =====================

    public Clan getClan(UUID clanId) {
        return clans.get(clanId);
    }

    public Clan getPlayerClan(UUID playerUuid) {
        UUID clanId = playerClans.get(playerUuid);
        return clanId != null ? clans.get(clanId) : null;
    }

    public Clan getClanByName(String name) {
        for (Clan c : clans.values()) {
            if (c.name.equalsIgnoreCase(name) || c.tag.equalsIgnoreCase(name)) return c;
        }
        return null;
    }

    public Collection<Clan> getAllClans() {
        return clans.values();
    }

    /** Top klanları seviyeye göre sıralar. */
    public List<Clan> getTopClans(int limit) {
        return plugin.getDatabaseManager().loadTopClans(limit);
    }

    // ===================== KLAN OLUŞTURMA / DAĞITMA =====================

    /**
     * Klan oluşturur.
     * @return 0=başarılı, 1=zaten klandasın, 2=isim alınmış, 3=tag alınmış, 4=yeterli para yok
     */
    public int createClan(Player owner, String name, String tag) {
        if (getPlayerClan(owner.getUniqueId()) != null) return 1;
        for (Clan c : clans.values()) {
            if (c.name.equalsIgnoreCase(name)) return 2;
            if (c.tag.equalsIgnoreCase(tag)) return 3;
        }

        double cost = plugin.getConfig().getDouble("clan.creation-cost", 5000.0);
        if (plugin.getEconomy() != null && cost > 0) {
            if (!plugin.getEconomy().has(owner, cost)) return 4;
            plugin.getEconomy().withdrawPlayer(owner, cost);
        }

        UUID clanId = UUID.randomUUID();
        Clan clan = new Clan(clanId, name, tag, owner.getUniqueId());
        clans.put(clanId, clan);
        playerClans.put(owner.getUniqueId(), clanId);
        clan.addMember(owner.getUniqueId(), "OWNER");

        plugin.getDatabaseManager().saveClan(clan);
        plugin.getDatabaseManager().addMember(owner.getUniqueId(), clanId, "OWNER");
        return 0;
    }

    /** Klanı tamamen dağıtır. */
    public void disbandClan(UUID clanId) {
        Clan clan = clans.remove(clanId);
        if (clan != null) {
            for (UUID member : clan.members.keySet()) {
                playerClans.remove(member);
                // Klan sohbetini kapat
                if (chatListener != null) chatListener.removeClanChat(member);
                Player online = Bukkit.getPlayer(member);
                if (online != null) {
                    online.sendMessage(msg("clan-disbanded"));
                }
            }
            pendingInvites.values().removeIf(id -> id.equals(clanId));
            plugin.getDatabaseManager().deleteClan(clanId);
        }
    }

    // ===================== DAVET / KATILMA / AYRILMA =====================

    /**
     * Klana davet gönderir.
     * @return true=davet gönderildi, false=zaten davet var
     */
    public boolean invitePlayer(Clan clan, Player target) {
        if (pendingInvites.containsKey(target.getUniqueId())) return false;
        pendingInvites.put(target.getUniqueId(), clan.id);

        // Daveti 2 dakika sonra otomatik sil
        Bukkit.getScheduler().runTaskLater(plugin, () ->
                pendingInvites.remove(target.getUniqueId()), 20L * 120);
        return true;
    }

    /**
     * Klana katılır (davet gerekli).
     * @return 0=başarılı, 1=davet yok, 2=klan dolu, 3=zaten klandasın, 4=klan bulunamadı
     */
    public int joinClan(Player player, String clanName) {
        if (getPlayerClan(player.getUniqueId()) != null) return 3;

        UUID invitedClanId = pendingInvites.get(player.getUniqueId());
        if (invitedClanId == null) return 1;

        Clan clan = clans.get(invitedClanId);
        if (clan == null) return 4;

        // İsim kontrolü (opsiyonel doğrulama)
        if (!clan.name.equalsIgnoreCase(clanName) && !clan.tag.equalsIgnoreCase(clanName)) return 1;

        int maxMembers = plugin.getConfig().getInt("clan.base-member-limit", 10)
                + (clan.level - 1) * plugin.getConfig().getInt("clan.member-limit-per-level", 2);
        if (clan.members.size() >= maxMembers) return 2;

        pendingInvites.remove(player.getUniqueId());
        clan.addMember(player.getUniqueId(), "MEMBER");
        playerClans.put(player.getUniqueId(), clan.id);

        plugin.getDatabaseManager().addMember(player.getUniqueId(), clan.id, "MEMBER");

        // Online klan üyelerine bildir
        broadcastToClan(clan, msg("member-joined").replace("%player%", player.getName()));
        return 0;
    }

    /**
     * Klandan ayrılır.
     * @return true=başarılı, false=klandasın değil veya lidersin
     */
    public boolean leaveClan(Player player) {
        Clan clan = getPlayerClan(player.getUniqueId());
        if (clan == null) return false;
        if (clan.ownerUuid.equals(player.getUniqueId())) return false; // Lider ayrılamaz

        clan.removeMember(player.getUniqueId());
        playerClans.remove(player.getUniqueId());
        plugin.getDatabaseManager().removeMember(player.getUniqueId());

        // Klan sohbetini kapat
        if (chatListener != null) chatListener.removeClanChat(player.getUniqueId());

        broadcastToClan(clan, msg("member-left").replace("%player%", player.getName()));
        return true;
    }

    /**
     * Oyuncuyu klandan atar.
     * @return 0=başarılı, 1=hedef klandasın değil, 2=hedef lider, 3=kendini atamazsın
     */
    public int kickMember(Player kicker, Player target) {
        Clan clan = getPlayerClan(kicker.getUniqueId());
        Clan targetClan = getPlayerClan(target.getUniqueId());

        if (targetClan == null || !targetClan.id.equals(clan.id)) return 1;
        if (target.getUniqueId().equals(kicker.getUniqueId())) return 3;
        if (targetClan.ownerUuid.equals(target.getUniqueId())) return 2;

        clan.removeMember(target.getUniqueId());
        playerClans.remove(target.getUniqueId());
        plugin.getDatabaseManager().removeMember(target.getUniqueId());

        // Klan sohbetini kapat
        if (chatListener != null) chatListener.removeClanChat(target.getUniqueId());

        target.sendMessage(msg("kicked"));
        broadcastToClan(clan, msg("player-kicked").replace("%player%", target.getName()));
        return 0;
    }

    // ===================== BANKA =====================

    /**
     * Bankaya para yatır.
     * @return true=başarılı, false=yeterli para yok
     */
    public boolean deposit(Player player, Clan clan, double amount) {
        if (plugin.getEconomy() == null) return false;
        if (!plugin.getEconomy().has(player, amount)) return false;
        plugin.getEconomy().withdrawPlayer(player, amount);
        clan.bank += amount;
        // EXP kazanma (config'den)
        double expPerUnit = plugin.getConfig().getDouble("level.exp-sources.deposit", 0.1);
        addExp(clan, (int) (amount * expPerUnit));
        plugin.getDatabaseManager().updateClanStats(clan);
        return true;
    }

    /**
     * Bankadan para çek.
     * @return true=başarılı, false=yeterli banka bakiyesi yok
     */
    public boolean withdraw(Player player, Clan clan, double amount) {
        if (clan.bank < amount) return false;
        if (plugin.getEconomy() == null) return false;
        clan.bank -= amount;
        plugin.getEconomy().depositPlayer(player, amount);
        plugin.getDatabaseManager().updateClanStats(clan);
        return true;
    }

    // ===================== PVP =====================

    public boolean togglePvp(Clan clan) {
        clan.pvpEnabled = !clan.pvpEnabled;
        plugin.getDatabaseManager().updateClanStats(clan);
        return clan.pvpEnabled;
    }

    // ===================== RÜTBE =====================

    /**
     * @return 0=başarılı, 1=hedef klandasın değil, 2=geçersiz rütbe
     */
    public int setRank(Clan clan, UUID targetUuid, String rank) {
        if (!clan.members.containsKey(targetUuid)) return 1;
        rank = rank.toUpperCase();
        if (!rank.equals("MEMBER") && !rank.equals("OFFICER")) return 2;
        if (clan.ownerUuid.equals(targetUuid)) return 1; // Lider rütbesi değişmez
        clan.members.put(targetUuid, rank);
        plugin.getDatabaseManager().updateMemberRank(targetUuid, rank);
        return 0;
    }

    // ===================== EXP / SEVİYE =====================

    public void addExp(Clan clan, int amount) {
        clan.exp += amount;
        checkLevelUp(clan);
    }

    private void checkLevelUp(Clan clan) {
        int maxLevel = plugin.getConfig().getInt("level.max-level", 10);
        int baseExp = plugin.getConfig().getInt("level.base-exp", 1000);
        double multiplier = plugin.getConfig().getDouble("level.multiplier", 1.5);

        while (clan.level < maxLevel) {
            int required = (int) (baseExp * Math.pow(multiplier, clan.level - 1));
            if (clan.exp < required) break;
            clan.exp -= required;
            clan.level++;
            plugin.getDatabaseManager().updateClanStats(clan);
            String lvlMsg = msg("level-up").replace("%level%", String.valueOf(clan.level));
            broadcastToClan(clan, lvlMsg);
        }
    }

    /** Bir sonraki seviye için gereken EXP. */
    public int getRequiredExp(Clan clan) {
        int baseExp = plugin.getConfig().getInt("level.base-exp", 1000);
        double multiplier = plugin.getConfig().getDouble("level.multiplier", 1.5);
        return (int) (baseExp * Math.pow(multiplier, clan.level - 1));
    }

    // ===================== YARDIMCI =====================

    public boolean isOfficerOrOwner(Clan clan, UUID uuid) {
        String rank = clan.members.get(uuid);
        return rank != null && (rank.equals("OWNER") || rank.equals("OFFICER"));
    }

    public void broadcastToClan(Clan clan, String message) {
        for (UUID memberUuid : clan.members.keySet()) {
            Player online = Bukkit.getPlayer(memberUuid);
            if (online != null) online.sendMessage(message);
        }
    }

    private String msg(String key) {
        return plugin.getMessageManager().get(key);
    }

    // ===================== İÇ SINIFLAR =====================

    public static class Clan {
        public final UUID id;
        public String name;
        public String tag;
        public UUID ownerUuid;
        public double bank = 0;
        public int level = 1;
        public int exp = 0;
        public boolean pvpEnabled = false;

        // UUID -> Rank (OWNER / OFFICER / MEMBER)
        public final Map<UUID, String> members = new LinkedHashMap<>();

        public Clan(UUID id, String name, String tag, UUID ownerUuid) {
            this.id = id;
            this.name = name;
            this.tag = tag;
            this.ownerUuid = ownerUuid;
        }

        public void addMember(UUID uuid, String rank) {
            members.put(uuid, rank);
        }

        public void removeMember(UUID uuid) {
            members.remove(uuid);
        }

        public String getRank(UUID uuid) {
            return members.getOrDefault(uuid, "MEMBER");
        }
    }
}
