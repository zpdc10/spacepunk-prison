package dev.spacepunk.prison.cosmetics;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.api.CosmeticsService;
import dev.spacepunk.prison.api.DrillService;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.GangService;
import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.ProfileService;
import dev.spacepunk.prison.api.ProgressionService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.data.PlayerProfile;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Owns cosmetic definitions, who owns/equips what, the boutique purchase rules, chat titles and trails. */
final class CosmeticsManager implements CosmeticsService {
    static final String DATA_KEY = "cosmetics";
    private static final Gson GSON = new Gson();

    private final SpacepunkPrison plugin;
    private CosmeticsConfig cfg;
    /** Cosmetics other modules defined in code; kept across config reloads. */
    private final Map<String, Definition> defined = new LinkedHashMap<>();
    /** Read from the async chat thread too, so concurrent. */
    private final Map<UUID, PlayerCosmetics> players = new ConcurrentHashMap<>();
    private final Map<String, Trail> trails = new HashMap<>();
    private final Map<UUID, Location> lastPos = new HashMap<>();
    private CosmeticsMenu menu;
    private long tick;

    CosmeticsManager(SpacepunkPrison plugin, CosmeticsConfig cfg) {
        this.plugin = plugin;
        config(cfg);
    }

    void config(CosmeticsConfig cfg) {
        this.cfg = cfg;
        trails.clear();
    }

    CosmeticsConfig cfg() { return cfg; }
    void menu(CosmeticsMenu menu) { this.menu = menu; }

    // ------------------------------------------------------------------ definitions

    @Override
    public void define(Definition d) {
        if (d == null || d.id() == null || d.kind() == null) return;
        defined.put(d.id().toLowerCase(Locale.ROOT), d);
        trails.remove(d.id());
    }

    @Override
    public Optional<Definition> definition(String id) {
        if (id == null) return Optional.empty();
        String k = id.toLowerCase(Locale.ROOT);
        CosmeticsConfig.Entry e = cfg.entries.get(k);
        if (e != null) return Optional.of(e.def());
        return Optional.ofNullable(defined.get(k));
    }

    /** Shop entry (price, requirements, icon) for a config cosmetic, or null for code-defined ones. */
    CosmeticsConfig.Entry entry(String id) { return cfg.entries.get(id); }

    @Override
    public List<Definition> all(Kind kind) {
        List<Definition> out = new ArrayList<>();
        for (CosmeticsConfig.Entry e : cfg.entries.values()) if (e.def().kind() == kind) out.add(e.def());
        for (Definition d : defined.values()) {
            if (d.kind() == kind && !cfg.entries.containsKey(d.id())) out.add(d);
        }
        return out;
    }

    String coloredName(Definition d) { return cfg.rarityColor(d.rarity()) + d.name(); }

    // ------------------------------------------------------------------ players

    void load(UUID id, PlayerProfile profile) {
        PlayerCosmetics pc = null;
        String json = profile.moduleData(DATA_KEY);
        if (json != null) {
            try {
                pc = GSON.fromJson(json, PlayerCosmetics.class);
            } catch (JsonSyntaxException e) {
                profile.moduleData(DATA_KEY + "_corrupt", json);
                plugin.getLogger().warning("[cosmetics] bad data for " + id + ", starting fresh");
            }
        }
        PlayerCosmetics data = pc == null ? new PlayerCosmetics() : pc.fix();
        players.put(id, data);
        boolean changed = false;
        for (String s : cfg.starter) {
            if (definition(s).isPresent() && data.owned.add(s.toLowerCase(Locale.ROOT))) changed = true;
        }
        if (changed) {
            profile.deferModule(DATA_KEY, () -> GSON.toJson(data));
            Services.find(ProfileService.class).ifPresent(ps -> ps.markDirty(id));
        }
    }

    void unload(UUID id) {
        players.remove(id);
        lastPos.remove(id);
    }

    PlayerCosmetics data(UUID id) { return players.get(id); }

    private void save(UUID id) {
        PlayerCosmetics pc = players.get(id);
        if (pc == null) return;
        Services.find(ProfileService.class).flatMap(ps -> ps.get(id)).ifPresent(prof -> {
            prof.deferModule(DATA_KEY, () -> GSON.toJson(pc));
            Services.get(ProfileService.class).markDirty(id);
        });
    }

    @Override
    public boolean owns(UUID player, String id) {
        PlayerCosmetics pc = players.get(player);
        return pc != null && id != null && pc.owned.contains(id.toLowerCase(Locale.ROOT));
    }

    @Override
    public boolean grant(UUID player, String id, String source) {
        PlayerCosmetics pc = players.get(player);
        Optional<Definition> d = definition(id);
        if (pc == null || d.isEmpty()) return false;
        if (!pc.owned.add(d.get().id())) return false;
        save(player);
        Player p = Bukkit.getPlayer(player);
        if (p != null) {
            Text.send(p, "<#e0b354>✦ Cosmetic unlocked: " + coloredName(d.get()) + " <dark_gray>(" + kindName(d.get().kind())
                    + (source == null || source.isBlank() ? "" : " · " + source) + ")</dark_gray> <gray>Equip it in <white>/cosmetics</white>.");
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.6f);
            Objectives.report(p, ObjectiveTypes.COSMETIC_UNLOCK, 1, "cosmetic:" + d.get().id(),
                    "kind:" + d.get().kind().name().toLowerCase(Locale.ROOT));
        }
        return true;
    }

    /** Admin: removes a cosmetic (unequips it). */
    boolean revoke(UUID player, String id) {
        PlayerCosmetics pc = players.get(player);
        if (pc == null || id == null || !pc.owned.remove(id.toLowerCase(Locale.ROOT))) return false;
        Player p = Bukkit.getPlayer(player);
        for (Kind k : Kind.values()) {
            if (id.equalsIgnoreCase(equippedRaw(pc, k))) {
                setEquipped(pc, k, null);
                if (k == Kind.DRILL_SKIN && p != null) refreshDrill(p);
            }
        }
        save(player);
        return true;
    }

    @Override
    public Optional<String> equipped(UUID player, Kind kind) {
        PlayerCosmetics pc = players.get(player);
        if (pc == null) return Optional.empty();
        String id = equippedRaw(pc, kind);
        return id == null || definition(id).isEmpty() ? Optional.empty() : Optional.of(id);
    }

    private static String equippedRaw(PlayerCosmetics pc, Kind kind) {
        return switch (kind) {
            case TITLE -> pc.title;
            case DRILL_SKIN -> pc.skin;
            case TRAIL -> pc.trail;
        };
    }

    private static void setEquipped(PlayerCosmetics pc, Kind kind, String id) {
        switch (kind) {
            case TITLE -> pc.title = id;
            case DRILL_SKIN -> pc.skin = id;
            case TRAIL -> pc.trail = id;
        }
    }

    @Override
    public boolean equip(UUID player, Kind kind, String id) {
        PlayerCosmetics pc = players.get(player);
        if (pc == null) return false;
        if (id != null) {
            Optional<Definition> d = definition(id);
            if (d.isEmpty() || d.get().kind() != kind || !pc.owned.contains(d.get().id())) return false;
            id = d.get().id();
        }
        setEquipped(pc, kind, id);
        save(player);
        Player p = Bukkit.getPlayer(player);
        if (kind == Kind.DRILL_SKIN && p != null) refreshDrill(p);
        return true;
    }

    private void refreshDrill(Player p) {
        Services.find(DrillService.class).ifPresent(d -> d.refreshDrill(p));
    }

    @Override
    public String titleTag(UUID player) {
        return equipped(player, Kind.TITLE).flatMap(this::definition).map(Definition::value).orElse(null);
    }

    @Override
    public String drillSkinModel(UUID player) {
        return equipped(player, Kind.DRILL_SKIN).flatMap(this::definition).map(Definition::value).orElse(null);
    }

    @Override
    public void openWardrobe(Player player) {
        if (menu != null) menu.openWardrobe(player, Kind.TITLE, 0);
    }

    // ------------------------------------------------------------------ boutique

    /** Null when the player may buy it, otherwise a MiniMessage reason. */
    String buyBlocker(Player p, CosmeticsConfig.Entry e) {
        if (e.price() == null) return "<gray>Not sold: " + (e.def().source().isBlank() ? "unlocked elsewhere" : e.def().source());
        if (owns(p.getUniqueId(), e.def().id())) return "<green>Owned";
        Optional<ProgressionService> prog = Services.find(ProgressionService.class);
        if (prog.isPresent()) {
            if (e.minPrestige() > 0 && prog.get().prestige(p.getUniqueId()) < e.minPrestige())
                return "<red>Needs Prestige " + e.minPrestige();
            if (e.minGrade() > 0 && prog.get().prestige(p.getUniqueId()) == 0 && prog.get().grade(p.getUniqueId()) < e.minGrade())
                return "<red>Needs Grade " + e.minGrade();
        }
        return null;
    }

    String priceText(CosmeticsConfig.Entry e) {
        if (e.price() == null) return "";
        return Services.find(EconomyService.class).map(eco -> eco.format(e.price().currency(), e.price().amount()))
                .orElse(Numbers.shortFormat(e.price().amount()) + " " + e.price().currency().name().toLowerCase(Locale.ROOT));
    }

    boolean buy(Player p, String id) {
        CosmeticsConfig.Entry e = cfg.entries.get(id);
        if (e == null) return false;
        String block = buyBlocker(p, e);
        if (block != null) { Text.send(p, block); return false; }
        EconomyService eco = Services.get(EconomyService.class);
        if (!eco.take(p.getUniqueId(), e.price().currency(), e.price().amount(), "cosmetics:buy")) {
            Text.send(p, "<red>You need " + priceText(e) + "<red>.");
            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 0.6f);
            return false;
        }
        grant(p.getUniqueId(), id, "Boutique");
        equip(p.getUniqueId(), e.def().kind(), id);
        return true;
    }

    static String kindName(Kind k) {
        return switch (k) {
            case TITLE -> "Title";
            case DRILL_SKIN -> "Drill skin";
            case TRAIL -> "Trail";
        };
    }

    // ------------------------------------------------------------------ chat

    /** Renders one chat line. Called on the async chat thread: only reads concurrent state. */
    Component renderChat(Player source, Component displayName, Component message) {
        String title = titleTag(source.getUniqueId());
        String gang = Services.find(GangService.class).flatMap(g -> g.gangOf(source.getUniqueId()))
                .map(g -> "<dark_gray>[</dark_gray>" + g.coloredTag() + "<dark_gray>]</dark_gray> ").orElse("");
        TagResolver r = TagResolver.resolver(
                Placeholder.parsed("title", title == null ? "" : title + " "),
                Placeholder.parsed("gang", gang),
                Placeholder.component("name", displayName),
                Placeholder.component("message", message));
        return Text.MM.deserialize(cfg.chatFormat, r);
    }

    // ------------------------------------------------------------------ trails

    record Trail(Particle particle, Object data, String style) {}

    private Trail trail(String id) {
        return trails.computeIfAbsent(id, k -> definition(k).map(d -> parseTrail(d.value())).orElse(null));
    }

    static Trail parseTrail(String spec) {
        String[] parts = (spec == null ? "" : spec).split(":", -1);
        Particle particle;
        try {
            particle = Particle.valueOf(parts[0].trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            particle = Particle.FLAME;
        }
        Object data = null;
        Class<?> type = particle.getDataType();
        if (type == Particle.DustOptions.class) {
            Color c = Color.fromRGB(0xC8743A);
            if (parts.length > 1 && parts[1].trim().startsWith("#")) {
                try { c = Color.fromRGB(Integer.parseInt(parts[1].trim().substring(1), 16)); } catch (RuntimeException ignored) {}
            }
            data = new Particle.DustOptions(c, 1.0f);
        } else if (type != Void.class) {
            particle = Particle.FLAME; // particles that need other data aren't supported
        }
        String style = parts.length > 2 && !parts[2].isBlank() ? parts[2].trim().toLowerCase(Locale.ROOT) : "feet";
        return new Trail(particle, data, style);
    }

    void tickTrails() {
        tick++;
        for (Player p : Bukkit.getOnlinePlayers()) {
            PlayerCosmetics pc = players.get(p.getUniqueId());
            Location now = p.getLocation();
            Location before = lastPos.put(p.getUniqueId(), now);
            if (pc == null || pc.trail == null || p.getGameMode() == GameMode.SPECTATOR || p.isInvisible()) continue;
            if (cfg.trailDisabledWorlds.contains(p.getWorld().getName())) continue;
            Trail t = trail(pc.trail);
            if (t == null) continue;
            boolean moving = before != null && before.getWorld() == now.getWorld() && before.distanceSquared(now) > 0.0025;
            List<Location> points = new ArrayList<>(4);
            double a = tick * 0.45;
            switch (t.style()) {
                case "ring" -> {
                    for (int i = 0; i < 3; i++) {
                        double ang = a + i * (Math.PI * 2 / 3);
                        points.add(now.clone().add(Math.cos(ang) * 0.7, 0.1, Math.sin(ang) * 0.7));
                    }
                }
                case "helix" -> {
                    double y = (tick % 20) / 10.0;
                    points.add(now.clone().add(Math.cos(a) * 0.6, y, Math.sin(a) * 0.6));
                    points.add(now.clone().add(-Math.cos(a) * 0.6, y, -Math.sin(a) * 0.6));
                }
                case "halo" -> {
                    for (int i = 0; i < 3; i++) {
                        double ang = a + i * (Math.PI * 2 / 3);
                        points.add(now.clone().add(Math.cos(ang) * 0.35, 2.15, Math.sin(ang) * 0.35));
                    }
                }
                default -> { // feet: only while moving
                    if (moving) points.add(now.clone().add(0, 0.1, 0));
                }
            }
            if (points.isEmpty()) continue;
            double range2 = cfg.trailViewRange * cfg.trailViewRange;
            for (Player viewer : p.getWorld().getPlayers()) {
                if (viewer != p) {
                    PlayerCosmetics vc = players.get(viewer.getUniqueId());
                    if (vc != null && vc.hideOthersTrails) continue;
                    if (!viewer.canSee(p) || viewer.getLocation().distanceSquared(now) > range2) continue;
                }
                for (Location at : points) {
                    double spread = "feet".equals(t.style()) ? 0.15 : 0.02;
                    if (t.data() != null) viewer.spawnParticle(t.particle(), at, 2, spread, 0.02, spread, 0, t.data());
                    else viewer.spawnParticle(t.particle(), at, 1, spread, 0.02, spread, 0);
                }
            }
        }
    }

    void toggleHideTrails(Player p) {
        PlayerCosmetics pc = players.get(p.getUniqueId());
        if (pc == null) return;
        pc.hideOthersTrails = !pc.hideOthersTrails;
        save(p.getUniqueId());
        Text.send(p, pc.hideOthersTrails ? "<gray>Other players' trails are now <white>hidden</white>."
                : "<gray>Other players' trails are now <white>shown</white>.");
    }
}
