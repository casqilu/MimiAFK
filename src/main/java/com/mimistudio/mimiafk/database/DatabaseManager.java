package com.mimistudio.mimiafk.database;

import com.mimistudio.mimiafk.MimiAFK;
import com.mimistudio.mimiafk.data.LeaderboardEntry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.sql.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class DatabaseManager {

    private final MimiAFK plugin;
    private final Map<UUID, Double> voidsCache = new ConcurrentHashMap<>();
    private final Map<UUID, Long> afkTimeCache = new ConcurrentHashMap<>();
    private final Map<UUID, List<String>> upgradesCache = new ConcurrentHashMap<>();
    private final Map<UUID, String> usernameCache = new ConcurrentHashMap<>();
    private String dbType;
    private File yamlFile;
    private FileConfiguration yamlConfig;
    private Connection sqliteConnection;

    public DatabaseManager(MimiAFK plugin) {
        this.plugin = plugin;
        initialize();
    }

    private void initialize() {
        dbType = plugin.getConfig().getString("database.type", "SQLite").toUpperCase();
        plugin.getLogger().info("Using database type: " + dbType);

        switch (dbType) {
            case "YAML":
                setupYaml();
                break;
            case "MYSQL":
            case "MARIADB":
                plugin.getLogger().warning("MySQL/MariaDB requires additional driver setup. Using SQLite as fallback.");
            case "SQLITE":
            default:
                setupSqlite();
                break;
        }
        loadCache();
    }

    private void setupYaml() {
        try {
            File dataDir = new File(plugin.getDataFolder(), "data");
            if (!dataDir.exists()) dataDir.mkdirs();
            yamlFile = new File(dataDir, "playerdata.yml");
            if (!yamlFile.exists()) {
                yamlFile.createNewFile();
            }
            yamlConfig = YamlConfiguration.loadConfiguration(yamlFile);
            plugin.getLogger().info("YAML database loaded successfully.");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void setupSqlite() {
        try {
            File dataDir = new File(plugin.getDataFolder(), "data");
            if (!dataDir.exists()) dataDir.mkdirs();
            String url = "jdbc:sqlite:" + new File(dataDir, "playerdata.db").getAbsolutePath();
            sqliteConnection = DriverManager.getConnection(url);
            createSqliteTables();
            plugin.getLogger().info("SQLite database connected successfully.");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void createSqliteTables() {
        String sql = "CREATE TABLE IF NOT EXISTS player_data (" +
                "uuid TEXT PRIMARY KEY," +
                "username TEXT," +
                "voids REAL NOT NULL DEFAULT 0," +
                "afk_time INTEGER NOT NULL DEFAULT 0," +
                "upgrades TEXT" +
                ")";
        try (Statement stmt = sqliteConnection.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            e.printStackTrace();
        }

        ensureSqliteColumn("afk_time", "INTEGER NOT NULL DEFAULT 0");
        ensureSqliteColumn("upgrades", "TEXT");
        ensureSqliteColumn("username", "TEXT");
    }

    private void loadCache() {
        voidsCache.clear();
        afkTimeCache.clear();
        upgradesCache.clear();
        usernameCache.clear();
        if ("YAML".equals(dbType) && yamlConfig != null) {
            if (yamlConfig.isConfigurationSection("players")) {
                for (String uuidStr : yamlConfig.getConfigurationSection("players").getKeys(false)) {
                    try {
                        UUID uuid = UUID.fromString(uuidStr);
                        double voids = yamlConfig.getDouble("players." + uuidStr + ".voids", 0);
                        long afkTime = yamlConfig.getLong("players." + uuidStr + ".afk-time", 0);
                        String username = yamlConfig.getString("players." + uuidStr + ".username", "Unknown");
                        voidsCache.put(uuid, voids);
                        afkTimeCache.put(uuid, afkTime);
                        usernameCache.put(uuid, username != null ? username : "Unknown");
                        List<String> upgrades = yamlConfig.getStringList("players." + uuidStr + ".upgrades");
                        upgradesCache.put(uuid, upgrades);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }
        } else if (sqliteConnection != null) {
            String sql = "SELECT * FROM player_data";
            try (Statement stmt = sqliteConnection.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                boolean hasUpgradesColumn = false;
                boolean hasAfkTimeColumn = false;
                boolean hasUsernameColumn = false;
                try {
                    java.sql.ResultSetMetaData metaData = rs.getMetaData();
                    for (int i = 1; i <= metaData.getColumnCount(); i++) {
                        if ("upgrades".equalsIgnoreCase(metaData.getColumnName(i))) {
                            hasUpgradesColumn = true;
                        }
                        if ("afk_time".equalsIgnoreCase(metaData.getColumnName(i))) {
                            hasAfkTimeColumn = true;
                        }
                        if ("username".equalsIgnoreCase(metaData.getColumnName(i))) {
                            hasUsernameColumn = true;
                        }
                    }
                } catch (SQLException ignored) {}

                while (rs.next()) {
                    UUID uuid = UUID.fromString(rs.getString("uuid"));
                    double voids = rs.getDouble("voids");
                    long afkTime = hasAfkTimeColumn ? rs.getLong("afk_time") : 0L;
                    String username = hasUsernameColumn ? rs.getString("username") : "Unknown";
                    voidsCache.put(uuid, voids);
                    afkTimeCache.put(uuid, afkTime);
                    usernameCache.put(uuid, username != null ? username : "Unknown");

                    if (hasUpgradesColumn) {
                        String upgradesStr = rs.getString("upgrades");
                        List<String> upgrades = new ArrayList<>();
                        if (upgradesStr != null && !upgradesStr.isEmpty()) {
                            upgrades = Arrays.asList(upgradesStr.split(","));
                        }
                        upgradesCache.put(uuid, upgrades);
                    } else {
                        upgradesCache.put(uuid, new ArrayList<>());
                    }
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public double getVoids(UUID uuid) {
        return voidsCache.getOrDefault(uuid, 0.0);
    }

    public long getAfkTimeSeconds(UUID uuid) {
        return afkTimeCache.getOrDefault(uuid, 0L);
    }

    public void addAfkTimeMillis(UUID uuid, long millis) {
        if (millis <= 0) {
            return;
        }
        long secondsToAdd = millis / 1000L;
        if (secondsToAdd <= 0) {
            return;
        }

        long current = afkTimeCache.getOrDefault(uuid, 0L);
        afkTimeCache.put(uuid, current + secondsToAdd);
        saveAsync(uuid);
    }

    public void setVoids(UUID uuid, double amount) {
        voidsCache.put(uuid, amount);
        saveAsync(uuid);
    }

    public void addVoids(UUID uuid, double amount) {
        double current = voidsCache.getOrDefault(uuid, 0.0);
        voidsCache.put(uuid, current + amount);
        saveAsync(uuid);
    }

    public void removeVoids(UUID uuid, double amount) {
        double current = voidsCache.getOrDefault(uuid, 0.0);
        voidsCache.put(uuid, Math.max(0, current - amount));
        saveAsync(uuid);
    }

    public List<String> getPurchasedUpgrades(UUID uuid) {
        return new ArrayList<>(upgradesCache.getOrDefault(uuid, new ArrayList<>()));
    }

    public void addPurchasedUpgrade(UUID uuid, String upgradeId) {
        List<String> upgrades = upgradesCache.computeIfAbsent(uuid, k -> new ArrayList<>());
        if (!upgrades.contains(upgradeId)) {
            upgrades.add(upgradeId);
            saveAsync(uuid);
        }
    }

    public void updateUsername(UUID uuid, String username) {
        if (username == null || username.isBlank()) return;
        String current = usernameCache.get(uuid);
        if (current == null || !current.equalsIgnoreCase(username)) {
            usernameCache.put(uuid, username);
            saveAsync(uuid);
        }
    }

    private void saveAsync(UUID uuid) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            savePlayer(uuid);
        });
    }

    private synchronized void savePlayer(UUID uuid) {
        double voids = voidsCache.getOrDefault(uuid, 0.0D);
        long afkTime = afkTimeCache.getOrDefault(uuid, 0L);
        List<String> upgrades = new ArrayList<>(upgradesCache.getOrDefault(uuid, Collections.emptyList()));
        String username = usernameCache.getOrDefault(uuid, "Unknown");

        if ("YAML".equals(dbType) && yamlConfig != null) {
            yamlConfig.set("players." + uuid.toString() + ".username", username);
            yamlConfig.set("players." + uuid.toString() + ".voids", voids);
            yamlConfig.set("players." + uuid.toString() + ".afk-time", afkTime);
            yamlConfig.set("players." + uuid.toString() + ".upgrades", upgrades);
            try {
                yamlConfig.save(yamlFile);
            } catch (IOException e) {
                e.printStackTrace();
            }
        } else if (sqliteConnection != null) {
            String upgradesStr = String.join(",", upgrades);
            String sql = "REPLACE INTO player_data (uuid, username, voids, afk_time, upgrades) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = sqliteConnection.prepareStatement(sql)) {
                ps.setString(1, uuid.toString());
                ps.setString(2, username);
                ps.setDouble(3, voids);
                ps.setLong(4, afkTime);
                ps.setString(5, upgradesStr);
                ps.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public void saveAll() {
        Set<UUID> uuids = new HashSet<>();
        uuids.addAll(voidsCache.keySet());
        uuids.addAll(afkTimeCache.keySet());
        uuids.addAll(upgradesCache.keySet());

        if ("YAML".equals(dbType) && yamlConfig != null) {

            for (UUID uuid : uuids) {
                double voids = voidsCache.getOrDefault(uuid, 0.0D);
                long afkTime = afkTimeCache.getOrDefault(uuid, 0L);
                List<String> upgrades = new ArrayList<>(upgradesCache.getOrDefault(uuid, Collections.emptyList()));
                String username = usernameCache.getOrDefault(uuid, "Unknown");

                yamlConfig.set("players." + uuid.toString() + ".username", username);
                yamlConfig.set("players." + uuid.toString() + ".voids", voids);
                yamlConfig.set("players." + uuid.toString() + ".afk-time", afkTime);
                yamlConfig.set("players." + uuid.toString() + ".upgrades", upgrades);
            }

            try {
                yamlConfig.save(yamlFile);
            } catch (IOException e) {
                e.printStackTrace();
            }
        } else {
            for (UUID uuid : uuids) {
                savePlayer(uuid);
            }
        }
    }

    public void close() {
        saveAll();
        if (sqliteConnection != null) {
            try {
                sqliteConnection.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public Map<UUID, Double> getVoidsCache() {
        return new HashMap<>(voidsCache);
    }

    public Map<UUID, Long> getAfkTimeCache() {
        return new HashMap<>(afkTimeCache);
    }

    public List<LeaderboardEntry> getTopVoids(int limit) {
        List<LeaderboardEntry> entries = buildLeaderboardEntries();
        entries.sort(Comparator.comparingDouble(LeaderboardEntry::voids).reversed());
        return entries.subList(0, Math.min(limit, entries.size()));
    }

    public List<LeaderboardEntry> getTopAfkTime(int limit) {
        List<LeaderboardEntry> entries = buildLeaderboardEntries();
        entries.sort(Comparator.comparingLong(LeaderboardEntry::afkTimeSeconds).reversed());
        return entries.subList(0, Math.min(limit, entries.size()));
    }

    public int getVoidsPosition(UUID uuid) {
        List<LeaderboardEntry> entries = buildLeaderboardEntries();
        entries.sort(Comparator.comparingDouble(LeaderboardEntry::voids).reversed());
        return getPosition(entries, uuid);
    }

    public int getAfkTimePosition(UUID uuid) {
        List<LeaderboardEntry> entries = buildLeaderboardEntries();
        entries.sort(Comparator.comparingLong(LeaderboardEntry::afkTimeSeconds).reversed());
        return getPosition(entries, uuid);
    }

    private List<LeaderboardEntry> buildLeaderboardEntries() {
        Set<UUID> uuids = new HashSet<>();
        uuids.addAll(voidsCache.keySet());
        uuids.addAll(afkTimeCache.keySet());

        List<LeaderboardEntry> entries = new ArrayList<>();
        for (UUID uuid : uuids) {
            String username = usernameCache.getOrDefault(uuid, "Unknown");
            entries.add(new LeaderboardEntry(uuid, username, voidsCache.getOrDefault(uuid, 0.0), afkTimeCache.getOrDefault(uuid, 0L)));
        }
        return entries;
    }

    private int getPosition(List<LeaderboardEntry> entries, UUID uuid) {
        for (int index = 0; index < entries.size(); index++) {
            if (entries.get(index).uuid().equals(uuid)) {
                return index + 1;
            }
        }
        return -1;
    }

    private void ensureSqliteColumn(String columnName, String definition) {
        try {
            DatabaseMetaData meta = sqliteConnection.getMetaData();
            ResultSet rs = meta.getColumns(null, null, "player_data", columnName);
            if (!rs.next()) {
                String alterSql = "ALTER TABLE player_data ADD COLUMN " + columnName + " " + definition;
                try (Statement stmt = sqliteConnection.createStatement()) {
                    stmt.execute(alterSql);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
