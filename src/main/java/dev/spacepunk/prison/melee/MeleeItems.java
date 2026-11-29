package dev.spacepunk.prison.melee;

import dev.spacepunk.prison.melee.MeleeConfig.Effect;
import dev.spacepunk.prison.melee.MeleeConfig.QuirkDef;
import dev.spacepunk.prison.melee.MeleeConfig.WeaponDef;
import dev.spacepunk.prison.util.Text;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Melee weapon items. The weapon's state (id, mark, hidden quirk and flaw, hits toward the reveal) lives in the item's
 * persistent data, so weapons can be traded, dropped and looted like guns. Name, lore and attributes are rebuilt from
 * that state and melee.yml by {@link #refresh}.
 */
final class MeleeItems {
    static final String NS = "spacepunk";

    /** A weapon's state as stored on the item. */
    record State(String id, int mark, String quirk, String flaw, boolean revealed, int hits, String uid) {
        State withMark(int m) { return new State(id, m, quirk, flaw, revealed, hits, uid); }
        State withHits(int h, boolean rev) { return new State(id, mark, quirk, flaw, rev, h, uid); }
        State withQuirks(String q, String f) { return new State(id, mark, q, f, false, 0, uid); }
    }

    /** Effective numbers of one weapon: definition x mark x quirk x flaw. */
    record Stats(WeaponDef def, int mark, double damage, double speed, double pveBonus, double trait, double cooldown,
                 double lifesteal, double killHeal, double killHaste, double crit, int scrap) {}

    private final NamespacedKey idKey, markKey, quirkKey, flawKey, revealKey, hitsKey, uidKey, dmgKey, spdKey, stampKey;
    private MeleeConfig cfg;

    MeleeItems(Plugin plugin, MeleeConfig cfg) {
        this.cfg = cfg;
        idKey = new NamespacedKey(plugin, "melee_id");
        markKey = new NamespacedKey(plugin, "melee_mark");
        quirkKey = new NamespacedKey(plugin, "melee_quirk");
        flawKey = new NamespacedKey(plugin, "melee_flaw");
        revealKey = new NamespacedKey(plugin, "melee_revealed");
        hitsKey = new NamespacedKey(plugin, "melee_hits");
        uidKey = new NamespacedKey(plugin, "melee_uid");
        dmgKey = new NamespacedKey(plugin, "melee_damage");
        spdKey = new NamespacedKey(plugin, "melee_speed");
        stampKey = new NamespacedKey(plugin, "melee_cfg");
    }

    void config(MeleeConfig cfg) { this.cfg = cfg; }

    // ------------------------------------------------------------------ reading

    String id(ItemStack it) {
        if (it == null || it.getType().isAir() || !it.hasItemMeta()) return null;
        return it.getItemMeta().getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
    }

    State state(ItemStack it) {
        String id = id(it);
        if (id == null) return null;
        PersistentDataContainer pdc = it.getItemMeta().getPersistentDataContainer();
        return new State(id,
                Math.max(1, pdc.getOrDefault(markKey, PersistentDataType.INTEGER, 1)),
                pdc.getOrDefault(quirkKey, PersistentDataType.STRING, ""),
                pdc.getOrDefault(flawKey, PersistentDataType.STRING, ""),
                pdc.getOrDefault(revealKey, PersistentDataType.BYTE, (byte) 0) != 0,
                pdc.getOrDefault(hitsKey, PersistentDataType.INTEGER, 0),
                pdc.getOrDefault(uidKey, PersistentDataType.STRING, ""));
    }

    WeaponDef def(ItemStack it) {
        String id = id(it);
        return id == null ? null : cfg.weapons.get(id);
    }

    Stats stats(State s) {
        WeaponDef d = cfg.weapons.get(s.id());
        if (d == null) return null;
        int extra = Math.max(0, Math.min(cfg.maxMark, s.mark()) - 1);
        QuirkDef q = cfg.quirks.get(s.quirk()), f = cfg.flaws.get(s.flaw());
        double dmg = d.damage() * (1 + cfg.markPvp * extra) * mult(q, f, "damage");
        double spd = d.speed() * mult(q, f, "speed");
        double pve = d.pveBonus() * (1 + cfg.markPve * extra) * mult(q, f, "pve");
        double trait = (1 + cfg.markTrait * extra) * mult(q, f, "trait");
        double cd = Math.max(0.2, (1 - cfg.markCooldown * extra) * mult(q, f, "cooldown"));
        return new Stats(d, s.mark(), dmg, spd, pve, trait, cd, add(q, f, "lifesteal"), add(q, f, "kill-heal"),
                add(q, f, "kill-haste"), add(q, f, "crit-chance"), (int) Math.round(add(q, f, "scrap")));
    }

    private static double mult(QuirkDef q, QuirkDef f, String stat) {
        return (q == null ? 1 : q.mult(stat)) * (f == null ? 1 : f.mult(stat));
    }

    private static double add(QuirkDef q, QuirkDef f, String stat) {
        return (q == null ? 0 : q.add(stat)) + (f == null ? 0 : f.add(stat));
    }

    // ------------------------------------------------------------------ making

    /** A fresh Mk I weapon with a rolled quirk (and maybe a flaw). */
    ItemStack create(String id) {
        if (!cfg.weapons.containsKey(id)) return null;
        State s = new State(id, 1, rollQuirk(), rollFlaw(), false, 0, UUID.randomUUID().toString());
        ItemStack it = new ItemStack(cfg.baseMaterial);
        write(it, s);
        return it;
    }

    String rollQuirk() { return pick(cfg.quirks); }

    String rollFlaw() {
        return ThreadLocalRandom.current().nextDouble() < cfg.flawChance ? pick(cfg.flaws) : "";
    }

    private static String pick(Map<String, QuirkDef> pool) {
        double total = 0;
        for (QuirkDef q : pool.values()) total += q.weight();
        if (total <= 0) return "";
        double r = ThreadLocalRandom.current().nextDouble() * total;
        for (QuirkDef q : pool.values()) {
            r -= q.weight();
            if (r <= 0) return q.id();
        }
        return pool.keySet().iterator().next();
    }

    /** Stores the state on the item and rebuilds its look. Returns false if the weapon id is unknown. */
    boolean write(ItemStack it, State s) {
        WeaponDef d = cfg.weapons.get(s.id());
        if (d == null || it == null) return false;
        ItemMeta m = it.getItemMeta();
        PersistentDataContainer pdc = m.getPersistentDataContainer();
        pdc.set(idKey, PersistentDataType.STRING, s.id());
        pdc.set(markKey, PersistentDataType.INTEGER, s.mark());
        pdc.set(quirkKey, PersistentDataType.STRING, s.quirk());
        pdc.set(flawKey, PersistentDataType.STRING, s.flaw());
        pdc.set(revealKey, PersistentDataType.BYTE, (byte) (s.revealed() ? 1 : 0));
        pdc.set(hitsKey, PersistentDataType.INTEGER, s.hits());
        pdc.set(uidKey, PersistentDataType.STRING, s.uid().isEmpty() ? UUID.randomUUID().toString() : s.uid());
        pdc.set(stampKey, PersistentDataType.INTEGER, cfg.stamp);
        look(m, s);
        it.setItemMeta(m);
        return true;
    }

    /** True if the item was built from an older melee.yml. */
    boolean needsRefresh(ItemStack it) {
        if (id(it) == null) return false;
        Integer st = it.getItemMeta().getPersistentDataContainer().get(stampKey, PersistentDataType.INTEGER);
        return st == null || st != cfg.stamp;
    }

    /** Rebuilds name, lore and attributes from the stored state (after a reload or a mark change). */
    void refresh(ItemStack it) {
        State s = state(it);
        if (s != null) write(it, s);
    }

    private void look(ItemMeta m, State s) {
        Stats st = stats(s);
        WeaponDef d = st.def();
        m.displayName(Text.item(d.name() + (s.mark() > 1 ? " <gray>Mk " + roman(s.mark()) : "")));
        m.setMaxStackSize(1);
        m.setUnbreakable(true);
        m.setEnchantmentGlintOverride(s.mark() >= cfg.maxMark);
        if (cfg.itemModels) m.setItemModel(new NamespacedKey(NS, "melee/" + d.id()));
        m.removeAttributeModifier(Attribute.ATTACK_DAMAGE);
        m.removeAttributeModifier(Attribute.ATTACK_SPEED);
        // Player base: 1 damage, 4 swings a second. The item sets the difference.
        m.addAttributeModifier(Attribute.ATTACK_DAMAGE, new AttributeModifier(dmgKey, st.damage() - 1.0,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
        m.addAttributeModifier(Attribute.ATTACK_SPEED, new AttributeModifier(spdKey, st.speed() - 4.0,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
        m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS);

        List<String> lore = new ArrayList<>();
        lore.add("<dark_gray>Melee weapon · Mk " + roman(s.mark()) + (s.mark() >= cfg.maxMark ? " (max)" : ""));
        if (!d.lore().isBlank()) lore.add("<#8a8070><i>" + d.lore());
        lore.add("");
        lore.add("<gray>Damage <white>" + fmt(st.damage()) + "</white>   Speed <white>" + fmt(st.speed()) + "/s");
        if (st.pveBonus() > 0) lore.add("<gray>Hull monsters: <white>+" + fmt(st.pveBonus()) + "</white> per full swing");
        lore.add("");
        lore.add("<#c8743a>Trait: " + traitName(d.trait()) + "</#c8743a>");
        for (String line : wrap(traitText(d.trait(), st.trait()))) lore.add("<gray>" + line);
        lore.add("<#ffb43a>Right-click: " + abilityName(d.ability()) + "</#ffb43a> <dark_gray>("
                + fmt(d.ability().d("cooldown", 10) * st.cooldown()) + "s)");
        for (String line : wrap(abilityText(d.ability()))) lore.add("<gray>" + line);
        lore.add("");
        QuirkDef q = cfg.quirks.get(s.quirk()), f = cfg.flaws.get(s.flaw());
        if (s.revealed()) {
            if (q != null) lore.add("<gray>Quirk: " + q.name() + " <dark_gray>· " + q.lore());
            if (f != null) lore.add("<gray>Flaw: " + f.name() + " <dark_gray>· " + f.lore());
            if (q == null && f == null) lore.add("<dark_gray>No quirks.");
        } else {
            lore.add("<gray>Quirk: <#b48cff>???</#b48cff> <dark_gray>(" + Math.min(s.hits(), cfg.revealHits) + "/" + cfg.revealHits + " hits to reveal)");
        }
        lore.add("<dark_gray>Fights in the Undercroft rings and the Derelict Hulls.");
        lore.add("<dark_gray>Drops on death in the Undercroft. Upgrade at /armory.");
        m.lore(Text.lore(lore));
    }

    // ------------------------------------------------------------------ text

    static String traitName(Effect e) {
        return switch (e.type()) {
            case "daze" -> "Daze";
            case "backstab" -> "Backstab";
            case "static" -> "Static";
            case "bleed" -> "Bleed";
            case "searing" -> "Searing";
            case "slam" -> "Slam";
            case "arc" -> "Arc";
            case "rift" -> "Rift";
            default -> "None";
        };
    }

    static String traitText(Effect e, double power) {
        return switch (e.type()) {
            case "daze" -> pct(Math.min(1, e.d("chance", 0.2) * power)) + " chance a full swing slows them for " + fmt(e.d("seconds", 1.5)) + "s.";
            case "backstab" -> "Hits from behind deal x" + fmt(1 + (e.d("mult", 1.5) - 1) * power) + " damage.";
            case "static" -> "Full swings jolt them: slowed and sluggish for " + fmt(e.d("seconds", 1.5) * power) + "s (once every " + fmt(e.d("target-cooldown", 5)) + "s per target).";
            case "bleed" -> "Every hit adds a bleed (up to " + (int) e.d("max-stacks", 3) + "): " + fmt(e.d("damage", 0.5) * power) + " damage a second each for " + fmt(e.d("seconds", 4)) + "s.";
            case "searing" -> "Full swings burn them for " + fmt(e.d("damage", 3) * power) + " over " + fmt(e.d("seconds", 3)) + "s.";
            case "slam" -> "Full swings send a shockwave: " + pct(Math.min(1, e.d("share", 0.5) * power)) + " of the hit to everyone within " + fmt(e.d("radius", 3)) + " blocks (every " + fmt(e.d("cooldown", 6)) + "s).";
            case "arc" -> "Full swings arc " + pct(Math.min(1, e.d("share", 0.4) * power)) + " of the hit to " + (int) e.d("targets", 2) + " more targets nearby.";
            case "rift" -> pct(Math.min(1, e.d("chance", 0.15) * power)) + " chance a full swing tears through for x" + fmt(e.d("mult", 1.5)) + " damage.";
            default -> "None.";
        };
    }

    static String abilityName(Effect e) {
        return switch (e.type()) {
            case "bash" -> "Bash";
            case "slip" -> "Slip";
            case "overcharge" -> "Overcharge";
            case "rev" -> "Rev";
            case "flare" -> "Flare";
            case "anchor" -> "Anchor";
            case "discharge" -> "Discharge";
            case "blink" -> "Blink";
            default -> "None";
        };
    }

    static String abilityText(Effect e) {
        return switch (e.type()) {
            case "bash" -> "Your next hit within " + fmt(e.d("window", 3)) + "s knocks them flying and always dazes.";
            case "slip" -> "Dash forward with a burst of speed. Your next hit within " + fmt(e.d("window", 2)) + "s counts as a backstab.";
            case "overcharge" -> "Your next hit within " + fmt(e.d("window", 4)) + "s deals +" + fmt(e.d("damage", 4)) + " and stuns for " + fmt(e.d("stun-seconds", 1)) + "s.";
            case "rev" -> "For " + fmt(e.d("window", 4)) + "s every hit adds " + (1 + (int) e.d("extra-stacks", 1)) + " bleeds.";
            case "flare" -> "Breathe plasma in a cone (" + fmt(e.d("range", 4.5)) + " blocks): " + fmt(e.d("damage", 4)) + " damage and a burn.";
            case "anchor" -> "Plant your feet for " + fmt(e.d("window", 3)) + "s: no knockback and " + pct(e.d("resist", 0.25)) + " less damage.";
            case "discharge" -> "Shock everything within " + fmt(e.d("radius", 5)) + " blocks for " + fmt(e.d("damage", 5)) + " and jolt them.";
            case "blink" -> "Step through the void up to " + fmt(e.d("range", 6)) + " blocks forward.";
            default -> "None.";
        };
    }

    private static List<String> wrap(String s) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String w : s.split(" ")) {
            if (line.length() + w.length() + 1 > 40 && !line.isEmpty()) {
                out.add(line.toString());
                line.setLength(0);
            }
            if (!line.isEmpty()) line.append(' ');
            line.append(w);
        }
        if (!line.isEmpty()) out.add(line.toString());
        return out;
    }

    static String pct(double v) { return Math.round(v * 100) + "%"; }

    static String fmt(double d) {
        return Math.abs(d - Math.rint(d)) < 0.05 ? String.valueOf((long) Math.rint(d)) : String.format(Locale.ROOT, "%.1f", d);
    }

    static String roman(int n) {
        return switch (n) {
            case 1 -> "I"; case 2 -> "II"; case 3 -> "III"; case 4 -> "IV"; case 5 -> "V";
            case 6 -> "VI"; case 7 -> "VII"; case 8 -> "VIII"; case 9 -> "IX"; case 10 -> "X";
            default -> String.valueOf(n);
        };
    }
}
