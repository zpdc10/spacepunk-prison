package dev.spacepunk.prison.drones;

import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.DroneService;
import dev.spacepunk.prison.api.MineService;
import dev.spacepunk.prison.api.event.CurrencyChangeEvent;
import dev.spacepunk.prison.api.event.FishCaughtEvent;
import dev.spacepunk.prison.api.event.MineBlocksBrokenEvent;
import dev.spacepunk.prison.api.event.ObjectiveProgressEvent;
import dev.spacepunk.prison.api.event.OreSellEvent;
import dev.spacepunk.prison.data.ProfileLoadedEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

final class DronesListener implements Listener {
    private final DronesManager dm;

    DronesListener(DronesManager dm) { this.dm = dm; }

    @EventHandler
    public void onLoaded(ProfileLoadedEvent e) {
        dm.load(e.player().getUniqueId(), e.profile());
        dm.updateSidebar(e.player());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) { dm.unload(e.getPlayer().getUniqueId()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorld(PlayerChangedWorldEvent e) { dm.despawn(e.getPlayer().getUniqueId()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onObjective(ObjectiveProgressEvent e) { dm.onObjective(e.player(), e.type(), e.amount()); }

    /** Prospector: sell price bonus. NORMAL so it stacks with boosters like other multipliers. */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onSell(OreSellEvent e) {
        double b = dm.bonus(e.player().getUniqueId(), DroneService.SELL);
        if (b > 0) e.multiplier(e.multiplier() * (1 + b));
    }

    /** Siphon: tops up activity Token finds. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onCurrency(CurrencyChangeEvent e) {
        if (e.currency() != Currency.TOKENS || e.newBalance() <= e.oldBalance()) return;
        Player p = Bukkit.getPlayer(e.player());
        if (p != null) dm.onTokenGain(p, e.newBalance() - e.oldBalance(), e.reason());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onFish(FishCaughtEvent e) { dm.onFish(e.player(), e.kind()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onMine(MineBlocksBrokenEvent e) {
        if (e.cause() == MineService.BreakCause.HAND) dm.onHandBreak(e.player());
    }
}
