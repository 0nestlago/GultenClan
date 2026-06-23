package com.gulten.gultenclan.manager;

import com.gulten.gultenclan.GultenClan;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;

/**
 * Klan plugini için mesaj yöneticisi.
 * Mesajları messages_tr.yml (veya config'deki dile göre) yükler.
 */
public class MessageManager {

    private final GultenClan plugin;
    private FileConfiguration messages;
    private String prefix;

    public MessageManager(GultenClan plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        String lang = plugin.getConfig().getString("language", "tr");
        String fileName = "messages_" + lang + ".yml";

        File file = new File(plugin.getDataFolder(), fileName);
        if (!file.exists()) {
            plugin.saveResource(fileName, false);
        }

        messages = YamlConfiguration.loadConfiguration(file);

        // Varsayılan değerleri jar içinden yükle
        InputStream defStream = plugin.getResource(fileName);
        if (defStream != null) {
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(defStream, StandardCharsets.UTF_8));
            messages.setDefaults(defaults);
        }

        prefix = color(messages.getString("prefix", "&8[&6Klan&8] &7"));
    }

    /** Mesajı prefix ile birleştirip döndürür. */
    public String get(String key) {
        String raw = messages.getString(key);
        if (raw == null) {
            plugin.getLogger().log(Level.WARNING, "Eksik mesaj anahtarı: " + key);
            return color("&c[Mesaj bulunamadı: " + key + "]");
        }
        return prefix + color(raw);
    }

    /** Prefixsiz mesaj döndürür (broadcast formatı için). */
    public String getRaw(String key) {
        String raw = messages.getString(key);
        if (raw == null) return color("&c[" + key + "]");
        return color(raw);
    }

    /** Prefix döndürür. */
    public String getPrefix() {
        return prefix;
    }

    private String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    /** Ham messages configuration'ını döndürür (liste okuma vb. için). */
    public FileConfiguration getMessages() {
        return messages;
    }
}
