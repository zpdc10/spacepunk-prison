package dev.spacepunk.prison.gangs;

import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.HudService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.UndercroftService;
import dev.spacepunk.prison.api.event.UndercroftKillEvent;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Scheduled gang wars. A crew with a War Room declares on another crew with a bank stake; the war is booked into the
 * next war window. While the window is open, kills between the two crews in the Undercroft, lab captures and labs
 * held score points. The winner takes the stakes (see gangs.yml wars:). Runs once a second. Main thread.
 */
final class WarManager implements Listener {
    private static final long MINUTE = 60_000L;
    private static final long KEEP_FINISHED = 7 * 24 * 3_600_000L;

    private final GangManager gangs;
    private final List<War> wars;
    private final Set<UUID> sidebar = new HashSet<>();
    private int seconds;

    WarManager(GangManager gangs, List<War> wars) {
        this.gangs = gangs;
        this.wars = wars;
    }

    private GangsConfig cfg() { return gangs.cfg(); }

    private static EconomyService eco() { return Services.get(EconomyService.class); }

    List<War> all() { return wars; }

    List<War> of(Gang g) {
        List<War> out = new ArrayList<>();
        for (War w : wars) if (w.involves(g.id)) out.add(w);
        out.sort((a, b) -> Long.compare(b.startsAt, a.startsAt));
        return out;
    }

    List<War> live() {
        List<War> out = new ArrayList<>();
        for (War w : wars) if (w.state == War.State.LIVE) out.add(w);
        return out;
    }

    /** The live war between these two gangs, if any. */
    private War liveBetween(String a, String b) {
        for (War w : wars) if (w.state == War.State.LIVE && w.involves(a) && w.involves(b) && !a.equals(b)) return w;
        return null;
    }

    // =====================================================================================
    // Schedule
    // =====================================================================================

    /** Start of the first war window opening at or after {@code after} (epoch ms), or -1 with no windows. */
    long nextWindow(long after) {
        GangsConfig c = cfg();
        if (c.warWindows.isEmpty()) return -1;
        ZonedDateTime from = java.time.Instant.ofEpochMilli(after).atZone(c.weekZone);
        long best = Long.MAX_VALUE;
        for (GangsConfig.WarWindow w : c.warWindows) {
            ZonedDateTime t = from.with(TemporalAdjusters.nextOrSame(w.day())).with(w.time()).withSecond(0).withNano(0);
            if (t.toInstant().toEpochMilli() < after) t = t.plusWeeks(1);
            best = Math.min(best, t.toInstant().toEpochMilli());
        }
        return best;
    }

    String windowsLabel() {
        List<String> out = new ArrayList<>();
        for (GangsConfig.WarWindow w : cfg().warWindows) out.add(w.label());
        return out.isEmpty() ? "none" : String.join(", ", out);
    }

    // =====================================================================================
    // Declare, accept, surrender
    // =====================================================================================

    void declare(Player p, String targetName, String stakeArg) {
        GangsConfig c = cfg();
        Gang g = gangs.requireGang(p);
        if (g == null || !gangs.hasRank(p, g, c.rankWar, "declare wars")) return;
        if (!c.warsEnabled) { Text.send(p, "<red>Gang wars are switched off."); return; }
        int room = g.upgrade("war_room");
        if (room <= 0) { Text.send(p, "<red>Your crew needs a <white>War Room</white> (hideout upgrade) to declare war."); return; }
        Gang t = gangs.byName(targetName);
        if (t == null) { Text.send(p, "<red>No crew called " + Text.MM.escapeTags(targetName) + "."); return; }
        if (t == g) { Text.send(p, "<red>Infighting isn't a war."); return; }
        long now = System.currentTimeMillis();
        long start = nextWindow(now + c.warNoticeMinutes * MINUTE);
        if (start < 0) { Text.send(p, "<red>No war windows are set up."); return; }
        for (War w : wars) {
            if (w.active() && w.involves(g.id) && w.involves(t.id)) {
                Text.send(p, "<red>You're already at war with " + t.name + ".");
                return;
            }
        }
        long mineThisWindow = wars.stream().filter(w -> w.active() && w.startsAt == start && g.id.equals(w.attacker)).count();
        if (mineThisWindow >= c.warsPerWindow(room)) {
            Text.send(p, "<red>Your War Room can run " + c.warsPerWindow(room) + " war" + (c.warsPerWindow(room) == 1 ? "" : "s")
                    + " per window. Upgrade it for more.");
            return;
        }
        long incoming = wars.stream().filter(w -> w.active() && w.startsAt == start && t.id.equals(w.defender)).count();
        if (incoming >= c.warMaxIncoming) { Text.send(p, "<red>" + t.name + " already has " + incoming + " wars booked that window."); return; }
        long max = c.warMaxStake(room);
        long stake;
        try {
            stake = stakeArg == null ? c.warMinStake : Numbers.parse(stakeArg);
        } catch (NumberFormatException e) {
            Text.send(p, "<red>Bad stake. <gray>/gang war declare <crew> [stake]");
            return;
        }
        if (stake < c.warMinStake || stake > max) {
            Text.send(p, "<red>Stakes are " + Numbers.shortFormat(c.warMinStake) + " to " + Numbers.shortFormat(max) + " Credits"
                    + (room < cfg().maxLevel("war_room") ? " (more with a bigger War Room)." : "."));
            return;
        }
        if (!gangs.spendBank(g, stake, p.getName(), "war stake vs " + t.tag)) {
            Text.send(p, "<red>The stake comes from the bank, which has " + eco().format(Currency.CREDITS, g.bank) + "<red>.");
            return;
        }
        War w = new War();
        w.id = Long.toHexString(ThreadLocalRandom.current().nextLong() & 0xffffffffffL);
        w.attacker = g.id;
        w.defender = t.id;
        w.attackerName = g.name;
        w.attackerTag = g.tag;
        w.defenderName = t.name;
        w.defenderTag = t.tag;
        w.stake = stake;
        w.declaredAt = now;
        w.startsAt = start;
        w.endsAt = start + c.warDurationMinutes * MINUTE;
        wars.add(w);
        gangs.markDirty();
        String when = when(start);
        gangs.broadcast(g, "<red>⚔ " + p.getName() + " declared war on [" + t.coloredTag() + "<red>] " + t.name
                + " <gray>for " + eco().format(Currency.CREDITS, stake) + "<gray>. Fight starts " + when + " in the Undercroft.");
        gangs.broadcast(t, "<red>⚔ [" + g.coloredTag() + "<red>] " + g.name + " declared war on you! <gray>Stake "
                + eco().format(Currency.CREDITS, stake) + "<gray>, starts " + when + ". "
                + "<click:run_command:'/gang war accept " + g.name + "'><gold><u>Accept</u></gold></click><gray> (match the stake, winner takes both) or ignore it: the war happens either way.");
        Bukkit.broadcast(Text.mm(Text.PREFIX + "<dark_red>⚔ <gray>[" + g.coloredTag() + "<gray>] <white>" + g.name + "</white> declared war on ["
                + t.coloredTag() + "<gray>] <white>" + t.name + "</white>. <dark_gray>" + when));
        p.playSound(p.getLocation(), Sound.EVENT_RAID_HORN, 0.5f, 1f);
    }

    void accept(Player p, String attackerName) {
        Gang g = gangs.requireGang(p);
        if (g == null || !gangs.hasRank(p, g, cfg().rankWar, "accept wars")) return;
        War w = find(g, attackerName, true);
        if (w == null) { Text.send(p, "<red>No open war declared on your crew" + (attackerName == null ? "." : " by " + Text.MM.escapeTags(attackerName) + ".")); return; }
        if (w.accepted) { Text.send(p, "<gray>Already accepted."); return; }
        if (w.state != War.State.BOOKED) { Text.send(p, "<red>Too late: the war has started."); return; }
        if (!gangs.spendBank(g, w.stake, p.getName(), "war stake vs " + w.attackerTag)) {
            Text.send(p, "<red>Matching the stake takes " + eco().format(Currency.CREDITS, w.stake) + "<red> from the bank.");
            return;
        }
        w.accepted = true;
        gangs.markDirty();
        Gang a = gangs.byId(w.attacker);
        gangs.broadcast(g, "<gold>⚔ " + p.getName() + " accepted the war with " + w.attackerName + ". <gray>Pot "
                + eco().format(Currency.CREDITS, w.stake * 2) + "<gray>, starts " + when(w.startsAt) + ".");
        if (a != null) gangs.broadcast(a, "<gold>⚔ " + w.defenderName + " accepted your war. <gray>Pot "
                + eco().format(Currency.CREDITS, w.stake * 2) + "<gray>.");
    }

    void surrender(Player p, String enemyName) {
        Gang g = gangs.requireGang(p);
        if (g == null || !gangs.hasRank(p, g, cfg().rankWar, "surrender")) return;
        War w = find(g, enemyName, false);
        if (w == null) { Text.send(p, "<red>No war to surrender" + (enemyName == null ? "." : " against " + Text.MM.escapeTags(enemyName) + ".")); return; }
        finish(w, w.enemyOf(g.id), "surrender");
    }

    /** An active war of this gang, against the named crew (or the only one when name is null). */
    private War find(Gang g, String name, boolean asDefender) {
        List<War> mine = new ArrayList<>();
        for (War w : wars) {
            if (!w.active() || !w.involves(g.id)) continue;
            if (asDefender && !g.id.equals(w.defender)) continue;
            mine.add(w);
        }
        if (name == null) return mine.size() == 1 ? mine.get(0) : null;
        String n = name.toLowerCase(Locale.ROOT);
        for (War w : mine) {
            boolean att = g.id.equals(w.defender);
            String en = att ? w.attackerName : w.defenderName, et = att ? w.attackerTag : w.defenderTag;
            if (en.equalsIgnoreCase(n) || et.equalsIgnoreCase(n)) return w;
        }
        return null;
    }

    // =====================================================================================
    // Running wars
    // =====================================================================================

    void tick() {
        seconds++;
        long now = System.currentTimeMillis();
        GangsConfig c = cfg();
        boolean minute = seconds % 60 == 0;
        Map<String, String> turf = minute ? gangs.territories() : Map.of();
        for (War w : new ArrayList<>(wars)) {
            switch (w.state) {
                case BOOKED -> {
                    if (!w.warned && c.warWarnMinutes > 0 && now >= w.startsAt - c.warWarnMinutes * MINUTE && now < w.startsAt) {
                        w.warned = true;
                        String msg = "<red>⚔ War with %s starts in " + Math.max(1, (w.startsAt - now + 30_000) / MINUTE) + " min. <gray>Gear up for the Undercroft.";
                        send(w.attacker, String.format(msg, w.defenderName));
                        send(w.defender, String.format(msg, w.attackerName));
                    }
                    if (now >= w.startsAt) start(w);
                }
                case LIVE -> {
                    if (minute && c.warHoldScore > 0) {
                        for (String owner : turf.values()) {
                            if (owner.equals(w.attacker)) w.attackerScore += c.warHoldScore;
                            else if (owner.equals(w.defender)) w.defenderScore += c.warHoldScore;
                        }
                        gangs.markDirty();
                    }
                    if (now >= w.endsAt) {
                        String winner = w.attackerScore == w.defenderScore ? null
                                : w.attackerScore > w.defenderScore ? w.attacker : w.defender;
                        finish(w, winner, null);
                    }
                }
                case OVER -> {
                    if (now - w.endsAt > KEEP_FINISHED) {
                        wars.remove(w);
                        gangs.markDirty();
                    }
                }
            }
        }
        if (seconds % 2 == 0) updateSidebars();
    }

    private void start(War w) {
        w.state = War.State.LIVE;
        w.endsAt = Math.max(w.endsAt, System.currentTimeMillis() + MINUTE);
        gangs.markDirty();
        String head = "<dark_red><b>⚔ WAR</b> <gray>[" + tag(w.attacker, w.attackerTag) + "<gray>] <white>" + w.attackerName
                + "</white> vs [" + tag(w.defender, w.defenderTag) + "<gray>] <white>" + w.defenderName + "</white>";
        Bukkit.broadcast(Text.mm(Text.PREFIX + head + " <gray>is live in the Undercroft for "
                + Math.max(1, (w.endsAt - System.currentTimeMillis() + 30_000) / MINUTE) + " minutes."));
        String how = "<gray>Kill enemy crew in the Undercroft (+" + cfg().warKillScore + " x ring), seize labs (+"
                + cfg().warCaptureScore + ") and hold them (+" + cfg().warHoldScore + "/min each).";
        send(w.attacker, how);
        send(w.defender, how);
        for (String gid : List.of(w.attacker, w.defender)) {
            Gang g = gangs.byId(gid);
            if (g == null) continue;
            for (UUID m : g.members()) {
                Player op = Bukkit.getPlayer(m);
                if (op != null) op.playSound(op.getLocation(), Sound.EVENT_RAID_HORN, 0.7f, 0.9f);
            }
        }
    }

    /** Ends a war. winner null = draw. Pays the stakes and points, updates records. */
    void finish(War w, String winner, String endedBy) {
        if (!w.active()) return;
        boolean wasLive = w.state == War.State.LIVE;
        w.state = War.State.OVER;
        w.winner = winner;
        w.endedBy = endedBy;
        w.endsAt = Math.min(w.endsAt, System.currentTimeMillis());
        GangsConfig c = cfg();
        Gang a = gangs.byId(w.attacker), d = gangs.byId(w.defender);
        String result;
        if (winner == null) {
            if (a != null) gangs.creditBank(a, w.stake, "war refund vs " + w.defenderTag);
            if (d != null && w.accepted) gangs.creditBank(d, w.stake, "war refund vs " + w.attackerTag);
            if (a != null) a.warsDrawn++;
            if (d != null) d.warsDrawn++;
            result = "ended in a draw (" + w.attackerScore + " - " + w.defenderScore + "). Stakes refunded.";
        } else {
            boolean attackerWon = winner.equals(w.attacker);
            Gang win = attackerWon ? a : d, lose = attackerWon ? d : a;
            long prize;
            if (w.accepted) prize = Math.round(w.stake * 2 * (1 - c.warTax));
            else if (attackerWon) prize = w.stake;
            else prize = Math.round(w.stake * (1 - c.warTax));
            if (win != null && prize > 0) gangs.creditBank(win, prize, "war won vs " + (attackerWon ? w.defenderTag : w.attackerTag));
            long winScore = attackerWon ? w.attackerScore : w.defenderScore;
            long loseScore = attackerWon ? w.defenderScore : w.attackerScore;
            if (win != null) {
                win.warsWon++;
                if (wasLive && winScore > 0) gangs.addPointsTo(win, c.warWinPoints);
                gangs.hideoutRefresh(win);
            }
            if (lose != null) {
                lose.warsLost++;
                if (wasLive && loseScore > 0) gangs.addPointsTo(lose, c.warLosePoints);
            }
            String wn = attackerWon ? w.attackerName : w.defenderName;
            result = "<gold>" + wn + "</gold> won" + ("surrender".equals(endedBy) ? " by surrender" : "")
                    + " (" + w.attackerScore + " - " + w.defenderScore + ")"
                    + (prize > 0 ? " and takes " + eco().format(Currency.CREDITS, prize) + "<gray>." : ".");
        }
        gangs.markDirty();
        if (!"disband".equals(endedBy)) {
            Bukkit.broadcast(Text.mm(Text.PREFIX + "<dark_red>⚔ <gray>War [" + tag(w.attacker, w.attackerTag) + "<gray>] " + w.attackerName
                    + " vs [" + tag(w.defender, w.defenderTag) + "<gray>] " + w.defenderName + " " + result));
        }
        for (String gid : List.of(w.attacker, w.defender)) {
            Gang g = gangs.byId(gid);
            if (g == null) continue;
            for (UUID m : g.members()) {
                Player op = Bukkit.getPlayer(m);
                if (op == null) continue;
                boolean won = gid.equals(winner);
                op.playSound(op.getLocation(), won ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.ENTITY_WITHER_DEATH, 0.5f, won ? 1f : 1.6f);
            }
        }
        updateSidebars();
    }

    /** A gang disbanded: its wars end, the other side wins (and gets its own stake back if it had matched). */
    void onDisband(Gang g) {
        for (War w : new ArrayList<>(wars)) {
            if (!w.active() || !w.involves(g.id)) continue;
            String other = w.enemyOf(g.id);
            if (w.state == War.State.BOOKED && other.equals(w.attacker)) {
                // Attacker's war on a crew that no longer exists: refund the stake.
                Gang a = gangs.byId(other);
                if (a != null) gangs.creditBank(a, w.stake, "war refund vs " + w.defenderTag);
                w.state = War.State.OVER;
                w.endedBy = "disband";
                w.endsAt = System.currentTimeMillis();
                gangs.markDirty();
                continue;
            }
            finish(w, other, "disband");
        }
    }

    /** Admin: start every booked war now (testing). */
    int startAllNow() {
        int n = 0;
        long now = System.currentTimeMillis();
        for (War w : wars) {
            if (w.state != War.State.BOOKED) continue;
            w.startsAt = now;
            w.endsAt = now + cfg().warDurationMinutes * MINUTE;
            start(w);
            n++;
        }
        return n;
    }

    /** Admin: end every live war now, scored as it stands. */
    int endAllNow() {
        int n = 0;
        for (War w : live()) {
            w.endsAt = System.currentTimeMillis();
            String winner = w.attackerScore == w.defenderScore ? null : w.attackerScore > w.defenderScore ? w.attacker : w.defender;
            finish(w, winner, null);
            n++;
        }
        return n;
    }

    // =====================================================================================
    // Scoring
    // =====================================================================================

    @EventHandler(priority = EventPriority.MONITOR)
    public void onKill(UndercroftKillEvent e) {
        if (e.killer() == null || e.victim() == null) return;
        Gang k = gangs.gangFor(e.killer().getUniqueId()), v = gangs.gangFor(e.victim().getUniqueId());
        if (k == null || v == null || k == v) return;
        gangs.progress(k, "rival_kills", 1);
        War w = liveBetween(k.id, v.id);
        if (w == null) return;
        long pts = cfg().warKillScore * Math.max(1, e.ring());
        if (k.id.equals(w.attacker)) { w.attackerScore += pts; w.attackerKills++; }
        else { w.defenderScore += pts; w.defenderKills++; }
        gangs.markDirty();
        flash(e.killer(), "<red>⚔ +" + pts + " war score <dark_gray>(" + w.attackerScore + " - " + w.defenderScore + ")");
    }

    /** Called by GangManager when a territory changes hands. */
    void onCapture(String newOwner) {
        if (newOwner == null) return;
        long pts = cfg().warCaptureScore;
        if (pts <= 0) return;
        for (War w : live()) {
            if (newOwner.equals(w.attacker)) w.attackerScore += pts;
            else if (newOwner.equals(w.defender)) w.defenderScore += pts;
            else continue;
            gangs.markDirty();
            send(newOwner, "<red>⚔ Lab seized: +" + pts + " war score vs " + (newOwner.equals(w.attacker) ? w.defenderName : w.attackerName) + ".");
        }
    }

    // =====================================================================================
    // Display
    // =====================================================================================

    private void updateSidebars() {
        Services.find(HudService.class).ifPresent(hud -> {
            Set<UUID> now = new HashSet<>();
            long t = System.currentTimeMillis();
            for (War w : live()) {
                for (String gid : List.of(w.attacker, w.defender)) {
                    Gang g = gangs.byId(gid);
                    if (g == null) continue;
                    boolean att = gid.equals(w.attacker);
                    long mine = att ? w.attackerScore : w.defenderScore, theirs = att ? w.defenderScore : w.attackerScore;
                    String enemyTag = att ? tag(w.defender, w.defenderTag) : tag(w.attacker, w.attackerTag);
                    long left = Math.max(0, w.endsAt - t);
                    List<String> lines = List.of(
                            "<dark_red><b>⚔ WAR</b> <gray>vs [" + enemyTag + "<gray>]",
                            " " + (mine >= theirs ? "<green>" : "<red>") + mine + " <dark_gray>-</dark_gray> <white>" + theirs
                                    + " <dark_gray>· " + (left / MINUTE) + "m " + (left / 1000 % 60) + "s");
                    for (UUID m : g.members()) {
                        if (now.contains(m)) continue; // two wars at once: show the first
                        Player op = Bukkit.getPlayer(m);
                        if (op == null) continue;
                        hud.sidebarSection(op, "war", lines);
                        now.add(m);
                    }
                }
            }
            for (UUID id : sidebar) {
                if (now.contains(id)) continue;
                Player op = Bukkit.getPlayer(id);
                if (op != null) hud.sidebarSection(op, "war", null);
            }
            sidebar.clear();
            sidebar.addAll(now);
        });
    }

    String when(long at) {
        long left = at - System.currentTimeMillis();
        ZonedDateTime z = java.time.Instant.ofEpochMilli(at).atZone(cfg().weekZone);
        String day = z.getDayOfWeek().name().charAt(0) + z.getDayOfWeek().name().substring(1, 3).toLowerCase(Locale.ROOT);
        String rel = left <= 0 ? "now" : left < 3_600_000L ? "in " + Math.max(1, left / MINUTE) + "m"
                : "in " + (left / 86_400_000L > 0 ? left / 86_400_000L + "d " : "") + (left / 3_600_000L % 24) + "h";
        return day + " " + String.format("%02d:%02d", z.getHour(), z.getMinute()) + " (" + rel + ")";
    }

    private String tag(String gangId, String fallback) {
        Gang g = gangs.byId(gangId);
        return g != null ? g.coloredTag() : fallback;
    }

    private void send(String gangId, String msg) {
        Gang g = gangs.byId(gangId);
        if (g != null) gangs.broadcast(g, msg);
    }

    private static void flash(Player p, String mm) {
        Services.find(HudService.class).ifPresentOrElse(h -> h.flash(p, mm), () -> p.sendActionBar(Text.mm(mm)));
    }

    /** Labs held by a gang right now (for the war menu). */
    static int labsHeld(GangManager gangs, String gangId) {
        if (Services.find(UndercroftService.class).isEmpty()) return 0;
        int n = 0;
        for (String owner : gangs.territories().values()) if (owner.equals(gangId)) n++;
        return n;
    }
}
