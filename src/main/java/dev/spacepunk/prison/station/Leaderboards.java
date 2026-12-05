package dev.spacepunk.prison.station;

import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.FishingService;
import dev.spacepunk.prison.api.GangService;
import dev.spacepunk.prison.api.ProgressionService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.event.CurrencyChangeEvent;
import dev.spacepunk.prison.api.event.FishCaughtEvent;
import dev.spacepunk.prison.api.event.MineBlocksBrokenEvent;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.NotNull;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.io.File;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToLongFunction;
import java.util.logging.Level;

/**
 * Station leaderboards: live holograms over the projectors in the hub and the /top menu.
 *
 * The station only sees online players through the services, so it keeps its own snapshot of everyone it has seen
 * (station-leaderboards.yml): grade and prestige, catches, and weekly Credits earned and blocks mined counted from
 * events. Crews are read from {@link GangService}. Weekly boards reset Monday 00:00 in the configured zone, and
 * last week's winners stay on the board for a week. Playtime is the vanilla PLAY_ONE_MINUTE statistic (ticks online,
 * all time), read from online players and, once, from every offline player the server knows.
 */
final class Leaderboards implements Listener {
    static final String TAG = "spacepunk_station_board";
    private static final long DAY_MS = 86_400_000L;

    /** A board. value returns the score for a player entry; crews are special-cased. */
    record Def(String id, String title, String subtitle, String color, Material icon, boolean weekly, String unit) {}

    static final List<Def> DEFS = List.of(
            new Def("earners", "TOP EARNERS", "Credits earned this week", "#e0b354", Material.GOLD_INGOT, true, "Credits"),
            new Def("miners", "DEEPEST DIGGERS", "blocks mined this week", "#c8743a", Material.IRON_PICKAXE, true, "blocks"),
            new Def("anglers", "TOP ANGLERS", "fish caught, all time", "#8fd3ff", Material.FISHING_ROD, false, "catches"),
            new Def("prestige", "MOST DECORATED", "prestige, then grade", "#b07cff", Material.NETHER_STAR, false, ""),
            new Def("playtime", "LONGEST SENTENCES", "hours online, all time", "#7fd65a", Material.CLOCK, false, ""),
            new Def("crews", "TOP CREWS", "crew points this week", "#ff5a3c", Material.RED_BANNER, true, "points"));

    static final class Entry {
        String name = "?";
        int prestige, grade = 1;
        long earnedWeek, minedWeek, minedTotal, catches, playMinutes;
        long seen;
    }

    static final class Crew {
        String name = "?", tag = "";
        long points;
        int level, members;
        long seen;
    }

    private final StationModule module;
    private final File file;
    private final Map<UUID, Entry> players = new HashMap<>();
    private final Map<String, Crew> crews = new HashMap<>();
    /** Board id -> last week's top three, as display lines. */
    private final Map<String, List<String>> lastWeek = new HashMap<>();
    private String week = "";
    private boolean dirty;
    /** True once playtime has been read from every offline player (done once, the first time this runs). */
    private boolean playtimeSeeded;
    /** Board id -> its hologram. */
    private final Map<String, TextDisplay> holograms = new HashMap<>();
    private final Map<String, Location> spots = new LinkedHashMap<>();

    Leaderboards(StationModule module, File file) {
        this.module = module;
        this.file = file;
        load();
    }

    private ConfigurationSection cfg() {
        ConfigurationSection s = module.config().getConfigurationSection("leaderboards");
        return s == null ? new YamlConfiguration() : s;
    }

    boolean enabled() { return cfg().getBoolean("enabled", true); }

    // ------------------------------------------------------------------ tracking

    private Entry entry(UUID id) {
        Entry e = players.computeIfAbsent(id, k -> new Entry());
        Player p = Bukkit.getPlayer(id);
        if (p != null) e.name = p.getName();
        e.seen = System.currentTimeMillis();
        dirty = true;
        return e;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCurrency(CurrencyChangeEvent e) {
        if (e.currency() != Currency.CREDITS || e.newBalance() <= e.oldBalance()) return;
        String r = e.reason() == null ? "" : e.reason();
        if (!r.startsWith("sell:") && !r.startsWith("income:")) return;
        rollWeek();
        entry(e.player()).earnedWeek += e.newBalance() - e.oldBalance();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onMine(MineBlocksBrokenEvent e) {
        if (e.player() == null || e.blockCount() <= 0) return;
        rollWeek();
        Entry en = entry(e.player().getUniqueId());
        en.minedWeek += e.blockCount();
        en.minedTotal += e.blockCount();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onFish(FishCaughtEvent e) {
        if (e.player() != null) snapshot(e.player());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) { snapshot(e.getPlayer()); }

    /** Copies what the services know about an online player into their entry. */
    private void snapshot(Player p) {
        Entry e = entry(p.getUniqueId());
        Services.find(ProgressionService.class).ifPresent(ps -> {
            int g = ps.grade(p.getUniqueId());
            if (g > 0) {
                e.grade = g;
                e.prestige = ps.prestige(p.getUniqueId());
            }
        });
        e.playMinutes = Math.max(e.playMinutes, playMinutes(p));
        Services.find(FishingService.class).ifPresent(fs -> e.catches = Math.max(e.catches, fs.totalCatches(p.getUniqueId())));
        Services.find(GangService.class).flatMap(gs -> gs.gangOf(p.getUniqueId())).ifPresent(this::snapshot);
    }

    /** Minutes online, all time, from the vanilla statistic (counted in ticks). */
    private static long playMinutes(OfflinePlayer p) {
        try {
            return Math.max(0, p.getStatistic(Statistic.PLAY_ONE_MINUTE)) / 1200L;
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /**
     * Once per server: reads playtime for every player who ever joined, so the board starts with everyone instead of
     * only people who log in after it was added.
     */
    void seedPlaytime() {
        if (playtimeSeeded) return;
        int n = 0;
        for (OfflinePlayer op : Bukkit.getOfflinePlayers()) {
            long m = playMinutes(op);
            if (m <= 0) continue;
            Entry e = players.computeIfAbsent(op.getUniqueId(), k -> new Entry());
            if (op.getName() != null) e.name = op.getName();
            if (e.seen == 0) e.seen = Math.max(op.getLastSeen(), op.getLastLogin());
            e.playMinutes = Math.max(e.playMinutes, m);
            n++;
        }
        playtimeSeeded = true;
        dirty = true;
        module.plugin().getLogger().info("[station] Read playtime for " + n + " players.");
    }

    /** Minutes online summed over every player on the playtime board, and how many players that is. */
    long[] totalPlaytime() {
        long sum = 0, count = 0;
        for (Entry e : players.values()) {
            if (e.playMinutes <= 0) continue;
            sum += e.playMinutes;
            count++;
        }
        return new long[]{sum, count};
    }

    private static String hours(long minutes) {
        return minutes < 60 ? minutes + "m" : Numbers.shortFormat(minutes / 60) + "h";
    }

    private void snapshot(GangService.GangInfo g) {
        Crew c = crews.computeIfAbsent(g.id(), k -> new Crew());
        c.name = g.name();
        c.tag = g.coloredTag();
        c.points = g.weeklyPoints();
        c.level = g.level();
        c.members = g.members().size();
        c.seen = System.currentTimeMillis();
        dirty = true;
    }

    // ------------------------------------------------------------------ weeks

    private ZoneId zone() {
        try {
            return ZoneId.of(cfg().getString("week-zone", "UTC"));
        } catch (RuntimeException e) {
            return ZoneId.of("UTC");
        }
    }

    private String weekKey() {
        return LocalDate.now(zone()).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString();
    }

    private Duration untilReset() {
        ZonedDateTime now = ZonedDateTime.now(zone());
        ZonedDateTime next = now.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).atStartOfDay(zone());
        return Duration.between(now, next);
    }

    /** On a new week: remember the top three of each weekly board, then zero the weekly scores. */
    private long nextWeekCheck;

    private void rollWeek() {
        long ms = System.currentTimeMillis();
        if (ms < nextWeekCheck && !week.isEmpty()) return;
        nextWeekCheck = ms + 30_000L;
        String now = weekKey();
        if (now.equals(week)) return;
        if (!week.isEmpty()) {
            lastWeek.clear();
            for (Def d : DEFS) {
                if (!d.weekly()) continue;
                List<String> top = new ArrayList<>();
                for (Row r : rows(d, 3)) if (r.score() > 0) top.add(r.name());
                lastWeek.put(d.id(), top);
            }
            for (Entry e : players.values()) { e.earnedWeek = 0; e.minedWeek = 0; }
            for (Crew c : crews.values()) c.points = 0;
            module.plugin().getLogger().info("[station] Leaderboards rolled over to the week of " + now + ".");
        }
        week = now;
        dirty = true;
    }

    // ------------------------------------------------------------------ ranking

    record Row(String key, String name, long score, String value) {}

    private static ToLongFunction<Entry> scorer(String id) {
        return switch (id) {
            case "earners" -> e -> e.earnedWeek;
            case "miners" -> e -> e.minedWeek;
            case "anglers" -> e -> e.catches;
            case "playtime" -> e -> e.playMinutes;
            // Prestige first, then grade: one sortable number
            default -> e -> e.prestige * 1000L + e.grade;
        };
    }

    /** The top rows of a board (limit <= 0 for all of them). */
    List<Row> rows(Def d, int limit) {
        List<Row> out = new ArrayList<>();
        if (d.id().equals("crews")) {
            crews.entrySet().stream()
                    .filter(en -> en.getValue().points > 0)
                    .sorted(Comparator.comparingLong((Map.Entry<String, Crew> en) -> en.getValue().points).reversed())
                    .limit(limit <= 0 ? Long.MAX_VALUE : limit)
                    .forEach(en -> out.add(new Row(en.getKey(), en.getValue().tag + " <white>" + en.getValue().name,
                            en.getValue().points, Numbers.shortFormat(en.getValue().points))));
            return out;
        }
        ToLongFunction<Entry> f = scorer(d.id());
        players.entrySet().stream()
                .filter(en -> f.applyAsLong(en.getValue()) > 0)
                .sorted(Comparator.comparingLong((Map.Entry<UUID, Entry> en) -> f.applyAsLong(en.getValue())).reversed()
                        .thenComparing(en -> en.getValue().name))
                .limit(limit <= 0 ? Long.MAX_VALUE : limit)
                .forEach(en -> {
                    Entry e = en.getValue();
                    String value = switch (d.id()) {
                        case "prestige" -> (e.prestige > 0 ? "P" + e.prestige + " · " : "") + "G" + e.grade;
                        case "playtime" -> hours(e.playMinutes);
                        default -> Numbers.shortFormat(f.applyAsLong(e));
                    };
                    out.add(new Row(en.getKey().toString(), e.name, f.applyAsLong(e), value));
                });
        return out;
    }

    /** 1-based rank of a player (or their crew) on a board, with the row, or null if not ranked. */
    private Map.Entry<Integer, Row> rankOf(Def d, Player p) {
        String key = p.getUniqueId().toString();
        if (d.id().equals("crews")) {
            key = Services.find(GangService.class).flatMap(gs -> gs.gangOf(p.getUniqueId())).map(GangService.GangInfo::id).orElse(null);
            if (key == null) return null;
        }
        List<Row> all = rows(d, 0);
        for (int i = 0; i < all.size(); i++) if (all.get(i).key().equals(key)) return Map.entry(i + 1, all.get(i));
        return null;
    }

    private static String medal(int rank) {
        return switch (rank) {
            case 1 -> "<#ffd24a>";
            case 2 -> "<#d6dde4>";
            case 3 -> "<#d08a4e>";
            default -> "<gray>";
        };
    }

    private static String shortDuration(Duration d) {
        long h = Math.max(0, d.toHours());
        return h >= 24 ? (h / 24) + "d " + (h % 24) + "h" : h + "h " + Math.max(0, d.toMinutesPart()) + "m";
    }

    /** The hologram text for a board. */
    String render(Def d) {
        int size = Math.max(3, Math.min(15, cfg().getInt("size", 10)));
        StringBuilder sb = new StringBuilder();
        sb.append("<").append(d.color()).append("><bold>").append(d.title()).append("</bold>\n");
        sb.append("<gray>").append(d.subtitle());
        if (d.weekly()) sb.append(" <dark_gray>· <gray>resets in ").append(shortDuration(untilReset()));
        sb.append("\n<dark_gray>━━━━━━━━━━━━━━━━━━━━\n");
        List<Row> rows = rows(d, size);
        for (int i = 0; i < size; i++) {
            if (i < rows.size()) {
                Row r = rows.get(i);
                sb.append(medal(i + 1)).append(i + 1).append(". <white>").append(r.name())
                        .append(" <dark_gray>· <").append(d.color()).append(">").append(r.value());
            } else {
                sb.append("<dark_gray>").append(i + 1).append(". ---");
            }
            sb.append('\n');
        }
        List<String> last = lastWeek.getOrDefault(d.id(), List.of());
        if (d.weekly() && !last.isEmpty()) {
            sb.append("<dark_gray>Last week: <gray>").append(String.join("<dark_gray>, <gray>", last)).append('\n');
        }
        if (d.id().equals("playtime")) sb.append(totalLine()).append('\n');
        sb.append("<dark_gray>Right-click the console · <gray>/top");
        return sb.toString();
    }

    /** "Station total: 1.2Kh across 34 players" for the playtime board. */
    private String totalLine() {
        long[] t = totalPlaytime();
        return "<gray>Station total: <#7fd65a>" + hours(t[0]) + " <gray>across <white>" + t[1] + " <gray>"
                + (t[1] == 1 ? "player" : "players");
    }

    // ------------------------------------------------------------------ holograms

    /** Called after every build/index: where each board floats. */
    void place(World world, List<HubLayout.Board> boards) {
        spots.clear();
        for (HubLayout.Board b : boards) spots.put(b.id(), new Location(world, b.x(), b.y(), b.z()));
        removeHolograms(world);
    }

    void removeHolograms(World world) {
        for (TextDisplay td : holograms.values()) if (td.isValid()) td.remove();
        holograms.clear();
        if (world == null) return;
        for (Entity e : new ArrayList<>(world.getEntitiesByClass(TextDisplay.class))) {
            if (e.getScoreboardTags().contains(TAG)) e.remove();
        }
    }

    /** Snapshots online players, rolls the week, and refreshes (or respawns) every hologram whose chunk is loaded. */
    void tick() {
        rollWeek();
        for (Player p : Bukkit.getOnlinePlayers()) snapshot(p);
        Services.find(GangService.class).ifPresent(gs -> {
            // Keep offline crews current too, and forget disbanded ones
            for (String id : new ArrayList<>(crews.keySet())) {
                var g = gs.gang(id);
                if (g.isPresent()) snapshot(g.get());
                else crews.remove(id);
            }
        });
        prune();
        if (!enabled() || module.building()) return;
        for (Def d : DEFS) {
            Location at = spots.get(d.id());
            if (at == null || at.getWorld() == null || !at.getWorld().isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) continue;
            String text = render(d);
            TextDisplay td = holograms.get(d.id());
            if (td == null || !td.isValid()) {
                td = at.getWorld().spawn(at, TextDisplay.class, t -> {
                    t.setBillboard(Display.Billboard.VERTICAL);
                    t.setShadowed(true);
                    t.setLineWidth(260);
                    t.setBackgroundColor(Color.fromARGB(170, 8, 22, 26));
                    t.setBrightness(new Display.Brightness(15, 15));
                    t.setPersistent(false);
                    t.addScoreboardTag(TAG);
                    float s = (float) cfg().getDouble("scale", 0.85);
                    t.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(s, s, s), new AxisAngle4f()));
                });
                holograms.put(d.id(), td);
            }
            td.text(Text.mm(text));
        }
    }

    /** Drops players not seen for a long time who never scored, so the file doesn't grow forever. */
    private void prune() {
        long cutoff = System.currentTimeMillis() - cfg().getLong("forget-after-days", 60) * DAY_MS;
        players.entrySet().removeIf(en -> en.getValue().seen < cutoff && en.getValue().earnedWeek == 0
                && en.getValue().minedWeek == 0 && en.getValue().prestige == 0 && en.getValue().grade <= 1
                && en.getValue().playMinutes < 60);
    }

    // ------------------------------------------------------------------ menu

    private static final class Holder implements InventoryHolder {
        Inventory inventory;
        @Override public @NotNull Inventory getInventory() { return inventory; }
    }

    void open(Player p) {
        snapshot(p);
        rollWeek();
        Holder h = new Holder();
        Inventory inv = Bukkit.createInventory(h, 27, Text.mm("<dark_gray>Station Leaderboards"));
        h.inventory = inv;
        int[] slots = {10, 11, 12, 14, 15, 16};
        for (int i = 0; i < DEFS.size() && i < slots.length; i++) {
            Def d = DEFS.get(i);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + d.subtitle());
            if (d.weekly()) lore.add("<dark_gray>Resets in " + shortDuration(untilReset()));
            lore.add("");
            List<Row> rows = rows(d, 10);
            if (rows.isEmpty()) lore.add("<dark_gray>Nobody on the board yet.");
            for (int r = 0; r < rows.size(); r++) {
                lore.add(medal(r + 1) + (r + 1) + ". <white>" + rows.get(r).name() + " <dark_gray>· <" + d.color() + ">" + rows.get(r).value());
            }
            lore.add("");
            var mine = rankOf(d, p);
            lore.add(mine == null ? "<gray>You're not on this board yet."
                    : "<gray>You: <white>#" + mine.getKey() + " <dark_gray>· <" + d.color() + ">" + mine.getValue().value()
                    + (d.unit().isEmpty() ? "" : " <gray>" + d.unit()));
            List<String> last = lastWeek.getOrDefault(d.id(), List.of());
            if (d.weekly() && !last.isEmpty()) lore.add("<dark_gray>Last week: <gray>" + String.join(", ", last));
            if (d.id().equals("playtime")) lore.add(totalLine());
            inv.setItem(slots[i], icon(d.icon(), "<" + d.color() + "><bold>" + d.title(), lore));
        }
        p.openInventory(inv);
    }

    private static ItemStack icon(Material m, String name, List<String> lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Text.item(name));
        meta.lore(Text.lore(lore));
        meta.addItemFlags(ItemFlag.values());
        it.setItemMeta(meta);
        return it;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (e.getInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }

    // ------------------------------------------------------------------ storage

    private void load() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        week = y.getString("week", "");
        playtimeSeeded = y.getBoolean("playtime-seeded", false);
        ConfigurationSection ps = y.getConfigurationSection("players");
        if (ps != null) for (String k : ps.getKeys(false)) {
            ConfigurationSection s = ps.getConfigurationSection(k);
            if (s == null) continue;
            try {
                Entry e = new Entry();
                e.name = s.getString("name", "?");
                e.prestige = s.getInt("prestige");
                e.grade = s.getInt("grade", 1);
                e.earnedWeek = s.getLong("earned-week");
                e.minedWeek = s.getLong("mined-week");
                e.minedTotal = s.getLong("mined-total");
                e.catches = s.getLong("catches");
                e.playMinutes = s.getLong("play-minutes");
                e.seen = s.getLong("seen");
                players.put(UUID.fromString(k), e);
            } catch (IllegalArgumentException ignored) {
                // Not a UUID: skip it.
            }
        }
        ConfigurationSection cs = y.getConfigurationSection("crews");
        if (cs != null) for (String k : cs.getKeys(false)) {
            ConfigurationSection s = cs.getConfigurationSection(k);
            if (s == null) continue;
            Crew c = new Crew();
            c.name = s.getString("name", "?");
            c.tag = s.getString("tag", "");
            c.points = s.getLong("points");
            c.level = s.getInt("level");
            c.members = s.getInt("members");
            c.seen = s.getLong("seen");
            crews.put(k, c);
        }
        ConfigurationSection lw = y.getConfigurationSection("last-week");
        if (lw != null) for (String k : lw.getKeys(false)) lastWeek.put(k, lw.getStringList(k));
    }

    void save() {
        if (!dirty) return;
        YamlConfiguration y = new YamlConfiguration();
        y.set("week", week);
        y.set("playtime-seeded", playtimeSeeded);
        for (var en : players.entrySet()) {
            String b = "players." + en.getKey() + ".";
            Entry e = en.getValue();
            y.set(b + "name", e.name);
            y.set(b + "prestige", e.prestige);
            y.set(b + "grade", e.grade);
            y.set(b + "earned-week", e.earnedWeek);
            y.set(b + "mined-week", e.minedWeek);
            y.set(b + "mined-total", e.minedTotal);
            y.set(b + "catches", e.catches);
            y.set(b + "play-minutes", e.playMinutes);
            y.set(b + "seen", e.seen);
        }
        for (var en : crews.entrySet()) {
            String b = "crews." + en.getKey() + ".";
            Crew c = en.getValue();
            y.set(b + "name", c.name);
            y.set(b + "tag", c.tag);
            y.set(b + "points", c.points);
            y.set(b + "level", c.level);
            y.set(b + "members", c.members);
            y.set(b + "seen", c.seen);
        }
        for (var en : lastWeek.entrySet()) y.set("last-week." + en.getKey(), en.getValue());
        try {
            y.save(file);
            dirty = false;
        } catch (IOException e) {
            module.plugin().getLogger().log(Level.WARNING, "[station] could not save " + file.getName(), e);
        }
    }

    /** Admin: zero this week's scores on the weekly boards (earners, miners). */
    void resetWeek() {
        for (Entry e : players.values()) { e.earnedWeek = 0; e.minedWeek = 0; }
        dirty = true;
    }

    static Def def(String id) {
        for (Def d : DEFS) if (d.id().equals(id.toLowerCase(Locale.ROOT))) return d;
        return null;
    }
}
