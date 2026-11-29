package dev.spacepunk.prison.exchange;

import dev.spacepunk.prison.api.event.PrestigeAttemptEvent;
import dev.spacepunk.prison.data.ProfileLoadedEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/** Pays what players were owed while offline, and keeps held Credits and goods from dodging the prestige wipe. */
final class ExchangeListener implements Listener {
    private final ExchangeModule module;

    ExchangeListener(ExchangeModule module) { this.module = module; }

    @EventHandler
    public void onLoad(ProfileLoadedEvent e) {
        module.ensureCommodities();
        module.manager().onLoad(e.player());
    }

    @EventHandler
    public void onPrestige(PrestigeAttemptEvent e) {
        String held = module.manager().heldSummary(e.player().getUniqueId());
        if (held == null) return;
        e.deny("<red>You can't prestige with " + held + " on the Commodity Exchange.</red> <gray>Prestige wipes Credits and"
                + " cargo, so cancel your orders and collect your goods first (<white>/exchange orders</white>, <white>/exchange collect</white>).");
    }
}
