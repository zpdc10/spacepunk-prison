package dev.spacepunk.prison.auction;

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
final class AuctionStore {
    static final class State {
        long nextId = 1;
        List<Listing> listings = new ArrayList<>();
        /** Player uuid -> items waiting in their collection bin (encoded like Listing#item). */
        Map<String, List<String>> claims = new LinkedHashMap<>();
        /** Player uuid -> Credits owed while they were offline (sales, refunds). */
        Map<String, Long> pending = new LinkedHashMap<>();
        /** Player uuid -> messages to show on their next join. */
        Map<String, List<String>> notices = new LinkedHashMap<>();

        void normalize() {
            if (listings == null) listings = new ArrayList<>();
            if (claims == null) claims = new LinkedHashMap<>();
            if (pending == null) pending = new LinkedHashMap<>();
            if (notices == null) notices = new LinkedHashMap<>();
            listings.removeIf(l -> l == null || l.seller == null || l.item == null);
        }
    }

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private final File file;
    private State state = new State();

    AuctionStore(Plugin plugin) {
        this.file = new File(plugin.getDataFolder(), "auctions.json");
    }

    void load() {
        String json = Checkpoints.get().read("auction", file);
        if (json != null) state = GSON.fromJson(json, State.class);
        state.normalize();
    }

    State state() { return state; }

    void markDirty() { Checkpoints.get().dirty("auction", () -> GSON.toJson(state)); }
}
