package dev.spacepunk.prison.combat;

import dev.spacepunk.prison.combat.CombatConfig.MobDef;
import dev.spacepunk.prison.combat.CombatConfig.ZoneDef;
import dev.spacepunk.prison.combat.CombatWorld.Box;
import dev.spacepunk.prison.combat.Monsters.Bounds;
import dev.spacepunk.prison.combat.Monsters.Monster;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The open hull sections: keeps each infested hall stocked while players are in it (more players, more monsters),
 * clears it out when nobody has been around for a minute, and promotes the odd spawn to an Elite.
 */
final class Zones {
    private final CombatModule module;

    Zones(CombatModule module) { this.module = module; }

    Bounds hallBounds(ZoneDef z) {
        CombatWorld w = module.world();
        Box b = w.hall(z);
        int pad = module.cfg().leashPadding;
        return new Bounds() {
            @Override public boolean contains(Location l) {
                return w.isHulls(l.getWorld()) && b.contains(l, pad) && l.getY() > module.cfg().baseY - 4
                        && l.getY() < module.cfg().baseY + z.height() + 2;
            }

            @Override public Location home() {
                Location at = w.randomHallSpot(z, List.of(), 0);
                return at != null ? at : new Location(w.world(), b.cx() + 0.5, module.cfg().baseY, b.cz() + 0.5);
            }
        };
    }

    /** Every 2 seconds. */
    void tick() {
        CombatWorld w = module.world();
        if (w.world() == null) return;
        CombatConfig cfg = module.cfg();
        long now = System.currentTimeMillis();
        for (ZoneDef z : cfg.zones.values()) {
            List<Location> players = new ArrayList<>();
            for (Player p : w.world().getPlayers()) {
                if (w.hall(z).contains(p.getLocation(), 6) || w.airlock(z).contains(p.getLocation(), 1)) players.add(p.getLocation());
            }
            String id = z.id();
            if (players.isEmpty()) {
                module.monsters().removeIf(m -> id.equals(m.zone) && m.owner == null && m.hunter == null && now - m.lastPlayerSeen > 60_000);
                continue;
            }
            int alive = module.monsters().count(m -> id.equals(m.zone) && m.owner == null && m.hunter == null);
            int cap = Math.min(cfg.maxMobs, cfg.baseMobs + cfg.perPlayer * (players.size() - 1));
            int n = Math.min(cfg.perCycle, cap - alive);
            for (int i = 0; i < n; i++) spawnOne(z, players);
        }
    }

    private void spawnOne(ZoneDef z, List<Location> players) {
        String mobId = CombatManager.weighted(z.mobs());
        MobDef def = mobId == null ? null : module.cfg().mobs.get(mobId);
        if (def == null) return;
        Location at = module.world().randomHallSpot(z, players, module.cfg().minPlayerDistance);
        if (at == null) return;
        boolean elite = ThreadLocalRandom.current().nextDouble() < module.cfg().eliteChance;
        Monster m = elite
                ? module.monsters().spawnMob(def, at, "elite", 3.0, 1.5, 1.05)
                : module.monsters().spawnMob(def, at, "mob", 1.0, 1.0, 1.0);
        if (m == null) return;
        m.zone = z.id();
        m.bounds = hallBounds(z);
        at.getWorld().spawnParticle(org.bukkit.Particle.LARGE_SMOKE, at.clone().add(0, 0.5, 0), 6, 0.3, 0.4, 0.3, 0.01);
    }
}
