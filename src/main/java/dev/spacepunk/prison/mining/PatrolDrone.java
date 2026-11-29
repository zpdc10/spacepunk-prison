package dev.spacepunk.prison.mining;

import dev.spacepunk.prison.api.DrillService;
import dev.spacepunk.prison.api.MineService;
import dev.spacepunk.prison.api.ScrapService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.util.Numbers;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Patrol Drone: a station security drone sweeps over the pit and jams drills (adds heat). Players hit it to scrap it;
 * everyone who landed enough hits shares the loot (Tokens, Mining XP, scrap parts). It leaves if nobody does.
 */
final class PatrolDrone extends MineEvent {
    private static final Particle.DustOptions BEAM = new Particle.DustOptions(Color.fromRGB(255, 90, 60), 0.8f);
    private static final float SIZE = 0.8f;

    private Location pos;
    private Location waypoint;
    private BlockDisplay body;
    private Interaction box;
    private TextDisplay label;
    private int maxHp, hp;
    private final Map<UUID, Integer> hits = new HashMap<>();
    private final Map<UUID, Long> lastHit = new HashMap<>();
    private long nextJam;
    private double bob;

    PatrolDrone(MineEvents host, MineService.MineInfo mine, MiningConfig.EventType type) {
        super(host, mine, type);
    }

    @Override
    boolean start() {
        int players = Math.max(1, room().size());
        maxHp = Math.max(1, type.i("health", 30) + type.i("health-per-player", 15) * (players - 1));
        hp = maxHp;
        pos = center(maxY + 4.5);
        waypoint = nextWaypoint();
        body = blockModel(corner(pos), Material.OBSERVER, SIZE, Color.fromRGB(255, 90, 60));
        body.setTeleportDuration(2);
        box = hitbox(pos.clone().subtract(0, 0.6, 0), 1.2f, 1.2f);
        label = label(pos.clone().add(0, 1.0, 0), text());
        label.setTeleportDuration(2);
        endsAt = System.currentTimeMillis() + type.i("duration", 150) * 1000L;
        nextJam = System.currentTimeMillis() + type.i("jam-every", 6) * 1000L;
        return true;
    }

    private Location corner(Location center) {
        return center.clone().subtract(0.5, SIZE / 2.0, 0.5);
    }

    private Location nextWaypoint() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        return new Location(world, r.nextDouble(minX + 2, maxX - 1), maxY + r.nextDouble(3.0, 6.0), r.nextDouble(minZ + 2, maxZ - 1));
    }

    private String text() {
        return "<#ff5a3c><bold>PATROL DRONE</bold>\n" + bar(hp / (double) maxHp, 20, "<#ff5a3c>", "<dark_gray>") + " <white>" + hp + "/" + maxHp;
    }

    @Override
    void fastTick() {
        if (body == null || !body.isValid()) return;
        Vector to = waypoint.toVector().subtract(pos.toVector());
        double dist = to.length();
        if (dist < 0.4) {
            waypoint = nextWaypoint();
            return;
        }
        Vector step = to.normalize().multiply(Math.min(dist, 0.3));
        pos.add(step);
        bob += 0.25;
        Location shown = pos.clone().add(0, Math.sin(bob) * 0.15, 0);
        body.teleport(corner(shown));
        box.teleport(shown.clone().subtract(0, 0.6, 0));
        label.teleport(shown.clone().add(0, 1.0, 0));
    }

    @Override
    void second(long now) {
        if (now % 2000 < 1000) world.playSound(pos, Sound.BLOCK_BEACON_AMBIENT, 0.6f, 1.8f);
        world.spawnParticle(Particle.SMOKE, pos.clone().subtract(0, 0.5, 0), 3, 0.15, 0.05, 0.15, 0.01);
        if (now < nextJam) return;
        nextJam = now + type.i("jam-every", 6) * 1000L;
        double range = type.d("jam-range", 16);
        List<Player> targets = new ArrayList<>();
        for (Player p : room()) if (p.getLocation().distanceSquared(pos) <= range * range) targets.add(p);
        if (targets.isEmpty()) return;
        Player t = targets.get(ThreadLocalRandom.current().nextInt(targets.size()));
        Location eye = t.getEyeLocation().subtract(0, 0.3, 0);
        Vector line = eye.toVector().subtract(pos.toVector());
        double len = line.length();
        line.normalize();
        for (double d = 0; d < len; d += 0.4) world.spawnParticle(Particle.DUST, pos.clone().add(line.clone().multiply(d)), 1, 0, 0, 0, 0, BEAM);
        t.playSound(t.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.8f, 1.6f);
        double heat = type.d("jam-heat", 0.15);
        Services.find(DrillService.class).ifPresent(d -> d.addHeat(t, heat));
        host.flash(t, "<#ff5a3c>⚡ Drone jammed your drill <gray>(+" + MiningManager.pct(heat) + " heat). Scrap it!");
    }

    @Override
    void click(Player p, Entity e, boolean attack) {
        if (hp <= 0) return;
        long now = System.currentTimeMillis();
        Long last = lastHit.get(p.getUniqueId());
        if (last != null && now - last < 250) return;
        lastHit.put(p.getUniqueId(), now);
        int dmg = host.manager().has(p, "drone_hunter") ? Math.max(1, host.manager().cfg().perk("drone_hunter").i("damage", 2)) : 1;
        hp = Math.max(0, hp - dmg);
        hits.merge(p.getUniqueId(), dmg, Integer::sum);
        participants.add(p.getUniqueId());
        world.spawnParticle(Particle.ELECTRIC_SPARK, pos, 12, 0.3, 0.3, 0.3, 0.2);
        world.playSound(pos, Sound.ENTITY_IRON_GOLEM_DAMAGE, 0.7f, 1.7f);
        setLabel(label, text());
        if (hp <= 0) scrapped();
    }

    private void scrapped() {
        world.spawnParticle(Particle.EXPLOSION, pos, 3, 0.3, 0.3, 0.3, 0);
        world.spawnParticle(Particle.LAVA, pos, 10, 0.3, 0.3, 0.3, 0);
        world.playSound(pos, Sound.ENTITY_GENERIC_EXPLODE, 0.9f, 1.3f);
        int minHits = Math.max(1, type.i("min-hits", 3));
        UUID top = null;
        int topHits = 0;
        for (var en : hits.entrySet()) {
            if (en.getValue() > topHits) {
                topHits = en.getValue();
                top = en.getKey();
            }
        }
        long xp = type.i("xp", 400);
        long[] range = type.range("tokens", 6, 12);
        int trials = type.i("scrap-trials", 3);
        double scrapChance = type.d("scrap-chance", 3.0);
        List<String> names = new ArrayList<>();
        for (var en : hits.entrySet()) {
            if (en.getValue() < minHits) continue;
            Player p = Bukkit.getPlayer(en.getKey());
            if (p == null) continue;
            names.add(p.getName());
            double bonus = host.manager().has(p, "drone_hunter") ? host.manager().cfg().perk("drone_hunter").d("reward-bonus", 0.5) : 0;
            if (en.getKey().equals(top)) bonus += type.d("top-bonus", 1.0);
            long tokens = host.manager().giveTokens(p, range, bonus, "mining:event");
            long gotXp = Math.round(xp * (1 + (host.manager().has(p, "drone_hunter") ? host.manager().cfg().perk("drone_hunter").d("reward-bonus", 0.5) : 0)));
            host.manager().addXp(p, gotXp);
            if (trials > 0) Services.find(ScrapService.class).ifPresent(s -> s.roll(p, ScrapService.MINING, trials, scrapChance));
            MiningData d = host.manager().data(en.getKey());
            if (d != null) d.dronesScrapped++;
            host.flash(p, "<#ff5a3c>Drone scrapped <gray>· <aqua>+" + Numbers.shortFormat(tokens) + " Tokens <gray>· <#c8743a>+" + gotXp + " Mining XP"
                    + (en.getKey().equals(top) ? " <#ffd23f>(most hits)" : ""));
        }
        String who = names.isEmpty() ? "" : " <gray>Salvage shared by <white>" + String.join(", ", names) + "</white>.";
        host.end(this, type.color() + "<bold>Drone scrapped!</bold>" + who, false);
    }

    @Override
    String description() {
        return "Station security is sweeping the pit and jamming drills. Hit it to scrap it: everyone with "
                + Math.max(1, type.i("min-hits", 3)) + "+ hits shares the salvage.";
    }

    @Override
    List<String> status(long now) {
        return List.of(type.color() + "✈ Patrol Drone <white>" + secondsLeft(now) + "s",
                "<gray>Hull <white>" + hp + "/" + maxHp + " <gray>· hit it!");
    }

    @Override String expiredMessage() { return "The patrol drone finishes its sweep and flies off."; }
}
