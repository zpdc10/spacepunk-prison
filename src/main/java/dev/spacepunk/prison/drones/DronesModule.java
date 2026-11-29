package dev.spacepunk.prison.drones;

import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.api.DroneService;
import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.ProfileService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.core.FeatureModule;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.List;

/** Companion drones: /drone (the Drone Bay), follower displays, XP and bonuses. Config: drones.yml. */
public final class DronesModule implements FeatureModule {
    private SpacepunkPrison plugin;
    private DronesManager manager;
    private DronesMenu menu;
    private BukkitTask ticker;

    @Override public String id() { return "drones"; }

    @Override
    public void enable(SpacepunkPrison plugin) {
        this.plugin = plugin;
        manager = new DronesManager(plugin, new DronesConfig(loadYaml()));
        menu = new DronesMenu(manager);
        Services.register(DroneService.class, manager);
        var pm = plugin.getServer().getPluginManager();
        pm.registerEvents(menu, plugin);
        pm.registerEvents(new DronesListener(manager), plugin);
        Objectives.register(ObjectiveTypes.DRONE_LEVEL, "Drone level");
        plugin.addCommand("drone", "Your companion drones", List.of("drones"), (src, args) -> {
            if (args.length > 0 && args[0].equalsIgnoreCase("reload") && src.getSender().hasPermission("spacepunk.admin")) {
                reload();
                Text.send(src.getSender(), "<green>drones.yml reloaded.");
                return;
            }
            if (args.length > 1 && args[0].equalsIgnoreCase("xp") && src.getSender().hasPermission("spacepunk.admin")
                    && src.getSender() instanceof Player p) {
                try { manager.addXp(p, Double.parseDouble(args[1])); } catch (NumberFormatException ignored) {}
                return;
            }
            if (!(src.getSender() instanceof Player p)) { Text.send(src.getSender(), "<red>Players only."); return; }
            if (args.length > 0 && args[0].equalsIgnoreCase("hide")) { manager.toggleHidden(p); return; }
            if (args.length > 0 && args[0].equalsIgnoreCase("recall")) { manager.recall(p); return; }
            if (manager.data(p.getUniqueId()) == null) { Text.send(p, "<red>Your profile is still loading."); return; }
            menu.open(p);
        });
        manager.cleanupStray();
        Services.find(ProfileService.class).ifPresent(ps -> {
            for (Player p : Bukkit.getOnlinePlayers()) ps.get(p.getUniqueId()).ifPresent(prof -> manager.load(p.getUniqueId(), prof));
        });
        startTicker();
    }

    private void startTicker() {
        if (ticker != null) ticker.cancel();
        ticker = Bukkit.getScheduler().runTaskTimer(plugin, manager::tick, 20L, manager.cfg().updateTicks);
    }

    @Override
    public void disable() {
        if (ticker != null) ticker.cancel();
        if (manager != null) manager.despawnAll();
    }

    void reload() {
        try {
            manager.config(new DronesConfig(loadYaml()));
            startTicker();
        } catch (Exception e) {
            plugin.getLogger().severe("drones.yml reload failed, keeping the old config: " + e.getMessage());
        }
    }

    private YamlConfiguration loadYaml() {
        File file = new File(plugin.getDataFolder(), "drones.yml");
        if (!file.exists()) plugin.saveResource("drones.yml", false);
        return YamlConfiguration.loadConfiguration(file);
    }
}
