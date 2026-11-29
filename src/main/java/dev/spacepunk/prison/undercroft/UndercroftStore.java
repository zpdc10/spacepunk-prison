package dev.spacepunk.prison.undercroft;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/** undercroft-data.yml: whether (and which version of) the layout was built, where the hot ore veins are, who controls
 * each lab, and the cook sitting in each lab's still (so cooks survive restarts). */
final class UndercroftStore {
    record Vein(int x, int y, int z, int ring) {}
    record Controller(String id, String name) {}

    /** A cook in a lab's still. Runs on its own; finished batches wait in the still until collected or stolen. */
    static final class Still {
        final UUID owner;
        final String ownerName, recipe;
        final int batches;
        /** Seconds cooked so far. */
        int elapsed;
        /** Finished batches already collected or stolen. */
        int taken;
        /** Epoch millis when the last batch finished (0 while cooking). */
        long doneAt;
        /** Cook speed (1 = normal) and thief time multiplier, from the cook's Chemistry skill when they started. */
        double speed = 1, guard = 1;
        /** Part-seconds of cooking carried between ticks when speed isn't 1. */
        double carry;

        Still(UUID owner, String ownerName, String recipe, int batches) {
            this.owner = owner;
            this.ownerName = ownerName;
            this.recipe = recipe;
            this.batches = batches;
        }
    }

    private final File file;
    private final Logger log;
    boolean generated;
    /** Layout version the world was last built with (0 = before versioning). */
    int layout;
    final List<Vein> veins = new ArrayList<>();
    final Map<String, Controller> controllers = new LinkedHashMap<>();
    final Map<String, Still> stills = new LinkedHashMap<>();

    UndercroftStore(File file, Logger log) {
        this.file = file;
        this.log = log;
        load();
    }

    void load() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        generated = y.getBoolean("generated", false);
        layout = y.getInt("layout-version", 0);
        veins.clear();
        for (String s : y.getStringList("veins")) {
            String[] p = s.split(",");
            if (p.length < 4) continue;
            try {
                veins.add(new Vein(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3])));
            } catch (NumberFormatException ignored) {
                // skip bad line
            }
        }
        controllers.clear();
        ConfigurationSection c = y.getConfigurationSection("labs");
        if (c != null) for (String id : c.getKeys(false)) {
            String cid = c.getString(id + ".controller");
            if (cid != null) controllers.put(id, new Controller(cid, c.getString(id + ".name", cid)));
        }
        stills.clear();
        ConfigurationSection st = y.getConfigurationSection("stills");
        if (st != null) for (String id : st.getKeys(false)) {
            ConfigurationSection s = st.getConfigurationSection(id);
            if (s == null) continue;
            try {
                Still v = new Still(UUID.fromString(s.getString("owner", "")), s.getString("owner-name", "?"),
                        s.getString("recipe", ""), Math.max(1, s.getInt("batches", 1)));
                v.elapsed = s.getInt("elapsed");
                v.taken = s.getInt("taken");
                v.doneAt = s.getLong("done-at");
                v.speed = Math.max(0.1, s.getDouble("speed", 1));
                v.guard = Math.max(0.1, s.getDouble("guard", 1));
                v.carry = s.getDouble("carry", 0);
                stills.put(id, v);
            } catch (IllegalArgumentException ignored) {
                // bad owner id: drop it
            }
        }
    }

    void save() {
        YamlConfiguration y = new YamlConfiguration();
        y.set("generated", generated);
        y.set("layout-version", layout);
        y.set("veins", veins.stream().map(v -> v.x() + "," + v.y() + "," + v.z() + "," + v.ring()).toList());
        for (Map.Entry<String, Controller> e : controllers.entrySet()) {
            y.set("labs." + e.getKey() + ".controller", e.getValue().id());
            y.set("labs." + e.getKey() + ".name", e.getValue().name());
        }
        for (Map.Entry<String, Still> e : stills.entrySet()) {
            String k = "stills." + e.getKey() + ".";
            Still v = e.getValue();
            y.set(k + "owner", v.owner.toString());
            y.set(k + "owner-name", v.ownerName);
            y.set(k + "recipe", v.recipe);
            y.set(k + "batches", v.batches);
            y.set(k + "elapsed", v.elapsed);
            y.set(k + "taken", v.taken);
            y.set(k + "done-at", v.doneAt);
            y.set(k + "speed", v.speed);
            y.set(k + "guard", v.guard);
            y.set(k + "carry", v.carry);
        }
        try {
            y.save(file);
        } catch (IOException e) {
            log.log(Level.WARNING, "[undercroft] could not save " + file.getName(), e);
        }
    }
}
