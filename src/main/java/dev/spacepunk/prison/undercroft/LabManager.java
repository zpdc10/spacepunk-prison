package dev.spacepunk.prison.undercroft;

import dev.spacepunk.prison.api.event.StimCookedEvent;
import dev.spacepunk.prison.undercroft.Contraband.Kind;
import dev.spacepunk.prison.undercroft.UndercroftConfig.Ingredient;
import dev.spacepunk.prison.undercroft.UndercroftConfig.LabSite;
import dev.spacepunk.prison.undercroft.UndercroftConfig.Recipe;
import dev.spacepunk.prison.undercroft.UndercroftConfig.Stim;
import dev.spacepunk.prison.util.Text;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Drug labs: pick a recipe and a batch size, stay close while it cooks, walk away with stims (minus the controller's
 * cut). A cook can queue several batches of one recipe; each batch after the first takes only
 * {@code labs.extra-batch-time} of the recipe's time. Walking away ruins only the batch in the pot: finished batches
 * are bottled and handed over, and ingredients for batches not started yet are returned.
 */
final class LabManager {
    private final UndercroftManager uc;
    private final Map<UUID, Cook> cooks = new HashMap<>();
    /** Batch size each player last picked on the selector (0 = Max). Memory only. */
    private final Map<UUID, Integer> picked = new HashMap<>();

    private static final class Cook {
        final LabSite lab;
        final Recipe recipe;
        final int batches, first, extra, total;
        int elapsed;
        final BossBar bar;

        Cook(LabSite lab, Recipe recipe, int batches, int extra, BossBar bar) {
            this.lab = lab;
            this.recipe = recipe;
            this.batches = batches;
            this.first = recipe.seconds();
            this.extra = extra;
            this.total = first + (batches - 1) * extra;
            this.bar = bar;
        }

        /** Batches fully cooked so far. */
        int done() {
            if (elapsed < first) return 0;
            return Math.min(batches, 1 + (elapsed - first) / extra);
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

    /** How many batches of this recipe the player's ingredients cover (uncapped). */
    private int affordable(Player p, Recipe r) {
        int n = Integer.MAX_VALUE;
        for (Map.Entry<String, Integer> e : r.ingredients().entrySet()) n = Math.min(n, count(p, e.getKey()) / e.getValue());
        return n == Integer.MAX_VALUE ? 0 : n;
    }

    void open(Player p, LabSite lab) {
        UndercroftConfig cfg = uc.cfg();
        int max = maxBatches(lab);
        int pick = picked.getOrDefault(p.getUniqueId(), 1);
        if (pick > max) pick = max;
        Menu m = new Menu(4, "<#3a3028>" + Text.MM.stripTags(lab.name()).toUpperCase());
        UndercroftStore.Controller c = uc.store.controllers.get(lab.id());
        List<String> info = new ArrayList<>();
        info.add("<gray>Ring <white>" + uc.world.ringOfX(lab.x()));
        info.add(c == null ? "<gray>Nobody controls this lab." : "<gray>Controlled by <white>" + c.name());
        if (c != null) info.add("<gray>They take <white>" + Math.round(cfg.controllerCut * 100) + "%</white> of every cook.");
        info.add("");
        info.add("<gray>Cook up to <white>" + max + "</white> batches at once here.");
        info.add("<gray>Extra batches cook <white>" + Math.round(100 - cfg.extraBatchTime * 100) + "%</white> faster.");
        info.add("");
        info.add("<gray>Stay within <white>" + (int) cfg.cookRadius + "</white> blocks until it's done.");
        info.add("<gray>Walk away and the batch in the pot is ruined;");
        info.add("<gray>finished batches and unused ingredients are yours.");
        UUID busy = uc.cooking.get(lab.id());
        if (busy != null) info.add("<red>Someone is cooking here right now.");
        m.set(4, Menu.icon(Material.BREWING_STAND, "ui/info", lab.name(), info), null);

        int slot = 10;
        for (String rid : lab.recipes()) {
            Recipe r = cfg.recipes.get(rid);
            Stim s = cfg.stims.get(rid);
            if (r == null || s == null || slot > 16) continue;
            int doses = doses(lab, r);
            int can = Math.min(max, affordable(p, r));
            int want = pick == 0 ? max : pick;
            int cook = Math.min(want, can);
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
        sizes.add(0);
        int bs = 22 - sizes.size() / 2;
        for (int v : sizes) {
            boolean sel = v == pick || (v == 0 && pick == max) || (v == 0 && pick == 0);
            String label = v == 0 ? "Max (" + max + ")" : v + "x";
            ItemStack b = Menu.icon(sel ? Material.LIME_STAINED_GLASS_PANE : Material.PAPER, sel ? "ui/confirm" : (v == 0 ? "ui/upgrade" : "ui/add"),
                    (sel ? "<green>" : "<#c8743a>") + "Batch: " + label,
                    sel ? List.of("<gray>Selected.") : List.of("<gray>Click to cook <white>" + (v == 0 ? max : v) + "</white> batches at a time.",
                            "<dark_gray>Fewer if you run out of ingredients."));
            if (sel && v > 1) b.setAmount(Math.min(64, v));
            final int fv = v;
            m.set(bs++, b, e -> {
                picked.put(p.getUniqueId(), fv == 0 ? max : fv);
                open(p, lab);
            });
        }
        m.set(31, Menu.icon(Material.BARRIER, "ui/close", "<gray>Close", List.of()), e -> p.closeInventory());
        m.open(p);
        p.playSound(Sound.sound(Key.key("block.brewing_stand.brew"), Sound.Source.BLOCK, 0.6f, 0.7f));
    }

    private int doses(LabSite lab, Recipe r) {
        int ring = uc.world.ringOfX(lab.x());
        return r.doses() + Math.max(0, ring - 1) * uc.cfg().bonusDoses;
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

    void start(Player p, LabSite lab, Recipe r, int batches) {
        if (cooks.containsKey(p.getUniqueId())) { Text.send(p, "<red>You're already cooking a batch."); return; }
        if (uc.cooking.containsKey(lab.id())) { Text.send(p, "<red>This lab is in use."); return; }
        // Re-check against the inventory now (it may have changed since the menu opened).
        batches = Math.min(Math.min(batches, maxBatches(lab)), affordable(p, r));
        if (batches <= 0) { Text.send(p, "<red>You're missing ingredients."); return; }
        for (Map.Entry<String, Integer> e : r.ingredients().entrySet()) take(p, e.getKey(), e.getValue() * batches);
        Stim s = uc.cfg().stims.get(r.id());
        String name = s == null ? r.id() : s.name();
        BossBar bar = BossBar.bossBar(Text.mm("<#c070ff>Cooking " + name), 0f, BossBar.Color.PURPLE, BossBar.Overlay.NOTCHED_10);
        p.showBossBar(bar);
        Cook c = new Cook(lab, r, batches, extraSeconds(r), bar);
        cooks.put(p.getUniqueId(), c);
        uc.cooking.put(lab.id(), p.getUniqueId());
        updateBar(c);
        Text.send(p, "<gray>The still starts to hiss: <white>" + batches + "x</white> " + name + "<gray>, <white>"
                + c.total + "s</white>. Stay close.");
        if (uc.cfg().announceCooking) {
            uc.broadcastZone("<#c070ff>Someone is cooking at " + lab.name() + "<#c070ff>. Smells like profit.");
        }
    }

    private void updateBar(Cook c) {
        Stim s = uc.cfg().stims.get(c.recipe.id());
        String name = s == null ? c.recipe.id() : s.name();
        int left = Math.max(0, c.total - c.elapsed);
        c.bar.name(Text.mm("<#c070ff>Cooking " + name + (c.batches > 1 ? " <gray>· batch <white>" + Math.min(c.batches, c.done() + 1)
                + "/" + c.batches : "") + " <gray>· <white>" + left + "s"));
        c.bar.progress(Math.max(0f, Math.min(1f, c.elapsed / (float) c.total)));
    }

    /** Every second. */
    void tick() {
        World w = uc.world.world();
        for (Map.Entry<UUID, Cook> e : new ArrayList<>(cooks.entrySet())) {
            Player p = uc.plugin().getServer().getPlayer(e.getKey());
            Cook c = e.getValue();
            if (p == null || w == null || !p.getWorld().equals(w) || p.isDead()) {
                ruin(e.getKey(), p, c, "You left the lab. The batch in the pot boiled over.", false, null);
                continue;
            }
            Location lab = uc.world.labLocation(w, c.lab);
            if (p.getLocation().distanceSquared(lab) > uc.cfg().cookRadius * uc.cfg().cookRadius) {
                ruin(e.getKey(), p, c, "You wandered off. The batch in the pot is ruined.", false, null);
                continue;
            }
            int before = c.done();
            c.elapsed++;
            if (c.done() > before && c.done() < c.batches) {
                Text.send(p, "<gray>Batch <white>" + c.done() + "/" + c.batches + "</white> bottled.");
                p.playSound(Sound.sound(Key.key("block.brewing_stand.brew"), Sound.Source.BLOCK, 0.5f, 1.2f));
            }
            updateBar(c);
            w.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, lab.clone().add(0, 0.8, 0), 1, 0.1, 0.1, 0.1, 0.01);
            w.spawnParticle(Particle.WITCH, lab.clone().add(0, 0.6, 0), 3, 0.2, 0.2, 0.2, 0.01);
            if (c.elapsed >= c.total) finish(p, c);
        }
    }

    /** Ends a cook early: the batch in the pot is lost (unless {@code refundPot}), finished batches are handed over,
     * and ingredients for batches not started are returned (into {@code drops}, a death's drop list, when given). */
    private void ruin(UUID id, Player p, Cook c, String why, boolean refundPot, List<ItemStack> drops) {
        cooks.remove(id);
        uc.cooking.remove(c.lab.id());
        if (p == null) return;
        p.hideBossBar(c.bar);
        int done = c.done();
        int unstarted = Math.max(0, c.batches - done - (refundPot ? 0 : 1));
        Text.send(p, "<red>" + why);
        if (unstarted > 0) {
            for (Map.Entry<String, Integer> e : c.recipe.ingredients().entrySet()) {
                hand(p, uc.items.ingredient(e.getKey(), e.getValue() * unstarted), drops);
            }
            Text.send(p, "<gray>You salvage the ingredients for <white>" + unstarted + "</white> unstarted batch"
                    + (unstarted == 1 ? "" : "es") + ".");
        }
        if (done > 0) deliver(p, c, done, drops);
    }

    private void hand(Player p, ItemStack item, List<ItemStack> drops) {
        if (item == null) return;
        if (drops != null) drops.add(item);
        else uc.give(p, item);
    }

    /** The cook died: like the rest of their gear, finished doses and spare ingredients drop with them. */
    void died(Player p, List<ItemStack> drops) {
        Cook c = cooks.get(p.getUniqueId());
        if (c != null) ruin(p.getUniqueId(), p, c, "You went down. The batch in the pot boiled over.", false, drops);
    }

    /** The player is logging out: settle their cook while they're still here (finished batches and unused
     * ingredients go to their inventory, which a combat-logger then drops). */
    void quit(Player p) {
        Cook c = cooks.get(p.getUniqueId());
        if (c != null) ruin(p.getUniqueId(), p, c, "You left the lab. The batch in the pot boiled over.", false, null);
        picked.remove(p.getUniqueId());
    }

    private void finish(Player p, Cook c) {
        cooks.remove(p.getUniqueId());
        uc.cooking.remove(c.lab.id());
        p.hideBossBar(c.bar);
        deliver(p, c, c.batches, null);
        p.playSound(Sound.sound(Key.key("block.brewing_stand.brew"), Sound.Source.BLOCK, 1f, 1.4f));
    }

    /** Hands over {@code batches} finished batches as one {@link StimCookedEvent} (so the controller's cut is taken
     * from the whole cook, not rounded down per batch). */
    private void deliver(Player p, Cook c, int batches, List<ItemStack> drops) {
        int doses = doses(c.lab, c.recipe) * batches;
        UndercroftStore.Controller ctl = uc.store.controllers.get(c.lab.id());
        int cut = ctl == null ? 0 : (int) Math.floor(doses * uc.cfg().controllerCut);
        StimCookedEvent ev = new StimCookedEvent(p, c.lab.id(), c.recipe.id(), doses - cut, ctl == null ? null : ctl.id(), cut);
        uc.plugin().getServer().getPluginManager().callEvent(ev);
        if (ev.amount() > 0) hand(p, uc.items.stim(c.recipe.id(), ev.amount()), drops);
        Stim s = uc.cfg().stims.get(c.recipe.id());
        Text.send(p, "<gray>" + (batches < c.batches ? "Bottled" : "Cook done") + ": <white>" + ev.amount() + "x</white> "
                + (s == null ? c.recipe.id() : s.name())
                + (cut > 0 ? "<gray> (" + cut + " went to " + ctl.name() + "<gray>)" : "") + "<gray>.");
    }

    /** Plugin disable / reload: nobody's fault, so the batch in the pot is refunded too. */
    void cancelAll() {
        for (Map.Entry<UUID, Cook> e : new ArrayList<>(cooks.entrySet())) {
            ruin(e.getKey(), uc.plugin().getServer().getPlayer(e.getKey()), e.getValue(), "The lab shut down.", true, null);
        }
    }
}
