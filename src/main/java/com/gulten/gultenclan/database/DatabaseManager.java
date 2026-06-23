package com.gulten.gultenclan.database;

import com.gulten.gultenclan.GultenClan;
import com.gulten.gultenclan.manager.ClanManager;

import java.io.File;
import java.sql.*;
import java.util.*;
import java.util.logging.Level;

public class DatabaseManager {

    private final GultenClan plugin;
    private Connection connection;
    private final File dbFile;

    public DatabaseManager(GultenClan plugin) {
        this.plugin = plugin;
        this.dbFile = new File(plugin.getDataFolder(), "clans.db");
        initialize();
    }

    private synchronized void initialize() {
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        try {
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
            createTables();
            migrate();
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "SQLite veritabanı bağlantısı başarısız!", e);
        }
    }

    private synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "SQLite bağlantısı alınamadı!", e);
        }
        return connection;
    }

    private void createTables() {
        String clansTable = "CREATE TABLE IF NOT EXISTS gultenclan_clans (" +
                "id TEXT PRIMARY KEY," +
                "name TEXT UNIQUE NOT NULL," +
                "tag TEXT UNIQUE NOT NULL," +
                "owner_uuid TEXT NOT NULL," +
                "bank REAL DEFAULT 0," +
                "level INTEGER DEFAULT 1," +
                "exp INTEGER DEFAULT 0," +
                "pvp_enabled INTEGER DEFAULT 0" +
                ");";

        String membersTable = "CREATE TABLE IF NOT EXISTS gultenclan_members (" +
                "player_uuid TEXT PRIMARY KEY," +
                "clan_id TEXT NOT NULL," +
                "rank TEXT NOT NULL DEFAULT 'MEMBER'," +
                "joined_at INTEGER NOT NULL" +
                ");";

        try (Statement stmt = getConnection().createStatement()) {
            stmt.execute(clansTable);
            stmt.execute(membersTable);
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Veritabanı tabloları oluşturulamadı!", e);
        }
    }

    /** Eski DB şemalarına yeni kolonları ekle */
    private void migrate() {
        String[] newCols = {
            "ALTER TABLE gultenclan_clans ADD COLUMN bank REAL DEFAULT 0",
            "ALTER TABLE gultenclan_clans ADD COLUMN level INTEGER DEFAULT 1",
            "ALTER TABLE gultenclan_clans ADD COLUMN exp INTEGER DEFAULT 0",
            "ALTER TABLE gultenclan_clans ADD COLUMN pvp_enabled INTEGER DEFAULT 0"
        };
        for (String sql : newCols) {
            try (Statement stmt = getConnection().createStatement()) {
                stmt.execute(sql);
            } catch (SQLException ignored) {
                // Kolon zaten mevcutsa yoksay
            }
        }
    }

    // ===================== KLAN İŞLEMLERİ =====================

    public void saveClan(ClanManager.Clan clan) {
        String sql = "INSERT OR REPLACE INTO gultenclan_clans " +
                "(id, name, tag, owner_uuid, bank, level, exp, pvp_enabled) VALUES (?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, clan.id.toString());
            ps.setString(2, clan.name);
            ps.setString(3, clan.tag);
            ps.setString(4, clan.ownerUuid.toString());
            ps.setDouble(5, clan.bank);
            ps.setInt(6, clan.level);
            ps.setInt(7, clan.exp);
            ps.setInt(8, clan.pvpEnabled ? 1 : 0);
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Klan kaydedilemedi!", e);
        }
    }

    public void updateClanStats(ClanManager.Clan clan) {
        String sql = "UPDATE gultenclan_clans SET bank=?, level=?, exp=?, pvp_enabled=? WHERE id=?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setDouble(1, clan.bank);
            ps.setInt(2, clan.level);
            ps.setInt(3, clan.exp);
            ps.setInt(4, clan.pvpEnabled ? 1 : 0);
            ps.setString(5, clan.id.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Klan istatistikleri güncellenemedi!", e);
        }
    }

    public void deleteClan(UUID clanId) {
        try {
            try (PreparedStatement ps = getConnection().prepareStatement(
                    "DELETE FROM gultenclan_members WHERE clan_id=?")) {
                ps.setString(1, clanId.toString());
                ps.executeUpdate();
            }
            try (PreparedStatement ps = getConnection().prepareStatement(
                    "DELETE FROM gultenclan_clans WHERE id=?")) {
                ps.setString(1, clanId.toString());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Klan silinemedi!", e);
        }
    }

    // ===================== ÜYE İŞLEMLERİ =====================

    public void addMember(UUID playerUuid, UUID clanId, String rank) {
        String sql = "INSERT OR REPLACE INTO gultenclan_members (player_uuid, clan_id, rank, joined_at) VALUES (?,?,?,?)";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, playerUuid.toString());
            ps.setString(2, clanId.toString());
            ps.setString(3, rank);
            ps.setLong(4, System.currentTimeMillis());
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Üye eklenemedi!", e);
        }
    }

    public void removeMember(UUID playerUuid) {
        String sql = "DELETE FROM gultenclan_members WHERE player_uuid=?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, playerUuid.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Üye kaldırılamadı!", e);
        }
    }

    public void updateMemberRank(UUID playerUuid, String rank) {
        String sql = "UPDATE gultenclan_members SET rank=? WHERE player_uuid=?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setString(1, rank);
            ps.setString(2, playerUuid.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Rütbe güncellenemedi!", e);
        }
    }

    // ===================== VERİ YÜKLEME =====================

    /**
     * Tüm klan ve üye verilerini DB'den yükler.
     * @return ClanId -> Clan map'i
     */
    public Map<UUID, ClanManager.Clan> loadAllClans() {
        Map<UUID, ClanManager.Clan> result = new LinkedHashMap<>();

        // 1) Klanları yükle
        try (Statement stmt = getConnection().createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM gultenclan_clans")) {
            while (rs.next()) {
                UUID id = UUID.fromString(rs.getString("id"));
                String name = rs.getString("name");
                String tag = rs.getString("tag");
                UUID ownerUuid = UUID.fromString(rs.getString("owner_uuid"));
                ClanManager.Clan clan = new ClanManager.Clan(id, name, tag, ownerUuid);
                clan.bank = rs.getDouble("bank");
                clan.level = rs.getInt("level");
                clan.exp = rs.getInt("exp");
                clan.pvpEnabled = rs.getInt("pvp_enabled") == 1;
                result.put(id, clan);
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Klanlar yüklenemedi!", e);
        }

        // 2) Üyeleri yükle
        try (Statement stmt = getConnection().createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM gultenclan_members")) {
            while (rs.next()) {
                UUID playerUuid = UUID.fromString(rs.getString("player_uuid"));
                UUID clanId = UUID.fromString(rs.getString("clan_id"));
                String rank = rs.getString("rank");
                ClanManager.Clan clan = result.get(clanId);
                if (clan != null) {
                    clan.addMember(playerUuid, rank);
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Üyeler yüklenemedi!", e);
        }

        return result;
    }

    /** Tüm klanları seviyeye göre sıralı listeler (top için). */
    public List<ClanManager.Clan> loadTopClans(int limit) {
        List<ClanManager.Clan> top = new ArrayList<>();
        String sql = "SELECT * FROM gultenclan_clans ORDER BY level DESC, exp DESC LIMIT ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setInt(1, limit);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                UUID id = UUID.fromString(rs.getString("id"));
                String name = rs.getString("name");
                String tag = rs.getString("tag");
                UUID ownerUuid = UUID.fromString(rs.getString("owner_uuid"));
                ClanManager.Clan clan = new ClanManager.Clan(id, name, tag, ownerUuid);
                clan.bank = rs.getDouble("bank");
                clan.level = rs.getInt("level");
                clan.exp = rs.getInt("exp");
                clan.pvpEnabled = rs.getInt("pvp_enabled") == 1;
                top.add(clan);
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Top klanlar yüklenemedi!", e);
        }
        return top;
    }

    // ===================== BAĞLANTI KAPATMA =====================

    public synchronized void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Veritabanı bağlantısı kapatılırken hata!", e);
        }
    }
}
