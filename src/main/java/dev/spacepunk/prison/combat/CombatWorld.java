package dev.spacepunk.prison.combat;

import dev.spacepunk.prison.combat.CombatConfig.Palette;
import dev.spacepunk.prison.combat.CombatConfig.ZoneDef;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Difficulty;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.NotNull;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;

/**
 * The Derelict Hulls: one void world holding the Salvage Dock (hub), one infested hall per zone along +X (each with a
 * safe airlock on its west side) and a round boss arena 120 blocks north of it, plus the raid instance slots far
 * south along +Z. Every position is computed from combat.yml, so no regions are stored. Terminals and signs are
 * non-persistent display entities spawned on enable; their chunks are kept loaded.
 */
final class CombatWorld {
    static final int LAYOUT_VERSION = 1;
    static final int DOCK_HALF = 16, DOCK_HEIGHT = 8;
    static final int AIRLOCK_LEN = 7, ARENA_RADIUS = 18, ARENA_OFFSET = 120, ARENA_HEIGHT = 12;
    static final int CORRIDOR = 7, SMALL_HALF = 6, RAID_ROOMS = 3;

    private final Plugin plugin;
    private final NamespacedKey tagKey;
    private final File stateFile;
    private CombatConfig cfg;
    private World world;
    private final List<Entity> displays = new ArrayList<>();
    private final Set<Long> tickets = new HashSet<>();
    private TextDisplay levelBoard, raidBoard;

    CombatWorld(Plugin plugin, CombatConfig cfg) {
        this.plugin = plugin;
        this.cfg = cfg;
        this.tagKey = new NamespacedKey(plugin, "combat_display");
        this.stateFile = new File(plugin.getDataFolder(), "combat-world.yml");
    }

    void config(CombatConfig cfg) { this.cfg = cfg; }

    World world() { return world; }

    boolean isHulls(World w) { return world != null && world.equals(w); }

    // ------------------------------------------------------------------ geometry

    int floorY() { return cfg.baseY - 1; }

    int zoneCx(ZoneDef z) { return (z.index() + 1) * cfg.zoneSpacing; }

    /** Box helper: inclusive bounds on x/z (y is checked by callers when needed). */
    record Box(int x0, int z0, int x1, int z1) {
        boolean contains(Location l, int pad) {
            int x = l.getBlockX(), z = l.getBlockZ();
            return x >= x0 - pad && x <= x1 + pad && z >= z0 - pad && z <= z1 + pad;
        }
        int cx() { return (x0 + x1) / 2; }
        int cz() { return (z0 + z1) / 2; }
    }

    Box hall(ZoneDef z) {
        int cx = zoneCx(z), h = z.half();
        return new Box(cx - h, -h, cx + h, h);
    }

    Box airlock(ZoneDef z) {
        int x1 = zoneCx(z) - z.half() - 2;
        return new Box(x1 - AIRLOCK_LEN + 1, -3, x1, 3);
    }

    int arenaCz() { return -ARENA_OFFSET; }

    Location arenaCenter(ZoneDef z) {
        return world == null ? null : new Location(world, zoneCx(z) + 0.5, cfg.baseY, arenaCz() + 0.5);
    }

    Box arenaAlcove(ZoneDef z) {
        int cx = zoneCx(z), z0 = arenaCz() + ARENA_RADIUS + 3;
        return new Box(cx - 3, z0, cx + 3, z0 + 6);
    }

    boolean inArena(ZoneDef z, Location l) {
        if (l == null || !isHulls(l.getWorld())) return false;
        double dx = l.getX() - (zoneCx(z) + 0.5), dz = l.getZ() - (arenaCz() + 0.5);
        return dx * dx + dz * dz <= (ARENA_RADIUS + 0.5) * (ARENA_RADIUS + 0.5) && l.getY() > cfg.baseY - 4;
    }

    Location airlockSpawn(ZoneDef z) {
        Box a = airlock(z);
        return world == null ? null : new Location(world, a.x0() + 1.5, cfg.baseY, 0.5, -90f, 0f);
    }

    Location alcoveSpawn(ZoneDef z) {
        Box a = arenaAlcove(z);
        return world == null ? null : new Location(world, a.cx() + 0.5, cfg.baseY, a.z1() - 0.5, 180f, 0f);
    }

    Location dock() {
        return world == null ? null : new Location(world, 0.5, cfg.baseY, 6.5, 180f, 0f);
    }

    /** The zone whose hall (not airlock) holds this location. */
    ZoneDef zoneAt(Location l) {
        if (l == null || !isHulls(l.getWorld())) return null;
        for (ZoneDef z : cfg.zones.values()) if (hall(z).contains(l, 0)) return z;
        return null;
    }

    ZoneDef airlockAt(Location l) {
        if (l == null || !isHulls(l.getWorld())) return null;
        for (ZoneDef z : cfg.zones.values()) if (airlock(z).contains(l, 1)) return z;
        return null;
    }

    ZoneDef arenaAt(Location l) {
        if (l == null || !isHulls(l.getWorld())) return null;
        for (ZoneDef z : cfg.zones.values()) if (inArena(z, l)) return z;
        return null;
    }

    ZoneDef alcoveAt(Location l) {
        if (l == null || !isHulls(l.getWorld())) return null;
        for (ZoneDef z : cfg.zones.values()) if (arenaAlcove(z).contains(l, 1)) return z;
        return null;
    }

    /** Random floor spot in a hall, at least minDist from every location given. */
    Location randomHallSpot(ZoneDef z, List<Location> players, double minDist) {
        Box b = hall(z);
        return randomSpot(b.x0() + 1, b.z0() + 1, b.x1() - 1, b.z1() - 1, players, minDist);
    }

    Location randomSpot(int x0, int z0, int x1, int z1, List<Location> avoid, double minDist) {
        if (world == null) return null;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int tries = 0; tries < 12; tries++) {
            int x = r.nextInt(x0, x1 + 1), z = r.nextInt(z0, z1 + 1);
            Block feet = world.getBlockAt(x, cfg.baseY, z);
            if (!feet.isPassable() || !feet.getRelative(0, 1, 0).isPassable() || feet.getType() == Material.COBWEB) continue;
            if (feet.getRelative(0, -1, 0).isPassable()) continue;
            Location at = feet.getLocation().add(0.5, 0, 0.5);
            boolean ok = true;
            for (Location p : avoid) {
                if (p.getWorld().equals(world) && p.distanceSquared(at) < minDist * minDist) { ok = false; break; }
            }
            if (ok) return at;
        }
        return null;
    }

    // ---- raid slots

    /** One room of a raid slot: index 0 = start, 1..RAID_ROOMS = wave rooms, then boss, then vault. */
    record Room(int index, int cx, int cz, int half, int height) {
        int x0() { return cx - half; }
        int x1() { return cx + half; }
        int z0() { return cz - half; }
        int z1() { return cz + half; }
        boolean contains(Location l, int pad) {
            int x = l.getBlockX(), z = l.getBlockZ();
            return x >= x0() - pad && x <= x1() + pad && z >= z0() - pad && z <= z1() + pad;
        }
    }

    int raidCz(int slot) { return cfg.raidZ + slot * cfg.raidSlotSpacing; }

    List<Room> raidRooms(int slot) {
        List<Room> rooms = new ArrayList<>();
        int cz = raidCz(slot), x = 0;
        int roomHalf = cfg.roomSize / 2, bossHalf = cfg.bossSize / 2;
        int[] halves = new int[RAID_ROOMS + 3];
        int[] heights = new int[RAID_ROOMS + 3];
        halves[0] = SMALL_HALF; heights[0] = 6;
        for (int i = 1; i <= RAID_ROOMS; i++) { halves[i] = roomHalf; heights[i] = 9; }
        halves[RAID_ROOMS + 1] = bossHalf; heights[RAID_ROOMS + 1] = 12;
        halves[RAID_ROOMS + 2] = SMALL_HALF; heights[RAID_ROOMS + 2] = 6;
        for (int i = 0; i < halves.length; i++) {
            int cx = x + halves[i];
            rooms.add(new Room(i, cx, cz, halves[i], heights[i]));
            x = cx + halves[i] + 2 + CORRIDOR;
        }
        return rooms;
    }

    /** X of the door plane between room i and i+1 (middle of the corridor). */
    int doorX(Room before) { return before.x1() + 1 + (CORRIDOR + 1) / 2; }

    Location roomEntry(int slot, Room r) {
        return world == null ? null : new Location(world, r.x0() + 2.5, cfg.baseY, raidCz(slot) + 0.5, -90f, 0f);
    }

    /** Raid slot a location is in, or -1. */
    int raidSlotAt(Location l) {
        if (l == null || !isHulls(l.getWorld()) || l.getBlockZ() < cfg.raidZ - cfg.raidSlotSpacing / 2) return -1;
        int slot = Math.round((l.getBlockZ() - cfg.raidZ) / (float) cfg.raidSlotSpacing);
        return slot >= 0 && slot < cfg.raidSlots ? slot : -1;
    }

    /** Opens (air) or closes (iron bars) the door after room index i. */
    void door(int slot, Room before, boolean open) {
        if (world == null) return;
        int x = doorX(before), cz = raidCz(slot);
        for (int z = cz - 2; z <= cz + 2; z++)
            for (int y = cfg.baseY; y <= cfg.baseY + 3; y++) set(x, y, z, open ? Material.AIR : Material.IRON_BARS);
        world.playSound(new Location(world, x, cfg.baseY + 1, cz), open ? org.bukkit.Sound.BLOCK_IRON_DOOR_OPEN : org.bukkit.Sound.BLOCK_IRON_DOOR_CLOSE, 1.5f, 0.7f);
    }

    private final java.util.Map<Integer, List<Block>> darkened = new java.util.HashMap<>();

    /** Lights in the wave and boss rooms of a slot off (Blackout modifier) or back on. */
    void lights(int slot, boolean on) {
        if (world == null) return;
        if (on) {
            List<Block> list = darkened.remove(slot);
            if (list == null) return;
            for (Block b : list) {
                Palette pal = raidPalette(roomIndexAt(slot, b.getX()));
                if (b.getType() == Material.BLACK_CONCRETE) b.setType(pal.light(), false);
            }
            return;
        }
        if (darkened.containsKey(slot)) return;
        List<Block> list = new ArrayList<>();
        List<Room> rooms = raidRooms(slot);
        for (int i = 1; i <= RAID_ROOMS + 1; i++) {
            Room r = rooms.get(i);
            Material lit = raidPalette(i).light();
            for (int x = r.x0() - 1; x <= r.x1() + 1; x++)
                for (int z = r.z0() - 1; z <= r.z1() + 1; z++)
                    for (int y = cfg.baseY - 1; y <= cfg.baseY + r.height(); y++) {
                        Block b = world.getBlockAt(x, y, z);
                        if (b.getType() == lit) {
                            b.setType(Material.BLACK_CONCRETE, false);
                            list.add(b);
                        }
                    }
        }
        darkened.put(slot, list);
    }

    private int roomIndexAt(int slot, int x) {
        for (Room r : raidRooms(slot)) if (x >= r.x0() - 1 && x <= r.x1() + 1) return r.index();
        return 0;
    }

    // ------------------------------------------------------------------ world

    boolean load() {
        world = Bukkit.getWorld(cfg.worldName);
        if (world == null) {
            try {
                world = new WorldCreator(cfg.worldName).generator(new Generator(cfg.baseY)).createWorld();
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "[combat] could not load world " + cfg.worldName, e);
                return false;
            }
        }
        if (world == null) return false;
        world.setDifficulty(Difficulty.NORMAL);
        world.setStorm(false);
        world.setThundering(false);
        world.setClearWeatherDuration(Integer.MAX_VALUE / 2);
        world.setTime(18000);
        rule(false, "doDaylightCycle", "advance_time", "minecraft:advance_time");
        rule(false, "doWeatherCycle", "advance_weather", "minecraft:advance_weather");
        rule(false, "doMobSpawning", "spawn_mobs", "minecraft:spawn_mobs");
        rule(true, "keepInventory", "keep_inventory", "minecraft:keep_inventory");
        rule(false, "mobGriefing", "mob_griefing", "minecraft:mob_griefing");
        rule(false, "doMobLoot", "mob_drops", "minecraft:mob_drops");
        rule(true, "naturalRegeneration", "natural_health_regeneration", "minecraft:natural_health_regeneration");
        return true;
    }

    /** Core WorldRules switches monster spawning off everywhere; the hulls need the plugin's own spawns to work. */
    void allowMonsters() {
        if (world == null) return;
        world.setDifficulty(Difficulty.NORMAL);
        rule(true, "spawnMonsters", "spawn_monsters", "minecraft:spawn_monsters");
    }

    @SuppressWarnings({"unchecked", "deprecation"})
    private void rule(boolean value, String... names) {
        for (String n : names) {
            GameRule<?> r = null;
            try {
                r = (GameRule<?>) GameRule.class.getMethod("getByName", String.class).invoke(null, n);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // lookup missing on this version
            }
            if (r == null) {
                for (GameRule<?> g : GameRule.values()) if (g.getName().equalsIgnoreCase(n)) { r = g; break; }
            }
            if (r != null && r.getType() == Boolean.class) {
                try {
                    world.setGameRule((GameRule<Boolean>) r, value);
                } catch (RuntimeException ignored) {
                    // not settable
                }
                return;
            }
        }
    }

    boolean built() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(stateFile);
        return y.getInt("built-layout", 0) >= LAYOUT_VERSION && cfg.worldName.equals(y.getString("world", cfg.worldName))
                && y.getInt("zones", 0) == cfg.zones.size() && y.getInt("raid-slots", 0) == cfg.raidSlots;
    }

    private void markBuilt() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(stateFile);
        y.set("built-layout", LAYOUT_VERSION);
        y.set("world", cfg.worldName);
        y.set("zones", cfg.zones.size());
        y.set("raid-slots", cfg.raidSlots);
        try {
            y.save(stateFile);
        } catch (IOException e) {
            plugin.getLogger().warning("[combat] could not save " + stateFile.getName() + ": " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ building (spread over ticks)

    /** Builds everything, a few pieces per tick, then runs done on the main thread. */
    void build(Runnable done) {
        if (world == null) return;
        Deque<Runnable> jobs = new ArrayDeque<>();
        jobs.add(this::buildDock);
        for (ZoneDef z : cfg.zones.values()) {
            jobs.add(() -> buildHall(z));
            jobs.add(() -> buildAirlock(z));
            jobs.add(() -> buildArena(z));
        }
        for (int s = 0; s < cfg.raidSlots; s++) {
            int slot = s;
            List<Room> rooms = raidRooms(slot);
            for (Room r : rooms) jobs.add(() -> buildRaidRoom(slot, r));
            jobs.add(() -> buildRaidCorridors(slot));
        }
        long start = System.currentTimeMillis();
        int total = jobs.size();
        plugin.getLogger().info("[combat] building the Derelict Hulls (" + total + " pieces)...");
        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            for (int i = 0; i < 2 && !jobs.isEmpty(); i++) {
                try {
                    jobs.poll().run();
                } catch (RuntimeException e) {
                    plugin.getLogger().log(Level.WARNING, "[combat] a build piece failed", e);
                }
            }
            if (jobs.isEmpty()) {
                task.cancel();
                world.setSpawnLocation(dock());
                markBuilt();
                plugin.getLogger().info("[combat] Derelict Hulls built in " + (System.currentTimeMillis() - start) + " ms");
                if (done != null) done.run();
            }
        }, 1L, 1L);
    }

    private void buildDock() {
        Palette p = new Palette(Material.POLISHED_DEEPSLATE, Material.RED_TERRACOTTA, Material.DEEPSLATE_TILES,
                Material.REDSTONE_LAMP, List.of(Material.BARREL, Material.CHEST, Material.SMITHING_TABLE));
        rectRoom(-DOCK_HALF, -DOCK_HALF, DOCK_HALF, DOCK_HALF, DOCK_HEIGHT, p, 0, false, false);
        int y = cfg.baseY;
        // A hazard-striped landing pad in the middle
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) set(x, y - 1, z, (x + z) % 2 == 0 ? Material.YELLOW_CONCRETE : Material.BLACK_CONCRETE);
        set(0, y - 1, 0, Material.REDSTONE_LAMP);
        set(0, y - 2, 0, Material.REDSTONE_BLOCK);
        // Terminal plinths
        for (double[] t : dockTerminals()) set((int) Math.floor(t[0]), y, (int) Math.floor(t[1]), Material.LODESTONE);
        // Some crates along the walls
        Random rng = new Random(7);
        for (int i = 0; i < 18; i++) {
            int x = rng.nextBoolean() ? -DOCK_HALF + rng.nextInt(2) : DOCK_HALF - rng.nextInt(2);
            int z = -DOCK_HALF + 3 + rng.nextInt(DOCK_HALF * 2 - 6);
            if (Math.abs(z) <= 4) continue;
            set(x, y, z, p.clutter().get(rng.nextInt(p.clutter().size())));
        }
    }

    /** {x, z} of the dock terminals: map (N), bounty (NE), quartermaster (W), raid airlock (E), exit (S). */
    static double[][] dockTerminals() {
        return new double[][]{{0.5, -9.5}, {8.5, -9.5}, {-9.5, 0.5}, {10.5, 0.5}, {-8.5, -9.5}, {0.5, 12.5}};
    }

    private void buildHall(ZoneDef z) {
        Box b = hall(z);
        rectRoom(b.x0(), b.z0(), b.x1(), b.z1(), z.height(), z.palette(), z.id().hashCode(), true, true);
        // The doorway to the airlock (west wall, 3 wide, 3 high)
        for (int zz = -1; zz <= 1; zz++) for (int y = cfg.baseY; y <= cfg.baseY + 2; y++) set(b.x0() - 1, y, zz, Material.AIR);
    }

    private void buildAirlock(ZoneDef z) {
        Box a = airlock(z);
        Palette p = z.palette();
        // Shares its east wall with the hall's west wall (x = a.x1 + 1)
        rectRoom(a.x0(), a.z0(), a.x1(), a.z1(), 5, new Palette(Material.POLISHED_DEEPSLATE, Material.YELLOW_CONCRETE,
                p.wall(), p.light(), List.of()), 0, false, false);
        for (int zz = -1; zz <= 1; zz++) {
            for (int y = cfg.baseY; y <= cfg.baseY + 2; y++) set(a.x1() + 1, y, zz, Material.AIR);
            set(a.x1() + 1, cfg.baseY - 1, zz, Material.YELLOW_CONCRETE);
        }
        set(a.x0(), cfg.baseY, a.z0(), Material.LODESTONE);
    }

    private void buildArena(ZoneDef z) {
        int cx = zoneCx(z), cz = arenaCz(), y = cfg.baseY, R = ARENA_RADIUS;
        Palette p = z.palette();
        for (int x = cx - R - 2; x <= cx + R + 2; x++) {
            for (int zz = cz - R - 2; zz <= cz + R + 2; zz++) {
                double d = Math.sqrt((x - cx) * (x - cx) + (zz - cz) * (zz - cz));
                if (d > R + 2.2) continue;
                set(x, y - 2, zz, p.wall());
                boolean ring = d > R + 0.5;
                if (ring) {
                    for (int yy = y - 1; yy <= y + ARENA_HEIGHT; yy++) {
                        boolean lamp = yy == y + 3 && Math.floorMod(x + zz, 4) == 0;
                        set(x, yy, zz, lamp ? p.light() : p.wall());
                    }
                } else {
                    boolean stripe = Math.abs(d - R * 0.5) < 0.6 || Math.abs(d - R + 1) < 0.6;
                    set(x, y - 1, zz, stripe ? p.accent() : p.floor());
                    for (int yy = y; yy < y + ARENA_HEIGHT; yy++) set(x, yy, zz, Material.AIR);
                    boolean light = Math.floorMod(x - cx, 6) == 0 && Math.floorMod(zz - cz, 6) == 0;
                    set(x, y + ARENA_HEIGHT, zz, light ? p.light() : p.wall());
                }
            }
        }
        set(cx, y - 1, cz, p.light());
        // Four cover pillars
        for (int[] o : new int[][]{{8, 8}, {-8, 8}, {8, -8}, {-8, -8}}) {
            for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++)
                for (int yy = y; yy < y + ARENA_HEIGHT; yy++) set(cx + o[0] + dx, yy, cz + o[1] + dz, yy == y + 2 ? p.light() : p.wall());
        }
        // The alcove south of the ring, joined by a 3-wide opening
        Box a = arenaAlcove(z);
        rectRoom(a.x0(), a.z0(), a.x1(), a.z1(), 5, new Palette(Material.POLISHED_DEEPSLATE, Material.YELLOW_CONCRETE,
                p.wall(), p.light(), List.of()), 0, false, false);
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int zz = cz + R - 1; zz <= a.z0(); zz++) {
                for (int yy = y; yy <= y + 2; yy++) set(x, yy, zz, Material.AIR);
                set(x, y - 1, zz, zz >= cz + R + 1 ? Material.YELLOW_CONCRETE : p.floor());
                set(x, y + 3, zz, p.wall());
            }
        }
        for (int zz = cz + R; zz <= a.z0() - 1; zz++) {
            for (int yy = y - 1; yy <= y + 3; yy++) {
                set(cx - 2, yy, zz, p.wall());
                set(cx + 2, yy, zz, p.wall());
            }
        }
        set(a.x1(), y, a.z0() + 1, Material.LODESTONE);
        set(a.x0(), y, a.z0() + 1, Material.LODESTONE);
    }

    static Palette raidPalette(int roomIndex) {
        return switch (roomIndex) {
            case 1 -> new Palette(Material.STRIPPED_SPRUCE_WOOD, Material.YELLOW_TERRACOTTA, Material.OXIDIZED_CUT_COPPER,
                    Material.REDSTONE_LAMP, List.of(Material.BARREL, Material.CHEST, Material.COMPOSTER));
            case 2 -> new Palette(Material.WARPED_PLANKS, Material.PRISMARINE_BRICKS, Material.DARK_PRISMARINE,
                    Material.SEA_LANTERN, List.of(Material.CAULDRON, Material.PRISMARINE, Material.LIGHTNING_ROD));
            case 3 -> new Palette(Material.POLISHED_BLACKSTONE, Material.ORANGE_TERRACOTTA, Material.BLACKSTONE,
                    Material.SHROOMLIGHT, List.of(Material.BLAST_FURNACE, Material.IRON_BLOCK, Material.ANVIL));
            case 4 -> new Palette(Material.POLISHED_BLACKSTONE_BRICKS, Material.RED_NETHER_BRICKS, Material.DEEPSLATE_BRICKS,
                    Material.PEARLESCENT_FROGLIGHT, List.of(Material.CRYING_OBSIDIAN));
            default -> new Palette(Material.POLISHED_DEEPSLATE, Material.GOLD_BLOCK, Material.DEEPSLATE_TILES,
                    Material.REDSTONE_LAMP, List.of(Material.CHEST, Material.BARREL));
        };
    }

    private void buildRaidRoom(int slot, Room r) {
        boolean wave = r.index() >= 1 && r.index() <= RAID_ROOMS;
        boolean boss = r.index() == RAID_ROOMS + 1;
        rectRoom(r.x0(), r.z0(), r.x1(), r.z1(), r.height(), raidPalette(r.index()), slot * 31 + r.index(), wave, wave || boss);
        // Doorways east and west (3 wide x 4 high; corridors are 5 wide)
        for (int zz = r.cz() - 2; zz <= r.cz() + 2; zz++) {
            for (int y = cfg.baseY; y <= cfg.baseY + 3; y++) {
                if (r.index() > 0) set(r.x0() - 1, y, zz, Material.AIR);
                if (r.index() < RAID_ROOMS + 2) set(r.x1() + 1, y, zz, Material.AIR);
            }
        }
        if (r.index() == 0) {
            set(r.x0() + 1, cfg.baseY, r.z0() + 1, Material.LODESTONE);
        }
        if (r.index() == RAID_ROOMS + 2) {
            set(r.cx(), cfg.baseY - 1, r.cz(), Material.GOLD_BLOCK);
            set(r.x1(), cfg.baseY, r.z0(), Material.LODESTONE);
        }
    }

    private void buildRaidCorridors(int slot) {
        List<Room> rooms = raidRooms(slot);
        int cz = raidCz(slot), y = cfg.baseY;
        for (int i = 0; i + 1 < rooms.size(); i++) {
            Room a = rooms.get(i), b = rooms.get(i + 1);
            for (int x = a.x1() + 1; x <= b.x0() - 1; x++) {
                for (int zz = cz - 3; zz <= cz + 3; zz++) {
                    boolean side = Math.abs(zz - cz) == 3;
                    set(x, y - 1, zz, side ? Material.DEEPSLATE_TILES : (Math.abs(zz - cz) == 2 ? Material.YELLOW_CONCRETE : Material.POLISHED_DEEPSLATE));
                    set(x, y - 2, zz, Material.DEEPSLATE_TILES);
                    for (int yy = y; yy <= y + 3; yy++) set(x, yy, zz, side ? (yy == y + 2 && x % 3 == 0 ? Material.REDSTONE_LAMP : Material.DEEPSLATE_TILES) : Material.AIR);
                    set(x, y + 4, zz, Material.DEEPSLATE_TILES);
                }
            }
            door(slot, a, false); // closed until a run opens them
        }
    }

    /**
     * A rectangular room with interior x0..x1, z0..z1, height h. Floor with an accent grid, walls with lamp strips,
     * a ceiling with a lamp grid; optional pillars and clutter (seeded so rebuilds match).
     */
    private void rectRoom(int x0, int z0, int x1, int z1, int h, Palette p, long seed, boolean clutter, boolean pillars) {
        int y = cfg.baseY;
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                boolean wall = x == x0 - 1 || x == x1 + 1 || z == z0 - 1 || z == z1 + 1;
                set(x, y - 2, z, p.wall());
                if (wall) {
                    for (int yy = y - 1; yy <= y + h; yy++) {
                        boolean lamp = yy == y + 2 && Math.floorMod(x + z, 5) == 0;
                        set(x, yy, z, lamp ? p.light() : p.wall());
                    }
                    continue;
                }
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                boolean grid = Math.floorMod(x - x0, 8) == 0 || Math.floorMod(z - z0, 8) == 0;
                set(x, y - 1, z, edge ? Material.YELLOW_CONCRETE : grid ? p.accent() : p.floor());
                for (int yy = y; yy < y + h; yy++) set(x, yy, z, Material.AIR);
                boolean light = Math.floorMod(x, 6) == 0 && Math.floorMod(z, 6) == 0;
                set(x, y + h, z, light ? p.light() : p.wall());
            }
        }
        int hx = (x1 - x0) / 2, hz = (z1 - z0) / 2, cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        if (pillars && hx >= 10) {
            int ox = hx / 2, oz = hz / 2;
            for (int[] o : new int[][]{{ox, oz}, {-ox, oz}, {ox, -oz}, {-ox, -oz}}) {
                for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++)
                    for (int yy = y; yy < y + h; yy++) set(cx + o[0] + dx, yy, cz + o[1] + dz, yy == y + 2 ? p.light() : p.wall());
            }
        }
        if (clutter && !p.clutter().isEmpty()) {
            Random rng = new Random(seed);
            int count = (x1 - x0) * (z1 - z0) / 40;
            for (int i = 0; i < count; i++) {
                int x = x0 + 1 + rng.nextInt(Math.max(1, x1 - x0 - 1)), z = z0 + 1 + rng.nextInt(Math.max(1, z1 - z0 - 1));
                if (Math.abs(z - cz) <= 3 && (x - x0 < 6 || x1 - x < 6)) continue; // keep doorways clear
                Material m = p.clutter().get(rng.nextInt(p.clutter().size()));
                set(x, y, z, m);
                if (m.isSolid() && rng.nextInt(3) == 0) set(x, y + 1, z, m);
            }
        }
    }

    private void set(int x, int y, int z, Material m) {
        if (world == null || y < world.getMinHeight() || y >= world.getMaxHeight()) return;
        Block b = world.getBlockAt(x, y, z);
        if (b.getType() != m) b.setType(m, false);
    }

    // ------------------------------------------------------------------ displays

    /** Terminal tags: "map", "bounty", "quartermaster", "raid", "exit", "hatch:<zone>", "console:<zone>", "arena_exit:<zone>", "vault:<slot>", "raid_exit:<slot>". */
    void spawnDisplays() {
        removeDisplays();
        if (world == null) return;
        int y = cfg.baseY;
        keepLoaded(0, 0);
        double[][] t = dockTerminals();
        terminal(at(t[0], y), "map", Material.RECOVERY_COMPASS, "<#e05a3a><bold>HULL MAP</bold>\n<gray>Travel to an infested section");
        terminal(at(t[1], y), "bounty", Material.TARGET, "<#ffb43a><bold>BOUNTY BOARD</bold>\n<gray>Hunt contracts · Bounty Levels");
        terminal(at(t[2], y), "quartermaster", Material.SMITHING_TABLE, "<#9aa4b0><bold>QUARTERMASTER</bold>\n<gray>Weapons, plating, chips\n<gray>Sell salvage");
        terminal(at(t[3], y), "raid", Material.IRON_DOOR, "<#ff5a3c><bold>RAID AIRLOCK</bold>\n<gray>The Derelict Run (1-4 players)");
        terminal(at(t[4], y), "stats", Material.WRITABLE_BOOK, "<#6fb7ff><bold>SERVICE RECORD</bold>\n<gray>Your combat stats");
        terminal(at(t[5], y), "exit", Material.ENDER_EYE, "<#5fb4c8><bold>SHUTTLE</bold>\n<gray>Back to the station");
        displays.add(text(new Location(world, 0.5, y + 3.4, 0.5), cfg.dockName
                + "\n<gray>The hulls past these doors are infested.\n<gray>You can't die here, but you can get <red>knocked out</red>.\n<dark_gray>/combat · /bounty · /raid", 1.0f));
        levelBoard = text(new Location(world, -12.5, y + 2.6, 8.5), "<gray>Loading…", 0.85f);
        raidBoard = text(new Location(world, 13.5, y + 2.6, 8.5), "<gray>Loading…", 0.85f);
        displays.add(levelBoard);
        displays.add(raidBoard);

        for (ZoneDef z : cfg.zones.values()) {
            Box a = airlock(z);
            keepLoaded(a.x0() >> 4, 0);
            terminal(new Location(world, a.x0() + 0.5, y + 1, a.z0() + 0.5), "hatch:" + z.id(), Material.RECOVERY_COMPASS,
                    "<#ffb43a><bold>HATCH TERMINAL</bold>\n<gray>Boss arena · Dock · other sections");
            String req = z.prestige() > 0 ? "Prestige " + z.prestige() + "+" : "Grade " + z.grade() + "+";
            displays.add(text(new Location(world, a.cx() + 0.5, y + 3.3, 0.5), z.name() + "\n<gray>" + req
                    + " · <red>infested</red>\n<#8a8070><i>" + z.description(), 0.9f));
            Box al = arenaAlcove(z);
            keepLoaded(al.cx() >> 4, al.z0() >> 4);
            String boss = z.boss() != null && cfg.bosses.containsKey(z.boss()) ? cfg.bosses.get(z.boss()).name() : "?";
            terminal(new Location(world, al.x1() + 0.5, y + 1, al.z0() + 1.5), "console:" + z.id(), Material.REDSTONE_BLOCK,
                    "<#ff5a3c><bold>OVERRIDE CONSOLE</bold>\n" + boss + "\n<gray>Insert an Override Chip to summon");
            terminal(new Location(world, al.x0() + 0.5, y + 1, al.z0() + 1.5), "arena_exit:" + z.id(), Material.RECOVERY_COMPASS,
                    "<#ffb43a><bold>HATCH</bold>\n<gray>Back to the airlock or dock");
        }
        for (int s = 0; s < cfg.raidSlots; s++) {
            List<Room> rooms = raidRooms(s);
            Room start = rooms.get(0), vault = rooms.get(rooms.size() - 1);
            keepLoaded(start.cx() >> 4, start.cz() >> 4);
            keepLoaded(vault.cx() >> 4, vault.cz() >> 4);
            terminal(new Location(world, start.x0() + 1.5, y + 1, start.z0() + 1.5), "raid_exit:" + s, Material.IRON_DOOR,
                    "<#ff5a3c><bold>ABORT RUN</bold>\n<gray>Leave the Derelict Run");
            terminal(new Location(world, vault.cx() + 0.5, y, vault.cz() + 0.5), "vault:" + s, Material.CHEST,
                    "<#ffd23f><bold>SALVAGE VAULT</bold>\n<gray>Right-click for your loot");
            terminal(new Location(world, vault.x1() + 0.5, y + 1, vault.z0() + 0.5), "raid_exit:" + s, Material.IRON_DOOR,
                    "<#5fb4c8><bold>EXIT</bold>\n<gray>Back to the dock");
        }
    }

    private Location at(double[] xz, int y) { return new Location(world, xz[0], y + 1, xz[1]); }

    private void terminal(Location at, String tag, Material icon, String label) {
        displays.add(world.spawn(at.clone().add(0, -1, 0), Interaction.class, e -> {
            e.setInteractionWidth(1.3f);
            e.setInteractionHeight(2.6f);
            e.setResponsive(true);
            tag(e, "t:" + tag);
        }));
        displays.add(world.spawn(at.clone().add(0, 0.6, 0), ItemDisplay.class, e -> {
            e.setItemStack(new ItemStack(icon));
            e.setBillboard(Display.Billboard.VERTICAL);
            e.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(0.8f, 0.8f, 0.8f), new AxisAngle4f()));
            tag(e, "icon");
        }));
        displays.add(text(at.clone().add(0, 1.35, 0), label, 0.8f));
    }

    void boards(String levels, String raids) {
        if (levelBoard != null && levelBoard.isValid()) levelBoard.text(Text.mm(levels));
        if (raidBoard != null && raidBoard.isValid()) raidBoard.text(Text.mm(raids));
    }

    private TextDisplay text(Location l, String mm, float scale) {
        return world.spawn(l, TextDisplay.class, e -> {
            e.text(Text.mm(mm));
            e.setBillboard(Display.Billboard.CENTER);
            e.setAlignment(TextDisplay.TextAlignment.CENTER);
            e.setShadowed(true);
            e.setDefaultBackground(false);
            e.setBackgroundColor(org.bukkit.Color.fromARGB(150, 16, 14, 14));
            e.setLineWidth(240);
            if (scale != 1.0f) {
                e.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
            }
            tag(e, "text");
        });
    }

    private void tag(Entity e, String what) {
        e.setPersistent(false);
        e.getPersistentDataContainer().set(tagKey, PersistentDataType.STRING, what);
    }

    /** The terminal tag (without "t:") of a clicked interaction, or null. */
    String terminalOf(Entity e) {
        String s = e.getPersistentDataContainer().get(tagKey, PersistentDataType.STRING);
        return s != null && s.startsWith("t:") ? s.substring(2) : null;
    }

    private void keepLoaded(int cx, int cz) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long key = ((long) (cx + dx) << 32) | ((cz + dz) & 0xffffffffL);
                if (tickets.add(key)) {
                    Chunk c = world.getChunkAt(cx + dx, cz + dz);
                    c.addPluginChunkTicket(plugin);
                }
            }
        }
    }

    void removeDisplays() {
        for (Entity e : displays) if (e.isValid()) e.remove();
        displays.clear();
        levelBoard = null;
        raidBoard = null;
        if (world != null) {
            for (Entity e : world.getEntities()) {
                if (e.getPersistentDataContainer().has(tagKey, PersistentDataType.STRING)) e.remove();
            }
        }
    }

    void shutdown() {
        removeDisplays();
        if (world != null) world.removePluginChunkTickets(plugin);
        tickets.clear();
    }

    /** Void generator. */
    static final class Generator extends ChunkGenerator {
        private final int spawnY;

        Generator(int spawnY) { this.spawnY = spawnY; }

        @Override public boolean shouldGenerateNoise() { return false; }
        @Override public boolean shouldGenerateSurface() { return false; }
        @Override public boolean shouldGenerateCaves() { return false; }
        @Override public boolean shouldGenerateDecorations() { return false; }
        @Override public boolean shouldGenerateMobs() { return false; }
        @Override public boolean shouldGenerateStructures() { return false; }

        @Override
        public Location getFixedSpawnLocation(@NotNull World world, @NotNull Random random) {
            return new Location(world, 0.5, spawnY, 6.5);
        }
    }
}
