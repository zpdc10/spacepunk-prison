package dev.spacepunk.prison.cosmetics;

import dev.spacepunk.prison.api.CosmeticsService.Definition;
import dev.spacepunk.prison.api.CosmeticsService.Kind;
import dev.spacepunk.prison.api.Currency;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Parsed cosmetics.yml. Immutable; a reload builds a new one. */
final class CosmeticsConfig {
    /** A shop price; null currency = not for sale. */
    record Price(Currency currency, long amount) {}

    record Entry(Definition def, Price price, int minGrade, int minPrestige, Material icon) {}

    final boolean chatEnabled;
    final String chatFormat;
    final boolean useItemModels;
    final int trailInterval;
    final double trailViewRange;
    final Set<String> trailDisabledWorlds;
    final List<String> starter;
    final Map<String, Entry> entries = new LinkedHashMap<>();
    final Map<String, String> rarityColors = new LinkedHashMap<>();

    CosmeticsConfig(YamlConfiguration y) {
        chatEnabled = y.getBoolean("chat.enabled", true);
        chatFormat = y.getString("chat.format", "<title><gang><gray><name></gray> <dark_gray>»</dark_gray> <white><message>");
        useItemModels = y.getBoolean("use-item-models", true);
        starter = y.getStringList("starter");
        trailInterval = Math.max(1, y.getInt("trail-settings.interval-ticks", 3));
        trailViewRange = y.getDouble("trail-settings.view-range", 32);
        trailDisabledWorlds = new HashSet<>(y.getStringList("trail-settings.disabled-worlds"));
        ConfigurationSection rc = y.getConfigurationSection("rarity-colors");
        if (rc != null) for (String k : rc.getKeys(false)) rarityColors.put(k, rc.getString(k));
        load(y.getConfigurationSection("titles"), Kind.TITLE, Material.NAME_TAG);
        load(y.getConfigurationSection("drill-skins"), Kind.DRILL_SKIN, Material.IRON_PICKAXE);
        load(y.getConfigurationSection("trails"), Kind.TRAIL, Material.BLAZE_POWDER);
    }

    private void load(ConfigurationSection sec, Kind kind, Material defIcon) {
        if (sec == null) return;
        for (String id : sec.getKeys(false)) {
            ConfigurationSection c = sec.getConfigurationSection(id);
            if (c == null) continue; // not a cosmetic
            String value = switch (kind) {
                case TITLE -> c.getString("tag", "<gray>[" + id + "]");
                case DRILL_SKIN -> c.getString("model", "drill_skin/" + id);
                case TRAIL -> c.getString("particle", "FLAME") + ":" + c.getString("color", "") + ":" + c.getString("style", "feet");
            };
            Definition def = new Definition(id.toLowerCase(Locale.ROOT), kind, c.getString("name", id), value,
                    c.getString("rarity", "common").toLowerCase(Locale.ROOT), c.getString("source", ""));
            Price price = null;
            if (c.contains("tokens")) price = new Price(Currency.TOKENS, c.getLong("tokens"));
            else if (c.contains("shards")) price = new Price(Currency.SHARDS, c.getLong("shards"));
            else if (c.contains("credits")) price = new Price(Currency.CREDITS, c.getLong("credits"));
            Material icon = Material.matchMaterial(c.getString("icon", defIcon.name()));
            entries.put(def.id(), new Entry(def, price, c.getInt("min-grade", 0), c.getInt("min-prestige", 0),
                    icon == null ? defIcon : icon));
        }
    }

    String rarityColor(String rarity) { return rarityColors.getOrDefault(rarity, "<gray>"); }

    static List<String> rarities() { return new ArrayList<>(List.of("common", "rare", "epic", "legendary", "mythic")); }
}
