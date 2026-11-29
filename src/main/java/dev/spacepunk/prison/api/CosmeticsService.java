package dev.spacepunk.prison.api;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Cosmetics: chat titles, drill skins and particle trails. Implemented by the cosmetics module, which owns the
 * wardrobe (owning and equipping), the station's Cosmetics Boutique (shop) and the chat format that shows titles.
 * Other modules unlock cosmetics through {@link #grant} (achievements, prestige milestones, events...). They can
 * also define their own cosmetics in code with {@link #define}, for example prestige milestone titles, instead of
 * adding them to cosmetics.yml. Main thread; owned/equipped state is only readable for online, loaded players.
 */
public interface CosmeticsService {
    enum Kind { TITLE, DRILL_SKIN, TRAIL }

    /**
     * One cosmetic.
     *
     * @param id      unique, lower-case, e.g. "title_paroled", "skin_brass_baron", "trail_embers"
     * @param kind    what it is
     * @param name    MiniMessage display name, e.g. "<gold>Paroled"
     * @param value   TITLE: the MiniMessage tag shown before the name in chat and the tab list, e.g.
     *                "<gold>[Paroled]". DRILL_SKIN: the resource pack item model key without namespace, e.g.
     *                "drill_skin/brass_baron". TRAIL: a trail spec "PARTICLE[:#rrggbb][:style]" (see cosmetics.yml).
     * @param rarity  "common", "rare", "epic", "legendary" or "mythic" (menu colour/sorting)
     * @param source  how players get it, shown in the boutique when it isn't for sale, e.g. "Prestige 5 milestone"
     */
    record Definition(String id, Kind kind, String name, String value, String rarity, String source) {}

    /** Adds or replaces a cosmetic defined in code. Call from your module's enable() (cosmetics loads before you). */
    void define(Definition definition);

    Optional<Definition> definition(String id);

    /** Every cosmetic of one kind, in config/definition order. */
    List<Definition> all(Kind kind);

    /** True if the player owns this cosmetic. Online players only. */
    boolean owns(UUID player, String id);

    /**
     * Unlocks a cosmetic for an online player and tells them (source is shown, e.g. "Prestige 5"). Returns false if the
     * id is unknown, the player isn't loaded, or they already own it.
     */
    boolean grant(UUID player, String id, String source);

    /** Equipped cosmetic id of a kind, if any. */
    Optional<String> equipped(UUID player, Kind kind);

    /** Equips an owned cosmetic (null id unequips). False if not owned. Refreshes the drill item for skins. */
    boolean equip(UUID player, Kind kind, String id);

    /** The equipped title tag as MiniMessage (e.g. "<gold>[Paroled]"), or null for none. For tab lists/nametags. */
    String titleTag(UUID player);

    /** Item model key (no namespace) of the equipped drill skin, e.g. "drill_skin/brass_baron", or null for none. */
    String drillSkinModel(UUID player);

    /** Opens the wardrobe (owned cosmetics, equip/unequip). */
    void openWardrobe(org.bukkit.entity.Player player);
}
