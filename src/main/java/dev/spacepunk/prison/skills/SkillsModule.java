package dev.spacepunk.prison.skills;

import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.Perks;
import dev.spacepunk.prison.api.ProfileService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.Skills;
import dev.spacepunk.prison.core.FeatureModule;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.List;

/**
 * Skills for every activity: Engineering, Agility, Chemistry, Smuggling, Gunnery, Salvage and Commerce (owned here),
 * plus per-level bonuses and perks on Mining, Fishing and Combat (owned by their modules). One /skills menu, and
 * Station Rank (the average skill level) with milestone rewards. Perk effects reach other modules as {@link Perks}
 * stats; activities report XP through {@link Skills}. See docs/SKILLS.md.
 */
public final class SkillsModule implements FeatureModule {
    private SpacepunkPrison plugin;
    private SkillsManager manager;
    private SkillsMenu menu;

    @Override public String id() { return "skills"; }

    @Override
    public void enable(SpacepunkPrison plugin) throws Exception {
        this.plugin = plugin;
        manager = new SkillsManager(plugin, plugin.getLogger(), loadConfig());
        menu = new SkillsMenu(manager);
        Skills.provider(manager);
        Perks.source("skills", manager);
        manager.defineCosmetics();
        Objectives.register(ObjectiveTypes.SKILL_LEVEL, "Reach skill levels");
        Objectives.register(ObjectiveTypes.STATION_RANK, "Raise your Station Rank");

        var pm = plugin.getServer().getPluginManager();
        pm.registerEvents(new SkillsListener(manager), plugin);
        pm.registerEvents(menu, plugin);
        plugin.addCommand("skills", "Your skills, perks and Station Rank", List.of("skill", "sk", "stationrank"), SkillsCommands.player(this));
        plugin.addCommand("skillsadmin", "Admins: skill levels and skills.yml", List.of(), SkillsCommands.admin(this));

        ProfileService profiles = Services.get(ProfileService.class);
        for (Player p : Bukkit.getOnlinePlayers()) profiles.get(p.getUniqueId()).ifPresent(manager::load);
        // Mining, Fishing and Combat level up in their own modules: pick those up (perks, Station Rank) every 5 s.
        Bukkit.getScheduler().runTaskTimer(plugin, manager::refreshAll, 100L, 100L);
        Bukkit.getScheduler().runTaskTimer(plugin, manager::saveAll, 20L * 120, 20L * 120);
    }

    @Override
    public void disable() {
        if (manager == null) return;
        Skills.provider(null);
        Perks.source("skills", null);
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof SkillsMenu.Holder) p.closeInventory();
            manager.clearSpeed(p);
        }
        manager.saveAll();
    }

    /** Reloads skills.yml. Returns an error, or null. */
    String reload() {
        try {
            manager.cfg(loadConfig());
            manager.defineCosmetics();
            return null;
        } catch (Exception e) {
            return "skills.yml reload failed, keeping the old config: " + e.getMessage();
        }
    }

    private SkillsConfig loadConfig() {
        File file = new File(plugin.getDataFolder(), "skills.yml");
        if (!file.exists()) plugin.saveResource("skills.yml", false);
        return new SkillsConfig(YamlConfiguration.loadConfiguration(file), plugin.getLogger());
    }

    SkillsManager manager() { return manager; }

    SkillsMenu menu() { return menu; }
}
