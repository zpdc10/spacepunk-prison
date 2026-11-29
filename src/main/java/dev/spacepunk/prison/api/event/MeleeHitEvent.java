package dev.spacepunk.prison.api.event;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired by the melee module after a melee weapon hit landed on a player (in a PvP zone) or a combat monster: the
 * direct swing, not traits, abilities or damage over time. Informational (skills, achievements, stats). Main thread.
 */
public class MeleeHitEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player attacker;
    private final LivingEntity target;
    private final String weaponId;
    private final double damage;
    private final boolean pvp;
    private final boolean fullCharge;

    public MeleeHitEvent(Player attacker, LivingEntity target, String weaponId, double damage, boolean pvp, boolean fullCharge) {
        this.attacker = attacker;
        this.target = target;
        this.weaponId = weaponId;
        this.damage = damage;
        this.pvp = pvp;
        this.fullCharge = fullCharge;
    }

    public Player attacker() { return attacker; }
    public LivingEntity target() { return target; }
    /** melee.yml weapon id, e.g. "shock_baton". */
    public String weaponId() { return weaponId; }
    /** Damage of the hit: final damage on a player; on a monster, the melee damage before the combat module's multipliers. */
    public double damage() { return damage; }
    /** True if the target is a player. */
    public boolean pvp() { return pvp; }
    /** True if the swing was fully charged. */
    public boolean fullCharge() { return fullCharge; }

    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
