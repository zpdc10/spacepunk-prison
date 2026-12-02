package dev.spacepunk.prison.votes;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Logger;

/** votes.yml, parsed once per load/reload. */
final class VotesConfig {
    record Site(String name, String url, String service) {}

    record Title(String id, String name, String tag, String rarity) {}

    record Milestone(int at, long tokensMin, long tokensMax, int scrapRolls, String title) {}

    final ZoneId zone;
    final List<Site> sites = new ArrayList<>();
    final int joinReminderSeconds;
    final double minHoursSameSite;
    final int maxPerDay;
    final int pendingDays;

    final double creditsPercent;
    final long creditsMin;
    final long maxGradeCredits;
    final long tokensMin;
    final long tokensMax;
    final String scrapSource;
    final int scrapRolls;

    final double streakBonusPerDay;
    final double streakBonusCap;

    final Map<String, Title> titles = new LinkedHashMap<>();
    final TreeMap<Integer, Milestone> streakMilestones = new TreeMap<>();
    final TreeMap<Integer, Milestone> totalMilestones = new TreeMap<>();

    final int uplinkVotes;
    final int uplinkMinutes;
    final Map<String, Double> uplinkBoosts = new LinkedHashMap<>();
    final boolean uplinkBossBar;

    VotesConfig(YamlConfiguration y, Logger log) {
        ZoneId z;
        try {
            z = ZoneId.of(y.getString("timezone", "America/New_York"));
        } catch (Exception e) {
            log.warning("votes.yml: unknown timezone, using UTC");
            z = ZoneId.of("UTC");
        }
        zone = z;
        for (Map<?, ?> m : y.getMapList("sites")) {
            Object name = m.get("name"), url = m.get("url"), service = m.get("service");
            if (name == null || url == null) continue;
            sites.add(new Site(name.toString(), url.toString(), service == null ? name.toString() : service.toString()));
        }
        joinReminderSeconds = Math.max(0, y.getInt("join-reminder-seconds", 8));
        minHoursSameSite = Math.max(0, y.getDouble("min-hours-between-same-site", 6));
        maxPerDay = Math.max(1, y.getInt("max-rewarded-per-day", 8));
        pendingDays = Math.max(1, y.getInt("pending-days", 14));

        creditsPercent = Math.max(0, y.getDouble("reward.credits-percent", 4.0));
        creditsMin = Math.max(0, y.getLong("reward.credits-min", 150));
        maxGradeCredits = Math.max(0, y.getLong("reward.max-grade-credits", 250000));
        tokensMin = Math.max(0, y.getLong("reward.tokens-min", 8));
        tokensMax = Math.max(tokensMin, y.getLong("reward.tokens-max", 14));
        scrapSource = y.getString("reward.scrap-source", "contract");
        scrapRolls = Math.max(0, y.getInt("reward.scrap-rolls", 1));

        streakBonusPerDay = Math.max(0, y.getDouble("streak.token-bonus-per-day", 0.05));
        streakBonusCap = Math.max(0, y.getDouble("streak.token-bonus-cap", 0.5));

        ConfigurationSection ts = y.getConfigurationSection("titles");
        if (ts != null) {
            for (String id : ts.getKeys(false)) {
                ConfigurationSection t = ts.getConfigurationSection(id);
                if (t == null) continue;
                titles.put(id, new Title(id, t.getString("name", id), t.getString("tag", "[" + id + "]"),
                        t.getString("rarity", "rare")));
            }
        }
        readMilestones(y.getConfigurationSection("milestones.streak"), streakMilestones, log);
        readMilestones(y.getConfigurationSection("milestones.total"), totalMilestones, log);

        uplinkVotes = Math.max(0, y.getInt("uplink.votes", 40));
        uplinkMinutes = Math.max(1, y.getInt("uplink.minutes", 20));
        ConfigurationSection b = y.getConfigurationSection("uplink.boosts");
        if (b != null) for (String k : b.getKeys(false)) uplinkBoosts.put(k, b.getDouble(k));
        uplinkBossBar = y.getBoolean("uplink.boss-bar", true);
    }

    private void readMilestones(ConfigurationSection s, TreeMap<Integer, Milestone> out, Logger log) {
        if (s == null) return;
        for (String k : s.getKeys(false)) {
            int at;
            try {
                at = Integer.parseInt(k.trim());
            } catch (NumberFormatException e) {
                log.warning("votes.yml: milestone key is not a number: " + k);
                continue;
            }
            ConfigurationSection m = s.getConfigurationSection(k);
            if (m == null || at <= 0) continue;
            long min = Math.max(0, m.getLong("tokens-min", 0));
            long max = Math.max(min, m.getLong("tokens-max", min));
            out.put(at, new Milestone(at, min, max, Math.max(0, m.getInt("scrap-rolls", 0)), m.getString("title")));
        }
    }

    /** Streak Token multiplier for a streak of this many days (day 1 = 1.0). */
    double streakMultiplier(int streak) {
        return 1.0 + Math.min(streakBonusCap, Math.max(0, streak - 1) * streakBonusPerDay);
    }
}
