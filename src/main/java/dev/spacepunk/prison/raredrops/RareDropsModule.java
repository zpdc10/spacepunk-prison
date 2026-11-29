package dev.spacepunk.prison.raredrops;

import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.api.ProfileService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.core.FeatureModule;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.List;

/**
 * Rare drops while mining: tiered finds (Common to Mythic) with announcements, collectible relics with
 * per-deck collections, salvage caches, blueprint fragments that decode into module schematics, and scrap parts
 * (salvaged electronics) that drop from every activity.
 */
public final class RareDropsModule implements FeatureModule {
    private SpacepunkPrison plugin;
    private RareDropsManager manager;
    private SalvageMenu menu;

    @Override public String id() { return "raredrops"; }

    @Override
    public void enable(SpacepunkPrison plugin) throws Exception {
        this.plugin = plugin;
        RareConfig cfg = loadConfig();
        manager = new RareDropsManager(plugin.getLogger(), new RareItems(plugin, cfg), cfg);
        menu = new SalvageMenu(manager);
        ScrapManager scrap = new ScrapManager(manager);
        Services.register(dev.spacepunk.prison.api.ScrapService.class, scrap);
        dev.spacepunk.prison.api.Objectives.register(dev.spacepunk.prison.api.ObjectiveTypes.SCRAP_FIND, "Salvage scrap parts");
        var pm = plugin.getServer().getPluginManager();
        pm.registerEvents(new RareListener(manager, scrap), plugin);
        pm.registerEvents(menu, plugin);
        plugin.addCommand("salvage", "Rare drops: collections, blueprint assembly, stash",
                List.of("relics", "collections", "raredrops"), new SalvageCommand(this));

        ProfileService profiles = Services.get(ProfileService.class);
        for (Player p : Bukkit.getOnlinePlayers()) profiles.get(p.getUniqueId()).ifPresent(manager::load);
    }

    @Override
    public void disable() {
        if (manager == null) return;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof SalvageMenu.Holder) p.closeInventory();
            manager.save(p.getUniqueId());
        }
    }

    void reload() {
        try {
            manager.config(loadConfig());
        } catch (Exception e) {
            plugin.getLogger().severe("raredrops.yml reload failed, keeping the old config: " + e.getMessage());
        }
    }

    private RareConfig loadConfig() throws Exception {
        File file = new File(plugin.getDataFolder(), "raredrops.yml");
        if (!file.exists()) plugin.saveResource("raredrops.yml", false);
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        // Scrap sources added by later updates (e.g. combat, boss, raid) show up without wiping the server's edits.
        var in = plugin.getResource("raredrops.yml");
        if (in != null) {
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            var src = defaults.getConfigurationSection("scrap.sources");
            if (src != null && y.isConfigurationSection("scrap")) {
                for (String key : src.getKeys(false)) {
                    var cs = src.getConfigurationSection(key);
                    if (cs != null && !y.contains("scrap.sources." + key)) y.createSection("scrap.sources." + key, cs.getValues(false));
                }
            }
        }
        return RareConfig.load(y, plugin.getLogger());
    }

    RareDropsManager manager() { return manager; }

    SalvageMenu menu() { return menu; }
}
