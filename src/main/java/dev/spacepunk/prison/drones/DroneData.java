package dev.spacepunk.prison.drones;

import java.util.LinkedHashMap;
import java.util.Map;

/** Per-player state, JSON under profile module data "drones". Field names are the JSON keys. */
final class DroneData {
    static final class Drone {
        int level = 1;
        double xp;
        int mark = 1;
    }

    Map<String, Drone> drones = new LinkedHashMap<>();
    String deployed;
    boolean hidden;

    DroneData fix() {
        if (drones == null) drones = new LinkedHashMap<>();
        return this;
    }
}
