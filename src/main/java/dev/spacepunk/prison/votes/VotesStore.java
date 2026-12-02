package dev.spacepunk.prison.votes;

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

/** Global vote state in plugins/SpacepunkPrison/votes.json: offline votes and the Uplink Surge. Written off-thread. */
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
    private final Plugin plugin;
    private final File file;
    private final Object ioLock = new Object();
    private State state = new State();
    private boolean dirty;

    VotesStore(Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "votes.json");
    }

    void load() throws IOException {
        if (file.exists()) {
            try {
                State s = GSON.fromJson(Files.readString(file.toPath(), StandardCharsets.UTF_8), State.class);
                state = s == null ? new State() : s;
            } catch (JsonParseException e) {
                File bad = new File(file.getParentFile(), "votes.broken-" + System.currentTimeMillis() + ".json");
                Files.copy(file.toPath(), bad.toPath());
                plugin.getLogger().severe("votes.json is unreadable; copied it to " + bad.getName() + " and started empty");
                state = new State();
            }
        }
        state.normalize();
    }

    State state() { return state; }

    List<Pending> pendingFor(String uuid) { return state.pending.computeIfAbsent(uuid, k -> new ArrayList<>()); }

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
                File tmp = new File(file.getParentFile(), "votes.json.tmp");
                Files.writeString(tmp.toPath(), json, StandardCharsets.UTF_8);
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not save votes.json", e);
            }
        }
    }
}
