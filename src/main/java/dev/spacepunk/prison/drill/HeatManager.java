package dev.spacepunk.prison.drill;

import dev.spacepunk.prison.api.HudService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Heat, overheat stalls, venting and speed bursts (Overclock, vent burst). State is transient.
 * Speed effects are player attribute modifiers on block_break_speed, keyed so they can be cleaned up.
 */
public final class HeatManager {
    static final NamespacedKey STALL = new NamespacedKey(DrillItems.NS, "drill_stall");
    static final NamespacedKey OVERCLOCK = new NamespacedKey(DrillItems.NS, "drill_overclock");
    static final NamespacedKey VENT = new NamespacedKey(DrillItems.NS, "drill_vent");
    private static final List<NamespacedKey> ALL_KEYS = List.of(STALL, OVERCLOCK, VENT);
    private static final int BAR = 20;

    private final DrillManager drills;
    private final Map<UUID, State> states = new HashMap<>();

    private SpecialDrills specials;

    public HeatManager(DrillManager drills) { this.drills = drills; }

    void specials(SpecialDrills specials) { this.specials = specials; }

    static final class State {
        double heat;
        long lastGain;
        long stallUntil;
        long ventReadyAt;
        long overclockUntil;
        long burstUntil;
        String flash;
        long flashUntil;
        boolean shownLastTick;
        /** XP bar gauge: whether it is showing, and the last values sent (to skip duplicate packets). */
        boolean xpShown;
        float xpSent = -1;
        int levelSent = -1;
    }

    private State state(Player p) { return states.computeIfAbsent(p.getUniqueId(), k -> new State()); }

    public void remove(Player p) {
        State s = states.remove(p.getUniqueId());
        if (s != null && s.xpShown && p.isOnline()) restoreXp(p);
        clearModifiers(p);
    }

    public boolean stalled(Player p) {
        State s = states.get(p.getUniqueId());
        return s != null && s.stallUntil > System.currentTimeMillis();
    }

    public boolean overclocked(Player p) {
        State s = states.get(p.getUniqueId());
        return s != null && s.overclockUntil > System.currentTimeMillis();
    }

    public double heat(Player p) {
        State s = states.get(p.getUniqueId());
        return s == null ? 0 : s.heat;
    }

    /** Short message shown on the action bar next to the heat gauge for a moment. */
    public void flash(Player p, String miniMessage) {
        HudService hud = Services.find(HudService.class).orElse(null);
        if (hud != null) {
            hud.flash(p, miniMessage);
            return;
        }
        State s = state(p);
        s.flash = miniMessage;
        s.flashUntil = System.currentTimeMillis() + 1800;
    }

    /** Adds heat. Amount already includes deck and module multipliers except overclock, applied here. */
    public void add(Player p, double amount) {
        if (amount <= 0) return;
        DrillMath.Effective eff = drills.effective(p.getUniqueId());
        if (eff == null) return;
        State s = state(p);
        long now = System.currentTimeMillis();
        if (s.stallUntil > now) return;
        if (s.overclockUntil > now) amount *= drills.cfg().enchant(Enchant.OVERCLOCK).p("heat-multiplier", 1.5);
        s.heat += amount;
        s.lastGain = now;
        if (s.heat >= eff.heatCapacity) overheat(p, s, eff);
    }

    public void set(Player p, double heat) {
        DrillMath.Effective eff = drills.effective(p.getUniqueId());
        State s = state(p);
        s.heat = Math.max(0, heat);
        s.lastGain = System.currentTimeMillis();
        if (eff != null && s.heat >= eff.heatCapacity) overheat(p, s, eff);
    }

    private void overheat(Player p, State s, DrillMath.Effective eff) {
        DrillConfig cfg = drills.cfg();
        long now = System.currentTimeMillis();
        long ms = Math.round(cfg.heat.stallSeconds() * eff.stallMultiplier * 1000);
        s.heat = eff.heatCapacity;
        s.stallUntil = now + ms;
        s.overclockUntil = 0;
        s.burstUntil = 0;
        removeModifier(p, OVERCLOCK);
        removeModifier(p, VENT);
        addModifier(p, STALL, -1.0);
        DrillData d = drills.data(p.getUniqueId());
        if (d != null) {
            d.overheats++;
            drills.markStatsDirty(p.getUniqueId());
        }
        p.showTitle(Title.title(Text.mm("<red><bold>OVERHEATED"), Text.mm("<gray>Drill stalled. Vent before the limit next time."),
                Title.Times.times(Duration.ZERO, Duration.ofMillis(Math.min(ms, 2500)), Duration.ofMillis(400))));
        p.playSound(p.getLocation(), Sound.BLOCK_LAVA_EXTINGUISH, 1f, 0.6f);
        p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.4f, 0.5f);
        p.getWorld().spawnParticle(Particle.LARGE_SMOKE, eyeFront(p), 20, 0.3, 0.3, 0.3, 0.02);
        if (specials != null) specials.onOverheat(p);
    }

    /** Q while holding the drill. */
    public void vent(Player p) {
        DrillMath.Effective eff = drills.effective(p.getUniqueId());
        if (eff == null) return;
        DrillConfig.Heat h = drills.cfg().heat;
        State s = state(p);
        long now = System.currentTimeMillis();
        if (s.stallUntil > now) {
            flash(p, "<red>Stalled: wait for the drill to restart");
            return;
        }
        if (s.ventReadyAt > now) {
            flash(p, "<gray>Vents recharging <white>" + DrillMath.fmt((s.ventReadyAt - now) / 1000.0) + "s");
            return;
        }
        double frac = s.heat / eff.heatCapacity;
        if (frac < h.ventMinFraction()) {
            flash(p, "<gray>Not hot enough to vent (needs <white>" + Math.round(h.ventMinFraction() * 100) + "%</white>)");
            p.playSound(p.getLocation(), Sound.BLOCK_DISPENSER_FAIL, 0.6f, 1.2f);
            return;
        }
        boolean perfect = frac >= h.perfectMin() && frac <= h.perfectMax();
        double bonus = h.burstSpeed() * frac * (perfect ? h.perfectMultiplier() : 1.0);
        double seconds = (h.burstBase() + h.burstPerFraction() * frac) * eff.burstMultiplier;
        s.heat = 0;
        s.ventReadyAt = now + Math.round(h.ventCooldown() * 1000);
        s.burstUntil = now + Math.round(seconds * 1000);
        removeModifier(p, VENT);
        addModifier(p, VENT, bonus);

        Location at = eyeFront(p);
        p.getWorld().spawnParticle(Particle.CLOUD, at, 25, 0.4, 0.3, 0.4, 0.05);
        p.playSound(p.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 1f, perfect ? 1.4f : 0.9f);
        if (perfect) {
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.8f);
            p.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, at, 30, 0.5, 0.4, 0.5, 0.2);
            flash(p, "<gold><bold>PERFECT VENT</bold></gold> <yellow>+" + Math.round(bonus * 100) + "% speed for " + DrillMath.fmt(seconds) + "s");
            DrillData d = drills.data(p.getUniqueId());
            if (d != null) {
                d.perfectVents++;
                drills.markStatsDirty(p.getUniqueId());
            }
        } else {
            flash(p, "<aqua>Vented</aqua> <gray>+" + Math.round(bonus * 100) + "% speed for " + DrillMath.fmt(seconds) + "s");
        }
        if (specials != null) specials.onVent(p, perfect);
    }

    /** Overclock proc. */
    public void overclock(Player p, double seconds) {
        State s = state(p);
        long now = System.currentTimeMillis();
        if (s.stallUntil > now) return;
        boolean fresh = s.overclockUntil <= now;
        s.overclockUntil = Math.max(s.overclockUntil, now + Math.round(seconds * 1000));
        if (fresh) {
            addModifier(p, OVERCLOCK, drills.cfg().enchant(Enchant.OVERCLOCK).p("speed-bonus", 0.75));
            p.playSound(p.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.7f, 1.8f);
            p.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, eyeFront(p), 20, 0.4, 0.4, 0.4, 0.1);
        }
        flash(p, "<#a0f0ff><bold>OVERCLOCK</bold></#a0f0ff> <gray>" + DrillMath.fmt(seconds) + "s");
    }

    /** Runs every few ticks: cooling, effect expiry, action bar. */
    public void tick(double seconds) {
        long now = System.currentTimeMillis();
        DrillConfig.Heat h = drills.cfg().heat;
        for (Player p : Bukkit.getOnlinePlayers()) {
            State s = states.get(p.getUniqueId());
            if (s == null) continue;
            DrillMath.Effective eff = drills.effective(p.getUniqueId());
            if (eff == null) continue;

            if (s.stallUntil != 0 && s.stallUntil <= now) {
                s.stallUntil = 0;
                s.heat = eff.heatCapacity * h.heatAfter();
                s.lastGain = now;
                removeModifier(p, STALL);
                p.playSound(p.getLocation(), Sound.BLOCK_PISTON_EXTEND, 0.8f, 1.4f);
                flash(p, "<green>Drill restarted");
            }
            if (s.overclockUntil != 0 && s.overclockUntil <= now) {
                s.overclockUntil = 0;
                removeModifier(p, OVERCLOCK);
            }
            if (s.burstUntil != 0 && s.burstUntil <= now) {
                s.burstUntil = 0;
                removeModifier(p, VENT);
            }
            if (s.stallUntil == 0 && s.heat > 0) {
                boolean idle = now - s.lastGain > h.decayDelay() * 1000;
                double rate = idle ? eff.decayPerSecond : h.activeDecayPerSecond();
                s.heat = Math.max(0, s.heat - rate * seconds);
            }
            if (s.heat > eff.heatCapacity && s.stallUntil == 0) s.heat = eff.heatCapacity;

            boolean active = s.heat > 0.01 || s.stallUntil > now || s.overclockUntil > now || s.burstUntil > now
                    || s.flashUntil > now;
            HudService hud = Services.find(HudService.class).orElse(null);
            String line = active && drills.holdingOwnDrill(p) ? actionBar(s, eff, now) : null;
            boolean show = line != null;
            if (hud != null) {
                // The HUD owns the action bar; the drill's status is one segment of it.
                if (show) hud.segment(p, "heat", line);
                else if (s.shownLastTick) hud.segment(p, "heat", null);
                s.shownLastTick = show;
            } else if (show) {
                p.sendActionBar(Text.mm(line));
                s.shownLastTick = true;
            } else if (s.shownLastTick) {
                p.sendActionBar(Text.mm(""));
                s.shownLastTick = false;
            }
            xpBar(p, s, eff, now);
        }
    }

    /**
     * The vanilla XP bar as a second heat gauge while the drill is in hand: fill = heat share, level = heat % (or
     * seconds left while stalled). Client-only packets ({@link Player#sendExperienceChange}); real XP is never touched
     * (core keeps it at 0), and switching away from the drill sends the real values back.
     */
    private void xpBar(Player p, State s, DrillMath.Effective eff, long now) {
        DrillConfig cfg = drills.cfg();
        if (!cfg.xpBar || !drills.holdingOwnDrill(p)) {
            if (s.xpShown) restoreXp(p, s);
            return;
        }
        float bar;
        int level;
        if (s.stallUntil > now) {
            bar = 0.999f;
            level = (int) Math.ceil((s.stallUntil - now) / 1000.0);
        } else {
            double frac = Math.max(0, Math.min(1, s.heat / eff.heatCapacity));
            // Stay just below 1.0 so a full gauge never reads as an empty bar.
            bar = (float) Math.min(0.999, frac);
            level = (int) Math.round(frac * 100);
        }
        if (!cfg.xpBarLevel) level = 0;
        if (s.xpShown && bar == s.xpSent && level == s.levelSent) return;
        p.sendExperienceChange(bar, level);
        s.xpShown = true;
        s.xpSent = bar;
        s.levelSent = level;
    }

    private static void restoreXp(Player p, State s) {
        restoreXp(p);
        s.xpShown = false;
        s.xpSent = -1;
        s.levelSent = -1;
    }

    private static void restoreXp(Player p) { p.sendExperienceChange(p.getExp(), p.getLevel()); }

    /** Sends real XP back to everyone showing the gauge (module disable / reload). */
    public void resetXpBars() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            State s = states.get(p.getUniqueId());
            if (s != null && s.xpShown) restoreXp(p, s);
        }
    }

    /**
     * The action bar segment, or null for nothing. With the XP bar gauge on (default) the heat meter lives there, so
     * this shows only what the XP bar can't: the vent prompt and the Overclock and burst timers. With it off it falls
     * back to the full text meter.
     */
    private String actionBar(State s, DrillMath.Effective eff, long now) {
        DrillConfig.Heat h = drills.cfg().heat;
        if (drills.cfg().xpBar) {
            if (s.stallUntil > now) return null; // overheat title + XP bar countdown
            double frac = Math.min(1, s.heat / eff.heatCapacity);
            StringBuilder sb = new StringBuilder();
            if (frac >= h.perfectMin() && frac <= h.perfectMax() && s.ventReadyAt <= now) sb.append(" <gold><bold>VENT [Q]</bold></gold>");
            if (s.overclockUntil > now) sb.append(" <#a0f0ff>OVERCLOCK ").append(DrillMath.fmt((s.overclockUntil - now) / 1000.0)).append("s</#a0f0ff>");
            if (s.burstUntil > now) sb.append(" <aqua>BURST ").append(DrillMath.fmt((s.burstUntil - now) / 1000.0)).append("s</aqua>");
            if (s.flashUntil > now && s.flash != null) sb.append("  <dark_gray>·</dark_gray> ").append(s.flash);
            return sb.isEmpty() ? null : sb.substring(1);
        }
        StringBuilder sb = new StringBuilder();
        if (s.stallUntil > now) {
            sb.append("<red><bold>OVERHEATED</bold> <gray>restart in <white>")
                    .append(DrillMath.fmt((s.stallUntil - now) / 1000.0)).append("s");
            return sb.toString();
        }
        double frac = Math.min(1, s.heat / eff.heatCapacity);
        int filled = (int) Math.round(frac * BAR);
        int perfectLo = (int) Math.floor(h.perfectMin() * BAR);
        int perfectHi = (int) Math.ceil(h.perfectMax() * BAR);
        String color = frac < 0.5 ? "#6fcf6f" : frac < h.perfectMin() ? "#e0c040" : frac <= h.perfectMax() ? "#ff8c1a" : "#ff3030";
        sb.append("<gray>HEAT </gray>");
        for (int i = 0; i < BAR; i++) {
            if (i < filled) sb.append("<").append(color).append(">|</").append(color).append(">");
            else if (i >= perfectLo && i < perfectHi) sb.append("<#6a4a20>|</#6a4a20>");
            else sb.append("<dark_gray>|</dark_gray>");
        }
        sb.append(" <white>").append(Math.round(frac * 100)).append("%</white>");
        if (frac >= h.perfectMin() && frac <= h.perfectMax() && s.ventReadyAt <= now) sb.append(" <gold><bold>VENT [Q]</bold></gold>");
        if (s.overclockUntil > now) sb.append(" <#a0f0ff>OVERCLOCK ").append(DrillMath.fmt((s.overclockUntil - now) / 1000.0)).append("s</#a0f0ff>");
        if (s.burstUntil > now) sb.append(" <aqua>BURST ").append(DrillMath.fmt((s.burstUntil - now) / 1000.0)).append("s</aqua>");
        if (s.flashUntil > now && s.flash != null) sb.append("  <dark_gray>·</dark_gray> ").append(s.flash);
        return sb.toString();
    }

    private static Location eyeFront(Player p) {
        return p.getEyeLocation().add(p.getLocation().getDirection().multiply(0.8));
    }

    // ---- attribute modifiers ----

    private static void addModifier(Player p, NamespacedKey key, double multiplyAmount) {
        AttributeInstance inst = p.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if (inst == null) return;
        removeModifier(p, key);
        inst.addModifier(new AttributeModifier(key, multiplyAmount, AttributeModifier.Operation.MULTIPLY_SCALAR_1, EquipmentSlotGroup.ANY));
    }

    private static void removeModifier(Player p, NamespacedKey key) {
        AttributeInstance inst = p.getAttribute(Attribute.BLOCK_BREAK_SPEED);
        if (inst == null) return;
        for (AttributeModifier m : List.copyOf(inst.getModifiers())) {
            if (key.equals(m.getKey())) inst.removeModifier(m);
        }
    }

    /** Removes every drill speed modifier (join, quit, disable). */
    public static void clearModifiers(Player p) {
        for (NamespacedKey k : ALL_KEYS) removeModifier(p, k);
    }
}
