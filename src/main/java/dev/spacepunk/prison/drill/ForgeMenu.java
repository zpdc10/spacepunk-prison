package dev.spacepunk.prison.drill;

import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.ScrapService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.drill.SpecialConfig.Design;
import dev.spacepunk.prison.drill.SpecialConfig.PartDef;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Drill Forge (/forge): build special drills from drill parts, see which parts you've found, and manage the
 * hangar (install, re-tune, dismantle).
 */
public final class ForgeMenu implements Listener {
    private static final int SIZE = 54;
    private static final int SLOT_INFO = 4;
    private static final int[] DESIGN_SLOTS = {10, 11, 12, 13, 14, 15, 16};
    private static final int[] PART_SLOTS = {19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
    private static final int SLOT_STOCK = 37;
    private static final int[] HANGAR_SLOTS = {38, 39, 40, 41, 42, 43};
    private static final int SLOT_BACK = 45;
    private static final int SLOT_CLOSE = 53;
    private static final long CONFIRM_MS = 5000;

    private final DrillManager drills;
    private final SpecialDrills specials;
    private DrillMenu bay;
    /** Player -> (uid armed for dismantle, until). */
    private final Map<UUID, Map.Entry<String, Long>> confirm = new HashMap<>();

    public ForgeMenu(DrillManager drills, SpecialDrills specials) {
        this.drills = drills;
        this.specials = specials;
    }

    void bay(DrillMenu bay) { this.bay = bay; }

    public static final class Holder implements InventoryHolder {
        final UUID owner;
        Inventory inventory;
        final List<String> designs = new ArrayList<>();
        final List<String> hangar = new ArrayList<>();

        Holder(UUID owner) { this.owner = owner; }

        @Override public @NotNull Inventory getInventory() { return inventory; }
    }

    public void open(Player p) {
        if (drills.data(p.getUniqueId()) == null) {
            Text.send(p, "<red>Your drill is still loading.");
            return;
        }
        specials.scanSeen(p);
        Holder h = new Holder(p.getUniqueId());
        h.inventory = Bukkit.createInventory(h, SIZE, Text.mm("<#3a3028>DRILL FORGE"));
        render(p, h);
        p.openInventory(h.inventory);
        p.playSound(p.getLocation(), Sound.BLOCK_SMITHING_TABLE_USE, 0.6f, 0.7f);
    }

    public void refreshIfOpen(Player p) {
        if (p.getOpenInventory().getTopInventory().getHolder() instanceof Holder h && h.owner.equals(p.getUniqueId())) render(p, h);
    }

    private void render(Player p, Holder h) {
        Inventory inv = h.inventory;
        DrillItems items = drills.items();
        DrillData d = drills.data(p.getUniqueId());
        SpecialConfig cfg = specials.cfg();
        if (d == null) return;
        ItemStack filler = items.icon(Material.GRAY_STAINED_GLASS_PANE, "ui/panel", "<dark_gray> ", null);
        for (int i = 0; i < SIZE; i++) inv.setItem(i, filler);

        int quirksTotal = 0, quirksFound = 0;
        for (Design des : cfg.designs.values()) {
            for (String q : cfg.quirkPool(des)) {
                quirksTotal++;
                if (d.quirksSeen.contains(specials.seenKey(des, q))) quirksFound++;
            }
        }
        List<String> info = new ArrayList<>();
        info.add("<gray>Rare <white>drill parts</white> turn up in every activity:");
        info.add("<gray>mining each deck, maintenance runs, mine events,");
        info.add("<gray>fishing, sea creatures, contracts and the Undercroft.");
        info.add("");
        info.add("<gray>Build a whole new drill from them. It keeps your");
        info.add("<gray>frame, enchants and modules, and adds its own traits");
        info.add("<gray>and a signature effect. Every build also rolls");
        info.add("<gold>hidden quirks</gold><gray> (and sometimes a <red>flaw</red><gray>) you only");
        info.add("<gray>learn about when they first happen.");
        info.add("");
        info.add("<gray>Parts found <white>" + d.partsSeen.size() + "/" + cfg.parts.size()
                + "</white> · Codex <white>" + quirksFound + "/" + quirksTotal + "</white> quirks");
        info.add("<dark_gray>Drills built " + Numbers.shortFormat(d.specialsBuilt) + " · parts found " + Numbers.shortFormat(d.partsFound));
        inv.setItem(SLOT_INFO, items.icon(Material.SMITHING_TABLE, "ui/info", "<#c8743a>Drill Forge", info));

        h.designs.clear();
        int i = 0;
        for (Design des : cfg.designs.values()) {
            if (i >= DESIGN_SLOTS.length) break;
            inv.setItem(DESIGN_SLOTS[i++], designIcon(p, d, des));
            h.designs.add(des.id());
        }

        i = 0;
        for (PartDef part : cfg.parts.values()) {
            if (i >= PART_SLOTS.length) break;
            inv.setItem(PART_SLOTS[i++], partIcon(p, d, part));
        }

        inv.setItem(SLOT_STOCK, stockIcon(d));
        h.hangar.clear();
        for (int k = 0; k < HANGAR_SLOTS.length; k++) {
            if (k < d.hangar.size() && k < cfg.hangarSize) {
                DrillData.Special sp = d.hangar.get(k);
                inv.setItem(HANGAR_SLOTS[k], hangarIcon(p, d, sp));
                h.hangar.add(sp.uid);
            } else if (k < cfg.hangarSize) {
                inv.setItem(HANGAR_SLOTS[k], items.icon(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "ui/socket_empty",
                        "<dark_gray>Empty hangar bay", List.of("<gray>Build a special drill to fill it.")));
            }
        }
        inv.setItem(SLOT_BACK, items.icon(Material.ARROW, "ui/back", "<gray>Back to the drill bay", null));
        inv.setItem(SLOT_CLOSE, items.icon(Material.BARRIER, "ui/close", "<red>Close", null));
    }

    private ItemStack designIcon(Player p, DrillData d, Design des) {
        SpecialConfig cfg = specials.cfg();
        EconomyService eco = Services.get(EconomyService.class);
        ScrapService scrap = Services.find(ScrapService.class).orElse(null);
        List<String> lore = new ArrayList<>();
        lore.add("<dark_gray>Special drill");
        if (!des.lore().isEmpty()) lore.add("<#8a8070><i>" + des.lore());
        lore.add("");
        for (Map.Entry<String, Double> e : des.stats().entrySet()) lore.add(SpecialDrills.statLine(e.getKey(), e.getValue()));
        if (des.signature() != null) {
            lore.add("<" + des.color() + ">★ " + des.signature().name() + "</" + des.color() + "> <gray>" + des.signature().text());
        }
        int found = 0;
        List<String> pool = cfg.quirkPool(des);
        for (String q : pool) if (d.quirksSeen.contains(specials.seenKey(des, q))) found++;
        lore.add("<gold>+ " + cfg.quirksPerBuild + " hidden quirks</gold> <gray>per build"
                + (cfg.flawChance > 0 ? " <dark_gray>(" + Math.round(cfg.flawChance * 100) + "% chance of a flaw)" : ""));
        lore.add("<dark_gray>Codex: " + found + "/" + pool.size() + " of its quirks discovered");
        lore.add("");
        lore.add("<gray>Needs:");
        if (des.frame() != null) lore.add(tick(specials.frameOk(d, des)) + "<gray>" + specials.frameName(des) + " frame or better");
        if (des.grade() > 0) lore.add(tick(drills.grade(p) >= des.grade() || drills.prestige(p) > 0) + "<gray>Grade " + des.grade());
        if (des.prestige() > 0) lore.add(tick(drills.prestige(p) >= des.prestige()) + "<gray>Prestige " + des.prestige());
        for (Map.Entry<String, Integer> e : des.parts().entrySet()) {
            PartDef part = cfg.part(e.getKey());
            if (part == null) continue;
            int have = specials.countParts(p, part.id());
            String name = d.partsSeen.contains(part.id()) ? part.coloredName() : "<dark_gray>??? <i>" + part.hint();
            lore.add(tick(have >= e.getValue()) + "<white>" + Math.min(have, e.getValue()) + "/" + e.getValue() + "</white> " + name);
        }
        for (Map.Entry<String, Integer> e : des.scrap().entrySet()) {
            int have = scrap == null ? 0 : scrap.count(p, e.getKey(), ScrapService.State.WORKING);
            String name = scrap == null ? e.getKey() : scrap.partName(e.getKey(), ScrapService.State.WORKING);
            lore.add(tick(have >= e.getValue()) + "<white>" + Math.min(have, e.getValue()) + "/" + e.getValue() + "</white> " + name + " <dark_gray>(scrap)");
        }
        if (des.tokens() > 0) {
            lore.add(tick(eco.balance(p.getUniqueId(), Currency.TOKENS) >= des.tokens()) + eco.format(Currency.TOKENS, des.tokens()));
        }
        lore.add("");
        SpecialDrills.Check c = specials.check(p, des);
        lore.add(c == SpecialDrills.Check.OK ? "<#c8743a>Click</#c8743a> <gray>to build and install it" : "<red>" + specials.why(c, des));
        ItemStack icon = drills.items().icon(des.material(), specials.cfg().useItemModels ? "drill/special/" + des.id() : null,
                des.coloredName(), lore);
        if (c == SpecialDrills.Check.OK) glint(icon);
        return icon;
    }

    private ItemStack partIcon(Player p, DrillData d, PartDef part) {
        if (!d.partsSeen.contains(part.id())) {
            return drills.items().icon(Material.GRAY_DYE, "ui/locked", "<dark_gray>??? Unknown drill part",
                    List.of("<gray>" + part.hint(), "", "<dark_gray>Find one to learn what it is."));
        }
        int have = specials.countParts(p, part.id());
        List<String> lore = new ArrayList<>();
        lore.add(part.tier().color() + part.tier().name() + " drill part");
        if (!part.lore().isEmpty()) lore.add("<#8a8070><i>" + part.lore());
        lore.add("");
        lore.add("<gray>Where: <white>" + part.hint());
        List<String> uses = new ArrayList<>();
        for (Design des : specials.cfg().designs.values()) if (des.parts().containsKey(part.id())) uses.add(des.coloredName());
        if (!uses.isEmpty()) lore.add("<gray>Builds: " + String.join("<gray>, ", uses));
        lore.add("");
        lore.add("<gray>In your inventory: <white>" + have);
        ItemStack icon = specials.part(part, 1);
        ItemMeta meta = icon.getItemMeta();
        meta.lore(Text.lore(lore));
        icon.setItemMeta(meta);
        icon.setAmount(Math.max(1, Math.min(64, have)));
        return icon;
    }

    private ItemStack stockIcon(DrillData d) {
        boolean on = d.installed == null;
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Your frame's own drill, no special traits.");
        lore.add("");
        lore.add(on ? "<green>Installed" : "<#c8743a>Click</#c8743a> <gray>to install");
        ItemStack icon = drills.items().icon(drills.cfg().itemMaterial, "drill/" + drills.cfg().frame(d.frame).id(),
                drills.cfg().frame(d.frame).coloredName() + " <#d8d0c0>Drill <dark_gray>(stock)", lore);
        if (on) glint(icon);
        return icon;
    }

    private ItemStack hangarIcon(Player p, DrillData d, DrillData.Special sp) {
        Design des = specials.cfg().design(sp.design);
        if (des == null) {
            return drills.items().icon(Material.BARRIER, null, "<red>Unknown drill (" + sp.design + ")",
                    List.of("<gray>This design was removed from the config.", "<#c8743a>Shift + right-click</#c8743a> <gray>twice to dismantle"));
        }
        boolean on = sp.uid.equals(d.installed);
        List<String> lore = new ArrayList<>();
        lore.add(on ? "<green>Installed" : "<dark_gray>In the hangar");
        lore.add("");
        lore.addAll(specials.describe(sp, des));
        lore.add("");
        lore.add("<dark_gray>Drilled " + Numbers.shortFormat(sp.blocks) + " blocks · " + specials.hiddenCount(sp) + " still hidden");
        lore.add("");
        if (!on) lore.add("<#c8743a>Click</#c8743a> <gray>to install");
        PartDef first = specials.cfg().part(des.firstPart());
        lore.add("<#c8743a>Shift + left-click</#c8743a> <gray>re-tune (new quirks): " + Numbers.shortFormat(specials.retuneTokens(des))
                + " Tokens" + (first == null ? "" : " + 1 " + first.name()));
        lore.add("<#c8743a>Shift + right-click</#c8743a> <gray>twice to dismantle");
        ItemStack icon = drills.items().icon(des.material(), specials.cfg().useItemModels ? "drill/special/" + des.id() : null,
                des.coloredName(), lore);
        if (on) glint(icon);
        return icon;
    }

    private static String tick(boolean ok) { return ok ? "<green>✔ " : "<red>✘ "; }

    private static void glint(ItemStack icon) {
        ItemMeta meta = icon.getItemMeta();
        meta.setEnchantmentGlintOverride(true);
        icon.setItemMeta(meta);
    }

    // ---- clicks ----

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Holder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || !h.owner.equals(p.getUniqueId())) return;
        if (e.getClickedInventory() == null || !e.getClickedInventory().equals(e.getView().getTopInventory())) return;
        int slot = e.getRawSlot();
        if (slot == SLOT_CLOSE) {
            p.closeInventory();
            return;
        }
        if (slot == SLOT_BACK) {
            if (bay != null) bay.open(p);
            return;
        }
        if (slot == SLOT_STOCK) {
            DrillData d = drills.data(p.getUniqueId());
            if (d != null && d.installed != null) specials.install(p, null);
            render(p, h);
            return;
        }
        for (int i = 0; i < DESIGN_SLOTS.length; i++) {
            if (slot != DESIGN_SLOTS[i] || i >= h.designs.size()) continue;
            Design des = specials.cfg().design(h.designs.get(i));
            if (des == null) return;
            String why = specials.build(p, des);
            if (why != null) deny(p, why);
            render(p, h);
            return;
        }
        for (int i = 0; i < HANGAR_SLOTS.length; i++) {
            if (slot != HANGAR_SLOTS[i] || i >= h.hangar.size()) continue;
            String uid = h.hangar.get(i);
            DrillData d = drills.data(p.getUniqueId());
            if (d == null) return;
            if (e.getClick() == ClickType.SHIFT_RIGHT) {
                Map.Entry<String, Long> armed = confirm.get(p.getUniqueId());
                long now = System.currentTimeMillis();
                if (armed != null && armed.getKey().equals(uid) && armed.getValue() > now) {
                    confirm.remove(p.getUniqueId());
                    String why = specials.dismantle(p, uid);
                    if (why != null) deny(p, why);
                } else {
                    confirm.put(p.getUniqueId(), Map.entry(uid, now + CONFIRM_MS));
                    Text.send(p, "<yellow>Shift + right-click again within 5 seconds to dismantle that drill.");
                    p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.8f, 0.6f);
                }
            } else if (e.getClick() == ClickType.SHIFT_LEFT) {
                String why = specials.retune(p, uid);
                if (why != null) deny(p, why);
            } else if (!uid.equals(d.installed)) {
                specials.install(p, uid);
            }
            render(p, h);
            return;
        }
    }

    public void forget(UUID id) { confirm.remove(id); }

    private static void deny(Player p, String msg) {
        Text.send(p, "<red>" + msg);
        p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.6f, 1f);
    }
}
