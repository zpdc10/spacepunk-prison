package dev.spacepunk.prison.events;

import dev.spacepunk.prison.api.Boosts;
import dev.spacepunk.prison.api.event.MineBlocksBrokenEvent;
import dev.spacepunk.prison.api.event.OreSellEvent;
import dev.spacepunk.prison.data.ProfileLoadedEvent;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Applies the ore and sell boosts, and greets players with what's live. */
final class EventsListener implements Listener {
    private final EventsManager events;

    EventsListener(EventsManager events) { this.events = events; }

    /**
     * NORMAL, registered after the drill's Yield listener (events loads later), and before progression stores the
     * ore at HIGHEST and the Magnet Coil sells it at HIGH. Fractions round up by chance, so x1.2 on 1 ore is 2 one
     * time in five.
     */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onMine(MineBlocksBrokenEvent e) {
        double m = Boosts.multiplier(Boosts.ORE_YIELD);
        if (Math.abs(m - 1.0) < 1e-9 || e.ores().isEmpty()) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (Map.Entry<Material, Long> o : e.ores().entrySet()) {
            double x = o.getValue() * m;
            long n = (long) Math.floor(x);
            if (r.nextDouble() < x - n) n++;
            o.setValue(Math.max(0, n));
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onSell(OreSellEvent e) {
        double m = Boosts.multiplier(Boosts.SELL);
        if (Math.abs(m - 1.0) > 1e-9) e.multiplier(e.multiplier() * m);
    }

    @EventHandler
    public void onLoad(ProfileLoadedEvent e) { events.onJoin(e.player()); }
}
