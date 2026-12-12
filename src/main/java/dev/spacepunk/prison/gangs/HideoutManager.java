package dev.spacepunk.prison.gangs;

import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.WarpService;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Crew hideouts: one private room per gang in a void world, on a plot grid. Builds and grows the room, places the
 * stations its upgrades unlock (terminal, stash, booster rig, war table, trophy wall, shuttle pad), keeps outsiders
 * out, and runs the shared Stash Locker. Main thread.
 */
final class HideoutManager implements Listener {
    private final Plugin plugin;
    private final GangManager gangs;
    private GangMenu menu;
    private World world;
    /** gang id -> live shared stash inventory (every viewer sees the same one, so nothing can be duplicated). */
    private final Map<String, Inventory> stashes = new HashMap<>();

    HideoutManager(Plugin plugin, GangManager gangs) {
        this.plugin = plugin;
        this.gangs = gangs;
    }

    void menu(GangMenu menu) { this.menu = menu; }

    private GangsConfig cfg() { return gangs.cfg(); }

    // =====================================================================================
    // World and geometry
    // =====================================================================================

    World world() {
        if (world == null) {
            GangsConfig c = cfg();
            World w = Bukkit.getWorld(c.hideoutWorld);
            if (w == null) {
                w = new WorldCreator(c.hideoutWorld).generator(new VoidGen(c.hideoutFloorY + 1))
                        .environment(World.Environment.NORMAL).generateStructures(false).createWorld();
            }
            if (w != null) {
                w.setDifficulty(Difficulty.PEACEFUL);
                w.setGameRule(org.bukkit.GameRules.SPAWN_MOBS, false);
                w.setGameRule(org.bukkit.GameRules.SPAWN_MONSTERS, false);
                w.setStorm(false);
                w.setThundering(false);
                w.setTime(18000);
            }
            world = w;
        }
        return world;
    }

    boolean isWorld(World w) { return w != null && world != null && w.getUID().equals(world.getUID()); }

    private int cx(int plot) { return (plot % cfg().hideoutGridWidth) * cfg().hideoutSpacing; }

    private int cz(int plot) { return (plot / cfg().hideoutGridWidth) * cfg().hideoutSpacing; }

    /** Plot index under these coordinates, or -1. */
    private int plotAt(int x, int z) {
        GangsConfig c = cfg();
        int gx = Math.floorDiv(x + c.hideoutSpacing / 2, c.hideoutSpacing);
        int gz = Math.floorDiv(z + c.hideoutSpacing / 2, c.hideoutSpacing);
        if (gx < 0 || gx >= c.hideoutGridWidth || gz < 0) return -1;
        return gz * c.hideoutGridWidth + gx;
    }

    /** The gang whose hideout plot holds this location, or null. */
    Gang gangAt(Location loc) {
        if (loc == null || !isWorld(loc.getWorld())) return null;
        int plot = plotAt(loc.getBlockX(), loc.getBlockZ());
        if (plot < 0) return null;
        for (Gang g : gangs.all()) if (g.hideoutPlot != null && g.hideoutPlot == plot) return g;
        return null;
    }

    int level(Gang g) { return g.upgrade("hideout"); }

    boolean has(Gang g) { return g != null && level(g) > 0 && g.hideoutPlot != null; }

    Location spawn(Gang g) {
        int half = cfg().hideoutHalf(Math.max(1, g.hideoutBuilt));
        return new Location(world(), cx(g.hideoutPlot) + 0.5, cfg().hideoutFloorY + 1, cz(g.hideoutPlot) + half - 1.5, 180f, 5f);
    }

    // =====================================================================================
    // Warp and teleport
    // =====================================================================================

    void registerWarp() {
        Services.find(WarpService.class).ifPresent(w -> w.register(new WarpService.Warp("hideout", "<#c8743a>Crew Hideout",
                WarpService.PRIVATE, Material.IRON_DOOR,
                List.of("<gray>Your crew's private den: terminal,", "<gray>stash, booster rig and war table."),
                p -> {
                    Gang g = gangs.gangFor(p.getUniqueId());
                    return has(g) ? spawn(g) : null;
                },
                p -> {
                    Gang g = gangs.gangFor(p.getUniqueId());
                    if (g == null) return "<red>Join a crew first";
                    if (!has(g)) return "<red>Your crew needs the Crew Hideout upgrade";
                    return null;
                })));
    }

    void unregisterWarp() { Services.find(WarpService.class).ifPresent(w -> w.unregister("hideout")); }

    void teleport(Player p) {
        Gang g = gangs.requireGang(p);
        if (g == null) return;
        if (!has(g)) {
            Text.send(p, "<red>Your crew has no hideout yet. <gray>Buy the <white>Crew Hideout</white> upgrade (gang level "
                    + cfg().minGangLevel("hideout") + ").");
            return;
        }
        if (g.hideoutBuilt != level(g)) build(g);
        Services.find(WarpService.class).ifPresentOrElse(w -> w.warp(p, "hideout"), () -> p.teleport(spawn(g)));
    }

    // =====================================================================================
    // Building
    // =====================================================================================

    /** Gives the gang a plot if needed and (re)builds its room for the current upgrade levels. */
    void build(Gang g) {
        int lvl = level(g);
        if (lvl <= 0) return;
        if (g.hideoutPlot == null) {
            g.hideoutPlot = gangs.allocateHideoutPlot();
            gangs.markDirty();
        }
        World w = world();
        if (w == null) return;
        int plot = g.hideoutPlot;
        int half = cfg().hideoutHalf(Math.max(lvl, g.hideoutBuilt)) + 2;
        int cx = cx(plot), cz = cz(plot);
        List<CompletableFuture<Chunk>> loads = new ArrayList<>();
        for (int x = (cx - half) >> 4; x <= (cx + half) >> 4; x++) {
            for (int z = (cz - half) >> 4; z <= (cz + half) >> 4; z++) loads.add(w.getChunkAtAsync(x, z));
        }
        CompletableFuture.allOf(loads.toArray(CompletableFuture[]::new)).whenComplete((v, err) ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (gangs.byId(g.id) != g) return;
                    try {
                        buildNow(g);
                    } catch (Exception e) {
                        plugin.getLogger().warning("Could not build hideout for " + g.name + ": " + e);
                    }
                }));
    }

    /** Refreshes stations (after an upgrade or a war win) without waiting for chunks if they're loaded. */
    void refresh(Gang g) {
        if (!has(g)) return;
        if (g.hideoutBuilt != level(g)) { build(g); return; }
        World w = world();
        if (w != null && w.isChunkLoaded(cx(g.hideoutPlot) >> 4, cz(g.hideoutPlot) >> 4)) placeStations(g);
        else build(g);
    }

    private void buildNow(Gang g) {
        World w = world();
        GangsConfig c = cfg();
        int lvl = level(g);
        int prev = Math.max(lvl, g.hideoutBuilt);
        int cx = cx(g.hideoutPlot), cz = cz(g.hideoutPlot), fy = c.hideoutFloorY;
        int half = c.hideoutHalf(lvl), height = c.hideoutHeight(lvl);

        // Clear the old shell (it may have been bigger after a staff reset).
        int ch = c.hideoutHalf(prev) + 1, chh = c.hideoutHeight(prev) + 1;
        for (int x = cx - ch; x <= cx + ch; x++) for (int z = cz - ch; z <= cz + ch; z++) for (int y = fy; y <= fy + chh; y++) {
            Block b = w.getBlockAt(x, y, z);
            if (b.getType() != Material.AIR) b.setType(Material.AIR, false);
        }

        Random rnd = new Random(g.id.hashCode());
        int h1 = half + 1;
        for (int x = cx - h1; x <= cx + h1; x++) {
            for (int z = cz - h1; z <= cz + h1; z++) {
                int dx = x - cx, dz = z - cz;
                boolean edgeX = Math.abs(dx) == h1, edgeZ = Math.abs(dz) == h1;
                // Floor: deepslate tiles with copper grates on a grid.
                Material floor;
                if (edgeX || edgeZ) floor = Material.POLISHED_BLACKSTONE_BRICKS;
                else if (Math.floorMod(dx, 4) == 0 && Math.floorMod(dz, 4) == 0) floor = Material.WAXED_OXIDIZED_COPPER_GRATE;
                else floor = rnd.nextInt(9) == 0 ? Material.CRACKED_DEEPSLATE_TILES : ((dx + dz) % 2 == 0 ? Material.DEEPSLATE_TILES : Material.POLISHED_DEEPSLATE);
                w.getBlockAt(x, fy, z).setType(floor, false);
                // Ceiling: dark plates with froglights.
                Material ceil = !edgeX && !edgeZ && Math.floorMod(dx, 4) == 2 && Math.floorMod(dz, 4) == 2
                        ? Material.OCHRE_FROGLIGHT : Material.POLISHED_DEEPSLATE;
                w.getBlockAt(x, fy + height + 1, z).setType(ceil, false);
                if (!edgeX && !edgeZ) continue;
                // Walls: tiles, a copper band, barred portholes into the void.
                for (int y = fy + 1; y <= fy + height; y++) {
                    int dy = y - fy;
                    boolean corner = edgeX && edgeZ;
                    int along = edgeX ? dz : dx;
                    Material wall;
                    if (corner) wall = Material.POLISHED_BLACKSTONE_BRICKS;
                    else if (dy == 1) wall = Material.WAXED_EXPOSED_CUT_COPPER;
                    else if ((dy == 3 || dy == 4) && Math.floorMod(along, 5) == 0 && Math.abs(along) < half - 1) wall = Material.TINTED_GLASS;
                    else if (Math.floorMod(along, 5) == 0) wall = Material.POLISHED_BLACKSTONE_BRICKS;
                    else wall = rnd.nextInt(7) == 0 ? Material.CRACKED_DEEPSLATE_TILES : Material.DEEPSLATE_TILES;
                    w.getBlockAt(x, y, z).setType(wall, false);
                }
            }
        }
        // Grate pipes in the corners from level 2, a central cage of bars at level 3.
        if (lvl >= 2) {
            for (int sx : new int[]{-1, 1}) for (int sz : new int[]{-1, 1}) {
                for (int y = fy + 1; y <= fy + height; y++) w.getBlockAt(cx + sx * half, y, cz + sz * half).setType(Material.WAXED_COPPER_GRATE, false);
            }
        }
        if (lvl >= 3) {
            for (int x = cx - 1; x <= cx + 1; x++) for (int z = cz - 1; z <= cz + 1; z++) {
                w.getBlockAt(x, fy, z).setType(Material.SMOOTH_BASALT, false);
            }
            w.getBlockAt(cx, fy + 1, cz).setType(Material.ANVIL, false);
        }
        g.hideoutBuilt = lvl;
        gangs.markDirty();
        placeStations(g);
    }

    /** Stations along the north wall, the shuttle pad by the door, trophies on the east wall. */
    private void placeStations(Gang g) {
        World w = world();
        GangsConfig c = cfg();
        int lvl = Math.max(1, g.hideoutBuilt);
        int cx = cx(g.hideoutPlot), cz = cz(g.hideoutPlot), fy = c.hideoutFloorY;
        int half = c.hideoutHalf(lvl);
        int north = cz - half;
        station(w.getBlockAt(cx, fy + 1, north), Material.LECTERN, BlockFace.SOUTH);
        station(w.getBlockAt(cx - 3, fy + 1, north), g.upgrade("stash") > 0 ? Material.BARREL : Material.AIR, BlockFace.SOUTH);
        station(w.getBlockAt(cx + 3, fy + 1, north), g.upgrade("rig") > 0 ? Material.BREWING_STAND : Material.AIR, null);
        station(w.getBlockAt(cx - 6, fy + 1, north), g.upgrade("war_room") > 0 ? Material.CARTOGRAPHY_TABLE : Material.AIR, null);
        station(w.getBlockAt(cx, fy + 1, cz + half), Material.LODESTONE, null);
        // Lamps over the stations.
        for (int x : new int[]{cx - 6, cx - 3, cx, cx + 3}) w.getBlockAt(x, fy + c.hideoutHeight(lvl), north).setType(Material.SEA_LANTERN, false);
        // Trophy wall: one banner per war won (up to 2 x half).
        int east = cx + half;
        int slots = Math.max(1, half - 1);
        int won = Math.min(g.warsWon, slots * 2 + 1);
        int k = 0;
        for (int dz = -slots; dz <= slots; dz++) {
            Block b = w.getBlockAt(east, fy + 3, cz + dz);
            station(b, k < won ? Material.RED_WALL_BANNER : Material.AIR, BlockFace.WEST);
            k++;
        }
    }

    private static void station(Block b, Material m, BlockFace facing) {
        if (b.getType() == m) return;
        BlockData data = m.createBlockData();
        if (facing != null && data instanceof Directional d && d.getFaces().contains(facing)) d.setFacing(facing);
        b.setBlockData(data, false);
    }

    /** Builds hideouts that are bought but not built yet (startup, after a staff reset). */
    void buildMissing() {
        for (Gang g : gangs.all()) if (level(g) > 0 && (g.hideoutPlot == null || g.hideoutBuilt != level(g))) build(g);
    }

    // =====================================================================================
    // Keeping outsiders out (runs every 2 seconds)
    // =====================================================================================

    void tick() {
        if (world == null) return;
        for (Player p : world.getPlayers()) {
            if (p.getGameMode() == GameMode.SPECTATOR || p.hasPermission("spacepunk.admin")) continue;
            Gang mine = gangs.gangFor(p.getUniqueId());
            Gang here = gangAt(p.getLocation());
            if (mine == null || here != mine || !has(mine)) {
                eject(p, "<gray>You're not crew here. Back to the station.");
                continue;
            }
            if (p.getLocation().getY() < cfg().hideoutFloorY - 8) p.teleport(spawn(mine));
        }
    }

    private void eject(Player p, String msg) {
        Text.send(p, msg);
        Services.find(WarpService.class).ifPresentOrElse(w -> w.sendToHub(p), () -> p.teleport(Bukkit.getWorlds().get(0).getSpawnLocation()));
    }

    /** Called when someone leaves or is kicked: out of the hideout if they're in it. */
    void evict(UUID id, Gang g) {
        Player p = Bukkit.getPlayer(id);
        if (p != null && isWorld(p.getWorld()) && gangAt(p.getLocation()) == g) eject(p, "<gray>You're no longer crew. Back to the station.");
        if (p != null && p.getOpenInventory().getTopInventory().getHolder() instanceof StashHolder sh && sh.gangId.equals(g.id)) p.closeInventory();
    }

    /** Disband: everyone out, stash closed and dropped (its items are lost with the gang). */
    void onDisband(Gang g) {
        Inventory inv = stashes.remove(g.id);
        if (inv != null) for (var v : new ArrayList<>(inv.getViewers())) v.closeInventory();
        if (world == null || g.hideoutPlot == null) return;
        for (Player p : world.getPlayers()) {
            if (gangAt(p.getLocation()) == g) eject(p, "<gray>The crew was disbanded. Back to the station.");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (!isWorld(p.getWorld())) return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline() || !isWorld(p.getWorld())) return;
            Gang mine = gangs.gangFor(p.getUniqueId());
            if (mine == null || gangAt(p.getLocation()) != mine) eject(p, "<gray>You're not crew there anymore.");
        }, 40L);
    }

    // =====================================================================================
    // Stations
    // =====================================================================================

    /** Right-clicks on hideout stations. Map protection already cancels the vanilla use, so this ignores that. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getHand() != EquipmentSlot.HAND || e.getClickedBlock() == null) return;
        Block b = e.getClickedBlock();
        if (!isWorld(b.getWorld())) return;
        Gang g = gangAt(b.getLocation());
        if (g == null) return;
        Player p = e.getPlayer();
        Material m = b.getType();
        if (m != Material.LECTERN && m != Material.BARREL && m != Material.BREWING_STAND && m != Material.CARTOGRAPHY_TABLE && m != Material.LODESTONE) return;
        e.setCancelled(true);
        if (g.member(p.getUniqueId()) == null) return;
        switch (m) {
            case LECTERN -> menu.open(p);
            case BARREL -> openStash(p);
            case BREWING_STAND -> menu.openBoosters(p);
            case CARTOGRAPHY_TABLE -> menu.openWars(p);
            case LODESTONE -> {
                p.playSound(p.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.6f, 1.4f);
                Services.find(WarpService.class).ifPresent(w -> w.sendToHub(p));
            }
            default -> {}
        }
    }

    // =====================================================================================
    // Stash Locker
    // =====================================================================================

    static final class StashHolder implements InventoryHolder {
        final String gangId;
        Inventory inventory;

        StashHolder(String gangId) { this.gangId = gangId; }

        @Override public @NotNull Inventory getInventory() { return inventory; }
    }

    void openStash(Player p) {
        Gang g = gangs.requireGang(p);
        if (g == null) return;
        int rows = cfg().stashRows(g);
        if (rows <= 0) { Text.send(p, "<red>Your crew needs the <white>Stash Locker</white> upgrade."); return; }
        if (!isWorld(p.getWorld()) || gangAt(p.getLocation()) != g) {
            Text.send(p, "<red>The Stash Locker is in your hideout. <gray>/gang hideout");
            return;
        }
        Gang.Member m = g.member(p.getUniqueId());
        if (m == null || !m.rank.atLeast(cfg().rankStash)) {
            Text.send(p, "<red>You need to be " + cfg().rankStash.display + " or higher to open the stash.");
            return;
        }
        p.openInventory(stash(g));
        p.playSound(p.getLocation(), Sound.BLOCK_BARREL_OPEN, 0.7f, 0.9f);
    }

    private Inventory stash(Gang g) {
        int size = cfg().stashRows(g) * 9;
        Inventory inv = stashes.get(g.id);
        if (inv != null && inv.getSize() == size) return inv;
        if (inv != null) {
            // The stash grew (or shrank after a config change): save, close viewers, reopen bigger.
            writeBack(g, inv);
            for (var v : new ArrayList<>(inv.getViewers())) v.closeInventory();
        }
        StashHolder h = new StashHolder(g.id);
        h.inventory = Bukkit.createInventory(h, size, Text.mm("<#3a3028>STASH LOCKER · " + g.tag));
        for (int i = 0; i < Math.min(size, g.stash.size()); i++) {
            ItemStack it = decode(g.stash.get(i));
            if (it != null) h.inventory.setItem(i, it);
        }
        stashes.put(g.id, h.inventory);
        return h.inventory;
    }

    /** Slots beyond the current size (after a config shrink) are kept in the data, never deleted. */
    private void writeBack(Gang g, Inventory inv) {
        List<String> out = new ArrayList<>(g.stash);
        while (out.size() < inv.getSize()) out.add(null);
        for (int i = 0; i < inv.getSize(); i++) out.set(i, encode(inv.getItem(i)));
        while (!out.isEmpty() && out.get(out.size() - 1) == null) out.remove(out.size() - 1);
        g.stash = out;
        gangs.markDirty();
    }

    /** Writes every open stash into the gang data (before each save). */
    void flush() {
        for (Map.Entry<String, Inventory> e : stashes.entrySet()) {
            Gang g = gangs.byId(e.getKey());
            if (g != null && !e.getValue().getViewers().isEmpty()) writeBack(g, e.getValue());
        }
    }

    void shutdown() {
        for (Map.Entry<String, Inventory> e : stashes.entrySet()) {
            Gang g = gangs.byId(e.getKey());
            for (var v : new ArrayList<>(e.getValue().getViewers())) v.closeInventory();
            if (g != null) writeBack(g, e.getValue());
        }
        stashes.clear();
    }

    /** After a stash upgrade: reopen at the new size next time. */
    void stashResized(Gang g) {
        Inventory inv = stashes.remove(g.id);
        if (inv == null) return;
        writeBack(g, inv);
        for (var v : new ArrayList<>(inv.getViewers())) v.closeInventory();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getInventory().getHolder() instanceof StashHolder h)) return;
        Gang g = gangs.byId(h.gangId);
        if (g != null) writeBack(g, e.getInventory());
        if (e.getPlayer() instanceof Player p) p.playSound(p.getLocation(), Sound.BLOCK_BARREL_CLOSE, 0.7f, 0.9f);
    }

    /** Kicked mid-click, or the gang went away: block the move. */
    @EventHandler(priority = EventPriority.LOW)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof StashHolder h)) return;
        Gang g = gangs.byId(h.gangId);
        if (g == null || g.member(e.getWhoClicked().getUniqueId()) == null) {
            e.setCancelled(true);
            Bukkit.getScheduler().runTask(plugin, () -> e.getWhoClicked().closeInventory());
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof StashHolder h)) return;
        Gang g = gangs.byId(h.gangId);
        if (g == null || g.member(e.getWhoClicked().getUniqueId()) == null) e.setCancelled(true);
    }

    private static String encode(ItemStack it) {
        if (it == null || it.getType().isAir() || it.getAmount() <= 0) return null;
        return Base64.getEncoder().encodeToString(it.serializeAsBytes());
    }

    private ItemStack decode(String s) {
        if (s == null || s.isEmpty()) return null;
        try {
            return ItemStack.deserializeBytes(Base64.getDecoder().decode(s));
        } catch (Exception e) {
            plugin.getLogger().warning("Could not read a gang stash item: " + e.getMessage());
            return null;
        }
    }

    /** Empty world generator. */
    private static final class VoidGen extends ChunkGenerator {
        private final int spawnY;

        VoidGen(int spawnY) { this.spawnY = spawnY; }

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
