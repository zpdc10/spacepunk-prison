package dev.spacepunk.prison.drill;

import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.event.ContrabandSmuggledEvent;
import dev.spacepunk.prison.api.event.FishCaughtEvent;
import dev.spacepunk.prison.api.event.ObjectiveProgressEvent;
import dev.spacepunk.prison.api.event.SeaCreatureKilledEvent;
import dev.spacepunk.prison.api.event.UndercroftKillEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/** Drill part finds outside mining (special-drills.yml sources:). Mining finds roll in {@link MiningListener}. */
final class SpecialListener implements Listener {
    private final SpecialDrills specials;
    private final ForgeMenu forge;

    SpecialListener(SpecialDrills specials, ForgeMenu forge) {
        this.specials = specials;
        this.forge = forge;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onFish(FishCaughtEvent e) {
        if ("fish".equals(e.kind()) || "treasure".equals(e.kind())) specials.rollPart(e.player(), "fishing", 0, 1.0);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCreature(SeaCreatureKilledEvent e) {
        specials.rollPart(e.player(), "sea_creature", 0, 1.0);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onKill(UndercroftKillEvent e) {
        if (e.killer() != null) specials.rollPart(e.killer(), "undercroft_kill", 0, 1.0);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSmuggle(ContrabandSmuggledEvent e) {
        if (e.items() > 0) specials.rollPart(e.player(), "smuggle", 0, 1.0);
    }

    /** Parkour runs, mine events and contracts report quest objectives; those are the hooks we roll on. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onObjective(ObjectiveProgressEvent e) {
        if (e.player() == null || e.amount() <= 0) return;
        String source = switch (e.type()) {
            case ObjectiveTypes.PARKOUR_COMPLETE -> "parkour";
            case ObjectiveTypes.MINE_EVENT -> "mine_event";
            case ObjectiveTypes.CONTRACT_COMPLETE -> "contract";
            default -> null;
        };
        if (source != null) specials.rollPart(e.player(), source, 0, 1.0);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) { forge.forget(e.getPlayer().getUniqueId()); }
}
