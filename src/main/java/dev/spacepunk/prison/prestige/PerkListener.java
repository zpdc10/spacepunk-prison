package dev.spacepunk.prison.prestige;

import dev.spacepunk.prison.api.HudService;
import dev.spacepunk.prison.api.MineService;
import dev.spacepunk.prison.api.Perks;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.event.GradeChangeEvent;
import dev.spacepunk.prison.api.event.GunHitEvent;
import dev.spacepunk.prison.api.event.MineBlocksBrokenEvent;
import dev.spacepunk.prison.api.event.OreSellEvent;
import dev.spacepunk.prison.data.ProfileLoadedEvent;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Applies the perk stats that belong to no other module: sell, yield, Motherlode, combat; plus loading and milestones. */
final class PerkListener implements Listener {
    private final PerkManager perks;

    PerkListener(PerkManager perks) { this.perks = perks; }

    // ------------------------------------------------------------------ lifecycle

    @EventHandler
    public void onLoad(ProfileLoadedEvent e) {
        perks.load(e.profile());
        perks.claimMilestones(e.player());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        perks.clearHealth(e.getPlayer());
        perks.unload(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onGrade(GradeChangeEvent e) {
        if (e.isPrestige()) perks.headStart(e.player(), e.newPrestige());
        if (e.newPrestige() != e.oldPrestige()) perks.claimMilestones(e.player());
    }

    // ------------------------------------------------------------------ mining and selling

    /** Ore Broker and milestone sell bonuses: a multiplier on everything sold through progression. */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onSell(OreSellEvent e) {
        double m = Perks.multiplier(e.player().getUniqueId(), Perks.MINING_SELL);
        if (m != 1.0) e.multiplier(e.multiplier() * m);
    }

    /**
     * Deep Seams (all mines), Black Site Clearance (Black Sites only) and Motherlode (hand breaks). LOW so the drill's
     * Yield (NORMAL) and modules (HIGH) see the bigger amounts, and progression (HIGHEST) stores them.
     */
    @EventHandler(priority = EventPriority.LOW)
    public void onMine(MineBlocksBrokenEvent e) {
        Map<Material, Long> ores = e.ores();
        if (ores.isEmpty()) return;
        UUID id = e.player().getUniqueId();
        double bonus = Perks.value(id, Perks.MINING_YIELD);
        if (e.mine().requiredPrestige() > 0) bonus += Perks.value(id, Perks.BLACKSITE_YIELD);
        double mult = 1.0 + Math.max(0, bonus);
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        boolean motherlode = false;
        if (e.cause() == MineService.BreakCause.HAND) {
            double chance = Perks.value(id, Perks.MOTHERLODE);
            if (chance > 0 && rng.nextDouble() < chance) {
                motherlode = true;
                mult *= perks.cfg().motherlodeMultiplier;
            }
        }
        if (mult == 1.0) return;
        for (Map.Entry<Material, Long> en : ores.entrySet()) {
            double v = en.getValue() * mult;
            long whole = (long) v;
            if (rng.nextDouble() < v - whole) whole++;
            en.setValue(whole);
        }
        if (motherlode) {
            Player p = e.player();
            p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 1f, 0.6f);
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.5f, 1.6f);
            if (e.origin() != null) {
                p.getWorld().spawnParticle(Particle.WAX_OFF, e.origin().getLocation().add(0.5, 0.5, 0.5), 30, 0.4, 0.4, 0.4, 0.5);
            }
            String msg = "<gold><bold>MOTHERLODE!</bold></gold> <gray>x" + PerkManager.num(perks.cfg().motherlodeMultiplier) + " ore";
            Services.find(HudService.class).ifPresentOrElse(h -> h.flash(p, msg), () -> Text.send(p, msg));
        }
    }

    // ------------------------------------------------------------------ combat

    /** Hollow Points and Marksman on every gun hit (players and monsters). */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onGunHit(GunHitEvent e) {
        UUID id = e.shooter().getUniqueId();
        double m = Perks.multiplier(id, Perks.GUN_DAMAGE);
        if (e.headshot()) m *= Perks.multiplier(id, Perks.HEADSHOT);
        if (m != 1.0) e.damage(e.damage() * m);
    }

    /** Exterminator (damage to anything that isn't a player) and Adrenal Siphon (heal a share of damage dealt). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent e) {
        Player attacker = attacker(e.getDamager());
        if (attacker == null || !(e.getEntity() instanceof LivingEntity victim)) return;
        UUID id = attacker.getUniqueId();
        if (!(victim instanceof Player)) {
            double m = Perks.multiplier(id, Perks.PVE_DAMAGE);
            if (m != 1.0) e.setDamage(e.getDamage() * m);
        }
        double steal = Perks.value(id, Perks.LIFESTEAL);
        if (steal > 0 && victim != attacker) {
            AttributeInstance max = attacker.getAttribute(Attribute.MAX_HEALTH);
            double cap = max == null ? 20 : max.getValue();
            double heal = e.getDamage() * steal;
            if (heal > 0 && !attacker.isDead()) attacker.setHealth(Math.min(cap, attacker.getHealth() + heal));
        }
    }

    /** Ablative Plating: less damage taken from every source. Runs late so safe-zone cancels win. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHurt(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        double resist = Perks.value(p.getUniqueId(), Perks.DAMAGE_RESIST);
        if (resist > 0) e.setDamage(e.getDamage() * (1.0 - Math.min(0.9, resist)));
    }

    private static Player attacker(Entity damager) {
        if (damager instanceof Player p) return p;
        if (damager instanceof Projectile pr && pr.getShooter() instanceof Player p) return p;
        return null;
    }
}
