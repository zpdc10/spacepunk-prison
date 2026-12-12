package dev.spacepunk.prison.data;

import dev.spacepunk.prison.api.Currency;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class StorageTest {
    @TempDir Path dir;
    private final UUID id = UUID.randomUUID();

    private ProfileStorage.Batch settlement(long amount, long tradeId) {
        PlayerProfile p = new PlayerProfile(id, "Miner");
        p.balance(Currency.CREDITS, amount);
        return new ProfileStorage.Batch(UUID.randomUUID(), Map.of(id, ProfileStorage.Snapshot.of(p)),
                Map.of("auction", "{\"pending\":{}}"), Map.of(tradeId, "{}"));
    }

    @Test void payoutAndHistorySurviveRestartAndDuplicateCommit() throws Exception {
        var payment = settlement(450, 1);
        try (var sql = new ProfileStorage(dir.toFile())) {
            sql.commit(payment);
        }
        try (var sql = new ProfileStorage(dir.toFile())) {
            sql.commit(payment);
            assertEquals(450, sql.loadOrCreate(id, "Miner").balance(Currency.CREDITS));
            assertEquals(payment.documents(), sql.documents());
        }
    }

    @Test void failedHistoryInsertRollsBackEveryTable() throws Exception {
        try (var sql = new ProfileStorage(dir.toFile())) {
            sql.commit(settlement(0, 9));
            var pending = Map.of("auction", "{\"pending\":{\"miner\":450}}");
            sql.commit(new ProfileStorage.Batch(UUID.randomUUID(), Map.of(), pending, Map.of()));
            assertThrows(SQLException.class, () -> sql.commit(settlement(450, 9)));
            assertEquals(0, sql.loadOrCreate(id, "Miner").balance(Currency.CREDITS));
            assertEquals(pending, sql.documents());
        }
    }

    @Test void retryRetainsQuitSnapshotAndOrdersLaterRevisions() throws Exception {
        var storage = new ProfileStorage(dir.toFile());
        var writer = new CheckpointWriter(storage, Logger.getAnonymousLogger());
        var blocked = new CountDownLatch(1);
        var recovered = new CountDownLatch(1);
        try (var conn = DriverManager.getConnection("jdbc:sqlite:" + dir.resolve("data.db"));
             var st = conn.createStatement()) {
            st.execute("CREATE TRIGGER fail BEFORE INSERT ON profiles BEGIN SELECT RAISE(ABORT,'forced'); END");
            writer.enqueue(settlement(10, 1));
            writer.load(() -> {}, blocked::countDown);
            assertTrue(blocked.await(5, TimeUnit.SECONDS));
            writer.enqueue(settlement(20, 2));
            st.execute("DROP TRIGGER fail");
            writer.load(recovered::countDown, () -> {});
            assertTrue(recovered.await(5, TimeUnit.SECONDS));
        } finally {
            writer.close();
        }
        try (var sql = new ProfileStorage(dir.toFile());
             var conn = DriverManager.getConnection("jdbc:sqlite:" + dir.resolve("data.db"));
             var query = conn.createStatement();
             var rows = query.executeQuery("SELECT count(*) FROM trade_history")) {
            assertTrue(rows.next());
            assertEquals(2, rows.getInt(1));
            assertEquals(20, sql.loadOrCreate(id, "Miner").balance(Currency.CREDITS));
        }
    }

    @Test void legacyProfileMigratesAndRejectsFutureVersions() throws Exception {
        try (var conn = DriverManager.getConnection("jdbc:sqlite:" + dir.resolve("data.db"));
             var st = conn.createStatement()) {
            st.execute("CREATE TABLE profiles(uuid TEXT PRIMARY KEY,name TEXT,credits INTEGER,tokens INTEGER,shards INTEGER,grade INTEGER,prestige INTEGER,module_data TEXT)");
            st.execute("INSERT INTO profiles VALUES('" + id + "','Miner',1,2,3,4,5,'{\"mining\":\"{}\"}')");
            try (var sql = new ProfileStorage(dir.toFile())) {
                var p = sql.loadOrCreate(id, "Miner");
                assertEquals("{}", p.moduleData("mining"));
                assertEquals(5, p.prestige());
                sql.commit(new ProfileStorage.Batch(UUID.randomUUID(), Map.of(id, ProfileStorage.Snapshot.of(p)), Map.of(), Map.of()));
                st.execute("UPDATE profiles SET module_versions='{\"mining\":99}'");
                assertThrows(IllegalStateException.class, () -> sql.loadOrCreate(id, "Miner"));
            }
        }
    }

    @Test void snapshotsSerializeChangesOnceAndRemainImmutable() {
        PlayerProfile p = new PlayerProfile(id, "Miner");
        p.deferModule("cargo", () -> { throw new AssertionError("superseded"); });
        p.deferModule("cargo", () -> "{}");
        var snap = ProfileStorage.Snapshot.of(p);
        p.moduleData("cargo", null);
        assertEquals("{}", snap.modules().get("cargo"));
    }

    @Test void reconnectRejectsPreviousSessionEvenWhenEqual() {
        var sessions = new LoginSessions<String>();
        String old = new String("Miner"), current = new String("Miner");
        sessions.begin(id, old);
        sessions.remove(id);
        sessions.begin(id, current);
        assertFalse(sessions.current(id, old));
        assertTrue(sessions.current(id, current));
        sessions.clear();
        assertFalse(sessions.current(id, current));
    }
}
