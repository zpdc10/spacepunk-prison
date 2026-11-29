package dev.spacepunk.prison.api;

import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Melee weapons for the Undercroft PvP rings and the Derelict Hulls. Implemented by the melee module. Other modules
 * use this to hand out weapons (the combat Quartermaster crafts the hull line, crates, quests) and to recognise them.
 * Main thread only.
 */
public interface MeleeService {
    /** Weapon ids from melee.yml, in config order, e.g. "pipe_wrench", "chainblade". */
    List<String> weaponIds();

    /** Coloured display name (MiniMessage) of a weapon id, or the id itself if unknown. */
    String weaponName(String weaponId);

    /** A fresh Mk I weapon with a newly rolled hidden quirk, or empty if the id is unknown. */
    Optional<ItemStack> createWeapon(String weaponId);

    /** Weapon id if the item is a melee weapon, else empty. */
    Optional<String> weaponId(ItemStack item);

    /** Weapon id of the last melee hit on this player within a few seconds (cleared by a later gun hit). */
    Optional<String> lastHitBy(UUID victim);
}
