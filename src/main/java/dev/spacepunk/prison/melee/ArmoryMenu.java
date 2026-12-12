package dev.spacepunk.prison.melee;

import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.ProgressionService;
import dev.spacepunk.prison.api.ScrapService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.UndercroftService;
import dev.spacepunk.prison.melee.MeleeConfig.Cost;
import dev.spacepunk.prison.melee.MeleeConfig.PartNeed;
import dev.spacepunk.prison.melee.MeleeConfig.WeaponDef;
import dev.spacepunk.prison.melee.MeleeItems.State;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Armory (/armory): craft street weapons from scrap parts, Credits and Tokens, upgrade any melee weapon to Mk V,
 * and retune its hidden quirk. Hull weapons are crafted at the combat module's Quartermaster.
 */
final class ArmoryMenu implements Listener {
    private static final int SIZE = 54;
    private static final int[] WEAPON_SLOTS = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24};
    private static final int SLOT_INFO = 4, SLOT_HELD = 38, SLOT_UPGRADE = 40, SLOT_RETUNE = 42, SLOT_CLOSE = 49;
    private final MeleeManager m;

    ArmoryMenu(MeleeManager m) { this.m = m; }

    static final class Holder implements InventoryHolder {
        Inventory inventory;
        final Map<Integer, String> weaponAt = new HashMap<>();
        @Override public @NotNull Inventory getInventory() { return inventory; }
    }

    private MeleeConfig cfg() { return m.cfg(); }

    void open(Player p) {
        if (Services.find(UndercroftService.class).map(u -> u.pvpAllowed(p.getLocation())).orElse(false)) {
            Text.send(p, "<red>The armory bench is upstairs. Get back to the checkpoint first.");
            return;
        }
        Holder h = new Holder();
        h.inventory = Bukkit.createInventory(h, SIZE, Text.mm("<#3a3028>ARMORY"));
        render(p, h);
        p.openInventory(h.inventory);
        p.playSound(p.getLocation(), Sound.BLOCK_SMITHING_TABLE_USE, 0.6f, 0.8f);
    }

    private void render(Player p, Holder h) {
        Inventory inv = h.inventory;
        inv.clear();
        h.weaponAt.clear();
        ItemStack filler = icon(Material.GRAY_STAINED_GLASS_PANE, "ui/panel", " ", List.of(), true);
        for (int i = 0; i < SIZE; i++) inv.setItem(i, filler);
        inv.setItem(SLOT_INFO, icon(Material.PAPER, "ui/info", "<#c8743a>ARMORY", List.of(
                "<gray>Melee weapons fight in the <white>Undercroft rings</white>",
                "<gray>and on <white>Derelict Hull</white> monsters.",
                "<gray>Full swings trigger the weapon's <white>trait</white>.",
                "<gray>Right-click fires its <white>ability</white>.", "",
                "<gray>Every weapon hides a <#b48cff>quirk</#b48cff> (sometimes a flaw)",
                "<gray>that shows after " + cfg().revealHits + " hits.",
                "<gray>Hull weapons come from the Quartermaster.",
                "<gray>Prices grow with your grade."), false));
        int i = 0;
        for (WeaponDef d : cfg().weapons.values()) {
            if (i >= WEAPON_SLOTS.length) break;
            ItemStack shown = m.items().create(d.id());
            if (shown == null) continue;
            List<String> extra = new ArrayList<>();
            extra.add("");
            if (d.armoryCraftable()) {
                extra.addAll(costLines(p, d.armory(), 1.0));
                if (d.armory().prestige() > prestige(p)) extra.add("<red>Needs Prestige " + d.armory().prestige());
                else extra.add("<#c8743a>Click to craft");
                if (d.source().equals("quartermaster")) extra.add("<dark_gray>Also crafted from hull salvage at the Quartermaster.");
            } else {
                extra.add("<gray>Crafted from hull salvage at the");
                extra.add("<gray><white>Quartermaster</white> in the Derelict Hulls.");
                extra.add("<dark_gray>Upgrade and retune it here.");
            }
            inv.setItem(WEAPON_SLOTS[i], withLore(shown, extra, true));
            h.weaponAt.put(WEAPON_SLOTS[i], d.id());
            i++;
        }
        ItemStack hand = p.getInventory().getItemInMainHand();
        State s = m.items().state(hand);
        if (s == null || m.items().stats(s) == null) {
            inv.setItem(SLOT_HELD, icon(Material.BARRIER, "ui/socket_empty", "<gray>No weapon in hand", List.of(
                    "<gray>Hold a melee weapon in your main hand", "<gray>and reopen /armory to upgrade it."), false));
            inv.setItem(SLOT_UPGRADE, icon(Material.ANVIL, "ui/upgrade", "<gray>Upgrade", List.of("<dark_gray>Hold a weapon first."), false));
            inv.setItem(SLOT_RETUNE, icon(Material.AMETHYST_SHARD, "ui/enchant", "<gray>Retune quirk", List.of("<dark_gray>Hold a weapon first."), false));
        } else {
            WeaponDef d = cfg().weapons.get(s.id());
            inv.setItem(SLOT_HELD, hand.clone());
            List<String> up = new ArrayList<>();
            if (s.mark() >= cfg().maxMark) {
                up.add("<gray>Already Mk " + MeleeItems.roman(s.mark()) + ", the best it gets.");
            } else {
                Cost c = cfg().markCosts.getOrDefault(s.mark() + 1, Cost.NONE);
                up.add("<gray>Mk " + MeleeItems.roman(s.mark()) + " → <white>Mk " + MeleeItems.roman(s.mark() + 1));
                up.add("<gray>+" + MeleeItems.pct(cfg().markPvp) + " damage, +" + MeleeItems.pct(cfg().markPve) + " monster bonus,");
                up.add("<gray>+" + MeleeItems.pct(cfg().markTrait) + " trait, -" + MeleeItems.pct(cfg().markCooldown) + " ability cooldown");
                up.add("");
                up.addAll(costLines(p, c, d.costScale()));
                up.add("<#c8743a>Click to upgrade");
            }
            inv.setItem(SLOT_UPGRADE, icon(Material.ANVIL, "ui/upgrade", "<#ffb43a>Upgrade held weapon", up, false));
            List<String> rt = new ArrayList<>(List.of("<gray>Rerolls the hidden quirk (and flaw).", "<gray>The new one hides again until",
                    "<gray>it has landed " + cfg().revealHits + " hits.", ""));
            rt.addAll(costLines(p, cfg().retune, d.costScale()));
            rt.add("<#c8743a>Click to retune");
            inv.setItem(SLOT_RETUNE, icon(Material.AMETHYST_SHARD, "ui/enchant", "<#b48cff>Retune quirk", rt, false));
        }
        inv.setItem(SLOT_CLOSE, icon(Material.BARRIER, "ui/close", "<gray>Close", List.of(), false));
    }

    // ------------------------------------------------------------------ clicks

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Holder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || e.getClickedInventory() != h.inventory) return;
        int slot = e.getRawSlot();
        if (slot == SLOT_CLOSE) { p.closeInventory(); return; }
        if (slot == SLOT_UPGRADE) { upgrade(p); render(p, h); return; }
        if (slot == SLOT_RETUNE) { retune(p); render(p, h); return; }
        String id = h.weaponAt.get(slot);
        if (id != null) {
            craft(p, id);
            render(p, h);
        }
    }

    private void craft(Player p, String id) {
        WeaponDef d = cfg().weapons.get(id);
        if (d == null) return;
        if (!d.armoryCraftable()) { deny(p, "That one is crafted from hull salvage at the Quartermaster."); return; }
        if (d.armory().prestige() > prestige(p)) { deny(p, "Needs Prestige " + d.armory().prestige() + "."); return; }
        if (!pay(p, d.armory(), 1.0, "armory:craft:" + id)) return;
        ItemStack it = m.items().create(id);
        give(p, it);
        Text.send(p, "<gray>Crafted a " + d.name() + "<gray>. Its quirk shows after " + cfg().revealHits + " hits.");
        p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_USE, 0.7f, 1.1f);
    }

    private void upgrade(Player p) {
        ItemStack it = p.getInventory().getItemInMainHand();
        State s = m.items().state(it);
        WeaponDef d = s == null ? null : cfg().weapons.get(s.id());
        if (d == null) { deny(p, "Hold a melee weapon in your main hand."); return; }
        if (s.mark() >= cfg().maxMark) { deny(p, "It's already Mk " + MeleeItems.roman(s.mark()) + "."); return; }
        Cost c = cfg().markCosts.getOrDefault(s.mark() + 1, Cost.NONE);
        if (!pay(p, c, d.costScale(), "armory:upgrade:" + d.id())) return;
        m.items().write(it, s.withMark(s.mark() + 1));
        p.getInventory().setItemInMainHand(it);
        Text.send(p, "<gray>Your " + d.name() + " <gray>is now <white>Mk " + MeleeItems.roman(s.mark() + 1) + "</white>.");
        p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_USE, 0.8f, 0.9f);
    }

    private void retune(Player p) {
        ItemStack it = p.getInventory().getItemInMainHand();
        State s = m.items().state(it);
        WeaponDef d = s == null ? null : cfg().weapons.get(s.id());
        if (d == null) { deny(p, "Hold a melee weapon in your main hand."); return; }
        if (!pay(p, cfg().retune, d.costScale(), "armory:retune:" + d.id())) return;
        m.items().write(it, s.withQuirks(m.items().rollQuirk(), m.items().rollFlaw()));
        m.resetHits(s.uid());
        p.getInventory().setItemInMainHand(it);
        Text.send(p, "<gray>Retuned. The " + d.name() + " <gray>hums differently now. <dark_gray>(" + cfg().revealHits + " hits to find out how)");
        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.9f, 1.2f);
    }

    // ------------------------------------------------------------------ costs

    private long credits(Player p, Cost c, double scale) {
        int grade = Services.find(ProgressionService.class).map(s -> s.grade(p.getUniqueId())).orElse(1);
        return Math.round(c.credits() * scale * Math.pow(cfg().priceGrowth, Math.max(0, grade - 1)));
    }

    private static int prestige(Player p) {
        return Services.find(ProgressionService.class).map(s -> s.prestige(p.getUniqueId())).orElse(0);
    }

    private List<String> costLines(Player p, Cost c, double scale) {
        List<String> out = new ArrayList<>();
        EconomyService eco = Services.find(EconomyService.class).orElse(null);
        long cr = credits(p, c, scale);
        if (cr > 0) {
            boolean ok = eco != null && eco.balance(p.getUniqueId(), Currency.CREDITS) >= cr;
            out.add((ok ? "<gray>" : "<red>") + Numbers.shortFormat(cr) + " Credits");
        }
        if (c.tokens() > 0) {
            boolean ok = eco != null && eco.balance(p.getUniqueId(), Currency.TOKENS) >= c.tokens();
            out.add((ok ? "<gray>" : "<red>") + Numbers.shortFormat(c.tokens()) + " Tokens");
        }
        ScrapService scrap = Services.find(ScrapService.class).orElse(null);
        for (PartNeed n : c.parts()) {
            int have = scrap == null ? 0 : scrap.count(p, n.partId(), n.state());
            String name = scrap == null ? n.partId() : Text.MM.stripTags(scrap.partName(n.partId(), n.state()));
            out.add((have >= n.amount() ? "<#6fd35a>" : "<red>") + n.amount() + "x <gray>" + name
                    + (n.state() == ScrapService.State.FRIED ? "" : " <dark_gray>or better") + " <dark_gray>(" + have + ")");
        }
        if (out.isEmpty()) out.add("<#6fd35a>Free");
        return out;
    }

    /** Checks then takes the whole cost. False (and nothing taken) if anything is short. */
    private boolean pay(Player p, Cost c, double scale, String reason) {
        EconomyService eco = Services.find(EconomyService.class).orElse(null);
        if (eco == null) { deny(p, "The economy is offline."); return false; }
        long cr = credits(p, c, scale);
        ScrapService scrap = Services.find(ScrapService.class).orElse(null);
        if (!c.parts().isEmpty() && scrap == null) { deny(p, "Scrap parts are unavailable right now."); return false; }
        for (PartNeed n : c.parts()) {
            if (scrap.count(p, n.partId(), n.state()) < n.amount()) {
                deny(p, "You need " + n.amount() + "x " + Text.MM.stripTags(scrap.partName(n.partId(), n.state())) + ".");
                return false;
            }
        }
        if (eco.balance(p.getUniqueId(), Currency.CREDITS) < cr) { deny(p, "Not enough Credits."); return false; }
        if (eco.balance(p.getUniqueId(), Currency.TOKENS) < c.tokens()) { deny(p, "Not enough Tokens."); return false; }
        if (cr > 0 && !eco.take(p.getUniqueId(), Currency.CREDITS, cr, reason)) { deny(p, "Not enough Credits."); return false; }
        if (c.tokens() > 0 && !eco.take(p.getUniqueId(), Currency.TOKENS, c.tokens(), reason)) {
            if (cr > 0) eco.give(p.getUniqueId(), Currency.CREDITS, cr, "armory:refund");
            deny(p, "Not enough Tokens.");
            return false;
        }
        for (PartNeed n : c.parts()) scrap.take(p, n.partId(), n.state(), n.amount());
        return true;
    }

    // ------------------------------------------------------------------ helpers

    private void deny(Player p, String why) {
        Text.send(p, "<red>" + why);
        p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.6f);
    }

    static void give(Player p, ItemStack it) {
        if (it == null) return;
        for (ItemStack left : p.getInventory().addItem(it).values()) p.getWorld().dropItemNaturally(p.getLocation(), left);
    }

    private static ItemStack withLore(ItemStack it, List<String> extra, boolean append) {
        ItemMeta meta = it.getItemMeta();
        List<Component> lore = meta.lore() == null || !append ? new ArrayList<>() : new ArrayList<>(meta.lore());
        lore.addAll(Text.lore(extra));
        meta.lore(lore);
        it.setItemMeta(meta);
        return it;
    }

    private ItemStack icon(Material mat, String model, String name, List<String> lore, boolean hide) {
        ItemStack it = new ItemStack(mat);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Text.item(name));
        if (!lore.isEmpty()) meta.lore(Text.lore(lore));
        if (cfg().itemModels) meta.setItemModel(new NamespacedKey(MeleeItems.NS, model));
        if (hide) meta.setHideTooltip(true);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        it.setItemMeta(meta);
        dev.spacepunk.prison.util.Tooltips.custom(it);
        return it;
    }
}
