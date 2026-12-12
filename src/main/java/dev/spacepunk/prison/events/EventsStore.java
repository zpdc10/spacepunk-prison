package dev.spacepunk.prison.events;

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
final class EventsStore {
    static final class Past {
        int term;
        String candidate;
        int votes;
        int voters;
        long endedAt;
    }

    static final class State {
        // ---- Station Broadcasts ----
        String active;
        long activeStartedAt;
        long activeEndsAt;
        /** "schedule", "fund" or "admin". */
        String activeSource;
        long nextAt;
        String nextType;
        boolean warned;
        /** Broadcasts waiting to start (paid for by the Station Fund while another one ran). */
        List<String> queue = new ArrayList<>();
        long broadcastsRun;

        // ---- Station Fund ----
        long fund;
        /** Player uuid -> Tokens put in this round. */
        Map<String, Long> backers = new LinkedHashMap<>();
        /** Player uuid -> last known name (for the backers list). */
        Map<String, String> names = new LinkedHashMap<>();
        long fundRounds;

        // ---- Overseer ----
        int term;
        /** Sitting Overseer (candidate id), or null before the first election ends. */
        String overseer;
        long termEndsAt;
        List<String> ballot = new ArrayList<>();
        /** Player uuid -> candidate id, for the current election. */
        Map<String, String> votes = new LinkedHashMap<>();
        /** Players already paid the voting reward this election. */
        Set<String> rewarded = new LinkedHashSet<>();
        List<Past> history = new ArrayList<>();

        void normalize() {
            if (queue == null) queue = new ArrayList<>();
            if (backers == null) backers = new LinkedHashMap<>();
            if (names == null) names = new LinkedHashMap<>();
            if (ballot == null) ballot = new ArrayList<>();
            if (votes == null) votes = new LinkedHashMap<>();
            if (rewarded == null) rewarded = new LinkedHashSet<>();
            if (history == null) history = new ArrayList<>();
        }
    }

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private final File file;
    private State state = new State();

    EventsStore(Plugin plugin) {
        this.file = new File(plugin.getDataFolder(), "events.json");
    }

    void load() {
        String json = Checkpoints.get().read("events", file);
        if (json != null) state = GSON.fromJson(json, State.class);
        state.normalize();
    }

    State state() { return state; }

    void markDirty() { Checkpoints.get().dirty("events", () -> GSON.toJson(state)); }
}
