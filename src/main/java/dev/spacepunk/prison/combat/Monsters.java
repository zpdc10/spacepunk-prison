package dev.spacepunk.prison.combat;

import dev.spacepunk.prison.combat.CombatConfig.BossDef;
import dev.spacepunk.prison.combat.CombatConfig.MobDef;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.MagmaCube;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Slime;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Every live hull monster: spawning (with robot heads, dyed plating and scaled stats), the registry, and the
 * once-a-second upkeep (aim at the nearest fighter, stay inside its bounds, refresh the health tag).
 *
 * Health above {@link #REAL_HP_CAP} is virtual: the entity carries at most that much real health and incoming damage
 * is divided by {@link Monster#hpScale}, so a 18,000 HP boss works on any server's attribute limits.
 */
final class Monsters {
    static final double REAL_HP_CAP = 1000;

    /** Where a monster may roam; it is put back at home if it leaves. */
    interface Bounds {
        boolean contains(Location l);
        Location home();
    }

    static final class Monster {
        final LivingEntity entity;
        final String id;          // mob id or boss id
        final String name;        // MiniMessage name
        final String family;      // threat family or "boss"
        final String kind;        // mob, elite, add, boss, bounty, raid_boss, raid
        final int level;
        final double maxHp, hpScale;
        double damage;
        final double armorPoints;
        final MobDef mob;         // null for bosses
        final BossDef boss;       // null for mobs
        String zone;              // zone id, "raid", "arena:<zone>" or "bounty"
        Bounds bounds;
        UUID hunter;              // bounty: only this player may hurt it / be hunted
        Object owner;             // the raid run or boss fight that spawned it, if any
        double rewardMult = 1.0;
        long lastPlayerSeen = System.currentTimeMillis();
        final Map<UUID, Double> damageBy = new HashMap<>();

        Monster(LivingEntity entity, String id, String name, String family, String kind, int level, double maxHp,
                double damage, double armorPoints, MobDef mob, BossDef boss) {
            this.entity = entity;
            this.id = id;
            this.name = name;
            this.family = family;
            this.kind = kind;
            this.level = level;
            this.maxHp = maxHp;
            this.hpScale = Math.max(1.0, maxHp / REAL_HP_CAP);
            this.damage = damage;
            this.armorPoints = armorPoints;
            this.mob = mob;
            this.boss = boss;
        }

        double hp() { return Math.max(0, entity.getHealth()) * hpScale; }

        double hpShare() { return maxHp <= 0 ? 0 : Math.min(1, hp() / maxHp); }

        boolean elite() { return "elite".equals(kind); }

        boolean isBoss() { return boss != null; }
    }

    private final CombatModule module;
    private final NamespacedKey key;
    private final Map<UUID, Monster> live = new HashMap<>();

    Monsters(CombatModule module, Plugin plugin) {
        this.module = module;
        this.key = new NamespacedKey(plugin, "combat_monster");
    }

    Monster of(Entity e) { return e == null ? null : live.get(e.getUniqueId()); }

    Collection<Monster> all() { return live.values(); }

    int count(Predicate<Monster> p) {
        int n = 0;
        for (Monster m : live.values()) if (p.test(m)) n++;
        return n;
    }

    List<Monster> where(Predicate<Monster> p) {
        List<Monster> out = new ArrayList<>();
        for (Monster m : live.values()) if (p.test(m)) out.add(m);
        return out;
    }

    // ------------------------------------------------------------------ spawning

    /** Spawns a regular monster. healthMult/damageMult/speedMult come from elites, raid party size and modifiers. */
    Monster spawnMob(MobDef def, Location at, String kind, double healthMult, double damageMult, double speedMult) {
        double hp = def.health() * healthMult;
        LivingEntity e = create(def.entity(), at, def.size(), hp, def.speed() * speedMult, def.scale() * ("elite".equals(kind) ? 1.15 : 1.0));
        if (e == null) return null;
        dress(e, def.head(), def.armor(), def.hand(), def.offhand());
        Monster m = new Monster(e, def.id(), def.name(), def.family(), kind, def.level(), hp, def.damage() * damageMult,
                def.armorPoints(), def, null);
        if ("elite".equals(kind)) {
            e.setGlowing(true);
            m.rewardMult = 4.0;
        }
        register(m);
        return m;
    }

    /** Spawns a boss or bounty target. */
    Monster spawnBoss(BossDef def, Location at, String kind, double healthMult) {
        double hp = def.health() * healthMult;
        LivingEntity e = create(def.entity(), at, def.size(), hp, def.speed(), def.scale());
        if (e == null) return null;
        dress(e, def.head(), def.armor(), def.hand(), null);
        attr(e, Attribute.KNOCKBACK_RESISTANCE, 0.85);
        attr(e, Attribute.FOLLOW_RANGE, 48);
        Monster m = new Monster(e, def.id(), def.name(), "boss", kind, 0, hp, def.damage(), 0, null, def);
        register(m);
        at.getWorld().spawnParticle(Particle.EXPLOSION, at.clone().add(0, 1, 0), 3, 0.6, 0.6, 0.6, 0);
        return m;
    }

    private LivingEntity create(EntityType type, Location at, int size, double hp, double speed, double scale) {
        LivingEntity e;
        try {
            e = (LivingEntity) at.getWorld().spawnEntity(at, type);
        } catch (RuntimeException ex) {
            module.plugin().getLogger().warning("[combat] could not spawn " + type + ": " + ex.getMessage());
            return null;
        }
        if (e instanceof MagmaCube mc) mc.setSize(Math.max(1, size));
        else if (e instanceof Slime s) s.setSize(Math.max(1, size));
        if (e instanceof Ageable a) a.setAdult();
        if (e instanceof Zombie z) z.setShouldBurnInDay(false);
        if (e instanceof Creeper c) {
            c.setMaxFuseTicks(30);
            c.setExplosionRadius(0);
        }
        double real = Math.min(hp, REAL_HP_CAP);
        attr(e, Attribute.MAX_HEALTH, real);
        e.setHealth(Math.min(real, maxHealth(e)));
        attr(e, Attribute.MOVEMENT_SPEED, speed);
        attr(e, Attribute.SCALE, scale);
        attr(e, Attribute.ARMOR, 0);
        attr(e, Attribute.FOLLOW_RANGE, 32);
        if (e instanceof org.bukkit.entity.Mob mob) mob.setPersistenceRequired(true);
        e.setPersistent(false);
        e.setCanPickupItems(false);
        e.setCustomNameVisible(true);
        e.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        return e;
    }

    private void register(Monster m) {
        live.put(m.entity.getUniqueId(), m);
        name(m);
    }

    private static void dress(LivingEntity e, Material head, Color armor, Material hand, Material offhand) {
        EntityEquipment eq = e.getEquipment();
        if (eq == null) return;
        eq.clear();
        if (head != null) eq.setHelmet(new ItemStack(head));
        if (armor != null) {
            eq.setChestplate(dyed(Material.LEATHER_CHESTPLATE, armor));
            eq.setLeggings(dyed(Material.LEATHER_LEGGINGS, armor));
            eq.setBoots(dyed(Material.LEATHER_BOOTS, armor));
        }
        if (hand != null) eq.setItemInMainHand(new ItemStack(hand));
        if (offhand != null) eq.setItemInOffHand(new ItemStack(offhand));
        eq.setHelmetDropChance(0);
        eq.setChestplateDropChance(0);
        eq.setLeggingsDropChance(0);
        eq.setBootsDropChance(0);
        eq.setItemInMainHandDropChance(0);
        eq.setItemInOffHandDropChance(0);
    }

    private static ItemStack dyed(Material m, Color c) {
        ItemStack it = new ItemStack(m);
        if (it.getItemMeta() instanceof LeatherArmorMeta lm) {
            lm.setColor(c);
            it.setItemMeta(lm);
        }
        return it;
    }

    static void attr(LivingEntity e, Attribute a, double v) {
        AttributeInstance i = e.getAttribute(a);
        if (i != null) i.setBaseValue(v);
    }

    static double maxHealth(LivingEntity e) {
        AttributeInstance i = e.getAttribute(Attribute.MAX_HEALTH);
        return i == null ? 20 : i.getValue();
    }

    void name(Monster m) {
        String lvl = m.isBoss() ? "" : " <gray>[Lv " + m.level + "]";
        String tag = m.elite() ? "<#ffd23f>★ Elite " : m.isBoss() ? "<#ff5a3c>☠ " : "";
        m.entity.customName(Text.mm(tag + "<white>" + m.name + lvl + " <red>❤ "
                + Numbers.shortFormat(Math.round(Math.ceil(m.hp()))) + "/" + Numbers.shortFormat(Math.round(m.maxHp))));
    }

    // ------------------------------------------------------------------ upkeep

    /** Once a second: forget dead monsters, keep them inside their bounds, aim at the nearest fighter. */
    void tick() {
        long now = System.currentTimeMillis();
        Iterator<Monster> it = live.values().iterator();
        while (it.hasNext()) {
            Monster m = it.next();
            LivingEntity e = m.entity;
            if (!e.isValid() || e.isDead()) {
                it.remove();
                continue;
            }
            if (m.bounds != null && !m.bounds.contains(e.getLocation())) {
                Location home = m.bounds.home();
                if (home != null) {
                    e.teleport(home);
                    if (e instanceof Mob mob) mob.setTarget(null);
                }
            }
            Player target = nearestTarget(m, 28);
            if (target != null) m.lastPlayerSeen = now;
            if (e instanceof Mob mob) {
                LivingEntity cur = mob.getTarget();
                boolean bad = cur == null || !(cur instanceof Player cp) || !validTarget(m, cp)
                        || cur.getLocation().distanceSquared(e.getLocation()) > 30 * 30;
                if (bad || (target != null && cur != target && cur.getLocation().distanceSquared(e.getLocation())
                        > target.getLocation().distanceSquared(e.getLocation()) + 36)) {
                    mob.setTarget(target);
                }
            }
        }
    }

    /** Players this monster may attack: in the same world, not safe (airlock), not spectating, its hunter if a bounty. */
    boolean validTarget(Monster m, Player p) {
        if (p == null || !p.isOnline() || p.isDead()) return false;
        if (p.getGameMode() == GameMode.SPECTATOR || p.getGameMode() == GameMode.CREATIVE) return false;
        if (!p.getWorld().equals(m.entity.getWorld())) return false;
        if (m.hunter != null && !m.hunter.equals(p.getUniqueId())) return false;
        return !module.safeSpot(p.getLocation());
    }

    Player nearestTarget(Monster m, double range) {
        Player best = null;
        double bestD = range * range;
        Location here = m.entity.getLocation();
        for (Player p : m.entity.getWorld().getPlayers()) {
            if (!validTarget(m, p)) continue;
            double d = p.getLocation().distanceSquared(here);
            if (d < bestD) {
                bestD = d;
                best = p;
            }
        }
        return best;
    }

    void remove(Monster m) {
        live.remove(m.entity.getUniqueId());
        if (m.entity.isValid()) m.entity.remove();
    }

    void removeIf(Predicate<Monster> p) {
        Iterator<Monster> it = live.values().iterator();
        while (it.hasNext()) {
            Monster m = it.next();
            if (p.test(m)) {
                it.remove();
                if (m.entity.isValid()) m.entity.remove();
            }
        }
    }

    void removeAll() {
        for (Monster m : live.values()) if (m.entity.isValid()) m.entity.remove();
        live.clear();
        // Leftovers from a crash
        var w = module.world().world();
        if (w != null) for (Entity e : w.getEntities()) if (e.getPersistentDataContainer().has(key, PersistentDataType.BYTE)) e.remove();
    }

    void forget(Entity e) { live.remove(e.getUniqueId()); }

    boolean tagged(Entity e) { return e.getPersistentDataContainer().has(key, PersistentDataType.BYTE); }
}
