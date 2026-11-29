package dev.spacepunk.prison.cosmetics;

import dev.spacepunk.prison.api.CosmeticsService.Definition;
import dev.spacepunk.prison.api.CosmeticsService.Kind;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The wardrobe (equip what you own) and the Cosmetics Boutique (buy), one tabbed chest menu. */
final class CosmeticsMenu implements Listener {
    private static final int PER_PAGE = 36;
    private final CosmeticsManager cm;

    CosmeticsMenu(CosmeticsManager cm) { this.cm = cm; }

    void openWardrobe(Player p, Kind kind, int page) { open(p, false, kind, page); }

    void openBoutique(Player p, Kind kind, int page) { open(p, true, kind, page); }

    private void open(Player p, boolean shop, Kind kind, int page) {
        Menu m = new Menu();
        m.inventory = Bukkit.createInventory(m, 54, Text.mm(shop ? "<#e0b354>Cosmetics Boutique" : "<#e0b354>Wardrobe"));
        ItemStack filler = icon(Material.GRAY_STAINED_GLASS_PANE, "ui/panel", " ", List.of());
        ItemMeta fm = filler.getItemMeta();
        fm.setHideTooltip(true);
        filler.setItemMeta(fm);
        for (int i = 0; i < 9; i++) m.set(i, filler, null);
        for (int i = 45; i < 54; i++) m.set(i, filler, null);

        Kind[] kinds = Kind.values();
        int[] tabSlots = {2, 4, 6};
        Material[] tabIcons = {Material.NAME_TAG, Material.IRON_PICKAXE, Material.BLAZE_POWDER};
        for (int i = 0; i < kinds.length; i++) {
            Kind k = kinds[i];
            boolean sel = k == kind;
            ItemStack tab = icon(tabIcons[i], null, (sel ? "<#e0b354><bold>" : "<gray>") + CosmeticsManager.kindName(k) + "s",
                    List.of(sel ? "<dark_gray>Showing" : "<#c8743a>Click</#c8743a> <gray>to view"));
            if (sel) {
                ItemMeta tm = tab.getItemMeta();
                tm.setEnchantmentGlintOverride(true);
                tab.setItemMeta(tm);
            }
            m.set(tabSlots[i], tab, e -> open(p, shop, k, 0));
        }

        List<Definition> list = new ArrayList<>();
        for (Definition d : cm.all(kind)) {
            if (shop && cm.entry(d.id()) == null) continue; // code-defined: never sold
            list.add(d);
        }
        if (!shop) {
            // Owned first, then the rest (so players can see what else exists and how to get it).
            List<Definition> owned = new ArrayList<>(), rest = new ArrayList<>();
            for (Definition d : list) (cm.owns(p.getUniqueId(), d.id()) ? owned : rest).add(d);
            list = new ArrayList<>(owned);
            list.addAll(rest);
        }
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        int pg = Math.max(0, Math.min(page, pages - 1));
        String equipped = cm.equipped(p.getUniqueId(), kind).orElse(null);
        for (int i = 0; i < PER_PAGE; i++) {
            int idx = pg * PER_PAGE + i;
            if (idx >= list.size()) break;
            Definition d = list.get(idx);
            m.set(9 + i, cosmeticIcon(p, d, shop, d.id().equals(equipped)), e -> click(p, d, shop, kind, pg));
        }

        if (pg > 0) m.set(45, icon(Material.ARROW, "ui/previous", "<gray>Previous page", List.of()), e -> open(p, shop, kind, pg - 1));
        if (pg < pages - 1) m.set(53, icon(Material.ARROW, "ui/next", "<gray>Next page", List.of()), e -> open(p, shop, kind, pg + 1));
        if (shop) {
            m.set(49, icon(Material.ARMOR_STAND, "ui/info", "<#e0b354>Open wardrobe", List.of("<gray>Equip what you own.")),
                    e -> open(p, false, kind, 0));
        } else {
            m.set(47, icon(Material.BARRIER, "ui/cancel", "<red>Unequip " + CosmeticsManager.kindName(kind).toLowerCase(),
                    List.of()), e -> {
                cm.equip(p.getUniqueId(), kind, null);
                p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 0.8f);
                open(p, false, kind, pg);
            });
            m.set(49, icon(Material.EMERALD, "ui/sell", "<#e0b354>Cosmetics Boutique", List.of("<gray>Buy titles, skins and trails.")),
                    e -> open(p, true, kind, 0));
            PlayerCosmetics pc = cm.data(p.getUniqueId());
            boolean hidden = pc != null && pc.hideOthersTrails;
            m.set(51, icon(hidden ? Material.ENDER_EYE : Material.ENDER_PEARL, "ui/info",
                    "<gray>Other players' trails: " + (hidden ? "<red>hidden" : "<green>shown"),
                    List.of("<#c8743a>Click</#c8743a> <gray>to toggle")), e -> {
                cm.toggleHideTrails(p);
                open(p, false, kind, pg);
            });
        }
        m.set(4 + 4, icon(Material.BOOK, "ui/info", "<#e0b354>Cosmetics", List.of(
                "<gray>Titles show before your name in chat.",
                "<gray>Drill skins change your drill's look only.",
                "<gray>Trails follow you around the station.",
                "<dark_gray>Purely cosmetic: no stats.")), null);
        p.openInventory(m.inventory);
    }

    private void click(Player p, Definition d, boolean shop, Kind kind, int page) {
        boolean owned = cm.owns(p.getUniqueId(), d.id());
        if (shop && !owned) {
            if (cm.buy(p, d.id())) p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
        } else if (owned) {
            boolean on = d.id().equals(cm.equipped(p.getUniqueId(), kind).orElse(null));
            cm.equip(p.getUniqueId(), kind, on ? null : d.id());
            p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, on ? 0.8f : 1.3f);
        } else {
            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.5f, 0.6f);
            return;
        }
        open(p, shop, kind, page);
    }

    private ItemStack cosmeticIcon(Player p, Definition d, boolean shop, boolean equipped) {
        CosmeticsConfig.Entry e = cm.entry(d.id());
        boolean owned = cm.owns(p.getUniqueId(), d.id());
        Material mat = e != null ? e.icon() : switch (d.kind()) {
            case TITLE -> Material.NAME_TAG;
            case DRILL_SKIN -> Material.IRON_PICKAXE;
            case TRAIL -> Material.BLAZE_POWDER;
        };
        if (!owned && !shop) mat = d.kind() == Kind.DRILL_SKIN ? mat : Material.GRAY_DYE;
        List<String> lore = new ArrayList<>();
        lore.add("<dark_gray>" + CosmeticsManager.kindName(d.kind()) + " · " + cm.cfg().rarityColor(d.rarity()) + cap(d.rarity()));
        if (d.kind() == Kind.TITLE) {
            lore.add("");
            lore.add("<gray>In chat: " + d.value() + " <gray>" + p.getName());
        }
        lore.add("");
        if (owned) {
            lore.add(equipped ? "<green>✔ Equipped" : "<green>Owned");
            lore.add(equipped ? "<#c8743a>Click</#c8743a> <gray>to unequip" : "<#c8743a>Click</#c8743a> <gray>to equip");
        } else if (shop && e != null) {
            String block = cm.buyBlocker(p, e);
            lore.add("<gray>Price: " + cm.priceText(e));
            lore.add(block == null ? "<#c8743a>Click</#c8743a> <gray>to buy and equip" : block);
        } else {
            lore.add("<red>Locked");
            if (e != null && e.price() != null) lore.add("<gray>Sold in the boutique: " + cm.priceText(e));
            if (!d.source().isBlank()) lore.add("<gray>Unlock: <white>" + d.source());
        }
        String model = d.kind() == Kind.DRILL_SKIN ? d.value() : null;
        ItemStack it = icon(mat, model, cm.coloredName(d), lore);
        if (equipped) {
            ItemMeta im = it.getItemMeta();
            im.setEnchantmentGlintOverride(true);
            it.setItemMeta(im);
        }
        return it;
    }

    private static String cap(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    private ItemStack icon(Material mat, String model, String name, List<String> lore) {
        ItemStack it = new ItemStack(mat);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Text.item(name));
        meta.lore(Text.lore(lore));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        if (model != null && cm.cfg().useItemModels) meta.setItemModel(new NamespacedKey("spacepunk", model));
        it.setItemMeta(meta);
        return it;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Menu m)) return;
        e.setCancelled(true);
        if (e.getClickedInventory() != e.getView().getTopInventory()) return;
        Consumer<InventoryClickEvent> a = m.actions.get(e.getRawSlot());
        if (a != null && e.getWhoClicked() instanceof Player) a.accept(e);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Menu) e.setCancelled(true);
    }
}
