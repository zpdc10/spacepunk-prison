package dev.spacepunk.prison.parkour;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.IsoFields;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Weekly time trials: every course's best time per player this week, prizes owed to players who were offline when
 * the week was settled, and last week's board winners. Stored in parkour-weekly.json, written off the main thread.
 * Weeks run Monday to Sunday in the parkour timezone.
 */
final class WeeklyBoard {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    static final class Entry {
        String name;
        long millis;
        long at;
    }

    static final class Owed {
        long tokens;
        long shards;
        List<String> lines = new ArrayList<>();
    }

    static final class State {
        String week;
        /** course id -> player uuid -> best this week. */
        Map<String, Map<String, Entry>> boards = new HashMap<>();
        Map<String, Owed> pending = new HashMap<>();
        String lastWeek = "";
        List<String> lastWinners = new ArrayList<>();
    }

    private static final Comparator<Map.Entry<String, Entry>> ORDER =
            Comparator.comparingLong((Map.Entry<String, Entry> e) -> e.getValue().millis).thenComparingLong(e -> e.getValue().at);

    private final Plugin plugin;
    private final File file;
    private State state = new State();
    private boolean dirty;

    WeeklyBoard(Plugin plugin, ZoneId zone) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "parkour-weekly.json");
        load(zone);
    }

    private void load(ZoneId zone) {
        if (file.exists()) {
            try {
                State s = GSON.fromJson(Files.readString(file.toPath(), StandardCharsets.UTF_8), State.class);
                if (s != null) state = s;
            } catch (Exception e) {
                plugin.getLogger().warning("[parkour] could not read " + file.getName() + ", starting fresh: " + e.getMessage());
            }
        }
        if (state.boards == null) state.boards = new HashMap<>();
        if (state.pending == null) state.pending = new HashMap<>();
        if (state.lastWinners == null) state.lastWinners = new ArrayList<>();
        if (state.lastWeek == null) state.lastWeek = "";
        if (state.week == null) state.week = weekKey(zone);
    }

    /** Writes the file (async unless sync) if anything changed. */
    void save(boolean sync) {
        if (!dirty) return;
        dirty = false;
        String json = GSON.toJson(state);
        Runnable write = () -> {
            try {
                File tmp = new File(file.getParentFile(), file.getName() + ".tmp");
                Files.writeString(tmp.toPath(), json, StandardCharsets.UTF_8);
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                plugin.getLogger().warning("[parkour] could not save " + file.getName() + ": " + e.getMessage());
            }
        };
        if (sync || !plugin.isEnabled()) write.run();
        else Bukkit.getScheduler().runTaskAsynchronously(plugin, write);
    }

    static String weekKey(ZoneId zone) {
        ZonedDateTime now = ZonedDateTime.now(zone);
        return now.get(IsoFields.WEEK_BASED_YEAR) + "-W" + String.format("%02d", now.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
    }

    static String untilReset(ZoneId zone) {
        ZonedDateTime now = ZonedDateTime.now(zone);
        ZonedDateTime next = now.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).atStartOfDay(zone);
        long s = Math.max(0, Duration.between(now, next).getSeconds());
        long d = s / 86400, h = (s % 86400) / 3600, m = (s % 3600) / 60;
        return d > 0 ? d + "d " + h + "h" : h > 0 ? h + "h " + m + "m" : m + "m";
    }

    String week() { return state.week; }

    /** Records a finish. Returns true if it is the player's best on this course this week. */
    boolean submit(String course, UUID id, String name, long millis) {
        Map<String, Entry> board = state.boards.computeIfAbsent(course, k -> new HashMap<>());
        Entry e = board.get(id.toString());
        if (e != null && e.millis <= millis) {
            if (!name.equals(e.name)) { e.name = name; dirty = true; }
            return false;
        }
        Entry n = new Entry();
        n.name = name;
        n.millis = millis;
        n.at = System.currentTimeMillis();
        board.put(id.toString(), n);
        dirty = true;
        return true;
    }

    static List<Map.Entry<String, Entry>> sorted(Map<String, Entry> board) {
        if (board == null) return List.of();
        return board.entrySet().stream().sorted(ORDER).toList();
    }

    List<Map.Entry<String, Entry>> top(String course, int n) {
        return sorted(state.boards.get(course)).stream().limit(n).toList();
    }

    int entrants(String course) {
        Map<String, Entry> b = state.boards.get(course);
        return b == null ? 0 : b.size();
    }

    /** 1-based place this week, or 0 without a time. */
    int rank(String course, UUID id) {
        List<Map.Entry<String, Entry>> all = sorted(state.boards.get(course));
        for (int i = 0; i < all.size(); i++) if (all.get(i).getKey().equals(id.toString())) return i + 1;
        return 0;
    }

    Entry entry(String course, UUID id) {
        Map<String, Entry> b = state.boards.get(course);
        return b == null ? null : b.get(id.toString());
    }

    /** If the week changed (or force), returns the finished week's boards and starts a new week; otherwise null. */
    Map<String, Map<String, Entry>> takeIfNewWeek(ZoneId zone, boolean force) {
        String now = weekKey(zone);
        if (!force && now.equals(state.week)) return null;
        Map<String, Map<String, Entry>> old = state.boards;
        state.lastWeek = state.week;
        state.boards = new HashMap<>();
        state.week = now;
        dirty = true;
        return old;
    }

    void owe(UUID id, long tokens, long shards, String line) {
        Owed o = state.pending.computeIfAbsent(id.toString(), k -> new Owed());
        o.tokens += tokens;
        o.shards += shards;
        o.lines.add(line);
        dirty = true;
    }

    /** Prizes owed to this player; clears them. */
    Owed claim(UUID id) {
        Owed o = state.pending.remove(id.toString());
        if (o != null) dirty = true;
        return o;
    }

    void lastWinners(List<String> lines) {
        state.lastWinners = new ArrayList<>(lines);
        dirty = true;
    }

    List<String> lastWinners() { return state.lastWinners; }

    String lastWeek() { return state.lastWeek; }

    /** Admin: wipes this week's times without paying. */
    void clear() {
        state.boards.clear();
        dirty = true;
    }

    void removeCourse(String course) {
        if (state.boards.remove(course) != null) dirty = true;
    }
}
