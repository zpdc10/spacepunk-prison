package dev.spacepunk.prison.workshop;

import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.util.Text;
import dev.spacepunk.prison.workshop.BayData.MachineData;
import dev.spacepunk.prison.workshop.PlotRegistry.Plot;
import dev.spacepunk.prison.workshop.WorkshopConfig.BayLevel;
import dev.spacepunk.prison.workshop.WorkshopConfig.MachineDef;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;

final class WorkshopPlacement {
    private final WorkshopManager ws;

    WorkshopPlacement(WorkshopManager ws) { this.ws = ws; }

    /** Places a machine item at the target block. Returns true if placed (caller removes one item). */
    boolean place(Player p, Block target, String type, int tier, BlockFace facing) {
        Plot plot = ws.plotAt(target.getLocation());
        Bay bay = ws.bay(p.getUniqueId());
        if (plot == null || bay == null || !plot.ownerId().equals(p.getUniqueId())) {
            Text.send(p, "<red>Machines can only be placed in your own bay.");
            return false;
        }
        if (!ws.world.inInterior(plot, target.getX(), target.getY(), target.getZ())) {
            Text.send(p, "<red>That spot is outside your bay.");
            return false;
        }
        if (!target.getType().isAir()) {
            Text.send(p, "<red>That spot is taken.");
            return false;
        }
        if (!target.getWorld().getNearbyEntities(org.bukkit.util.BoundingBox.of(target).expand(-0.01), e -> e instanceof Player).isEmpty()) {
            Text.send(p, "<red>Someone is standing there.");
            return false;
        }
        MachineDef def = ws.cfg().machine(type);
        if (def == null) return false;
        BayLevel lv = ws.cfg().level(plot.level);
        if (bay.machineCount() >= lv.slots()) {
            Text.send(p, "<red>Your bay holds " + lv.slots() + " machines. Expand it in the workshop menu.");
            return false;
        }
        MachineData m = new MachineData();
        m.id = bay.data.nextMachineId++;
        m.type = type;
        m.tier = Math.max(0, Math.min(ws.cfg().tiers.size() - 1, tier));
        m.x = target.getX();
        m.y = target.getY();
        m.z = target.getZ();
        m.facing = WorkshopManager.horizontal(facing).name();
        bay.data.machines.add(m);
        bay.reindex();
        target.setType(Material.BARRIER, false);
        ws.world.spawnDisplay(bay.owner, m, ws.items.displayModel(type));
        p.playSound(target.getLocation(), Sound.BLOCK_ANVIL_PLACE, 0.5f, 1.4f);
        showOutput(p, m);
        ws.save(p.getUniqueId());
        Objectives.report(p, ObjectiveTypes.MACHINE_UPGRADE, 1, "machine:" + type, "placed");
        return true;
    }

    void pickup(Player p, Bay bay, MachineData m) {
        if (!bay.owner.equals(p.getUniqueId())) {
            Text.send(p, "<red>Only the bay owner can remove machines.");
            return;
        }
        // Buffers go to the locker. Refuse rather than lose anything that wouldn't fit.
        long buffered = m.inputTotal() + m.outputTotal();
        long space = ws.lockerCapacityOf(bay.plot) - bay.data.lockerUsed();
        if (buffered > space) {
            Gui.deny(p);
            Text.send(p, "<red>Your Bay Locker can't hold this machine's " + buffered + " buffered items. <gray>Sell or take some out first.");
            return;
        }
        for (Map<String, Long> buf : List.of(m.input, m.output)) {
            for (Map.Entry<String, Long> e : buf.entrySet()) ws.lockerAddClamped(bay, e.getKey(), e.getValue());
        }
        bay.data.machines.remove(m);
        bay.reindex();
        ws.world.removeDisplay(m);
        Block b = ws.world.machineBlock(m);
        if (b.getType() == Material.BARRIER) b.setType(Material.AIR, false);
        MachineDef def = ws.cfg().machine(m.type);
        if (def != null) WorkshopManager.give(p, ws.items.machine(def, m.tier, 1));
        p.closeInventory();
        p.playSound(b.getLocation(), Sound.BLOCK_CHAIN_BREAK, 0.8f, 0.8f);
        ws.save(p.getUniqueId());
    }

    void rotate(Player p, Bay bay, MachineData m) {
        BlockFace f = switch (BayWorld.face(m.facing)) {
            case NORTH -> BlockFace.EAST;
            case EAST -> BlockFace.SOUTH;
            case SOUTH -> BlockFace.WEST;
            default -> BlockFace.NORTH;
        };
        m.facing = f.name();
        ws.world.updateDisplay(m, ws.items.displayModel(m.type));
        showOutput(p, m);
        ws.save(bay.owner);
    }


    void showOutput(Player p, MachineData m) {
        BlockFace f = BayWorld.face(m.facing);
        Location from = new Location(ws.world.world(), m.x + 0.5, m.y + 0.5, m.z + 0.5);
        Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(0xE0A050), 0.9f);
        for (int i = 1; i <= 6; i++) {
            Location at = from.clone().add(f.getModX() * (0.4 + i * 0.12), 0, f.getModZ() * (0.4 + i * 0.12));
            p.spawnParticle(Particle.DUST, at, 2, 0.02, 0.02, 0.02, 0, dust);
        }
    }
}
