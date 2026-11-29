package dev.spacepunk.prison.events;

import dev.spacepunk.prison.api.Boosts;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** events.yml: Station Broadcasts, the Station Fund and the Station Overseer election. */
final class EventsConfig {
    /** A Station Broadcast type: a timed, server-wide boost. */
    record EventType(String id, String name, String description, int minutes, double weight, Material icon,
                     Map<String, Double> boosts) {}

    record Perk(String name, String description, Map<String, Double> boosts) {}

    record Candidate(String id, String name, String title, String lore, Material icon, List<Perk> perks) {
        /** Every perk's boosts merged (multipliers multiply, additive stats add). */
        Map<String, Double> boosts() {
            Map<String, Double> out = new LinkedHashMap<>();
            for (Perk p : perks) {
                for (Map.Entry<String, Double> e : p.boosts().entrySet()) {
                    if (Boosts.additive(e.getKey())) out.merge(e.getKey(), e.getValue(), Double::sum);
                    else out.merge(e.getKey(), e.getValue(), (a, b) -> a * b);
                }
            }
            return out;
        }
    }

    // ---- broadcasts ----
    boolean broadcastsEnabled;
    int intervalMin, intervalMax;
    int warningMinutes;
    int minPlayers;
    boolean bossBar;
    boolean sidebar;
    boolean titles;
    final Map<String, EventType> types = new LinkedHashMap<>();

    // ---- fund ----
    boolean fundEnabled;
    long fundGoal;
    List<Long> fundAmounts = new ArrayList<>();
    List<String> fundEvents = new ArrayList<>();

    // ---- overseer ----
    boolean overseerEnabled;
    double termDays;
    double firstElectionDays;
    int ballotSize;
    boolean incumbentCanRun;
    int voteMinGrade;
    long voteRewardTokens;
    final Map<String, Candidate> candidates = new LinkedHashMap<>();

    boolean useItemModels;

    static EventsConfig load(YamlConfiguration y) {
        EventsConfig c = new EventsConfig();
        c.useItemModels = y.getBoolean("use-item-models", true);

        c.broadcastsEnabled = y.getBoolean("broadcasts.enabled", true);
        List<Integer> iv = y.getIntegerList("broadcasts.interval-minutes");
        c.intervalMin = Math.max(5, iv.isEmpty() ? 100 : iv.get(0));
        c.intervalMax = Math.max(c.intervalMin, iv.size() < 2 ? c.intervalMin + 60 : iv.get(1));
        c.warningMinutes = Math.max(0, y.getInt("broadcasts.warning-minutes", 5));
        c.minPlayers = Math.max(0, y.getInt("broadcasts.min-players", 1));
        c.bossBar = y.getBoolean("broadcasts.boss-bar", true);
        c.sidebar = y.getBoolean("broadcasts.sidebar", true);
        c.titles = y.getBoolean("broadcasts.titles", true);
        ConfigurationSection ts = y.getConfigurationSection("broadcasts.types");
        if (ts != null) {
            for (String id : ts.getKeys(false)) {
                ConfigurationSection t = ts.getConfigurationSection(id);
                if (t == null) continue;
                Map<String, Double> boosts = boosts(t.getConfigurationSection("boosts"));
                if (boosts.isEmpty()) continue;
                c.types.put(id, new EventType(id, t.getString("name", id), t.getString("description", ""),
                        Math.max(1, t.getInt("minutes", 20)), Math.max(0, t.getDouble("weight", 1)),
                        material(t.getString("icon"), Material.BEACON), boosts));
            }
        }

        c.fundEnabled = y.getBoolean("fund.enabled", true);
        c.fundGoal = Math.max(1, y.getLong("fund.goal", 10000));
        for (Object o : y.getList("fund.amounts", List.of(100, 1000, 5000))) {
            try {
                c.fundAmounts.add(Math.max(1, Long.parseLong(String.valueOf(o))));
            } catch (NumberFormatException ignored) { }
        }
        if (c.fundAmounts.isEmpty()) c.fundAmounts.add(100L);
        for (String s : y.getStringList("fund.events")) if (c.types.containsKey(s)) c.fundEvents.add(s);

        c.overseerEnabled = y.getBoolean("overseer.enabled", true);
        c.termDays = Math.max(0.01, y.getDouble("overseer.term-days", 5));
        c.firstElectionDays = Math.max(0.01, y.getDouble("overseer.first-election-days", 2));
        c.ballotSize = Math.max(2, y.getInt("overseer.ballot-size", 4));
        c.incumbentCanRun = y.getBoolean("overseer.incumbent-can-run", false);
        c.voteMinGrade = Math.max(1, y.getInt("overseer.vote-min-grade", 2));
        c.voteRewardTokens = Math.max(0, y.getLong("overseer.vote-reward-tokens", 25));
        ConfigurationSection cs = y.getConfigurationSection("overseer.candidates");
        if (cs != null) {
            for (String id : cs.getKeys(false)) {
                ConfigurationSection s = cs.getConfigurationSection(id);
                if (s == null) continue;
                List<Perk> perks = new ArrayList<>();
                ConfigurationSection ps = s.getConfigurationSection("perks");
                if (ps != null) {
                    for (String pk : ps.getKeys(false)) {
                        ConfigurationSection p = ps.getConfigurationSection(pk);
                        if (p == null) continue;
                        perks.add(new Perk(p.getString("name", pk), p.getString("description", ""),
                                boosts(p.getConfigurationSection("boosts"))));
                    }
                }
                c.candidates.put(id, new Candidate(id, s.getString("name", id), s.getString("title", ""),
                        s.getString("lore", ""), material(s.getString("icon"), Material.PLAYER_HEAD), perks));
            }
        }
        return c;
    }

    private static Map<String, Double> boosts(ConfigurationSection s) {
        Map<String, Double> out = new LinkedHashMap<>();
        if (s == null) return out;
        // Deep keys: "fishing.bite-speed" loads as a nested section (YAML paths split on dots).
        for (String k : s.getKeys(true)) {
            if (s.isConfigurationSection(k)) continue;
            out.put(k.toLowerCase(Locale.ROOT), s.getDouble(k));
        }
        return out;
    }

    private static Material material(String name, Material def) {
        if (name == null) return def;
        Material m = Material.matchMaterial(name);
        return m == null || !m.isItem() ? def : m;
    }

    int ballotTarget() { return Math.min(ballotSize, candidates.size()); }

    // ---- boost text ----

    private static final Map<String, String> NAMES = Map.ofEntries(
            Map.entry(Boosts.ORE_YIELD, "ore from mining"),
            Map.entry(Boosts.SELL, "ore and goods sell prices"),
            Map.entry(Boosts.TOKENS, "Token finds"),
            Map.entry(Boosts.RARE_DROPS, "rare drop odds"),
            Map.entry(Boosts.SCRAP, "scrap part odds"),
            Map.entry(Boosts.WORKSHOP_SPEED, "workshop processing speed"),
            Map.entry(Boosts.EXCHANGE_TAX, "Commodity Exchange tax"),
            Map.entry(Boosts.EVENT_FREQUENCY, "Station Broadcast frequency"),
            Map.entry(Boosts.EVENT_DURATION, "Station Broadcast length"));

    /** One boost as a short MiniMessage line, e.g. "x2 ore from mining" or "+30% bite speed (fishing)". */
    static String describe(String stat, double value) {
        if (Boosts.additive(stat)) {
            String name = stat.substring(Boosts.FISHING_PREFIX.length()).replace('-', ' ');
            return "<green>" + signedPct(value) + "</green> <gray>" + name + " (fishing)";
        }
        String name = NAMES.getOrDefault(stat, stat.replace('-', ' '));
        boolean good = stat.equals(Boosts.EXCHANGE_TAX) ? value < 1 : value > 1;
        String color = good ? "<green>" : "<red>";
        String amount = value >= 2 && Math.abs(value - Math.rint(value)) < 1e-9
                ? "x" + (long) Math.rint(value)
                : signedPct(value - 1);
        return color + amount + "</" + color.substring(1) + " <gray>" + name;
    }

    static List<String> describe(Map<String, Double> boosts) {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, Double> e : boosts.entrySet()) out.add(describe(e.getKey(), e.getValue()));
        return out;
    }

    private static String signedPct(double v) {
        long pct = Math.round(v * 100);
        return (pct >= 0 ? "+" : "") + pct + "%";
    }
}
