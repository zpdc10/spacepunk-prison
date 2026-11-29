package dev.spacepunk.prison.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired after a player unlocks an achievement. Read-only. */
public class AchievementUnlockEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player;
    private final String achievementId;
    private final String category;
    private final int points;
    private final int totalPoints;

    public AchievementUnlockEvent(Player player, String achievementId, String category, int points, int totalPoints) {
        this.player = player;
        this.achievementId = achievementId;
        this.category = category;
        this.points = points;
        this.totalPoints = totalPoints;
    }

    public Player player() { return player; }
    public String achievementId() { return achievementId; }
    public String category() { return category; }
    /** Points this achievement is worth. */
    public int points() { return points; }
    /** The player's points after unlocking it. */
    public int totalPoints() { return totalPoints; }

    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
