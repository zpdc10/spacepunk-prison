package dev.spacepunk.prison.gangs;

import dev.spacepunk.prison.api.Checkpoints;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Gang state joins profile checkpoints. */
final class GangStore {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    static final class Root {
        int version = 1;
        Map<String, Gang> gangs = new LinkedHashMap<>();
        /** territory id -> gang id */
        Map<String, String> territories = new HashMap<>();
        /** Start (epoch ms) of the week the weekly points and contracts belong to. */
        long weekStart;
        /** Declared, running and recently finished gang wars. */
        java.util.List<War> wars = new java.util.ArrayList<>();
        /** Next free hideout plot index. */
        int nextHideoutPlot;
    }

    private final File file;

    GangStore(Plugin plugin) {
        file = new File(plugin.getDataFolder(), "gangs-data.json");
    }

    Root load() {
        String json = Checkpoints.get().read("gangs", file);
        Root r = json == null ? new Root() : GSON.fromJson(json, Root.class);
        if (r.version != 1) throw new IllegalStateException("Unexpected gang version " + r.version);
        if (r.gangs == null) r.gangs = new LinkedHashMap<>();
        if (r.territories == null) r.territories = new HashMap<>();
        if (r.wars == null) r.wars = new java.util.ArrayList<>();
        for (Gang g : r.gangs.values()) fix(g);
        return r;
    }

    private static void fix(Gang g) {
        if (g.members == null) g.members = new LinkedHashMap<>();
        if (g.parked == null) g.parked = new HashMap<>();
        if (g.log == null) g.log = new java.util.ArrayList<>();
        if (g.upgrades == null) g.upgrades = new HashMap<>();
        if (g.contracts == null) g.contracts = new java.util.ArrayList<>();
        if (g.motd == null) g.motd = "";
        if (g.color == null) g.color = "#c8743a";
        if (g.stash == null) g.stash = new java.util.ArrayList<>();
        if (g.boosterEnds == null) g.boosterEnds = new HashMap<>();
        if (g.boosterReady == null) g.boosterReady = new HashMap<>();
        for (Gang.Member m : g.members.values()) if (m.rank == null) m.rank = Rank.RECRUIT;
    }

    void save(Root root) {
        Checkpoints.get().dirty("gangs", () -> GSON.toJson(root));
    }
}
