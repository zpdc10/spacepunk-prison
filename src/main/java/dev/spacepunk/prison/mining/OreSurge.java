package dev.spacepunk.prison.mining;

import dev.spacepunk.prison.api.MineService;
import dev.spacepunk.prison.api.ProgressionService;
import dev.spacepunk.prison.api.Services;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Ore Surge: a share of the pit turns into the mine's richest ore and everything mined there yields more. */
final class OreSurge extends MineEvent {
    private Material richest;
    private final List<Block> surged = new ArrayList<>();

    OreSurge(MineEvents host, MineService.MineInfo mine, MiningConfig.EventType type) {
        super(host, mine, type);
    }

    @Override
    boolean start() {
        ProgressionService prog = Services.find(ProgressionService.class).orElse(null);
        long best = -1;
        for (Material m : mine.blockMix().keySet()) {
            long price = prog == null ? 0 : prog.sellPrice(m);
            if (price > best) {
                best = price;
                richest = m;
            }
        }
        if (richest == null) return false;
        long volume = (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
        int target = (int) Math.min(type.i("max-blocks", 600), Math.round(volume * type.d("blocks-fraction", 0.012)));
        Map<Block, Material> changes = new HashMap<>();
        for (int tries = 0; tries < target * 4 && changes.size() < target; tries++) {
            Block b = randomPitBlock();
            if (b.getType().isAir() || b.getType() == richest) continue;
            changes.put(b, richest);
        }
        if (changes.isEmpty()) return false;
        Services.find(MineService.class).ifPresent(ms -> ms.setBlocks(changes));
        surged.addAll(changes.keySet());
        endsAt = System.currentTimeMillis() + type.i("duration", 90) * 1000L;
        return true;
    }

    @Override
    void second(long now) {
        if (surged.isEmpty()) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i = 0; i < 14; i++) {
            Block b = surged.get(r.nextInt(surged.size()));
            if (b.getType() != richest) continue;
            world.spawnParticle(Particle.ELECTRIC_SPARK, b.getLocation().add(0.5, 0.5, 0.5), 6, 0.45, 0.45, 0.45, 0.05);
        }
    }

    @Override
    double yieldBonus(Player p) {
        if (host.manager().has(p, "surge_rider")) return host.manager().cfg().perk("surge_rider").d("yield-bonus", 1.0);
        return type.d("yield-bonus", 0.5);
    }

    @Override double xpBonus() { return type.d("xp-bonus", 1.0); }

    @Override
    String description() {
        return "Seams of <white>" + MiningManager.itemName(richest) + "</white> just lit up across the pit. +"
                + MiningManager.pct(type.d("yield-bonus", 0.5)) + " ore and +" + MiningManager.pct(xpBonus()) + " Mining XP here.";
    }

    @Override
    List<String> status(long now) {
        return List.of(type.color() + "⚡ Ore Surge <white>" + secondsLeft(now) + "s",
                "<gray>+" + MiningManager.pct(type.d("yield-bonus", 0.5)) + " ore · " + MiningManager.itemName(richest));
    }

    @Override
    void onEnd(boolean expired) {
        for (var id : participants) {
            MiningData d = host.manager().data(id);
            if (d != null) d.surgesRidden++;
        }
    }

    @Override String expiredMessage() { return "The surge fades. The seams it lit stay in the rock until the next reset."; }
}
