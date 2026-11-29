package dev.spacepunk.prison.api;

import org.bukkit.Location;
import org.bukkit.entity.Entity;

import java.util.UUID;

/**
 * PvE combat in the Derelict Hulls: infested hull sections, bosses, bounties and the Derelict Run raid. Implemented
 * by the combat module. Guns ask {@link #pveZone} so they can fire at monsters there (players still can't be hurt:
 * PvP stays Undercroft-only). Main thread only.
 */
public interface CombatService {
    /** True where hull monsters live and guns may fire at them (the Derelict Hulls world). Never PvP. */
    boolean pveZone(Location location);

    /** True if the entity is one of the combat module's monsters, bosses or bounty targets. */
    boolean isMonster(Entity entity);

    /** Combat Rating level (1 = new), from monster kills. Online players only; 1 if unknown. */
    int combatLevel(UUID player);

    /** Bounty Level (0-9) in a threat family ("security", "vermin", "reactor"). 0 if unknown. */
    int bountyLevel(UUID player, String family);
}
