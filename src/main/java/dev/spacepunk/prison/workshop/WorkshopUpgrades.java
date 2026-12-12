package dev.spacepunk.prison.workshop;

import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.util.Text;
import dev.spacepunk.prison.workshop.BayData.MachineData;
import dev.spacepunk.prison.workshop.WorkshopConfig.MachineDef;
import dev.spacepunk.prison.workshop.WorkshopConfig.Tier;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.Map;

final class WorkshopUpgrades {
    private final WorkshopManager ws;

    WorkshopUpgrades(WorkshopManager ws) { this.ws = ws; }

    /** Credits for the next tier of this machine, or -1 at max. */
    long upgradeCost(MachineData m) {
        MachineDef def = ws.cfg().machine(m.type);
        if (def == null || m.tier + 1 >= ws.cfg().tiers.size()) return -1;
        return Math.round(def.cost() * ws.cfg().tier(m.tier + 1).costMultiplier());
    }

    void upgrade(Player p, Bay bay, MachineData m) {
        long cost = upgradeCost(m);
        if (cost < 0) return;
        Tier next = ws.cfg().tier(m.tier + 1);
        for (Map.Entry<String, Long> e : next.components().entrySet()) {
            if (BayData.countBase(bay.data.locker, e.getKey()) < e.getValue()) {
                Gui.deny(p);
                Text.send(p, "<red>Needs " + e.getValue() + "x " + ws.items.name(e.getKey()) + " in your Bay Locker.");
                return;
            }
        }
        if (!WorkshopManager.economy().take(p.getUniqueId(), Currency.CREDITS, cost, "workshop:upgrade")) {
            Gui.deny(p);
            Text.send(p, "<red>You need " + WorkshopManager.economy().format(Currency.CREDITS, cost) + ".");
            return;
        }
        for (Map.Entry<String, Long> e : next.components().entrySet()) WorkshopManager.lockerTakeBase(bay.data, e.getKey(), e.getValue());
        m.tier++;
        p.playSound(p.getLocation(), Sound.BLOCK_SMITHING_TABLE_USE, 0.8f, 1.1f);
        Text.send(p, "<gray>Upgraded to <white>" + next.name() + "</white>.");
        ws.save(bay.owner);
    }
}
