package dev.spacepunk.prison.mining;

import dev.spacepunk.prison.api.MineService;
import dev.spacepunk.prison.api.ProgressionService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.event.MineBlocksBrokenEvent;
import dev.spacepunk.prison.api.event.OreSellEvent;
import dev.spacepunk.prison.data.ProfileLoadedEvent;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Mining XP, perks, collections, the sell bonus, event hooks and clicks on event entities. */
final class MiningListener implements Listener {
    private final MiningManager manager;
    private final MineEvents events;

    MiningListener(MiningManager manager, MineEvents events) {
        this.manager = manager;
        this.events = events;
    }

    @EventHandler
    public void onLoad(ProfileLoadedEvent e) { manager.load(e.profile()); }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        manager.unload(e.getPlayer().getUniqueId());
        events.forgetPlayer(e.getPlayer().getUniqueId());
    }

    /** Collections count raw blocks, before Yield and other multipliers touch the map. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onBreakCount(MineBlocksBrokenEvent e) {
        Map<Material, Long> raw = new EnumMap<>(Material.class);
        e.ores().forEach((m, n) -> { if (n != null && n > 0) raw.put(m, n); });
        manager.collect(e.player(), raw);
    }

    /** Prospector (hand only) and event yield bonuses. */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onBreakYield(MineBlocksBrokenEvent e) {
        Player p = e.player();
        MiningData d = manager.data(p.getUniqueId());
        if (d == null || e.ores().isEmpty()) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        double mult = 1.0;
        if (e.cause() == MineService.BreakCause.HAND) {
            double chance = manager.prospectorChance(d.level);
            if (chance > 0 && r.nextDouble() < chance) {
                mult *= manager.cfg().has(d.level, "vein_instinct") ? 3 : 2;
                p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.6f, 1.6f);
            }
        }
        MineEvent ev = events.activeIn(e.mine().id());
        if (ev != null) {
            mult *= 1 + ev.yieldBonus(p);
            ev.participants.add(p.getUniqueId());
        }
        if (mult <= 1.0) return;
        for (Map.Entry<Material, Long> en : e.ores().entrySet()) {
            double v = en.getValue() * mult;
            long whole = (long) v;
            if (r.nextDouble() < v - whole) whole++;
            en.setValue(whole);
        }
    }

    /** Mining XP, Token Nose and event hazards. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onBreakXp(MineBlocksBrokenEvent e) {
        Player p = e.player();
        MiningData d = manager.data(p.getUniqueId());
        if (d == null || e.blockCount() <= 0) return;
        boolean hand = e.cause() == MineService.BreakCause.HAND;
        if (e.cause() == MineService.BreakCause.ADMIN) return;
        MineEvent ev = events.activeIn(e.mine().id());
        double xp = manager.blockXp(e.blockCount(), hand, e.mine().requiredGrade());
        if (ev != null) xp *= 1 + ev.xpBonus();
        manager.addXp(p, xp);
        if (!hand) return;
        if (ev != null) ev.onHandMine(p, e.blockCount());
        if (manager.cfg().has(d.level, "token_nose")) {
            MiningConfig.Perk perk = manager.cfg().perk("token_nose");
            if (ThreadLocalRandom.current().nextDouble() < perk.d("chance", 0.002)) {
                long t = manager.giveTokens(p, new long[]{perk.i("min", 2), perk.i("max", 4)}, 0, "mining:token_nose");
                events.flash(p, "<aqua>✦ Token Nose <gray>sniffed out <aqua>+" + t + " Tokens");
            }
        }
    }

    /** Level, Foreman and collection-tier sell bonus, weighted by how much of the sale each ore is. */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onSell(OreSellEvent e) {
        MiningData d = manager.data(e.player().getUniqueId());
        ProgressionService prog = Services.find(ProgressionService.class).orElse(null);
        if (d == null || prog == null || e.items().isEmpty()) return;
        double levelBonus = manager.sellBonus(d.level);
        double total = 0, extra = 0;
        for (Map.Entry<String, Long> en : e.items().entrySet()) {
            long price = prog.sellPrice(en.getKey());
            if (price <= 0 || en.getValue() <= 0) continue;
            double value = (double) price * en.getValue();
            total += value;
            if (!en.getKey().startsWith("minecraft:")) continue; // processed goods and fish aren't mined ore
            Material mat = Material.matchMaterial(en.getKey());
            if (mat == null) continue;
            extra += value * (levelBonus + manager.collectionBonus(d, mat));
        }
        if (total <= 0 || extra <= 0) return;
        e.multiplier(e.multiplier() * (1 + extra / total));
    }

    // ------------------------------------------------------------------ event entities

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEntityEvent e) {
        MineEvent ev = events.byEntity(e.getRightClicked());
        if (ev == null) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND) return;
        ev.click(e.getPlayer(), e.getRightClicked(), false);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onHit(EntityDamageByEntityEvent e) {
        MineEvent ev = events.byEntity(e.getEntity());
        if (ev == null) return;
        e.setCancelled(true);
        if (e.getDamager() instanceof Player p) ev.click(p, e.getEntity(), true);
    }
}
