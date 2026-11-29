package dev.spacepunk.prison.undercroft;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Plans the Undercroft as a winding sewer network. Pure Java (no Bukkit), so it can be rendered offline.
 *
 * <p>Each ring is an X band (ring lookup stays "by X"): inside it a grid of cells becomes a random maze (long,
 * twisting corridors) with extra loops for flanking. The path from the ring's entry gate to its exit gate is the
 * main sewer: wide, vaulted, with a sludge channel down the middle. Other links are side tunnels or cramped
 * maintenance ducts. Some cells become chambers: cistern halls with catwalks, the drug lab, pump rooms, smuggler
 * stashes, collapsed rooms, sludge basins and junction rooms. Rings only touch at narrow blast-door gates, so the
 * prestige gate and the PvP/safe rules keep working unchanged.
 *
 * <p>Output goes through {@link Sink} as Minecraft block-data strings (e.g. {@code minecraft:lantern[hanging=true]}).
 */
final class SewerLayout {
    /** Bump when the generated structure changes; a stored older version is rebuilt on the next start. */
    static final int VERSION = 2;
    static final int CELL = 10;

    record RingSpec(int number, String name, int prestige, int xMin, int xMax, String ore, String light, String biome,
                    int veins, int veinSize, int cover, List<int[]> labs) {}

    record Spec(int floorY, int halfWidth, int ceilingHeight, int cpXMin, int cpXMax, long seed, String cpName,
                List<RingSpec> rings) {}

    interface Sink {
        void block(int x, int y, int z, String data);
        void sign(int x, int y, int z, String data, List<String> front, List<String> back);
        void biome(int x, int y, int z, String biome);
        void vein(int x, int y, int z, int ring);
    }

    // column kinds
    static final byte ROCK = 0, WALK = 1, CHANNEL = 2, GRATE = 3, POOL = 4;
    // column classes
    static final byte MAIN = 1, SIDE = 2, DUCT = 3, ROOM = 4, DOOR = 5, NICHE = 6;

    enum RoomType { CHECKPOINT, LAB, HALL, CORE, STASH, PUMP, COLLAPSE, BASIN, JUNCTION }

    static final class Room {
        final int x0, z0, x1, z1, h, ring;
        final RoomType type;
        final List<Integer> laneX = new ArrayList<>(), laneZ = new ArrayList<>();
        int[] lab;

        Room(RoomType type, int ring, int x0, int z0, int x1, int z1, int h) {
            this.type = type; this.ring = ring; this.x0 = x0; this.z0 = z0; this.x1 = x1; this.z1 = z1; this.h = h;
        }

        int edge(int x, int z) { return Math.min(Math.min(x - x0, x1 - x), Math.min(z - z0, z1 - z)); }
        boolean in(int x, int z) { return x >= x0 && x <= x1 && z >= z0 && z <= z1; }

        /** Keep a 3-wide cross clear through every cell centre so the tunnels stay connected. */
        boolean lane(int x, int z) {
            for (int lx : laneX) if (Math.abs(x - lx) <= 1) return true;
            for (int lz : laneZ) if (Math.abs(z - lz) <= 1) return true;
            return false;
        }

        int cx() { return (x0 + x1) / 2; }
        int cz() { return (z0 + z1) / 2; }
    }

    record Sign(int x, int y, int z, String data, List<String> front, List<String> back) {}

    record Gate(int x, int z, int fromRing, int toRing) {}

    private final Spec s;
    private final int f, top, X0, X1, Z0, Z1, Y0, Y1, NX, NZ, NY;
    private final String[] vox;
    private final byte[] kind, height, axis, off, cls;
    private final short[] roomAt;
    private final List<Room> rooms = new ArrayList<>();
    private final List<Sign> signs = new ArrayList<>();
    private final List<Gate> gates = new ArrayList<>();
    private final List<int[]> veinsOut = new ArrayList<>();
    private final Set<Long> reserved = new HashSet<>();
    private final Random rng;
    private final long seed;

    SewerLayout(Spec s) {
        this.s = s;
        this.f = s.floorY();
        this.top = f + s.ceilingHeight();
        this.X0 = s.cpXMin() - 1;
        this.X1 = s.rings().getLast().xMax();
        this.Z0 = -s.halfWidth() - 1;
        this.Z1 = s.halfWidth() + 1;
        this.Y0 = f - 3;
        this.Y1 = top;
        NX = X1 - X0 + 1; NZ = Z1 - Z0 + 1; NY = Y1 - Y0 + 1;
        vox = new String[NX * NZ * NY];
        kind = new byte[NX * NZ];
        height = new byte[NX * NZ];
        axis = new byte[NX * NZ];
        off = new byte[NX * NZ];
        cls = new byte[NX * NZ];
        roomAt = new short[NX * NZ];
        seed = s.seed();
        rng = new Random(seed);
    }

    // ------------------------------------------------------------------ palettes

    record Pal(String rock, String[] wall, String[] patch, String base, String trim, String band, String[] floor,
               String curb, String bed, String[] ceiling, String duct, String ductAlt, String ductFloor, String lantern,
               String bulb, String[] debris, String pillar, String pillarTrim, String[] rubble, String slab, String grate) {}

    private static final Pal CHECKPOINT = new Pal("minecraft:deepslate",
            a("polished_andesite", "polished_andesite", "polished_andesite", "smooth_stone", "andesite"),
            a("light_gray_concrete"), "minecraft:polished_blackstone", "minecraft:polished_blackstone",
            "minecraft:light_gray_concrete", a("polished_andesite", "smooth_stone"), "minecraft:yellow_terracotta",
            "minecraft:polished_deepslate", a("smooth_stone"), "minecraft:smooth_stone", "minecraft:polished_andesite",
            "minecraft:polished_andesite", "minecraft:lantern[hanging=true]", "minecraft:waxed_copper_bulb[lit=true]",
            a(), "minecraft:polished_blackstone", "minecraft:polished_blackstone", a("andesite"),
            "minecraft:smooth_stone_slab[type=top]", "minecraft:waxed_copper_grate");

    private static final Pal BILGE = new Pal("minecraft:deepslate",
            a("deepslate_bricks", "deepslate_bricks", "deepslate_bricks", "deepslate_bricks", "deepslate_bricks",
                    "cracked_deepslate_bricks", "cracked_deepslate_bricks", "polished_deepslate", "deepslate_tiles", "tuff_bricks"),
            a("waxed_exposed_copper", "waxed_weathered_copper", "mud_bricks", "packed_mud", "mud_bricks"),
            "minecraft:polished_blackstone_bricks", "minecraft:polished_deepslate", "minecraft:waxed_exposed_cut_copper",
            a("deepslate_tiles", "deepslate_tiles", "deepslate_tiles", "cracked_deepslate_tiles", "cracked_deepslate_tiles",
                    "polished_deepslate", "polished_deepslate", "cobbled_deepslate", "packed_mud"),
            "minecraft:waxed_exposed_cut_copper", "minecraft:mud",
            a("deepslate_tiles", "deepslate_tiles", "deepslate_bricks", "deepslate_bricks", "polished_deepslate"),
            "minecraft:waxed_exposed_cut_copper", "minecraft:waxed_weathered_cut_copper", "minecraft:waxed_weathered_cut_copper",
            "minecraft:lantern[hanging=true]", "minecraft:waxed_exposed_copper_bulb[lit=true]",
            a("moss_carpet", "cobbled_deepslate_slab[type=bottom]", "brown_carpet", "candle[candles=2,lit=true]"),
            "minecraft:polished_deepslate", "minecraft:polished_blackstone_bricks",
            a("cobbled_deepslate", "cobbled_deepslate", "tuff", "cobblestone", "andesite"),
            "minecraft:waxed_weathered_cut_copper_slab[type=top]", "minecraft:waxed_weathered_copper_grate");

    private static final Pal RUN = new Pal("minecraft:tuff",
            a("tuff_bricks", "tuff_bricks", "tuff_bricks", "tuff_bricks", "polished_tuff", "polished_tuff",
                    "mossy_stone_bricks", "mossy_stone_bricks", "mossy_cobblestone", "chiseled_tuff"),
            a("moss_block", "waxed_oxidized_copper", "mossy_cobblestone", "moss_block"),
            "minecraft:cobbled_deepslate", "minecraft:chiseled_tuff_bricks", "minecraft:waxed_oxidized_cut_copper",
            a("polished_tuff", "polished_tuff", "tuff", "tuff", "mossy_stone_bricks", "mud", "moss_block", "tuff_bricks"),
            "minecraft:waxed_oxidized_cut_copper", "minecraft:mud",
            a("tuff_bricks", "tuff_bricks", "polished_tuff"),
            "minecraft:waxed_oxidized_cut_copper", "minecraft:waxed_weathered_cut_copper", "minecraft:waxed_oxidized_cut_copper",
            "minecraft:soul_lantern[hanging=true]", "minecraft:waxed_weathered_copper_bulb[lit=true]",
            a("moss_carpet", "moss_carpet", "glow_lichen[down=true]", "tuff_slab[type=bottom]"),
            "minecraft:polished_tuff", "minecraft:chiseled_tuff",
            a("tuff", "tuff", "cobbled_deepslate", "mossy_cobblestone", "moss_block"),
            "minecraft:waxed_oxidized_cut_copper_slab[type=top]", "minecraft:waxed_oxidized_copper_grate");

    private static final Pal SUMP = new Pal("minecraft:blackstone",
            a("polished_blackstone_bricks", "polished_blackstone_bricks", "polished_blackstone_bricks", "polished_blackstone_bricks",
                    "cracked_polished_blackstone_bricks", "cracked_polished_blackstone_bricks", "blackstone",
                    "polished_basalt", "nether_bricks"),
            a("magma_block", "red_nether_bricks", "netherrack", "red_nether_bricks"),
            "minecraft:polished_blackstone", "minecraft:chiseled_polished_blackstone", "minecraft:red_nether_bricks",
            a("blackstone", "blackstone", "polished_blackstone", "polished_blackstone", "cracked_polished_blackstone_bricks",
                    "cracked_polished_blackstone_bricks", "basalt"),
            "minecraft:polished_basalt", "minecraft:magma_block",
            a("polished_blackstone_bricks", "polished_blackstone_bricks", "blackstone"),
            "minecraft:polished_blackstone", "minecraft:waxed_exposed_cut_copper", "minecraft:polished_blackstone",
            "minecraft:lantern[hanging=true]", "minecraft:waxed_exposed_copper_bulb[lit=true]",
            a("blackstone_slab[type=bottom]", "black_carpet", "candle[candles=3,lit=true]"),
            "minecraft:polished_basalt", "minecraft:polished_blackstone_bricks",
            a("blackstone", "blackstone", "basalt", "netherrack", "cobbled_deepslate"),
            "minecraft:polished_blackstone_slab[type=top]", "minecraft:waxed_exposed_copper_grate");

    private static String[] a(String... names) {
        String[] out = new String[names.length];
        for (int i = 0; i < names.length; i++) out[i] = names[i].contains(":") ? names[i] : "minecraft:" + names[i];
        return out;
    }

    /** Deep pools never sit on magma: its bubble column would drag players under. */
    private static String poolBed(Pal p) { return p.bed().contains("magma") ? "minecraft:soul_soil" : p.bed(); }

    private Pal pal(int ring) {
        return switch (ring) {
            case 0 -> CHECKPOINT;
            case 1 -> BILGE;
            case 2 -> RUN;
            default -> SUMP;
        };
    }

    private RingSpec spec(int ring) { return ring >= 1 && ring <= s.rings().size() ? s.rings().get(ring - 1) : null; }

    private String light(int ring) {
        RingSpec r = spec(ring);
        return r == null ? "minecraft:sea_lantern" : r.light();
    }

    // ------------------------------------------------------------------ grid helpers

    private boolean inGrid(int x, int z) { return x >= X0 && x <= X1 && z >= Z0 && z <= Z1; }
    private int ci(int x, int z) { return (x - X0) * NZ + (z - Z0); }
    private int vi(int x, int y, int z) { return ci(x, z) * NY + (y - Y0); }

    private void set(int x, int y, int z, String b) {
        if (inGrid(x, z) && y >= Y0 && y <= Y1) vox[vi(x, y, z)] = b;
    }

    private String get(int x, int y, int z) { return inGrid(x, z) && y >= Y0 && y <= Y1 ? vox[vi(x, y, z)] : null; }

    private boolean air(int x, int y, int z) { return "minecraft:air".equals(get(x, y, z)); }

    private boolean open(int x, int z) { return inGrid(x, z) && kind[ci(x, z)] != ROCK; }

    private int h(int x, int z) { return inGrid(x, z) ? height[ci(x, z)] : 0; }

    private Room room(int x, int z) {
        if (!inGrid(x, z)) return null;
        int r = roomAt[ci(x, z)];
        return r == 0 ? null : rooms.get(r - 1);
    }

    int ringOfX(int x) {
        if (x < s.cpXMax()) return 0;
        for (RingSpec r : s.rings()) if (x < r.xMax()) return r.number();
        return s.rings().size();
    }

    private static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    private double rnd(int x, int y, int z, int salt) {
        long h = seed * 0x9E3779B97F4A7C15L + x * 0xC2B2AE3D27D4EB4FL + y * 0x165667B19E3779F9L + z * 0x27D4EB2F165667C5L
                + salt * 0x94D049BB133111EBL;
        h ^= h >>> 33; h *= 0xff51afd7ed558ccdL; h ^= h >>> 33; h *= 0xc4ceb9fe1a85ec53L; h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    private static String pick(String[] arr, double r) { return arr[Math.min(arr.length - 1, (int) (r * arr.length))]; }

    // ------------------------------------------------------------------ carving

    private void carve(int x, int z, int hh, byte k, byte c, int ax, int o) {
        if (!inGrid(x, z) || x <= X0 || x >= X1 || z <= Z0 || z >= Z1) return;
        hh = Math.max(2, Math.min(hh, s.ceilingHeight() - 1));
        int i = ci(x, z);
        if (kind[i] == ROCK) {
            kind[i] = k; height[i] = (byte) hh; axis[i] = (byte) ax; off[i] = (byte) o; cls[i] = c;
            return;
        }
        if (k == WALK && kind[i] == CHANNEL && (c == SIDE || c == DUCT || c == DOOR)) kind[i] = GRATE;
        else if (k == CHANNEL && kind[i] == WALK) kind[i] = CHANNEL;
        else if (k == GRATE) kind[i] = GRATE;
        if (hh > height[i]) { height[i] = (byte) hh; axis[i] = (byte) ax; off[i] = (byte) o; cls[i] = c; }
    }

    /** An axis-aligned tunnel from (ax,az) to (bx,bz), vaulted (lower at the shoulders), with an optional channel. */
    private void tunnel(int ax, int az, int bx, int bz, byte c, int half, int hh, int ch) {
        boolean alongX = az == bz;
        int a0 = alongX ? Math.min(ax, bx) : Math.min(az, bz), a1 = alongX ? Math.max(ax, bx) : Math.max(az, bz);
        int center = alongX ? az : ax;
        for (int a = a0 - half; a <= a1 + half; a++) {
            int beyond = a < a0 ? a0 - a : a > a1 ? a - a1 : 0;
            for (int o = -half; o <= half; o++) {
                int d = Math.max(Math.abs(o), beyond);
                if (d > half) continue;
                int sh = half >= 2 ? Math.max(0, d - (half - 2)) : 0;
                boolean chan = ch >= 0 && Math.abs(o) <= ch && beyond == 0;
                byte k = chan ? (c == MAIN && Math.floorMod(a, 11) == 0 ? GRATE : CHANNEL) : WALK;
                int x = alongX ? a : center + o, z = alongX ? center + o : a;
                carve(x, z, hh - sh, k, c, alongX ? 0 : 1, o);
            }
        }
    }

    private Room addRoom(RoomType t, int ring, int x0, int z0, int x1, int z1, int hh, boolean keepChannels) {
        Room r = new Room(t, ring, x0, z0, x1, z1, hh);
        rooms.add(r);
        short id = (short) rooms.size();
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            if (!inGrid(x, z)) continue;
            int e = r.edge(x, z);
            int sh = hh >= 8 ? (e == 0 ? 3 : e == 1 ? 2 : e == 2 ? 1 : 0) : (e == 0 ? 1 : 0);
            int i = ci(x, z);
            byte k = keepChannels && (kind[i] == CHANNEL || kind[i] == GRATE) ? kind[i] : WALK;
            if (kind[i] == ROCK) { kind[i] = k; height[i] = 0; }
            else kind[i] = k;
            int nh = Math.max(height[i], Math.min(hh - sh, s.ceilingHeight() - 1));
            height[i] = (byte) nh;
            axis[i] = 2; off[i] = (byte) e; cls[i] = ROOM;
            roomAt[i] = id;
        }
        return r;
    }

    // ------------------------------------------------------------------ maze per ring

    private final class Cell {
        final int i, j, cx, cz;
        final List<Cell> tree = new ArrayList<>(), links = new ArrayList<>();
        Room room;
        Cell parent;
        int depth;

        Cell(int i, int j, int cx, int cz) { this.i = i; this.j = j; this.cx = cx; this.cz = cz; }
    }

    private int zBase() { return -s.halfWidth() + ((2 * s.halfWidth() + 1) - rows() * CELL) / 2; }
    private int rows() { return Math.max(1, (2 * s.halfWidth() + 1) / CELL); }

    /** Builds one ring; returns the exit row (for the next ring's entry). */
    private int buildRing(RingSpec r, int entryRow, boolean last, int entryZ) {
        int cols = Math.max(2, (r.xMax() - r.xMin()) / CELL), rows = rows(), zb = zBase();
        Cell[][] g = new Cell[cols][rows];
        Set<Long> labCells = new HashSet<>();
        for (int[] lab : r.labs()) labCells.add(((long) ((lab[0] - r.xMin()) / CELL) << 32) | ((lab[1] - zb) / CELL));
        int exitRow = entryRow;
        if (!last) {
            List<Integer> far = new ArrayList<>();
            for (int j = 0; j < rows; j++) if (Math.abs(j - entryRow) >= Math.max(1, rows / 3)) far.add(j);
            exitRow = far.isEmpty() ? (entryRow + 1) % rows : far.get(rng.nextInt(far.size()));
        }
        for (int i = 0; i < cols; i++) for (int j = 0; j < rows; j++) {
            int cx = r.xMin() + i * CELL + CELL / 2, cz = zb + j * CELL + CELL / 2;
            boolean fixed = (i == 0 && j == entryRow) || (i == cols - 1 && j == exitRow && !last)
                    || labCells.contains(((long) i << 32) | j);
            if (!fixed) { cx += rng.nextInt(3) - 1; cz += rng.nextInt(3) - 1; }
            if (i == 0 && j == entryRow) cz = entryZ;
            g[i][j] = new Cell(i, j, cx, cz);
        }
        // Randomised depth-first maze: long, twisting corridors.
        Cell start = g[0][entryRow];
        ArrayDeque<Cell> stack = new ArrayDeque<>();
        Set<Cell> seen = new HashSet<>();
        stack.push(start);
        seen.add(start);
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!stack.isEmpty()) {
            Cell c = stack.peek();
            List<Cell> next = new ArrayList<>();
            for (int[] d : dirs) {
                int ni = c.i + d[0], nj = c.j + d[1];
                if (ni >= 0 && nj >= 0 && ni < cols && nj < rows && !seen.contains(g[ni][nj])) next.add(g[ni][nj]);
            }
            if (next.isEmpty()) { stack.pop(); continue; }
            Cell n = next.get(rng.nextInt(next.size()));
            seen.add(n);
            n.parent = c;
            n.depth = c.depth + 1;
            c.tree.add(n); n.tree.add(c);
            c.links.add(n); n.links.add(c);
            stack.push(n);
        }
        // Prune dead ends back into solid rock so the network winds through big rock masses instead of
        // filling the whole band.
        Set<Cell> special = new HashSet<>();
        special.add(start);
        if (!last) special.add(g[cols - 1][exitRow]);
        for (Cell[] col : g) for (Cell c : col) if (labCells.contains(((long) c.i << 32) | c.j)) special.add(c);
        Set<Cell> active = new HashSet<>();
        for (Cell[] col : g) active.addAll(Arrays.asList(col));
        int target = (int) (cols * rows * 0.32);
        for (int pass = 0; pass < 12 && target > 0; pass++) {
            List<Cell> leaves = new ArrayList<>();
            for (Cell c : active) if (c.tree.size() == 1 && !special.contains(c)) leaves.add(c);
            leaves.sort((p1, p2) -> p1.i != p2.i ? Integer.compare(p1.i, p2.i) : Integer.compare(p1.j, p2.j));
            Collections.shuffle(leaves, rng);
            boolean any = false;
            for (Cell c : leaves) {
                if (target <= 0) break;
                if (rng.nextDouble() > 0.55) continue;
                Cell p = c.tree.getFirst();
                if (p.tree.size() <= 1) continue;
                p.tree.remove(c); p.links.remove(c);
                c.tree.clear(); c.links.clear();
                active.remove(c);
                target--;
                any = true;
            }
            if (!any && pass > 4) break;
        }
        // Loops for flanking routes.
        List<Cell[]> loops = new ArrayList<>();
        for (int i = 0; i < cols; i++) for (int j = 0; j < rows; j++) {
            Cell c = g[i][j];
            if (!active.contains(c)) continue;
            for (int[] d : new int[][]{{1, 0}, {0, 1}}) {
                int ni = i + d[0], nj = j + d[1];
                if (ni >= cols || nj >= rows) continue;
                Cell n = g[ni][nj];
                if (!active.contains(n) || c.links.contains(n)) continue;
                if (rng.nextDouble() < 0.16) { c.links.add(n); n.links.add(c); loops.add(new Cell[]{c, n}); }
            }
        }
        // Trunk: tree path from entry to exit (or to the deepest cell in the last ring).
        Cell exit;
        if (last) {
            exit = start;
            for (Cell c : sorted(active)) if (c.depth > exit.depth && !special.contains(c)) exit = c;
        } else exit = g[cols - 1][exitRow];
        List<Cell> trunk = new ArrayList<>();
        for (Cell c = exit; c != null; c = c.parent) trunk.add(c);
        Collections.reverse(trunk);
        Set<String> trunkEdges = new HashSet<>();
        for (int k = 0; k + 1 < trunk.size(); k++) trunkEdges.add(edgeKey(trunk.get(k), trunk.get(k + 1)));
        Set<Cell> trunkCells = new HashSet<>(trunk);

        // Carve: main sewer first so side passages bridge its channel.
        for (int k = 0; k + 1 < trunk.size(); k++) link(trunk.get(k), trunk.get(k + 1), MAIN, r);
        Set<String> done = new HashSet<>(trunkEdges);
        for (Cell c : sorted(active)) for (Cell n : c.tree) {
            if (!done.add(edgeKey(c, n))) continue;
            link(c, n, rng.nextDouble() < 0.6 ? SIDE : DUCT, r);
        }
        for (Cell[] lp : loops) if (done.add(edgeKey(lp[0], lp[1]))) link(lp[0], lp[1], rng.nextDouble() < 0.7 ? DUCT : SIDE, r);

        // Rooms.
        Set<Cell> used = new HashSet<>();
        for (int[] lab : r.labs()) {
            int li = Math.max(0, Math.min(cols - 1, (lab[0] - r.xMin()) / CELL));
            int lj = Math.max(0, Math.min(rows - 1, (lab[1] - zb) / CELL));
            Room room = cellRoom(g, cols, rows, g[li][lj], used, RoomType.LAB, r, 9, true, 2);
            room.lab = lab;
        }
        if (last) cellRoom(g, cols, rows, exit, used, RoomType.CORE, r, s.ceilingHeight() - 1, true, 2);
        int halls = cols >= 9 ? 2 : 1;
        List<Cell> trunkMid = new ArrayList<>(trunk.subList(Math.min(2, trunk.size()), Math.max(Math.min(2, trunk.size()), trunk.size() - 2)));
        Collections.shuffle(trunkMid, rng);
        trunkMid.sort((a, b) -> Integer.compare(b.links.size(), a.links.size()));
        for (Cell c : trunkMid) {
            if (halls == 0) break;
            if (used.contains(c) || near(c, used)) continue;
            cellRoom(g, cols, rows, c, used, RoomType.HALL, r, 11, true, 2);
            halls--;
        }
        List<Cell> all = sorted(active);
        Collections.shuffle(all, rng);
        RoomType[] deadEnd = {RoomType.STASH, RoomType.PUMP, RoomType.COLLAPSE, RoomType.BASIN};
        int de = rng.nextInt(deadEnd.length);
        for (Cell c : all) {
            if (used.contains(c) || c == start || (c.i == cols - 1 && c.j == exitRow && !last)) continue;
            if (c.links.size() == 1) {
                RoomType t = deadEnd[de++ % deadEnd.length];
                cellRoom(g, cols, rows, c, used, t, r, t == RoomType.STASH ? 6 : t == RoomType.BASIN ? 7 : 8, t == RoomType.BASIN, 1);
            } else if (c.links.size() >= 3 && rng.nextDouble() < 0.45) {
                cellRoom(g, cols, rows, c, used, RoomType.JUNCTION, r, trunkCells.contains(c) ? 8 : 7, true, 1);
            } else if (rng.nextDouble() < 0.12) {
                RoomType t = deadEnd[de++ % deadEnd.length];
                cellRoom(g, cols, rows, c, used, t, r, 8, t == RoomType.BASIN, 1);
            }
        }
        // Way-finding signs at junctions that aren't rooms.
        for (Cell c : all) {
            if (c.room != null || c.links.size() < 3) continue;
            wayfinder(c, trunkCells.contains(c) ? trunk : null, last);
        }
        return exitRow;
    }

    private static List<Cell> sorted(Set<Cell> cells) {
        List<Cell> out = new ArrayList<>(cells);
        out.sort((p1, p2) -> p1.i != p2.i ? Integer.compare(p1.i, p2.i) : Integer.compare(p1.j, p2.j));
        return out;
    }

    private boolean near(Cell c, Set<Cell> used) {
        for (Cell u : used) if (Math.abs(u.i - c.i) <= 1 && Math.abs(u.j - c.j) <= 1) return true;
        return false;
    }

    private static String edgeKey(Cell a, Cell b) {
        return a.i < b.i || (a.i == b.i && a.j < b.j) ? a.i + "," + a.j + "-" + b.i + "," + b.j : b.i + "," + b.j + "-" + a.i + "," + a.j;
    }

    private void link(Cell a, Cell b, byte c, RingSpec r) {
        int half = c == MAIN ? 3 : c == SIDE ? 2 : 1;
        int hh = c == MAIN ? 6 : c == SIDE ? 5 : 3 + (rng.nextInt(3) == 0 ? 1 : 0);
        int ch = c == MAIN ? 1 : c == SIDE && rng.nextInt(10) < 3 ? 0 : -1;
        if (a.j == b.j) { // east-west neighbours
            Cell w = a.i < b.i ? a : b, e = a.i < b.i ? b : a;
            int mx = Math.max(w.cx + 1, Math.min(e.cx - 1, r.xMin() + e.i * CELL + rng.nextInt(5) - 2));
            if (w.cz == e.cz) tunnel(w.cx, w.cz, e.cx, e.cz, c, half, hh, ch);
            else {
                tunnel(w.cx, w.cz, mx, w.cz, c, half, hh, ch);
                tunnel(mx, w.cz, mx, e.cz, c, half, hh, ch);
                tunnel(mx, e.cz, e.cx, e.cz, c, half, hh, ch);
            }
        } else {
            Cell n = a.j < b.j ? a : b, so = a.j < b.j ? b : a;
            int mz = Math.max(n.cz + 1, Math.min(so.cz - 1, zBase() + so.j * CELL + rng.nextInt(5) - 2));
            if (n.cx == so.cx) tunnel(n.cx, n.cz, so.cx, so.cz, c, half, hh, ch);
            else {
                tunnel(n.cx, n.cz, n.cx, mz, c, half, hh, ch);
                tunnel(n.cx, mz, so.cx, mz, c, half, hh, ch);
                tunnel(so.cx, mz, so.cx, so.cz, c, half, hh, ch);
            }
        }
    }

    /** Turns a cell (and up to a 2x2 block of free neighbours) into a room. */
    private Room cellRoom(Cell[][] g, int cols, int rows, Cell c, Set<Cell> used, RoomType t, RingSpec r, int hh,
                          boolean keepChannels, int maxSpan) {
        List<Cell> block = List.of(c);
        if (maxSpan >= 2) {
            int[][] offs = {{0, 0}, {-1, 0}, {0, -1}, {-1, -1}};
            List<int[]> order = new ArrayList<>(Arrays.asList(offs));
            Collections.shuffle(order, rng);
            outer:
            for (int[] o : order) {
                int i0 = c.i + o[0], j0 = c.j + o[1];
                if (i0 < 0 || j0 < 0 || i0 + 1 >= cols || j0 + 1 >= rows) continue;
                List<Cell> b = List.of(g[i0][j0], g[i0 + 1][j0], g[i0][j0 + 1], g[i0 + 1][j0 + 1]);
                for (Cell x : b) if (used.contains(x) || x.links.isEmpty() && x != c) continue outer;
                block = b;
                break;
            }
        }
        int i0 = Integer.MAX_VALUE, j0 = Integer.MAX_VALUE, i1 = -1, j1 = -1;
        for (Cell x : block) { i0 = Math.min(i0, x.i); j0 = Math.min(j0, x.j); i1 = Math.max(i1, x.i); j1 = Math.max(j1, x.j); }
        int zb = zBase();
        int x0 = r.xMin() + i0 * CELL + 1, x1 = r.xMin() + i1 * CELL + CELL - 2;
        int z0 = zb + j0 * CELL + 1, z1 = zb + j1 * CELL + CELL - 2;
        if (block.size() == 1 && t != RoomType.LAB && t != RoomType.CORE) { // smaller, irregular single rooms
            int shrinkX = rng.nextInt(2), shrinkZ = rng.nextInt(2);
            x0 += shrinkX; x1 -= rng.nextInt(2); z0 += shrinkZ; z1 -= rng.nextInt(2);
        }
        Room room = addRoom(t, r.number(), x0, z0, x1, z1, hh, keepChannels);
        for (Cell x : block) {
            used.add(x);
            x.room = room;
            if (!room.laneX.contains(x.cx)) room.laneX.add(x.cx);
            if (!room.laneZ.contains(x.cz)) room.laneZ.add(x.cz);
        }
        return room;
    }

    private static final String[][] ARROWS = {};

    /** A hanging sign at a junction pointing back to the checkpoint (and deeper, on the main sewer). */
    private void wayfinder(Cell c, List<Cell> trunk, boolean last) {
        if (c.parent == null) return;
        int[] back = {Integer.signum(c.parent.i - c.i), Integer.signum(c.parent.j - c.j)};
        int[] fwd = null;
        if (trunk != null) {
            int k = trunk.indexOf(c);
            if (k >= 0 && k + 1 < trunk.size()) {
                Cell n = trunk.get(k + 1);
                fwd = new int[]{Integer.signum(n.i - c.i), Integer.signum(n.j - c.j)};
            }
        }
        int y = f + h(c.cx, c.cz);
        if (h(c.cx, c.cz) < 4 || !open(c.cx, c.cz)) return;
        // Front faces "back": read by someone who came from the checkpoint side.
        int rot = rotation(back);
        List<String> front = new ArrayList<>(), rear = new ArrayList<>();
        int[] vFront = {-back[0], -back[1]}, vRear = back;
        front.add("<#e0b354>CHECKPOINT");
        front.add("<white>" + arrow(back, vFront));
        rear.add("<#e0b354>CHECKPOINT");
        rear.add("<white>" + arrow(back, vRear));
        if (fwd != null) {
            String deeper = last ? "<#ff6040>THE CORE" : "<#ff6040>DEEPER";
            front.add(deeper);
            front.add("<white>" + arrow(fwd, vFront));
            rear.add(deeper);
            rear.add("<white>" + arrow(fwd, vRear));
        }
        signs.add(new Sign(c.cx, y, c.cz, "minecraft:dark_oak_hanging_sign[rotation=" + rot + ",attached=false]", front, rear));
        reserved.add(key(c.cx, y, c.cz));
    }

    /** Sign rotation whose front faces direction d (x,z). */
    private static int rotation(int[] d) {
        if (d[1] > 0) return 0;   // south
        if (d[0] < 0) return 4;   // west
        if (d[1] < 0) return 8;   // north
        return 12;                // east
    }

    /** Arrow for target direction t as seen by a viewer looking along v. */
    private static String arrow(int[] t, int[] v) {
        if (t[0] == v[0] && t[1] == v[1]) return "▲ ahead";
        if (t[0] == -v[0] && t[1] == -v[1]) return "▼ behind you";
        int rx = -v[1], rz = v[0];
        return t[0] == rx && t[1] == rz ? "right ▶" : "◀ left";
    }

    // ------------------------------------------------------------------ build

    void build() {
        int[] gateRow = new int[1];
        int entryZ = 0;
        int zb = zBase();
        int row = Math.max(0, Math.min(rows() - 1, (entryZ - zb) / CELL));
        for (int ri = 0; ri < s.rings().size(); ri++) {
            RingSpec r = s.rings().get(ri);
            boolean last = ri == s.rings().size() - 1;
            int z = ri == 0 ? entryZ : zb + row * CELL + CELL / 2;
            int exitRow = buildRing(r, row, last, z);
            if (!last) {
                RingSpec n = s.rings().get(ri + 1);
                int gz = zb + exitRow * CELL + CELL / 2;
                int wx = r.xMin() + ((r.xMax() - r.xMin()) / CELL - 1) * CELL + CELL / 2;
                tunnel(wx, gz, n.xMin() + CELL / 2, gz, MAIN, 3, 6, 1);
                gates.add(new Gate(r.xMax(), gz, r.number(), n.number()));
            }
            row = exitRow;
        }
        gateRow[0] = row;
        buildCheckpointShell();
        List<int[]> niches = niches();
        narrowGates();
        render();
        paintWalls();
        tunnelDetails();
        nicheDecor(niches);
        for (Room r : rooms) decorate(r);
        gateDecor();
        veins();
    }

    private void buildCheckpointShell() {
        int xa = s.cpXMin() + 1, xb = s.cpXMax() - 2;
        Room r = addRoom(RoomType.CHECKPOINT, 0, xa, -6, xb, 6, 7, false);
        r.laneZ.add(0);
        // Door corridor out to the first ring.
        RingSpec first = s.rings().getFirst();
        tunnel(xb, 0, first.xMin() + 2, 0, DOOR, 2, 4, -1);
        gates.add(new Gate(s.cpXMax(), 0, 0, 1));
    }

    /** Small alcoves knocked into tunnel walls: irregular edges and somewhere to duck out of a firefight. */
    private List<int[]> niches() {
        List<int[]> out = new ArrayList<>();
        for (int x = X0 + 2; x < X1 - 1; x++) for (int z = Z0 + 2; z < Z1 - 1; z++) {
            int ring = ringOfX(x);
            RingSpec r = spec(ring);
            if (ring == 0 || r == null || x < r.xMin() + 2 || x > r.xMax() - 3 || open(x, z)) continue;
            if (rnd(x, 20, z, 30) > 0.05) continue;
            int[] src = null;
            int openN = 0;
            for (int[] d : N4) if (open(x + d[0], z + d[1])) { openN++; src = d; }
            if (openN != 1) continue;
            int si = ci(x + src[0], z + src[1]);
            if (cls[si] != MAIN && cls[si] != SIDE) continue;
            boolean clear = true;
            for (int dx = -1; dx <= 1 && clear; dx++) for (int dz = -1; dz <= 1; dz++) {
                if (dx == src[0] && dz == src[1]) continue;
                if ((dx == 0 && dz == 0)) continue;
                if (open(x + dx, z + dz) && !(Math.abs(dx - src[0]) + Math.abs(dz - src[1]) == 1)) { clear = false; break; }
            }
            if (!clear) continue;
            int i = ci(x, z);
            kind[i] = WALK; height[i] = 3; cls[i] = NICHE; axis[i] = 2; off[i] = 0;
            out.add(new int[]{x, z, -src[0], -src[1]});
        }
        return out;
    }

    private void nicheDecor(List<int[]> niches) {
        for (int[] n : niches) {
            int x = n[0], z = n[1];
            if (!open(x, z)) continue;
            Pal p = pal(ringOfX(x));
            double r = rnd(x, 21, z, 31);
            set(x, f + 4, z, p.bulb());
            if (r < 0.35) set(x, f + 1, z, "minecraft:barrel[facing=up]");
            else if (r < 0.55) { set(x, f + 1, z, "minecraft:water_cauldron[level=2]"); }
            else if (r < 0.7) set(x, f + 1, z, "minecraft:candle[candles=3,lit=true]");
            set(x + n[2], f + 2, z + n[3], p.grate());
        }
    }

    /** Rings only meet at narrow blast doors (2 blocks either side of the boundary). */
    private void narrowGates() {
        for (Gate g : gates) {
            for (int x = g.x() - 1; x <= g.x(); x++) for (int z = g.z() - 4; z <= g.z() + 4; z++) {
                if (!inGrid(x, z)) continue;
                int i = ci(x, z);
                if (Math.abs(z - g.z()) > (g.fromRing() == 0 ? 1 : 2)) { kind[i] = ROCK; height[i] = 0; continue; }
                if (kind[i] == ROCK) continue;
                height[i] = (byte) Math.min(height[i], 4);
                if (kind[i] == CHANNEL) kind[i] = GRATE;
                roomAt[i] = 0;
            }
        }
    }

    private void render() {
        for (int x = X0; x <= X1; x++) for (int z = Z0; z <= Z1; z++) {
            int ring = ringOfX(x);
            Pal p = pal(ring);
            for (int y = Y0; y <= Y1; y++) set(x, y, z, y == Y1 ? "minecraft:deepslate" : p.rock());
            int i = ci(x, z);
            if (kind[i] == ROCK) continue;
            int hh = height[i];
            Room room = room(x, z);
            String floor = pick(p.floor(), rnd(x, 0, z, 1));
            if (cls[i] == DUCT) floor = rnd(x, 0, z, 2) < 0.5 ? p.ductFloor() : p.duct();
            if (room != null && room.type == RoomType.CHECKPOINT) floor = (x + z) % 2 == 0 ? "minecraft:polished_andesite" : "minecraft:smooth_stone";
            if (cls[i] == DOOR) floor = "minecraft:polished_blackstone";
            switch (kind[i]) {
                case CHANNEL -> { set(x, f, z, "minecraft:water"); set(x, f - 1, z, p.bed()); }
                case GRATE -> { set(x, f, z, p.grate() + "[waterlogged=true]"); set(x, f - 1, z, "minecraft:water"); set(x, f - 2, z, p.bed()); }
                case POOL -> { set(x, f, z, "minecraft:water"); set(x, f - 1, z, "minecraft:water"); set(x, f - 2, z, poolBed(p)); }
                default -> set(x, f, z, floor);
            }
            for (int y = f + 1; y <= f + hh; y++) set(x, y, z, "minecraft:air");
            String ceil = cls[i] == DUCT ? p.duct() : pick(p.ceiling(), rnd(x, 1, z, 3));
            set(x, f + hh + 1, z, ceil);
        }
    }

    private static final int[][] N4 = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private void paintWalls() {
        for (int x = X0 + 1; x < X1; x++) for (int z = Z0 + 1; z < Z1; z++) {
            int i = ci(x, z);
            if (kind[i] == ROCK) continue;
            int hh = height[i];
            Pal p = pal(ringOfX(x));
            byte c = cls[i];
            for (int[] d : N4) {
                int nx = x + d[0], nz = z + d[1];
                if (!inGrid(nx, nz)) continue;
                int ni = ci(nx, nz);
                if (kind[ni] == ROCK) {
                    for (int dy = 0; dy <= hh; dy++) {
                        int y = f + dy;
                        set(nx, y, nz, dy == 0 ? p.base() : wallMat(p, nx, y, nz, dy, hh, c));
                    }
                } else if (height[ni] < hh) {
                    for (int dy = height[ni] + 1; dy <= hh; dy++) {
                        int y = f + dy;
                        String cur = get(nx, y, nz);
                        if (cur != null && !cur.endsWith(":air"))
                            set(nx, y, nz, c == DUCT ? p.duct() : pick(p.ceiling(), rnd(nx, y, nz, 4)));
                    }
                }
            }
        }
    }

    private String wallMat(Pal p, int x, int y, int z, int dy, int hh, byte c) {
        if (c == DUCT) return dy == 1 ? p.ductFloor() : rnd(x, y, z, 5) < 0.3 ? p.ductAlt() : p.duct();
        if (c == DOOR || pal(ringOfX(x)) == CHECKPOINT) {
            if (dy == 1) return p.base();
            return dy == 3 ? p.band() : pick(p.wall(), rnd(x, y, z, 6));
        }
        if (dy == 1) return p.base();
        if (dy == hh && hh >= 4) return p.trim();
        if (dy == 3 && c == MAIN && rnd(x >> 3, 0, z >> 3, 7) < 0.7) return p.band();
        if (rnd(x >> 2, y >> 1, z >> 2, 8) < 0.16 && rnd(x, y, z, 9) < 0.75) return pick(p.patch(), rnd(x, y, z, 10));
        return pick(p.wall(), rnd(x, y, z, 11));
    }

    private boolean free(int x, int y, int z) { return air(x, y, z) && !reserved.contains(key(x, y, z)); }

    private void tunnelDetails() {
        for (int x = X0 + 1; x < X1; x++) for (int z = Z0 + 1; z < Z1; z++) {
            int i = ci(x, z);
            if (kind[i] == ROCK || roomAt[i] != 0) continue;
            byte c = cls[i];
            if (c != MAIN && c != SIDE && c != DUCT) continue;
            int ring = ringOfX(x);
            if (ring == 0) continue;
            Pal p = pal(ring);
            int hh = height[i], o = off[i], half = c == MAIN ? 3 : c == SIDE ? 2 : 1;
            boolean ax = axis[i] == 0;
            int along = ax ? x : z;
            String facing = ax ? "east" : "south";
            String chainAxis = ax ? "x" : "z";
            // Ceiling lights and hanging lanterns down the middle.
            if (o == 0) {
                if (c == DUCT) {
                    if (Math.floorMod(along, 6) == 0) set(x, f + hh + 1, z, p.bulb());
                } else if (Math.floorMod(along, 8) == 0) set(x, f + hh + 1, z, light(ring));
                else if (Math.floorMod(along, 8) == 4 && hh >= 5 && free(x, f + hh, z) && free(x, f + hh - 1, z)) {
                    set(x, f + hh, z, "minecraft:iron_chain[axis=y]");
                    set(x, f + hh - 1, z, p.lantern());
                }
            }
            // Pipes and cables along the upper corners.
            if (Math.abs(o) == half && half >= 2 && hh >= 3 && free(x, f + hh, z)) {
                if (o > 0) set(x, f + hh, z, "minecraft:waxed_weathered_lightning_rod[facing=" + facing + "]");
                else if (c == MAIN) set(x, f + hh, z, "minecraft:iron_chain[axis=" + chainAxis + "]");
            }
            // Vertical pipe runs with a glowing valve bulb on top.
            if (Math.abs(o) == half && half >= 2 && Math.floorMod(along, 12) == 6 && rnd(x, 2, z, 12) < 0.55 && kind[i] == WALK) {
                for (int y = f + 1; y < f + hh; y++) if (free(x, y, z)) set(x, y, z, "minecraft:waxed_weathered_lightning_rod[facing=up]");
                set(x, f + hh, z, p.bulb());
            }
            // Curbs beside the sludge channel, drains, junk.
            if (kind[i] == WALK && c == MAIN && Math.abs(o) == 2) set(x, f, z, p.curb());
            if (kind[i] == WALK && rnd(x, 3, z, 13) < 0.035) set(x, f, z, p.grate());
            if (kind[i] == WALK && Math.abs(o) == half && p.debris().length > 0 && rnd(x, 4, z, 14) < 0.06 && free(x, f + 1, z)
                    && !get(x, f + 1, z).contains("lightning_rod"))
                set(x, f + 1, z, pick(p.debris(), rnd(x, 5, z, 15)));
            // Dripstone and roots in the deeper rings.
            if (ring >= 2 && o != 0 && hh >= 4 && rnd(x, 6, z, 16) < 0.025 && free(x, f + hh, z)) {
                set(x, f + hh + 1, z, "minecraft:dripstone_block");
                set(x, f + hh, z, "minecraft:pointed_dripstone[vertical_direction=down,thickness=tip]");
            }
            // Culverts where a channel runs into a wall: a grate in the wall and an outflow pipe.
            if (kind[i] == CHANNEL) {
                for (int[] d : N4) {
                    if ((d[0] != 0) != ax) continue;
                    int nx = x + d[0], nz = z + d[1];
                    if (open(nx, nz)) continue;
                    set(nx, f + 1, nz, p.grate());
                    if (o == 0 && free(x, f + 2, z)) {
                        String dir = d[0] > 0 ? "west" : d[0] < 0 ? "east" : d[1] > 0 ? "north" : "south";
                        set(x, f + 2, z, "minecraft:waxed_weathered_lightning_rod[facing=" + dir + "]");
                    }
                }
            }
            // Wall vents in ducts.
            if (c == DUCT && Math.abs(o) == 1 && Math.floorMod(along, 7) == 3) {
                int[] side = ax ? new int[]{0, Integer.signum(o)} : new int[]{Integer.signum(o), 0};
                int nx = x + side[0], nz = z + side[1];
                if (!open(nx, nz)) set(nx, f + 2, nz, p.grate());
            }
        }
    }

    // ------------------------------------------------------------------ rooms

    private void decorate(Room r) {
        switch (r.type) {
            case CHECKPOINT -> checkpointDecor(r);
            case LAB -> labDecor(r);
            case HALL -> hallDecor(r);
            case CORE -> coreDecor(r);
            case STASH -> stashDecor(r);
            case PUMP -> pumpDecor(r);
            case COLLAPSE -> collapseDecor(r);
            case BASIN -> basinDecor(r);
            case JUNCTION -> junctionDecor(r);
        }
        roomLights(r);
        sconces(r);
    }

    private boolean decorSpot(Room r, int x, int z, int minEdge) {
        if (!r.in(x, z) || r.edge(x, z) < minEdge || r.lane(x, z)) return false;
        int i = ci(x, z);
        return kind[i] == WALK && roomAt[i] != 0 && rooms.get(roomAt[i] - 1) == r && (r.lab == null
                || Math.abs(x - r.lab[0]) > 3 || Math.abs(z - r.lab[1]) > 3);
    }

    private void roomLights(Room r) {
        if (r.type == RoomType.CHECKPOINT) return;
        String l = light(r.ring);
        Pal p = pal(r.ring);
        for (int x = r.x0 + 2; x <= r.x1 - 2; x++) for (int z = r.z0 + 2; z <= r.z1 - 2; z++) {
            if (room(x, z) != r) continue;
            int hh = h(x, z);
            if ((x - r.x0) % 5 == 2 && (z - r.z0) % 5 == 2) set(x, f + hh + 1, z, l);
            else if ((x - r.x0) % 5 == 0 && (z - r.z0) % 5 == 0 && hh >= 6 && rnd(x, 7, z, 17) < 0.6) {
                int len = Math.max(1, hh - 5);
                boolean ok = true;
                for (int k = 0; k <= len; k++) ok &= free(x, f + hh - k, z);
                if (!ok) continue;
                for (int k = 0; k < len; k++) set(x, f + hh - k, z, "minecraft:iron_chain[axis=y]");
                set(x, f + hh - len, z, p.lantern());
            }
        }
    }

    /** Wall lights at chest height around a room so fights aren't in the dark. */
    private void sconces(Room r) {
        Pal p = pal(r.ring);
        for (int x = r.x0; x <= r.x1; x++) for (int z = r.z0; z <= r.z1; z++) {
            if (room(x, z) != r || r.edge(x, z) != 0 || Math.floorMod(x + z, 6) != 0) continue;
            for (int[] d : N4) {
                int nx = x + d[0], nz = z + d[1];
                if (open(nx, nz)) continue;
                String cur = get(nx, f + 3, nz);
                if (cur == null || cur.contains("ore") || cur.contains("gilded")) continue;
                set(nx, f + 3, nz, r.type == RoomType.CHECKPOINT ? "minecraft:sea_lantern" : p.bulb());
                break;
            }
        }
    }

    private void pillar(int x, int z, int w, Pal p, int ring) {
        for (int dx = 0; dx < w; dx++) for (int dz = 0; dz < w; dz++) {
            int px = x + dx, pz = z + dz, hh = h(px, pz);
            for (int y = f + 1; y <= f + hh; y++) {
                int dy = y - f;
                set(px, y, pz, dy == 1 || dy == hh ? p.pillarTrim() : dy % 4 == 0 ? light(ring) : p.pillar());
            }
        }
    }

    private void crate(int x, int z, Pal p, Random r) {
        int hgt = 1 + r.nextInt(2);
        for (int y = f + 1; y <= f + hgt; y++) {
            set(x, y, z, r.nextInt(3) == 0 ? "minecraft:barrel[facing=up]" : r.nextBoolean() ? "minecraft:spruce_planks" : "minecraft:stripped_dark_oak_wood");
        }
        if (r.nextInt(3) == 0) set(x, f + hgt + 1, z, "minecraft:candle[candles=" + (1 + r.nextInt(3)) + ",lit=true]");
    }

    /** Scatters cover (crates, barricades, machinery) in a room's free corners. */
    private void cover(Room r, int count, Pal p) {
        Random rr = new Random(seed ^ (r.x0 * 31L + r.z0));
        for (int k = 0, tries = 0; k < count && tries < count * 12; tries++) {
            int x = r.x0 + 2 + rr.nextInt(Math.max(1, r.x1 - r.x0 - 3)), z = r.z0 + 2 + rr.nextInt(Math.max(1, r.z1 - r.z0 - 3));
            if (!decorSpot(r, x, z, 2) || !free(x, f + 1, z)) continue;
            switch (rr.nextInt(4)) {
                case 0 -> crate(x, z, p, rr);
                case 1 -> {
                    boolean alongX = rr.nextBoolean();
                    for (int t = 0; t < 3; t++) {
                        int bx = alongX ? x + t : x, bz = alongX ? z : z + t;
                        if (decorSpot(r, bx, bz, 2) && free(bx, f + 1, bz)) {
                            set(bx, f + 1, bz, p.pillarTrim());
                            if (t == 1) set(bx, f + 2, bz, p.slab().replace("type=top", "type=bottom"));
                        }
                    }
                }
                case 2 -> {
                    set(x, f + 1, z, "minecraft:waxed_weathered_copper");
                    if (decorSpot(r, x + 1, z, 2)) set(x + 1, f + 1, z, "minecraft:waxed_weathered_cut_copper_stairs[facing=west]");
                    set(x, f + 2, z, "minecraft:waxed_weathered_lightning_rod[facing=up]");
                }
                default -> {
                    set(x, f + 1, z, "minecraft:water_cauldron[level=3]");
                    if (decorSpot(r, x, z + 1, 2)) set(x, f + 1, z + 1, "minecraft:barrel[facing=up]");
                }
            }
            k++;
        }
    }

    private int coverCount(Room r, int base) {
        RingSpec rs = spec(r.ring);
        return rs == null ? base : Math.max(1, base * Math.max(1, rs.cover()) / 20);
    }

    private void checkpointDecor(Room r) {
        int xa = s.cpXMin();
        Pal p = CHECKPOINT;
        // Guard booth along the north side with the gate terminal.
        for (int x = xa + 1; x <= xa + 3; x++) for (int z = 2; z <= 4; z++) set(x, f, z, "minecraft:polished_blackstone");
        set(xa + 2, f + 1, 3, "minecraft:lodestone");
        set(xa + 2, f + 2, 4, "minecraft:sea_lantern");
        for (int x = xa + 1; x <= xa + 4; x++) {
            set(x, f + 1, 5, "minecraft:polished_blackstone");
            set(x, f + 2, 5, "minecraft:gray_stained_glass_pane[east=true,west=true]");
        }
        set(xa + 4, f + 1, 4, "minecraft:polished_blackstone_slab[type=top]");
        // Lockers along the south wall and benches.
        for (int x = xa + 2; x <= r.x1 - 3; x++) {
            if (x % 3 == 0) set(x, f + 1, -6, "minecraft:polished_andesite_slab[type=bottom]");
            else set(x, f + 1, -6, "minecraft:barrel[facing=north]");
            if (x % 3 != 0) set(x, f + 2, -6, "minecraft:iron_trapdoor[facing=north,half=top,open=true]");
        }
        // Scanner arch at the gate.
        int gx = r.x1;
        for (int z = -2; z <= 2; z++) set(gx, f, z, (z & 1) == 0 ? "minecraft:yellow_terracotta" : "minecraft:black_concrete");
        for (int z = -3; z <= 3; z++) set(gx - 2, f, z, "minecraft:yellow_terracotta");
        for (int y = f + 1; y <= f + 4; y++) {
            set(gx, y, -2, "minecraft:iron_block");
            set(gx, y, 2, "minecraft:iron_block");
        }
        set(gx, f + 2, -2, "minecraft:observer[facing=south]");
        set(gx, f + 2, 2, "minecraft:observer[facing=north]");
        for (int z = -2; z <= 2; z++) set(gx, f + 5, z, z == 0 ? "minecraft:redstone_block" : "minecraft:iron_block");
        // Ceiling lights.
        for (int x = r.x0 + 2; x <= r.x1 - 2; x += 4) for (int z = -4; z <= 4; z += 4) set(x, f + h(x, z) + 1, z, "minecraft:sea_lantern");
        reserved.add(key(xa + 2, f + 1, 3));
        signs.add(new Sign(xa + 2, f + 2, 2, "minecraft:dark_oak_wall_sign[facing=south]",
                List.of("<#e0b354>GATE TERMINAL", "<gray>right-click to", "<gray>leave the", "<gray>Undercroft"), null));
        signs.add(new Sign(gx - 1, f + 4, -1, "minecraft:dark_oak_wall_sign[facing=west]",
                List.of("<red>PAST THIS GATE", "<red>PvP IS ON", "<gray>you drop what", "<gray>you carry"), null));
        signs.add(new Sign(gx - 1, f + 4, 1, "minecraft:dark_oak_wall_sign[facing=west]",
                List.of("<#e0b354>" + s.cpName(), "<gray>contraband is", "<gray>scanned on the", "<gray>way out"), null));
    }

    private void labDecor(Room r) {
        Pal p = pal(r.ring);
        int lx = r.lab[0], lz = r.lab[1];
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            int x = lx + dx, z = lz + dz;
            int i = ci(x, z);
            if (kind[i] == ROCK) { kind[i] = WALK; height[i] = 4; for (int y = f + 1; y <= f + 4; y++) set(x, y, z, "minecraft:air"); }
            boolean ring = Math.abs(dx) == 3 || Math.abs(dz) == 3;
            boolean pad = Math.abs(dx) == 2 || Math.abs(dz) == 2;
            set(x, f, z, ring ? ((x + z) % 2 == 0 ? "minecraft:yellow_terracotta" : "minecraft:black_concrete")
                    : pad ? "minecraft:yellow_terracotta" : "minecraft:polished_blackstone");
            set(x, f - 1, z, "minecraft:polished_blackstone");
            if (kind[i] != WALK) kind[i] = WALK;
            for (int y = f + 1; y <= f + 3; y++) if (!air(x, y, z) && room(x, z) == r) set(x, y, z, "minecraft:air");
        }
        set(lx, f + 1, lz, "minecraft:brewing_stand");
        set(lx + 1, f + 1, lz, "minecraft:cauldron");
        set(lx - 1, f + 1, lz, "minecraft:smoker[facing=south]");
        for (int y = f + 1; y <= f + 3; y++) reserved.add(key(lx, y, lz));
        for (int dx : new int[]{-2, 2}) for (int dz : new int[]{-2, 2}) {
            set(lx + dx, f + 1, lz + dz, "minecraft:polished_blackstone_wall");
            set(lx + dx, f + 2, lz + dz, "minecraft:shroomlight");
        }
        // Chemical tanks and benches around the edges.
        Random rr = new Random(seed ^ lx * 7L ^ lz);
        for (int k = 0, tries = 0; k < 6 && tries < 80; tries++) {
            int x = r.x0 + 1 + rr.nextInt(r.x1 - r.x0 - 1), z = r.z0 + 1 + rr.nextInt(r.z1 - r.z0 - 1);
            if (!decorSpot(r, x, z, 1) || r.edge(x, z) > 2 || !free(x, f + 1, z)) continue;
            if (rr.nextBoolean()) {
                set(x, f + 1, z, "minecraft:waxed_copper_block");
                set(x, f + 2, z, "minecraft:lime_stained_glass");
                set(x, f + 3, z, "minecraft:lime_stained_glass");
                set(x, f + 4, z, "minecraft:waxed_cut_copper_slab[type=bottom]");
            } else {
                set(x, f + 1, z, "minecraft:polished_blackstone_slab[type=top]");
                set(x, f + 2, z, rr.nextBoolean() ? "minecraft:candle[candles=4,lit=true]" : "minecraft:flower_pot");
            }
            k++;
        }
        cover(r, coverCount(r, 6), p);
    }

    private void hallDecor(Room r) {
        Pal p = pal(r.ring);
        int cx = r.cx(), cz = r.cz();
        // Central drain pool where the channels meet, with grate walkways across.
        for (int x = cx - 2; x <= cx + 2; x++) for (int z = cz - 2; z <= cz + 2; z++) {
            if (!r.in(x, z)) continue;
            int i = ci(x, z);
            boolean bridge = x == cx || z == cz;
            kind[i] = bridge ? GRATE : POOL;
            if (bridge) { set(x, f, z, p.grate() + "[waterlogged=true]"); set(x, f - 1, z, "minecraft:water"); }
            else { set(x, f, z, "minecraft:water"); set(x, f - 1, z, "minecraft:water"); }
            set(x, f - 2, z, poolBed(p));
            if (r.ring >= 2 && !bridge && rnd(x, 8, z, 18) < 0.35) set(x, f - 1, z, "minecraft:sea_pickle[pickles=3,waterlogged=true]");
        }
        for (int x = cx - 3; x <= cx + 3; x++) for (int z = cz - 3; z <= cz + 3; z++) {
            if ((Math.abs(x - cx) == 3 || Math.abs(z - cz) == 3) && r.in(x, z) && kind[ci(x, z)] == WALK) set(x, f, z, p.curb());
        }
        // Buttresses in the middle of each wall, pipe bundles in the corners.
        int[][] walls = {{r.x0, cz - 1}, {r.x1 - 1, cz - 1}, {cx - 1, r.z0}, {cx - 1, r.z1 - 1}};
        for (int[] w : walls) if (!r.lane(w[0], w[1]) && !r.lane(w[0] + 1, w[1] + 1)) pillar(w[0], w[1], 2, p, r.ring);
        for (int[] c : new int[][]{{r.x0, r.z0}, {r.x1, r.z0}, {r.x0, r.z1}, {r.x1, r.z1}}) {
            for (int y = f + 1; y <= f + h(c[0], c[1]); y++) set(c[0], y, c[1], "minecraft:waxed_weathered_lightning_rod[facing=up]");
        }
        // Catwalk around the walls (top slabs), reached by ladders, with chain railings.
        if (r.h >= 10) {
            int cy = f + 5;
            for (int x = r.x0; x <= r.x1; x++) for (int z = r.z0; z <= r.z1; z++) {
                if (room(x, z) != r) continue;
                int e = r.edge(x, z);
                if (e <= 1 && air(x, cy, z) && air(x, cy + 1, z) && air(x, cy + 2, z)) set(x, cy, z, p.slab());
                else if (e == 2 && air(x, cy + 1, z) && h(x, z) >= 8) {
                    boolean alongZ = Math.min(x - r.x0, r.x1 - x) == 2;
                    set(x, cy + 1, z, "minecraft:iron_chain[axis=" + (alongZ ? "z" : "x") + "]");
                }
            }
            // Ladders up from the floor (on non-lane wall spots).
            int placed = 0;
            for (int z = r.z0 + 2; z <= r.z1 - 2 && placed < 2; z++) {
                if (r.lane(r.x0, z)) continue;
                for (int y = f + 1; y <= cy; y++) set(r.x0, y, z, "minecraft:ladder[facing=east]");
                placed++;
                z += 3;
            }
            placed = 0;
            for (int z = r.z1 - 2; z >= r.z0 + 2 && placed < 2; z--) {
                if (r.lane(r.x1, z)) continue;
                for (int y = f + 1; y <= cy; y++) set(r.x1, y, z, "minecraft:ladder[facing=west]");
                placed++;
                z -= 3;
            }
        }
        cover(r, coverCount(r, 8), p);
    }

    private void coreDecor(Room r) {
        Pal p = pal(r.ring);
        int cx = r.cx(), cz = r.cz();
        // A deep sludge pool around a raised island, reached by grate bridges.
        for (int x = r.x0 + 3; x <= r.x1 - 3; x++) for (int z = r.z0 + 3; z <= r.z1 - 3; z++) {
            if (r.lane(x, z)) continue;
            int i = ci(x, z);
            int dx = Math.abs(x - cx), dz = Math.abs(z - cz);
            if (dx <= 2 && dz <= 2) continue;
            kind[i] = POOL;
            set(x, f, z, "minecraft:water");
            set(x, f - 1, z, "minecraft:water");
            set(x, f - 2, z, rnd(x, 13, z, 23) < 0.3 ? "minecraft:sea_pickle[pickles=4,waterlogged=true]" : "minecraft:soul_soil");
            if (get(x, f - 2, z).contains("sea_pickle")) set(x, f - 3, z, "minecraft:soul_soil");
        }
        for (int x = cx - 2; x <= cx + 2; x++) for (int z = cz - 2; z <= cz + 2; z++) {
            set(x, f, z, "minecraft:polished_blackstone");
            boolean rim = Math.abs(x - cx) == 2 || Math.abs(z - cz) == 2;
            set(x, f + 1, z, rim ? "minecraft:polished_blackstone_slab[type=bottom]" : "minecraft:polished_blackstone");
        }
        // The reactor: a glowing core behind grates with an antenna stack.
        set(cx, f + 2, cz, "minecraft:shroomlight");
        set(cx, f + 3, cz, "minecraft:waxed_oxidized_copper_grate");
        for (int[] d : N4) set(cx + d[0], f + 2, cz + d[1], "minecraft:waxed_oxidized_copper_grate");
        for (int y = f + 4; y <= f + h(cx, cz) - 1; y++) set(cx, y, cz, "minecraft:waxed_weathered_lightning_rod[facing=up]");
        set(cx, f + h(cx, cz), cz, "minecraft:waxed_exposed_copper_bulb[lit=true]");
        // Huge reactor pipes to the ceiling.
        for (int[] c : new int[][]{{r.x0 + 2, r.z0 + 2}, {r.x1 - 3, r.z0 + 2}, {r.x0 + 2, r.z1 - 3}, {r.x1 - 3, r.z1 - 3}}) {
            if (r.lane(c[0], c[1]) || r.lane(c[0] + 1, c[1] + 1)) continue;
            for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) {
                int x = c[0] + dx, z = c[1] + dz;
                for (int y = f + 1; y <= f + h(x, z); y++)
                    set(x, y, z, (y - f) % 3 == 0 ? "minecraft:waxed_exposed_copper_bulb[lit=true]" : "minecraft:waxed_weathered_copper");
            }
        }
        cover(r, coverCount(r, 6), p);
    }

    private void stashDecor(Room r) {
        Pal p = pal(r.ring);
        Random rr = new Random(seed ^ r.x0 * 13L ^ r.z0);
        for (int x = r.x0; x <= r.x1; x++) for (int z = r.z0; z <= r.z1; z++) {
            if (!decorSpot(r, x, z, 0) || r.edge(x, z) > 0 || !free(x, f + 1, z)) continue;
            if (rr.nextInt(3) == 0) continue;
            int hgt = 1 + rr.nextInt(3);
            for (int y = f + 1; y <= f + hgt && y < f + h(x, z); y++)
                set(x, y, z, rr.nextInt(3) == 0 ? "minecraft:spruce_planks" : "minecraft:barrel[facing=" + (rr.nextBoolean() ? "up" : "north") + "]");
        }
        for (int k = 0; k < 4; k++) {
            int x = r.x0 + 1 + rr.nextInt(Math.max(1, r.x1 - r.x0 - 1)), z = r.z0 + 1 + rr.nextInt(Math.max(1, r.z1 - r.z0 - 1));
            if (decorSpot(r, x, z, 1) && free(x, f + 1, z)) set(x, f + 1, z, rr.nextBoolean() ? "minecraft:red_carpet" : "minecraft:brown_carpet");
        }
        for (int x = r.x0; x <= r.x1; x += Math.max(1, r.x1 - r.x0)) for (int z = r.z0; z <= r.z1; z += Math.max(1, r.z1 - r.z0)) {
            int y = f + h(x, z);
            if (free(x, y, z)) set(x, y, z, "minecraft:cobweb");
        }
        cover(r, coverCount(r, 2), p);
    }

    private void pumpDecor(Room r) {
        Pal p = pal(r.ring);
        int cx = r.cx(), cz = r.cz();
        // A pump engine in the middle if the lanes leave room, else machinery along the walls.
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            int x = cx + dx, z = cz + dz;
            if (!decorSpot(r, x, z, 2)) continue;
            boolean core = dx == 0 && dz == 0;
            set(x, f + 1, z, core ? "minecraft:blast_furnace[facing=south,lit=true]" : "minecraft:waxed_copper_block");
            set(x, f + 2, z, core ? "minecraft:observer[facing=up]" : "minecraft:waxed_cut_copper_stairs[facing=" + (dx < 0 ? "east" : dx > 0 ? "west" : dz < 0 ? "south" : "north") + "]");
            if (core) for (int y = f + 3; y <= f + h(x, z); y++) set(x, y, z, "minecraft:waxed_weathered_lightning_rod[facing=up]");
        }
        Random rr = new Random(seed ^ r.x0 * 17L ^ r.z0);
        for (int x = r.x0; x <= r.x1; x++) for (int z = r.z0; z <= r.z1; z++) {
            if (!decorSpot(r, x, z, 0) || r.edge(x, z) > 0 || !free(x, f + 1, z) || rr.nextInt(2) == 0) continue;
            int kindOf = rr.nextInt(4);
            switch (kindOf) {
                case 0 -> { set(x, f + 1, z, "minecraft:piston[facing=up]"); set(x, f + 2, z, "minecraft:waxed_weathered_copper_grate"); }
                case 1 -> set(x, f + 1, z, "minecraft:water_cauldron[level=" + (1 + rr.nextInt(3)) + "]");
                case 2 -> { for (int y = f + 1; y <= f + h(x, z); y++) set(x, y, z, "minecraft:waxed_weathered_lightning_rod[facing=up]"); }
                default -> { set(x, f + 1, z, "minecraft:waxed_exposed_copper"); set(x, f + 2, z, p.bulb()); }
            }
        }
        for (int x = r.x0 + 1; x <= r.x1 - 1; x++) for (int z = r.z0 + 1; z <= r.z1 - 1; z++)
            if (decorSpot(r, x, z, 1) && rnd(x, 9, z, 19) < 0.25 && free(x, f + 1, z)) set(x, f, z, p.grate());
        cover(r, coverCount(r, 2), p);
    }

    private void collapseDecor(Room r) {
        Pal p = pal(r.ring);
        Random rr = new Random(seed ^ r.x0 * 19L ^ r.z0);
        // Rubble mounds (one or two blocks high) off the lanes, broken ceiling dripping down.
        int mounds = 2 + rr.nextInt(3);
        for (int m = 0; m < mounds; m++) {
            int mx = r.x0 + 1 + rr.nextInt(Math.max(1, r.x1 - r.x0 - 1)), mz = r.z0 + 1 + rr.nextInt(Math.max(1, r.z1 - r.z0 - 1));
            int rad = 1 + rr.nextInt(2);
            for (int x = mx - rad; x <= mx + rad; x++) for (int z = mz - rad; z <= mz + rad; z++) {
                if (!decorSpot(r, x, z, 0) || !free(x, f + 1, z)) continue;
                int d = Math.abs(x - mx) + Math.abs(z - mz);
                if (d > rad + 1) continue;
                set(x, f + 1, z, pick(p.rubble(), rr.nextDouble()));
                if (d <= rad - 1 && free(x, f + 2, z)) set(x, f + 2, z, pick(p.rubble(), rr.nextDouble()));
                else if (d == rad && rr.nextBoolean() && free(x, f + 2, z)) set(x, f + 2, z, p.slab().replace("type=top", "type=bottom"));
            }
        }
        // A toppled pipe.
        boolean alongX = rr.nextBoolean();
        int px = r.x0 + 2 + rr.nextInt(Math.max(1, r.x1 - r.x0 - 3)), pz = r.z0 + 2 + rr.nextInt(Math.max(1, r.z1 - r.z0 - 3));
        for (int t = 0; t < 4; t++) {
            int x = alongX ? px + t : px, z = alongX ? pz : pz + t;
            if (decorSpot(r, x, z, 1) && free(x, f + 1, z)) set(x, f + 1, z, "minecraft:waxed_weathered_cut_copper");
        }
        for (int x = r.x0; x <= r.x1; x++) for (int z = r.z0; z <= r.z1; z++) {
            if (room(x, z) != r || rnd(x, 10, z, 20) > 0.12) continue;
            int y = f + h(x, z);
            if (!free(x, y, z) || !free(x, y - 1, z)) continue;
            set(x, y + 1, z, "minecraft:dripstone_block");
            boolean two = rnd(x, 11, z, 21) < 0.5 && free(x, y - 2, z);
            set(x, y, z, "minecraft:pointed_dripstone[vertical_direction=down,thickness=" + (two ? "frustum" : "tip") + "]");
            if (two) set(x, y - 1, z, "minecraft:pointed_dripstone[vertical_direction=down,thickness=tip]");
        }
        cover(r, coverCount(r, 2), p);
    }

    private void basinDecor(Room r) {
        Pal p = pal(r.ring);
        Random rr = new Random(seed ^ r.x0 * 23L ^ r.z0);
        for (int x = r.x0 + 1; x <= r.x1 - 1; x++) for (int z = r.z0 + 1; z <= r.z1 - 1; z++) {
            int i = ci(x, z);
            if (room(x, z) != r) continue;
            if (r.lane(x, z) && (Math.abs(x - r.laneX.getFirst()) <= 1 || Math.abs(z - r.laneZ.getFirst()) <= 1)) {
                kind[i] = GRATE;
                set(x, f, z, p.grate() + "[waterlogged=true]");
                set(x, f - 1, z, "minecraft:water");
            } else {
                kind[i] = CHANNEL;
                set(x, f, z, rr.nextInt(9) == 0 ? "minecraft:mangrove_roots[waterlogged=true]" : "minecraft:water");
                set(x, f - 1, z, rr.nextInt(7) == 0 ? "minecraft:sea_pickle[pickles=" + (1 + rr.nextInt(4)) + ",waterlogged=true]" : p.bed());
                if (r.ring >= 3) set(x, f - 1, z, "minecraft:magma_block");
            }
            set(x, f - 2, z, p.bed());
        }
        // Outflow pipes on the walls pouring into the basin (decorative pipes, no flowing water).
        for (int x = r.x0; x <= r.x1; x++) for (int z = r.z0; z <= r.z1; z++) {
            if (room(x, z) != r || r.edge(x, z) != 0 || r.lane(x, z) || rnd(x, 12, z, 22) > 0.3) continue;
            if (free(x, f + 2, z)) set(x, f + 2, z, "minecraft:waxed_weathered_copper_grate");
        }
    }

    private void junctionDecor(Room r) {
        Pal p = pal(r.ring);
        int cx = r.laneX.getFirst(), cz = r.laneZ.getFirst();
        for (int x = cx - 1; x <= cx + 1; x++) for (int z = cz - 1; z <= cz + 1; z++) {
            int i = ci(x, z);
            if (!r.in(x, z) || kind[i] == CHANNEL) continue;
            kind[i] = GRATE;
            set(x, f, z, p.grate() + "[waterlogged=true]");
            set(x, f - 1, z, "minecraft:water");
            set(x, f - 2, z, p.bed());
        }
        int[][] corners = {{r.x0, r.z0}, {r.x1, r.z0}, {r.x0, r.z1}, {r.x1, r.z1}};
        for (int[] c : corners) if (decorSpot(r, c[0], c[1], 0)) pillar(c[0], c[1], 1, p, r.ring);
        int y = f + h(cx, cz);
        if (free(cx, y, cz) && free(cx, y - 1, cz) && h(cx, cz) >= 6) {
            set(cx, y, cz, "minecraft:iron_chain[axis=y]");
            set(cx, y - 1, cz, p.lantern());
        }
        cover(r, coverCount(r, 2), p);
    }

    // ------------------------------------------------------------------ gates

    private void gateDecor() {
        for (Gate g : gates) {
            int fromRing = g.fromRing(), toRing = g.toRing();
            int half = fromRing == 0 ? 1 : 2;
            for (int x = g.x() - 1; x <= g.x(); x++) {
                for (int z = g.z() - half - 1; z <= g.z() + half + 1; z++) {
                    boolean side = Math.abs(z - g.z()) == half + 1;
                    for (int y = f + 1; y <= f + 5; y++) {
                        if (side || y == f + 5) {
                            boolean stripe = ((z + y) & 1) == 0;
                            set(x, y, z, side ? (stripe ? "minecraft:yellow_concrete" : "minecraft:black_concrete") : "minecraft:iron_block");
                        }
                    }
                    if (!side) {
                        set(x, f, z, ((x + z) & 1) == 0 ? "minecraft:yellow_terracotta" : "minecraft:black_concrete");
                        if (fromRing > 0 && free(x, f + 4, z)) set(x, f + 4, z, "minecraft:iron_bars[east=true,west=true]".replace(
                                "east=true,west=true", "north=true,south=true"));
                    }
                }
                set(x, f + 6, g.z(), light(Math.max(1, toRing)));
            }
            if (fromRing == 0) continue;
            RingSpec next = spec(toRing), prev = spec(fromRing);
            if (next == null || prev == null) continue;
            int sz = g.z() + half + 2;
            if (open(g.x() - 2, sz) && air(g.x() - 2, f + 3, sz)) {
                signs.add(new Sign(g.x() - 2, f + 3, sz, "minecraft:dark_oak_wall_sign[facing=west]",
                        List.of("<gray>AHEAD", next.name(), next.prestige() > 0 ? "<red>Prestige " + next.prestige() : "<gray>open to all",
                                "<gray>ring " + next.number()), null));
                reserved.add(key(g.x() - 2, f + 3, sz));
            } else {
                signs.add(new Sign(g.x() - 2, f + 3, g.z(), "minecraft:dark_oak_wall_sign[facing=west]",
                        List.of("<gray>AHEAD", next.name(), next.prestige() > 0 ? "<red>Prestige " + next.prestige() : "", ""), null));
            }
            if (open(g.x() + 1, sz) && air(g.x() + 1, f + 3, sz))
                signs.add(new Sign(g.x() + 1, f + 3, sz, "minecraft:dark_oak_wall_sign[facing=east]",
                        List.of("<gray>BACK TO", prev.name(), "<gray>and the", "<#e0b354>checkpoint"), null));
        }
    }

    // ------------------------------------------------------------------ veins

    private void veins() {
        for (RingSpec r : s.rings()) {
            String ore = r.ore();
            List<int[]> cands = new ArrayList<>();
            List<Integer> weights = new ArrayList<>();
            Map<Long, int[]> byKey = new HashMap<>();
            for (int x = r.xMin() + 2; x <= r.xMax() - 3; x++) for (int z = Z0 + 1; z < Z1; z++) {
                if (open(x, z)) continue;
                if (narrowGateWall(x, z)) continue;
                int w = 0;
                for (int[] d : N4) {
                    int nx = x + d[0], nz = z + d[1];
                    if (!open(nx, nz)) continue;
                    Room rm = room(nx, nz);
                    w = Math.max(w, rm == null ? (cls[ci(nx, nz)] == DUCT ? 3 : 1) : rm.type == RoomType.LAB ? 0 : 4);
                }
                if (w == 0) continue;
                for (int y = f + 1; y <= f + 3; y++) {
                    if (!wallFacesAir(x, y, z)) continue;
                    String cur = get(x, y, z);
                    if (cur == null || cur.contains("concrete") || cur.contains("iron_block")) continue;
                    int[] c = {x, y, z};
                    cands.add(c);
                    weights.add(w);
                    byKey.put(key(x, y, z), c);
                }
            }
            if (cands.isEmpty()) continue;
            int total = 0;
            for (int w : weights) total += w;
            Set<Long> taken = new LinkedHashSet<>();
            for (int v = 0; v < r.veins(); v++) {
                int[] seedC = null;
                for (int tries = 0; tries < 50 && seedC == null; tries++) {
                    int roll = rng.nextInt(total);
                    for (int k = 0; k < cands.size(); k++) {
                        roll -= weights.get(k);
                        if (roll < 0) { seedC = cands.get(k); break; }
                    }
                    if (seedC != null) {
                        for (long t : taken) {
                            int tx = (int) (t >> 38), tz = (int) ((t >> 12) & 0x3FFFFFF);
                            if (tx >= 1 << 25) tx -= 1 << 26;
                            if (tz >= 1 << 25) tz -= 1 << 26;
                            if (Math.abs(tx - seedC[0]) + Math.abs(tz - seedC[2]) < 8) { seedC = null; break; }
                        }
                    }
                }
                if (seedC == null) continue;
                List<int[]> cluster = new ArrayList<>();
                cluster.add(seedC);
                taken.add(key(seedC[0], seedC[1], seedC[2]));
                for (int tries = 0; cluster.size() < r.veinSize() && tries < r.veinSize() * 10; tries++) {
                    int[] base = cluster.get(rng.nextInt(cluster.size()));
                    int nx = base[0] + rng.nextInt(3) - 1, ny = base[1] + rng.nextInt(3) - 1, nz = base[2] + rng.nextInt(3) - 1;
                    long k = key(nx, ny, nz);
                    int[] c = byKey.get(k);
                    if (c == null || !taken.add(k)) continue;
                    cluster.add(c);
                }
                for (int[] c : cluster) {
                    set(c[0], c[1], c[2], ore);
                    veinsOut.add(new int[]{c[0], c[1], c[2], r.number()});
                }
            }
        }
    }

    private boolean narrowGateWall(int x, int z) {
        for (Gate g : gates) if (Math.abs(x - g.x()) <= 2 && Math.abs(z - g.z()) <= 4) return true;
        return false;
    }

    private boolean wallFacesAir(int x, int y, int z) {
        for (int[] d : N4) {
            String n = get(x + d[0], y, z + d[1]);
            if (n != null && n.endsWith(":air")) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ output

    List<int[]> veinsOut() { return veinsOut; }
    List<Room> rooms() { return rooms; }
    int x0() { return X0; } int x1() { return X1; } int z0() { return Z0; } int z1() { return Z1; } int y0() { return Y0; } int y1() { return Y1; }
    String at(int x, int y, int z) { return get(x, y, z); }

    void emit(Sink out) {
        for (int x = X0; x <= X1; x++) for (int z = Z0; z <= Z1; z++) for (int y = Y0; y <= Y1; y++) {
            String b = vox[vi(x, y, z)];
            if (b != null) out.block(x, y, z, b);
        }
        for (Sign sg : signs) out.sign(sg.x(), sg.y(), sg.z(), sg.data(), sg.front(), sg.back());
        for (int[] v : veinsOut) out.vein(v[0], v[1], v[2], v[3]);
        for (int x = X0 & ~3; x <= X1; x += 4) for (int z = Z0 & ~3; z <= Z1; z += 4) {
            int ring = ringOfX(Math.max(X0, x));
            RingSpec r = spec(ring);
            String biome = r == null ? "plains" : r.biome();
            for (int y = Y0 & ~3; y <= Y1; y += 4) out.biome(x, y, z, biome);
        }
    }
}
