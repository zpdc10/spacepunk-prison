package dev.spacepunk.prison.workshop;

import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.util.Text;
import dev.spacepunk.prison.workshop.WorkshopConfig.Decor;
import dev.spacepunk.prison.workshop.WorkshopConfig.MachineDef;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.UUID;

final class WorkshopEconomy {
    private final WorkshopManager ws;

    WorkshopEconomy(WorkshopManager ws) { this.ws = ws; }

    long machinePrice(UUID owner, MachineDef def) {
        BayData d = ws.data(owner);
        int n = d == null ? 0 : d.bought.getOrDefault(def.id(), 0);
        return Math.round(def.cost() * Math.pow(ws.cfg().costGrowth, n)
                * dev.spacepunk.prison.api.Perks.multiplier(owner, dev.spacepunk.prison.api.Perks.WORKSHOP_DISCOUNT));
    }

    void buyMachine(Player p, MachineDef def) {
        BayData d = ws.data(p.getUniqueId());
        if (d == null) return;
        if (ws.grade(p.getUniqueId()) < def.grade()) {
            Gui.deny(p);
            Text.send(p, "<red>" + def.name() + " needs Grade " + def.grade() + ".");
            return;
        }
        long price = machinePrice(p.getUniqueId(), def);
        if (!WorkshopManager.economy().take(p.getUniqueId(), Currency.CREDITS, price, "workshop:machine")) {
            Gui.deny(p);
            Text.send(p, "<red>You need " + WorkshopManager.economy().format(Currency.CREDITS, price) + ".");
            return;
        }
        d.bought.merge(def.id(), 1, Integer::sum);
        WorkshopManager.give(p, ws.items.machine(def, 0, 1));
        p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1.2f);
        Text.send(p, "<gray>Bought a <white>" + def.name() + "</white>. Place it in your bay.");
        ws.save(p.getUniqueId());
    }

    void buyConveyors(Player p) {
        WorkshopConfig c = ws.cfg();
        if (!WorkshopManager.economy().take(p.getUniqueId(), Currency.CREDITS, c.conveyorPrice, "workshop:conveyor")) {
            Gui.deny(p);
            Text.send(p, "<red>You need " + WorkshopManager.economy().format(Currency.CREDITS, c.conveyorPrice) + ".");
            return;
        }
        WorkshopManager.give(p, ws.items.conveyor(c.conveyorBundle));
        Gui.click(p);
    }

    void buyDecor(Player p, Decor decor) {
        if (!WorkshopManager.economy().take(p.getUniqueId(), Currency.CREDITS, decor.price(), "workshop:decor")) {
            Gui.deny(p);
            Text.send(p, "<red>You need " + WorkshopManager.economy().format(Currency.CREDITS, decor.price()) + ".");
            return;
        }
        WorkshopManager.give(p, new ItemStack(decor.material(), decor.amount()));
        Gui.click(p);
    }

    /** Sells n of one locker entry at the market. Returns Credits paid. */
    long sell(Player p, String key, long n) {
        BayData d = ws.data(p.getUniqueId());
        if (d == null || !ws.market.buys(key)) return 0;
        long have = d.locker.getOrDefault(key, 0L);
        long k = Math.min(have, n);
        if (k <= 0) return 0;
        double value = ws.market.sell(key, k) * ws.sellMultiplier(p.getUniqueId());
        long pay = Math.round(value);
        BayData.take(d.locker, key, k);
        if (pay > 0) WorkshopManager.economy().give(p.getUniqueId(), Currency.CREDITS, pay, WorkshopManager.INCOME_REASON);
        d.lifetimeSales += pay;
        ws.save(p.getUniqueId());
        return pay;
    }

    long sellAll(Player p) {
        BayData d = ws.data(p.getUniqueId());
        if (d == null) return 0;
        long total = 0;
        for (String key : new ArrayList<>(d.locker.keySet())) {
            if (ws.market.buys(key)) total += sell(p, key, Long.MAX_VALUE);
        }
        return total;
    }
}
