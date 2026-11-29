package dev.spacepunk.prison.melee;

import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.api.CombatService;
import dev.spacepunk.prison.api.GangService;
import dev.spacepunk.prison.api.HudService;
import dev.spacepunk.prison.api.MeleeService;
import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.Perks;
import dev.spacepunk.prison.api.ScrapDrops;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.UndercroftService;
import dev.spacepunk.prison.api.event.MeleeHitEvent;
import dev.spacepunk.prison.melee.MeleeConfig.Effect;
import dev.spacepunk.prison.melee.MeleeItems.State;
import dev.spacepunk.prison.melee.MeleeItems.Stats;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Melee combat rules: hit modifiers, traits, abilities, damage over time, the ability HUD and kill rewards.
 * Implements {@link MeleeService}. Everything only touches players inside Undercroft PvP rings and combat monsters.
 */
final class MeleeManager implements MeleeService {
    /** An ability that changes the next hit ("bash", "slip", "overcharge"). */
    record Armed(String type, long until) {}

    /** What the LOW damage handler decided, read by the MONITOR handler of the same event. */
    record HitCtx(Object event, Player attacker, LivingEntity target, State state, Stats stats, boolean monster,
                  boolean full, double damage, Armed armed) {}

    record Hit(String weapon, long at) {}

    /** Bleed stacks and burn on one target. */
    static final class Dot {
        UUID attacker;
        LivingEntity target;
        int stacks;
        double bleedDps, burnDps, pveMult = 1;
        long bleedUntil, burnUntil;
    }

    private final SpacepunkPrison plugin;
    private MeleeConfig cfg;
    private final MeleeItems items;
    private final NamespacedKey anchorKey;

    final Map<UUID, Float> charge = new HashMap<>();
    private final Map<UUID, Armed> armed = new HashMap<>();
    private final Map<UUID, Long> revUntil = new HashMap<>(), anchorUntil = new HashMap<>(), slamReady = new HashMap<>();
    private final Map<UUID, Double> anchorResist = new HashMap<>();
    private final Map<UUID, Long> staticReady = new HashMap<>();
    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();
    private final Map<UUID, Dot> dots = new HashMap<>();
    private final Map<UUID, Hit> lastHits = new HashMap<>();
    private final Set<UUID> hudShown = new HashSet<>();

    /** True while this module applies its own damage (abilities, traits, damage over time). */
    boolean applying;
    /** Set by the MONITOR handler when damage we applied went through. */
    boolean appliedOk;
    HitCtx pending;

    MeleeManager(SpacepunkPrison plugin, MeleeConfig cfg, MeleeItems items) {
        this.plugin = plugin;
        this.cfg = cfg;
        this.items = items;
        this.anchorKey = new NamespacedKey(plugin, "melee_anchor");
    }

    void config(MeleeConfig cfg) {
        this.cfg = cfg;
        items.config(cfg);
    }

    MeleeConfig cfg() { return cfg; }
    MeleeItems items() { return items; }
    SpacepunkPrison plugin() { return plugin; }

    // ------------------------------------------------------------------ MeleeService

    @Override public List<String> weaponIds() { return List.copyOf(cfg.weapons.keySet()); }

    @Override
    public String weaponName(String weaponId) {
        var d = cfg.weapons.get(weaponId);
        return d == null ? weaponId : d.name();
    }

    @Override public Optional<ItemStack> createWeapon(String weaponId) { return Optional.ofNullable(items.create(weaponId)); }

    @Override public Optional<String> weaponId(ItemStack item) { return Optional.ofNullable(items.id(item)); }

    @Override
    public Optional<String> lastHitBy(UUID victim) {
        Hit h = lastHits.get(victim);
        if (h == null || System.currentTimeMillis() - h.at() > cfg.hitMemorySeconds * 1000L) return Optional.empty();
        return Optional.of(h.weapon());
    }

    void clearLastHit(UUID victim) { lastHits.remove(victim); }

    // ------------------------------------------------------------------ zones and targets

    private static Optional<UndercroftService> uc() { return Services.find(UndercroftService.class); }

    private static Optional<CombatService> combat() { return Services.find(CombatService.class); }

    /** Undercroft PvP rings and the Derelict Hulls: where abilities work. */
    boolean fightZone(Location l) {
        return uc().map(u -> u.pvpAllowed(l)).orElse(false) || combat().map(c -> c.pveZone(l)).orElse(false);
    }

    /** Blinks never cross into another (prestige-gated) Undercroft ring. */
    private static boolean sameRing(Location a, Location b) {
        return uc().map(u -> !u.inUndercroft(a) || u.ringAt(a) == u.ringAt(b)).orElse(true);
    }

    boolean monster(Entity e) { return combat().map(c -> c.isMonster(e)).orElse(false); }

    boolean pvp(Player a, Player v) {
        if (a == v || v.isDead() || v.getGameMode() == GameMode.CREATIVE || v.getGameMode() == GameMode.SPECTATOR) return false;
        UndercroftService u = uc().orElse(null);
        if (u == null || !u.pvpAllowed(a.getLocation()) || !u.pvpAllowed(v.getLocation())) return false;
        return !Services.find(GangService.class).map(g -> g.sameGang(a.getUniqueId(), v.getUniqueId())).orElse(false);
    }

    boolean valid(Player attacker, Entity e) {
        if (!(e instanceof LivingEntity le) || le.isDead() || e == attacker) return false;
        if (e instanceof Player v) return pvp(attacker, v);
        return monster(e);
    }

    /** Main-hand weapon state, or null. */
    State held(Player p) { return items.state(p.getInventory().getItemInMainHand()); }

    // ------------------------------------------------------------------ direct hits

    /** LOW: work out the hit's damage. Abilities armed for the next hit are read here and spent at MONITOR. */
    double modify(Object event, Player p, LivingEntity t, double damage) {
        pending = null;
        State s = held(p);
        if (s == null) return damage;
        Stats st = items.stats(s);
        if (st == null) return damage;
        boolean mon = monster(t);
        if (!mon && !(t instanceof Player v && pvp(p, v))) return damage;
        float c = charge.getOrDefault(p.getUniqueId(), 1f);
        boolean full = c >= cfg.fullCharge;
        long now = System.currentTimeMillis();
        Armed a = armed.get(p.getUniqueId());
        if (a != null && a.until() < now) {
            armed.remove(p.getUniqueId());
            a = null;
        }
        ThreadLocalRandom r = ThreadLocalRandom.current();
        Effect tr = st.def().trait();
        double dmg = damage;
        if (st.crit() > 0 && r.nextDouble() < st.crit()) {
            dmg *= 1 + cfg.critDamage;
            particles(t, Particle.CRIT, 12);
        }
        if (tr.type().equals("backstab") && (behind(p, t, tr.d("angle", 70)) || (a != null && a.type().equals("slip")))) {
            dmg *= 1 + (tr.d("mult", 1.5) - 1) * st.trait();
            particles(t, Particle.CRIT, 8);
        }
        if (tr.type().equals("rift") && full && r.nextDouble() < tr.d("chance", 0.15) * st.trait()) {
            dmg *= tr.d("mult", 1.5);
            particles(t, Particle.PORTAL, 30);
            sound(t.getLocation(), "entity.enderman.teleport", 0.6f, 1.6f);
        }
        if (a != null && a.type().equals("overcharge")) {
            Effect ab = st.def().ability();
            dmg += ab.d("damage", 4) * (mon ? cfg.abilityPveMult : 1) * markPve(st, mon);
        }
        if (mon) dmg += st.pveBonus() * Math.max(0.2, c);
        pending = new HitCtx(event, p, t, s, st, mon, full, dmg, a);
        return dmg;
    }

    private double markPve(Stats st, boolean mon) {
        return mon ? 1 + cfg.markPve * Math.max(0, st.mark() - 1) : 1 + cfg.markPvp * Math.max(0, st.mark() - 1);
    }

    private static boolean behind(Player p, LivingEntity t, double angle) {
        Vector facing = t.getLocation().getDirection().setY(0);
        Vector toAttacker = p.getLocation().toVector().subtract(t.getLocation().toVector()).setY(0);
        if (facing.lengthSquared() < 1e-6 || toAttacker.lengthSquared() < 1e-6) return false;
        // Behind = the attacker is opposite to where the target looks.
        return Math.toDegrees(facing.angle(toAttacker)) >= 180 - angle;
    }

    /** MONITOR: the hit landed. Traits, the armed ability, lifesteal, the reveal counter, kill feed and the event. */
    void landed(Object event, double finalDamage) {
        HitCtx h = pending;
        pending = null;
        if (h == null || h.event() != event) return;
        Player p = h.attacker();
        LivingEntity t = h.target();
        Stats st = h.stats();
        Effect tr = st.def().trait();
        Effect ab = st.def().ability();
        long now = System.currentTimeMillis();
        ThreadLocalRandom r = ThreadLocalRandom.current();
        Armed a = h.armed();
        if (a != null) armed.remove(p.getUniqueId());
        String abType = a == null ? "" : a.type();

        switch (tr.type()) {
            case "daze" -> {
                if (abType.equals("bash") || (h.full() && r.nextDouble() < tr.d("chance", 0.2) * st.trait())) {
                    effect(t, PotionEffectType.SLOWNESS, tr.d("seconds", 1.5), 0);
                    particles(t, Particle.CRIT, 10);
                }
            }
            case "static" -> {
                Long ready = staticReady.get(t.getUniqueId());
                if (h.full() && (ready == null || ready <= now)) {
                    jolt(t, tr.d("seconds", 1.5) * st.trait());
                    staticReady.put(t.getUniqueId(), now + (long) (tr.d("target-cooldown", 5) * 1000));
                }
            }
            case "bleed" -> {
                int add = 1;
                Long rev = revUntil.get(p.getUniqueId());
                if (rev != null && rev > now) add += (int) ab.d("extra-stacks", 1);
                bleed(p, t, add, tr, st, h.monster());
            }
            case "searing" -> {
                if (h.full()) burn(p, t, tr.d("damage", 3) * st.trait(), tr.d("seconds", 3), st, h.monster());
            }
            case "slam" -> {
                Long ready = slamReady.get(p.getUniqueId());
                if (h.full() && (ready == null || ready <= now)) {
                    slamReady.put(p.getUniqueId(), now + (long) (tr.d("cooldown", 6) * 1000));
                    slam(p, t, h.damage() * Math.min(1, tr.d("share", 0.5) * st.trait()), tr.d("radius", 3), tr.d("knockback", 0.9));
                }
            }
            case "arc" -> {
                if (h.full()) arc(p, t, h.damage() * Math.min(1, tr.d("share", 0.4) * st.trait()), (int) tr.d("targets", 2), tr.d("radius", 4));
            }
            default -> {}
        }
        switch (abType) {
            case "bash" -> {
                // Next tick, so vanilla knockback from the swing doesn't overwrite it.
                Vector push = t.getLocation().toVector().subtract(p.getLocation().toVector()).setY(0);
                double kb = ab.d("knockback", 1.4);
                if (push.lengthSquared() > 1e-6) {
                    Vector v = push.normalize().multiply(kb).setY(0.45);
                    plugin.getServer().getScheduler().runTask(plugin, () -> { if (t.isValid()) t.setVelocity(v); });
                }
                sound(t.getLocation(), "entity.player.attack.knockback", 1f, 0.6f);
            }
            case "overcharge" -> {
                effect(t, PotionEffectType.SLOWNESS, ab.d("stun-seconds", 1), 5);
                effect(t, PotionEffectType.MINING_FATIGUE, ab.d("stun-seconds", 1), 2);
                particles(t, Particle.ELECTRIC_SPARK, 30);
                sound(t.getLocation(), "entity.lightning_bolt.impact", 0.6f, 1.6f);
            }
            default -> {}
        }
        double dealt = h.monster() ? h.damage() : finalDamage;
        if (st.lifesteal() > 0) heal(p, dealt * st.lifesteal());
        if (t instanceof Player v) lastHits.put(v.getUniqueId(), new Hit(st.def().id(), now));
        countHit(p, h.state());
        plugin.getServer().getPluginManager().callEvent(new MeleeHitEvent(p, t, st.def().id(), dealt, t instanceof Player, h.full()));
    }

    /** Hits since the item was last written, per weapon uid (the item is only rewritten every 10 hits). */
    private final Map<String, Integer> pendingHits = new HashMap<>();

    /** Counts a landed hit toward revealing the quirk. Writes the item every 10 hits and on the reveal. */
    private void countHit(Player p, State s) {
        if (s.revealed()) return;
        // Skill perk (melee.quirk_sense): a chance for a hit to count twice toward the reveal.
        int step = java.util.concurrent.ThreadLocalRandom.current().nextDouble() < Perks.value(p.getUniqueId(), Perks.MELEE_QUIRK_SENSE) ? 2 : 1;
        int n = pendingHits.merge(s.uid(), step, Integer::sum);
        int total = s.hits() + n;
        boolean reveal = total >= cfg.revealHits;
        if (!reveal && n < 10) return;
        pendingHits.remove(s.uid());
        ItemStack it = p.getInventory().getItemInMainHand();
        State now = items.state(it);
        if (now == null || !now.uid().equals(s.uid())) return;
        items.write(it, now.withHits(total, reveal));
        p.getInventory().setItemInMainHand(it);
        if (reveal) {
            var q = cfg.quirks.get(now.quirk());
            var f = cfg.flaws.get(now.flaw());
            Text.send(p, "<gray>Your " + st(now) + " <gray>showed its nature: "
                    + (q != null ? q.name() : "<gray>nothing special") + (f != null ? " <gray>and " + f.name() : "") + "<gray>.");
            sound(p.getLocation(), "block.amethyst_block.chime", 1f, 1.2f);
        }
    }

    void resetHits(String uid) { pendingHits.remove(uid); }

    private String st(State s) { return weaponName(s.id()); }

    // ------------------------------------------------------------------ trait helpers

    private void jolt(LivingEntity t, double seconds) {
        effect(t, PotionEffectType.SLOWNESS, seconds, 1);
        effect(t, PotionEffectType.MINING_FATIGUE, seconds, 1);
        particles(t, Particle.ELECTRIC_SPARK, 20);
        sound(t.getLocation(), "block.beacon.deactivate", 0.5f, 2f);
    }

    private void bleed(Player p, LivingEntity t, int add, Effect tr, Stats st, boolean mon) {
        Dot d = dot(p, t, st, mon);
        long now = System.currentTimeMillis();
        if (d.bleedUntil < now) d.stacks = 0;
        d.stacks = Math.min((int) tr.d("max-stacks", 3), d.stacks + add);
        d.bleedDps = tr.d("damage", 0.5) * st.trait();
        d.bleedUntil = now + (long) (tr.d("seconds", 4) * 1000);
        dust(t, Color.fromRGB(150, 20, 20), 6);
    }

    void burn(Player p, LivingEntity t, double total, double seconds, Stats st, boolean mon) {
        Dot d = dot(p, t, st, mon);
        d.burnDps = total / Math.max(0.5, seconds);
        d.burnUntil = System.currentTimeMillis() + (long) (seconds * 1000);
        particles(t, Particle.FLAME, 10);
    }

    private Dot dot(Player p, LivingEntity t, Stats st, boolean mon) {
        Dot d = dots.computeIfAbsent(t.getUniqueId(), k -> new Dot());
        d.attacker = p.getUniqueId();
        d.target = t;
        d.pveMult = mon ? cfg.abilityPveMult * markPve(st, true) : markPve(st, false);
        return d;
    }

    private void slam(Player p, LivingEntity primary, double dmg, double radius, double knock) {
        Location c = primary.getLocation();
        for (Entity e : c.getWorld().getNearbyEntities(c, radius, radius, radius)) {
            if (e == primary || !valid(p, e)) continue;
            LivingEntity le = (LivingEntity) e;
            if (le.getLocation().distanceSquared(c) > radius * radius) continue;
            if (hurt(p, le, dmg)) {
                Vector push = le.getLocation().toVector().subtract(c.toVector()).setY(0);
                if (push.lengthSquared() > 1e-6) le.setVelocity(push.normalize().multiply(knock).setY(0.35));
            }
        }
        c.getWorld().spawnParticle(Particle.EXPLOSION, c.clone().add(0, 0.2, 0), 2, 0.4, 0.1, 0.4, 0);
        c.getWorld().spawnParticle(Particle.CLOUD, c.clone().add(0, 0.2, 0), 30, radius / 2, 0.1, radius / 2, 0.05);
        sound(c, "entity.generic.explode", 0.6f, 0.7f);
    }

    private void arc(Player p, LivingEntity primary, double dmg, int targets, double radius) {
        Location c = primary.getLocation();
        List<LivingEntity> near = new ArrayList<>();
        for (Entity e : c.getWorld().getNearbyEntities(c, radius, radius, radius)) {
            if (e != primary && valid(p, e)) near.add((LivingEntity) e);
        }
        near.sort(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(c)));
        Location from = primary.getEyeLocation();
        for (int i = 0; i < Math.min(targets, near.size()); i++) {
            LivingEntity e = near.get(i);
            if (e.getLocation().distanceSquared(c) > radius * radius) continue;
            beam(from, e.getEyeLocation(), Particle.ELECTRIC_SPARK);
            hurt(p, e, dmg);
            from = e.getEyeLocation();
        }
        if (!near.isEmpty()) sound(c, "entity.lightning_bolt.impact", 0.4f, 1.8f);
    }

    /**
     * Damages a target as the player (so kill credit, PvP rules, grace, gang friendly fire and the combat module's
     * monster scaling all apply). Returns true if the damage went through.
     */
    boolean hurt(Player p, LivingEntity t, double amount) {
        if (amount <= 0 || t.isDead()) return false;
        applying = true;
        appliedOk = false;
        try {
            t.setNoDamageTicks(0);
            t.damage(amount, p);
            t.setNoDamageTicks(0);
        } finally {
            applying = false;
        }
        return appliedOk;
    }

    // ------------------------------------------------------------------ abilities

    /** Right-click with a weapon. Returns true if an ability fired. */
    boolean useAbility(Player p) {
        State s = held(p);
        if (s == null) return false;
        Stats st = items.stats(s);
        if (st == null) return false;
        Effect ab = st.def().ability();
        if (ab.type().equals("none")) return false;
        if (!fightZone(p.getLocation())) {
            hud(p, "<gray>Abilities only work in the Undercroft rings and the Derelict Hulls.");
            return false;
        }
        long now = System.currentTimeMillis();
        Map<String, Long> cds = cooldowns.computeIfAbsent(p.getUniqueId(), k -> new HashMap<>());
        Long ready = cds.get(st.def().id());
        if (ready != null && ready > now) {
            hud(p, "<gray>" + MeleeItems.abilityName(ab) + " recharging: <white>" + MeleeItems.fmt((ready - now) / 1000.0) + "s");
            return false;
        }
        boolean fired = switch (ab.type()) {
            case "bash", "overcharge" -> {
                armed.put(p.getUniqueId(), new Armed(ab.type(), now + (long) (ab.d("window", 3) * 1000)));
                particles(p, ab.type().equals("bash") ? Particle.CRIT : Particle.ELECTRIC_SPARK, 15);
                sound(p.getLocation(), ab.type().equals("bash") ? "item.armor.equip_iron" : "block.respawn_anchor.charge", 0.8f, 1.4f);
                yield true;
            }
            case "slip" -> slip(p, ab, now);
            case "rev" -> {
                revUntil.put(p.getUniqueId(), now + (long) (ab.d("window", 4) * 1000));
                sound(p.getLocation(), "entity.minecart.riding", 0.9f, 2f);
                particles(p, Particle.SMOKE, 15);
                yield true;
            }
            case "flare" -> flare(p, ab, st);
            case "anchor" -> anchor(p, ab, now);
            case "discharge" -> discharge(p, ab, st);
            case "blink" -> blink(p, ab);
            default -> false;
        };
        if (fired) {
            // Skill perk (melee.ability_cooldown, negative = shorter): handling only, no damage.
            double perk = Math.max(0.5, Perks.multiplier(p.getUniqueId(), Perks.MELEE_COOLDOWN));
            cds.put(st.def().id(), now + (long) (ab.d("cooldown", 10) * st.cooldown() * perk * 1000));
            hud(p, "<#ffb43a>" + MeleeItems.abilityName(ab) + "!");
        }
        return fired;
    }

    private boolean slip(Player p, Effect ab, long now) {
        Vector dir = p.getLocation().getDirection().setY(0);
        if (dir.lengthSquared() < 1e-6) return false;
        p.setVelocity(dir.normalize().multiply(ab.d("power", 1.25)).setY(0.25));
        effect(p, PotionEffectType.SPEED, ab.d("speed-seconds", 2), 1);
        armed.put(p.getUniqueId(), new Armed("slip", now + (long) (ab.d("window", 2) * 1000)));
        p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation().add(0, 0.2, 0), 10, 0.2, 0.05, 0.2, 0.02);
        sound(p.getLocation(), "entity.phantom.flap", 0.8f, 1.6f);
        return true;
    }

    private boolean flare(Player p, Effect ab, Stats st) {
        double range = ab.d("range", 4.5), half = ab.d("angle", 60) / 2;
        Location eye = p.getEyeLocation();
        Vector look = eye.getDirection();
        for (Entity e : p.getWorld().getNearbyEntities(eye, range, range, range)) {
            if (!valid(p, e)) continue;
            LivingEntity le = (LivingEntity) e;
            Vector to = le.getEyeLocation().toVector().subtract(eye.toVector());
            if (to.length() > range || Math.toDegrees(look.angle(to)) > half || !p.hasLineOfSight(le)) continue;
            boolean mon = monster(le);
            if (hurt(p, le, ab.d("damage", 4) * (mon ? cfg.abilityPveMult : 1) * markPve(st, mon))) {
                Effect tr = st.def().trait();
                burn(p, le, tr.d("damage", 3) * st.trait(), tr.d("seconds", 3), st, mon);
            }
        }
        for (double d = 0.8; d <= range; d += 0.5) {
            Location at = eye.clone().add(look.clone().multiply(d));
            double spread = Math.tan(Math.toRadians(half)) * d * 0.5;
            p.getWorld().spawnParticle(Particle.FLAME, at, 4, spread, spread, spread, 0.01);
        }
        sound(p.getLocation(), "entity.blaze.shoot", 0.8f, 0.8f);
        return true;
    }

    private boolean anchor(Player p, Effect ab, long now) {
        long until = now + (long) (ab.d("window", 3) * 1000);
        anchorUntil.put(p.getUniqueId(), until);
        anchorResist.put(p.getUniqueId(), Math.max(0, Math.min(0.9, ab.d("resist", 0.25))));
        AttributeInstance kb = p.getAttribute(Attribute.KNOCKBACK_RESISTANCE);
        if (kb != null) {
            kb.removeModifier(anchorKey);
            kb.addModifier(new AttributeModifier(anchorKey, 1.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ANY));
        }
        long ticks = Math.max(1, Math.round(ab.d("window", 3) * 20));
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            Long u = anchorUntil.get(p.getUniqueId());
            if (u != null && u <= System.currentTimeMillis() + 50) unanchor(p);
        }, ticks);
        p.getWorld().spawnParticle(Particle.CLOUD, p.getLocation().add(0, 0.1, 0), 20, 0.5, 0.05, 0.5, 0.01);
        sound(p.getLocation(), "block.anvil.land", 0.6f, 0.6f);
        return true;
    }

    void unanchor(Player p) {
        anchorUntil.remove(p.getUniqueId());
        anchorResist.remove(p.getUniqueId());
        AttributeInstance kb = p.getAttribute(Attribute.KNOCKBACK_RESISTANCE);
        if (kb != null) kb.removeModifier(anchorKey);
    }

    /** Share of incoming damage the player's Anchor cuts right now (0 = none). */
    double anchorCut(Player p) {
        Long u = anchorUntil.get(p.getUniqueId());
        if (u == null || u < System.currentTimeMillis()) return 0;
        return anchorResist.getOrDefault(p.getUniqueId(), 0.0);
    }

    private boolean discharge(Player p, Effect ab, Stats st) {
        double radius = ab.d("radius", 5);
        Location c = p.getLocation();
        Effect tr = st.def().trait();
        for (Entity e : p.getWorld().getNearbyEntities(c, radius, radius, radius)) {
            if (!valid(p, e)) continue;
            LivingEntity le = (LivingEntity) e;
            if (le.getLocation().distanceSquared(c) > radius * radius) continue;
            boolean mon = monster(le);
            beam(p.getEyeLocation(), le.getEyeLocation(), Particle.ELECTRIC_SPARK);
            if (hurt(p, le, ab.d("damage", 5) * (mon ? cfg.abilityPveMult : 1) * markPve(st, mon))) {
                jolt(le, tr.type().equals("static") ? tr.d("seconds", 1.5) : 1.5);
            }
        }
        p.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, c.clone().add(0, 1, 0), 60, radius / 2, 0.6, radius / 2, 0.2);
        sound(c, "entity.lightning_bolt.thunder", 0.4f, 1.8f);
        return true;
    }

    private boolean blink(Player p, Effect ab) {
        double range = ab.d("range", 6);
        Location eye = p.getEyeLocation();
        Vector dir = eye.getDirection().setY(0);
        if (dir.lengthSquared() < 1e-6) return false;
        dir.normalize();
        World w = p.getWorld();
        RayTraceResult hit = w.rayTraceBlocks(p.getLocation().add(0, 0.5, 0), dir, range, FluidCollisionMode.NEVER, true);
        double max = hit == null ? range : Math.max(0, hit.getHitPosition().distance(p.getLocation().add(0, 0.5, 0).toVector()) - 0.7);
        RayTraceResult head = w.rayTraceBlocks(eye, dir, range, FluidCollisionMode.NEVER, true);
        if (head != null) max = Math.min(max, Math.max(0, head.getHitPosition().distance(eye.toVector()) - 0.7));
        for (double d = max; d >= 1.5; d -= 0.5) {
            Location to = p.getLocation().add(dir.clone().multiply(d));
            Block feet = to.getBlock(), top = feet.getRelative(0, 1, 0), below = feet.getRelative(0, -1, 0);
            if (!feet.isPassable() || !top.isPassable() || below.isPassable() || !fightZone(to) || !sameRing(p.getLocation(), to)) continue;
            Location from = p.getLocation();
            w.spawnParticle(Particle.PORTAL, from.clone().add(0, 1, 0), 40, 0.3, 0.6, 0.3, 0.3);
            p.teleport(to);
            w.spawnParticle(Particle.REVERSE_PORTAL, to.clone().add(0, 1, 0), 40, 0.3, 0.6, 0.3, 0.05);
            sound(to, "entity.enderman.teleport", 0.8f, 1.2f);
            return true;
        }
        hud(p, "<gray>No room to blink there.");
        return false;
    }

    // ------------------------------------------------------------------ kills, damage over time, HUD

    /** A player or monster the attacker was fighting died. */
    void kill(Player killer, LivingEntity victim) {
        State s = held(killer);
        if (s == null) return;
        Stats st = items.stats(s);
        if (st == null) return;
        boolean mon = !(victim instanceof Player);
        if (!mon && !uc().map(u -> u.pvpAllowed(victim.getLocation())).orElse(false)) return;
        if (mon && !monster(victim)) return;
        Objectives.report(killer, ObjectiveTypes.MELEE_KILL, 1, "weapon:" + s.id(), "kind:" + (mon ? "monster" : "player"));
        if (st.killHeal() > 0) heal(killer, st.killHeal());
        if (st.killHaste() > 0) effect(killer, PotionEffectType.SPEED, st.killHaste(), 0);
        if (mon && st.scrap() > 0) ScrapDrops.roll(killer, "combat", st.scrap());
    }

    void forgetEntity(UUID id) {
        dots.remove(id);
        staticReady.remove(id);
    }

    /** Every 10 ticks: bleed and burn damage. */
    void tickDots() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, Dot>> it = dots.entrySet().iterator();
        List<Dot> due = new ArrayList<>();
        while (it.hasNext()) {
            Dot d = it.next().getValue();
            if (d.target == null || !d.target.isValid() || d.target.isDead() || (d.bleedUntil < now && d.burnUntil < now)) {
                it.remove();
                continue;
            }
            due.add(d);
        }
        for (Dot d : due) {
            Player p = plugin.getServer().getPlayer(d.attacker);
            if (p == null || !valid(p, d.target)) {
                dots.remove(d.target.getUniqueId());
                continue;
            }
            double dps = (d.bleedUntil >= now ? d.stacks * d.bleedDps : 0) + (d.burnUntil >= now ? d.burnDps : 0);
            if (dps <= 0) continue;
            if (d.bleedUntil >= now) dust(d.target, Color.fromRGB(150, 20, 20), 3 + d.stacks);
            if (d.burnUntil >= now) particles(d.target, Particle.FLAME, 4);
            hurt(p, d.target, dps * 0.5 * d.pveMult);
        }
    }

    /** Every 5 ticks: the ability readout on the action bar while a weapon is held. */
    void tickHud() {
        HudService hud = Services.find(HudService.class).orElse(null);
        if (hud == null) return;
        long now = System.currentTimeMillis();
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            State s = held(p);
            Stats st = s == null ? null : items.stats(s);
            if (st == null || st.def().ability().type().equals("none") || !fightZone(p.getLocation())) {
                if (hudShown.remove(p.getUniqueId())) hud.segment(p, "melee", null);
                continue;
            }
            String name = MeleeItems.abilityName(st.def().ability());
            String text;
            Long ready = cooldowns.getOrDefault(p.getUniqueId(), Map.of()).get(s.id());
            Armed a = armed.get(p.getUniqueId());
            if (a != null && a.until() > now) text = "<#ffb43a>⚔ " + name + " <white>ARMED";
            else if (ready != null && ready > now) text = "<gray>⚔ " + name + " <white>" + (int) Math.ceil((ready - now) / 1000.0) + "s";
            else text = "<#ffb43a>⚔ " + name + " <#6fd35a>READY <dark_gray>[RMB]";
            hud.segment(p, "melee", text);
            hudShown.add(p.getUniqueId());
        }
    }

    void forget(Player p) {
        UUID id = p.getUniqueId();
        charge.remove(id);
        armed.remove(id);
        revUntil.remove(id);
        slamReady.remove(id);
        cooldowns.remove(id);
        hudShown.remove(id);
        unanchor(p);
        dots.values().removeIf(d -> id.equals(d.attacker));
        dots.remove(id);
        staticReady.remove(id);
    }

    void hud(Player p, String msg) {
        Services.find(HudService.class).ifPresentOrElse(h -> h.flash(p, msg), () -> p.sendActionBar(Text.mm(msg)));
    }

    // ------------------------------------------------------------------ small helpers

    private static void effect(LivingEntity t, PotionEffectType type, double seconds, int amp) {
        t.addPotionEffect(new PotionEffect(type, Math.max(1, (int) Math.round(seconds * 20)), amp, false, true, true));
    }

    private static void heal(Player p, double amount) {
        if (amount <= 0 || p.isDead()) return;
        AttributeInstance max = p.getAttribute(Attribute.MAX_HEALTH);
        double cap = max == null ? 20 : max.getValue();
        p.setHealth(Math.min(cap, p.getHealth() + amount));
    }

    private static void particles(Entity e, Particle type, int n) {
        Location l = e.getLocation().add(0, e.getHeight() * 0.6, 0);
        e.getWorld().spawnParticle(type, l, n, 0.3, 0.4, 0.3, 0.05);
    }

    private static void dust(Entity e, Color c, int n) {
        Location l = e.getLocation().add(0, e.getHeight() * 0.5, 0);
        e.getWorld().spawnParticle(Particle.DUST, l, n, 0.25, 0.35, 0.25, 0, new Particle.DustOptions(c, 1.0f));
    }

    private static void beam(Location from, Location to, Particle type) {
        Vector d = to.toVector().subtract(from.toVector());
        double len = d.length();
        if (len < 0.3) return;
        d.normalize();
        for (double t = 0; t < len; t += 0.4) from.getWorld().spawnParticle(type, from.clone().add(d.clone().multiply(t)), 1, 0.05, 0.05, 0.05, 0);
    }

    private static void sound(Location l, String key, float vol, float pitch) {
        l.getWorld().playSound(l, key, SoundCategory.PLAYERS, vol, pitch);
    }
}
