package dev.spacepunk.prison.mining;

import dev.spacepunk.prison.api.MineService;
import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.ScrapService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.util.Numbers;
import net.kyori.adventure.title.Title;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Cave-In: after a few seconds of rumbling, rubble fills the most dug-out column of the pit with fresh ore. Anyone
 * under it is lifted out and dazed (never hurt). A buried supply crate sits on top; everyone can open it once.
 */
final class CaveIn extends MineEvent {
    private int cx, cz, radius;
    private long collapseAt;
    private boolean collapsed;
    private TextDisplay crateLabel;
    private final Set<UUID> opened = new HashSet<>();

    CaveIn(MineEvents host, MineService.MineInfo mine, MiningConfig.EventType type) {
        super(host, mine, type);
    }

    @Override
    boolean start() {
        radius = Math.max(2, type.i("radius", 5));
        if (maxX - minX < radius * 2 + 2 || maxZ - minZ < radius * 2 + 2) return false;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        int bestAir = -1;
        for (int i = 0; i < 16; i++) {
            int x = r.nextInt(minX + radius, maxX - radius + 1);
            int z = r.nextInt(minZ + radius, maxZ - radius + 1);
            int air = 0;
            for (int y = minY; y <= maxY; y++) if (world.getBlockAt(x, y, z).getType().isAir()) air++;
            if (air > bestAir) {
                bestAir = air;
                cx = x;
                cz = z;
            }
        }
        if (bestAir < 3) return false; // the pit is still untouched: nothing to collapse into
        collapseAt = System.currentTimeMillis() + Math.max(1, type.i("warning", 5)) * 1000L;
        return true;
    }

    @Override
    void second(long now) {
        if (collapsed) return;
        if (now >= collapseAt) {
            collapse();
            return;
        }
        Location ceiling = new Location(world, cx + 0.5, maxY + 8, cz + 0.5);
        world.spawnParticle(Particle.FALLING_DUST, ceiling, 60, radius * 0.6, 0.3, radius * 0.6, 0, Material.GRAVEL.createBlockData());
        for (Player p : room()) {
            p.playSound(p.getLocation(), Sound.BLOCK_GRAVEL_BREAK, 1f, 0.5f);
            p.playSound(p.getLocation(), Sound.BLOCK_DEEPSLATE_BREAK, 0.8f, 0.4f);
        }
    }

    private void collapse() {
        collapsed = true;
        Map<Block, Material> changes = new HashMap<>();
        int r2 = radius * radius;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > r2) continue;
                for (int y = minY; y <= maxY; y++) {
                    Block b = world.getBlockAt(cx + dx, y, cz + dz);
                    if (b.getType().isAir()) changes.put(b, pickFromMix());
                }
            }
        }
        Services.find(MineService.class).ifPresent(ms -> ms.setBlocks(changes));
        Location top = new Location(world, cx + 0.5, maxY + 1, cz + 0.5);
        world.spawnParticle(Particle.EXPLOSION, top, 4, radius * 0.4, 0.5, radius * 0.4, 0);
        world.spawnParticle(Particle.BLOCK, top, 120, radius * 0.5, 0.5, radius * 0.5, 0, Material.GRAVEL.createBlockData());
        world.playSound(top, Sound.ENTITY_GENERIC_EXPLODE, 1f, 0.6f);
        world.playSound(top, Sound.BLOCK_ANVIL_LAND, 0.8f, 0.5f);

        int daze = type.i("daze-seconds", 3);
        for (Player p : room()) {
            Location l = p.getLocation();
            double ddx = l.getX() - (cx + 0.5), ddz = l.getZ() - (cz + 0.5);
            boolean under = ddx * ddx + ddz * ddz <= (radius + 0.5) * (radius + 0.5) && l.getY() < maxY + 1 && inPitColumn(l);
            if (!under) continue;
            Location up = l.clone();
            up.setY(maxY + 1);
            p.teleportAsync(up);
            if (host.manager().has(p, "seismic_sense")) {
                host.flash(p, "<#c8743a>Seismic Sense: <gray>you rode the rubble up.");
                continue;
            }
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, daze * 20, 2, false, false, true));
            p.showTitle(Title.title(mm("<#c8743a><bold>DAZED"), mm("<gray>The rubble threw you clear."),
                    Title.Times.times(Duration.ZERO, Duration.ofMillis(daze * 1000L), Duration.ofMillis(300))));
        }

        Location crate = new Location(world, cx, maxY + 1, cz);
        blockModel(crate, Material.BARREL, 0.85f, Color.fromRGB(200, 116, 58));
        hitbox(crate.clone().add(0.5, 0, 0.5), 1.0f, 1.0f);
        crateLabel = label(crate.clone().add(0.5, 1.5, 0.5), crateText());
        endsAt = System.currentTimeMillis() + type.i("crate-seconds", 90) * 1000L;
        host.announce(mine, type.color() + "<bold>CAVE-IN!</bold> <gray>Fresh rubble filled part of the pit, and a <white>buried supply crate</white> "
                + "is sitting on top. Right-click it before it's hauled away.");
    }

    private String crateText() {
        return "<#c8743a><bold>BURIED SUPPLY CRATE</bold>\n<gray>Right-click to open\n<dark_gray>opened by " + opened.size();
    }

    @Override
    void click(Player p, Entity e, boolean attack) {
        if (!collapsed) return;
        if (!opened.add(p.getUniqueId())) {
            host.flash(p, "<gray>You already emptied your share of this crate.");
            return;
        }
        participants.add(p.getUniqueId());
        double bonus = host.manager().has(p, "seismic_sense") ? host.manager().cfg().perk("seismic_sense").d("reward-bonus", 0.5) : 0;
        long tokens = host.manager().giveTokens(p, type.range("crate-tokens", 4, 8), bonus, "mining:event");
        long xp = Math.round(type.i("crate-xp", 200) * (1 + bonus));
        host.manager().addXp(p, xp);
        int trials = type.i("crate-scrap-trials", 2);
        if (trials > 0) Services.find(ScrapService.class).ifPresent(s -> s.roll(p, ScrapService.MINING, trials, 2.0));
        MiningData d = host.manager().data(p.getUniqueId());
        if (d != null) d.cratesOpened++;
        Objectives.report(p, ObjectiveTypes.CRATE_OPEN, 1, "crate:cave_in");
        p.playSound(p.getLocation(), Sound.BLOCK_BARREL_OPEN, 1f, 0.9f);
        host.flash(p, "<#c8743a>Supply crate <gray>· <aqua>+" + Numbers.shortFormat(tokens) + " Tokens <gray>· <#c8743a>+" + xp + " Mining XP");
        setLabel(crateLabel, crateText());
    }

    @Override
    String description() {
        return "The ceiling is groaning over the dug-out part of the pit. Get clear: rubble lands in "
                + Math.max(1, type.i("warning", 5)) + "s.";
    }

    @Override
    List<String> status(long now) {
        if (!collapsed) {
            int left = (int) Math.max(0, Math.ceil((collapseAt - now) / 1000.0));
            return List.of(type.color() + "⚠ Cave-in in <white>" + left + "s", "<gray>Get clear of the dust");
        }
        return List.of(type.color() + "▣ Supply crate <white>" + secondsLeft(now) + "s", "<gray>Right-click it on the rubble");
    }

    @Override String expiredMessage() { return "The supply crate was hauled off by the salvage crew."; }
}
