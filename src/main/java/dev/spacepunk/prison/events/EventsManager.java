package dev.spacepunk.prison.events;

import dev.spacepunk.prison.api.Boosts;
import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.HudService;
import dev.spacepunk.prison.api.ProgressionService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.events.EventsConfig.Candidate;
import dev.spacepunk.prison.events.EventsConfig.EventType;
import dev.spacepunk.prison.events.EventsStore.State;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Station Broadcasts (timed server-wide boosts), the Station Fund that players fill with Tokens to call one, and
 * the Station Overseer election. Boosts go to {@link Boosts} under the sources "event" and "overseer".
 */
final class EventsManager {
    static final String SRC_EVENT = "event", SRC_OVERSEER = "overseer";
    private static final long MINUTE = 60_000L, DAY = 86_400_000L;

    private final EventsStore store;
    private EventsConfig cfg;
    private BossBar bar;
    private String barFor;

    EventsManager(EventsStore store, EventsConfig cfg) {
        this.store = store;
        this.cfg = cfg;
    }

    EventsConfig cfg() { return cfg; }

    State state() { return store.state(); }

    void config(EventsConfig c) {
        this.cfg = c;
        State s = state();
        if (s.active != null && !c.types.containsKey(s.active)) endEvent(false);
        if (s.nextType != null && !c.types.containsKey(s.nextType)) s.nextType = pickType(null);
        s.queue.removeIf(id -> !c.types.containsKey(id));
        s.ballot.removeIf(id -> !c.candidates.containsKey(id));
        if (s.overseer != null && !c.candidates.containsKey(s.overseer)) s.overseer = null;
        applyBoosts();
        store.markDirty();
    }

    /** Called once on enable: resumes timers, rolls the first broadcast and ballot when needed. */
    void start() {
        long now = System.currentTimeMillis();
        State s = state();
        if (s.nextAt <= 0 || s.nextType == null) rollNext(now, false);
        if (s.termEndsAt <= 0) {
            s.term = 1;
            s.termEndsAt = now + (long) (cfg.firstElectionDays * DAY);
            s.ballot = newBallot(null);
        } else if (s.ballot.size() < Math.min(2, cfg.candidates.size())) {
            s.ballot = newBallot(s.overseer);
        }
        applyBoosts();
        store.markDirty();
    }

    void shutdown() {
        Boosts.clear(SRC_EVENT);
        Boosts.clear(SRC_OVERSEER);
        hideBar();
    }

    // ------------------------------------------------------------------ tick

    /** Every second. */
    void tick() {
        long now = System.currentTimeMillis();
        State s = state();
        if (s.active != null && now >= s.activeEndsAt) endEvent(true);
        if (s.active == null && !s.queue.isEmpty()) {
            String id = s.queue.removeFirst();
            startEvent(cfg.types.get(id), -1, "fund");
        }
        if (s.active == null && cfg.broadcastsEnabled && s.nextType != null) {
            if (!s.warned && cfg.warningMinutes > 0 && now >= s.nextAt - cfg.warningMinutes * MINUTE && now < s.nextAt) {
                s.warned = true;
                EventType t = cfg.types.get(s.nextType);
                if (t != null && Bukkit.getOnlinePlayers().size() >= cfg.minPlayers) {
                    broadcast("<gray>Station Broadcast incoming: " + t.name() + " <gray>starts in <white>"
                            + cfg.warningMinutes + " minutes<gray>.");
                }
                store.markDirty();
            }
            if (now >= s.nextAt) {
                if (Bukkit.getOnlinePlayers().size() < cfg.minPlayers) {
                    s.nextAt = now + 5 * MINUTE;
                    store.markDirty();
                } else {
                    startEvent(cfg.types.get(s.nextType), -1, "schedule");
                }
            }
        }
        if (cfg.overseerEnabled && s.termEndsAt > 0 && now >= s.termEndsAt) concludeElection(now);
        updateBar(now);
    }

    /** Every few seconds: the sidebar line for the running broadcast. */
    void refreshSidebars() {
        HudService hud = Services.find(HudService.class).orElse(null);
        if (hud == null) return;
        List<String> lines = sidebarLines();
        for (Player p : Bukkit.getOnlinePlayers()) hud.sidebarSection(p, "events", lines);
    }

    List<String> sidebarLines() {
        State s = state();
        if (!cfg.sidebar || s.active == null) return null;
        EventType t = cfg.types.get(s.active);
        if (t == null) return null;
        long left = Math.max(0, s.activeEndsAt - System.currentTimeMillis());
        return List.of("<#e0a050>⚡ " + t.name() + " <gray>" + shortTime(left));
    }

    // ------------------------------------------------------------------ broadcasts

    EventType activeType() { return state().active == null ? null : cfg.types.get(state().active); }

    /** Starts a broadcast now (ending any running one). minutes <= 0 uses the type's length (with boosts). */
    void startEvent(EventType t, int minutes, String source) {
        if (t == null) return;
        State s = state();
        if (s.active != null) endEvent(false);
        long now = System.currentTimeMillis();
        double lengthMul = Boosts.multiplier(Boosts.EVENT_DURATION);
        long length = minutes > 0 ? minutes * MINUTE : Math.max(MINUTE, Math.round(t.minutes() * lengthMul * MINUTE));
        s.active = t.id();
        s.activeStartedAt = now;
        s.activeEndsAt = now + length;
        s.activeSource = source;
        s.broadcastsRun++;
        if (!"admin".equals(source) || s.nextAt < s.activeEndsAt) rollNext(s.activeEndsAt, false);
        applyBoosts();
        store.markDirty();
        String why = switch (source) {
            case "fund" -> " <gray>(paid for by the Station Fund)";
            default -> "";
        };
        broadcast("<#e0a050><bold>STATION BROADCAST</bold></#e0a050> " + t.name() + why + "\n<gray>" + t.description()
                + "\n" + String.join("<gray>, ", EventsConfig.describe(t.boosts())) + " <gray>for <white>" + shortTime(length) + "<gray>.");
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (cfg.titles) {
                p.showTitle(Title.title(Text.mm(t.name()), Text.mm("<gray>" + t.description()),
                        Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(700))));
            }
            p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.7f, 1.2f);
        }
        refreshSidebars();
    }

    void endEvent(boolean announce) {
        State s = state();
        EventType t = s.active == null ? null : cfg.types.get(s.active);
        s.active = null;
        s.activeSource = null;
        s.activeEndsAt = 0;
        applyBoosts();
        hideBar();
        store.markDirty();
        if (announce && t != null) {
            broadcast("<gray>Station Broadcast over: " + t.name() + " <gray>has ended."
                    + (s.queue.isEmpty() ? "" : " <gray>The next one is already paid for."));
            for (Player p : Bukkit.getOnlinePlayers()) p.playSound(p.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.6f, 1.1f);
        }
        refreshSidebars();
    }

    /** Rolls the next scheduled broadcast, interval divided by the event-frequency boost, counted from 'from'. */
    void rollNext(long from, boolean announce) {
        State s = state();
        int span = cfg.intervalMax - cfg.intervalMin;
        double minutes = cfg.intervalMin + (span <= 0 ? 0 : ThreadLocalRandom.current().nextInt(span + 1));
        double freq = Math.max(0.1, Boosts.multiplier(Boosts.EVENT_FREQUENCY));
        s.nextAt = from + Math.round(minutes / freq * MINUTE);
        s.nextType = pickType(null);
        s.warned = false;
        store.markDirty();
        if (announce && s.nextType != null) broadcast("<gray>Next Station Broadcast: " + cfg.types.get(s.nextType).name() + "<gray>.");
    }

    /** Weighted random type, from 'only' if given (and non-empty). */
    String pickType(List<String> only) {
        List<EventType> pool = new ArrayList<>();
        for (EventType t : cfg.types.values()) if (t.weight() > 0 && (only == null || only.isEmpty() || only.contains(t.id()))) pool.add(t);
        if (pool.isEmpty()) return null;
        double total = pool.stream().mapToDouble(EventType::weight).sum();
        double r = ThreadLocalRandom.current().nextDouble(total);
        for (EventType t : pool) {
            r -= t.weight();
            if (r < 0) return t.id();
        }
        return pool.getLast().id();
    }

    private void updateBar(long now) {
        State s = state();
        EventType t = activeType();
        if (!cfg.bossBar || t == null) {
            hideBar();
            return;
        }
        long total = Math.max(1, s.activeEndsAt - s.activeStartedAt);
        long left = Math.max(0, s.activeEndsAt - now);
        float progress = Math.max(0f, Math.min(1f, (float) left / total));
        var title = Text.mm("<#e0a050>⚡ " + t.name() + " <gray>· " + String.join("<gray>, ", EventsConfig.describe(t.boosts()))
                + " <dark_gray>· <white>" + shortTime(left));
        if (bar == null || !t.id().equals(barFor)) {
            hideBar();
            bar = BossBar.bossBar(title, progress, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
            barFor = t.id();
        } else {
            bar.name(title);
            bar.progress(progress);
        }
        for (Player p : Bukkit.getOnlinePlayers()) p.showBossBar(bar);
    }

    private void hideBar() {
        if (bar == null) return;
        for (Player p : Bukkit.getOnlinePlayers()) p.hideBossBar(bar);
        bar = null;
        barFor = null;
    }

    // ------------------------------------------------------------------ fund

    enum FundResult { OK, DISABLED, BAD_AMOUNT, TOO_POOR }

    FundResult fund(Player p, long amount) {
        if (!cfg.fundEnabled || cfg.types.isEmpty()) return FundResult.DISABLED;
        if (amount <= 0) return FundResult.BAD_AMOUNT;
        EconomyService eco = Services.get(EconomyService.class);
        if (!eco.take(p.getUniqueId(), Currency.TOKENS, amount, "events:fund")) return FundResult.TOO_POOR;
        State s = state();
        String id = p.getUniqueId().toString();
        s.fund += amount;
        s.backers.merge(id, amount, Long::sum);
        s.names.put(id, p.getName());
        store.markDirty();
        while (s.fund >= cfg.fundGoal) {
            s.fund -= cfg.fundGoal;
            s.fundRounds++;
            String type = pickType(cfg.fundEvents);
            List<String> top = topBackers(3);
            s.backers.clear();
            if (type == null) break;
            EventType t = cfg.types.get(type);
            broadcast("<#e0a050>The Station Fund hit " + Numbers.shortFormat(cfg.fundGoal) + " Tokens!</#e0a050> <gray>It buys "
                    + t.name() + (s.active == null ? " <gray>right now." : " <gray>as soon as the current broadcast ends.")
                    + (top.isEmpty() ? "" : "\n<gray>Top backers: <white>" + String.join("<gray>, <white>", top)));
            if (s.active == null) startEvent(t, -1, "fund");
            else s.queue.add(type);
        }
        return FundResult.OK;
    }

    /** "Name (1.2K)" for the biggest backers of this round. */
    List<String> topBackers(int n) {
        State s = state();
        List<Map.Entry<String, Long>> list = new ArrayList<>(s.backers.entrySet());
        list.sort(Map.Entry.<String, Long>comparingByValue().reversed());
        List<String> out = new ArrayList<>();
        for (int i = 0; i < Math.min(n, list.size()); i++) {
            Map.Entry<String, Long> e = list.get(i);
            out.add(s.names.getOrDefault(e.getKey(), "?") + " <gray>(" + Numbers.shortFormat(e.getValue()) + ")");
        }
        return out;
    }

    // ------------------------------------------------------------------ overseer

    Candidate overseer() { return state().overseer == null ? null : cfg.candidates.get(state().overseer); }

    List<Candidate> ballot() {
        List<Candidate> out = new ArrayList<>();
        for (String id : state().ballot) {
            Candidate c = cfg.candidates.get(id);
            if (c != null) out.add(c);
        }
        return out;
    }

    Map<String, Integer> tally() {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String id : state().ballot) out.put(id, 0);
        for (String v : state().votes.values()) out.computeIfPresent(v, (k, n) -> n + 1);
        return out;
    }

    String voteOf(UUID player) { return state().votes.get(player.toString()); }

    enum VoteResult { OK, CHANGED, SAME, DISABLED, UNKNOWN, LOW_GRADE }

    VoteResult vote(Player p, String candidateId) {
        if (!cfg.overseerEnabled) return VoteResult.DISABLED;
        State s = state();
        if (!s.ballot.contains(candidateId) || !cfg.candidates.containsKey(candidateId)) return VoteResult.UNKNOWN;
        int grade = Services.find(ProgressionService.class).map(ps -> ps.grade(p.getUniqueId())).orElse(cfg.voteMinGrade);
        int prestige = Services.find(ProgressionService.class).map(ps -> ps.prestige(p.getUniqueId())).orElse(0);
        if (grade < cfg.voteMinGrade && prestige == 0) return VoteResult.LOW_GRADE;
        String id = p.getUniqueId().toString();
        String old = s.votes.put(id, candidateId);
        store.markDirty();
        if (candidateId.equals(old)) return VoteResult.SAME;
        if (old == null && cfg.voteRewardTokens > 0 && s.rewarded.add(id)) {
            Services.find(EconomyService.class).ifPresent(e -> e.give(p.getUniqueId(), Currency.TOKENS, cfg.voteRewardTokens, "events:vote"));
        }
        return old == null ? VoteResult.OK : VoteResult.CHANGED;
    }

    /** Ends the current election: the most votes wins (ties and empty elections are drawn by lot). */
    void concludeElection(long now) {
        State s = state();
        Map<String, Integer> tally = tally();
        int best = tally.values().stream().max(Integer::compare).orElse(0);
        List<String> tied = new ArrayList<>();
        for (Map.Entry<String, Integer> e : tally.entrySet()) if (e.getValue() == best) tied.add(e.getKey());
        String winner = tied.isEmpty() ? null : tied.get(ThreadLocalRandom.current().nextInt(tied.size()));
        int voters = s.votes.size();
        if (winner != null) {
            EventsStore.Past past = new EventsStore.Past();
            past.term = s.term;
            past.candidate = winner;
            past.votes = best;
            past.voters = voters;
            past.endedAt = now;
            s.history.addFirst(past);
            while (s.history.size() > 10) s.history.removeLast();
        }
        s.overseer = winner;
        s.term++;
        s.termEndsAt = now + (long) (cfg.termDays * DAY);
        s.votes.clear();
        s.rewarded.clear();
        s.ballot = newBallot(winner);
        applyBoosts();
        store.markDirty();
        Candidate c = overseer();
        if (c != null) {
            StringBuilder perks = new StringBuilder();
            for (EventsConfig.Perk perk : c.perks()) perks.append("\n<dark_gray>· <white>").append(perk.name()).append("<gray>: ").append(perk.description());
            broadcast("<#c8743a><bold>NEW STATION OVERSEER</bold></#c8743a> " + c.name() + " <gray>" + c.title()
                    + " <gray>won with <white>" + best + "</white> of " + voters + " votes" + (voters == 0 ? " (drawn by lot)" : "")
                    + ".<gray> Perks for the next " + days(cfg.termDays) + ":" + perks
                    + "\n<gray>The next election is open: <white>/overseer");
            for (Player p : Bukkit.getOnlinePlayers()) p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.6f, 1.0f);
        }
    }

    /** A random ballot; the winner sits this one out unless incumbents can run. */
    List<String> newBallot(String incumbent) {
        List<String> pool = new ArrayList<>(cfg.candidates.keySet());
        if (!cfg.incumbentCanRun && incumbent != null && pool.size() > cfg.ballotTarget()) pool.remove(incumbent);
        Collections.shuffle(pool);
        List<String> out = new ArrayList<>(pool.subList(0, Math.min(cfg.ballotTarget(), pool.size())));
        List<String> order = new ArrayList<>(cfg.candidates.keySet());
        out.sort(Comparator.comparingInt(order::indexOf));
        return out;
    }

    void applyBoosts() {
        EventType t = activeType();
        Boosts.set(SRC_EVENT, t == null ? null : t.boosts());
        Candidate c = cfg.overseerEnabled ? overseer() : null;
        Boosts.set(SRC_OVERSEER, c == null ? null : c.boosts());
    }

    // ------------------------------------------------------------------ joins

    void onJoin(Player p) {
        State s = state();
        if (bar != null) p.showBossBar(bar);
        HudService hud = Services.find(HudService.class).orElse(null);
        if (hud != null) hud.sidebarSection(p, "events", sidebarLines());
        StringBuilder msg = new StringBuilder();
        EventType t = activeType();
        if (t != null) {
            msg.append("<#e0a050>⚡ ").append(t.name()).append(" <gray>is live for <white>")
                    .append(shortTime(s.activeEndsAt - System.currentTimeMillis())).append("<gray>: ")
                    .append(String.join("<gray>, ", EventsConfig.describe(t.boosts())));
        }
        if (cfg.overseerEnabled) {
            Candidate c = overseer();
            if (!msg.isEmpty()) msg.append("\n");
            msg.append("<gray>Station Overseer: ").append(c == null ? "<white>none yet" : c.name());
            if (voteOf(p.getUniqueId()) == null) {
                msg.append(" <dark_gray>· <gray>Election ends in <white>").append(shortTime(s.termEndsAt - System.currentTimeMillis()))
                        .append("<gray>. Vote with <white>/overseer");
            }
        }
        if (!msg.isEmpty()) Text.send(p, msg.toString());
    }

    // ------------------------------------------------------------------ text

    static void broadcast(String miniMessage) {
        for (Player p : Bukkit.getOnlinePlayers()) Text.send(p, miniMessage);
        Bukkit.getConsoleSender().sendMessage(Text.mm(Text.PREFIX + miniMessage));
    }

    static String shortTime(long ms) {
        long s = Math.max(0, ms / 1000);
        long d = s / 86400, h = (s % 86400) / 3600, m = (s % 3600) / 60, sec = s % 60;
        if (d > 0) return d + "d " + h + "h";
        if (h > 0) return h + "h " + m + "m";
        if (m >= 10) return m + "m";
        if (m > 0) return m + "m " + sec + "s";
        return sec + "s";
    }

    static String days(double d) {
        if (d < 1) return Math.round(d * 24) + " hours";
        return (Math.abs(d - Math.rint(d)) < 1e-9 ? String.valueOf((long) Math.rint(d)) : String.format("%.1f", d)) + " days";
    }
}
