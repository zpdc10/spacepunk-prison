package dev.spacepunk.prison.mining;

import dev.spacepunk.prison.api.MineService;
import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * One running event in one mine. Subclasses set {@link #endsAt} (0 = not timed yet) and react to ticks, hand mining
 * and clicks on their entities. All entities are non-persistent and tagged, so a crash never leaves them behind.
 */
abstract class MineEvent {
    static final String TAG = "spacepunk_mine_event";

    final MineEvents host;
    final MineService.MineInfo mine;
    final MiningConfig.EventType type;
    final World world;
    final int minX, minY, minZ, maxX, maxY, maxZ;
    final long startedAt = System.currentTimeMillis();
    long endsAt;
    /** Players who mined or helped while it ran: they get participation XP and the quest objective. */
    final Set<UUID> participants = new HashSet<>();
    final List<Entity> entities = new ArrayList<>();

    MineEvent(MineEvents host, MineService.MineInfo mine, MiningConfig.EventType type) {
        this.host = host;
        this.mine = mine;
        this.type = type;
        this.world = mine.world();
        BoundingBox b = mine.pitBounds();
        minX = (int) Math.floor(b.getMinX());
        minY = (int) Math.floor(b.getMinY());
        minZ = (int) Math.floor(b.getMinZ());
        maxX = (int) Math.floor(b.getMaxX()) - 1;
        maxY = (int) Math.floor(b.getMaxY()) - 1;
        maxZ = (int) Math.floor(b.getMaxZ()) - 1;
    }

    /** Sets the event up. False if it can't run in this mine right now (nothing is left behind). */
    abstract boolean start();

    /** Called once a second. */
    void second(long now) {}

    /** Called every two ticks (movement). */
    void fastTick() {}

    /** Extra ore share for this player in this mine (0.5 = +50%). */
    double yieldBonus(Player p) { return 0; }

    /** Extra Mining XP share in this mine. */
    double xpBonus() { return 0; }

    /** A player mined blocks by hand in this mine. */
    void onHandMine(Player p, int blocks) {}

    /** A player right-clicked or hit one of this event's entities. */
    void click(Player p, Entity e, boolean attack) {}

    /** Short description for the start announcement. */
    abstract String description();

    /** Two sidebar lines while it runs. */
    abstract List<String> status(long now);

    /** Called when the event ends for any reason, after entities are removed. */
    void onEnd(boolean expired) {}

    /** Broadcast to the mine room when the event times out (null = none). */
    String expiredMessage() { return null; }

    String id() { return type.id(); }

    int secondsLeft(long now) {
        return endsAt <= 0 ? 0 : (int) Math.max(0, Math.ceil((endsAt - now) / 1000.0));
    }

    void cleanup() {
        for (Entity e : entities) {
            host.forget(e);
            if (e.isValid()) e.remove();
        }
        entities.clear();
    }

    // ------------------------------------------------------------------ geometry

    Location center(double y) {
        return new Location(world, (minX + maxX + 1) / 2.0, y, (minZ + maxZ + 1) / 2.0);
    }

    boolean inPitColumn(Location l) {
        return l.getWorld() == world && l.getX() >= minX && l.getX() < maxX + 1 && l.getZ() >= minZ && l.getZ() < maxZ + 1;
    }

    List<Player> room() { return host.roomPlayers(mine); }

    Block randomPitBlock() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        return world.getBlockAt(r.nextInt(minX, maxX + 1), r.nextInt(minY, maxY + 1), r.nextInt(minZ, maxZ + 1));
    }

    Material pickFromMix() {
        Map<Material, Double> mix = mine.blockMix();
        double total = 0;
        for (double w : mix.values()) total += w;
        if (total <= 0) return Material.STONE;
        double r = ThreadLocalRandom.current().nextDouble() * total;
        for (Map.Entry<Material, Double> e : mix.entrySet()) {
            r -= e.getValue();
            if (r <= 0) return e.getKey();
        }
        return mix.keySet().iterator().next();
    }

    // ------------------------------------------------------------------ entities

    <T extends Entity> T track(T e) {
        e.setPersistent(false);
        e.addScoreboardTag(TAG);
        entities.add(e);
        host.remember(e, this);
        return e;
    }

    /** A block model with its origin at loc's corner, scaled around the centre of the block. */
    BlockDisplay blockModel(Location blockCorner, Material material, float scale, Color glow) {
        float off = (1 - scale) / 2f;
        return track(world.spawn(blockCorner, BlockDisplay.class, d -> {
            d.setBlock(material.createBlockData());
            d.setTransformation(new Transformation(new Vector3f(off, 0, off), new AxisAngle4f(),
                    new Vector3f(scale, scale, scale), new AxisAngle4f()));
            d.setBrightness(new Display.Brightness(15, 15));
            if (glow != null) {
                d.setGlowing(true);
                d.setGlowColorOverride(glow);
            }
        }));
    }

    /** A click box standing on loc (bottom centre). */
    Interaction hitbox(Location bottomCenter, float width, float height) {
        return track(world.spawn(bottomCenter, Interaction.class, i -> {
            i.setInteractionWidth(width);
            i.setInteractionHeight(height);
            i.setResponsive(true);
        }));
    }

    TextDisplay label(Location at, String miniMessage) {
        return track(world.spawn(at, TextDisplay.class, t -> {
            t.text(dev.spacepunk.prison.util.Text.mm(miniMessage));
            t.setBillboard(Display.Billboard.CENTER);
            t.setSeeThrough(false);
            t.setShadowed(true);
            t.setBackgroundColor(Color.fromARGB(110, 0, 0, 0));
        }));
    }

    static void setLabel(TextDisplay t, String miniMessage) {
        if (t != null && t.isValid()) t.text(dev.spacepunk.prison.util.Text.mm(miniMessage));
    }

    static Component mm(String s) { return dev.spacepunk.prison.util.Text.mm(s); }

    static String bar(double ratio, int cells, String full, String empty) {
        int n = (int) Math.round(Math.max(0, Math.min(1, ratio)) * cells);
        return full + "|".repeat(n) + empty + "|".repeat(cells - n);
    }
}
