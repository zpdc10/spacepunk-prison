package dev.spacepunk.prison.prestige;

import dev.spacepunk.prison.api.MineService;
import dev.spacepunk.prison.api.Perks;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.prestige.PrestigeConfig.HazardLevel;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Hazards inside prestige-only Black Site mines (mines with requiredPrestige > 0): darkness pulses, Mining Fatigue
 * and slowness by the mine's hazard level, minus the player's Rebreather levels. Effects are short and refreshed
 * while the player is in the pit, so they fade a few seconds after leaving.
 */
final class BlackSites {
    private final PerkManager perks;
    private final Map<UUID, String> inside = new HashMap<>();
    private final Map<UUID, Long> lastDarkness = new HashMap<>();

    BlackSites(PerkManager perks) { this.perks = perks; }

    void tick() {
        Optional<MineService> mines = Services.find(MineService.class);
        if (mines.isEmpty()) return;
        PrestigeConfig c = perks.cfg();
        int duration = (c.hazardCheckSeconds + 2) * 20;
        long now = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID id = p.getUniqueId();
            MineService.MineInfo mine = mineAround(mines.get(), p.getLocation());
            if (mine == null || mine.hazardLevel() <= 0) {
                inside.remove(id);
                continue;
            }
            int resist = (int) Math.floor(Perks.value(id, Perks.HAZARD_RESIST));
            int level = Math.max(0, mine.hazardLevel() - resist);
            if (!mine.id().equals(inside.put(id, mine.id()))) {
                String resistText = resist > 0 ? " <dark_gray>(" + mine.hazardLevel() + " - " + resist + " Rebreather)" : "";
                Text.send(p, c.enterMessage.replace("{hazard}", Integer.toString(level)).replace("{resist}", resistText));
                p.playSound(p.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.6f, 0.6f);
                lastDarkness.put(id, now);
            }
            HazardLevel h = c.hazard(level);
            if (h == null) continue;
            if (h.fatigue() > 0) p.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, duration, h.fatigue() - 1, true, false, true));
            if (h.slowness() > 0) p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, duration, h.slowness() - 1, true, false, true));
            if (h.darknessEvery() > 0 && now - lastDarkness.getOrDefault(id, 0L) >= h.darknessEvery() * 1000L) {
                lastDarkness.put(id, now);
                p.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, c.darknessSeconds * 20, 0, true, false, false));
                p.playSound(p.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 0.8f, 0.7f);
            }
        }
    }

    void forget(UUID id) {
        inside.remove(id);
        lastDarkness.remove(id);
    }

    /** The mine whose pit the player stands in (feet, the block below, or two below when on the top layer). */
    private static MineService.MineInfo mineAround(MineService mines, Location l) {
        if (l.getWorld() == null) return null;
        Block b = l.getBlock();
        for (int dy = 0; dy <= 2; dy++) {
            Optional<MineService.MineInfo> m = mines.mineAt(b.getRelative(0, -dy, 0));
            if (m.isPresent()) return m.get();
        }
        return null;
    }
}
