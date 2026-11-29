package dev.spacepunk.prison.api;

import java.util.UUID;

/**
 * Achievements: permanent goals across every system, worth achievement points and rewards (Tokens, titles,
 * skins...). Implemented by the achievements module, which follows {@link dev.spacepunk.prison.api.event.ObjectiveProgressEvent}
 * so most systems feed it without code. Fires {@link dev.spacepunk.prison.api.event.AchievementUnlockEvent}.
 * Main thread, online players only.
 */
public interface AchievementService {
    boolean unlocked(UUID player, String achievementId);

    /** Total achievement points. */
    int points(UUID player);

    /** Number of achievements unlocked. */
    int unlockedCount(UUID player);

    /** Unlocks an achievement directly (for goals no objective type covers). False if unknown or already unlocked. */
    boolean unlock(org.bukkit.entity.Player player, String achievementId);
}
