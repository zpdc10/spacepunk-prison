package dev.spacepunk.prison.skills;

import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Skills;
import dev.spacepunk.prison.api.event.ContrabandSmuggledEvent;
import dev.spacepunk.prison.api.event.GunHitEvent;
import dev.spacepunk.prison.api.event.ObjectiveProgressEvent;
import dev.spacepunk.prison.data.ProfileLoadedEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Loading, hub speed, and the XP sources that arrive as events (rare drops, scrap, data cores, smuggling, guns). */
final class SkillsListener implements Listener {
    private final SkillsManager skills;
    /** Shooter -> target -> last time that pair paid Gunnery XP. */
    private final Map<UUID, Map<UUID, Long>> lastHit = new HashMap<>();

    SkillsListener(SkillsManager skills) { this.skills = skills; }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLoad(ProfileLoadedEvent e) {
        skills.load(e.profile());
        skills.checkRank(e.player());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        lastHit.remove(e.getPlayer().getUniqueId());
        skills.unload(e.getPlayer());
    }

    @EventHandler
    public void onWorld(PlayerChangedWorldEvent e) {
        if (skills.loaded(e.getPlayer().getUniqueId())) skills.applySpeed(e.getPlayer());
    }

    /** Salvage from rare drops and scrap parts (any activity), Agility from parkour data cores. */
    @EventHandler
    public void onObjective(ObjectiveProgressEvent e) {
        Player p = e.player();
        if (p == null || e.amount() <= 0) return;
        switch (e.type()) {
            case ObjectiveTypes.RARE_DROP -> tiered(p, "rare-drop", e.targets(), e.amount());
            case ObjectiveTypes.SCRAP_FIND -> tiered(p, "scrap", e.targets(), e.amount());
            case ObjectiveTypes.PARKOUR_CORE -> {
                SkillsConfig.Skill s = skills.cfg().skill(Skills.AGILITY);
                if (s != null) skills.xp(p, Skills.AGILITY, e.amount() * s.xp("data-core", 250), "parkour:core");
            }
            default -> { }
        }
    }

    private void tiered(Player p, String table, List<String> targets, long amount) {
        SkillsConfig.Skill s = skills.cfg().skill(Skills.SALVAGE);
        if (s == null) return;
        String rarity = "common";
        for (String t : targets) if (t.startsWith("rarity:")) rarity = t.substring(7).toLowerCase(java.util.Locale.ROOT);
        double xp = s.table(table, rarity) * amount;
        if (xp > 0) skills.xp(p, Skills.SALVAGE, xp, "salvage:" + table);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSmuggle(ContrabandSmuggledEvent e) {
        SkillsConfig.Skill s = skills.cfg().skill(Skills.SMUGGLING);
        if (s == null) return;
        double xp = e.items() * s.xp("per-item", 5) * (e.bribed() ? 1.0 : 1.0 + s.xp("unbribed", 0.5))
                + e.confiscated() * s.xp("confiscated", 1);
        if (xp > 0) skills.xp(e.player(), Skills.SMUGGLING, xp, "smuggle");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGunHit(GunHitEvent e) {
        SkillsConfig.Skill s = skills.cfg().skill(Skills.GUNNERY);
        Player shooter = e.shooter();
        if (s == null || shooter == null || e.target() == null || e.target().equals(shooter) || e.damage() <= 0) return;
        long now = System.currentTimeMillis();
        Map<UUID, Long> mine = lastHit.computeIfAbsent(shooter.getUniqueId(), k -> new HashMap<>());
        Long last = mine.get(e.target().getUniqueId());
        if (last != null && now - last < (long) s.xp("target-cooldown-ms", 250)) return;
        mine.put(e.target().getUniqueId(), now);
        if (mine.size() > 64) mine.values().removeIf(t -> now - t > 10_000);
        double xp = e.target() instanceof Player ? s.xp("player-hit", 3) : s.xp("hit", 2);
        if (e.headshot()) xp += s.xp("headshot", 2);
        skills.xp(shooter, Skills.GUNNERY, xp, "gun:" + e.gunId());
    }
}
