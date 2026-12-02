package dev.spacepunk.prison.workshop;

import dev.spacepunk.prison.workshop.BayData.MachineData;
import dev.spacepunk.prison.workshop.WorkshopConfig.Byproduct;
import dev.spacepunk.prison.workshop.WorkshopConfig.MachineDef;
import dev.spacepunk.prison.workshop.WorkshopConfig.Recipe;
import dev.spacepunk.prison.workshop.WorkshopConfig.Role;
import dev.spacepunk.prison.workshop.WorkshopConfig.Tier;
import org.bukkit.block.BlockFace;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * Runs a bay's machines for dt seconds. Pure data: never touches the world (bays tick while the owner is
 * elsewhere, with their chunks unloaded). Order each step:
 * work out which machines want to run, burn just enough fuel to cover their power, pump coolant, run them at
 * the resulting efficiency (brownout when power or coolant is short), add and shed heat, then push outputs
 * forward along conveyors.
 */
final class Simulator {
    private static final BlockFace[] SIDES = {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST, BlockFace.UP, BlockFace.DOWN};

    /** What the simulator needs from the rest of the module. */
    interface Hooks {
        long lockerCapacity(Bay bay);

        Map<String, Long> cargo(UUID owner);

        long cargoWithdraw(UUID owner, String id, long amount);

        /** Sells n units through a Trade Chute (market + payout). */
        void chuteSale(Bay bay, String key, long n);

        /** Called when machines finish goods (for stats and other modules). */
        void crafted(Bay bay, String key, long n);

        /** Chance (0..1) that a finished craft doubles its output (Shard perks). */
        default double doubleCraftChance(Bay bay) { return 0; }

        /** Machine heat gain multiplier (Engineering perks). */
        default double heatMultiplier(Bay bay) { return 1.0; }

        /** Added to every machine's Refined chance; Pristine gets a third of it (Engineering perks). */
        default double qualityBonus(Bay bay) { return 0; }
    }

    private final Supplier<WorkshopConfig> cfg;
    private final Hooks hooks;
    private final Market market;

    Simulator(Supplier<WorkshopConfig> cfg, Hooks hooks, Market market) {
        this.cfg = cfg;
        this.hooks = hooks;
        this.market = market;
    }

    /**
     * Buffers grow with the step length so a long step (offline catch-up runs 5-second steps) can hold everything
     * a machine makes or eats in that step. Otherwise the buffers, not the machines, would cap a line's rate.
     */
    private double bufferScale = 1;

    void tick(Bay bay, double dt) {
        WorkshopConfig c = cfg.get();
        bufferScale = Math.max(1, dt);
        long outCap = outputCap(c);
        BayData d = bay.data;
        List<MachineData> wanting = new ArrayList<>();
        Map<MachineData, Recipe> chosen = new LinkedHashMap<>();
        List<MachineData> generators = new ArrayList<>();
        List<MachineData> pumps = new ArrayList<>();
        Map<MachineData, Pull> pulls = new HashMap<>();
        double demand = 0, coolDemand = 0;
        int alerts = 0;

        for (MachineData m : d.machines) {
            m.running = false;
            m.lastEfficiency = 0;
            MachineDef def = c.machine(m.type);
            if (def == null) {
                m.status = "<red>Unknown machine";
                continue;
            }
            if (!m.enabled) {
                m.status = "<gray>Switched off";
                continue;
            }
            if (m.overheated) {
                m.status = "<red>Overheated, cooling down";
                alerts++;
                continue;
            }
            switch (def.role()) {
                case GENERATOR -> generators.add(m);
                case PUMP -> pumps.add(m);
                case PROCESSOR -> {
                    if (m.outputTotal() >= outCap) {
                        m.status = blockedStatus(bay, c, m);
                        alerts++;
                        continue;
                    }
                    Recipe r = pick(c, m);
                    if (r == null) {
                        m.status = "<gray>Waiting for input";
                        continue;
                    }
                    chosen.put(m, r);
                    wanting.add(m);
                    demand += def.power() * c.tier(m.tier).power();
                    coolDemand += def.coolant();
                }
                case SOURCE -> {
                    if (belts(bay, m).endpoints().isEmpty()) {
                        m.status = "<red>No output link";
                        alerts++;
                        continue;
                    }
                    if (m.outputTotal() >= outCap) {
                        m.status = blockedStatus(bay, c, m);
                        alerts++;
                        continue;
                    }
                    wanting.add(m);
                    demand += def.power() * c.tier(m.tier).power();
                }
                case CHUTE -> {
                    if (m.input.isEmpty()) {
                        m.status = "<gray>Waiting for goods";
                        continue;
                    }
                    wanting.add(m);
                    demand += def.power() * c.tier(m.tier).power();
                }
                case DEPOT -> m.status = hooks.lockerCapacity(bay) - d.lockerUsed() > 0 ? "<green>Ready" : "<red>Bay Locker full";
                case RADIATOR -> m.status = "<aqua>Cooling";
            }
        }

        // Pumps run only when something needs coolant.
        double coolSupply = 0;
        List<MachineData> activePumps = new ArrayList<>();
        for (MachineData p : pumps) {
            if (coolDemand <= 0) {
                p.status = "<gray>Idle, nothing needs coolant";
                continue;
            }
            MachineDef def = c.machine(p.type);
            activePumps.add(p);
            demand += def.power() * c.tier(p.tier).power();
        }

        // Generators burn only as much as the bay needs.
        double supply = 0;
        for (MachineData g : generators) {
            MachineDef def = c.machine(g.type);
            double output = def.speed() * c.tier(g.tier).speed();
            if (supply >= demand) {
                boolean fuelled = g.fuel > 0 || hasFuel(bay, g);
                g.status = (demand <= 0 ? "<gray>Idle, nothing needs power" : "<gray>Standby")
                        + (fuelled ? "" : " <red>(no fuel)");
                continue;
            }
            refuel(bay, g, dt);
            if (g.fuel <= 0) {
                g.status = "<red>No fuel: <gray>mine Slag into your cargo hold or click fuel in";
                alerts++;
                continue;
            }
            g.fuel = Math.max(0, g.fuel - dt);
            supply += output;
            g.running = true;
            g.lastEfficiency = 1;
            g.status = "<green>Burning";
        }
        double ratioP = demand <= 0 ? 1 : Math.min(1, supply / demand);

        for (MachineData p : activePumps) {
            MachineDef def = c.machine(p.type);
            if (ratioP <= 0) {
                p.status = "<red>No power";
                alerts++;
                continue;
            }
            coolSupply += def.speed() * c.tier(p.tier).speed() * ratioP;
            p.running = true;
            p.lastEfficiency = ratioP;
            p.status = ratioP < 1 ? "<yellow>Low power (" + pct(ratioP) + ")" : "<green>Pumping";
        }
        double ratioC = coolDemand <= 0 ? 1 : Math.min(1, coolSupply / coolDemand);

        for (MachineData m : wanting) {
            MachineDef def = c.machine(m.type);
            Tier t = c.tier(m.tier);
            double eff = ratioP * (def.coolant() > 0 ? ratioC : 1);
            if (eff <= 0) {
                m.status = ratioP <= 0 ? "<red>No power" : "<red>No coolant";
                alerts++;
                continue;
            }
            m.running = true;
            m.lastEfficiency = eff;
            String suffix = eff < 1 ? (ratioP < 1 ? " <yellow>(low power " + pct(eff) + ")" : " <yellow>(low coolant " + pct(eff) + ")") : "";
            switch (def.role()) {
                case PROCESSOR -> {
                    Recipe r = chosen.get(m);
                    m.progress += dt * eff * t.speed() * def.speed() * dev.spacepunk.prison.api.Boosts.multiplier(dev.spacepunk.prison.api.Boosts.WORKSHOP_SPEED)
                            / Math.max(0.05, r.time());
                    int crafts = 0;
                    while (m.progress >= 1 && r != null && m.outputTotal() < outCap) {
                        craft(bay, c, m, def, t, r);
                        m.progress -= 1;
                        crafts++;
                        if (crafts > 200) break;
                        r = pick(c, m);
                    }
                    if (r == null || m.outputTotal() >= outCap) m.progress = Math.min(m.progress, 0.99);
                    WorkshopConfig.Good g = c.goods.get(chosen.get(m).output());
                    m.status = "<green>Making " + (g == null ? chosen.get(m).output() : g.name()) + suffix;
                }
                case SOURCE -> pulls.put(m, new Pull(def, t, dt * eff, suffix));
                case CHUTE -> {
                    for (Map.Entry<String, Long> e : new ArrayList<>(m.input.entrySet())) {
                        hooks.chuteSale(bay, e.getKey(), e.getValue());
                    }
                    m.input.clear();
                    m.status = "<green>Selling" + suffix;
                }
                default -> { }
            }
        }

        // Heat: running machines heat up (more when packed together), everything cools, radiators help.
        double heatMult = Math.max(0.1, hooks.heatMultiplier(bay));
        for (MachineData m : d.machines) {
            MachineDef def = c.machine(m.type);
            if (def == null) continue;
            Tier t = c.tier(m.tier);
            double gain = 0;
            int runningNeighbours = 0;
            double radiatorCooling = 0;
            for (BlockFace f : SIDES) {
                MachineData n = bay.machineAt(m.x + f.getModX(), m.y + f.getModY(), m.z + f.getModZ());
                if (n == null) continue;
                MachineDef nd = c.machine(n.type);
                if (nd == null) continue;
                if (nd.role() == Role.RADIATOR && n.enabled) radiatorCooling += nd.speed() * c.tier(n.tier).speed();
                else if (n.running) runningNeighbours++;
            }
            if (m.running && def.heat() > 0) {
                gain = def.heat() * t.heat() * m.lastEfficiency * (1 + c.neighbourHeat * runningNeighbours) * heatMult;
            }
            m.heat = Math.max(0, Math.min(c.heatMax, m.heat + (gain - c.baseCooling - radiatorCooling) * dt));
            if (m.heat >= c.heatMax && !m.overheated) {
                m.overheated = true;
                m.progress = 0;
            } else if (m.overheated && m.heat <= c.heatResume) {
                m.overheated = false;
            }
        }

        // Intakes pull and every machine pushes its finished goods forward through the belts. Belts have no rate
        // limit: each step a machine hands over everything the machines at the far end have room for, so a belt is
        // never what slows a line down (the slowest machine is). The first machine to push rotates every step so
        // merged lines share fairly; lines entering a Merger through its priority side go before the rest.
        List<MachineData> order = new ArrayList<>(d.machines);
        if (!order.isEmpty()) Collections.rotate(order, -Math.floorMod(bay.pushTurn++, order.size()));
        if (hasPriorityMerger(d)) {
            Map<MachineData, Integer> ranks = new HashMap<>();
            for (MachineData m : order) ranks.put(m, belts(bay, m).rank());
            order.sort(Comparator.comparingInt(ranks::get));
        }
        for (MachineData m : order) {
            Pull pl = pulls.get(m);
            if (pl != null) pull(bay, c, m, pl, outCap);
            if (m.output.isEmpty()) continue;
            Belts belts = belts(bay, m);
            for (Map.Entry<String, Long> e : new ArrayList<>(m.output.entrySet())) {
                long n = belts.send(e.getKey(), e.getValue());
                if (n > 0) BayData.take(m.output, e.getKey(), n);
            }
        }

        bay.powerSupply = supply;
        bay.powerDemand = demand;
        bay.coolantSupply = coolSupply;
        bay.coolantDemand = coolDemand;
        bay.alerts = alerts;
    }

    // ---- recipes ----

    /** Next recipe whose inputs are all buffered, round-robin so mixed inputs all get processed. */
    private Recipe pick(WorkshopConfig c, MachineData m) {
        List<Recipe> rs = c.recipesFor(m.type);
        if (rs.isEmpty() || m.input.isEmpty()) return null;
        int n = rs.size();
        for (int i = 0; i < n; i++) {
            int idx = Math.floorMod(m.rr + i, n);
            Recipe r = rs.get(idx);
            if (satisfied(m, r)) {
                m.rr = idx;
                return r;
            }
        }
        return null;
    }

    private static boolean satisfied(MachineData m, Recipe r) {
        for (Map.Entry<String, Integer> e : r.inputs().entrySet()) {
            if (BayData.countBase(m.input, e.getKey()) < e.getValue()) return false;
        }
        return true;
    }

    private void craft(Bay bay, WorkshopConfig c, MachineData m, MachineDef def, Tier t, Recipe r) {
        int units = 0, qualitySum = 0;
        for (Map.Entry<String, Integer> e : r.inputs().entrySet()) {
            long need = e.getValue();
            // Use the lowest quality first.
            for (int q = 0; q < c.qualities.size() && need > 0; q++) {
                long took = BayData.take(m.input, BayData.key(e.getKey(), q), need);
                need -= took;
                units += (int) took;
                qualitySum += (int) took * q;
            }
        }
        double avgQ = units == 0 ? 0 : (double) qualitySum / units;
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        long amount = (long) Math.floor(r.outputAmount());
        if (rng.nextDouble() < r.outputAmount() - amount) amount++;
        // Perfect Batch perk: sometimes a craft makes a second batch for free.
        double doubleChance = hooks.doubleCraftChance(bay);
        if (doubleChance > 0 && rng.nextDouble() < doubleChance) amount *= 2;
        int quality = 0;
        if (def.quality()) {
            double skill = hooks.qualityBonus(bay);
            double pristine = t.pristine() + 0.15 * avgQ + skill / 3.0;
            double refined = t.refined() + 0.25 * avgQ + skill;
            double roll = rng.nextDouble();
            quality = roll < pristine ? 2 : roll < pristine + refined ? 1 : 0;
            quality = Math.min(quality, c.qualities.size() - 1);
        }
        if (amount > 0) {
            String key = BayData.key(r.output(), quality);
            BayData.add(m.output, key, amount);
            bay.data.lifetimeCrafted += amount;
            bay.reportCrafted += amount;
            hooks.crafted(bay, key, amount);
        }
        Byproduct bp = c.byproducts.get(m.type);
        if (bp != null && rng.nextDouble() < bp.chance()) {
            if (hooks.lockerCapacity(bay) - bay.data.lockerUsed() > 0) BayData.add(bay.data.locker, bp.id(), 1);
            else BayData.add(m.output, bp.id(), 1);
        }
        m.rr = m.rr + 1;
    }

    // ---- sources and fuel ----

    private record Pull(MachineDef def, Tier tier, double seconds, String suffix) {}

    /**
     * An intake takes items from the cargo hold or Bay Locker into its own output, as many as the belts ahead can
     * take, and the push that follows sends them on. Anything the belts couldn't take after all waits there.
     */
    private void pull(Bay bay, WorkshopConfig c, MachineData m, Pull pl, long outCap) {
        double rate = pl.def().speed() * pl.tier().speed();
        Map<String, Long> from = "locker".equals(m.source) ? bay.data.locker : hooks.cargo(bay.owner);
        m.progress = Math.min(m.progress + rate * pl.seconds(), Math.max(1, rate * 10));
        long budget = Math.min((long) Math.floor(m.progress), outCap - m.outputTotal());
        if (budget <= 0) {
            m.status = "<green>Pulling" + pl.suffix();
            return;
        }
        Belts belts = belts(bay, m);
        long moved = 0;
        for (Map.Entry<String, Long> e : new ArrayList<>(from.entrySet())) {
            if (budget <= 0) break;
            String key = e.getKey();
            if (!"any".equals(m.filter) && !BayData.base(key).equals(m.filter)) continue;
            long room = belts.room(key) - m.output.getOrDefault(key, 0L);
            long n = Math.min(Math.min(budget, e.getValue()), room);
            if (n <= 0) continue;
            long got = "locker".equals(m.source) ? BayData.take(bay.data.locker, key, n) : hooks.cargoWithdraw(bay.owner, key, n);
            if (got <= 0) continue;
            BayData.add(m.output, key, got);
            budget -= got;
            moved += got;
        }
        m.progress -= moved;
        if (moved == 0) {
            m.progress = Math.min(m.progress, 1);
            m.running = false;
            m.status = "<gray>Nothing to pull" + ("any".equals(m.filter) ? " that the belts ahead take" : "");
        } else {
            m.status = "<green>Pulling" + pl.suffix();
        }
    }

    /**
     * Tops up a generator's burn time. Fuel comes from, in order: its own input buffer (fuel clicked in from the
     * player's inventory or delivered by conveyor), the Bay Locker, then the cargo hold (only the cheap
     * {@code cargo-fuels}, so raw coal ore isn't burned behind the player's back).
     */
    private void refuel(Bay bay, MachineData g, double dt) {
        WorkshopConfig c = cfg.get();
        int guard = 0;
        Map<String, Long> cargo = null;
        while (g.fuel < dt && guard++ < 64) {
            String key = firstFuel(c, g.input, null);
            if (key != null) {
                BayData.take(g.input, key, 1);
            } else if ((key = firstFuel(c, bay.data.locker, null)) != null) {
                BayData.take(bay.data.locker, key, 1);
            } else {
                if (cargo == null) cargo = hooks.cargo(bay.owner);
                key = firstFuel(c, cargo, c.cargoFuels);
                if (key == null) return;
                long need = Math.max(1, (long) Math.ceil((dt - g.fuel) / c.fuels.getOrDefault(key, 1.0)));
                long got = hooks.cargoWithdraw(bay.owner, key, need);
                if (got <= 0) return;
                cargo = null;
                g.fuel += got * c.fuels.getOrDefault(key, 0.0);
                continue;
            }
            g.fuel += c.fuels.getOrDefault(BayData.base(key), 0.0);
        }
    }

    /** True if the generator could find fuel anywhere it burns from, without taking any. */
    boolean hasFuel(Bay bay, MachineData g) {
        WorkshopConfig c = cfg.get();
        return firstFuel(c, g.input, null) != null || firstFuel(c, bay.data.locker, null) != null
                || firstFuel(c, hooks.cargo(bay.owner), c.cargoFuels) != null;
    }

    private static String firstFuel(WorkshopConfig c, Map<String, Long> m, java.util.Set<String> only) {
        String best = null;
        double bestBurn = Double.MAX_VALUE;
        for (Map.Entry<String, Long> en : m.entrySet()) {
            String k = en.getKey();
            if (en.getValue() == null || en.getValue() <= 0) continue;
            if (only != null && !only.contains(BayData.base(k))) continue;
            Double burn = c.fuels.get(BayData.base(k));
            // Burn the cheapest fuel first so fuel cells are saved for when nothing else is left.
            if (burn != null && burn < bestBurn) {
                best = k;
                bestBurn = burn;
            }
        }
        return best;
    }

    // ---- logistics ----

    /** Belt routing from this machine's front. */
    Belts belts(Bay bay, MachineData m) {
        WorkshopConfig c = cfg.get();
        return new Belts(bay, c, m, new Belts.Ends() {
            @Override public long accepts(MachineData target, String key) { return Simulator.this.accepts(bay, c, target, key); }

            @Override public void deliver(MachineData target, String key, long n) { Simulator.this.deliver(bay, target, key, n); }
        });
    }

    /** Every machine this one can push into, through any belts. Empty if nothing is connected. */
    List<MachineData> endpoints(Bay bay, MachineData m) { return belts(bay, m).endpoints(); }

    private static boolean hasPriorityMerger(BayData d) {
        for (BayData.NodeData n : d.nodes.values()) {
            if (Belts.MERGER.equals(n.type) && !"none".equals(n.priority)) return true;
        }
        return false;
    }

    /** Why a full machine can't empty: names the real cause so a full locker isn't mistaken for a slow belt. */
    private String blockedStatus(Bay bay, WorkshopConfig c, MachineData m) {
        List<MachineData> ends = endpoints(bay, m);
        if (ends.isEmpty()) return "<red>No output link";
        if (ends.size() > 1) {
            boolean depot = false;
            for (MachineData t : ends) {
                MachineDef td = c.machine(t.type);
                if (td != null && td.role() == Role.DEPOT) depot = true;
            }
            if (depot && hooks.lockerCapacity(bay) - bay.data.lockerUsed() <= 0) {
                return "<red>Bay Locker full (" + bay.data.lockerUsed() + "/" + hooks.lockerCapacity(bay) + "): sell or upgrade the bay";
            }
            String stuck = m.output.isEmpty() ? null : m.output.keySet().iterator().next();
            WorkshopConfig.Good g = stuck == null ? null : c.goods.get(BayData.base(stuck));
            String what = stuck == null ? "this" : g != null ? g.name() : BayData.base(stuck);
            return "<yellow>Output blocked: nothing on the belts has room for " + what;
        }
        MachineData target = ends.get(0);
        MachineDef td = c.machine(target.type);
        String name = td == null ? "next machine" : td.name();
        if (!target.enabled) return "<yellow>Output blocked: " + name + " is switched off";
        if (td != null && td.role() == Role.DEPOT) {
            return "<red>Bay Locker full (" + bay.data.lockerUsed() + "/" + hooks.lockerCapacity(bay) + "): sell or upgrade the bay";
        }
        if (td != null && td.role() == Role.CHUTE) return "<yellow>Output blocked: the market isn't buying this";
        return "<yellow>Output blocked: " + name + " is full or can't use this";
    }

    private long inputCap(WorkshopConfig c) { return (long) Math.ceil(c.inputBuffer * bufferScale); }

    private long outputCap(WorkshopConfig c) { return (long) Math.ceil(c.outputBuffer * bufferScale); }

    /** How many units of this item the target can take right now. */
    long accepts(Bay bay, WorkshopConfig c, MachineData target, String key) {
        MachineDef def = c.machine(target.type);
        if (def == null || !target.enabled) return 0;
        String base = BayData.base(key);
        long in = inputCap(c);
        return switch (def.role()) {
            case PROCESSOR -> c.consumes(target.type, base) ? Math.max(0, in - BayData.countBase(target.input, base)) : 0;
            case GENERATOR -> c.isFuel(base) ? Math.max(0, in - BayData.countBase(target.input, base)) : 0;
            case DEPOT -> Math.max(0, hooks.lockerCapacity(bay) - bay.data.lockerUsed());
            case CHUTE -> market.buys(key) ? Math.max(0, in * 4L - target.inputTotal()) : 0;
            default -> 0;
        };
    }

    private void deliver(Bay bay, MachineData target, String key, long n) {
        MachineDef def = cfg.get().machine(target.type);
        if (def != null && def.role() == Role.DEPOT) BayData.add(bay.data.locker, key, n);
        else BayData.add(target.input, key, n);
    }

    private static String pct(double v) { return Math.round(v * 100) + "%"; }
}
