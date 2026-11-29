package dev.spacepunk.prison.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Fired by the combat module when a Derelict Run ends in a clear. tier is the raid tier id ("standard",
 * "hardened", "nightmare"), rank is "S", "A", "B" or "C". Main thread.
 */
public class RaidCompletedEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final List<Player> players;
    private final String tier;
    private final String rank;
    private final int seconds;

    public RaidCompletedEvent(List<Player> players, String tier, String rank, int seconds) {
        this.players = List.copyOf(players);
        this.tier = tier;
        this.rank = rank;
        this.seconds = seconds;
    }

    public List<Player> players() { return players; }
    public String tier() { return tier; }
    public String rank() { return rank; }
    public int seconds() { return seconds; }

    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
