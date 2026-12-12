package dev.spacepunk.prison.trade;

import dev.spacepunk.prison.api.Checkpoints;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** SQLite state with one-time legacy JSON import. */
final class TradeStore {
    static final class ReturnLock {
        long amount;
        long until;
        String senderName;
    }

    static final class State {
        long nextId = 1;
        /** Player uuid -> items they currently have on the table (encoded). Survives a crash mid-trade. */
        Map<String, List<String>> escrow = new LinkedHashMap<>();
        /** Player uuid -> items to hand back on their next join. */
        Map<String, List<String>> returns = new LinkedHashMap<>();
        /** Sender uuid -> (receiver uuid -> net Credits sent this prestige run). */
        Map<String, Map<String, Long>> runSent = new LinkedHashMap<>();
        /** Holder uuid -> (sender uuid -> lock): the holder can't send Credits back to the sender until it ends. */
        Map<String, Map<String, ReturnLock>> returnLocks = new LinkedHashMap<>();
        /** Players who turned trade requests off. */
        Set<String> blocking = new LinkedHashSet<>();
        /** Newest last. */
        List<TradeRecord> recent = new ArrayList<>();

        /** Replace each offered stack with its unaccepted remainder, preserving undecodable stacks. */
        int claim(String owner, java.util.function.UnaryOperator<String> deliver) {
            List<String> held = returns.get(owner);
            if (held == null) return 0;
            var cursor = held.listIterator();
            int moved = 0;
            while (cursor.hasNext()) {
                String original = cursor.next();
                String remainder = deliver.apply(original);
                if (remainder == null) cursor.remove();
                else cursor.set(remainder);
                if (!java.util.Objects.equals(original, remainder)) moved++;
            }
            if (held.isEmpty()) returns.remove(owner);
            return moved;
        }

        void recover() {
            escrow.forEach((owner, items) -> returns.computeIfAbsent(owner, k -> new ArrayList<>()).addAll(items));
            escrow.clear();
        }

        void normalize() {
            if (escrow == null) escrow = new LinkedHashMap<>();
            if (returns == null) returns = new LinkedHashMap<>();
            if (runSent == null) runSent = new LinkedHashMap<>();
            if (returnLocks == null) returnLocks = new LinkedHashMap<>();
            if (blocking == null) blocking = new LinkedHashSet<>();
            if (recent == null) recent = new ArrayList<>();
            recent.removeIf(r -> r == null || r.a == null || r.b == null);
        }
    }

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private final File file;
    private State state = new State();

    TradeStore(Plugin plugin) {
        this.file = new File(plugin.getDataFolder(), "trades.json");
    }

    void load() {
        String json = Checkpoints.get().read("trade", file);
        if (json != null) state = GSON.fromJson(json, State.class);
        state.normalize();
    }

    State state() { return state; }

    void markDirty() { Checkpoints.get().dirty("trade", () -> GSON.toJson(state)); }

    void appendLog(TradeRecord.Full record) {
        Checkpoints.get().trade(record.id, GSON.toJson(record));
    }
}
