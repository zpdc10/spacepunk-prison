package dev.spacepunk.prison.exchange;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

/** Commodity Exchange state in plugins/SpacepunkPrison/exchange.json. Written off the main thread. */
final class ExchangeStore {
    enum Side { BUY, SELL }

    /** A resting order. A BUY order's Credits (remaining x price) and a SELL order's goods are held by the exchange. */
    static final class Order {
        long id;
        String owner;
        String ownerName;
        String commodity;
        Side side;
        long price;
        long quantity;
        long remaining;
        long createdAt;
    }

    /** One fill, kept for prices and 24h volume. */
    static final class Trade {
        long at;
        String commodity;
        long quantity;
        long price;
    }

    static final class State {
        long nextId = 1;
        List<Order> orders = new ArrayList<>();
        /** Player uuid -> commodity id -> units bought (or returned) waiting to be collected. */
        Map<String, Map<String, Long>> stock = new LinkedHashMap<>();
        /** Player uuid -> Credits owed while they were offline. */
        Map<String, Long> pending = new LinkedHashMap<>();
        /** Player uuid -> messages for their next join. */
        Map<String, List<String>> notices = new LinkedHashMap<>();
        List<Trade> trades = new ArrayList<>();
        long taxCollected;

        void normalize() {
            if (orders == null) orders = new ArrayList<>();
            if (stock == null) stock = new LinkedHashMap<>();
            if (pending == null) pending = new LinkedHashMap<>();
            if (notices == null) notices = new LinkedHashMap<>();
            if (trades == null) trades = new ArrayList<>();
            orders.removeIf(o -> o == null || o.owner == null || o.commodity == null || o.side == null || o.remaining <= 0);
        }
    }

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private final Plugin plugin;
    private final File file;
    private State state = new State();
    private boolean dirty;
    private final Object ioLock = new Object();

    ExchangeStore(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "exchange.json");
    }

    void load() throws IOException {
        if (file.exists()) {
            try {
                State s = GSON.fromJson(Files.readString(file.toPath(), StandardCharsets.UTF_8), State.class);
                state = s == null ? new State() : s;
            } catch (JsonParseException e) {
                File bad = new File(file.getParentFile(), "exchange.broken-" + System.currentTimeMillis() + ".json");
                Files.copy(file.toPath(), bad.toPath());
                plugin.getLogger().severe("exchange.json is unreadable; copied it to " + bad.getName() + " and started empty");
                state = new State();
            }
        }
        state.normalize();
    }

    State state() { return state; }

    void markDirty() { dirty = true; }

    void flushAsync() {
        if (!dirty) return;
        dirty = false;
        String json = GSON.toJson(state);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> write(json));
    }

    void flushSync() {
        dirty = false;
        write(GSON.toJson(state));
    }

    private void write(String json) {
        synchronized (ioLock) {
            try {
                file.getParentFile().mkdirs();
                File tmp = new File(file.getParentFile(), "exchange.json.tmp");
                Files.writeString(tmp.toPath(), json, StandardCharsets.UTF_8);
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not save exchange.json", e);
            }
        }
    }
}
