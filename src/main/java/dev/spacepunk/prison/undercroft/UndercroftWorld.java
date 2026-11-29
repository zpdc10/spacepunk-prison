package dev.spacepunk.prison.undercroft;

import dev.spacepunk.prison.undercroft.UndercroftConfig.LabSite;
import dev.spacepunk.prison.undercroft.UndercroftConfig.Ring;
import dev.spacepunk.prison.util.Text;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.sign.Side;
import org.bukkit.block.sign.SignSide;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.logging.Level;

/**
 * The Undercroft world: creation, zone lookup (checkpoint / ring by X), and the generated layout.
 * Layout: a winding sewer network (see {@link SewerLayout}). Guard checkpoint at the west end, then each ring is
 * an X band of twisting tunnels, ducts and chambers (labs, cistern halls, stashes...) that only meets the next ring
 * at a narrow blast door, so ring lookup by X stays exact.
 */
final class UndercroftWorld {
    private final Plugin plugin;
    private UndercroftConfig cfg;

    UndercroftWorld(Plugin plugin, UndercroftConfig cfg) {
        this.plugin = plugin;
        this.cfg = cfg;
    }

    void config(UndercroftConfig cfg) { this.cfg = cfg; }

    World world() { return plugin.getServer().getWorld(cfg.world); }

    boolean isWorld(World w) { return w != null && w.getName().equals(cfg.world); }

    World loadOrCreate() {
        World w = world();
        if (w == null) {
            try {
                w = new WorldCreator(cfg.world).generator(new Empty(cfg.floorY + 1)).createWorld();
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.WARNING, "[undercroft] could not load world " + cfg.world, e);
                return null;
            }
        }
        if (w != null) {
            w.setDifficulty(cfg.difficulty);
            w.setSpawnLocation(checkpointSpawn(w));
        }
        return w;
    }

    /** -1 outside the Undercroft, 0 in the checkpoint, 1..n in a ring. */
    int ringAt(Location loc) {
        if (loc == null || !isWorld(loc.getWorld())) return -1;
        double x = loc.getX();
        if (x < cfg.checkpointXMax) return 0;
        for (Ring r : cfg.rings) if (x < r.xMax()) return r.number();
        return cfg.rings.size();
    }

    Location checkpointSpawn(World w) {
        Location l = new Location(w, cfg.checkpointXMin + 4.5, cfg.floorY + 1, 0.5);
        l.setYaw(-90f);
        return l;
    }

    /** The gate terminal: right-click it to go through the scanner. */
    Block terminal(World w) { return w.getBlockAt(cfg.checkpointXMin + 2, cfg.floorY + 1, 3); }

    Location labLocation(World w, LabSite s) { return new Location(w, s.x() + 0.5, cfg.floorY + 1, s.z() + 0.5); }

    int ringOfX(int x) {
        if (x < cfg.checkpointXMax) return 0;
        for (Ring r : cfg.rings) if (x < r.xMax()) return r.number();
        return cfg.rings.size();
    }

    // ---- generation ----

    /** The sewer plan for the current config (pure layout, no world access). */
    SewerLayout plan() {
        List<SewerLayout.RingSpec> rings = new ArrayList<>();
        for (Ring r : cfg.rings) {
            List<int[]> labs = new ArrayList<>();
            for (LabSite s : cfg.labs.values()) if (ringOfX(s.x()) == r.number()) labs.add(new int[]{s.x(), s.z()});
            rings.add(new SewerLayout.RingSpec(r.number(), r.name(), r.prestige(), r.xMin(), r.xMax(), key(r.oreBlock()),
                    key(r.light()), r.biome(), r.veins(), r.veinSize(), r.cover(), labs));
        }
        SewerLayout layout = new SewerLayout(new SewerLayout.Spec(cfg.floorY, cfg.halfWidth, cfg.ceilingHeight,
                cfg.checkpointXMin, cfg.checkpointXMax, cfg.layoutSeed, cfg.checkpointName, rings));
        layout.build();
        return layout;
    }

    private static String key(Material m) { return "minecraft:" + m.name().toLowerCase(Locale.ROOT); }

    /**
     * Builds (or rebuilds) the whole sewer network and records vein positions in the store. Main thread; takes a
     * few seconds. Anyone inside is moved back to the checkpoint afterwards.
     */
    void generate(UndercroftStore store) {
        World w = loadOrCreate();
        if (w == null) return;
        long t0 = System.currentTimeMillis();
        SewerLayout layout = plan();
        store.veins.clear();
        Map<String, BlockData> cache = new HashMap<>();
        Map<String, Biome> biomes = new HashMap<>();
        Set<String> warned = new HashSet<>();
        int[] count = {0};
        layout.emit(new SewerLayout.Sink() {
            @Override public void block(int x, int y, int z, String data) {
                BlockData bd = cache.computeIfAbsent(data, d -> blockData(d, warned));
                w.getBlockAt(x, y, z).setBlockData(bd, false);
                count[0]++;
            }

            @Override public void sign(int x, int y, int z, String data, List<String> front, List<String> back) {
                Block b = w.getBlockAt(x, y, z);
                b.setBlockData(cache.computeIfAbsent(data, d -> blockData(d, warned)), false);
                if (!(b.getState() instanceof Sign sign)) return;
                write(sign.getSide(Side.FRONT), front);
                write(sign.getSide(Side.BACK), back == null ? front : back);
                sign.setWaxed(true);
                sign.update(true, false);
            }

            @Override public void biome(int x, int y, int z, String biome) {
                Biome b = biomes.computeIfAbsent(biome, id -> {
                    Biome found = RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME).get(NamespacedKey.minecraft(id));
                    if (found == null && warned.add("biome:" + id)) plugin.getLogger().warning("[undercroft] unknown biome " + id);
                    return found;
                });
                if (b != null) w.setBiome(x, y, z, b);
            }

            @Override public void vein(int x, int y, int z, int ring) {
                store.veins.add(new UndercroftStore.Vein(x, y, z, ring));
            }
        });
        store.generated = true;
        store.layout = SewerLayout.VERSION;
        store.save();
        w.setSpawnLocation(checkpointSpawn(w));
        for (Player p : w.getPlayers()) p.teleport(checkpointSpawn(w));
        plugin.getLogger().info("[undercroft] sewer layout built: " + count[0] + " blocks, " + layout.rooms().size()
                + " chambers, " + store.veins.size() + " hot ore blocks in " + (System.currentTimeMillis() - t0) + "ms");
    }

    private static void write(SignSide side, List<String> lines) {
        for (int i = 0; i < 4; i++) side.line(i, i < lines.size() ? Text.mm(lines.get(i)) : Component.empty());
        side.setGlowingText(true);
    }

    /** Block data from a Minecraft string, with fallbacks for names that moved between versions. */
    private BlockData blockData(String data, Set<String> warned) {
        List<String> tries = new ArrayList<>();
        tries.add(data);
        tries.add(data.replace("minecraft:iron_chain", "minecraft:chain"));
        tries.add(data.replace("minecraft:waxed_weathered_lightning_rod", "minecraft:lightning_rod"));
        int bracket = data.indexOf('[');
        if (bracket > 0) tries.add(data.substring(0, bracket));
        for (String t : tries) {
            try {
                return plugin.getServer().createBlockData(t);
            } catch (IllegalArgumentException ignored) {
                // try the next spelling
            }
        }
        if (warned.add(data)) plugin.getLogger().warning("[undercroft] unknown block " + data + ", using air/stone");
        return plugin.getServer().createBlockData(bracket > 0 ? Material.AIR : Material.STONE);
    }

    /** True if a player standing here would be inside the rock (an old layout, or a rebuild while offline). */
    boolean buried(Location loc) {
        if (!isWorld(loc.getWorld())) return false;
        Block feet = loc.getBlock(), head = feet.getRelative(0, 1, 0);
        return feet.getType().isOccluding() || head.getType().isOccluding() || loc.getY() > cfg.floorY + cfg.ceilingHeight
                || loc.getY() < cfg.floorY - 4;
    }

    /** Puts every recorded vein back to its ore block (startup and admin). */
    void regrowAll(UndercroftStore store) {
        World w = world();
        if (w == null) return;
        for (UndercroftStore.Vein v : store.veins) {
            Ring r = cfg.ring(v.ring());
            if (r != null) w.getBlockAt(v.x(), v.y(), v.z()).setType(r.oreBlock(), false);
        }
    }

    /** Empty void world. */
    static final class Empty extends ChunkGenerator {
        private final int spawnY;

        Empty(int spawnY) { this.spawnY = spawnY; }

        @Override public boolean shouldGenerateNoise() { return false; }
        @Override public boolean shouldGenerateSurface() { return false; }
        @Override public boolean shouldGenerateCaves() { return false; }
        @Override public boolean shouldGenerateDecorations() { return false; }
        @Override public boolean shouldGenerateMobs() { return false; }
        @Override public boolean shouldGenerateStructures() { return false; }

        @Override
        public Location getFixedSpawnLocation(@NotNull World world, @NotNull Random random) {
            return new Location(world, 0.5, spawnY, 0.5);
        }
    }
}
