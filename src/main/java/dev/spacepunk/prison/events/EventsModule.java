package dev.spacepunk.prison.events;

import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.core.FeatureModule;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.List;

/**
 * Server-wide events: Station Broadcasts (timed boosts like Motherlode Shift, x2 ore), the Station Fund (players pool Tokens
 * to call a broadcast) and the Station Overseer election (the winner's perks apply to everyone for a term).
 * Boosts are published through {@link dev.spacepunk.prison.api.Boosts}.
 */
public final class EventsModule implements FeatureModule {
    private SpacepunkPrison plugin;
    private EventsStore store;
    private EventsManager manager;
    private EventsMenu menu;
    private BukkitTask ticker, slow, saver;

    @Override public String id() { return "events"; }

    @Override
    public void enable(SpacepunkPrison plugin) throws Exception {
        this.plugin = plugin;
        store = new EventsStore(plugin);
        store.load();
        manager = new EventsManager(store, EventsConfig.load(loadYaml()));
        menu = new EventsMenu(manager);
        var pm = plugin.getServer().getPluginManager();
        pm.registerEvents(menu, plugin);
        pm.registerEvents(new EventsListener(manager), plugin);
        plugin.addCommand("events", "Station Broadcasts, boosts and the Station Fund", List.of("event", "broadcasts", "boosts"),
                EventsCommands.events(this));
        plugin.addCommand("overseer", "Vote for the Station Overseer", List.of("vote", "election", "elect"),
                EventsCommands.overseer(this));
        manager.start();
        ticker = Bukkit.getScheduler().runTaskTimer(plugin, manager::tick, 20L, 20L);
        slow = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            manager.refreshSidebars();
            menu.refreshAll();
        }, 40L, 100L);
        saver = Bukkit.getScheduler().runTaskTimer(plugin, store::flushAsync, 200L, 200L);
    }

    @Override
    public void disable() {
        if (ticker != null) ticker.cancel();
        if (slow != null) slow.cancel();
        if (saver != null) saver.cancel();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof EventsMenu.Holder) p.closeInventory();
        }
        if (manager != null) manager.shutdown();
        if (store != null) store.flushSync();
    }

    void reload() {
        try {
            manager.config(EventsConfig.load(loadYaml()));
        } catch (Exception e) {
            plugin.getLogger().severe("events.yml reload failed, keeping the old config: " + e.getMessage());
        }
    }

    private YamlConfiguration loadYaml() {
        File file = new File(plugin.getDataFolder(), "events.yml");
        if (!file.exists()) plugin.saveResource("events.yml", false);
        return YamlConfiguration.loadConfiguration(file);
    }

    EventsManager manager() { return manager; }

    EventsMenu menu() { return menu; }

    EventsStore store() { return store; }
}
