package dev.spacepunk.prison.prestige;

import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.api.Perks;
import dev.spacepunk.prison.api.ProfileService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.core.FeatureModule;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Prestige rewards: the Shard perk tree (/perks; four branches whose bonuses every module reads through
 * {@link Perks}), milestones every 5 prestiges (/milestones: titles and drill skins through the cosmetics wardrobe,
 * bonus Shards, permanent stats), Head Start, and the hazards inside prestige-only Black Site mines.
 * Config: prestige.yml. Player data: moduleData("prestige").
 */
public final class PrestigeModule implements FeatureModule {
    private SpacepunkPrison plugin;
    private volatile PrestigeConfig config;
    private PerkManager perks;
    private PerkMenu menu;
    private BlackSites blackSites;
    private final List<Listener> listeners = new ArrayList<>();
    private BukkitTask hazardTask, saveTask;

    @Override public String id() { return "prestige"; }

    @Override
    public void enable(SpacepunkPrison plugin) {
        this.plugin = plugin;
        File file = new File(plugin.getDataFolder(), "prestige.yml");
        if (!file.exists()) plugin.saveResource("prestige.yml", false);
        config = PrestigeConfig.load(file, plugin.getLogger());
        perks = new PerkManager(plugin, () -> config);
        Perks.provider(perks);
        menu = new PerkMenu(perks);
        blackSites = new BlackSites(perks);
        listeners.add(new PerkListener(perks));
        listeners.add(menu);
        listeners.add(new Listener() {
            @EventHandler public void onQuit(PlayerQuitEvent e) { blackSites.forget(e.getPlayer().getUniqueId()); }
        });
        for (Listener l : listeners) plugin.getServer().getPluginManager().registerEvents(l, plugin);

        PrestigeCommands commands = new PrestigeCommands(this);
        plugin.addCommand("perks", "Spend Shards on the prestige perk tree", List.of("shards", "perktree"), commands.perks());
        plugin.addCommand("milestones", "Prestige milestone rewards", List.of("prestigerewards"), commands.milestones());
        plugin.addCommand("blacksites", "Prestige-only Black Site mines", List.of("blacksite"), commands.blackSites());
        plugin.addCommand("perkadmin", "Admin: perk tree and milestones", List.of(), commands.admin());

        // Cosmetics (if installed) loads before this module: register milestone titles and skins now.
        perks.defineCosmetics();
        startHazards();
        saveTask = Bukkit.getScheduler().runTaskTimer(plugin, perks::saveAll, 20L * 120, 20L * 120);

        ProfileService profiles = Services.get(ProfileService.class);
        for (Player p : Bukkit.getOnlinePlayers()) {
            profiles.get(p.getUniqueId()).ifPresent(prof -> {
                perks.load(prof);
                perks.claimMilestones(p);
            });
        }
        plugin.getLogger().info("[prestige] " + config.perks.size() + " perks in " + config.branches.size() + " branches, "
                + config.milestones.size() + " milestones");
    }

    private void startHazards() {
        if (hazardTask != null) hazardTask.cancel();
        long period = 20L * config.hazardCheckSeconds;
        hazardTask = Bukkit.getScheduler().runTaskTimer(plugin, blackSites::tick, period, period);
    }

    @Override
    public void disable() {
        if (hazardTask != null) hazardTask.cancel();
        if (saveTask != null) saveTask.cancel();
        listeners.forEach(HandlerList::unregisterAll);
        listeners.clear();
        if (perks != null) {
            perks.saveAll();
            for (Player p : Bukkit.getOnlinePlayers()) perks.clearHealth(p);
        }
        Perks.provider(null);
    }

    void reload() {
        config = PrestigeConfig.load(new File(plugin.getDataFolder(), "prestige.yml"), plugin.getLogger());
        perks.defineCosmetics();
        perks.recomputeAll();
        startHazards();
    }

    PerkManager perks() { return perks; }
    PerkMenu menu() { return menu; }
}
