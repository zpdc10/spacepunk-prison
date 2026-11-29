package dev.spacepunk.prison.combat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server-wide combat records for the dock boards: fastest raid clears per tier and the top Combat Ratings. */
final class Records {
    static final class Clear {
        List<String> names = new ArrayList<>();
        int seconds;
    }

    static final class Rating {
        String name;
        int level;
        long xp;
    }

    static final class State {
        Map<String, List<Clear>> raids = new HashMap<>();
        Map<String, Rating> ratings = new HashMap<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final File file;
    private State state = new State();
    private boolean dirty;

    Records(Plugin plugin) {
        this.file = new File(plugin.getDataFolder(), "combat-records.json");
        if (file.exists()) {
            try {
                State s = GSON.fromJson(Files.readString(file.toPath(), StandardCharsets.UTF_8), State.class);
                if (s != null) state = s;
            } catch (IOException | RuntimeException e) {
                plugin.getLogger().warning("[combat] could not read " + file.getName() + ": " + e.getMessage());
            }
        }
        if (state.raids == null) state.raids = new HashMap<>();
        if (state.ratings == null) state.ratings = new HashMap<>();
    }

    void raid(String tier, List<String> names, int seconds) {
        List<Clear> list = state.raids.computeIfAbsent(tier, k -> new ArrayList<>());
        Clear c = new Clear();
        c.names = new ArrayList<>(names);
        c.seconds = seconds;
        list.add(c);
        list.sort((a, b) -> Integer.compare(a.seconds, b.seconds));
        while (list.size() > 5) list.remove(list.size() - 1);
        dirty = true;
    }

    List<Clear> raids(String tier) { return state.raids.getOrDefault(tier, List.of()); }

    void rating(UUID id, String name, int level, long xp) {
        Rating r = state.ratings.computeIfAbsent(id.toString(), k -> new Rating());
        if (r.level == level && r.xp == xp && name.equals(r.name)) return;
        r.name = name;
        r.level = level;
        r.xp = xp;
        dirty = true;
    }

    List<Rating> topRatings(int n) {
        List<Rating> all = new ArrayList<>(state.ratings.values());
        all.sort((a, b) -> b.xp != a.xp ? Long.compare(b.xp, a.xp) : Integer.compare(b.level, a.level));
        return all.subList(0, Math.min(n, all.size()));
    }

    void save(boolean force) {
        if (!dirty && !force) return;
        try {
            file.getParentFile().mkdirs();
            Files.writeString(file.toPath(), GSON.toJson(state), StandardCharsets.UTF_8);
            dirty = false;
        } catch (IOException e) {
            // try again next time
        }
    }
}
