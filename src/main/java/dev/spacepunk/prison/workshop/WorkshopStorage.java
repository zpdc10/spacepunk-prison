package dev.spacepunk.prison.workshop;

import com.google.gson.Gson;
import dev.spacepunk.prison.data.PlayerProfile;
import dev.spacepunk.prison.workshop.BayData.MachineData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;

final class WorkshopStorage {
    private static final Gson GSON = new Gson();

    static BayData load(PlayerProfile profile, String key) {
        String raw = profile.moduleData(key);
        if (raw == null) return new BayData();
        try {
            BayData data = GSON.fromJson(raw, BayData.class);
            if (data == null) throw new IllegalArgumentException("Null workshop for " + profile.uuid());
            sanitize(data);
            return data;
        } catch (RuntimeException failure) {
            profile.moduleData(key + "_corrupt", raw);
            throw failure;
        }
    }

    static void stage(PlayerProfile profile, String key, BayData data) {
        profile.deferModule(key, () -> GSON.toJson(data));
    }

    private static void sanitize(BayData d) {
        if (d.machines == null) d.machines = new ArrayList<>();
        if (d.locker == null) d.locker = new LinkedHashMap<>();
        if (d.bought == null) d.bought = new HashMap<>();
        if (d.conveyors == null) d.conveyors = new HashMap<>();
        if (d.nodes == null) d.nodes = new HashMap<>();
        d.nodes.entrySet().removeIf(e -> e.getValue() == null || e.getValue().type == null || !d.conveyors.containsKey(e.getKey()));
        for (BayData.NodeData n : d.nodes.values()) {
            if (n.rules == null) n.rules = new ArrayList<>();
            if (n.mode == null) n.mode = "even";
            if (n.priority == null) n.priority = "none";
        }
        d.locker.values().removeIf(v -> v == null || v <= 0);
        for (MachineData m : d.machines) {
            if (m.input == null) m.input = new LinkedHashMap<>();
            if (m.output == null) m.output = new LinkedHashMap<>();
            if (m.facing == null) m.facing = "NORTH";
            if (m.source == null) m.source = "cargo";
            if (m.filter == null) m.filter = "any";
            if (m.status == null) m.status = "";
        }
    }
}
