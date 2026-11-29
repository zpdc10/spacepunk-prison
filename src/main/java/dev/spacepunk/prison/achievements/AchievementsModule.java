package dev.spacepunk.prison.achievements;

import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.api.AchievementService;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Achievements: /achievements, progress from objective reports and stats, points and milestone rewards. */
public final class AchievementsModule implements FeatureModule {
    private SpacepunkPrison plugin;
    private AchievementsManager manager;
    private AchievementsMenu menu;
    private BukkitTask ticker;

    @Override public String id() { return "achievements"; }

    @Override
    public void enable(SpacepunkPrison plugin) {
        this.plugin = plugin;
        YamlConfiguration y = loadYaml();
        manager = new AchievementsManager(plugin, new AchievementsConfig(y));
        menu = new AchievementsMenu(manager);
        Services.register(AchievementService.class, manager);
        var pm = plugin.getServer().getPluginManager();
        pm.registerEvents(menu, plugin);
        pm.registerEvents(new AchievementsListener(plugin, manager), plugin);
        Objectives.register(ObjectiveTypes.ACHIEVEMENT_UNLOCK, "Unlock achievements");
        plugin.addCommand("achievements", "Your achievements", List.of("ach", "achieve"), new io.papermc.paper.command.brigadier.BasicCommand() {
            @Override
            public void execute(io.papermc.paper.command.brigadier.CommandSourceStack src, String[] args) { run(src.getSender(), args); }

            @Override
            public java.util.Collection<String> suggest(io.papermc.paper.command.brigadier.CommandSourceStack src, String[] args) {
                if (!src.getSender().hasPermission("spacepunk.admin")) return List.of();
                if (args.length <= 1) return List.of("reload", "grant", "revoke");
                if (args.length == 2) return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
                if (args.length == 3) return new ArrayList<>(manager.cfg().achievements.keySet());
                return List.of();
            }
        });
        ticker = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) manager.checkStats(p);
        }, 20L * 60, 20L * 60);
        Services.find(ProfileService.class).ifPresent(ps -> {
            for (Player p : Bukkit.getOnlinePlayers()) ps.get(p.getUniqueId()).ifPresent(prof -> manager.load(p, prof));
        });
    }

    private void run(org.bukkit.command.CommandSender sender, String[] args) {
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (sender.hasPermission("spacepunk.admin")) {
            if (sub.equals("reload")) {
                try {
                    YamlConfiguration y = loadYaml();
                    manager.config(new AchievementsConfig(y));
                    Text.send(sender, "<green>achievements.yml reloaded (" + manager.cfg().achievements.size() + " achievements).");
                } catch (Exception e) {
                    Text.send(sender, "<red>Reload failed: " + e.getMessage());
                }
                return;
            }
            if ((sub.equals("grant") || sub.equals("revoke")) && args.length >= 3) {
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t == null) { Text.send(sender, "<red>Player not online."); return; }
                boolean ok = sub.equals("grant") ? manager.unlock(t, args[2]) : manager.revoke(t.getUniqueId(), args[2]);
                Text.send(sender, ok ? "<green>Done." : "<red>Unknown id, or nothing to change.");
                return;
            }
        }
        if (!(sender instanceof Player p)) { Text.send(sender, "<red>Players only."); return; }
        if (manager.data(p.getUniqueId()) == null) { Text.send(p, "<red>Your profile is still loading."); return; }
        if (!sub.isEmpty() && manager.cfg().categories.containsKey(sub)) menu.openCategory(p, sub, 0);
        else menu.openOverview(p);
    }

    @Override
    public void disable() {
        if (ticker != null) ticker.cancel();
    }

    private YamlConfiguration loadYaml() {
        File file = new File(plugin.getDataFolder(), "achievements.yml");
        if (!file.exists()) plugin.saveResource("achievements.yml", false);
        return YamlConfiguration.loadConfiguration(file);
    }
}
