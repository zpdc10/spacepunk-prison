package dev.spacepunk.prison.drill;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Persistent per-player drill state, stored as JSON in PlayerProfile.moduleData("drill"). */
public final class DrillData {
    public int version = 2;
    public String frame;
    public Map<String, Integer> levels = new HashMap<>();
    /** Old (version 1) socketed module ids. Emptied on join: those modules go back to the player as items. */
    public List<String> sockets = new ArrayList<>();
    /** Modules fitted on the module rig. */
    public List<Placed> rig = new ArrayList<>();
    /** Modules on the other rigs, by rig key: "rod" (Rod Rig), "gun:<gun id>" (that gun's Weapon Rig). */
    public Map<String, List<Placed>> gear = new HashMap<>();
    /** Module recipes the player has learned (Assembly Bench). */
    public Set<String> schematics = new LinkedHashSet<>();
    /** Hidden module combos the player has discovered. */
    public Set<String> combos = new LinkedHashSet<>();
    /** Exo-Rig tiers bought (0 = none yet). */
    public int exoTier;
    /** Rig expansions bought with Shards. */
    public int expansion;
    public long blocksMined;
    public long tokensFound;
    public long modulesFound;
    public long modulesFused;
    public long overheats;
    public long perfectVents;
    /** Special drills built at the Drill Forge (special-drills.yml). */
    public List<Special> hangar = new ArrayList<>();
    /** uid of the installed special drill, or null for the stock drill. */
    public String installed;
    /** Drill parts the player has ever held (the forge shows their names). */
    public Set<String> partsSeen = new LinkedHashSet<>();
    /** Quirk and flaw ids the player has ever discovered, as "design:quirk" (and "quirk" for shared ones). */
    public Set<String> quirksSeen = new LinkedHashSet<>();
    public long partsFound;
    public long specialsBuilt;

    /** One built special drill. */
    public static final class Special {
        public String uid;
        public String design;
        /** Rolled hidden quirk and flaw ids. */
        public List<String> quirks = new ArrayList<>();
        /** Which of those the player has discovered. */
        public Set<String> revealed = new LinkedHashSet<>();
        /** Hand-mined blocks with this drill installed. */
        public long blocks;
        public long builtAt;

        public Special() {}
    }

    /** One module on the rig: pivot cell (x, y), quarter turns clockwise, mark. */
    public static final class Placed {
        public String id;
        public int mk = 1;
        public int x;
        public int y;
        public int rot;

        public Placed() {}

        public Placed(String id, int mk, int x, int y, int rot) {
            this.id = id;
            this.mk = mk;
            this.x = x;
            this.y = y;
            this.rot = rot;
        }
    }

    /** Fills in anything missing after Gson. */
    public DrillData normalize(String defaultFrame) {
        if (frame == null) frame = defaultFrame;
        if (levels == null) levels = new HashMap<>();
        if (sockets == null) sockets = new ArrayList<>();
        if (rig == null) rig = new ArrayList<>();
        rig.removeIf(p -> p == null || p.id == null);
        for (Placed p : rig) if (p.mk < 1) p.mk = 1;
        if (gear == null) gear = new HashMap<>();
        gear.values().removeIf(l -> l == null);
        for (List<Placed> l : gear.values()) {
            l.removeIf(p -> p == null || p.id == null);
            for (Placed p : l) if (p.mk < 1) p.mk = 1;
        }
        if (schematics == null) schematics = new LinkedHashSet<>();
        if (combos == null) combos = new LinkedHashSet<>();
        if (expansion < 0) expansion = 0;
        if (hangar == null) hangar = new ArrayList<>();
        hangar.removeIf(x -> x == null || x.uid == null || x.design == null);
        for (Special x : hangar) {
            if (x.quirks == null) x.quirks = new ArrayList<>();
            if (x.revealed == null) x.revealed = new LinkedHashSet<>();
        }
        if (installed != null && special(installed) == null) installed = null;
        if (partsSeen == null) partsSeen = new LinkedHashSet<>();
        if (quirksSeen == null) quirksSeen = new LinkedHashSet<>();
        return this;
    }

    public int level(Enchant e) { return levels.getOrDefault(e.id(), 0); }

    public void level(Enchant e, int lvl) {
        if (lvl <= 0) levels.remove(e.id()); else levels.put(e.id(), lvl);
    }

    public Special special(String uid) {
        if (uid == null) return null;
        for (Special x : hangar) if (uid.equals(x.uid)) return x;
        return null;
    }

    /** The installed special drill, or null. */
    public Special installedSpecial() { return special(installed); }

    public boolean hasModule(String moduleId) {
        for (Placed p : rig) if (p.id.equals(moduleId)) return true;
        return false;
    }
}
