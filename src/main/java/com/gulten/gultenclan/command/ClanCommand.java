package com.gulten.gultenclan.command;

import com.gulten.gultenclan.GultenClan;
import com.gulten.gultenclan.listener.ClanChatListener;
import com.gulten.gultenclan.manager.ClanManager;
import com.gulten.gultenclan.manager.MessageManager;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class ClanCommand implements CommandExecutor, TabCompleter {

    private final GultenClan plugin;
    private final ClanManager clanManager;
    private final MessageManager msg;
    private ClanChatListener chatListener;

    public ClanCommand(GultenClan plugin, ClanManager clanManager) {
        this.plugin = plugin;
        this.clanManager = clanManager;
        this.msg = plugin.getMessageManager();
    }

    public void setChatListener(ClanChatListener listener) {
        this.chatListener = listener;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(msg.get("player-only"));
            return true;
        }
        Player player = (Player) sender;

        if (args.length == 0) {
            handleInfo(player, null);
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "create":
                handleCreate(player, args);
                break;
            case "disband":
                handleDisband(player);
                break;
            case "invite":
                handleInvite(player, args);
                break;
            case "join":
                handleJoin(player, args);
                break;
            case "leave":
                handleLeave(player);
                break;
            case "kick":
                handleKick(player, args);
                break;
            case "info":
                handleInfo(player, args.length >= 2 ? args[1] : null);
                break;
            case "members":
                handleMembers(player);
                break;
            case "bank":
                handleBank(player, args);
                break;
            case "pvp":
                handlePvp(player);
                break;
            case "chat":
                handleChat(player);
                break;
            case "upgrade":
                handleUpgrade(player);
                break;
            case "top":
                handleTop(player);
                break;
            case "setrank":
                handleSetRank(player, args);
                break;
            default:
                showHelp(player);
                break;
        }
        return true;
    }

    // ──────────────────────────────────────────
    // KLAN OLUŞTURMA
    // ──────────────────────────────────────────
    private void handleCreate(Player player, String[] args) {
        if (args.length < 3) {
            player.sendMessage(msg.get("player-only").replace("sadece oyuncular", "") +
                    "§cKullanım: /clan create <etiket> <isim>");
            return;
        }
        String tag = args[1];
        String name = String.join(" ", Arrays.copyOfRange(args, 2, args.length));

        // Uzunluk kontrolleri
        int minName = plugin.getConfig().getInt("clan.min-name-length", 3);
        int maxName = plugin.getConfig().getInt("clan.max-name-length", 16);
        int minTag = plugin.getConfig().getInt("clan.min-tag-length", 2);
        int maxTag = plugin.getConfig().getInt("clan.max-tag-length", 5);

        if (name.length() < minName) { player.sendMessage(msg.get("clan-name-too-short").replace("%min%", String.valueOf(minName))); return; }
        if (name.length() > maxName) { player.sendMessage(msg.get("clan-name-too-long").replace("%max%", String.valueOf(maxName))); return; }
        if (tag.length() < minTag)  { player.sendMessage(msg.get("clan-tag-too-short").replace("%min%", String.valueOf(minTag))); return; }
        if (tag.length() > maxTag)  { player.sendMessage(msg.get("clan-tag-too-long").replace("%max%", String.valueOf(maxTag))); return; }

        int result = clanManager.createClan(player, name, tag);
        switch (result) {
            case 0:
                player.sendMessage(msg.get("clan-created").replace("%tag%", tag).replace("%name%", name));
                break;
            case 1: player.sendMessage(msg.get("already-in-clan")); break;
            case 2: player.sendMessage(msg.get("clan-name-taken")); break;
            case 3: player.sendMessage(msg.get("clan-tag-taken")); break;
            case 4:
                double cost = plugin.getConfig().getDouble("clan.creation-cost", 5000.0);
                double bal = plugin.getEconomy() != null ? plugin.getEconomy().getBalance(player) : 0;
                player.sendMessage(msg.get("clan-creation-cost")
                        .replace("%amount%", String.format("%.2f", cost))
                        .replace("%balance%", String.format("%.2f", bal)));
                break;
        }
    }

    // ──────────────────────────────────────────
    // KLAN DAĞITMA
    // ──────────────────────────────────────────
    private void handleDisband(Player player) {
        ClanManager.Clan clan = requireClan(player);
        if (clan == null) return;
        if (!clan.ownerUuid.equals(player.getUniqueId())) {
            player.sendMessage(msg.get("not-clan-owner"));
            return;
        }
        clanManager.disbandClan(clan.id);
        // Mesaj zaten broadcastToClan içinde gönderildi
    }

    // ──────────────────────────────────────────
    // DAVET
    // ──────────────────────────────────────────
    private void handleInvite(Player player, String[] args) {
        ClanManager.Clan clan = requireClan(player);
        if (clan == null) return;
        if (!clanManager.isOfficerOrOwner(clan, player.getUniqueId())) {
            player.sendMessage(msg.get("not-officer-or-owner"));
            return;
        }
        if (args.length < 2) {
            player.sendMessage("§cKullanım: /clan invite <oyuncu>");
            return;
        }
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) { player.sendMessage(msg.get("player-not-found")); return; }
        if (!clanManager.invitePlayer(clan, target)) {
            player.sendMessage(msg.get("invite-already-sent"));
            return;
        }
        player.sendMessage(msg.get("invite-sent").replace("%player%", target.getName()));
        target.sendMessage(msg.get("invite-received")
                .replace("%clan%", clan.name)
                .replace("%tag%", clan.tag));
    }

    // ──────────────────────────────────────────
    // KATILMA
    // ──────────────────────────────────────────
    private void handleJoin(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage("§cKullanım: /clan join <klan>");
            return;
        }
        int result = clanManager.joinClan(player, args[1]);
        switch (result) {
            case 0:
                ClanManager.Clan c = clanManager.getPlayerClan(player.getUniqueId());
                player.sendMessage(msg.get("joined-clan").replace("%clan%", c != null ? c.name : args[1]));
                break;
            case 1: player.sendMessage(msg.get("no-invite")); break;
            case 2: player.sendMessage("§cKlan üye limiti dolu!"); break;
            case 3: player.sendMessage(msg.get("already-in-clan")); break;
            case 4: player.sendMessage(msg.get("clan-not-found").replace("%clan%", args[1])); break;
        }
    }

    // ──────────────────────────────────────────
    // AYRILMA
    // ──────────────────────────────────────────
    private void handleLeave(Player player) {
        ClanManager.Clan clan = requireClan(player);
        if (clan == null) return;
        if (clan.ownerUuid.equals(player.getUniqueId())) {
            player.sendMessage("§cLider klanı terk edemez. Klanı dağıtmak için: &e/clan disband");
            return;
        }
        if (clanManager.leaveClan(player)) {
            player.sendMessage(msg.get("left-clan"));
        }
    }

    // ──────────────────────────────────────────
    // ATMA
    // ──────────────────────────────────────────
    private void handleKick(Player player, String[] args) {
        ClanManager.Clan clan = requireClan(player);
        if (clan == null) return;
        if (!clanManager.isOfficerOrOwner(clan, player.getUniqueId())) {
            player.sendMessage(msg.get("not-officer-or-owner"));
            return;
        }
        if (args.length < 2) { player.sendMessage("§cKullanım: /clan kick <oyuncu>"); return; }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) { player.sendMessage(msg.get("player-not-found")); return; }

        int result = clanManager.kickMember(player, target);
        switch (result) {
            case 0: player.sendMessage(msg.get("player-kicked").replace("%player%", target.getName())); break;
            case 1: player.sendMessage(msg.get("player-not-in-clan").replace("%player%", target.getName())); break;
            case 2: player.sendMessage(msg.get("kick-owner")); break;
            case 3: player.sendMessage(msg.get("kick-self")); break;
        }
    }

    // ──────────────────────────────────────────
    // BİLGİ
    // ──────────────────────────────────────────
    private void handleInfo(Player player, String clanName) {
        ClanManager.Clan clan;
        if (clanName != null) {
            clan = clanManager.getClanByName(clanName);
            if (clan == null) { player.sendMessage(msg.get("clan-not-found").replace("%clan%", clanName)); return; }
        } else {
            clan = clanManager.getPlayerClan(player.getUniqueId());
            if (clan == null) { showHelp(player); return; }
        }

        int maxMembers = plugin.getConfig().getInt("clan.base-member-limit", 10)
                + (clan.level - 1) * plugin.getConfig().getInt("clan.member-limit-per-level", 2);
        OfflinePlayer owner = Bukkit.getOfflinePlayer(clan.ownerUuid);
        String ownerName = owner.getName() != null ? owner.getName() : "?";

        List<String> memberNames = new ArrayList<>();
        for (UUID uuid : clan.members.keySet()) {
            OfflinePlayer op = Bukkit.getOfflinePlayer(uuid);
            String n = op.getName() != null ? op.getName() : "?";
            memberNames.add(n);
        }

        int nextExp = clanManager.getRequiredExp(clan);
        String pvpStatus = clan.pvpEnabled ? "§cAçık" : "§aKapalı";

        player.sendMessage(msg.getRaw("clan-info-header")
                .replace("%name%", clan.name).replace("%tag%", clan.tag));
        player.sendMessage(msg.getRaw("clan-info-owner").replace("%owner%", ownerName));
        player.sendMessage(msg.getRaw("clan-info-level")
                .replace("%level%", String.valueOf(clan.level))
                .replace("%exp%", String.valueOf(clan.exp))
                .replace("%next_exp%", String.valueOf(nextExp)));
        player.sendMessage(msg.getRaw("clan-info-bank")
                .replace("%bank%", String.format("%.2f", clan.bank)));
        player.sendMessage(msg.getRaw("clan-info-members")
                .replace("%count%", String.valueOf(clan.members.size()))
                .replace("%max%", String.valueOf(maxMembers))
                .replace("%members%", String.join(", ", memberNames)));
        player.sendMessage(msg.getRaw("clan-info-pvp").replace("%status%", pvpStatus));
        player.sendMessage(msg.getRaw("clan-info-footer"));
    }

    // ──────────────────────────────────────────
    // ÜYELER
    // ──────────────────────────────────────────
    private void handleMembers(Player player) {
        ClanManager.Clan clan = requireClan(player);
        if (clan == null) return;

        player.sendMessage(msg.getRaw("members-header").replace("%name%", clan.name));
        for (Map.Entry<UUID, String> entry : clan.members.entrySet()) {
            OfflinePlayer op = Bukkit.getOfflinePlayer(entry.getKey());
            String name = op.getName() != null ? op.getName() : "?";
            String rank = entry.getValue();
            String icon = getRankIcon(rank);
            player.sendMessage(msg.getRaw("members-entry")
                    .replace("%rank_icon%", icon)
                    .replace("%player%", name)
                    .replace("%rank%", rank));
        }
        player.sendMessage(msg.getRaw("members-footer"));
    }

    private String getRankIcon(String rank) {
        switch (rank) {
            case "OWNER": return msg.getRaw("rank-icon-owner");
            case "OFFICER": return msg.getRaw("rank-icon-officer");
            default: return msg.getRaw("rank-icon-member");
        }
    }

    // ──────────────────────────────────────────
    // BANKA
    // ──────────────────────────────────────────
    private void handleBank(Player player, String[] args) {
        ClanManager.Clan clan = requireClan(player);
        if (clan == null) return;

        if (args.length < 2) {
            player.sendMessage(msg.get("bank-balance")
                    .replace("%balance%", String.format("%.2f", clan.bank)));
            return;
        }

        String sub = args[1].toLowerCase();
        switch (sub) {
            case "deposit":
            case "yatir": {
                if (args.length < 3) { player.sendMessage("§cKullanım: /clan bank deposit <miktar>"); return; }
                double amount = parseAmount(player, args[2]);
                if (amount <= 0) return;
                if (clanManager.deposit(player, clan, amount)) {
                    player.sendMessage(msg.get("bank-deposit")
                            .replace("%amount%", String.format("%.2f", amount))
                            .replace("%balance%", String.format("%.2f", clan.bank)));
                } else {
                    Economy eco = plugin.getEconomy();
                    double bal = eco != null ? eco.getBalance(player) : 0;
                    player.sendMessage(msg.get("no-money")
                            .replace("%amount%", String.format("%.2f", amount)));
                }
                break;
            }
            case "withdraw":
            case "cek": {
                if (args.length < 3) { player.sendMessage("§cKullanım: /clan bank withdraw <miktar>"); return; }
                if (!clanManager.isOfficerOrOwner(clan, player.getUniqueId())) {
                    player.sendMessage(msg.get("not-officer-or-owner")); return;
                }
                double amount = parseAmount(player, args[2]);
                if (amount <= 0) return;
                if (clanManager.withdraw(player, clan, amount)) {
                    player.sendMessage(msg.get("bank-withdraw")
                            .replace("%amount%", String.format("%.2f", amount))
                            .replace("%balance%", String.format("%.2f", clan.bank)));
                } else {
                    player.sendMessage(msg.get("not-enough-bank")
                            .replace("%balance%", String.format("%.2f", clan.bank)));
                }
                break;
            }
            case "balance":
            case "bakiye":
            default:
                player.sendMessage(msg.get("bank-balance")
                        .replace("%balance%", String.format("%.2f", clan.bank)));
        }
    }

    private double parseAmount(Player player, String s) {
        try {
            double v = Double.parseDouble(s);
            if (v <= 0) throw new NumberFormatException();
            return v;
        } catch (NumberFormatException e) {
            player.sendMessage(msg.get("invalid-amount"));
            return -1;
        }
    }

    // ──────────────────────────────────────────
    // PVP
    // ──────────────────────────────────────────
    private void handlePvp(Player player) {
        ClanManager.Clan clan = requireClan(player);
        if (clan == null) return;
        if (!clan.ownerUuid.equals(player.getUniqueId())) {
            player.sendMessage(msg.get("not-clan-owner"));
            return;
        }
        boolean enabled = clanManager.togglePvp(clan);
        clanManager.broadcastToClan(clan, msg.get(enabled ? "pvp-enabled" : "pvp-disabled"));
    }

    // ──────────────────────────────────────────
    // SOHBET
    // ──────────────────────────────────────────
    private void handleChat(Player player) {
        if (requireClan(player) == null) return;
        if (chatListener == null) { player.sendMessage("§cKlan sohbeti hazır değil."); return; }
        chatListener.toggleChat(player);
    }

    // ──────────────────────────────────────────
    // GELİŞTİRME
    // ──────────────────────────────────────────
    private void handleUpgrade(Player player) {
        ClanManager.Clan clan = requireClan(player);
        if (clan == null) return;

        int maxLevel = plugin.getConfig().getInt("level.max-level", 10);
        int nextExp = clanManager.getRequiredExp(clan);

        player.sendMessage(msg.getRaw("upgrade-header"));
        player.sendMessage(msg.getRaw("upgrade-level").replace("%level%", String.valueOf(clan.level)));
        if (clan.level >= maxLevel) {
            player.sendMessage(msg.getRaw("upgrade-max"));
        } else {
            player.sendMessage(msg.getRaw("upgrade-exp")
                    .replace("%exp%", String.valueOf(clan.exp))
                    .replace("%next_exp%", String.valueOf(nextExp)));
        }

        // Aktif efektler
        List<String> effects = new ArrayList<>();
        Map<?, ?> effectMap = plugin.getConfig().getConfigurationSection("upgrades.effects") != null
                ? plugin.getConfig().getConfigurationSection("upgrades.effects").getValues(false) : new HashMap<>();
        for (Map.Entry<?, ?> e : effectMap.entrySet()) {
            int lvl = Integer.parseInt(e.getKey().toString());
            if (clan.level >= lvl) effects.add(e.getValue().toString());
        }
        String effectStr = effects.isEmpty() ? "§7Yok" : String.join(", ", effects);
        player.sendMessage(msg.getRaw("upgrade-effects").replace("%effects%", effectStr));
        player.sendMessage(msg.getRaw("upgrade-footer"));
    }

    // ──────────────────────────────────────────
    // SIRALAMA
    // ──────────────────────────────────────────
    private void handleTop(Player player) {
        List<ClanManager.Clan> top = clanManager.getTopClans(10);
        if (top.isEmpty()) { player.sendMessage(msg.get("top-empty")); return; }

        player.sendMessage(msg.getRaw("top-header"));
        for (int i = 0; i < top.size(); i++) {
            ClanManager.Clan clan = top.get(i);
            player.sendMessage(msg.getRaw("top-entry")
                    .replace("%rank%", String.valueOf(i + 1))
                    .replace("%name%", clan.name)
                    .replace("%tag%", clan.tag)
                    .replace("%level%", String.valueOf(clan.level)));
        }
        player.sendMessage(msg.getRaw("top-footer"));
    }

    // ──────────────────────────────────────────
    // RÜTBE
    // ──────────────────────────────────────────
    private void handleSetRank(Player player, String[] args) {
        ClanManager.Clan clan = requireClan(player);
        if (clan == null) return;
        if (!clan.ownerUuid.equals(player.getUniqueId())) {
            player.sendMessage(msg.get("not-clan-owner")); return;
        }
        if (args.length < 3) { player.sendMessage("§cKullanım: /clan setrank <oyuncu> <MEMBER|OFFICER>"); return; }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) { player.sendMessage(msg.get("player-not-found")); return; }

        int result = clanManager.setRank(clan, target.getUniqueId(), args[2]);
        switch (result) {
            case 0:
                player.sendMessage(msg.get("rank-updated")
                        .replace("%player%", target.getName())
                        .replace("%rank%", args[2].toUpperCase()));
                target.sendMessage(msg.get("rank-updated")
                        .replace("%player%", "Rütbeniz")
                        .replace("%rank%", args[2].toUpperCase()));
                break;
            case 1: player.sendMessage(msg.get("player-not-in-clan").replace("%player%", target.getName())); break;
            case 2: player.sendMessage(msg.get("rank-invalid")); break;
        }
    }

    // ──────────────────────────────────────────
    // YARDIM
    // ──────────────────────────────────────────
    private void showHelp(Player player) {
        List<String> lines = plugin.getMessageManager().getMessages().getStringList("command-help");
        for (String line : lines) {
            player.sendMessage(org.bukkit.ChatColor.translateAlternateColorCodes('&', line));
        }
    }

    // ──────────────────────────────────────────
    // YARDIMCI
    // ──────────────────────────────────────────
    private ClanManager.Clan requireClan(Player player) {
        ClanManager.Clan clan = clanManager.getPlayerClan(player.getUniqueId());
        if (clan == null) player.sendMessage(msg.get("not-in-clan"));
        return clan;
    }

    // ──────────────────────────────────────────
    // TAB COMPLETE
    // ──────────────────────────────────────────
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player)) return Collections.emptyList();

        if (args.length == 1) {
            return Arrays.asList("create", "disband", "invite", "join", "leave", "kick",
                    "info", "members", "bank", "pvp", "chat", "upgrade", "top", "setrank")
                    .stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }

        if (args.length == 2) {
            String sub = args[0].toLowerCase();
            if (sub.equals("invite") || sub.equals("kick") || sub.equals("setrank")) {
                return Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase()))
                        .collect(Collectors.toList());
            }
            if (sub.equals("bank")) {
                return Arrays.asList("deposit", "withdraw", "balance").stream()
                        .filter(s -> s.startsWith(args[1].toLowerCase()))
                        .collect(Collectors.toList());
            }
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("setrank")) {
            return Arrays.asList("MEMBER", "OFFICER").stream()
                    .filter(s -> s.toLowerCase().startsWith(args[2].toLowerCase()))
                    .collect(Collectors.toList());
        }

        return Collections.emptyList();
    }
}
