package dev.spacepunk.prison.combat;

import dev.spacepunk.prison.combat.CombatConfig.ItemDef;
import dev.spacepunk.prison.combat.CombatConfig.PlatingDef;
import dev.spacepunk.prison.combat.CombatConfig.WeaponDef;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Combat items: salvage, Override Chips and consumables ("item:<id>"), melee weapons ("weapon:<id>") and Hull
 * Plating pieces ("plating:<set>:<slot>"). The id lives in the item's persistent data, so renames never break them.
 */
final class CombatItems {
    static final String[] PLATING_SLOTS = {"helmet", "chest", "legs", "boots"};

    private final NamespacedKey idKey;
    private CombatConfig cfg;

    CombatItems(Plugin plugin, CombatConfig cfg) {
        this.idKey = new NamespacedKey(plugin, "combat_item");
        this.cfg = cfg;
    }

    void config(CombatConfig cfg) { this.cfg = cfg; }

    /** "item:scrap_servo", "weapon:shock_baton", "plating:riot:chest" or null. */
    String id(ItemStack it) {
        if (it == null || it.getType().isAir() || !it.hasItemMeta()) return null;
        return it.getItemMeta().getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
    }

    /** Item id (the part after "item:") or null. */
    String itemId(ItemStack it) {
        String id = id(it);
        return id != null && id.startsWith("item:") ? id.substring(5) : null;
    }

    WeaponDef weapon(ItemStack it) {
        String id = id(it);
        return id != null && id.startsWith("weapon:") ? cfg.weapons.get(id.substring(7)) : null;
    }

    PlatingDef plating(ItemStack it) {
        String id = id(it);
        if (id == null || !id.startsWith("plating:")) return null;
        String[] parts = id.split(":");
        return parts.length >= 2 ? cfg.plating.get(parts[1]) : null;
    }

    ItemStack item(String id, int amount) {
        ItemDef d = cfg.items.get(id);
        if (d == null) return null;
        ItemStack it = new ItemStack(d.material(), Math.max(1, Math.min(amount, d.material().getMaxStackSize())));
        ItemMeta m = it.getItemMeta();
        m.displayName(Text.item(d.name()));
        List<String> lore = new ArrayList<>();
        lore.add("<dark_gray>Combat salvage");
        if (!d.lore().isBlank()) lore.add("<#8a8070><i>" + d.lore());
        if (d.sell() > 0) lore.add("<gray>Sells at the Quartermaster");
        if (id.startsWith("chip_")) lore.add("<#ffb43a>Boss summon item");
        m.lore(Text.lore(lore));
        m.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, "item:" + id);
        if (cfg.itemModels) m.setItemModel(new NamespacedKey("spacepunk", "combat/" + id));
        if (id.startsWith("chip_")) m.setEnchantmentGlintOverride(true);
        it.setItemMeta(m);
        return it;
    }

    ItemStack weapon(String id) {
        WeaponDef w = cfg.weapons.get(id);
        if (w == null) return null;
        ItemStack it = new ItemStack(w.material());
        ItemMeta m = it.getItemMeta();
        m.displayName(Text.item(w.name()));
        m.lore(Text.lore(List.of("<dark_gray>Melee weapon",
                "<#8a8070><i>" + w.lore(),
                "",
                "<gray>+<white>" + fmt(w.damage()) + "</white> damage to hull threats",
                "<dark_gray>Bonus only applies in the Derelict Hulls")));
        m.setUnbreakable(true);
        m.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
        m.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, "weapon:" + id);
        if (cfg.itemModels) m.setItemModel(new NamespacedKey("spacepunk", "combat/weapon/" + id));
        it.setItemMeta(m);
        return it;
    }

    ItemStack plating(String set, String slot) {
        PlatingDef p = cfg.plating.get(set);
        if (p == null) return null;
        Material mat = switch (slot) {
            case "helmet" -> Material.LEATHER_HELMET;
            case "chest" -> Material.LEATHER_CHESTPLATE;
            case "legs" -> Material.LEATHER_LEGGINGS;
            default -> Material.LEATHER_BOOTS;
        };
        ItemStack it = new ItemStack(mat);
        ItemMeta m = it.getItemMeta();
        String piece = switch (slot) {
            case "helmet" -> "Visor";
            case "chest" -> "Chestplate";
            case "legs" -> "Greaves";
            default -> "Boots";
        };
        m.displayName(Text.item(p.name() + " " + piece));
        m.lore(Text.lore(List.of("<dark_gray>Hull Plating",
                "<gray>-<white>" + Math.round(p.resist() * 100) + "%</white> damage from hull threats",
                "<gray>Full set of 4: another <white>-" + Math.round(p.resist() * 100) + "%</white>",
                "<dark_gray>Only protects against monsters")));
        m.setUnbreakable(true);
        m.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_DYE);
        if (m instanceof LeatherArmorMeta lm) lm.setColor(p.color());
        m.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, "plating:" + set + ":" + slot);
        it.setItemMeta(m);
        return it;
    }

    /** "item:x" / "weapon:x" / "plating:set:slot" -> a fresh stack. */
    ItemStack create(String fullId, int amount) {
        if (fullId == null) return null;
        String[] parts = fullId.split(":");
        return switch (parts[0].toLowerCase(Locale.ROOT)) {
            case "item" -> parts.length > 1 ? item(parts[1], amount) : null;
            case "weapon" -> parts.length > 1 ? weapon(parts[1]) : null;
            case "plating" -> parts.length > 2 ? plating(parts[1], parts[2]) : null;
            default -> null;
        };
    }

    String name(String itemId) {
        ItemDef d = cfg.items.get(itemId);
        return d == null ? itemId : d.name();
    }

    /** Damage reduction from worn Hull Plating against monsters: each piece gives its set's resist, a full set one more. */
    double platingResist(org.bukkit.entity.Player p) {
        double total = 0;
        String set = null;
        int same = 0;
        for (ItemStack a : p.getInventory().getArmorContents()) {
            PlatingDef d = plating(a);
            if (d == null) continue;
            total += d.resist();
            if (set == null) set = d.id();
            if (set.equals(d.id())) same++;
        }
        if (same == 4) total += cfg.plating.get(set).resist();
        return Math.min(0.6, total);
    }

    static EquipmentSlot slot(String slot) {
        return switch (slot) {
            case "helmet" -> EquipmentSlot.HEAD;
            case "chest" -> EquipmentSlot.CHEST;
            case "legs" -> EquipmentSlot.LEGS;
            default -> EquipmentSlot.FEET;
        };
    }

    static String fmt(double d) {
        return d == Math.floor(d) ? String.valueOf((long) d) : String.format(Locale.ROOT, "%.1f", d);
    }
}
