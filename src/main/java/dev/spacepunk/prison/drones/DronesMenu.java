package dev.spacepunk.prison.drones;

import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The Drone Bay: buy chassis, deploy/recall, upgrade marks, hide your drone. */
final class DronesMenu implements Listener {
    private final DronesManager dm;

    DronesMenu(DronesManager dm) { this.dm = dm; }

    void open(Player p) {
        DroneData d = dm.data(p.getUniqueId());
        if (d == null) return;
        DronesConfig cfg = dm.cfg();
        Menu m = new Menu();
        m.inventory = Bukkit.createInventory(m, 36, Text.mm("<#3cd2dc>Drone Bay"));
        ItemStack filler = icon(Material.GRAY_STAINED_GLASS_PANE, "ui/panel", " ", List.of());
        ItemMeta fm = filler.getItemMeta();
        fm.setHideTooltip(true);
        filler.setItemMeta(fm);
        for (int i = 0; i < 36; i++) m.set(i, filler, null);

        m.set(4, icon(Material.BOOK, "ui/info", "<#3cd2dc>Companion drones", List.of(
                "<gray>A deployed drone follows you, levels up",
                "<gray>from what you do and gives its bonus.",
                "<gray>One drone out at a time.",
                "",
                "<gray>Upgrade a drone's <white>mark</white> at its level cap",
                "<gray>to raise the cap (Shards + Tokens).")), null);

        int[] slots = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24};
        int i = 0;
        for (DronesConfig.DroneDef def : cfg.drones.values()) {
            if (i >= slots.length) break;
            int slot = slots[i++];
            DroneData.Drone dr = d.drones.get(def.id());
            List<String> lore = new ArrayList<>();
            lore.add("<dark_gray>" + def.description());
            lore.add("");
            boolean deployed = def.id().equals(d.deployed);
            if (dr != null) {
                int cap = cfg.cap(dr.mark);
                lore.add("<gray>Mk <white>" + DronesManager.roman(dr.mark) + "</white> · Level <white>" + dr.level + "</white><gray>/" + cap);
                lore.add(bar(dm.progress(dr)) + (dr.level >= cap ? " <#e0b354>CAP" : " <gray>" + Math.round(dm.progress(dr) * 100) + "%"));
                lore.add("<gray>Now: <white>" + DronesManager.bonusText(def, dr.level));
                lore.add("<dark_gray>At " + cfg.cap(cfg.maxMark()) + ": " + DronesManager.bonusText(def, cfg.cap(cfg.maxMark())));
                lore.add("");
                lore.add(deployed ? "<green>✔ Deployed" : "<#c8743a>Left-click</#c8743a> <gray>to deploy");
                if (deployed) lore.add("<#c8743a>Left-click</#c8743a> <gray>to recall");
                DronesConfig.Mark next = dm.nextMark(dr);
                if (next != null) {
                    lore.add("<#c8743a>Right-click</#c8743a> <gray>to upgrade to Mk " + DronesManager.roman(dr.mark + 1)
                            + " (cap " + next.cap() + "): " + cost(next.tokens(), next.shards())
                            + (dr.level < cap ? " <red>(needs Lv " + cap + ")" : ""));
                }
            } else {
                lore.add("<gray>Bonus: <white>" + DronesManager.bonusText(def, 1) + " <gray>at Lv 1");
                lore.add("<dark_gray>Up to " + DronesManager.bonusText(def, cfg.cap(cfg.maxMark())));
                lore.add("");
                lore.add("<gray>Price: " + cost(def.tokens(), def.shards()));
                String block = dm.buyBlocker(p, def);
                lore.add(block == null ? "<#c8743a>Click</#c8743a> <gray>to assemble" : block);
            }
            ItemStack it = dm.droneItem(def.id());
            ItemMeta im = it.getItemMeta();
            im.lore(Text.lore(lore));
            if (deployed) im.setEnchantmentGlintOverride(true);
            if (dr == null) im.displayName(Text.item(def.name() + " <dark_gray>(not owned)"));
            it.setItemMeta(im);
            m.set(slot, it, e -> {
                if (dr == null) dm.buy(p, def.id());
                else if (e.getClick() == ClickType.RIGHT || e.getClick() == ClickType.SHIFT_RIGHT) dm.upgradeMark(p, def.id());
                else if (deployed) dm.recall(p);
                else dm.deploy(p, def.id());
                open(p);
            });
        }
        m.set(31, icon(d.hidden ? Material.ENDER_EYE : Material.ENDER_PEARL, "ui/info",
                "<gray>Drone visibility: " + (d.hidden ? "<red>hidden" : "<green>shown"),
                List.of("<gray>Hidden drones still work.", "<#c8743a>Click</#c8743a> <gray>to toggle")), e -> {
            dm.toggleHidden(p);
            open(p);
        });
        p.openInventory(m.inventory);
    }

    private static String bar(double f) {
        int n = (int) Math.round(f * 20);
        return "<#3cd2dc>" + "|".repeat(n) + "<dark_gray>" + "|".repeat(20 - n);
    }

    private static String cost(long tokens, long shards) {
        EconomyService eco = Services.find(EconomyService.class).orElse(null);
        List<String> parts = new ArrayList<>();
        if (tokens > 0) parts.add(eco == null ? tokens + " Tokens" : eco.format(Currency.TOKENS, tokens));
        if (shards > 0) parts.add(eco == null ? shards + " Shards" : eco.format(Currency.SHARDS, shards));
        return parts.isEmpty() ? "<green>free" : String.join(" <gray>+ ", parts);
    }

    private ItemStack icon(Material mat, String model, String name, List<String> lore) {
        ItemStack it = new ItemStack(mat);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Text.item(name));
        meta.lore(Text.lore(lore));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        if (model != null && dm.cfg().useItemModels) meta.setItemModel(new NamespacedKey("spacepunk", model));
        it.setItemMeta(meta);
        return it;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Menu m)) return;
        e.setCancelled(true);
        if (e.getClickedInventory() != e.getView().getTopInventory()) return;
        Consumer<InventoryClickEvent> a = m.actions.get(e.getRawSlot());
        if (a != null) a.accept(e);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Menu) e.setCancelled(true);
    }
}
