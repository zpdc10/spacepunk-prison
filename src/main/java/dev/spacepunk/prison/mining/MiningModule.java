package dev.spacepunk.prison.mining;

import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.api.MiningService;
import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.ProfileService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.core.FeatureModule;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.List;

/**
 * Mining depth: the Mining skill (level 1-50 with perks, kept through prestige), ore collections (one per block type,
 * tiers pay Tokens + XP and raise that ore's price) and random mine events (Ore Surge, Gas Leak, Cave-In, Patrol
 * Drone) in mines with players in them. Reads mines through {@link dev.spacepunk.prison.api.MineService}.
 */
public final class MiningModule implements FeatureModule {
    private SpacepunkPrison plugin;
    private MiningManager manager;
    private MineEvents events;
    private MiningMenu menu;

    @Override public String id() { return "mining"; }

    @Override
    public void enable(SpacepunkPrison plugin) throws Exception {
        this.plugin = plugin;
        manager = new MiningManager(plugin.getLogger(), loadConfig());
        events = new MineEvents(plugin, manager);
        manager.events(events);
        menu = new MiningMenu(manager);
        Services.register(MiningService.class, manager);
        Objectives.register(ObjectiveTypes.MINE_EVENT, "Take part in mine events");
        Objectives.register(ObjectiveTypes.MINING_LEVEL, "Reach Mining levels");

        var pm = plugin.getServer().getPluginManager();
        pm.registerEvents(new MiningListener(manager, events), plugin);
        pm.registerEvents(menu, plugin);
        plugin.addCommand("mining", "Mining level, perks, ore collections and mine events",
                List.of("mininglevel", "ores"), MiningCommands.player(this));
        plugin.addCommand("miningadmin", "Admins: mine events and Mining levels", List.of(), MiningCommands.admin(this));

        ProfileService profiles = Services.get(ProfileService.class);
        for (Player p : Bukkit.getOnlinePlayers()) profiles.get(p.getUniqueId()).ifPresent(manager::load);
        events.start();
        // Every few minutes, write mining data into profiles so the core autosave picks it up.
        Bukkit.getScheduler().runTaskTimer(plugin, manager::saveAll, 20L * 120, 20L * 120);
    }

    @Override
    public void disable() {
        if (manager == null) return;
        events.stop();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof MiningMenu.Holder) p.closeInventory();
        }
        manager.saveAll();
    }

    /** Reloads mining.yml. Returns an error, or null. */
    String reload() {
        try {
            manager.cfg(loadConfig());
            manager.resetCollectionOrder();
            return null;
        } catch (Exception e) {
            return "mining.yml reload failed, keeping the old config: " + e.getMessage();
        }
    }

    private MiningConfig loadConfig() {
        File file = new File(plugin.getDataFolder(), "mining.yml");
        if (!file.exists()) plugin.saveResource("mining.yml", false);
        return new MiningConfig(YamlConfiguration.loadConfiguration(file));
    }

    MiningManager manager() { return manager; }

    MiningMenu menu() { return menu; }
}
