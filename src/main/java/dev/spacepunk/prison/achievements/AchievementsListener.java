package dev.spacepunk.prison.achievements;

import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.api.event.GradeChangeEvent;
import dev.spacepunk.prison.api.event.ObjectiveProgressEvent;
import dev.spacepunk.prison.data.ProfileLoadedEvent;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

final class AchievementsListener implements Listener {
    private final SpacepunkPrison plugin;
    private final AchievementsManager am;

    AchievementsListener(SpacepunkPrison plugin, AchievementsManager am) {
        this.plugin = plugin;
        this.am = am;
    }

    @EventHandler
    public void onLoaded(ProfileLoadedEvent e) {
        am.load(e.player(), e.profile());
        // Let every other module load its own data for this player first (stats read their services).
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (e.player().isOnline()) am.checkStats(e.player());
        }, 40L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) { am.unload(e.getPlayer().getUniqueId()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onObjective(ObjectiveProgressEvent e) { am.onObjective(e.player(), e.type(), e.amount(), e.targets()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onGrade(GradeChangeEvent e) { am.checkStats(e.player()); }
}
