package com.gulten.gultenclan;

import com.gulten.gultenclan.command.ClanCommand;
import com.gulten.gultenclan.database.DatabaseManager;
import com.gulten.gultenclan.listener.*;
import com.gulten.gultenclan.manager.ClanManager;
import com.gulten.gultenclan.manager.MessageManager;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

public final class GultenClan extends JavaPlugin {

    private DatabaseManager databaseManager;
    private ClanManager clanManager;
    private MessageManager messageManager;
    private Economy economy;
    private ClanChatListener chatListener;

    @Override
    public void onEnable() {
        getLogger().log(Level.INFO, "GultenClan eklentisi başlatılıyor...");

        // Config
        saveDefaultConfig();

        // Economy (Vault)
        if (!setupEconomy()) {
            getLogger().warning("Vault / Economy bulunamadı! Para işlemleri devre dışı.");
        }

        // Managers
        this.databaseManager = new DatabaseManager(this);
        this.messageManager = new MessageManager(this);
        this.clanManager = new ClanManager(this);

        // Command
        ClanCommand clanCommand = new ClanCommand(this, clanManager);
        getCommand("clan").setExecutor(clanCommand);
        getCommand("clan").setTabCompleter(clanCommand);

        // Listeners
        this.chatListener = new ClanChatListener(this, clanManager);
        Bukkit.getPluginManager().registerEvents(chatListener, this);
        Bukkit.getPluginManager().registerEvents(new ClaimIntegrationListener(this, clanManager), this);
        Bukkit.getPluginManager().registerEvents(new FriendlyFireListener(this, clanManager), this);
        Bukkit.getPluginManager().registerEvents(new ClanLevelListener(this, clanManager), this);

        // PlaceholderAPI hook
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new PlaceholderAPIHook(this, clanManager).register();
            getLogger().info("PlaceholderAPI hooku aktifleştirildi.");
        }

        // ClanChatListener referansını ClanCommand ve ClanManager'a ilet
        clanCommand.setChatListener(chatListener);
        clanManager.setChatListener(chatListener);

        getLogger().log(Level.INFO, "GultenClan başarıyla başlatıldı!");
    }

    @Override
    public void onDisable() {
        if (databaseManager != null) {
            databaseManager.close();
        }
        getLogger().log(Level.INFO, "GultenClan devre dışı bırakıldı.");
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) return false;
        RegisteredServiceProvider<Economy> rsp =
                getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false;
        economy = rsp.getProvider();
        return economy != null;
    }

    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public ClanManager getClanManager() { return clanManager; }
    public MessageManager getMessageManager() { return messageManager; }
    public Economy getEconomy() { return economy; }
    public ClanChatListener getChatListener() { return chatListener; }
}
