package dev.spacepunk.prison.data;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import dev.spacepunk.prison.api.Currency;

import java.io.File;
import java.lang.reflect.Type;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.UUID;

/**
 * SQLite persistence for profiles. Blocking: call ONLY from the storage executor, never the main thread.
 * Schema is one row per player; module data is a JSON object of {moduleKey: jsonString}.
 */
public final class ProfileStorage implements AutoCloseable {
    private static final Gson GSON = new Gson();
    private static final Type VERSIONS = new TypeToken<Map<String, Integer>>() {}.getType();
    private static final Type MAP_TYPE = new TypeToken<Map<String, String>>() {}.getType();
    private final Connection connection;

    public ProfileStorage(File dataFolder) throws SQLException {
        dataFolder.mkdirs();
        this.connection = DriverManager.getConnection("jdbc:sqlite:" + new File(dataFolder, "data.db").getAbsolutePath());
        try (Statement st = connection.createStatement()) {
            st.execute("PRAGMA journal_mode=WAL");
            st.execute("PRAGMA busy_timeout=2000");
            st.execute("CREATE TABLE IF NOT EXISTS documents (name TEXT PRIMARY KEY, version INTEGER NOT NULL, payload TEXT NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS trade_history (id INTEGER PRIMARY KEY, payload TEXT NOT NULL)");
            st.execute("CREATE TABLE IF NOT EXISTS checkpoint (slot INTEGER PRIMARY KEY, tx TEXT NOT NULL)");
            st.execute("""
                CREATE TABLE IF NOT EXISTS profiles (
                  uuid TEXT PRIMARY KEY,
                  name TEXT NOT NULL,
                  credits INTEGER NOT NULL DEFAULT 0,
                  tokens INTEGER NOT NULL DEFAULT 0,
                  shards INTEGER NOT NULL DEFAULT 0,
                  grade INTEGER NOT NULL DEFAULT 1,
                  prestige INTEGER NOT NULL DEFAULT 0,
                  module_data TEXT NOT NULL DEFAULT '{}'
                )""");
            boolean versioned = false;
            try (ResultSet columns = st.executeQuery("PRAGMA table_info(profiles)")) {
                while (columns.next()) if ("module_versions".equals(columns.getString("name"))) versioned = true;
            }
            if (!versioned) st.execute("ALTER TABLE profiles ADD COLUMN module_versions TEXT NOT NULL DEFAULT '{}'");
        } catch (SQLException failure) {
            connection.close();
            throw failure;
        }
    }

    public PlayerProfile loadOrCreate(UUID uuid, String name) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM profiles WHERE uuid = ?")) {
            ps.setString(1, uuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                PlayerProfile p = new PlayerProfile(uuid, name);
                if (rs.next()) {
                    p.balance(Currency.CREDITS, rs.getLong("credits"));
                    p.balance(Currency.TOKENS, rs.getLong("tokens"));
                    p.balance(Currency.SHARDS, rs.getLong("shards"));
                    p.grade(rs.getInt("grade"));
                    p.prestige(rs.getInt("prestige"));
                    Map<String, String> md = GSON.fromJson(rs.getString("module_data"), MAP_TYPE);
                    Map<String, Integer> versions = GSON.fromJson(rs.getString("module_versions"), VERSIONS);
                    if (md == null || versions == null) throw new SQLException("Missing profile data for " + uuid);
                    md.forEach((key, raw) -> {
                        int version = versions.getOrDefault(key, 0);
                        Schemas.check(key, version);
                        p.moduleData(key, key.endsWith("_corrupt") ? raw : Schemas.upgrade(key, version, raw));
                    });
                }
                return p;
            }
        }
    }

    /** Snapshot must be taken on the main thread; see {@link Snapshot#of}. */
    private void save(Snapshot s) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement("""
                INSERT INTO profiles (uuid, name, credits, tokens, shards, grade, prestige, module_data, module_versions)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(uuid) DO UPDATE SET name=excluded.name, credits=excluded.credits, tokens=excluded.tokens,
                  shards=excluded.shards, grade=excluded.grade, prestige=excluded.prestige, module_data=excluded.module_data,
                  module_versions=excluded.module_versions
                """)) {
            ps.setString(1, s.uuid.toString());
            ps.setString(2, s.name);
            ps.setLong(3, s.credits);
            ps.setLong(4, s.tokens);
            ps.setLong(5, s.shards);
            ps.setInt(6, s.grade);
            ps.setInt(7, s.prestige);
            ps.setString(8, GSON.toJson(s.modules));
            Map<String, Integer> versions = new java.util.HashMap<>();
            for (String key : s.modules.keySet()) versions.put(key, Schemas.VERSION);
            ps.setString(9, GSON.toJson(versions));
            ps.executeUpdate();
        }
    }

    Map<String, String> documents() throws SQLException {
        Map<String, String> result = new java.util.HashMap<>();
        try (Statement st = connection.createStatement(); ResultSet rows = st.executeQuery("SELECT * FROM documents")) {
            while (rows.next()) {
                String key = rows.getString("name");
                result.put(key, Schemas.upgrade(key, rows.getInt("version"), rows.getString("payload")));
            }
        }
        return result;
    }

    record Batch(UUID tx, Map<UUID, Snapshot> profiles, Map<String, String> documents, Map<Long, String> trades) {}

    // One writer, FIFO. A retry after an ambiguous commit sees the same transaction marker.
    void commit(Batch batch) throws SQLException {
        connection.setAutoCommit(false);
        try {
            try (Statement st = connection.createStatement();
                 ResultSet row = st.executeQuery("SELECT tx FROM checkpoint WHERE slot=1")) {
                if (row.next() && batch.tx().toString().equals(row.getString(1))) {
                    connection.rollback();
                    return;
                }
            }
            for (Snapshot profile : batch.profiles().values()) save(profile);
            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT OR REPLACE INTO documents(name,version,payload) VALUES(?,?,?)")) {
                for (var entry : batch.documents().entrySet()) {
                    ps.setString(1, entry.getKey());
                    ps.setInt(2, Schemas.VERSION);
                    ps.setString(3, entry.getValue());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            try (PreparedStatement ps = connection.prepareStatement("INSERT INTO trade_history VALUES(?,?)")) {
                for (var entry : batch.trades().entrySet()) {
                    ps.setLong(1, entry.getKey());
                    ps.setString(2, entry.getValue());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            try (PreparedStatement ps = connection.prepareStatement("INSERT OR REPLACE INTO checkpoint VALUES(1,?)")) {
                ps.setString(1, batch.tx().toString());
                ps.executeUpdate();
            }
            connection.commit();
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    @Override public void close() throws SQLException { connection.close(); }

    /** Immutable copy of a profile, safe to hand to the storage thread. */
    public record Snapshot(UUID uuid, String name, long credits, long tokens, long shards,
                           int grade, int prestige, Map<String, String> modules) {
        public static Snapshot of(PlayerProfile p) {
            var modules = p.allModuleData();
            return new Snapshot(p.uuid(), p.lastName(), p.balance(Currency.CREDITS), p.balance(Currency.TOKENS),
                    p.balance(Currency.SHARDS), p.grade(), p.prestige(), modules);
        }
    }
}
