package dev.spacepunk.prison.cosmetics;

import java.util.LinkedHashSet;
import java.util.Set;

/** Per-player state, stored as JSON under profile module data "cosmetics". Field names are the JSON keys. */
final class PlayerCosmetics {
    Set<String> owned = new LinkedHashSet<>();
    String title;
    String skin;
    String trail;
    boolean hideOthersTrails;

    PlayerCosmetics fix() {
        if (owned == null) owned = new LinkedHashSet<>();
        return this;
    }
}
