package dev.spacepunk.prison.mining;

import dev.spacepunk.prison.api.DrillService;
import dev.spacepunk.prison.api.MineService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.util.Numbers;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Gas Leak: ruptured valves on the walkway vent gas over the pit. While it's out, hand mining heats drills faster.
 * Players seal valves by right-clicking them; sealing them all in time gives the mine clean air (bonus ore).
 */
final class GasLeak extends MineEvent {
    private static final Particle.DustOptions GAS = new Particle.DustOptions(Color.fromRGB(150, 210, 70), 2.2f);

    private final class Valve {
        final Location spot;
        final BlockDisplay model;
        final Interaction box;
        final TextDisplay label;
        int turnsLeft;
        final Set<UUID> helpers = new LinkedHashSet<>();

        Valve(Location spot, int turns) {
            this.spot = spot;
            this.turnsLeft = turns;
            model = blockModel(spot, Material.LIGHTNING_ROD, 0.9f, Color.fromRGB(150, 210, 70));
            box = hitbox(spot.clone().add(0.5, 0, 0.5), 1.1f, 1.2f);
            label = label(spot.clone().add(0.5, 1.6, 0.5), text());
        }

        String text() {
            return "<#9cf27a><bold>RUPTURED VALVE</bold>\n<gray>Right-click to seal · <white>" + turnsLeft + "</white> turns";
        }
    }

    private final List<Valve> valves = new ArrayList<>();
    private final Map<UUID, Long> lastTurn = new HashMap<>();
    private int sealed;
    private boolean cleanAir;

    GasLeak(MineEvents host, MineService.MineInfo mine, MiningConfig.EventType type) {
        super(host, mine, type);
    }

    @Override
    boolean start() {
        int count = Math.max(1, type.i("valves", 3));
        int turns = Math.max(1, type.i("turns", 4));
        ThreadLocalRandom r = ThreadLocalRandom.current();
        int y = maxY + 1;
        List<Location> spots = new ArrayList<>();
        for (int tries = 0; tries < count * 10 && spots.size() < count; tries++) {
            int side = r.nextInt(4);
            int x, z;
            switch (side) {
                case 0 -> { x = r.nextInt(minX + 1, maxX); z = minZ - 2; }
                case 1 -> { x = r.nextInt(minX + 1, maxX); z = maxZ + 2; }
                case 2 -> { x = minX - 2; z = r.nextInt(minZ + 1, maxZ); }
                default -> { x = maxX + 2; z = r.nextInt(minZ + 1, maxZ); }
            }
            Location l = new Location(world, x, y, z);
            if (!l.getBlock().getType().isAir() || l.getBlock().getRelative(0, -1, 0).getType().isAir()) continue;
            if (spots.stream().anyMatch(o -> o.distanceSquared(l) < 36)) continue;
            spots.add(l);
        }
        if (spots.isEmpty()) return false;
        for (Location l : spots) valves.add(new Valve(l, turns));
        endsAt = System.currentTimeMillis() + type.i("duration", 120) * 1000L;
        return true;
    }

    @Override
    void second(long now) {
        if (cleanAir) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i = 0; i < 30; i++) {
            Location l = new Location(world, r.nextDouble(minX, maxX + 1), r.nextDouble(maxY - 3, maxY + 5), r.nextDouble(minZ, maxZ + 1));
            world.spawnParticle(Particle.DUST, l, 2, 0.6, 0.4, 0.6, 0, GAS);
        }
        for (Valve v : valves) {
            if (v.turnsLeft <= 0) continue;
            Location top = v.spot.clone().add(0.5, 1.1, 0.5);
            world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, top, 3, 0.1, 0.1, 0.1, 0.03);
            world.spawnParticle(Particle.DUST, top, 6, 0.3, 0.4, 0.3, 0, GAS);
            if ((now / 1000) % 3 == 0) world.playSound(top, Sound.BLOCK_FIRE_EXTINGUISH, 0.5f, 0.6f);
        }
    }

    @Override
    void onHandMine(Player p, int blocks) {
        if (cleanAir || host.manager().has(p, "respirator")) return;
        double heat = type.d("heat-per-block", 0.004) * blocks;
        Services.find(DrillService.class).ifPresent(d -> d.addHeat(p, heat));
    }

    @Override
    void click(Player p, Entity e, boolean attack) {
        if (cleanAir) return;
        Valve v = null;
        for (Valve x : valves) if (x.box.equals(e) || x.model.equals(e) || x.label.equals(e)) v = x;
        if (v == null || v.turnsLeft <= 0) return;
        long now = System.currentTimeMillis();
        Long last = lastTurn.get(p.getUniqueId());
        if (last != null && now - last < 350) return;
        lastTurn.put(p.getUniqueId(), now);
        participants.add(p.getUniqueId());
        v.helpers.add(p.getUniqueId());
        v.turnsLeft--;
        world.playSound(v.spot, Sound.BLOCK_IRON_TRAPDOOR_CLOSE, 0.9f, 0.6f + 0.15f * v.turnsLeft);
        if (v.turnsLeft > 0) {
            setLabel(v.label, v.text());
            return;
        }
        seal(v);
    }

    private void seal(Valve v) {
        sealed++;
        world.playSound(v.spot, Sound.BLOCK_FIRE_EXTINGUISH, 1f, 1.4f);
        world.spawnParticle(Particle.CLOUD, v.spot.clone().add(0.5, 1, 0.5), 12, 0.3, 0.3, 0.3, 0.02);
        for (Entity en : List.of(v.model, v.box, v.label)) {
            host.forget(en);
            en.remove();
            entities.remove(en);
        }
        long xp = type.i("seal-xp", 150);
        long[] range = type.range("seal-tokens", 3, 6);
        for (UUID id : v.helpers) {
            Player h = org.bukkit.Bukkit.getPlayer(id);
            if (h == null) continue;
            double bonus = host.manager().has(h, "respirator") ? host.manager().cfg().perk("respirator").d("reward-bonus", 0.5) : 0;
            long tokens = host.manager().giveTokens(h, range, bonus, "mining:event");
            host.manager().addXp(h, xp * (1 + bonus));
            MiningData d = host.manager().data(id);
            if (d != null) d.valvesSealed++;
            host.flash(h, "<#9cf27a>Valve sealed <gray>· <aqua>+" + Numbers.shortFormat(tokens) + " Tokens <gray>· <#c8743a>+"
                    + Math.round(xp * (1 + bonus)) + " Mining XP");
        }
        if (sealed >= valves.size()) {
            cleanAir = true;
            int secs = type.i("clean-air-seconds", 60);
            endsAt = System.currentTimeMillis() + secs * 1000L;
            host.announce(mine, type.color() + "<bold>All valves sealed!</bold> <gray>Clean air: <white>+"
                    + MiningManager.pct(type.d("clean-air-yield", 0.25)) + " ore</white> for " + secs + "s.");
            for (Player p : room()) p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.7f, 1.3f);
        } else {
            host.announce(mine, type.color() + "Valve sealed <gray>(" + sealed + "/" + valves.size() + "). Keep going!");
        }
    }

    @Override
    double yieldBonus(Player p) { return cleanAir ? type.d("clean-air-yield", 0.25) : 0; }

    @Override
    String description() {
        return valves.size() + " valves ruptured on the walkway. Gas heats your drill as you mine: right-click the valves to seal them.";
    }

    @Override
    List<String> status(long now) {
        if (cleanAir) return List.of(type.color() + "✔ Clean air <white>" + secondsLeft(now) + "s",
                "<gray>+" + MiningManager.pct(type.d("clean-air-yield", 0.25)) + " ore");
        return List.of(type.color() + "☁ Gas Leak <white>" + secondsLeft(now) + "s",
                "<gray>Valves sealed <white>" + sealed + "/" + valves.size());
    }

    @Override
    String expiredMessage() {
        return cleanAir ? "Clean air is over. Back to the usual station fumes." : "The gas vents out on its own. Nobody sealed every valve in time.";
    }
}
