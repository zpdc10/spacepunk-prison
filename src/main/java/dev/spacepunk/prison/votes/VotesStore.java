package dev.spacepunk.prison.votes;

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
final class VotesStore {
    static final class Pending {
        String service;
        /** When the vote arrived (epoch millis). */
        long at;

        Pending() {}

        Pending(String service, long at) {
            this.service = service;
            this.at = at;
        }
    }

    static final class State {
        /** Player uuid -> votes that arrived while they were offline, oldest first. */
        Map<String, List<Pending>> pending = new LinkedHashMap<>();
        /** Rewarded votes since the last Uplink Surge. */
        int uplinkCharge;
        /** End of the running Uplink Surge (epoch millis), 0 if none. */
        long uplinkEndsAt;
        long uplinksRun;
        long votesRewarded;

        void normalize() {
            if (pending == null) pending = new LinkedHashMap<>();
            pending.values().removeIf(l -> l == null || l.isEmpty());
        }
    }

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private final File file;
    private State state = new State();

    VotesStore(Plugin plugin) {
        this.file = new File(plugin.getDataFolder(), "votes.json");
    }

    void load() {
        String json = Checkpoints.get().read("votes", file);
        if (json != null) state = GSON.fromJson(json, State.class);
        state.normalize();
    }

    State state() { return state; }

    List<Pending> pendingFor(String uuid) { return state.pending.computeIfAbsent(uuid, k -> new ArrayList<>()); }

    void markDirty() { Checkpoints.get().dirty("votes", () -> GSON.toJson(state)); }
}
