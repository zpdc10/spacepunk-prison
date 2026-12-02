package dev.spacepunk.prison.workshop;

import dev.spacepunk.prison.workshop.BayData.MachineData;
import dev.spacepunk.prison.workshop.BayData.NodeData;
import org.bukkit.block.BlockFace;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Belt routing from one machine's front: plain conveyor lines plus Belt Splitters, Belt Mergers and Sorting Filters.
 * Pure data like the {@link Simulator}. Belts have no rate limit: a delivery moves everything the machines at the far
 * end have room for in one step, so a belt network is never what slows a line down.
 *
 * <ul>
 *   <li>Conveyor and Merger: items leave through the front, whatever side they came in.</li>
 *   <li>Splitter: items leave through the front, left and right (never back the way they came). Even mode shares them
 *       out in turn and gives a full branch's share to the others; overflow mode fills the front first, then left,
 *       then right.</li>
 *   <li>Filter: items that match a rule leave through the front, everything else through the sides (inverted: the
 *       other way round). Items with nowhere to go stay in the machine that made them.</li>
 * </ul>
 * A node side only counts as an output if a machine or belt is there and isn't pointing back into the node.
 * Each delivery follows at most {@code logistics.route-budget} belt cells, so a tangled web can't stall the tick.
 */
final class Belts {
    static final String CONVEYOR = "conveyor";
    static final String SPLITTER = "splitter";
    static final String MERGER = "merger";
    static final String FILTER = "filter";
    /** Placeable belt parts besides the plain conveyor, in shop order. */
    static final List<String> PARTS = List.of(SPLITTER, MERGER, FILTER);

    /** Repeater delay that marks each belt type in the world (the resource pack draws each delay differently). */
    static int delay(String type) {
        if (type == null) return 1;
        return switch (type) {
            case SPLITTER -> 2;
            case MERGER -> 3;
            case FILTER -> 4;
            default -> 1;
        };
    }

    /** Ends of the network: how many units a machine takes now, and handing them over. */
    interface Ends {
        long accepts(MachineData target, String key);

        void deliver(MachineData target, String key, long n);
    }

    private final Bay bay;
    private final WorkshopConfig c;
    private final MachineData origin;
    private final Ends ends;
    private final Set<String> path = new HashSet<>();
    private int budget;

    Belts(Bay bay, WorkshopConfig c, MachineData origin, Ends ends) {
        this.bay = bay;
        this.c = c;
        this.origin = origin;
        this.ends = ends;
    }

    // ---- directions ----

    static BlockFace left(BlockFace f) {
        return switch (f) {
            case NORTH -> BlockFace.WEST;
            case WEST -> BlockFace.SOUTH;
            case SOUTH -> BlockFace.EAST;
            default -> BlockFace.NORTH;
        };
    }

    static BlockFace right(BlockFace f) { return left(f).getOppositeFace(); }

    static BlockFace clockwise(BlockFace f) { return right(f); }

    private BlockFace start() { return BayWorld.face(origin.facing); }

    // ---- deliveries ----

    /** Units of this item the network in front of the origin can take right now (an upper bound). */
    long room(String key) {
        if (origin == null) return 0;
        BlockFace f = start();
        budget = c.routeBudget;
        path.clear();
        return walk(origin.x + f.getModX(), origin.y, origin.z + f.getModZ(), f, key, Long.MAX_VALUE, 0, true);
    }

    /** Sends up to n units into the network in front of the origin; returns how many were delivered. */
    long send(String key, long n) {
        if (origin == null || n <= 0) return 0;
        BlockFace f = start();
        budget = c.routeBudget;
        path.clear();
        return walk(origin.x + f.getModX(), origin.y, origin.z + f.getModZ(), f, key, n, 0, false);
    }

    private long walk(int x, int y, int z, BlockFace dir, String key, long n, int depth, boolean dry) {
        if (n <= 0 || depth > c.maxConveyor || budget-- <= 0) return 0;
        MachineData t = bay.machineAt(x, y, z);
        if (t != null) {
            if (t == origin) return 0;
            long room = Math.min(n, ends.accepts(t, key));
            if (!dry && room > 0) ends.deliver(t, key, room);
            return Math.max(0, room);
        }
        String flow = bay.conveyorAt(x, y, z);
        if (flow == null) return 0;
        String pos = BayData.pos(x, y, z);
        if (!path.add(pos)) return 0;
        try {
            BlockFace f = BayWorld.face(flow);
            NodeData node = bay.nodeAt(x, y, z);
            List<BlockFace> outs = outputs(x, y, z, f, dir, node, key);
            if (outs.isEmpty()) return 0;
            if (outs.size() == 1) {
                BlockFace o = outs.get(0);
                return walk(x + o.getModX(), y, z + o.getModZ(), o, key, n, depth + 1, dry);
            }
            if (dry) {
                long sum = 0;
                for (BlockFace o : outs) {
                    sum += walk(x + o.getModX(), y, z + o.getModZ(), o, key, n - sum, depth + 1, true);
                    if (sum >= n) break;
                }
                return Math.min(n, sum);
            }
            boolean overflow = node != null && SPLITTER.equals(node.type) && "overflow".equals(node.mode);
            return overflow ? fill(x, y, z, outs, key, n, depth) : share(x, y, z, outs, node, key, n, depth);
        } finally {
            path.remove(pos);
        }
    }

    /** Overflow: first output takes all it can, the rest go on to the next. */
    private long fill(int x, int y, int z, List<BlockFace> outs, String key, long n, int depth) {
        long sent = 0;
        for (BlockFace o : outs) {
            if (sent >= n) break;
            sent += walk(x + o.getModX(), y, z + o.getModZ(), o, key, n - sent, depth + 1, false);
        }
        return sent;
    }

    /** Even: each output gets an equal share, the odd units go round in turn, and a full output's share moves on. */
    private long share(int x, int y, int z, List<BlockFace> outs, NodeData node, String key, long n, int depth) {
        int k = outs.size();
        int first = node == null ? 0 : Math.floorMod(node.rr, k);
        long base = n / k;
        int extra = (int) (n % k);
        boolean[] full = new boolean[k];
        long sent = 0;
        for (int i = 0; i < k; i++) {
            int idx = (first + i) % k;
            BlockFace o = outs.get(idx);
            long want = base + (i < extra ? 1 : 0);
            if (want <= 0) continue;
            long got = walk(x + o.getModX(), y, z + o.getModZ(), o, key, want, depth + 1, false);
            if (got < want) full[idx] = true;
            sent += got;
        }
        for (int i = 0; i < k && sent < n; i++) {
            int idx = (first + i) % k;
            if (full[idx]) continue;
            BlockFace o = outs.get(idx);
            sent += walk(x + o.getModX(), y, z + o.getModZ(), o, key, n - sent, depth + 1, false);
        }
        if (node != null) node.rr = Math.floorMod(first + Math.max(1, extra), k);
        return sent;
    }

    /** Where items of this key leave a belt cell that they entered moving in direction dir (key null = every way). */
    private List<BlockFace> outputs(int x, int y, int z, BlockFace f, BlockFace dir, NodeData node, String key) {
        List<BlockFace> outs = new ArrayList<>(3);
        if (node == null || MERGER.equals(node.type)) {
            outs.add(f);
            return outs;
        }
        BlockFace back = dir.getOppositeFace();
        List<BlockFace> candidates;
        if (SPLITTER.equals(node.type) || key == null) {
            candidates = List.of(f, left(f), right(f));
        } else {
            boolean front = matches(c, node, key) != node.invert;
            candidates = front ? List.of(f) : List.of(left(f), right(f));
        }
        for (BlockFace o : candidates) if (o != back && isOutlet(x, y, z, o)) outs.add(o);
        return outs;
    }

    /** True if the block on side o of a node can take items: a machine or belt that doesn't point back into it. */
    boolean isOutlet(int x, int y, int z, BlockFace o) {
        int nx = x + o.getModX(), nz = z + o.getModZ();
        BlockFace back = o.getOppositeFace();
        MachineData m = bay.machineAt(nx, y, nz);
        if (m != null) return m != origin && BayWorld.face(m.facing) != back;
        String flow = bay.conveyorAt(nx, y, nz);
        return flow != null && BayWorld.face(flow) != back;
    }

    /** True if the block on side o of a belt cell pushes into it (a machine front or a belt pointing at it). */
    boolean isInlet(int x, int y, int z, BlockFace o) {
        int nx = x + o.getModX(), nz = z + o.getModZ();
        BlockFace back = o.getOppositeFace();
        MachineData m = bay.machineAt(nx, y, nz);
        if (m != null) return BayWorld.face(m.facing) == back;
        String flow = bay.conveyorAt(nx, y, nz);
        return flow != null && BayWorld.face(flow) == back;
    }

    // ---- filter rules ----

    /**
     * Rules: an item id ("spacepunk:copper_ingot", "minecraft:copper_ore"), a stage ("stage:refined": any good from
     * that pipeline step; raw ore is "stage:raw"), or a quality ("quality:refined" = Refined or better,
     * "quality:pristine"). An item matches if any rule matches.
     */
    static boolean matches(WorkshopConfig c, NodeData node, String key) {
        String base = BayData.base(key);
        int q = BayData.quality(key);
        for (String rule : node.rules) {
            if (rule.startsWith("stage:")) {
                if (stageOf(c, base).name().equalsIgnoreCase(rule.substring(6))) return true;
            } else if (rule.startsWith("quality:")) {
                String want = rule.substring(8);
                if ("refined".equals(want) && q >= 1) return true;
                if ("pristine".equals(want) && q >= 2) return true;
            } else if (rule.equals(base)) {
                return true;
            }
        }
        return false;
    }

    static WorkshopConfig.Stage stageOf(WorkshopConfig c, String base) {
        WorkshopConfig.Good g = c.goods.get(base);
        return g == null ? WorkshopConfig.Stage.RAW : g.stage();
    }

    static String stageRule(WorkshopConfig.Stage s) { return "stage:" + s.name().toLowerCase(Locale.ROOT); }

    // ---- map views (menus and statuses) ----

    /** Every machine items from the origin can reach, whatever they are. */
    List<MachineData> endpoints() {
        if (origin == null) return List.of();
        BlockFace f = start();
        return endpointsFrom(origin.x, origin.y, origin.z, f);
    }

    /** Every machine reachable from the block on side o of (x, y, z), whatever the items are. */
    List<MachineData> endpointsFrom(int x, int y, int z, BlockFace o) {
        Set<MachineData> out = new LinkedHashSet<>();
        budget = c.routeBudget;
        path.clear();
        collect(x + o.getModX(), y, z + o.getModZ(), o, 0, out);
        return new ArrayList<>(out);
    }

    private void collect(int x, int y, int z, BlockFace dir, int depth, Set<MachineData> out) {
        if (depth > c.maxConveyor || budget-- <= 0) return;
        MachineData t = bay.machineAt(x, y, z);
        if (t != null) {
            if (t != origin) out.add(t);
            return;
        }
        String flow = bay.conveyorAt(x, y, z);
        if (flow == null) return;
        String pos = BayData.pos(x, y, z);
        if (!path.add(pos)) return;
        try {
            for (BlockFace o : outputs(x, y, z, BayWorld.face(flow), dir, bay.nodeAt(x, y, z), null)) {
                collect(x + o.getModX(), y, z + o.getModZ(), o, depth + 1, out);
            }
        } finally {
            path.remove(pos);
        }
    }

    /**
     * Push order rank for the origin: 0 if its line enters a priority Merger through the priority side, 2 if it
     * enters one through another side, 1 otherwise. Follows the main path (splitters: the first output, filters:
     * the front) to the first Merger with a priority set.
     */
    int rank() {
        if (origin == null) return 1;
        BlockFace dir = start();
        int x = origin.x + dir.getModX(), y = origin.y, z = origin.z + dir.getModZ();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i <= c.maxConveyor; i++) {
            String flow = bay.conveyorAt(x, y, z);
            if (flow == null || !seen.add(BayData.pos(x, y, z))) return 1;
            BlockFace f = BayWorld.face(flow);
            NodeData node = bay.nodeAt(x, y, z);
            BlockFace next = f;
            if (node != null && MERGER.equals(node.type) && !"none".equals(node.priority)) {
                return entrySide(f, dir).equals(node.priority) ? 0 : 2;
            }
            if (node != null && SPLITTER.equals(node.type)) {
                next = null;
                for (BlockFace o : List.of(f, left(f), right(f))) {
                    if (o != dir.getOppositeFace() && isOutlet(x, y, z, o)) {
                        next = o;
                        break;
                    }
                }
                if (next == null) return 1;
            }
            dir = next;
            x += next.getModX();
            z += next.getModZ();
        }
        return 1;
    }

    /** Which side of a belt cell facing f items moving in direction dir came in through: back, left or right. */
    static String entrySide(BlockFace f, BlockFace dir) {
        if (dir == f) return "back";
        if (dir == right(f)) return "left";
        if (dir == left(f)) return "right";
        return "front";
    }
}
