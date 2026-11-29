package dev.spacepunk.prison.mining;

import dev.spacepunk.prison.api.MineService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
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
import java.util.List;

/** /mining: level and perks, ore collections, and what's happening in the mines. */
final class MiningMenu implements Listener {
    enum View { MAIN, COLLECTIONS, EVENTS }

    static final class Holder implements InventoryHolder {
        final View view;
        final int page;
        Inventory inventory;

        Holder(View view, int page) {
            this.view = view;
            this.page = page;
        }

        @Override public @NotNull Inventory getInventory() { return inventory; }
    }

    private static final int PER_PAGE = 45;
    private final MiningManager manager;

    MiningMenu(MiningManager manager) { this.manager = manager; }

    void open(Player p, View view, int page) {
        MiningData d = manager.data(p.getUniqueId());
        if (d == null) {
            Text.send(p, "<red>Your profile is still loading.");
            return;
        }
        Holder h = new Holder(view, Math.max(0, page));
        String title = switch (view) {
            case MAIN -> "<#c8743a>Mining · Level " + d.level;
            case COLLECTIONS -> "<#c8743a>Ore Collections";
            case EVENTS -> "<#c8743a>Mine Events";
        };
        Inventory inv = Bukkit.createInventory(h, 54, Text.mm(title));
        h.inventory = inv;
        switch (view) {
            case MAIN -> main(inv, d);
            case COLLECTIONS -> collections(inv, d, h.page);
            case EVENTS -> events(inv);
        }
        p.openInventory(inv);
    }

    private void main(Inventory inv, MiningData d) {
        MiningConfig cfg = manager.cfg();
        List<String> lore = new ArrayList<>();
        if (d.level >= cfg.maxLevel) {
            lore.add("<#ffd23f>Max level");
        } else {
            long need = cfg.xpFor(d.level);
            lore.add(MineEvent.bar(manager.progress(d), 20, "<#c8743a>", "<dark_gray>") + " <gray>" + Numbers.shortFormat((long) d.xp)
                    + "/" + Numbers.shortFormat(need) + " XP");
        }
        lore.add("");
        lore.add("<gray>Mined ore sells for <white>+" + MiningManager.pct(manager.sellBonus(d.level)));
        double pc = manager.prospectorChance(d.level);
        if (pc > 0) lore.add("<gray>Prospector chance <white>" + MiningManager.pct(pc));
        lore.add("");
        lore.add("<gray>Earn XP by mining (hand blocks count most,");
        lore.add("<gray>deeper mines pay more) and from mine events.");
        lore.add("<gray>Your Mining level is kept when you prestige.");
        lore.add("");
        lore.add("<dark_gray>Total XP " + Numbers.shortFormat((long) d.totalXp));
        inv.setItem(4, icon(Material.IRON_PICKAXE, "<#c8743a><bold>Mining Level " + d.level, lore));

        int[] slots = {19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
        int i = 0;
        for (MiningConfig.Perk perk : cfg.perks.values()) {
            if (i >= slots.length) break;
            boolean on = d.level >= perk.level();
            inv.setItem(slots[i++], icon(on ? Material.LIME_DYE : Material.GRAY_DYE,
                    (on ? "<#9cf27a>" : "<dark_gray>") + perk.name() + " <gray>(level " + perk.level() + ")",
                    List.of("<gray>" + perk.description(), "", on ? "<#9cf27a>Unlocked" : "<red>Unlocks at Mining level " + perk.level())));
        }

        long totalBlocks = d.collected.values().stream().mapToLong(Long::longValue).sum();
        int tiers = d.tierClaimed.values().stream().mapToInt(Integer::intValue).sum();
        inv.setItem(39, icon(Material.BOOK, "<#4fa8ff>Ore Collections", List.of(
                "<gray>Every block type you mine has a", "<gray>collection. Tiers pay Tokens + XP and", "<gray>make that ore sell for more.",
                "", "<gray>Blocks mined <white>" + Numbers.shortFormat(totalBlocks), "<gray>Tiers reached <white>" + tiers,
                "", "<#c8743a>Click to open")));
        inv.setItem(41, icon(Material.BELL, "<#ffd23f>Mine Events", List.of(
                "<gray>Surges, gas leaks, cave-ins and patrol", "<gray>drones hit mines with players in them.",
                "", "<gray>Events joined <white>" + d.eventsJoined, "<gray>Drones scrapped <white>" + d.dronesScrapped,
                "<gray>Valves sealed <white>" + d.valvesSealed, "<gray>Crates opened <white>" + d.cratesOpened,
                "", "<#c8743a>Click to see what's running")));
        inv.setItem(49, icon(Material.BARRIER, "<red>Close", List.of()));
    }

    private void collections(Inventory inv, MiningData d, int page) {
        MiningConfig cfg = manager.cfg();
        List<Material> all = manager.collectionOrder();
        int pages = Math.max(1, (all.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < PER_PAGE; i++) {
            int idx = page * PER_PAGE + i;
            if (idx >= all.size()) break;
            Material m = all.get(idx);
            long count = d.collected.getOrDefault(MiningManager.key(m), 0L);
            int tier = d.tierClaimed.getOrDefault(MiningManager.key(m), 0);
            String name = MiningManager.itemName(m);
            if (count == 0) {
                inv.setItem(i, icon(Material.GRAY_DYE, "<dark_gray>???", List.of("<gray>Not mined yet.")));
                continue;
            }
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Mined <white>" + Numbers.shortFormat(count));
            lore.add("<gray>Tier <white>" + tier + "/" + cfg.tiers.size()
                    + (tier > 0 ? " <green>(+" + MiningManager.pct(cfg.sellPerTier * tier) + " value)" : ""));
            long next = cfg.nextTier(count);
            if (next > 0) {
                lore.add(MineEvent.bar(count / (double) next, 20, "<#4fa8ff>", "<dark_gray>") + " <gray>" + Numbers.shortFormat(count) + "/" + Numbers.shortFormat(next));
                long t = cfg.at(cfg.tierTokens, tier), x = cfg.at(cfg.tierXp, tier);
                lore.add("<dark_gray>Next: +" + MiningManager.pct(cfg.sellPerTier) + " value, " + Numbers.shortFormat(t) + "+ Tokens, " + Numbers.shortFormat(x) + " XP");
            } else {
                lore.add("<#ffd23f>Collection complete");
            }
            Material shown = m.isItem() ? m : Material.STONE;
            ItemStack it = icon(shown, (tier >= cfg.tiers.size() ? "<#ffd23f>" : "<white>") + name, lore);
            it.setAmount(Math.max(1, Math.min(64, tier)));
            inv.setItem(i, it);
        }
        if (page > 0) inv.setItem(45, icon(Material.ARROW, "<gray>Previous page", List.of()));
        if (page < pages - 1) inv.setItem(53, icon(Material.ARROW, "<gray>Next page", List.of()));
        inv.setItem(49, icon(Material.OAK_DOOR, "<gray>Back", List.of()));
    }

    private void events(Inventory inv) {
        MiningConfig cfg = manager.cfg();
        int slot = 10;
        for (MiningConfig.EventType t : cfg.events.values()) {
            Material icon = switch (t.id()) {
                case "gas_leak" -> Material.LIGHTNING_ROD;
                case "cave_in" -> Material.GRAVEL;
                case "patrol_drone" -> Material.OBSERVER;
                default -> Material.GLOWSTONE_DUST;
            };
            inv.setItem(slot, icon(icon, t.colored(), eventLore(t)));
            slot += 2;
        }
        List<String> running = new ArrayList<>();
        MineEvents ev = manager.events();
        long now = System.currentTimeMillis();
        Services.find(MineService.class).ifPresent(ms -> {
            for (MineService.MineInfo m : ms.mines()) {
                MineEvent e = ev == null ? null : ev.activeIn(m.id());
                if (e != null) running.add("<white>" + m.displayName() + " <dark_gray>· " + e.status(now).get(0));
            }
        });
        if (running.isEmpty()) running.add("<gray>Nothing running right now.");
        running.add("");
        running.add("<gray>Events only start in mines with players in them.");
        inv.setItem(31, icon(Material.CLOCK, "<#ffd23f>Running now", running));
        inv.setItem(49, icon(Material.OAK_DOOR, "<gray>Back", List.of()));
    }

    private static List<String> eventLore(MiningConfig.EventType t) {
        return switch (t.id()) {
            case "gas_leak" -> List.of("<gray>Valves rupture on the walkway. While", "<gray>the gas is out, mining heats your drill.",
                    "<gray>Right-click valves to seal them for", "<gray>Tokens; seal all for clean air (+ore).");
            case "cave_in" -> List.of("<gray>The ceiling drops rubble into the most", "<gray>dug-out part of the pit: fresh ore.",
                    "<gray>A buried supply crate sits on top.", "<gray>Everyone can open it once.");
            case "patrol_drone" -> List.of("<gray>A security drone sweeps the pit and", "<gray>jams drills (heat). Hit it to scrap it;",
                    "<gray>everyone with enough hits shares Tokens,", "<gray>XP and scrap parts.");
            default -> List.of("<gray>Part of the pit turns into the mine's", "<gray>richest ore, and everything mined there",
                    "<gray>yields more ore and Mining XP.");
        };
    }

    static ItemStack icon(Material m, String name, List<String> lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Text.item(name));
        meta.lore(Text.lore(lore));
        meta.addItemFlags(ItemFlag.values());
        it.setItemMeta(meta);
        return it;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Holder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != e.getView().getTopInventory()) return;
        int slot = e.getRawSlot();
        switch (h.view) {
            case MAIN -> {
                if (slot == 39) open(p, View.COLLECTIONS, 0);
                else if (slot == 41) open(p, View.EVENTS, 0);
                else if (slot == 49) p.closeInventory();
            }
            case COLLECTIONS -> {
                if (slot == 45 && h.page > 0) open(p, View.COLLECTIONS, h.page - 1);
                else if (slot == 53) open(p, View.COLLECTIONS, h.page + 1);
                else if (slot == 49) open(p, View.MAIN, 0);
            }
            case EVENTS -> {
                if (slot == 49) open(p, View.MAIN, 0);
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }
}
