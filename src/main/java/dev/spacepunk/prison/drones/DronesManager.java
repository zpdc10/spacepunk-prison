package dev.spacepunk.prison.drones;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.DroneService;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.HudService;
import dev.spacepunk.prison.api.MineService;
import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.ProfileService;
import dev.spacepunk.prison.api.ProgressionService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.data.PlayerProfile;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Owns drone ownership/levels, the follower displays, the borer's zaps and the bonus math. */
final class DronesManager implements DroneService {
    static final String DATA_KEY = "drones";
    static final String ENTITY_TAG = "spacepunk_drone";
    private static final Gson GSON = new Gson();

    private final SpacepunkPrison plugin;
    private DronesConfig cfg;
    private final Map<UUID, DroneData> players = new HashMap<>();
    private final Map<UUID, ItemDisplay> displays = new HashMap<>();
    private final Map<UUID, Long> nextZap = new HashMap<>();
    private final Map<UUID, Double> siphonCarry = new HashMap<>();
    private long tick;

    DronesManager(SpacepunkPrison plugin, DronesConfig cfg) {
        this.plugin = plugin;
        this.cfg = cfg;
    }

    DronesConfig cfg() { return cfg; }

    void config(DronesConfig cfg) {
        this.cfg = cfg;
        for (UUID id : new ArrayList<>(displays.keySet())) despawn(id);
    }

    // ------------------------------------------------------------------ players

    void load(UUID id, PlayerProfile profile) {
        DroneData d = null;
        String json = profile.moduleData(DATA_KEY);
        if (json != null) {
            try {
                d = GSON.fromJson(json, DroneData.class);
            } catch (JsonSyntaxException e) {
                profile.moduleData(DATA_KEY + "_corrupt", json);
                plugin.getLogger().warning("[drones] bad data for " + id + ", starting fresh");
            }
        }
        players.put(id, d == null ? new DroneData() : d.fix());
    }

    void unload(UUID id) {
        despawn(id);
        players.remove(id);
        nextZap.remove(id);
        siphonCarry.remove(id);
    }

    DroneData data(UUID id) { return players.get(id); }

    void save(UUID id) {
        DroneData d = players.get(id);
        if (d == null) return;
        Services.find(ProfileService.class).flatMap(ps -> ps.get(id)).ifPresent(prof -> {
            prof.deferModule(DATA_KEY, () -> GSON.toJson(d));
            Services.get(ProfileService.class).markDirty(id);
        });
    }

    /** The deployed drone's definition and state, or null. */
    private DroneData.Drone deployedDrone(UUID id) {
        DroneData d = players.get(id);
        if (d == null || d.deployed == null || !cfg.drones.containsKey(d.deployed)) return null;
        return d.drones.get(d.deployed);
    }

    private DronesConfig.DroneDef deployedDef(UUID id) {
        DroneData d = players.get(id);
        return d == null || d.deployed == null ? null : cfg.drones.get(d.deployed);
    }

    // ------------------------------------------------------------------ DroneService

    @Override
    public Optional<String> deployed(UUID player) {
        return deployedDrone(player) == null ? Optional.empty() : Optional.of(players.get(player).deployed);
    }

    @Override
    public int level(UUID player, String droneId) {
        DroneData d = players.get(player);
        DroneData.Drone dr = d == null ? null : d.drones.get(droneId);
        return dr == null ? 0 : dr.level;
    }

    @Override
    public int highestLevel(UUID player) {
        DroneData d = players.get(player);
        if (d == null) return 0;
        int best = 0;
        for (DroneData.Drone dr : d.drones.values()) best = Math.max(best, dr.level);
        return best;
    }

    @Override
    public double bonus(UUID player, String stat) {
        DroneData.Drone dr = deployedDrone(player);
        DronesConfig.DroneDef def = deployedDef(player);
        if (dr == null || def == null || !def.stat().equals(stat)) return 0;
        return def.perLevel() * dr.level;
    }

    /** Bonus of a drone at a level, for menus. */
    static String bonusText(DronesConfig.DroneDef def, int level) {
        double b = def.perLevel() * level;
        return switch (def.stat()) {
            case SELL -> "+" + pct(b) + " ore sell price";
            case TOKENS -> "+" + pct(b) + " Token finds";
            case SCRAP -> pct(b) + " extra scrap roll per block";
            case SCALES -> pct(Math.min(1, b)) + " chance per fish for 1-3 Scales";
            case BORE -> "zaps a block every " + fmt(zapInterval(def, level)) + "s in mines";
            default -> "";
        };
    }

    static double zapInterval(DronesConfig.DroneDef def, int level) {
        return Math.max(def.minInterval(), def.baseInterval() - def.perLevel() * level);
    }

    private static String pct(double f) { return fmt(f * 100) + "%"; }

    private static String fmt(double v) {
        return v == Math.floor(v) ? String.valueOf((long) v) : String.format(java.util.Locale.ROOT, "%.1f", v);
    }

    @Override
    public void giveXp(Player player, long xp, String reason) { addXp(player, xp); }

    @Override
    public boolean grant(UUID player, String droneId) {
        DroneData d = players.get(player);
        if (d == null || !cfg.drones.containsKey(droneId) || d.drones.containsKey(droneId)) return false;
        d.drones.put(droneId, new DroneData.Drone());
        if (d.deployed == null) d.deployed = droneId;
        save(player);
        Player p = Bukkit.getPlayer(player);
        if (p != null) Text.send(p, "<#3cd2dc>⚙ New drone: " + cfg.drones.get(droneId).name() + "<gray>. Manage it with <white>/drone</white>.");
        return true;
    }

    // ------------------------------------------------------------------ actions

    /** Null when the player may buy it, otherwise a MiniMessage reason. */
    String buyBlocker(Player p, DronesConfig.DroneDef def) {
        DroneData d = players.get(p.getUniqueId());
        if (d == null) return "<red>Profile loading";
        if (d.drones.containsKey(def.id())) return "<green>Owned";
        Optional<ProgressionService> prog = Services.find(ProgressionService.class);
        if (prog.isPresent() && def.minGrade() > 0 && prog.get().prestige(p.getUniqueId()) == 0
                && prog.get().grade(p.getUniqueId()) < def.minGrade()) return "<red>Needs Grade " + def.minGrade();
        return null;
    }

    boolean buy(Player p, String droneId) {
        DronesConfig.DroneDef def = cfg.drones.get(droneId);
        if (def == null) return false;
        String block = buyBlocker(p, def);
        if (block != null) { Text.send(p, block); return false; }
        if (!pay(p, def.tokens(), def.shards(), "drones:buy")) return false;
        DroneData d = players.get(p.getUniqueId());
        d.drones.put(droneId, new DroneData.Drone());
        save(p.getUniqueId());
        Text.send(p, "<#3cd2dc>⚙ " + def.name() + " <gray>assembled. It's yours.");
        p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.6f, 1.6f);
        deploy(p, droneId);
        return true;
    }

    private boolean pay(Player p, long tokens, long shards, String reason) {
        EconomyService eco = Services.get(EconomyService.class);
        UUID id = p.getUniqueId();
        if (eco.balance(id, Currency.TOKENS) < tokens || eco.balance(id, Currency.SHARDS) < shards) {
            List<String> need = new ArrayList<>();
            if (tokens > 0) need.add(eco.format(Currency.TOKENS, tokens));
            if (shards > 0) need.add(eco.format(Currency.SHARDS, shards));
            Text.send(p, "<red>You need " + String.join(" <red>and ", need) + "<red>.");
            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 0.6f);
            return false;
        }
        if (tokens > 0 && !eco.take(id, Currency.TOKENS, tokens, reason)) return false;
        if (shards > 0 && !eco.take(id, Currency.SHARDS, shards, reason)) {
            if (tokens > 0) eco.give(id, Currency.TOKENS, tokens, reason + ":refund");
            return false;
        }
        return true;
    }

    /** Next mark's upgrade, or null at max mark. */
    DronesConfig.Mark nextMark(DroneData.Drone dr) {
        return dr.mark >= cfg.maxMark() ? null : cfg.marks.get(dr.mark);
    }

    boolean upgradeMark(Player p, String droneId) {
        DroneData d = players.get(p.getUniqueId());
        DroneData.Drone dr = d == null ? null : d.drones.get(droneId);
        DronesConfig.DroneDef def = cfg.drones.get(droneId);
        if (dr == null || def == null) return false;
        DronesConfig.Mark next = nextMark(dr);
        if (next == null) { Text.send(p, "<gray>Already at the highest mark."); return false; }
        if (dr.level < cfg.cap(dr.mark)) {
            Text.send(p, "<red>Reach level " + cfg.cap(dr.mark) + " first.");
            return false;
        }
        if (!pay(p, next.tokens(), next.shards(), "drones:mark")) return false;
        dr.mark++;
        save(p.getUniqueId());
        Text.send(p, "<#3cd2dc>⚙ " + def.name() + " <gray>upgraded to <white>Mk " + roman(dr.mark)
                + "</white>. Level cap <white>" + cfg.cap(dr.mark) + "</white>.");
        p.playSound(p.getLocation(), Sound.BLOCK_SMITHING_TABLE_USE, 0.8f, 1.2f);
        return true;
    }

    void deploy(Player p, String droneId) {
        DroneData d = players.get(p.getUniqueId());
        if (d == null || !d.drones.containsKey(droneId)) return;
        d.deployed = droneId;
        save(p.getUniqueId());
        despawn(p.getUniqueId());
        nextZap.remove(p.getUniqueId());
        p.playSound(p.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.5f, 1.8f);
        updateSidebar(p);
    }

    void recall(Player p) {
        DroneData d = players.get(p.getUniqueId());
        if (d == null) return;
        d.deployed = null;
        save(p.getUniqueId());
        despawn(p.getUniqueId());
        p.playSound(p.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.5f, 1.8f);
        updateSidebar(p);
    }

    void toggleHidden(Player p) {
        DroneData d = players.get(p.getUniqueId());
        if (d == null) return;
        d.hidden = !d.hidden;
        save(p.getUniqueId());
        despawn(p.getUniqueId());
        Text.send(p, d.hidden ? "<gray>Your drone is now <white>invisible</white> (it still works)." : "<gray>Your drone is <white>visible</white> again.");
    }

    // ------------------------------------------------------------------ XP

    void onObjective(Player p, String type, long amount) {
        Double per = cfg.xp.get(type);
        if (per == null || per <= 0 || amount <= 0) return;
        DronesConfig.DroneDef def = deployedDef(p.getUniqueId());
        if (def == null) return;
        double xp = per * amount * (type.equals(def.favored()) ? 1.5 : 1.0);
        addXp(p, xp);
    }

    void addXp(Player p, double xp) {
        DroneData d = players.get(p.getUniqueId());
        DroneData.Drone dr = deployedDrone(p.getUniqueId());
        DronesConfig.DroneDef def = deployedDef(p.getUniqueId());
        if (dr == null || def == null || xp <= 0) return;
        int cap = cfg.cap(dr.mark);
        if (dr.level >= cap) return;
        dr.xp += xp;
        boolean leveled = false;
        while (dr.level < cap && dr.xp >= cfg.xpFor(dr.level)) {
            dr.xp -= cfg.xpFor(dr.level);
            dr.level++;
            leveled = true;
        }
        if (dr.level >= cap) dr.xp = 0;
        save(p.getUniqueId());
        if (leveled) {
            Services.find(HudService.class).ifPresentOrElse(
                    h -> h.flash(p, "<#3cd2dc>⚙ " + def.name() + " <white>Lv " + dr.level),
                    () -> p.sendActionBar(Text.mm("<#3cd2dc>⚙ " + def.name() + " <white>Lv " + dr.level)));
            Text.send(p, "<#3cd2dc>⚙ " + def.name() + " <gray>reached <white>level " + dr.level + "</white>: <white>"
                    + bonusText(def, dr.level) + (dr.level >= cap && nextMark(dr) != null
                    ? "</white>. <#e0b354>Level cap: upgrade its mark in /drone." : "</white>."));
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.5f, 1.8f);
            Objectives.report(p, ObjectiveTypes.DRONE_LEVEL, dr.level, "drone:" + d.deployed);
            updateSidebar(p);
        }
    }

    double progress(DroneData.Drone dr) {
        if (dr.level >= cfg.cap(dr.mark)) return 1.0;
        return Math.max(0, Math.min(1, dr.xp / cfg.xpFor(dr.level)));
    }

    void updateSidebar(Player p) {
        Optional<HudService> hud = Services.find(HudService.class);
        if (hud.isEmpty()) return;
        DroneData.Drone dr = deployedDrone(p.getUniqueId());
        DronesConfig.DroneDef def = deployedDef(p.getUniqueId());
        if (dr == null || def == null) { hud.get().sidebarSection(p, "drone", null); return; }
        hud.get().sidebarSection(p, "drone", List.of("<#3cd2dc>⚙ <gray>Drone <white>Lv " + dr.level
                + "</white> <dark_gray>" + Math.round(progress(dr) * 100) + "%"));
    }

    // ------------------------------------------------------------------ bonuses

    void onTokenGain(Player p, long gained, String reason) {
        if (!cfg.siphonReasons.contains(reason)) return;
        double b = bonus(p.getUniqueId(), TOKENS);
        if (b <= 0) return;
        double total = siphonCarry.getOrDefault(p.getUniqueId(), 0.0) + gained * b;
        long whole = (long) Math.floor(total);
        siphonCarry.put(p.getUniqueId(), total - whole);
        if (whole > 0) Services.get(EconomyService.class).give(p.getUniqueId(), Currency.TOKENS, whole, "drone:siphon");
    }

    void onFish(Player p, String kind) {
        if (!"fish".equals(kind)) return;
        double chance = Math.min(1, bonus(p.getUniqueId(), SCALES));
        if (chance <= 0 || ThreadLocalRandom.current().nextDouble() >= chance) return;
        long n = ThreadLocalRandom.current().nextLong(1, 4);
        Services.find(dev.spacepunk.prison.api.FishingService.class).ifPresent(f -> {
            f.giveScales(p.getUniqueId(), n, "drone:trawler");
            Services.find(HudService.class).ifPresent(h -> h.flash(p, "<#3cd2dc>⚙ Trawler <gray>+" + n + " Scales"));
        });
    }

    void onHandBreak(Player p) {
        double b = bonus(p.getUniqueId(), SCRAP);
        if (b <= 0) return;
        Services.find(dev.spacepunk.prison.api.ScrapService.class)
                .ifPresent(s -> s.roll(p, dev.spacepunk.prison.api.ScrapService.MINING, 1, b));
    }

    // ------------------------------------------------------------------ follower + borer

    void tick() {
        tick++;
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID id = p.getUniqueId();
            DroneData d = players.get(id);
            DroneData.Drone dr = deployedDrone(id);
            if (d == null || dr == null || d.hidden || p.isDead() || !p.isValid()
                    || p.getGameMode() == org.bukkit.GameMode.SPECTATOR) {
                despawn(id);
                if (dr != null) borer(p, dr);
                continue;
            }
            Location target = followPoint(p);
            ItemDisplay disp = displays.get(id);
            if (disp == null || !disp.isValid() || disp.getWorld() != p.getWorld()
                    || disp.getLocation().distanceSquared(target) > 64) {
                despawn(id);
                disp = spawn(p, target, d.deployed);
                displays.put(id, disp);
            } else {
                disp.teleport(target);
            }
            borer(p, dr);
        }
    }

    private Location followPoint(Player p) {
        Location l = p.getLocation();
        double yaw = Math.toRadians(l.getYaw());
        // Behind the right shoulder: right = (-cos, -sin) in Minecraft's yaw convention, back = (sin, -cos).
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double bx = Math.sin(yaw), bz = -Math.cos(yaw);
        double bob = Math.sin((tick + (p.getEntityId() % 20)) * 0.25) * 0.08;
        Location at = l.clone().add(rx * 0.75 + bx * 0.45, 1.95 + bob, rz * 0.75 + bz * 0.45);
        at.setYaw(l.getYaw());
        at.setPitch(0);
        return at;
    }

    private ItemDisplay spawn(Player p, Location at, String droneId) {
        ItemStack item = droneItem(droneId);
        float s = cfg.scale;
        return at.getWorld().spawn(at, ItemDisplay.class, e -> {
            e.setItemStack(item);
            e.setPersistent(false);
            e.addScoreboardTag(ENTITY_TAG);
            e.setBillboard(Display.Billboard.CENTER);
            e.setTeleportDuration(Math.min(59, cfg.updateTicks + 1));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(s, s, s), new AxisAngle4f()));
            e.setViewRange(0.6f);
            e.setShadowRadius(0);
        });
    }

    ItemStack droneItem(String droneId) {
        ItemStack it = new ItemStack(Material.IRON_NUGGET);
        ItemMeta meta = it.getItemMeta();
        DronesConfig.DroneDef def = cfg.drones.get(droneId);
        meta.displayName(Text.item(def == null ? droneId : def.name()));
        if (cfg.useItemModels) meta.setItemModel(new NamespacedKey("spacepunk", "drone/" + droneId));
        it.setItemMeta(meta);
        return it;
    }

    void despawn(UUID id) {
        ItemDisplay d = displays.remove(id);
        if (d != null && d.isValid()) d.remove();
    }

    void despawnAll() {
        for (UUID id : new ArrayList<>(displays.keySet())) despawn(id);
    }

    /** Removes drone displays left over from a crash or reload. */
    void cleanupStray() {
        for (World w : Bukkit.getWorlds()) {
            for (Entity e : w.getEntitiesByClass(ItemDisplay.class)) if (e.getScoreboardTags().contains(ENTITY_TAG)) e.remove();
        }
    }

    private void borer(Player p, DroneData.Drone dr) {
        DronesConfig.DroneDef def = deployedDef(p.getUniqueId());
        if (def == null || !BORE.equals(def.stat())) return;
        Optional<MineService> mines = Services.find(MineService.class);
        if (mines.isEmpty()) return;
        long now = System.currentTimeMillis();
        Long next = nextZap.get(p.getUniqueId());
        if (next != null && now < next) return;
        nextZap.put(p.getUniqueId(), now + Math.round(zapInterval(def, dr.level) * 1000));
        if (next == null) return; // first tick after deploy/join: just start the timer
        Block feet = p.getLocation().getBlock();
        int r = Math.max(1, def.radius());
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        for (int attempt = 0; attempt < 12; attempt++) {
            Block b = feet.getRelative(rnd.nextInt(-r, r + 1), rnd.nextInt(-1, 3), rnd.nextInt(-r, r + 1));
            if (b.getType().isAir() || mines.get().mineAt(b).isEmpty()) continue;
            Location from = followPoint(p);
            Location to = b.getLocation().add(0.5, 0.5, 0.5);
            beam(p.getWorld(), from, to);
            p.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, to, 8, 0.25, 0.25, 0.25, 0.05);
            p.getWorld().playSound(to, Sound.BLOCK_BEACON_DEACTIVATE, 0.25f, 2.0f);
            mines.get().breakBlocks(p, List.of(b), MineService.BreakCause.MODULE);
            return;
        }
    }

    private static void beam(World w, Location from, Location to) {
        Vector dir = to.toVector().subtract(from.toVector());
        double len = dir.length();
        if (len < 0.01) return;
        dir.multiply(1 / len);
        Particle.DustOptions red = new Particle.DustOptions(org.bukkit.Color.fromRGB(0xFF5A3C), 0.6f);
        for (double t = 0; t < len; t += 0.25) {
            w.spawnParticle(Particle.DUST, from.clone().add(dir.clone().multiply(t)), 1, 0, 0, 0, 0, red);
        }
    }

    static String roman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(n);
        };
    }
}
