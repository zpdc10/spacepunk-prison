package dev.spacepunk.prison.votes;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.api.Boosts;
import dev.spacepunk.prison.api.CosmeticsService;
import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.HudService;
import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.ProfileService;
import dev.spacepunk.prison.api.ProgressionService;
import dev.spacepunk.prison.api.ScrapService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.TokenDrops;
import dev.spacepunk.prison.data.PlayerProfile;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Vote rewards: per-vote pay, daily streaks, milestones, offline votes and the server-wide Uplink Surge. */
final class VotesManager {
    static final String DATA_KEY = "votes";
    static final String BOOST_SOURCE = "vote";
    private static final Gson GSON = new Gson();

    /** Per-player state, saved in PlayerProfile.moduleData("votes"). */
    static final class Data {
        long total;
        int streak;
        int bestStreak;
        /** Epoch day (config time zone) of the last rewarded vote, -1 if never. */
        long lastDay = -1;
        int today;
        /** Service name -> last vote time (epoch millis), for the same-site gap. */
        Map<String, Long> lastBySite = new LinkedHashMap<>();
        /** Total milestones already paid. */
        List<Integer> totalPaid = new ArrayList<>();

        void normalize() {
            if (lastBySite == null) lastBySite = new LinkedHashMap<>();
            if (totalPaid == null) totalPaid = new ArrayList<>();
        }
    }

    private final SpacepunkPrison plugin;
    private final VotesStore store;
    private VotesConfig cfg;
    private final Map<UUID, Data> data = new HashMap<>();
    private BossBar bar;

    VotesManager(SpacepunkPrison plugin, VotesStore store, VotesConfig cfg) {
        this.plugin = plugin;
        this.store = store;
        config(cfg);
    }

    VotesConfig cfg() { return cfg; }

    VotesStore store() { return store; }

    void config(VotesConfig c) {
        this.cfg = c;
        Services.find(CosmeticsService.class).ifPresent(cs -> {
            for (VotesConfig.Title t : c.titles.values()) {
                cs.define(new CosmeticsService.Definition(t.id(), CosmeticsService.Kind.TITLE, t.name(), t.tag(),
                        t.rarity(), "Vote rewards (/vote)"));
            }
        });
    }

    long today() { return LocalDate.now(cfg.zone).toEpochDay(); }

    private long dayOf(long millis) { return LocalDate.ofInstant(Instant.ofEpochMilli(millis), cfg.zone).toEpochDay(); }

    Data data(UUID id) { return data.get(id); }

    /** Streak as shown to players: 0 once a whole day has passed without a vote. */
    int liveStreak(Data d) { return d.lastDay >= today() - 1 ? d.streak : 0; }

    // ---------------------------------------------------------------- loading

    void load(Player p, PlayerProfile profile) {
        Data d = null;
        String json = profile.moduleData(DATA_KEY);
        if (json != null && !json.isBlank()) {
            try {
                d = GSON.fromJson(json, Data.class);
            } catch (JsonSyntaxException e) {
                profile.moduleData(DATA_KEY + "_corrupt", json);
                plugin.getLogger().warning("Bad vote data for " + p.getName() + ", starting fresh");
            }
        }
        if (d == null) d = new Data();
        d.normalize();
        data.put(p.getUniqueId(), d);
        // Let every other module load this player first (grade for Token scaling, cosmetics for titles).
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline() && data.containsKey(p.getUniqueId())) deliverPending(p);
        }, 40L);
        if (bar != null) p.showBossBar(bar);
        if (cfg.joinReminderSeconds > 0) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Data dd = data.get(p.getUniqueId());
                if (p.isOnline() && dd != null && dd.lastDay != today() && !cfg.sites.isEmpty()) remind(p, dd);
            }, 20L * cfg.joinReminderSeconds);
        }
    }

    void unload(UUID id) { data.remove(id); }

    private void save(UUID id) {
        Data d = data.get(id);
        if (d == null) return;
        Services.find(ProfileService.class).flatMap(ps -> ps.get(id)).ifPresent(prof -> {
            prof.deferModule(DATA_KEY, () -> GSON.toJson(d));
            Services.get(ProfileService.class).markDirty(id);
        });
    }

    private void deliverPending(Player p) {
        List<VotesStore.Pending> list = store.state().pending.remove(p.getUniqueId().toString());
        if (list == null || list.isEmpty()) return;
        store.markDirty();
        long cutoff = System.currentTimeMillis() - cfg.pendingDays * 86_400_000L;
        int paid = 0;
        for (VotesStore.Pending v : list) {
            if (v.at < cutoff) continue;
            if (reward(p, v.service, v.at, false, true)) paid++;
        }
        if (paid > 0) {
            Text.send(p, "<#7fd1c7>Signal Relay: <white>" + paid + "</white> vote" + (paid == 1 ? "" : "s")
                    + " came in while you were away. Rewards paid.");
        }
    }

    // ---------------------------------------------------------------- votes

    /** A vote from a listing site (main thread). */
    void onVote(String username, String service) {
        Player online = Bukkit.getPlayerExact(username);
        if (online != null && data.containsKey(online.getUniqueId())) {
            reward(online, service, System.currentTimeMillis(), false, false);
            return;
        }
        UUID id = online != null ? online.getUniqueId() : null;
        if (id == null) {
            OfflinePlayer off = Bukkit.getOfflinePlayerIfCached(username);
            if (off == null || !off.hasPlayedBefore()) {
                plugin.getLogger().info("Vote from " + service + " for unknown player " + username + " ignored");
                return;
            }
            id = off.getUniqueId();
        }
        List<VotesStore.Pending> list = store.pendingFor(id.toString());
        list.add(new VotesStore.Pending(service, System.currentTimeMillis()));
        while (list.size() > 64) list.removeFirst();
        store.markDirty();
        plugin.getLogger().info("Vote from " + service + " for " + username + " saved until they join");
    }

    /**
     * Pays one vote. Returns false when the vote is refused (same site too soon, or the daily cap). test skips the
     * same-site gap. quiet skips the per-vote chat line (offline votes are summed up instead).
     */
    boolean reward(Player p, String service, long at, boolean test, boolean quiet) {
        UUID id = p.getUniqueId();
        Data d = data.get(id);
        if (d == null) return false;
        Long last = d.lastBySite.get(service);
        if (!test && last != null && at - last < (long) (cfg.minHoursSameSite * 3_600_000L)) {
            plugin.getLogger().info("Vote from " + service + " for " + p.getName() + " ignored (same site too soon)");
            return false;
        }
        long day = dayOf(at);
        if (day == d.lastDay && d.today >= cfg.maxPerDay) {
            Text.send(p, "<gray>Vote from " + service + " logged. You hit today's limit of " + cfg.maxPerDay
                    + " rewarded votes.");
            return false;
        }
        d.lastBySite.put(service, at);

        boolean newStreakDay = false;
        if (day == d.lastDay) {
            d.today++;
        } else if (day > d.lastDay) {
            d.streak = d.lastDay == day - 1 ? d.streak + 1 : 1;
            d.bestStreak = Math.max(d.bestStreak, d.streak);
            d.today = 1;
            d.lastDay = day;
            newStreakDay = true;
        } else {
            d.today++; // an older offline vote: counts, leaves the streak alone
        }
        d.total++;

        // ---- per-vote pay
        long credits = credits(id);
        long tokens = Math.max(0, Math.round(TokenDrops.roll(id, cfg.tokensMin, cfg.tokensMax)
                * cfg.streakMultiplier(d.streak)));
        EconomyService eco = Services.find(EconomyService.class).orElse(null);
        if (eco != null) {
            if (credits > 0) eco.give(id, Currency.CREDITS, credits, "income:vote");
            if (tokens > 0) eco.give(id, Currency.TOKENS, tokens, "income:vote");
        }
        int scrap = rollScrap(p, cfg.scrapRolls);
        if (!quiet) {
            StringBuilder sb = new StringBuilder("<#7fd1c7>Signal received from <white>").append(service)
                    .append("</white>. <gold>+").append(Numbers.shortFormat(credits)).append(" Credits</gold> <aqua>+")
                    .append(Numbers.shortFormat(tokens)).append(" Tokens</aqua>");
            if (scrap > 0) sb.append(" <gray>+").append(scrap).append(" scrap");
            Text.send(p, sb.toString());
            flash(p, "<#7fd1c7>✉ Vote received  <gold>+" + Numbers.shortFormat(credits) + "</gold>  <aqua>+"
                    + Numbers.shortFormat(tokens) + " ✦");
            p.playSound(p.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.6f, 1.6f);
        }

        // ---- milestones
        if (newStreakDay) {
            VotesConfig.Milestone m = cfg.streakMilestones.get(d.streak);
            if (m != null) payMilestone(p, m, "<#9fe0ff>Vote streak: day " + d.streak);
        }
        VotesConfig.Milestone tm = cfg.totalMilestones.get((int) Math.min(Integer.MAX_VALUE, d.total));
        if (tm != null && !d.totalPaid.contains(tm.at())) {
            d.totalPaid.add(tm.at());
            payMilestone(p, tm, "<#9fe0ff>" + tm.at() + " votes cast");
        }
        save(id);
        Objectives.report(p, ObjectiveTypes.VOTE, 1, "site:" + service.toLowerCase(java.util.Locale.ROOT));
        if (!test) chargeUplink(p.getName());
        return true;
    }

    private long credits(UUID id) {
        ProgressionService prog = Services.find(ProgressionService.class).orElse(null);
        if (prog == null) return cfg.creditsMin;
        long next = prog.nextGradeCost(id);
        if (next < 0) return cfg.maxGradeCredits;
        return Math.max(cfg.creditsMin, Math.round(next * cfg.creditsPercent / 100.0));
    }

    private int rollScrap(Player p, int rolls) {
        if (rolls <= 0) return 0;
        return Services.find(ScrapService.class).map(s -> s.roll(p, cfg.scrapSource, rolls, 1.0)).orElse(0);
    }

    private void payMilestone(Player p, VotesConfig.Milestone m, String label) {
        UUID id = p.getUniqueId();
        long tokens = m.tokensMax() <= 0 ? 0 : TokenDrops.roll(id, m.tokensMin(), m.tokensMax());
        if (tokens > 0) Services.find(EconomyService.class).ifPresent(e -> e.give(id, Currency.TOKENS, tokens, "income:vote"));
        int scrap = rollScrap(p, m.scrapRolls());
        StringBuilder sb = new StringBuilder(label).append(" bonus:");
        if (tokens > 0) sb.append(" <aqua>+").append(Numbers.shortFormat(tokens)).append(" Tokens</aqua>");
        if (scrap > 0) sb.append(" <gray>+").append(scrap).append(" scrap");
        Text.send(p, sb.toString());
        if (m.title() != null) {
            Services.find(CosmeticsService.class).ifPresent(cs -> cs.grant(id, m.title(), label.replaceAll("<[^>]+>", "")));
        }
        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.6f, 1.2f);
    }

    private void flash(Player p, String mm) {
        HudService hud = Services.find(HudService.class).orElse(null);
        if (hud != null) hud.flash(p, mm);
        else p.sendActionBar(Text.mm(mm));
    }

    // ---------------------------------------------------------------- reminders

    void remind(Player p, Data d) {
        int streak = liveStreak(d);
        String s = streak > 0 ? "Vote today to keep your <white>" + streak + "-day</white> streak."
                : "Vote for the station to earn Credits, Tokens and scrap.";
        Text.send(p, "<#7fd1c7>Signal Relay: <gray>" + s + " <click:run_command:'/vote'><hover:show_text:'Open the vote list'>"
                + "<#7fd1c7><u>/vote</u></hover></click>");
    }

    // ---------------------------------------------------------------- Uplink Surge

    private void chargeUplink(String voter) {
        VotesStore.State s = store.state();
        s.votesRewarded++;
        store.markDirty();
        if (cfg.uplinkVotes <= 0) return;
        s.uplinkCharge++;
        if (s.uplinkCharge >= cfg.uplinkVotes) {
            s.uplinkCharge = 0;
            startUplink(voter);
        } else {
            int left = cfg.uplinkVotes - s.uplinkCharge;
            if (left == 10 || left == 5 || left == 1) {
                Bukkit.broadcast(Text.mm(Text.PREFIX + "<#7fd1c7>Uplink charge: <white>" + left
                        + "</white> more vote" + (left == 1 ? "" : "s") + " until an Uplink Surge. <gray>/vote"));
            }
        }
    }

    void startUplink(String trigger) {
        VotesStore.State s = store.state();
        long now = System.currentTimeMillis();
        s.uplinkEndsAt = Math.max(now, s.uplinkEndsAt) + cfg.uplinkMinutes * 60_000L;
        s.uplinksRun++;
        store.markDirty();
        Boosts.set(BOOST_SOURCE, cfg.uplinkBoosts);
        Bukkit.broadcast(Text.mm(Text.PREFIX + "<#ffd27f><b>UPLINK SURGE</b></#ffd27f> <gray>"
                + (trigger == null ? "" : "(" + trigger + " cast the last vote) ") + "for " + cfg.uplinkMinutes
                + " minutes: " + boostText()));
        for (Player p : Bukkit.getOnlinePlayers()) p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.7f, 1.4f);
        tickUplink();
    }

    /** Restores a surge that was running before a restart. */
    void resumeUplink() {
        if (store.state().uplinkEndsAt > System.currentTimeMillis()) Boosts.set(BOOST_SOURCE, cfg.uplinkBoosts);
        tickUplink();
    }

    String boostText() {
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, Double> e : cfg.uplinkBoosts.entrySet()) {
            parts.add("<white>x" + trim(e.getValue()) + "</white> " + e.getKey().replace('-', ' '));
        }
        return String.join(", ", parts);
    }

    private static String trim(double v) {
        return v == Math.floor(v) ? String.valueOf((long) v) : String.valueOf(Math.round(v * 100) / 100.0);
    }

    /** Called every second: updates the boss bar and ends the surge on time. */
    void tickUplink() {
        long left = store.state().uplinkEndsAt - System.currentTimeMillis();
        if (left <= 0) {
            if (store.state().uplinkEndsAt != 0) {
                store.state().uplinkEndsAt = 0;
                store.markDirty();
                Boosts.clear(BOOST_SOURCE);
                Bukkit.broadcast(Text.mm(Text.PREFIX + "<gray>The Uplink Surge has ended."));
            }
            hideBar();
            return;
        }
        if (!cfg.uplinkBossBar) { hideBar(); return; }
        long total = cfg.uplinkMinutes * 60_000L;
        float progress = (float) Math.max(0, Math.min(1, left / (double) total));
        long sec = left / 1000;
        var title = Text.mm("<#ffd27f>Uplink Surge</#ffd27f> <gray>" + boostText() + " <dark_gray>|</dark_gray> <white>"
                + (sec / 60) + ":" + String.format("%02d", sec % 60));
        if (bar == null) {
            bar = BossBar.bossBar(title, progress, BossBar.Color.BLUE, BossBar.Overlay.PROGRESS);
            for (Player p : Bukkit.getOnlinePlayers()) p.showBossBar(bar);
        } else {
            bar.name(title);
            bar.progress(progress);
        }
    }

    private void hideBar() {
        if (bar == null) return;
        for (Player p : Bukkit.getOnlinePlayers()) p.hideBossBar(bar);
        bar = null;
    }

    void shutdown() {
        hideBar();
        Boosts.clear(BOOST_SOURCE);
    }

    /** Drops offline votes older than pending-days. */
    void expirePending() {
        long cutoff = System.currentTimeMillis() - cfg.pendingDays * 86_400_000L;
        boolean changed = false;
        Iterator<Map.Entry<String, List<VotesStore.Pending>>> it = store.state().pending.entrySet().iterator();
        while (it.hasNext()) {
            List<VotesStore.Pending> l = it.next().getValue();
            changed |= l.removeIf(v -> v.at < cutoff);
            if (l.isEmpty()) { it.remove(); changed = true; }
        }
        if (changed) store.markDirty();
    }
}
