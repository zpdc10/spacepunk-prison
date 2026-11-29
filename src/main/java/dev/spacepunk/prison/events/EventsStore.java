package dev.spacepunk.prison.events;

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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;

/** Global events state in plugins/SpacepunkPrison/events.json. Written off the main thread. */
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
    private final Plugin plugin;
    private final File file;
    private State state = new State();
    private boolean dirty;
    private final Object ioLock = new Object();

    EventsStore(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "events.json");
    }

    void load() throws IOException {
        if (file.exists()) {
            try {
                State s = GSON.fromJson(Files.readString(file.toPath(), StandardCharsets.UTF_8), State.class);
                state = s == null ? new State() : s;
            } catch (JsonParseException e) {
                File bad = new File(file.getParentFile(), "events.broken-" + System.currentTimeMillis() + ".json");
                Files.copy(file.toPath(), bad.toPath());
                plugin.getLogger().severe("events.json is unreadable; copied it to " + bad.getName() + " and started empty");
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
                File tmp = new File(file.getParentFile(), "events.json.tmp");
                Files.writeString(tmp.toPath(), json, StandardCharsets.UTF_8);
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not save events.json", e);
            }
        }
    }
}
