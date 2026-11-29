package dev.spacepunk.prison.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Fired by the combat module for every player credited with a monster kill in the Derelict Hulls: the killer of a
 * normal monster, or every fighter who earned rewards from a boss. kind: "mob", "elite", "boss", "bounty" or
 * "raid_boss". zone is the hull section id ("cargo_spine", ...), "raid" for a Derelict Run, or "arena:<zone>".
 * Main thread.
 */
public class MonsterKilledEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final String monsterId;
    private final String family;
    private final String kind;
    private final String zone;

    public MonsterKilledEvent(Player player, String monsterId, String family, String kind, String zone) {
        this.player = player;
        this.monsterId = monsterId;
        this.family = family;
        this.kind = kind;
        this.zone = zone;
    }

    public Player player() { return player; }
    public String monsterId() { return monsterId; }
    /** Threat family ("security", "vermin", "reactor"), or "boss" for zone/raid bosses. */
    public String family() { return family; }
    public String kind() { return kind; }
    public String zone() { return zone; }
    public boolean boss() { return !"mob".equals(kind) && !"elite".equals(kind); }

    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
