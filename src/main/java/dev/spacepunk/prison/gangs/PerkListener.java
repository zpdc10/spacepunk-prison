package dev.spacepunk.prison.gangs;

import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.UndercroftService;
import dev.spacepunk.prison.api.event.CurrencyChangeEvent;
import dev.spacepunk.prison.api.event.GunHitEvent;
import dev.spacepunk.prison.api.event.OreSellEvent;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Crew-wide perks from upgrades and boosters: Scrap Sniffers and Scrap Sweep (extra Token finds), Hull Plating
 * (less PvP damage in the Undercroft) and Overclock Shift (sell price). Fence Network stays in GangListener.
 */
final class PerkListener implements Listener {
    /** Token gains that count as "finds" (activity drops). Quest/parkour rewards and transfers don't. */
    private static final Set<String> TOKEN_FINDS = Set.of("drill:mining", "fishing:token-find", "workshop:token-find");
    static final String TOKEN_BONUS_REASON = "gang:token-bonus";

    private final GangManager gangs;
    private final Map<UUID, Double> tokenRemainder = new HashMap<>();

    PerkListener(GangManager gangs) { this.gangs = gangs; }

    double tokenBonus(Gang g) { return gangs.cfg().perk(g, "sniffers") + gangs.boost(g, "tokens"); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onTokens(CurrencyChangeEvent e) {
        if (e.currency() != Currency.TOKENS || e.newBalance() <= e.oldBalance() || !TOKEN_FINDS.contains(e.reason())) return;
        Gang g = gangs.gangFor(e.player());
        if (g == null) return;
        double bonus = tokenBonus(g);
        if (bonus <= 0) return;
        double total = tokenRemainder.getOrDefault(e.player(), 0.0) + (e.newBalance() - e.oldBalance()) * bonus;
        long whole = (long) total;
        tokenRemainder.put(e.player(), total - whole);
        if (whole > 0) Services.find(EconomyService.class).ifPresent(eco -> eco.give(e.player(), Currency.TOKENS, whole, TOKEN_BONUS_REASON));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) { tokenRemainder.remove(e.getPlayer().getUniqueId()); }

    /** Overclock Shift booster: on top of the Fence Network bonus. */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onSell(OreSellEvent e) {
        Gang g = gangs.gangFor(e.player().getUniqueId());
        if (g == null) return;
        double b = gangs.boost(g, "sell");
        if (b > 0) e.multiplier(e.multiplier() * (1 + b));
    }

    private double plating(Player victim) {
        Gang g = gangs.gangFor(victim.getUniqueId());
        if (g == null) return 0;
        boolean pvp = Services.find(UndercroftService.class).map(u -> u.pvpAllowed(victim.getLocation())).orElse(false);
        return pvp ? Math.min(0.9, gangs.cfg().perk(g, "plating")) : 0;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMelee(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player victim)) return;
        Player attacker = null;
        if (e.getDamager() instanceof Player p) attacker = p;
        else if (e.getDamager() instanceof Projectile proj && proj.getShooter() instanceof Player p) attacker = p;
        if (attacker == null || attacker == victim) return;
        double cut = plating(victim);
        if (cut > 0) e.setDamage(e.getDamage() * (1 - cut));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onGun(GunHitEvent e) {
        if (!(e.target() instanceof Player victim) || victim == e.shooter()) return;
        double cut = plating(victim);
        if (cut > 0) e.damage(e.damage() * (1 - cut));
    }
}
