package dev.spacepunk.prison.melee;

import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.api.MeleeService;
import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.core.FeatureModule;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.List;

/**
 * Melee weapons for the Undercroft PvP rings and the Derelict Hulls: eight weapons with traits and right-click
 * abilities, Mk I-V upgrades and hidden quirks, crafted at the Armory (/armory) or the hull Quartermaster.
 * See docs/MELEE.md.
 */
public final class MeleeModule implements FeatureModule {
    private SpacepunkPrison plugin;
    private MeleeManager manager;
    private ArmoryMenu menu;
    private MeleeListener listener;
    private BukkitTask dots, hud;

    @Override public String id() { return "melee"; }

    @Override
    public void enable(SpacepunkPrison plugin) {
        this.plugin = plugin;
        MeleeConfig cfg = loadConfig();
        manager = new MeleeManager(plugin, cfg, new MeleeItems(plugin, cfg));
        Services.register(MeleeService.class, manager);
        listener = new MeleeListener(manager);
        menu = new ArmoryMenu(manager);
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
        plugin.getServer().getPluginManager().registerEvents(menu, plugin);
        MeleeCommands commands = new MeleeCommands(this);
        plugin.addCommand("armory", "Craft, upgrade and retune melee weapons", List.of(), commands.armory());
        plugin.addCommand("melee", "How melee weapons work (and admin tools)", List.of(), commands.melee());
        Objectives.register(ObjectiveTypes.MELEE_KILL, "Melee kills");
        dots = plugin.getServer().getScheduler().runTaskTimer(plugin, manager::tickDots, 10L, 10L);
        hud = plugin.getServer().getScheduler().runTaskTimer(plugin, manager::tickHud, 7L, 5L);
        plugin.getLogger().info("[melee] " + cfg.weapons.size() + " weapons, " + cfg.quirks.size() + " quirks, "
                + cfg.flaws.size() + " flaws");
    }

    @Override
    public void disable() {
        if (dots != null) dots.cancel();
        if (hud != null) hud.cancel();
        if (listener != null) HandlerList.unregisterAll(listener);
        if (menu != null) HandlerList.unregisterAll(menu);
        if (manager != null) for (Player p : plugin.getServer().getOnlinePlayers()) manager.forget(p);
    }

    private MeleeConfig loadConfig() {
        File f = new File(plugin.getDataFolder(), "melee.yml");
        if (!f.exists()) plugin.saveResource("melee.yml", false);
        return MeleeConfig.load(f, plugin.getLogger());
    }

    void reload() { manager.config(loadConfig()); }

    MeleeManager manager() { return manager; }
    ArmoryMenu menu() { return menu; }
}
