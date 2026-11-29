package dev.spacepunk.prison.exchange;

import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.core.FeatureModule;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.List;

/**
 * The Commodity Exchange: a player order book (buy orders and sell offers) for ore, fish, workshop goods and scrap
 * parts. Unlike the Black Market (one-off item listings) and /trade (a direct swap), it pools everyone's orders per
 * commodity and matches them by price. Player guide: wiki/docs/systems/exchange.md.
 */
public final class ExchangeModule implements FeatureModule {
    private SpacepunkPrison plugin;
    private ExchangeStore store;
    private ExchangeManager manager;
    private ExchangeMenu menu;
    private ExchangeConfig cfg;
    private final Commodities commodities = new Commodities();
    private BukkitTask ticker, saver;

    @Override public String id() { return "exchange"; }

    @Override
    public void enable(SpacepunkPrison plugin) throws Exception {
        this.plugin = plugin;
        store = new ExchangeStore(plugin);
        store.load();
        cfg = ExchangeConfig.load(loadYaml());
        manager = new ExchangeManager(store, commodities, cfg);
        menu = new ExchangeMenu(plugin, manager);
        var pm = plugin.getServer().getPluginManager();
        pm.registerEvents(menu, plugin);
        pm.registerEvents(new ExchangeListener(this), plugin);
        plugin.addCommand("exchange", "The Commodity Exchange: buy and sell orders for ore, fish, goods and parts",
                List.of("cx", "commodities", "exch"), new ExchangeCommand(this));
        // Every other module's services are registered once the plugin has enabled.
        Bukkit.getScheduler().runTask(plugin, () -> commodities.build(cfg));
        ticker = Bukkit.getScheduler().runTaskTimer(plugin, manager::tick, 20L * 60, 20L * 60);
        saver = Bukkit.getScheduler().runTaskTimer(plugin, store::flushAsync, 20L * 10, 20L * 10);
    }

    @Override
    public void disable() {
        if (ticker != null) ticker.cancel();
        if (saver != null) saver.cancel();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof ExchangeMenu.Holder) p.closeInventory();
        }
        if (store != null) store.flushSync();
    }

    /** Builds the commodity list if it isn't yet (e.g. a command right at startup). */
    void ensureCommodities() {
        if (commodities.isEmpty()) commodities.build(cfg);
    }

    void reload() {
        try {
            cfg = ExchangeConfig.load(loadYaml());
            manager.config(cfg);
            commodities.build(cfg);
        } catch (Exception e) {
            plugin.getLogger().severe("exchange.yml reload failed, keeping the old config: " + e.getMessage());
        }
    }

    private YamlConfiguration loadYaml() {
        File file = new File(plugin.getDataFolder(), "exchange.yml");
        if (!file.exists()) plugin.saveResource("exchange.yml", false);
        return YamlConfiguration.loadConfiguration(file);
    }

    ExchangeManager manager() { return manager; }

    ExchangeMenu menu() { return menu; }
}
