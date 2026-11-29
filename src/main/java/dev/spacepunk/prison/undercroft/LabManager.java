package dev.spacepunk.prison.undercroft;

import dev.spacepunk.prison.api.GangService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.event.StimCookedEvent;
import dev.spacepunk.prison.undercroft.Contraband.Kind;
import dev.spacepunk.prison.undercroft.UndercroftConfig.Ingredient;
import dev.spacepunk.prison.undercroft.UndercroftConfig.LabSite;
import dev.spacepunk.prison.undercroft.UndercroftConfig.Recipe;
import dev.spacepunk.prison.undercroft.UndercroftConfig.Stim;
import dev.spacepunk.prison.undercroft.UndercroftStore.Still;
import dev.spacepunk.prison.util.Text;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Drug labs. Pick a recipe and a batch size and the still cooks on its own: you can leave. Finished batches wait in
 * the still until someone takes them. The cook collects instantly; anyone else (not the cook's gangmates) can steal
 * the finished doses by staying at the still for {@code labs.steal-seconds} without taking damage. The cook is warned
 * and the zone hears about it. A finished cook left unclaimed for {@code labs.open-after-minutes} can be taken at once.
 * The lab can't start a new cook until its still is empty. Stills are saved in undercroft-data.yml. A floating text
 * display above each lab shows everyone its status (drug, batch, time left, doses ready, the cook, a steal underway).
 */
final class LabManager {
    private final UndercroftManager uc;
    /** Batch size each player last picked on the selector. Memory only. */
    private final Map<UUID, Integer> picked = new HashMap<>();
    /** Thief -> steal in progress. */
    private final Map<UUID, Steal> steals = new HashMap<>();
    private int saveIn = 30;

    /** Floating status above each lab (non-persistent text displays, respawned when missing). */
    private final Map<String, TextDisplay> signs = new HashMap<>();

    private static final class Steal {
        final LabSite lab;
        final String thief;
        int left;

        Steal(LabSite lab, String thief, int seconds) {
            this.lab = lab;
            this.thief = thief;
            this.left = seconds;
        }
    }

    LabManager(UndercroftManager uc) { this.uc = uc; }

    /** The lab whose block this is, or null. */
    LabSite labAt(Block b) {
        if (b == null || b.getType() != uc.cfg().labBlock || !uc.world.isWorld(b.getWorld())) return null;
        for (LabSite s : uc.cfg().labs.values()) {
            if (b.getX() == s.x() && b.getZ() == s.z() && Math.abs(b.getY() - (uc.cfg().floorY + 1)) <= 1) return s;
        }
        return null;
    }

    // ---- timing ----

    /** Most batches one cook can queue at this lab. */
    int maxBatches(LabSite lab) {
        List<Integer> mb = uc.cfg().maxBatches;
        int ring = Math.max(1, uc.world.ringOfX(lab.x()));
        return mb.get(Math.min(ring, mb.size()) - 1);
    }

    private int extraSeconds(Recipe r) {
        return Math.max(1, (int) Math.round(r.seconds() * uc.cfg().extraBatchTime));
    }

    private int cookSeconds(Recipe r, int batches) {
        return r.seconds() + (batches - 1) * extraSeconds(r);
    }

    /** Batches of this still fully cooked so far (collected or not). */
    private int done(Still s) {
        Recipe r = uc.cfg().recipes.get(s.recipe);
        if (r == null) return s.batches;
        if (s.elapsed < r.seconds()) return 0;
        return Math.min(s.batches, 1 + (s.elapsed - r.seconds()) / extraSeconds(r));
    }

    /** Real seconds left on a cook, after the cook's speed. */
    private int left(Still s, Recipe r) {
        double speed = s.speed <= 0 ? 1 : s.speed;
        return (int) Math.ceil(Math.max(0, cookSeconds(r, s.batches) - s.elapsed - s.carry) / speed);
    }

    private int waiting(Still s) { return Math.max(0, done(s) - s.taken); }

    private boolean finished(Still s) { return done(s) >= s.batches; }

    /** Finished long enough ago that anyone can grab it without a steal. */
    private boolean open(Still s) {
        return s.doneAt > 0 && System.currentTimeMillis() - s.doneAt >= uc.cfg().openAfterMinutes * 60_000L;
    }

    private int doses(LabSite lab, Recipe r) {
        int ring = uc.world.ringOfX(lab.x());
        return r.doses() + Math.max(0, ring - 1) * uc.cfg().bonusDoses;
    }

    private String stimName(String id) {
        Stim s = uc.cfg().stims.get(id);
        return s == null ? id : s.name();
    }

    // ---- menu ----

    void open(Player p, LabSite lab) {
        Still still = uc.store.stills.get(lab.id());
        if (still == null) openCook(p, lab);
        else openStill(p, lab, still);
        p.playSound(Sound.sound(Key.key("block.brewing_stand.brew"), Sound.Source.BLOCK, 0.6f, 0.7f));
    }

    private List<String> labInfo(LabSite lab) {
        UndercroftConfig cfg = uc.cfg();
        UndercroftStore.Controller c = uc.store.controllers.get(lab.id());
        List<String> info = new ArrayList<>();
        info.add("<gray>Ring <white>" + uc.world.ringOfX(lab.x()));
        info.add(c == null ? "<gray>Nobody controls this lab." : "<gray>Controlled by <white>" + c.name());
        if (c != null) info.add("<gray>They take <white>" + Math.round(cfg.controllerCut * 100) + "%</white> of every haul.");
        return info;
    }

    /** Empty still: the batch selector and recipes. */
    private void openCook(Player p, LabSite lab) {
        UndercroftConfig cfg = uc.cfg();
        int max = maxBatches(lab);
        int pick = Math.min(picked.getOrDefault(p.getUniqueId(), 1), max);
        Menu m = new Menu(4, "<#3a3028>" + Text.MM.stripTags(lab.name()).toUpperCase());
        List<String> info = labInfo(lab);
        info.add("");
        info.add("<gray>Cook up to <white>" + max + "</white> batches at once here.");
        info.add("<gray>Extra batches cook <white>" + Math.round(100 - cfg.extraBatchTime * 100) + "%</white> faster.");
        info.add("");
        info.add("<gray>The still cooks on its own. Come back");
        info.add("<gray>to collect: anyone else can steal");
        info.add("<gray>finished doses left in it.");
        m.set(4, Menu.icon(Material.BREWING_STAND, "ui/info", lab.name(), info), null);

        int slot = 10;
        for (String rid : lab.recipes()) {
            Recipe r = cfg.recipes.get(rid);
            Stim s = cfg.stims.get(rid);
            if (r == null || s == null || slot > 16) continue;
            int doses = doses(lab, r);
            int can = Math.min(max, affordable(p, r));
            int cook = Math.min(pick, can);
            List<String> lore = new ArrayList<>();
            lore.add("");
            lore.add("<gray>Per batch:");
            for (Map.Entry<String, Integer> e : r.ingredients().entrySet()) {
                int have = count(p, e.getKey());
                Ingredient ing = cfg.ingredients.get(e.getKey());
                boolean enough = have >= e.getValue();
                lore.add((enough ? "<green>✔ " : "<red>✘ ") + "<white>" + e.getValue() + "x </white>"
                        + (ing == null ? e.getKey() : ing.name()) + " <dark_gray>(" + have + ")");
            }
            lore.add("<gray>Makes <white>" + doses + "</white> doses in <white>" + r.seconds() + "s"
                    + "<gray>, <white>+" + extraSeconds(r) + "s</white> per extra batch");
            lore.add("");
            if (can <= 0) {
                lore.add("<red>Missing ingredients");
            } else {
                lore.add("<gray>You have enough for <white>" + can + "</white> batch" + (can == 1 ? "" : "es")
                        + (affordable(p, r) > max ? " <dark_gray>(lab max " + max + ")" : ""));
                lore.add("<#c8743a>Click</#c8743a> <gray>to cook <white>" + cook + "x</white> → <white>" + cook * doses
                        + "</white> doses in <white>" + cookSeconds(r, cook) + "s");
                if (cook < can) {
                    lore.add("<#c8743a>Shift-click</#c8743a> <gray>to cook all <white>" + can + "x</white> → <white>" + can * doses
                            + "</white> doses in <white>" + cookSeconds(r, can) + "s");
                }
            }
            ItemStack icon = Menu.withLore(uc.items.stim(rid, Math.max(1, Math.min(64, Math.max(1, cook) * doses))), lore);
            final int fCook = cook, fCan = can;
            m.set(slot, icon, e -> {
                p.closeInventory();
                start(p, lab, r, e.isShiftClick() ? fCan : fCook);
            });
            slot += 2;
        }

        // Batch selector: the sizes this lab allows, then Max. The pick is remembered until restart.
        List<Integer> sizes = new ArrayList<>();
        for (int v : cfg.batchSizes) if (v < max) sizes.add(v);
        sizes.add(max);
        int bs = 22 - sizes.size() / 2;
        for (int i = 0; i < sizes.size(); i++) {
            int v = sizes.get(i);
            boolean isMax = i == sizes.size() - 1;
            boolean sel = v == pick;
            String label = isMax ? "Max (" + max + ")" : v + "x";
            ItemStack b = Menu.icon(sel ? Material.LIME_STAINED_GLASS_PANE : Material.PAPER, sel ? "ui/confirm" : (isMax ? "ui/upgrade" : "ui/add"),
                    (sel ? "<green>" : "<#c8743a>") + "Batch: " + label,
                    sel ? List.of("<gray>Selected.") : List.of("<gray>Click to cook <white>" + v + "</white> batches at a time.",
                            "<dark_gray>Fewer if you run out of ingredients."));
            if (sel && v > 1) b.setAmount(Math.min(64, v));
            m.set(bs++, b, e -> {
                picked.put(p.getUniqueId(), v);
                openCook(p, lab);
            });
        }
        m.set(31, Menu.icon(Material.BARRIER, "ui/close", "<gray>Close", List.of()), e -> p.closeInventory());
        m.open(p);
    }

    /** Busy still: progress, and collect (the cook) or steal (anyone else). */
    private void openStill(Player p, LabSite lab, Still still) {
        Recipe r = uc.cfg().recipes.get(still.recipe);
        int perBatch = r == null ? 0 : doses(lab, r);
        int ready = waiting(still) * perBatch;
        boolean mine = still.owner.equals(p.getUniqueId());
        Menu m = new Menu(3, "<#3a3028>" + Text.MM.stripTags(lab.name()).toUpperCase());

        List<String> info = labInfo(lab);
        info.add("");
        info.add("<gray>Cook: <white>" + (mine ? "you" : still.ownerName));
        info.add("<gray>Recipe: <white>" + still.batches + "x</white> " + stimName(still.recipe));
        if (finished(still)) {
            info.add("<green>Done.");
        } else if (r != null) {
            info.add("<gray>Batch <white>" + (done(still) + 1) + "/" + still.batches + "</white>, <white>"
                    + left(still, r) + "s</white> left");
        }
        info.add("<gray>Waiting in the still: <white>" + ready + "</white> doses");
        m.set(4, Menu.icon(Material.BREWING_STAND, "ui/info", lab.name(), info), null);

        List<String> lore = new ArrayList<>();
        lore.add("");
        if (ready <= 0) {
            lore.add("<gray>Nothing bottled yet.");
            m.set(13, Menu.withLore(uc.items.stim(still.recipe, 1), lore), null);
        } else if (mine) {
            lore.add("<#c8743a>Click</#c8743a> <gray>to collect <white>" + ready + "</white> doses.");
            if (!finished(still)) lore.add("<dark_gray>The rest keeps cooking.");
            m.set(13, Menu.withLore(uc.items.stim(still.recipe, Math.min(64, ready)), lore), e -> {
                p.closeInventory();
                collect(p, lab, false);
            });
        } else if (crewmate(p, still)) {
            lore.add("<gray>Your crewmate's batch. Hands off.");
            m.set(13, Menu.withLore(uc.items.stim(still.recipe, Math.min(64, ready)), lore), null);
        } else if (open(still)) {
            lore.add("<gray>Left unclaimed. Nobody's watching it.");
            lore.add("<#c8743a>Click</#c8743a> <gray>to take <white>" + ready + "</white> doses.");
            m.set(13, Menu.withLore(uc.items.stim(still.recipe, Math.min(64, ready)), lore), e -> {
                p.closeInventory();
                collect(p, lab, true);
            });
        } else {
            lore.add("<#ff5040>Click</#ff5040> <gray>to steal <white>" + ready + "</white> doses.");
            lore.add("<gray>Stay within <white>" + (int) uc.cfg().stealRadius + "</white> blocks for <white>"
                    + uc.cfg().stealSeconds + "s</white> without");
            lore.add("<gray>getting hit. " + still.ownerName + " will be warned.");
            m.set(13, Menu.withLore(uc.items.stim(still.recipe, Math.min(64, ready)), lore), e -> {
                p.closeInventory();
                startSteal(p, lab);
            });
        }
        m.set(22, Menu.icon(Material.BARRIER, "ui/close", "<gray>Close", List.of()), e -> p.closeInventory());
        m.open(p);
    }

    private boolean crewmate(Player p, Still still) {
        return Services.find(GangService.class).map(g -> g.sameGang(p.getUniqueId(), still.owner)).orElse(false);
    }

    // ---- ingredients ----

    /** How many batches of this recipe the player's ingredients cover (uncapped). */
    private int affordable(Player p, Recipe r) {
        int n = Integer.MAX_VALUE;
        for (Map.Entry<String, Integer> e : r.ingredients().entrySet()) n = Math.min(n, count(p, e.getKey()) / e.getValue());
        return n == Integer.MAX_VALUE ? 0 : n;
    }

    private int count(Player p, String ingredient) {
        int n = 0;
        for (ItemStack it : p.getInventory().getContents()) if (uc.items.is(it, Kind.INGREDIENT, ingredient)) n += it.getAmount();
        return n;
    }

    private void take(Player p, String ingredient, int want) {
        ItemStack[] c = p.getInventory().getContents();
        for (int i = 0; i < c.length && want > 0; i++) {
            if (!uc.items.is(c[i], Kind.INGREDIENT, ingredient)) continue;
            int use = Math.min(want, c[i].getAmount());
            c[i].setAmount(c[i].getAmount() - use);
            p.getInventory().setItem(i, c[i].getAmount() <= 0 ? null : c[i]);
            want -= use;
        }
    }

    // ---- cooking ----

    /** The lab this player has a still going in, or null. */
    private String stillOf(UUID id) {
        for (Map.Entry<String, Still> e : uc.store.stills.entrySet()) if (e.getValue().owner.equals(id)) return e.getKey();
        return null;
    }

    void start(Player p, LabSite lab, Recipe r, int batches) {
        if (uc.store.stills.containsKey(lab.id())) { Text.send(p, "<red>This still is in use."); return; }
        String other = stillOf(p.getUniqueId());
        if (other != null) {
            LabSite o = uc.cfg().labs.get(other);
            Text.send(p, "<red>You already have a cook going at " + (o == null ? other : o.name()) + "<red>. Collect it first.");
            return;
        }
        // Re-check against the inventory now (it may have changed since the menu opened).
        batches = Math.min(Math.min(batches, maxBatches(lab)), affordable(p, r));
        if (batches <= 0) { Text.send(p, "<red>You're missing ingredients."); return; }
        for (Map.Entry<String, Integer> e : r.ingredients().entrySet()) take(p, e.getKey(), e.getValue() * batches);
        Still still = new Still(p.getUniqueId(), p.getName(), r.id(), batches);
        // Chemistry skill: faster cooks, and stills that take thieves longer to crack. Fixed for this cook.
        still.speed = Math.max(0.1, dev.spacepunk.prison.api.Perks.multiplier(p.getUniqueId(), dev.spacepunk.prison.api.Perks.CHEM_SPEED));
        still.guard = Math.max(0.1, dev.spacepunk.prison.api.Perks.multiplier(p.getUniqueId(), dev.spacepunk.prison.api.Perks.CHEM_GUARD));
        uc.store.stills.put(lab.id(), still);
        uc.store.save();
        Text.send(p, "<gray>The still starts to hiss: <white>" + batches + "x</white> " + stimName(r.id()) + "<gray>, ready in <white>"
                + left(still, r) + "s</white>. It cooks on its own; come back to collect before someone else does.");
        if (uc.cfg().announceCooking) {
            uc.broadcastZone("<#c070ff>Someone is cooking at " + lab.name() + "<#c070ff>. Smells like profit.");
        }
    }

    /** Hands every finished batch waiting in the still to {@code p} (the cook, a thief, or anyone once it's unclaimed). */
    private void collect(Player p, LabSite lab, boolean taken) {
        Still still = uc.store.stills.get(lab.id());
        Recipe r = still == null ? null : uc.cfg().recipes.get(still.recipe);
        if (still == null || r == null) { Text.send(p, "<red>The still is empty."); return; }
        int batches = waiting(still);
        if (batches <= 0) { Text.send(p, "<red>Nothing's bottled yet."); return; }
        still.taken += batches;
        boolean mine = still.owner.equals(p.getUniqueId());
        if (finished(still) && still.taken >= still.batches) uc.store.stills.remove(lab.id());
        uc.store.save();
        cancelStealsAt(lab, mine ? "<red>" + still.ownerName + " came back for the batch." : "<red>Someone beat you to it.", p.getUniqueId());

        int doses = doses(lab, r) * batches;
        if (mine) {
            // Clean Glassware / Pure Batch / Master Cook (Chemistry perks): extra doses on your own collect.
            double extra = doses * Math.max(0, dev.spacepunk.prison.api.Perks.value(p.getUniqueId(), dev.spacepunk.prison.api.Perks.CHEM_DOSES));
            int whole = (int) Math.floor(extra);
            if (java.util.concurrent.ThreadLocalRandom.current().nextDouble() < extra - whole) whole++;
            doses += whole;
            dev.spacepunk.prison.api.Skills.activity(p, dev.spacepunk.prison.api.Skills.CHEMISTRY, "dose", doses,
                    "ring:" + uc.world.ringOfX(lab.x()));
        }
        UndercroftStore.Controller ctl = uc.store.controllers.get(lab.id());
        int cut = ctl == null ? 0 : (int) Math.floor(doses * uc.cfg().controllerCut);
        StimCookedEvent ev = new StimCookedEvent(p, lab.id(), r.id(), doses - cut, ctl == null ? null : ctl.id(), cut);
        uc.plugin().getServer().getPluginManager().callEvent(ev);
        if (ev.amount() > 0) uc.give(p, uc.items.stim(r.id(), ev.amount()));
        String what = "<white>" + ev.amount() + "x</white> " + stimName(r.id())
                + (cut > 0 ? "<gray> (" + cut + " went to " + ctl.name() + "<gray>)" : "");
        p.playSound(Sound.sound(Key.key("block.brewing_stand.brew"), Sound.Source.BLOCK, 1f, 1.4f));
        if (mine) {
            Text.send(p, "<gray>Collected " + what + "<gray>.");
            return;
        }
        Text.send(p, "<gray>" + (taken ? "You pocket " : "You steal ") + what + "<gray> from " + still.ownerName + "<gray>'s still.");
        Player owner = uc.plugin().getServer().getPlayer(still.owner);
        if (owner != null) Text.send(owner, "<red>" + p.getName() + " " + (taken ? "took" : "stole") + " " + doses
                + " doses of your " + stimName(r.id()) + "<red> from " + lab.name() + "<red>.");
        if (!taken) uc.broadcastZone("<#ff5040>" + p.getName() + " cleaned out " + still.ownerName + "'s still at " + lab.name() + "<#ff5040>.");
    }

    // ---- stealing ----

    private void startSteal(Player p, LabSite lab) {
        Still still = uc.store.stills.get(lab.id());
        if (still == null || waiting(still) <= 0) { Text.send(p, "<red>Nothing to steal."); return; }
        if (steals.containsKey(p.getUniqueId())) { Text.send(p, "<red>You're already working on a still."); return; }
        for (Steal s : steals.values()) {
            if (s.lab.id().equals(lab.id())) { Text.send(p, "<red>Someone else is already cracking this still."); return; }
        }
        // Booby Trap / Tripwire (the cook's Chemistry) slow thieves; Light Fingers (the thief's Smuggling) speeds them up.
        int secs = Math.max(1, (int) Math.round(uc.cfg().stealSeconds * still.guard
                * dev.spacepunk.prison.api.Perks.multiplier(p.getUniqueId(), dev.spacepunk.prison.api.Perks.SMUGGLE_CRACK)));
        steals.put(p.getUniqueId(), new Steal(lab, p.getName(), secs));
        Text.send(p, "<gray>You start cracking the still. Stay close, don't get hit.");
        Player owner = uc.plugin().getServer().getPlayer(still.owner);
        if (owner != null) {
            Text.send(owner, "<#ff5040>⚠ " + p.getName() + " is stealing your " + stimName(still.recipe) + "<#ff5040> at " + lab.name()
                    + "<#ff5040>! " + secs + "s to stop them.");
            owner.playSound(Sound.sound(Key.key("block.note_block.bell"), Sound.Source.MASTER, 1f, 0.6f));
        }
        uc.broadcastZone("<#ff5040>" + p.getName() + " is cracking a still at " + lab.name() + "<#ff5040>.");
    }

    private void endSteal(UUID thief, String why) {
        Steal s = steals.remove(thief);
        if (s == null) return;
        Player p = uc.plugin().getServer().getPlayer(thief);
        if (p != null && why != null) Text.send(p, why);
    }

    private void cancelStealsAt(LabSite lab, String why, UUID except) {
        for (Map.Entry<UUID, Steal> e : new ArrayList<>(steals.entrySet())) {
            if (e.getValue().lab.id().equals(lab.id()) && !e.getKey().equals(except)) endSteal(e.getKey(), why);
        }
    }

    /** A thief took damage: the steal is interrupted. */
    void hurt(Player p) {
        if (steals.containsKey(p.getUniqueId())) endSteal(p.getUniqueId(), "<red>You got hit. The steal is off.");
    }

    void quit(Player p) {
        endSteal(p.getUniqueId(), null);
        picked.remove(p.getUniqueId());
    }

    /** The cook logs in: remind them where their batch is. */
    void join(Player p) {
        String lab = stillOf(p.getUniqueId());
        if (lab == null) return;
        Still s = uc.store.stills.get(lab);
        LabSite site = uc.cfg().labs.get(lab);
        int ready = waiting(s);
        if (ready > 0) Text.send(p, "<#c070ff>Your " + stimName(s.recipe) + "<#c070ff> is waiting at "
                + (site == null ? lab : site.name()) + "<#c070ff>. Get it before someone else does.");
    }

    // ---- ticking ----

    /** Every second. */
    void tick() {
        World w = uc.world.world();
        boolean dirty = false;
        for (Map.Entry<String, Still> e : uc.store.stills.entrySet()) {
            LabSite lab = uc.cfg().labs.get(e.getKey());
            Still s = e.getValue();
            if (lab == null) continue;
            Location at = w == null ? null : uc.world.labLocation(w, lab);
            if (!finished(s)) {
                int before = done(s);
                s.carry += s.speed <= 0 ? 1 : s.speed;
                int step = (int) Math.floor(s.carry);
                s.carry -= step;
                s.elapsed += step;
                int now = done(s);
                if (now > before) {
                    dirty = true;
                    Player owner = uc.plugin().getServer().getPlayer(s.owner);
                    if (finished(s)) {
                        s.doneAt = System.currentTimeMillis();
                        if (owner != null) {
                            Text.send(owner, "<#c070ff>Your " + s.batches + "x " + stimName(s.recipe) + "<#c070ff> is done at "
                                    + lab.name() + "<#c070ff>. Go collect it before someone steals it.");
                            owner.playSound(Sound.sound(Key.key("block.brewing_stand.brew"), Sound.Source.MASTER, 1f, 1.4f));
                        }
                    } else if (owner != null && uc.world.isWorld(owner.getWorld())) {
                        Text.send(owner, "<gray>Batch <white>" + now + "/" + s.batches + "</white> bottled at " + lab.name() + "<gray>.");
                    }
                }
                if (at != null) {
                    w.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, at.clone().add(0, 0.8, 0), 1, 0.1, 0.1, 0.1, 0.01);
                    w.spawnParticle(Particle.WITCH, at.clone().add(0, 0.6, 0), 3, 0.2, 0.2, 0.2, 0.01);
                }
            } else if (at != null) {
                w.spawnParticle(Particle.HAPPY_VILLAGER, at.clone().add(0, 0.9, 0), 2, 0.25, 0.2, 0.25, 0);
            }
        }

        for (Map.Entry<UUID, Steal> e : new ArrayList<>(steals.entrySet())) {
            Player p = uc.plugin().getServer().getPlayer(e.getKey());
            Steal st = e.getValue();
            Still s = uc.store.stills.get(st.lab.id());
            if (p == null || w == null || p.isDead() || !p.getWorld().equals(w) || s == null || waiting(s) <= 0) {
                endSteal(e.getKey(), "<red>The steal fell through.");
                continue;
            }
            Location at = uc.world.labLocation(w, st.lab);
            double r = uc.cfg().stealRadius;
            if (p.getLocation().distanceSquared(at) > r * r) {
                endSteal(e.getKey(), "<red>You backed off. The steal is off.");
                continue;
            }
            st.left--;
            p.playSound(Sound.sound(Key.key("block.chain.hit"), Sound.Source.BLOCK, 0.6f, 0.8f));
            if (st.left <= 0) {
                endSteal(e.getKey(), null);
                collect(p, st.lab, false);
            }
        }

        updateSigns(w);

        if (dirty || --saveIn <= 0) {
            saveIn = 30;
            if (!uc.store.stills.isEmpty() || dirty) uc.store.save();
        }
    }

    // ---- floating status ----

    private void updateSigns(World w) {
        if (w == null) return;
        for (LabSite lab : uc.cfg().labs.values()) {
            Location at = uc.world.labLocation(w, lab).clone().add(0, 1.9, 0);
            TextDisplay d = signs.get(lab.id());
            if (!at.isChunkLoaded()) {
                if (d != null) { d.remove(); signs.remove(lab.id()); }
                continue;
            }
            if (d == null || !d.isValid()) {
                d = w.spawn(at, TextDisplay.class, e -> {
                    e.setPersistent(false);
                    e.setBillboard(Display.Billboard.CENTER);
                    e.setShadowed(true);
                    e.setViewRange(0.5f);
                    e.setLineWidth(220);
                });
                signs.put(lab.id(), d);
            }
            d.text(Text.mm(signText(lab)));
        }
    }

    private String signText(LabSite lab) {
        Still s = uc.store.stills.get(lab.id());
        StringBuilder b = new StringBuilder("<bold>").append(lab.name()).append("</bold>");
        if (s == null) return b.append("\n<gray>Still is empty · right-click to cook").toString();
        Recipe r = uc.cfg().recipes.get(s.recipe);
        int perBatch = r == null ? 0 : doses(lab, r);
        int ready = waiting(s) * perBatch;
        b.append("\n<white>").append(s.batches).append("x ").append(stimName(s.recipe));
        if (!finished(s) && r != null) {
            int left = left(s, r);
            b.append("\n<#c070ff>Cooking").append(s.batches > 1 ? " <gray>· batch <white>" + (done(s) + 1) + "/" + s.batches : "")
                    .append(" <gray>· <white>").append(left).append("s");
            if (ready > 0) b.append("\n<green>").append(ready).append(" doses ready for pickup");
        } else if (ready > 0) {
            b.append(open(s) ? "\n<#ffb040>Left unclaimed · free to take" : "\n<green><bold>READY FOR PICKUP</bold> <gray>· <white>" + ready + " doses");
        }
        b.append("\n<gray>Cook: <white>").append(s.ownerName);
        for (Steal st : steals.values()) {
            if (st.lab.id().equals(lab.id())) b.append("\n<#ff5040>⚠ ").append(st.thief).append(" is stealing it · ").append(Math.max(0, st.left)).append("s");
        }
        return b.toString();
    }

    private void removeSigns() {
        for (TextDisplay d : signs.values()) if (d != null && d.isValid()) d.remove();
        signs.clear();
    }

    /** Plugin disable / regenerate: drop steals in progress and floating signs, and save the stills (they resume on start). */
    void cancelAll() {
        for (UUID id : new ArrayList<>(steals.keySet())) endSteal(id, "<red>The lab shut down.");
        removeSigns();
        uc.store.save();
    }
}
