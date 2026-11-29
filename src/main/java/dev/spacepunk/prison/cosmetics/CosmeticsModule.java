package dev.spacepunk.prison.cosmetics;

import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.api.CosmeticsService;
import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.ProfileService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.core.FeatureModule;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Cosmetics: chat titles, drill skins and particle trails, the wardrobe (/cosmetics) and the station's Cosmetics
 * Boutique. Other modules unlock cosmetics through {@link CosmeticsService}. Config: cosmetics.yml.
 */
public final class CosmeticsModule implements FeatureModule {
    private SpacepunkPrison plugin;
    private CosmeticsManager manager;
    private CosmeticsMenu menu;
    private BukkitTask trailTask;

    @Override public String id() { return "cosmetics"; }

    @Override
    public void enable(SpacepunkPrison plugin) {
        this.plugin = plugin;
        manager = new CosmeticsManager(plugin, new CosmeticsConfig(loadYaml()));
        menu = new CosmeticsMenu(manager);
        manager.menu(menu);
        Services.register(CosmeticsService.class, manager);
        var pm = plugin.getServer().getPluginManager();
        pm.registerEvents(menu, plugin);
        pm.registerEvents(new CosmeticsListener(manager), plugin);
        CosmeticsCommand cmd = new CosmeticsCommand(this);
        plugin.addCommand("cosmetics", "Titles, drill skins and trails", List.of("wardrobe", "cos"), cmd);
        plugin.addCommand("boutique", "The Cosmetics Boutique", List.of(), (src, args) -> cmd.execute(src, new String[]{"shop"}));
        Objectives.register(ObjectiveTypes.COSMETIC_UNLOCK, "Unlock cosmetics");
        startTrails();
        // Players already online (plugin reload).
        Services.find(ProfileService.class).ifPresent(ps -> {
            for (Player p : Bukkit.getOnlinePlayers()) ps.get(p.getUniqueId()).ifPresent(prof -> manager.load(p.getUniqueId(), prof));
        });
    }

    private void startTrails() {
        if (trailTask != null) trailTask.cancel();
        int every = manager.cfg().trailInterval;
        trailTask = Bukkit.getScheduler().runTaskTimer(plugin, manager::tickTrails, every, every);
    }

    @Override
    public void disable() {
        if (trailTask != null) trailTask.cancel();
    }

    void reload() {
        try {
            manager.config(new CosmeticsConfig(loadYaml()));
            startTrails();
        } catch (Exception e) {
            plugin.getLogger().severe("cosmetics.yml reload failed, keeping the old config: " + e.getMessage());
        }
    }

    private YamlConfiguration loadYaml() {
        File file = new File(plugin.getDataFolder(), "cosmetics.yml");
        if (!file.exists()) plugin.saveResource("cosmetics.yml", false);
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        var res = plugin.getResource("cosmetics.yml");
        if (res != null) y.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(res, StandardCharsets.UTF_8)));
        return y;
    }

    CosmeticsManager manager() { return manager; }
    CosmeticsMenu menu() { return menu; }
}
