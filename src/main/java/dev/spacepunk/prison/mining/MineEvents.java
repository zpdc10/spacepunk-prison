package dev.spacepunk.prison.mining;

import dev.spacepunk.prison.api.HudService;
import dev.spacepunk.prison.api.MineService;
import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BoundingBox;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Runs mine events: rolls new ones for mines with players in them, ticks the running ones, routes clicks on their
 * entities, and draws the mining sidebar section. Main thread only.
 */
final class MineEvents {
    /** How far around the pit counts as "in the mine room". */
    private static final int ROOM_H = 6, ROOM_BELOW = 1, ROOM_ABOVE = 12;

    private final Plugin plugin;
    private final MiningManager manager;
    private final Map<String, MineEvent> active = new LinkedHashMap<>();
    private final Map<String, Long> cooldownUntil = new HashMap<>();
    private final Map<UUID, MineEvent> byEntity = new HashMap<>();
    private final Set<UUID> sidebarShown = new HashSet<>();
    private final List<BukkitTask> tasks = new ArrayList<>();
    private long nextCheck;

    MineEvents(Plugin plugin, MiningManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    MiningManager manager() { return manager; }

    void start() {
        removeStale();
        nextCheck = System.currentTimeMillis() + manager.cfg().checkSeconds * 1000L;
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::second, 20L, 20L));
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (MineEvent e : new ArrayList<>(active.values())) {
                try {
                    e.fastTick();
                } catch (RuntimeException ex) {
                    plugin.getLogger().warning("Mine event " + e.id() + " tick failed: " + ex.getMessage());
                }
            }
        }, 2L, 2L));
    }

    void stop() {
        tasks.forEach(BukkitTask::cancel);
        tasks.clear();
        for (MineEvent e : new ArrayList<>(active.values())) end(e, null, false);
        HudService hud = Services.find(HudService.class).orElse(null);
        if (hud != null) {
            for (UUID id : sidebarShown) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) hud.sidebarSection(p, "mining", null);
            }
        }
        sidebarShown.clear();
    }

    /** Leftovers from a crash (entities are non-persistent, but be safe). */
    private void removeStale() {
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntities()) if (e.getScoreboardTags().contains(MineEvent.TAG)) e.remove();
        }
    }

    // ------------------------------------------------------------------ lookup

    Optional<String> activeId(String mineId) {
        MineEvent e = active.get(mineId);
        return e == null ? Optional.empty() : Optional.of(e.id());
    }

    MineEvent activeIn(String mineId) { return active.get(mineId); }

    Map<String, MineEvent> active() { return active; }

    void remember(Entity e, MineEvent ev) { byEntity.put(e.getUniqueId(), ev); }

    void forget(Entity e) { byEntity.remove(e.getUniqueId()); }

    MineEvent byEntity(Entity e) { return byEntity.get(e.getUniqueId()); }

    private MineService mines() { return Services.find(MineService.class).orElse(null); }

    boolean inRoom(Player p, MineService.MineInfo m) {
        BoundingBox b = m.pitBounds();
        World w = m.world();
        if (b == null || w == null || p.getWorld() != w) return false;
        Location l = p.getLocation();
        return l.getX() >= b.getMinX() - ROOM_H && l.getX() < b.getMaxX() + ROOM_H
                && l.getZ() >= b.getMinZ() - ROOM_H && l.getZ() < b.getMaxZ() + ROOM_H
                && l.getY() >= b.getMinY() - ROOM_BELOW && l.getY() < b.getMaxY() + ROOM_ABOVE;
    }

    List<Player> roomPlayers(MineService.MineInfo m) {
        List<Player> out = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) if (inRoom(p, m)) out.add(p);
        return out;
    }

    /** The mine room the player is standing in, if any. */
    MineService.MineInfo roomOf(Player p) {
        MineService ms = mines();
        if (ms == null) return null;
        for (MineService.MineInfo m : ms.mines()) if (inRoom(p, m)) return m;
        return null;
    }

    // ------------------------------------------------------------------ lifecycle

    /** Starts an event in a mine. typeId null = weighted random. Returns an error message, or null on success. */
    String startEvent(MineService.MineInfo mine, String typeId) {
        if (mine.pitBounds() == null || mine.world() == null) return "That mine isn't placed.";
        if (mine.refilling()) return "That mine is refilling.";
        if (active.containsKey(mine.id())) return "An event is already running there.";
        List<MiningConfig.EventType> options = new ArrayList<>();
        if (typeId != null) {
            MiningConfig.EventType t = manager.cfg().events.get(typeId);
            if (t == null) return "Unknown event. Options: " + String.join(", ", manager.cfg().events.keySet());
            options.add(t);
        } else {
            options.addAll(manager.cfg().events.values());
        }
        // Weighted order; fall through to the next type if one can't run right now (e.g. an untouched pit).
        while (!options.isEmpty()) {
            MiningConfig.EventType t = pick(options);
            options.remove(t);
            MineEvent ev = create(mine, t);
            boolean ok;
            try {
                ok = ev.start();
            } catch (RuntimeException ex) {
                plugin.getLogger().warning("Mine event " + t.id() + " failed to start in " + mine.id() + ": " + ex);
                ok = false;
            }
            if (!ok) {
                ev.cleanup();
                continue;
            }
            active.put(mine.id(), ev);
            for (Player p : roomPlayers(mine)) {
                p.showTitle(Title.title(Text.mm(t.color() + "<bold>" + t.name().toUpperCase()), Text.mm("<gray>" + mine.displayName()),
                        Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(2200), Duration.ofMillis(500))));
                p.playSound(p.getLocation(), Sound.BLOCK_BELL_USE, 0.8f, 0.6f);
            }
            announce(mine, t.color() + "<bold>" + t.name() + "!</bold> <gray>" + ev.description());
            return null;
        }
        return typeId == null ? "No event can run there right now (try mining the pit a bit first)." : "That event can't run there right now.";
    }

    private static MiningConfig.EventType pick(List<MiningConfig.EventType> options) {
        double total = 0;
        for (MiningConfig.EventType t : options) total += t.weight();
        if (total <= 0) return options.get(0);
        double r = ThreadLocalRandom.current().nextDouble() * total;
        for (MiningConfig.EventType t : options) {
            r -= t.weight();
            if (r <= 0) return t;
        }
        return options.get(options.size() - 1);
    }

    private MineEvent create(MineService.MineInfo mine, MiningConfig.EventType t) {
        return switch (t.id()) {
            case "gas_leak" -> new GasLeak(this, mine, t);
            case "cave_in" -> new CaveIn(this, mine, t);
            case "patrol_drone" -> new PatrolDrone(this, mine, t);
            default -> new OreSurge(this, mine, t);
        };
    }

    /** Ends an event. message (MiniMessage) goes to the mine room; null = none. */
    void end(MineEvent ev, String message, boolean expired) {
        if (active.get(ev.mine.id()) != ev) return;
        active.remove(ev.mine.id());
        ev.cleanup();
        try {
            ev.onEnd(expired);
        } catch (RuntimeException ex) {
            plugin.getLogger().warning("Mine event " + ev.id() + " end failed: " + ex.getMessage());
        }
        cooldownUntil.put(ev.mine.id(), System.currentTimeMillis() + manager.cfg().cooldownSeconds * 1000L);
        long xp = manager.cfg().participationXp;
        for (UUID id : ev.participants) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            MiningData d = manager.data(id);
            if (d != null) d.eventsJoined++;
            if (xp > 0) manager.addXp(p, xp);
            Objectives.report(p, ObjectiveTypes.MINE_EVENT, 1, "event:" + ev.id(), "mine:" + ev.mine.id());
            manager.save(id);
        }
        if (message != null) announce(ev.mine, message);
    }

    void announce(MineService.MineInfo mine, String miniMessage) {
        for (Player p : roomPlayers(mine)) Text.send(p, miniMessage);
    }

    void flash(Player p, String miniMessage) {
        HudService hud = Services.find(HudService.class).orElse(null);
        if (hud != null) hud.flash(p, miniMessage);
        else p.sendActionBar(Text.mm(miniMessage));
    }

    // ------------------------------------------------------------------ ticking

    private void second() {
        long now = System.currentTimeMillis();
        for (MineEvent e : new ArrayList<>(active.values())) {
            try {
                if (e.mine.refilling()) {
                    end(e, null, false);
                    continue;
                }
                if (e.endsAt > 0 && now >= e.endsAt) {
                    end(e, e.type.color() + e.type.name() + " over. <gray>" + (e.expiredMessage() == null ? "" : e.expiredMessage()), true);
                    continue;
                }
                if (roomPlayers(e.mine).isEmpty() && now - e.startedAt > 15_000) {
                    end(e, null, true);
                    continue;
                }
                e.second(now);
            } catch (RuntimeException ex) {
                plugin.getLogger().warning("Mine event " + e.id() + " failed, ending it: " + ex);
                end(e, null, false);
            }
        }
        if (now >= nextCheck) {
            nextCheck = now + manager.cfg().checkSeconds * 1000L;
            rollNewEvents(now);
        }
        sidebar(now);
    }

    private void rollNewEvents(long now) {
        MiningConfig cfg = manager.cfg();
        MineService ms = mines();
        if (!cfg.eventsEnabled || ms == null) return;
        for (MineService.MineInfo m : ms.mines()) {
            if (active.containsKey(m.id()) || m.pitBounds() == null || m.refilling()) continue;
            if (cooldownUntil.getOrDefault(m.id(), 0L) > now) continue;
            if (roomPlayers(m).isEmpty()) continue;
            if (ThreadLocalRandom.current().nextDouble() >= cfg.chancePerCheck) continue;
            startEvent(m, null);
        }
    }

    private void sidebar(long now) {
        HudService hud = Services.find(HudService.class).orElse(null);
        if (hud == null) return;
        Set<UUID> seen = new HashSet<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            MiningData d = manager.data(p.getUniqueId());
            MineService.MineInfo m = d == null ? null : roomOf(p);
            if (m == null) continue;
            List<String> lines = new ArrayList<>();
            if (d.level >= manager.cfg().maxLevel) {
                lines.add("<#c8743a>⛏ Mining <white>" + d.level + " <dark_gray>(max)");
            } else {
                lines.add("<#c8743a>⛏ Mining <white>" + d.level + " <dark_gray>· <gray>" + Math.round(manager.progress(d) * 100) + "%");
            }
            MineEvent e = active.get(m.id());
            if (e != null) lines.addAll(e.status(now));
            hud.sidebarSection(p, "mining", lines);
            seen.add(p.getUniqueId());
        }
        for (UUID id : sidebarShown) {
            if (seen.contains(id)) continue;
            Player p = Bukkit.getPlayer(id);
            if (p != null) hud.sidebarSection(p, "mining", null);
        }
        sidebarShown.clear();
        sidebarShown.addAll(seen);
    }

    void forgetPlayer(UUID id) { sidebarShown.remove(id); }
}
