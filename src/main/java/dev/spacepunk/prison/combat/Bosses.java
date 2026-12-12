package dev.spacepunk.prison.combat;

import dev.spacepunk.prison.combat.CombatConfig.BossDef;
import dev.spacepunk.prison.combat.CombatConfig.MobDef;
import dev.spacepunk.prison.combat.CombatConfig.Phase;
import dev.spacepunk.prison.combat.Monsters.Bounds;
import dev.spacepunk.prison.combat.Monsters.Monster;
import dev.spacepunk.prison.util.Text;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

/**
 * Boss fights: zone bosses (group, summoned at an arena console), bounty targets (personal) and raid bosses. Each
 * fight has a boss bar for everyone nearby, a time limit, abilities on cooldowns with telegraphs you can dodge,
 * and health-threshold phases that add abilities or enrage the boss.
 */
final class Bosses {
    static final String ZONE = "zone", BOUNTY = "bounty", RAID = "raid";

    final class Fight {
        final String type;
        final BossDef def;
        final Monster boss;
        final Location center;
        final double radius;
        final BossBar bar;
        final Set<UUID> viewers = new HashSet<>();
        final long startedAt = System.currentTimeMillis();
        final Map<String, Integer> abilities = new LinkedHashMap<>();
        final Map<String, Long> ready = new HashMap<>();
        final List<Monster> adds = new ArrayList<>();
        final List<Monster> shieldAdds = new ArrayList<>();
        int phase;
        double enrage = 1.0;
        boolean shielded, over;
        long busyUntil, lastFighterSeen = System.currentTimeMillis(), lastHeal;
        String zoneId;
        UUID hunter;
        Consumer<Fight> onWin, onFail;
        Object owner;

        Fight(String type, BossDef def, Monster boss, Location center, double radius) {
            this.type = type;
            this.def = def;
            this.boss = boss;
            this.center = center;
            this.radius = radius;
            this.bar = BossBar.bossBar(Text.mm(def.name()), 1f, BOUNTY.equals(type) ? BossBar.Color.YELLOW : BossBar.Color.RED,
                    BossBar.Overlay.NOTCHED_10);
            abilities.putAll(def.abilities());
            long now = System.currentTimeMillis();
            for (var e : abilities.entrySet()) ready.put(e.getKey(), now + 3000L + ThreadLocalRandom.current().nextLong(e.getValue() * 500L + 1));
        }

        int secondsLeft() { return Math.max(0, def.timeLimit() - (int) ((System.currentTimeMillis() - startedAt) / 1000)); }

        int seconds() { return (int) ((System.currentTimeMillis() - startedAt) / 1000); }

        /** Players who count as fighting: near the boss, valid targets. */
        List<Player> fighters() {
            List<Player> out = new ArrayList<>();
            for (Player p : center.getWorld().getPlayers()) {
                if (p.getLocation().distanceSquared(center) > (radius + 4) * (radius + 4)) continue;
                if (!monsters().validTarget(boss, p)) continue;
                out.add(p);
            }
            return out;
        }
    }

    private final CombatModule module;
    private final NamespacedKey boltKey;
    private final List<Fight> fights = new ArrayList<>();

    Bosses(CombatModule module) {
        this.module = module;
        this.boltKey = new NamespacedKey(module.plugin(), "combat_bolt");
    }

    private Monsters monsters() { return module.monsters(); }

    List<Fight> fights() { return fights; }

    Fight fightOf(Monster m) {
        for (Fight f : fights) if (f.boss == m) return f;
        return null;
    }

    Fight fightInArena(String zoneId) {
        for (Fight f : fights) if (ZONE.equals(f.type) && zoneId.equals(f.zoneId)) return f;
        return null;
    }

    Fight bountyFight(UUID hunter) {
        for (Fight f : fights) if (BOUNTY.equals(f.type) && hunter.equals(f.hunter)) return f;
        return null;
    }

    NamespacedKey boltKey() { return boltKey; }

    // ------------------------------------------------------------------ start

    Fight start(String type, BossDef def, Location at, Location center, double radius, double healthMult, Bounds bounds) {
        Monster m = monsters().spawnBoss(def, at, BOUNTY.equals(type) ? "bounty" : RAID.equals(type) ? "raid_boss" : "boss", healthMult);
        if (m == null) return null;
        m.bounds = bounds;
        Fight f = new Fight(type, def, m, center, radius);
        m.owner = f;
        fights.add(f);
        at.getWorld().playSound(at, Sound.ENTITY_WITHER_SPAWN, 1.2f, 0.7f);
        return f;
    }

    // ------------------------------------------------------------------ tick (every 10 ticks)

    void tick() {
        long now = System.currentTimeMillis();
        Iterator<Fight> it = fights.iterator();
        List<Runnable> after = new ArrayList<>();
        while (it.hasNext()) {
            Fight f = it.next();
            if (f.over) {
                it.remove();
                continue;
            }
            LivingEntity e = f.boss.entity;
            if (!e.isValid() || e.isDead()) continue; // the death event ends it
            List<Player> fighters = f.fighters();
            if (!fighters.isEmpty()) f.lastFighterSeen = now;
            boolean timeout = f.secondsLeft() <= 0;
            boolean abandoned = now - f.lastFighterSeen > (BOUNTY.equals(f.type) ? 45_000 : 30_000);
            if (timeout || abandoned) {
                it.remove();
                after.add(() -> fail(f, timeout ? "time ran out" : "everyone left"));
                continue;
            }
            bar(f);
            phases(f);
            shield(f, now);
            f.adds.removeIf(a -> !a.entity.isValid() || a.entity.isDead());
            if (now >= f.busyUntil && !fighters.isEmpty()) {
                for (var a : f.abilities.entrySet()) {
                    if (now < f.ready.getOrDefault(a.getKey(), 0L)) continue;
                    double cd = a.getValue() / Math.max(1.0, f.enrage);
                    f.ready.put(a.getKey(), now + Math.round(cd * 1000));
                    f.busyUntil = now + 1800;
                    cast(f, a.getKey(), fighters);
                    break;
                }
            }
        }
        after.forEach(Runnable::run);
    }

    private void bar(Fight f) {
        Monster m = f.boss;
        float progress = (float) Math.max(0, Math.min(1, m.hpShare()));
        f.bar.progress(progress);
        String extra = f.shielded ? " <aqua>[SHIELDED]" : f.enrage > 1 ? " <red>[ENRAGED]" : "";
        int left = f.secondsLeft();
        f.bar.name(Text.mm(f.def.name() + extra + " <gray>· " + left / 60 + ":" + String.format("%02d", left % 60)));
        monsters().name(m);
        Set<UUID> now = new HashSet<>();
        for (Player p : f.center.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(f.center) > (f.radius + 12) * (f.radius + 12)) continue;
            if (f.hunter != null && !f.hunter.equals(p.getUniqueId())) continue;
            now.add(p.getUniqueId());
            if (f.viewers.add(p.getUniqueId())) p.showBossBar(f.bar);
        }
        for (UUID id : new ArrayList<>(f.viewers)) {
            if (now.contains(id)) continue;
            f.viewers.remove(id);
            Player p = Bukkit.getPlayer(id);
            if (p != null) p.hideBossBar(f.bar);
        }
    }

    private void hideBar(Fight f) {
        for (UUID id : f.viewers) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) p.hideBossBar(f.bar);
        }
        f.viewers.clear();
    }

    private void phases(Fight f) {
        List<Phase> ph = f.def.phases();
        while (f.phase < ph.size() && f.boss.hpShare() <= ph.get(f.phase).at()) {
            Phase p = ph.get(f.phase++);
            long now = System.currentTimeMillis();
            for (var a : p.add().entrySet()) {
                f.abilities.put(a.getKey(), a.getValue());
                f.ready.put(a.getKey(), now + 1500);
            }
            if (p.enrage() > 1) {
                f.enrage = Math.max(f.enrage, p.enrage());
                f.boss.damage = f.def.damage() * f.enrage;
                Monsters.attr(f.boss.entity, Attribute.MOVEMENT_SPEED, f.def.speed() * Math.min(1.4, f.enrage));
                tell(f, f.def.name() + " <red>is enraged!");
                f.center.getWorld().playSound(f.boss.entity.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 1.5f, 0.6f);
            }
            if (p.message() != null) tell(f, p.message());
        }
    }

    private void shield(Fight f, long now) {
        if (!f.shielded) return;
        f.shieldAdds.removeIf(a -> !a.entity.isValid() || a.entity.isDead());
        Location l = f.boss.entity.getLocation().add(0, f.boss.entity.getHeight() / 2, 0);
        l.getWorld().spawnParticle(Particle.DUST, l, 20, 0.9, 1.0, 0.9, 0, new Particle.DustOptions(Color.fromRGB(0x6fe3ff), 1.4f));
        if (f.shieldAdds.isEmpty()) {
            f.shielded = false;
            tell(f, "<aqua>The shield is down! <gray>Hit it now.");
            l.getWorld().playSound(l, Sound.BLOCK_BEACON_DEACTIVATE, 1.2f, 1.2f);
        }
    }

    void tell(Fight f, String mm) {
        for (UUID id : f.viewers) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) Text.send(p, mm);
        }
    }

    // ------------------------------------------------------------------ abilities

    private void cast(Fight f, String ability, List<Player> fighters) {
        switch (ability) {
            case "slam" -> slam(f);
            case "charge" -> charge(f, fighters);
            case "summon" -> summon(f, fighters.size(), false);
            case "emp" -> emp(f);
            case "laser" -> laser(f, fighters);
            case "barrage" -> barrage(f, fighters);
            case "shield" -> {
                if (!f.shielded) {
                    summon(f, fighters.size(), true);
                    if (!f.shieldAdds.isEmpty()) {
                        f.shielded = true;
                        tell(f, f.def.name() + " <aqua>raises a shield! <gray>Kill its guards to break it.");
                        f.boss.entity.getWorld().playSound(f.boss.entity.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1.4f, 0.8f);
                    }
                }
            }
            case "web" -> web(f);
            case "heal" -> heal(f);
            default -> { }
        }
    }

    private double hit(Fight f, double mult) { return f.def.damage() * f.enrage * mult; }

    /** Deals ability damage to a player from the boss (resists still apply; never lethal outside a knockout). */
    void abilityDamage(Fight f, Player p, double amount) {
        module.abilityHit(p, f.boss, amount);
    }

    private void slam(Fight f) {
        LivingEntity b = f.boss.entity;
        Location c = b.getLocation();
        double r = 6 + b.getWidth();
        ring(c, r, Particle.CRIT);
        c.getWorld().playSound(c, Sound.ENTITY_IRON_GOLEM_ATTACK, 1.5f, 0.5f);
        later(f, 20, () -> {
            Location now = b.getLocation();
            now.getWorld().spawnParticle(Particle.EXPLOSION, now, 6, r / 3, 0.2, r / 3, 0);
            now.getWorld().playSound(now, Sound.ENTITY_GENERIC_EXPLODE, 1.2f, 0.6f);
            for (Player p : f.fighters()) {
                if (p.getLocation().distanceSquared(now) > r * r || !dev.spacepunk.prison.util.PlayerMovement.grounded(p)) continue; // jump to dodge
                abilityDamage(f, p, hit(f, 1.2));
                Vector away = p.getLocation().toVector().subtract(now.toVector()).setY(0);
                if (away.lengthSquared() < 0.01) away = new Vector(1, 0, 0);
                p.setVelocity(away.normalize().multiply(1.1).setY(0.55));
            }
        });
    }

    private void charge(Fight f, List<Player> fighters) {
        if (fighters.isEmpty()) return;
        Player t = fighters.get(ThreadLocalRandom.current().nextInt(fighters.size()));
        LivingEntity b = f.boss.entity;
        b.getWorld().playSound(b.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 1.3f, 1.1f);
        b.getWorld().spawnParticle(Particle.ANGRY_VILLAGER, b.getLocation().add(0, b.getHeight(), 0), 6, 0.5, 0.3, 0.5, 0);
        later(f, 12, () -> {
            if (!t.isOnline() || !t.getWorld().equals(b.getWorld())) return;
            Vector d = t.getLocation().toVector().subtract(b.getLocation().toVector());
            double len = d.length();
            if (len < 0.5) return;
            b.setVelocity(d.normalize().multiply(Math.min(2.6, 0.6 + len * 0.18)).setY(0.45));
            later(f, 14, () -> {
                Location at = b.getLocation();
                at.getWorld().spawnParticle(Particle.EXPLOSION, at, 2, 0.4, 0.1, 0.4, 0);
                for (Player p : f.fighters()) {
                    if (p.getLocation().distanceSquared(at) <= 9) {
                        abilityDamage(f, p, hit(f, 1.5));
                        p.setVelocity(p.getLocation().toVector().subtract(at.toVector()).setY(0).normalize().multiply(0.9).setY(0.5));
                    }
                }
            });
        });
    }

    private void summon(Fight f, int fighters, boolean shield) {
        if (f.def.adds().isEmpty()) return;
        int alive = (int) f.adds.stream().filter(a -> a.entity.isValid()).count();
        int n = Math.min(12 - alive, (shield ? 3 : 2) + Math.max(0, fighters - 1));
        if (n <= 0) return;
        LivingEntity b = f.boss.entity;
        Location c = b.getLocation();
        c.getWorld().playSound(c, Sound.BLOCK_IRON_TRAPDOOR_OPEN, 1.4f, 0.5f);
        for (int i = 0; i < n; i++) {
            MobDef def = module.cfg().mobs.get(f.def.adds().get(ThreadLocalRandom.current().nextInt(f.def.adds().size())));
            if (def == null) continue;
            double ang = ThreadLocalRandom.current().nextDouble(Math.PI * 2), dist = 3 + ThreadLocalRandom.current().nextDouble(3);
            Location at = c.clone().add(Math.cos(ang) * dist, 0.2, Math.sin(ang) * dist);
            if (!at.getBlock().isPassable() || !at.clone().add(0, 1, 0).getBlock().isPassable()) at = c.clone().add(0, 0.2, 0);
            Monster a = monsters().spawnMob(def, at, "add", BOUNTY.equals(f.type) ? 1.0 : 1.0 + 0.3 * Math.max(0, fighters - 1), f.enrage, 1.0);
            if (a == null) continue;
            a.bounds = f.boss.bounds;
            a.hunter = f.hunter;
            a.zone = f.boss.zone;
            a.owner = f.owner != null ? f.owner : f;
            a.rewardMult = 0.25;
            f.adds.add(a);
            if (shield) {
                a.entity.setGlowing(true);
                f.shieldAdds.add(a);
            }
            at.getWorld().spawnParticle(Particle.LARGE_SMOKE, at, 10, 0.3, 0.5, 0.3, 0.02);
        }
    }

    private void emp(Fight f) {
        LivingEntity b = f.boss.entity;
        Location c = b.getLocation();
        b.setGlowing(true);
        c.getWorld().playSound(c, Sound.BLOCK_BEACON_POWER_SELECT, 1.6f, 0.5f);
        for (int i = 0; i < 3; i++) {
            int delay = i * 10;
            later(f, delay, () -> b.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, b.getLocation().add(0, b.getHeight() / 2, 0), 60, 1.5, 1.5, 1.5, 0.2));
        }
        later(f, 32, () -> {
            if (!"elite".equals(f.boss.kind)) b.setGlowing(f.shielded);
            Location now = b.getLocation();
            now.getWorld().playSound(now, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 1.0f, 1.6f);
            ring(now, f.radius * 0.8, Particle.ELECTRIC_SPARK);
            for (Player p : f.fighters()) {
                // Hiding behind a pillar (no line of sight) blocks the pulse.
                if (!p.hasLineOfSight(b)) continue;
                abilityDamage(f, p, hit(f, 0.8));
                p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 60, 1, false, true));
            }
        });
    }

    private void laser(Fight f, List<Player> fighters) {
        if (fighters.isEmpty()) return;
        Player t = fighters.get(ThreadLocalRandom.current().nextInt(fighters.size()));
        LivingEntity b = f.boss.entity;
        Location from = b.getEyeLocation();
        Vector dir = t.getLocation().add(0, 1, 0).toVector().subtract(from.toVector());
        if (dir.lengthSquared() < 0.01) return;
        dir.normalize();
        double len = Math.max(8, f.radius * 2);
        Particle.DustOptions warn = new Particle.DustOptions(Color.fromRGB(0xff3020), 0.8f);
        b.getWorld().playSound(from, Sound.BLOCK_BEACON_AMBIENT, 1.6f, 1.8f);
        for (int k = 0; k < 4; k++) {
            later(f, k * 6, () -> {
                for (double d = 1; d < len; d += 0.8) from.getWorld().spawnParticle(Particle.DUST, from.clone().add(dir.clone().multiply(d)), 1, 0, 0, 0, 0, warn);
            });
        }
        later(f, 26, () -> {
            Particle.DustOptions beam = new Particle.DustOptions(Color.fromRGB(0xffe0a0), 1.6f);
            for (double d = 1; d < len; d += 0.5) from.getWorld().spawnParticle(Particle.DUST, from.clone().add(dir.clone().multiply(d)), 2, 0.05, 0.05, 0.05, 0, beam);
            from.getWorld().playSound(from, Sound.ENTITY_GUARDIAN_ATTACK, 1.5f, 1.4f);
            for (Player p : f.fighters()) {
                Vector rel = p.getLocation().add(0, 1, 0).toVector().subtract(from.toVector());
                double along = rel.dot(dir);
                if (along < 0 || along > len) continue;
                double off = rel.clone().subtract(dir.clone().multiply(along)).length();
                if (off <= 1.3) abilityDamage(f, p, hit(f, 1.7));
            }
        });
    }

    private void barrage(Fight f, List<Player> fighters) {
        LivingEntity b = f.boss.entity;
        b.getWorld().playSound(b.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1.4f, 0.7f);
        for (int i = 0; i < 6; i++) {
            int k = i;
            later(f, i * 4, () -> {
                if (fighters.isEmpty() || !b.isValid()) return;
                Player t = fighters.get(k % fighters.size());
                if (!t.isOnline()) return;
                Location from = b.getEyeLocation();
                Vector v = t.getLocation().add(0, 1, 0).toVector().subtract(from.toVector());
                if (v.lengthSquared() < 0.01) return;
                v.normalize().add(new Vector(ThreadLocalRandom.current().nextDouble(-0.08, 0.08), 0.04, ThreadLocalRandom.current().nextDouble(-0.08, 0.08)));
                Snowball s = b.getWorld().spawn(from.add(v.clone().multiply(0.8)), Snowball.class, sb -> {
                    sb.setItem(new ItemStack(org.bukkit.Material.FIRE_CHARGE));
                    sb.setShooter(b);
                    sb.setPersistent(false);
                    sb.getPersistentDataContainer().set(boltKey, PersistentDataType.DOUBLE, hit(f, 0.6));
                });
                s.setVelocity(v.multiply(1.3));
            });
        }
    }

    private void web(Fight f) {
        LivingEntity b = f.boss.entity;
        b.getWorld().playSound(b.getLocation(), Sound.ENTITY_SPIDER_AMBIENT, 1.6f, 0.5f);
        for (Player p : f.fighters()) {
            if (p.getLocation().distanceSquared(b.getLocation()) > 14 * 14) continue;
            p.getWorld().spawnParticle(Particle.BLOCK, p.getLocation().add(0, 1, 0), 30, 0.4, 0.6, 0.4, 0, org.bukkit.Material.COBWEB.createBlockData());
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 50, 3, false, true));
            abilityDamage(f, p, hit(f, 0.4));
        }
        tell(f, "<gray>You're tangled in webbing!");
    }

    private void heal(Fight f) {
        long now = System.currentTimeMillis();
        if (now - f.lastHeal < 20_000) return;
        f.lastHeal = now;
        LivingEntity b = f.boss.entity;
        double max = Monsters.maxHealth(b);
        b.setHealth(Math.min(max, b.getHealth() + max * 0.08));
        b.getWorld().spawnParticle(Particle.HEART, b.getLocation().add(0, b.getHeight(), 0), 8, 0.8, 0.4, 0.8, 0);
        tell(f, f.def.name() + " <green>repairs itself!");
    }

    private void ring(Location c, double r, Particle p) {
        for (double a = 0; a < Math.PI * 2; a += Math.PI / Math.max(12, r * 4)) {
            c.getWorld().spawnParticle(p, c.clone().add(Math.cos(a) * r, 0.2, Math.sin(a) * r), 1, 0, 0, 0, 0);
        }
    }

    private void later(Fight f, int ticks, Runnable r) {
        Bukkit.getScheduler().runTaskLater(module.plugin(), () -> {
            if (!f.over && f.boss.entity.isValid() && !f.boss.entity.isDead()) r.run();
        }, Math.max(1, ticks));
    }

    // ------------------------------------------------------------------ end

    /** Called from the death listener when a boss monster dies. */
    void died(Monster m) {
        Fight f = fightOf(m);
        if (f == null || f.over) return;
        f.over = true;
        hideBar(f);
        for (Monster a : f.adds) monsters().remove(a);
        fights.remove(f);
        if (f.onWin != null) f.onWin.accept(f);
    }

    void fail(Fight f, String why) {
        if (f.over && !fights.contains(f)) {
            // already removed by tick
        }
        f.over = true;
        hideBar(f);
        fights.remove(f);
        Location at = f.boss.entity.getLocation();
        if (f.boss.entity.isValid()) {
            at.getWorld().spawnParticle(Particle.LARGE_SMOKE, at.add(0, 1, 0), 40, 0.8, 1, 0.8, 0.05);
            monsters().remove(f.boss);
        }
        for (Monster a : f.adds) monsters().remove(a);
        tell(f, f.def.name() + " <gray>withdraws: " + why + ".");
        if (f.onFail != null) f.onFail.accept(f);
    }

    void stopAll() {
        for (Fight f : new ArrayList<>(fights)) {
            f.over = true;
            hideBar(f);
            monsters().remove(f.boss);
            for (Monster a : f.adds) monsters().remove(a);
        }
        fights.clear();
    }

    /** Ranked fighters by damage share: uuid -> share (0..1). */
    static List<Map.Entry<UUID, Double>> shares(Monster boss) {
        double total = 0;
        for (double v : boss.damageBy.values()) total += v;
        List<Map.Entry<UUID, Double>> out = new ArrayList<>();
        if (total <= 0) return out;
        for (var e : boss.damageBy.entrySet()) out.add(Map.entry(e.getKey(), e.getValue() / total));
        out.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        return out;
    }

    boolean isBolt(org.bukkit.entity.Entity e) {
        return e.getPersistentDataContainer().has(boltKey, PersistentDataType.DOUBLE);
    }

    double boltDamage(org.bukkit.entity.Entity e) {
        Double d = e.getPersistentDataContainer().get(boltKey, PersistentDataType.DOUBLE);
        return d == null ? 0 : d;
    }

    /** Makes sure a mob aims somewhere sensible after a charge (vanilla AI sometimes drops targets mid-air). */
    static void aim(Monster m, Player p) {
        if (m.entity instanceof Mob mob && p != null) mob.setTarget(p);
    }
}
