package dev.spacepunk.prison.combat;

import dev.spacepunk.prison.api.event.GunHitEvent;
import dev.spacepunk.prison.combat.CombatConfig.ItemDef;
import dev.spacepunk.prison.combat.Monsters.Monster;
import dev.spacepunk.prison.data.ProfileLoadedEvent;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityCombustByBlockEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.entity.SlimeSplitEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Damage rules, knockouts, kills, monster AI fixes, terminals and consumables for the Derelict Hulls. */
final class CombatListener implements Listener {
    private final CombatModule module;
    /** Entity id of the monster the guns module is about to damage (so melee bonuses aren't added to gun hits). */
    private UUID gunTarget;
    private final Map<UUID, Long> patchCooldown = new HashMap<>();

    CombatListener(CombatModule module) { this.module = module; }

    private Monsters mons() { return module.monsters(); }

    // ------------------------------------------------------------------ profiles

    @EventHandler
    public void onLoaded(ProfileLoadedEvent e) {
        module.manager().load(e.profile());
        CombatData d = module.manager().data(e.player().getUniqueId());
        if (d != null && d.bounty != null) d.bounty.summoned = false; // the hunt itself didn't survive the logout
        convertLegacyWeapons(e.player());
    }

    /** Quartermaster weapons from before the melee module become the melee module's version (Mk I). */
    private void convertLegacyWeapons(Player p) {
        var melee = dev.spacepunk.prison.api.Services.find(dev.spacepunk.prison.api.MeleeService.class).orElse(null);
        if (melee == null) return;
        ItemStack[] c = p.getInventory().getContents();
        for (int i = 0; i < c.length; i++) {
            String id = module.items().legacyWeapon(c[i]);
            if (id == null) continue;
            int slot = i;
            melee.createWeapon(id).ifPresent(w -> p.getInventory().setItem(slot, w));
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        module.raids().quit(p);
        Bosses.Fight f = module.bosses().bountyFight(p.getUniqueId());
        if (f != null) module.bosses().fail(f, "the hunter left");
        CombatData d = module.manager().data(p.getUniqueId());
        if (d != null && d.totalXp > 0) module.records().rating(p.getUniqueId(), p.getName(), d.level, d.totalXp);
        module.manager().unload(p.getUniqueId());
        patchCooldown.remove(p.getUniqueId());
        // Logging out inside a hall puts you back at the dock next time.
        if (module.world().isHulls(p.getWorld()) && !module.safeSpot(p.getLocation()) && module.world().dock() != null) {
            p.teleport(module.world().dock());
        }
    }

    // ------------------------------------------------------------------ damage

    private static Player attacker(Entity damager) {
        if (damager instanceof Player p) return p;
        if (damager instanceof Projectile pr && pr.getShooter() instanceof Player p) return p;
        return null;
    }

    private Monster sourceMonster(Entity damager) {
        Monster m = mons().of(damager);
        if (m == null && damager instanceof Projectile pr && pr.getShooter() instanceof Entity sh) m = mons().of(sh);
        return m;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onGunHit(GunHitEvent e) {
        Monster m = mons().of(e.target());
        if (m == null) return;
        String block = blocked(e.shooter(), m);
        if (block != null) {
            e.setCancelled(true);
            module.hud(e.shooter(), block);
            return;
        }
        e.damage(e.damage() * module.manager().damageMult(e.shooter(), m));
        gunTarget = e.target().getUniqueId();
    }

    /** Why this player can't hurt this monster right now, or null. */
    private String blocked(Player p, Monster m) {
        if (m.hunter != null && !m.hunter.equals(p.getUniqueId())) return "<gray>That's someone else's bounty.";
        Bosses.Fight f = m.owner instanceof Bosses.Fight bf ? bf : module.bosses().fightOf(m);
        if (f != null && f.boss == m && f.shielded) return "<aqua>Shielded! <gray>Kill the glowing guards first.";
        return null;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        Entity victim = e.getEntity();
        if (victim instanceof Interaction i) {
            String t = module.world().terminalOf(i);
            if (t != null) {
                e.setCancelled(true);
                if (e.getDamager() instanceof Player p) module.menus().terminal(p, t);
            }
            return;
        }
        Monster target = mons().of(victim);
        if (target != null) {
            Player p = attacker(e.getDamager());
            if (p == null) {
                e.setCancelled(true); // monsters never hurt each other
                return;
            }
            String block = blocked(p, target);
            if (block != null) {
                e.setCancelled(true);
                module.hud(p, block);
                return;
            }
            boolean gun = victim.getUniqueId().equals(gunTarget);
            gunTarget = null;
            double dmg = e.getDamage();
            // Melee weapon bonuses are added by the melee module (LOW) before this, so they get the multiplier too.
            if (!gun) dmg *= module.manager().damageMult(p, target);
            e.setDamage(dmg / target.hpScale);
            return;
        }
        if (victim instanceof Player p && module.world().isHulls(p.getWorld())) {
            Monster src = sourceMonster(e.getDamager());
            if (src == null) return;
            if (!mons().validTarget(src, p)) {
                e.setCancelled(true);
                return;
            }
            double amount;
            if (module.pendingAbilityDamage >= 0) amount = module.pendingAbilityDamage;
            else if (module.bosses().isBolt(e.getDamager())) amount = module.bosses().boltDamage(e.getDamager());
            else amount = src.damage;
            e.setDamage(Math.max(0.5, amount * (1 - module.manager().resist(p, src))));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHitRecord(EntityDamageByEntityEvent e) {
        Monster m = mons().of(e.getEntity());
        if (m == null) return;
        Player p = attacker(e.getDamager());
        if (p == null) return;
        double dealt = Math.min(e.getFinalDamage(), Math.max(0, ((LivingEntity) e.getEntity()).getHealth())) * m.hpScale;
        m.damageBy.merge(p.getUniqueId(), dealt, Double::sum);
        Bukkit.getScheduler().runTask(module.plugin(), () -> {
            if (m.entity.isValid()) mons().name(m);
        });
    }

    /** Lethal damage in the hulls is a knockout instead (runs before core SafeZones, which would just cancel it). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onLethal(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p) || !module.world().isHulls(p.getWorld())) return;
        if (e.getCause() == EntityDamageEvent.DamageCause.KILL) return;
        if (e.getFinalDamage() < p.getHealth() + p.getAbsorptionAmount()) return;
        e.setCancelled(true);
        module.knockout(p);
    }

    @EventHandler
    public void onDeath(EntityDeathEvent e) {
        Monster m = mons().of(e.getEntity());
        if (m == null) return;
        e.getDrops().clear();
        e.setDroppedExp(0);
        mons().forget(e.getEntity());
        module.killed(m, e.getEntity().getKiller());
    }

    // ------------------------------------------------------------------ monster AI fixes

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTarget(EntityTargetEvent e) {
        Monster m = mons().of(e.getEntity());
        if (m == null) return;
        if (!(e.getTarget() instanceof Player p) || !mons().validTarget(m, p)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCombust(EntityCombustEvent e) {
        if (mons().of(e.getEntity()) == null) return;
        if (e instanceof EntityCombustByEntityEvent || e instanceof EntityCombustByBlockEvent) return;
        e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSplit(SlimeSplitEvent e) {
        if (mons().of(e.getEntity()) != null || mons().tagged(e.getEntity())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onTransform(EntityTransformEvent e) {
        if (mons().of(e.getEntity()) != null) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onLaunch(ProjectileLaunchEvent e) {
        if (e.getEntity() instanceof AbstractArrow a && a.getShooter() instanceof Entity sh && mons().of(sh) != null) {
            a.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
        }
    }

    /** Overloaded Drones blow up on our terms: damage to nearby fighters only, never blocks. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPrime(ExplosionPrimeEvent e) {
        Monster m = mons().of(e.getEntity());
        if (m == null) return;
        e.setCancelled(true);
        Location at = e.getEntity().getLocation();
        double radius = m.mob != null && m.mob.explodeRadius() > 0 ? m.mob.explodeRadius() : 3.5;
        double dmg = m.mob != null && m.mob.explodeDamage() > 0 ? m.mob.explodeDamage() * (m.damage / Math.max(0.1, m.mob.damage())) : m.damage;
        at.getWorld().spawnParticle(Particle.EXPLOSION, at, 4, 0.8, 0.5, 0.8, 0);
        at.getWorld().playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 1.2f, 1.2f);
        for (Player p : at.getWorld().getPlayers()) {
            double d = p.getLocation().distance(at);
            if (d > radius || !mons().validTarget(m, p)) continue;
            module.abilityHit(p, m, dmg * (1 - d / (radius + 1)));
        }
        mons().remove(m);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onExplode(EntityExplodeEvent e) {
        if (mons().tagged(e.getEntity())) e.blockList().clear();
    }

    // ------------------------------------------------------------------ terminals and items

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteractEntity(PlayerInteractEntityEvent e) {
        if (!(e.getRightClicked() instanceof Interaction i)) return;
        String t = module.world().terminalOf(i);
        if (t == null) return;
        e.setCancelled(true);
        if (e.getHand() == EquipmentSlot.HAND) module.menus().terminal(e.getPlayer(), t);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack it = e.getItem();
        String id = module.items().itemId(it);
        if (id == null) return;
        ItemDef def = module.cfg().items.get(id);
        if (def == null || def.heal() <= 0) return;
        e.setCancelled(true);
        Player p = e.getPlayer();
        if (!module.world().isHulls(p.getWorld())) {
            module.hud(p, "<gray>Med-Patches only work in the Derelict Hulls.");
            return;
        }
        long now = System.currentTimeMillis();
        long ready = patchCooldown.getOrDefault(p.getUniqueId(), 0L);
        if (now < ready) {
            module.hud(p, "<gray>Med-Patch ready in " + ((ready - now) / 1000 + 1) + "s");
            return;
        }
        patchCooldown.put(p.getUniqueId(), now + def.cooldown() * 1000L);
        it.setAmount(it.getAmount() - 1);
        int amp = (int) Math.max(0, Math.min(4, Math.round(def.heal() / 8.0) - 1));
        p.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 80, Math.max(amp, 2), false, true));
        p.setHealth(Math.min(Monsters.maxHealth(p), p.getHealth() + def.heal() / 2));
        p.playSound(p.getLocation(), Sound.ITEM_HONEY_BOTTLE_DRINK, 1f, 1.3f);
        p.getWorld().spawnParticle(Particle.HEART, p.getLocation().add(0, 2, 0), 4, 0.3, 0.2, 0.3, 0);
        Text.send(p, "<#ff6a6a>Med-Patch applied.");
    }
}
