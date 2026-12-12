package dev.spacepunk.prison.drill;

import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.HudService;
import dev.spacepunk.prison.api.MineService;
import dev.spacepunk.prison.api.MiningService;
import dev.spacepunk.prison.api.ScrapService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.event.MineBlocksBrokenEvent;
import dev.spacepunk.prison.drill.SpecialConfig.Action;
import dev.spacepunk.prison.drill.SpecialConfig.Design;
import dev.spacepunk.prison.drill.SpecialConfig.Effect;
import dev.spacepunk.prison.drill.SpecialConfig.PartDef;
import dev.spacepunk.prison.drill.SpecialConfig.When;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.BoundingBox;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

/**
 * Special drills: rare drill parts (items), building drills from them at the Drill Forge, the hangar (install,
 * re-tune, dismantle), and running signature/quirk/flaw effects while mining and venting. Main thread.
 * Numbers live in special-drills.yml ({@link SpecialConfig}).
 */
public final class SpecialDrills {
    private final DrillManager drills;
    private final NamespacedKey partKey;
    private HeatManager heat;
    private Function<UUID, Block> lastTarget = id -> null;
    /** Guard so effects that break blocks never trigger more effects. */
    private boolean running;

    public SpecialDrills(Plugin plugin, DrillManager drills) {
        this.drills = drills;
        this.partKey = new NamespacedKey(plugin, "drill_part");
    }

    void heat(HeatManager heat) { this.heat = heat; }

    void lastTarget(Function<UUID, Block> f) { this.lastTarget = f; }

    public SpecialConfig cfg() { return drills.cfg().specials; }

    // ---- part items ----

    public ItemStack part(PartDef def, int amount) {
        ItemStack item = new ItemStack(def.material(), Math.max(1, Math.min(64, amount)));
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(partKey, PersistentDataType.STRING, def.id());
        meta.displayName(Text.item(def.coloredName()));
        if (cfg().useItemModels) meta.setItemModel(new NamespacedKey(DrillItems.NS, "drill_part/" + def.id()));
        meta.setEnchantmentGlintOverride(false);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        List<String> lore = new ArrayList<>();
        lore.add(def.tier().color() + def.tier().name() + " drill part");
        if (!def.lore().isEmpty()) lore.add("<#8a8070><i>" + def.lore());
        lore.add("");
        List<String> uses = new ArrayList<>();
        for (Design d : cfg().designs.values()) if (d.parts().containsKey(def.id())) uses.add(d.coloredName());
        if (!uses.isEmpty()) lore.add("<gray>Builds: " + String.join("<gray>, ", uses));
        lore.add("<gray>Build special drills at the Drill Forge: <white>/forge");
        lore.add("<dark_gray>Tradeable on the Black Market (/ah)");
        meta.lore(Text.lore(lore));
        item.setItemMeta(meta);
        dev.spacepunk.prison.util.Tooltips.custom(item);
        return item;
    }

    /** Drill part id of an item, or null. */
    public String partId(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(partKey, PersistentDataType.STRING);
    }

    public int countParts(Player p, String partId) {
        int n = 0;
        for (ItemStack it : p.getInventory().getStorageContents()) if (partId.equals(partId(it))) n += it.getAmount();
        return n;
    }

    private void takeParts(Player p, String partId, int amount) {
        PlayerInventory inv = p.getInventory();
        ItemStack[] contents = inv.getStorageContents();
        for (int i = 0; i < contents.length && amount > 0; i++) {
            if (!partId.equals(partId(contents[i]))) continue;
            int n = Math.min(amount, contents[i].getAmount());
            contents[i].setAmount(contents[i].getAmount() - n);
            if (contents[i].getAmount() <= 0) contents[i] = null;
            amount -= n;
        }
        inv.setStorageContents(contents);
    }

    /** Marks every drill part in the inventory as seen (bought or traded ones too). */
    public void scanSeen(Player p) {
        DrillData d = drills.data(p.getUniqueId());
        if (d == null) return;
        boolean changed = false;
        for (ItemStack it : p.getInventory().getStorageContents()) {
            String id = partId(it);
            if (id != null && cfg().part(id) != null) changed |= d.partsSeen.add(id);
        }
        if (changed) drills.save(p.getUniqueId());
    }

    // ---- part finds ----

    /**
     * Rolls one drill part find for a source (special-drills.yml sources:). deck limits mining parts to their deck.
     * If no part lists the source (e.g. "boss"), any part can drop. Returns the part found, or null.
     */
    public PartDef rollPart(Player p, String source, int deck, double multiplier) {
        double chance = cfg().sources.getOrDefault(source, 0.0) * multiplier;
        if (chance <= 0 || ThreadLocalRandom.current().nextDouble() >= chance) return null;
        return givePart(p, source, deck);
    }

    /** Gives a random part of a source (no chance roll). */
    public PartDef givePart(Player p, String source, int deck) {
        List<PartDef> pool = new ArrayList<>();
        for (PartDef part : cfg().parts.values()) {
            if (!part.source().equals(source)) continue;
            if ("mining".equals(source) && deck > 0 && !part.decks().isEmpty() && !part.decks().contains(deck)) continue;
            pool.add(part);
        }
        if (pool.isEmpty() && !"mining".equals(source)) pool.addAll(cfg().parts.values());
        if (pool.isEmpty()) return null;
        PartDef part = pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
        give(p, part, 1, true);
        return part;
    }

    /** Gives parts (inventory first, the rest at the player's feet) and announces it. */
    public void give(Player p, PartDef part, int amount, boolean announce) {
        drills.give(p, part(part, amount));
        DrillData d = drills.data(p.getUniqueId());
        boolean first = false;
        if (d != null) {
            first = d.partsSeen.add(part.id());
            d.partsFound += amount;
            drills.save(p.getUniqueId());
        }
        if (!announce) return;
        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 0.8f);
        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.7f, 1.5f);
        p.showTitle(Title.title(Text.mm(part.coloredName()),
                Text.mm(first ? "<gold>New drill part! <gray>See what it builds: <white>/forge" : "<gray>Drill part found")));
        Component name = Text.mm(part.coloredName()).hoverEvent(part(part, 1).asHoverEvent());
        if (part.tier().broadcast()) {
            Bukkit.broadcast(Text.mm(Text.PREFIX + "<white>" + p.getName() + "</white> <gray>found a drill part: ").append(name));
        } else {
            p.sendMessage(Text.mm(Text.PREFIX + "<gray>You found a drill part: ").append(name));
        }
    }

    // ---- building ----

    public enum Check { OK, HANGAR_FULL, FRAME, GRADE, PRESTIGE, PARTS, SCRAP, TOKENS }

    /** First thing stopping the player building a design, or OK. */
    public Check check(Player p, Design des) {
        DrillData d = drills.data(p.getUniqueId());
        if (d == null) return Check.GRADE;
        if (d.hangar.size() >= cfg().hangarSize) return Check.HANGAR_FULL;
        if (!frameOk(d, des)) return Check.FRAME;
        if (drills.grade(p) < des.grade() && drills.prestige(p) == 0) return Check.GRADE;
        if (drills.prestige(p) < des.prestige()) return Check.PRESTIGE;
        for (Map.Entry<String, Integer> e : des.parts().entrySet()) if (countParts(p, e.getKey()) < e.getValue()) return Check.PARTS;
        ScrapService scrap = Services.find(ScrapService.class).orElse(null);
        if (!des.scrap().isEmpty()) {
            if (scrap == null) return Check.SCRAP;
            for (Map.Entry<String, Integer> e : des.scrap().entrySet()) {
                if (scrap.count(p, e.getKey(), ScrapService.State.WORKING) < e.getValue()) return Check.SCRAP;
            }
        }
        if (Services.get(EconomyService.class).balance(p.getUniqueId(), Currency.TOKENS) < des.tokens()) return Check.TOKENS;
        return Check.OK;
    }

    public boolean frameOk(DrillData d, Design des) {
        if (des.frame() == null) return true;
        DrillConfig.FrameDef need = drills.cfg().frame(des.frame());
        return need == null || drills.cfg().frame(d.frame).index() >= need.index();
    }

    /** Builds a design. Returns null on success, else why not. */
    public String build(Player p, Design des) {
        Check c = check(p, des);
        if (c != Check.OK) return why(c, des);
        DrillData d = drills.data(p.getUniqueId());
        EconomyService eco = Services.get(EconomyService.class);
        if (des.tokens() > 0 && !eco.take(p.getUniqueId(), Currency.TOKENS, des.tokens(), "drill:special:" + des.id())) return why(Check.TOKENS, des);
        for (Map.Entry<String, Integer> e : des.parts().entrySet()) takeParts(p, e.getKey(), e.getValue());
        ScrapService scrap = Services.find(ScrapService.class).orElse(null);
        if (scrap != null) for (Map.Entry<String, Integer> e : des.scrap().entrySet()) scrap.take(p, e.getKey(), ScrapService.State.WORKING, e.getValue());

        DrillData.Special sp = new DrillData.Special();
        sp.uid = Long.toHexString(ThreadLocalRandom.current().nextLong() & 0xffffffffffL);
        sp.design = des.id();
        sp.builtAt = System.currentTimeMillis();
        sp.quirks = rollQuirks(des);
        d.hangar.add(sp);
        d.installed = sp.uid;
        d.specialsBuilt++;
        drills.changed(p);

        p.showTitle(Title.title(Text.mm(des.coloredName()), Text.mm("<gray>Built and installed. <white>" + hiddenCount(sp) + "</white> hidden quirks to find.")));
        p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_USE, 1f, 0.6f);
        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.9f);
        p.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, p.getLocation().add(0, 1, 0), 60, 0.6, 0.8, 0.6, 0.2);
        if (cfg().broadcastBuilds) {
            Bukkit.broadcast(Text.mm(Text.PREFIX + "<white>" + p.getName() + "</white> <gray>built a special drill: " + des.coloredName() + "<gray>."));
        }
        return null;
    }

    public String why(Check c, Design des) {
        return switch (c) {
            case OK -> null;
            case HANGAR_FULL -> "Your hangar is full (" + cfg().hangarSize + " drills). Dismantle one first.";
            case FRAME -> "Needs at least the " + frameName(des) + " frame.";
            case GRADE -> "Needs grade " + des.grade() + ".";
            case PRESTIGE -> "Needs prestige " + des.prestige() + ".";
            case PARTS -> "You're missing drill parts.";
            case SCRAP -> "You're missing scrap parts (working or pristine).";
            case TOKENS -> "Not enough Tokens.";
        };
    }

    public String frameName(Design des) {
        DrillConfig.FrameDef f = des.frame() == null ? null : drills.cfg().frame(des.frame());
        return f == null ? String.valueOf(des.frame()) : f.name();
    }

    private List<String> rollQuirks(Design des) {
        List<String> pool = new ArrayList<>(cfg().quirkPool(des));
        Collections.shuffle(pool);
        List<String> out = new ArrayList<>(pool.subList(0, Math.min(cfg().quirksPerBuild, pool.size())));
        if (!cfg().flaws.isEmpty() && ThreadLocalRandom.current().nextDouble() < cfg().flawChance) {
            List<String> flaws = new ArrayList<>(cfg().flaws.keySet());
            out.add(flaws.get(ThreadLocalRandom.current().nextInt(flaws.size())));
        }
        return out;
    }

    public int hiddenCount(DrillData.Special sp) {
        int n = 0;
        for (String q : sp.quirks) if (!sp.revealed.contains(q)) n++;
        return n;
    }

    // ---- hangar ----

    /** Installs a built drill (uid) or the stock drill (null). */
    public void install(Player p, String uid) {
        DrillData d = drills.data(p.getUniqueId());
        if (d == null) return;
        if (uid != null && d.special(uid) == null) return;
        d.installed = uid;
        drills.changed(p);
        p.playSound(p.getLocation(), Sound.BLOCK_PISTON_EXTEND, 0.8f, 0.8f);
        DrillData.Special sp = d.special(uid);
        Design des = sp == null ? null : cfg().design(sp.design);
        Text.send(p, des == null ? "<gray>Stock drill installed." : "<gray>Installed " + des.coloredName() + "<gray>.");
    }

    public long retuneTokens(Design des) { return Math.round(des.tokens() * cfg().retuneTokenShare); }

    /** Rerolls a drill's hidden quirks. Returns null on success, else why not. */
    public String retune(Player p, String uid) {
        DrillData d = drills.data(p.getUniqueId());
        DrillData.Special sp = d == null ? null : d.special(uid);
        Design des = sp == null ? null : cfg().design(sp.design);
        if (des == null) return "That drill is gone.";
        String part = des.firstPart();
        PartDef pd = cfg().part(part);
        if (pd != null && countParts(p, part) < 1) return "Re-tuning needs 1x " + pd.name() + ".";
        long cost = retuneTokens(des);
        if (cost > 0 && !Services.get(EconomyService.class).take(p.getUniqueId(), Currency.TOKENS, cost, "drill:special-retune")) {
            return "Re-tuning costs " + Numbers.shortFormat(cost) + " Tokens.";
        }
        if (pd != null) takeParts(p, part, 1);
        sp.quirks = rollQuirks(des);
        sp.revealed.clear();
        sp.blocks = 0;
        drills.changed(p);
        p.playSound(p.getLocation(), Sound.BLOCK_SMITHING_TABLE_USE, 1f, 0.8f);
        Text.send(p, des.coloredName() + " <gray>re-tuned: <white>" + hiddenCount(sp) + "</white> new hidden quirks.");
        return null;
    }

    /** Takes a drill apart for some of its drill parts. Returns null on success, else why not. */
    public String dismantle(Player p, String uid) {
        DrillData d = drills.data(p.getUniqueId());
        DrillData.Special sp = d == null ? null : d.special(uid);
        if (sp == null) return "That drill is gone.";
        Design des = cfg().design(sp.design);
        d.hangar.remove(sp);
        if (uid.equals(d.installed)) d.installed = null;
        if (des != null) {
            for (Map.Entry<String, Integer> e : des.parts().entrySet()) {
                PartDef pd = cfg().part(e.getKey());
                if (pd == null) continue;
                int n = Math.max(1, (int) Math.floor(e.getValue() * cfg().dismantleShare));
                give(p, pd, n, false);
            }
        }
        drills.changed(p);
        p.playSound(p.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 0.7f);
        Text.send(p, "<gray>Dismantled " + (des == null ? "the drill" : des.coloredName()) + "<gray>. Some of its parts went back to you.");
        return null;
    }

    // ---- effects ----

    /** Codex key of a quirk: "design:quirk" for a design's own quirks, the id for shared quirks and flaws. */
    public String seenKey(Design des, String quirk) {
        return des != null && des.quirks().containsKey(quirk) ? des.id() + ":" + quirk : quirk;
    }

    /** Hand-mined block with a special drill installed: counters, mining part finds, triggered effects. */
    public void onBlock(Player p, MineBlocksBrokenEvent e, DrillMath.Effective eff, Block origin) {
        if (running) return;
        DrillData d = drills.data(p.getUniqueId());
        if (d == null) return;
        int deck = deckOf(e.mine().requiredGrade());
        rollPart(p, "mining", deck, Math.max(1, e.blockCount()) * eff.rareMultiplier);

        DrillData.Special sp = eff.special;
        Design des = eff.design;
        if (sp == null || des == null) return;
        sp.blocks += Math.max(1, e.blockCount());
        drills.markStatsDirty(p.getUniqueId());
        Ctx ctx = new Ctx(p, eff, e.mine(), origin, e);
        fire(ctx, sp, des, "block");
        // Passive quirks reveal themselves after enough drilling.
        for (String q : sp.quirks) {
            if (sp.revealed.contains(q)) continue;
            Effect ef = cfg().effect(des, q);
            if (ef != null && ef.passive() && sp.blocks >= ef.revealAfter()) reveal(p, sp, des, ef);
        }
    }

    public void onOverheat(Player p) { onHeatEvent(p, "overheat"); }

    public void onVent(Player p, boolean perfect) {
        onHeatEvent(p, "vent");
        if (perfect) onHeatEvent(p, "perfect-vent");
    }

    private void onHeatEvent(Player p, String on) {
        if (running) return;
        DrillMath.Effective eff = drills.effective(p.getUniqueId());
        if (eff == null || eff.special == null || eff.design == null) return;
        Block target = lastTarget.apply(p.getUniqueId());
        MineService.MineInfo mine = target == null ? null
                : Services.find(MineService.class).flatMap(m -> m.mineAt(target)).orElse(null);
        // Not near a pit: only effects that don't need one (tokens, heat, overclock) can run.
        fire(new Ctx(p, eff, mine, mine == null ? null : target, null), eff.special, eff.design, on);
    }

    private record Ctx(Player p, DrillMath.Effective eff, MineService.MineInfo mine, Block origin, MineBlocksBrokenEvent event) {}

    private void fire(Ctx ctx, DrillData.Special sp, Design des, String on) {
        List<Effect> list = new ArrayList<>();
        if (des.signature() != null) list.add(des.signature());
        for (String q : sp.quirks) {
            Effect ef = cfg().effect(des, q);
            if (ef != null) list.add(ef);
        }
        for (Effect ef : list) {
            if (!ef.triggered() || ef.when() == null || !ef.when().on().equals(on)) continue;
            if (!matches(ctx, sp, ef.when())) continue;
            boolean did;
            running = true;
            try {
                did = act(ctx, ef);
            } finally {
                running = false;
            }
            if (!did) continue;
            boolean signature = ef == des.signature();
            if (signature) {
                flash(ctx.p(), "<" + des.color() + "><bold>" + ef.name().toUpperCase(java.util.Locale.ROOT) + "</bold></" + des.color() + ">");
            } else if (!sp.revealed.contains(ef.id())) {
                reveal(ctx.p(), sp, des, ef);
            } else {
                flash(ctx.p(), (ef.flaw() ? "<red>" : "<gold>") + "✦ " + ef.name());
            }
        }
    }

    private boolean matches(Ctx ctx, DrillData.Special sp, When w) {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        Player p = ctx.p();
        if (w.every() > 0 && (sp.blocks <= 0 || sp.blocks % w.every() != 0)) return false;
        double frac = heat == null ? 0 : heat.heat(p) / Math.max(1, ctx.eff().heatCapacity);
        if (w.heatAbove() >= 0 && frac < w.heatAbove()) return false;
        if (w.heatBelow() <= 1 && frac > w.heatBelow()) return false;
        if (w.sneaking() != null && p.isSneaking() != w.sneaking()) return false;
        if (w.airborne() != null && isAirborne(p) != w.airborne()) return false;
        if (w.overclocked() != null && (heat != null && heat.overclocked(p)) != w.overclocked()) return false;
        MineService.MineInfo mine = ctx.mine();
        boolean needsMine = !w.decks().isEmpty() || w.event() != null || w.blackSite() != null || w.depthBelow() >= 0
                || w.crowded() > 0 || w.alone() != null;
        if (needsMine && mine == null) return false;
        if (!w.decks().isEmpty() && !w.decks().contains(deckOf(mine.requiredGrade()))) return false;
        if (w.blackSite() != null && (mine.requiredPrestige() > 0) != w.blackSite()) return false;
        if (w.event() != null) {
            String id = mine.id();
            boolean active = Services.find(MiningService.class).flatMap(m -> m.activeEvent(id)).isPresent();
            if (active != w.event()) return false;
        }
        if (w.depthBelow() >= 0) {
            BoundingBox box = mine.pitBounds();
            Block o = ctx.origin();
            if (box == null || o == null || box.getHeight() <= 0) return false;
            if ((o.getY() - box.getMinY()) / box.getHeight() > w.depthBelow()) return false;
        }
        if (w.crowded() > 0 || w.alone() != null) {
            int n = playersInPit(mine);
            if (w.crowded() > 0 && n < w.crowded()) return false;
            if (w.alone() != null && (n <= 1) != w.alone()) return false;
        }
        return w.chance() >= 1 || rng.nextDouble() < w.chance();
    }

    @SuppressWarnings("deprecation")
    private static boolean isAirborne(Player p) { return !dev.spacepunk.prison.util.PlayerMovement.grounded(p) && !p.isFlying(); }

    private static int playersInPit(MineService.MineInfo mine) {
        BoundingBox box = mine.pitBounds();
        org.bukkit.World w = mine.world();
        if (box == null || w == null) return 1;
        BoundingBox wide = box.clone().expand(3);
        int n = 0;
        for (Player o : w.getPlayers()) if (wide.contains(o.getLocation().toVector())) n++;
        return n;
    }

    /** Runs an action. Returns true if anything happened. */
    private boolean act(Ctx ctx, Effect ef) {
        Action a = ef.action();
        Player p = ctx.p();
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        return switch (a.type()) {
            case "yield" -> {
                MineBlocksBrokenEvent e = ctx.event();
                if (e == null) yield false;
                double mult = a.p("multiplier", 2);
                for (Map.Entry<Material, Long> en : e.ores().entrySet()) {
                    double v = en.getValue() * mult;
                    long whole = (long) Math.floor(v);
                    if (rng.nextDouble() < v - whole) whole++;
                    en.setValue(whole);
                }
                yield true;
            }
            case "tokens" -> {
                int lo = (int) a.p("min", 3), hi = Math.max(lo, (int) a.p("max", 8));
                int grade = ctx.mine() == null ? drills.grade(p) : ctx.mine().requiredGrade();
                double scale = drills.cfg().tokenScale(grade, drills.prestige(p))
                        * dev.spacepunk.prison.api.Perks.multiplier(p.getUniqueId(), dev.spacepunk.prison.api.Perks.TOKEN_FIND);
                long n = Math.round(rng.nextInt(lo, hi + 1) * scale * ctx.eff().tokenMultiplier);
                if (n <= 0) yield false;
                Services.get(EconomyService.class).give(p.getUniqueId(), Currency.TOKENS, n, "drill:special");
                DrillData d = drills.data(p.getUniqueId());
                if (d != null) d.tokensFound += n;
                p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.6f);
                Text.send(p, "<gray>" + ef.name() + ": <aqua>+" + n + " Tokens");
                yield true;
            }
            case "scrap" -> {
                ScrapService s = Services.find(ScrapService.class).orElse(null);
                yield s != null && s.roll(p, ScrapService.MINING, Math.max(1, (int) a.p("trials", 1)), 50.0) > 0;
            }
            case "part" -> {
                int deck = ctx.mine() == null ? 0 : deckOf(ctx.mine().requiredGrade());
                yield givePart(p, "mining", deck) != null;
            }
            case "cool" -> {
                if (heat == null) yield false;
                heat.set(p, Math.max(0, heat.heat(p) - ctx.eff().heatCapacity * a.p("fraction", 0.1)));
                yield true;
            }
            case "heat" -> {
                if (heat == null) yield false;
                heat.add(p, ctx.eff().heatCapacity * a.p("fraction", 0.05));
                yield true;
            }
            case "overclock" -> {
                if (heat == null || heat.stalled(p)) yield false;
                heat.overclock(p, a.p("seconds", 3));
                yield true;
            }
            default -> {
                yield breakShape(ctx, a);
            }
        };
    }

    private boolean breakShape(Ctx ctx, Action a) {
        MineService mines = Services.find(MineService.class).orElse(null);
        MineService.MineInfo mine = ctx.mine();
        Block origin = ctx.origin();
        if (mines == null || mine == null || origin == null) return false;
        Player p = ctx.p();
        BlockFace dir = p.getFacing();
        List<Block> blocks = new ArrayList<>();
        switch (a.type()) {
            case "sphere" -> {
                Block c = origin;
                int ahead = (int) a.p("ahead", 0);
                for (int i = 0; i < ahead; i++) c = c.getRelative(dir);
                int r = (int) Math.max(1, Math.min(8, a.p("radius", 2)));
                int r2 = r * r;
                for (int x = -r; x <= r; x++) for (int y = -r; y <= r; y++) for (int z = -r; z <= r; z++) {
                    if (x * x + y * y + z * z > r2) continue;
                    blocks.add(c.getRelative(x, y, z));
                }
            }
            case "tunnel" -> {
                int len = (int) Math.max(1, Math.min(40, a.p("length", 4)));
                int half = (int) Math.max(0, Math.min(3, (a.p("width", 3) - 1) / 2));
                BlockFace side = switch (dir) {
                    case NORTH, SOUTH -> BlockFace.EAST;
                    default -> BlockFace.SOUTH;
                };
                Block b = origin;
                for (int i = 0; i < len; i++) {
                    b = b.getRelative(dir);
                    for (int s = -half; s <= half; s++) for (int y = -half; y <= half; y++) {
                        blocks.add(b.getRelative(side, s).getRelative(BlockFace.UP, y));
                    }
                }
            }
            case "column" -> {
                int depth = (int) Math.max(1, Math.min(40, a.p("depth", 6)));
                int half = (int) Math.max(0, Math.min(3, (a.p("width", 1) - 1) / 2));
                for (int y = 1; y <= depth; y++) for (int x = -half; x <= half; x++) for (int z = -half; z <= half; z++) {
                    blocks.add(origin.getRelative(x, -y, z));
                }
            }
            case "layer" -> blocks.addAll(layer(origin, mine, (int) a.p("max", 4000)));
            default -> { return false; }
        }
        blocks.removeIf(b -> b.getType().isAir() || !mine.contains(b));
        if (blocks.isEmpty()) return false;
        int n = mines.breakBlocks(p, blocks, MineService.BreakCause.MODULE);
        if (n <= 0) return false;
        Location at = origin.getLocation().add(0.5, 0.5, 0.5);
        p.getWorld().playSound(at, Sound.ENTITY_GENERIC_EXPLODE, 0.6f, 1.3f);
        p.getWorld().spawnParticle(Particle.EXPLOSION, at, 1);
        p.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, at, 20, 1, 1, 1, 0.1);
        return true;
    }

    private static List<Block> layer(Block origin, MineService.MineInfo mine, int max) {
        List<Block> out = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        ArrayDeque<Block> queue = new ArrayDeque<>();
        queue.add(origin);
        seen.add(key(origin));
        int visited = 0;
        BlockFace[] faces = {BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST};
        while (!queue.isEmpty() && out.size() < max && visited < max * 3) {
            Block b = queue.poll();
            visited++;
            if (!b.getType().isAir()) out.add(b);
            for (BlockFace f : faces) {
                Block n = b.getRelative(f);
                if (seen.add(key(n)) && mine.contains(n)) queue.add(n);
            }
        }
        return out;
    }

    private static long key(Block b) {
        return ((long) b.getX() & 0x3FFFFFF) << 38 | ((long) b.getZ() & 0x3FFFFFF) << 12 | (b.getY() & 0xFFF);
    }

    private void reveal(Player p, DrillData.Special sp, Design des, Effect ef) {
        if (!sp.revealed.add(ef.id())) return;
        DrillData d = drills.data(p.getUniqueId());
        boolean firstEver = d != null && d.quirksSeen.add(seenKey(des, ef.id()));
        String color = ef.flaw() ? "<red>" : "<gold>";
        p.showTitle(Title.title(Text.mm(color + ef.name()), Text.mm(ef.flaw() ? "<gray>Hidden flaw discovered" : "<gray>Hidden quirk discovered!")));
        p.playSound(p.getLocation(), ef.flaw() ? Sound.BLOCK_ANVIL_LAND : Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.7f, ef.flaw() ? 0.7f : 1.4f);
        Text.send(p, des.coloredName() + " <dark_gray>·</dark_gray> " + color + ef.name() + "</" + color.substring(1) + " <gray>" + ef.text());
        if (firstEver && !ef.flaw()) Text.send(p, "<dark_gray>New entry in your forge codex.");
        drills.save(p.getUniqueId());
        drills.refreshItem(p);
    }

    private void flash(Player p, String msg) {
        HudService hud = Services.find(HudService.class).orElse(null);
        if (hud != null) hud.flash(p, msg);
        else if (heat != null) heat.flash(p, msg);
    }

    /** Deck 1..5 from a mine's required grade (5 grades a deck). */
    public static int deckOf(int grade) { return Math.max(1, Math.min(5, (grade - 1) / 5 + 1)); }

    // ---- lore ----

    /** Lore lines describing an installed or hangar drill: traits, signature, quirks (hidden ones as hints). */
    public List<String> describe(DrillData.Special sp, Design des) {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, Double> e : des.stats().entrySet()) out.add(statLine(e.getKey(), e.getValue()));
        if (des.signature() != null) {
            out.add("<" + des.color() + ">★ " + des.signature().name() + "</" + des.color() + "> <gray>" + des.signature().text());
        }
        for (String q : sp.quirks) {
            Effect ef = cfg().effect(des, q);
            if (ef == null) continue;
            if (sp.revealed.contains(q)) {
                out.add((ef.flaw() ? "<red>✘ " : "<gold>✦ ") + ef.name() + " <gray>" + ef.text());
            } else {
                out.add("<dark_gray>??? <i>" + ef.hint());
            }
        }
        return out;
    }

    /** "+10% break speed" style line for a design trait. */
    public static String statLine(String stat, double mult) {
        boolean pro = mult >= 1.0;
        // Lower is better for heat and stall stats.
        if (stat.equals("hand-heat") || stat.equals("proc-heat") || stat.equals("shaped-heat") || stat.equals("stall")) pro = mult <= 1.0;
        return DrillMath.effectLine(stat, mult, pro);
    }

    /** Every design id, for tab completion. */
    public List<String> designIds() { return List.copyOf(cfg().designs.keySet()); }

    public List<String> partIds() { return List.copyOf(cfg().parts.keySet()); }

    public Optional<Design> design(String id) { return Optional.ofNullable(cfg().design(id)); }
}
