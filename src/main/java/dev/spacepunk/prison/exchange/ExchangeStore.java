package dev.spacepunk.prison.exchange;

import dev.spacepunk.prison.api.Checkpoints;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** SQLite state with one-time legacy JSON import. */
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
    private final File file;
    private State state = new State();

    ExchangeStore(Plugin plugin) {
        this.file = new File(plugin.getDataFolder(), "exchange.json");
    }

    void load() {
        String json = Checkpoints.get().read("exchange", file);
        if (json != null) state = GSON.fromJson(json, State.class);
        state.normalize();
    }

    State state() { return state; }

    void markDirty() { Checkpoints.get().dirty("exchange", () -> GSON.toJson(state)); }
}
