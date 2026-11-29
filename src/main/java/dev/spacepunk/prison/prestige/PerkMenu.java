package dev.spacepunk.prison.prestige;

import dev.spacepunk.prison.api.CosmeticsService;
import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.MineService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.prestige.PrestigeConfig.Branch;
import dev.spacepunk.prison.prestige.PrestigeConfig.Milestone;
import dev.spacepunk.prison.prestige.PrestigeConfig.PerkDef;
import dev.spacepunk.prison.util.Numbers;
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
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** /perks (the Shard perk tree), /milestones and the Black Site list. Every click is cancelled and routed by slot. */
final class PerkMenu implements Listener {
    private final PerkManager perks;

    PerkMenu(PerkManager perks) { this.perks = perks; }

    private static final class Holder implements InventoryHolder {
        Inventory inventory;
        final Map<Integer, Consumer<Player>> actions = new HashMap<>();
        @Override public @NotNull Inventory getInventory() { return inventory; }
    }

    private static final int[] MILESTONE_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};

    // ------------------------------------------------------------------ main

    void openMain(Player p) {
        UUID id = p.getUniqueId();
        PerkData d = perks.data(id);
        if (d == null) { Text.send(p, "<red>Your profile is still loading."); return; }
        Holder h = holder(45, "<#3a2f44>SHARD PERK TREE");
        int prestige = perks.prestige(id);
        set(h, 4, item(Material.AMETHYST_CLUSTER, "<light_purple><bold>Shard Perk Tree", List.of(
                "<gray>Shards: <light_purple>◆ " + perks.shards(id),
                "<gray>Spent on perks: <white>" + Numbers.shortFormat(d.spent),
                "<gray>Prestige: <light_purple>P" + prestige,
                "",
                "<dark_gray>Each prestige pays Shards. Spend them on",
                "<dark_gray>permanent perks that survive every prestige."), true), null);
        for (Branch b : perks.cfg().branches.values()) {
            List<PerkDef> list = perks.cfg().perksOf(b.id());
            int owned = 0, max = 0;
            for (PerkDef def : list) {
                owned += Math.min(d.level(def.id()), def.maxLevel());
                max += def.maxLevel();
            }
            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + b.blurb());
            lore.add("");
            lore.add("<gray>Levels: <white>" + owned + "</white><dark_gray>/" + max);
            lore.add("");
            lore.add("<yellow>Click to open");
            set(h, b.slot(), item(b.icon(), b.name(), lore, owned > 0), pl -> openBranch(pl, b.id()));
        }
        Milestone next = perks.cfg().milestones.ceilingEntry(prestige + 1) == null ? null : perks.cfg().milestones.ceilingEntry(prestige + 1).getValue();
        List<String> ml = new ArrayList<>();
        ml.add("<gray>Every 5 prestiges: a title, Shards,");
        ml.add("<gray>a permanent bonus, and drill skins.");
        ml.add("<gray>Claimed: <white>" + d.milestones.size() + "</white><dark_gray>/" + perks.cfg().milestones.size());
        if (next != null) ml.add("<gray>Next: <light_purple>Prestige " + next.prestige());
        ml.add("");
        ml.add("<yellow>Click to view");
        set(h, 32, item(Material.NETHER_STAR, "<light_purple>Prestige Milestones", ml, false), this::openMilestones);
        set(h, 38, item(Material.CRYING_OBSIDIAN, "<#d4304a>Black Sites", List.of(
                "<gray>Prestige-only mines: richer ore,", "<gray>hazardous air, hotter drills.", "", "<yellow>Click to view"), false),
                this::openBlackSites);
        if (Services.find(CosmeticsService.class).isPresent()) {
            set(h, 42, item(Material.ARMOR_STAND, "<#e0c070>Wardrobe", List.of("<gray>Equip milestone titles", "<gray>and drill skins.", "",
                    "<yellow>Click to open"), false), pl -> Services.find(CosmeticsService.class).ifPresent(c -> c.openWardrobe(pl)));
        }
        long wait = perks.respecWait(id);
        List<String> rl = new ArrayList<>();
        rl.add("<gray>Clears every perk and refunds");
        rl.add("<white>" + PerkManager.pct(perks.cfg().respecRefund) + "</white> <gray>of Shards spent.");
        rl.add("<gray>Refund now: <light_purple>◆ " + Numbers.shortFormat(perks.respecRefund(id)));
        rl.add("");
        if (d.perks.isEmpty()) rl.add("<dark_gray>Nothing to reset.");
        else if (wait > 0) rl.add("<red>Available in " + duration(wait));
        else rl.add("<yellow>Click to reset");
        set(h, 44, item(Material.GRINDSTONE, "<red>Respec", rl, false), pl -> {
            if (!d.perks.isEmpty() && perks.respecWait(id) <= 0) openRespec(pl);
        });
        set(h, 36, item(Material.BOOK, "<gray>How it works", List.of(
                "<gray>Perks have levels. Each level costs",
                "<gray>more Shards than the last.",
                "<gray>Some need a prestige level or",
                "<gray>another perk first.",
                "<gray>Bonuses apply everywhere, at once,",
                "<gray>and are never lost on prestige."), false), null);
        p.openInventory(h.inventory);
        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.7f, 1.2f);
    }

    // ------------------------------------------------------------------ branch

    void openBranch(Player p, String branchId) {
        UUID id = p.getUniqueId();
        PerkData d = perks.data(id);
        Branch b = perks.cfg().branches.get(branchId);
        if (d == null || b == null) return;
        Holder h = holder(54, "<#3a2f44>PERKS · " + Text.MM.stripTags(b.name()).toUpperCase());
        set(h, 4, item(b.icon(), b.name(), List.of("<gray>" + b.blurb(), "", "<gray>Shards: <light_purple>◆ " + perks.shards(id)), true), null);
        set(h, 0, item(Material.ARROW, "<gray>Back", List.of(), false), this::openMain);
        for (PerkDef def : perks.cfg().perksOf(branchId)) {
            if (def.slot() < 9 || def.slot() >= 54) continue;
            set(h, def.slot(), perkIcon(p, d, def), pl -> {
                PerkManager.BuyResult r = perks.buy(pl, def);
                switch (r) {
                    case OK -> { }
                    case MAXED -> Text.send(pl, "<gray>" + def.name() + " is at max level.");
                    case PRESTIGE -> Text.send(pl, "<red>" + def.name() + " needs <light_purple>Prestige " + def.prestige() + "<red>.");
                    case REQUIRES -> Text.send(pl, "<red>Install the required perks first.");
                    case POOR -> Text.send(pl, "<red>Not enough Shards.");
                    case NOT_LOADED -> Text.send(pl, "<red>Your profile is still loading.");
                }
                if (r != PerkManager.BuyResult.OK) pl.playSound(pl.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.7f, 0.6f);
                openBranch(pl, branchId);
            });
        }
        p.openInventory(h.inventory);
    }

    private ItemStack perkIcon(Player p, PerkData d, PerkDef def) {
        UUID id = p.getUniqueId();
        int lvl = Math.min(d.level(def.id()), def.maxLevel());
        PerkManager.BuyResult state = perks.check(id, def);
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Level <white>" + lvl + "</white><dark_gray>/" + def.maxLevel());
        lore.add(lvl > 0 ? "<gray>Now: " + perks.bonusText(def, lvl) : "<dark_gray>Not installed");
        if (lvl < def.maxLevel()) lore.add("<gray>Next: " + perks.bonusText(def, lvl + 1));
        lore.add("");
        if (def.prestige() > 0) {
            boolean ok = perks.prestige(id) >= def.prestige();
            lore.add((ok ? "<green>✔ " : "<red>✘ ") + "<gray>Prestige " + def.prestige());
        }
        for (Map.Entry<String, Integer> r : def.requires().entrySet()) {
            PerkDef rd = perks.cfg().perks.get(r.getKey());
            boolean ok = d.level(r.getKey()) >= r.getValue();
            lore.add((ok ? "<green>✔ " : "<red>✘ ") + "<gray>" + (rd == null ? r.getKey() : rd.name()) + " " + PerkManager.roman(r.getValue()));
        }
        if (lvl < def.maxLevel()) {
            long cost = def.costOf(lvl + 1);
            boolean afford = Services.get(EconomyService.class).balance(id, Currency.SHARDS) >= cost;
            lore.add((afford ? "<green>✔ " : "<red>✘ ") + "<gray>Costs <light_purple>◆ " + Numbers.shortFormat(cost));
            lore.add("");
            lore.add(state == PerkManager.BuyResult.OK ? "<yellow>Click to install" : "<dark_gray>Locked");
        } else {
            lore.add("<light_purple>Max level");
        }
        boolean locked = lvl == 0 && (state == PerkManager.BuyResult.PRESTIGE || state == PerkManager.BuyResult.REQUIRES);
        String color = lvl >= def.maxLevel() ? "<light_purple>" : lvl > 0 ? "<green>" : locked ? "<dark_gray>" : "<white>";
        ItemStack it = item(locked ? Material.GRAY_DYE : def.icon(), color + def.name() + (lvl > 0 ? " " + PerkManager.roman(lvl) : ""),
                lore, lvl >= def.maxLevel());
        if (locked) model(it, "ui/locked");
        it.setAmount(Math.max(1, Math.min(64, lvl)));
        return it;
    }

    // ------------------------------------------------------------------ milestones

    void openMilestones(Player p) {
        UUID id = p.getUniqueId();
        PerkData d = perks.data(id);
        if (d == null) return;
        int prestige = perks.prestige(id);
        Holder h = holder(45, "<#3a2f44>PRESTIGE MILESTONES");
        set(h, 0, item(Material.ARROW, "<gray>Back", List.of(), false), this::openMain);
        set(h, 4, item(Material.NETHER_STAR, "<light_purple>Prestige Milestones", List.of(
                "<gray>Your prestige: <light_purple>P" + prestige,
                "<gray>Claimed automatically when reached."), true), null);
        int i = 0;
        for (Milestone m : perks.cfg().milestones.values()) {
            if (i >= MILESTONE_SLOTS.length) break;
            boolean claimed = d.milestones.contains(m.prestige());
            List<String> lore = new ArrayList<>();
            if (m.title() != null) lore.add("<gray>Title: " + m.title());
            if (m.skin() != null) lore.add("<gray>Drill skin: " + m.skin().name());
            if (m.shards() > 0) lore.add("<gray>Bonus: <light_purple>◆ " + m.shards() + " Shards");
            for (Map.Entry<String, Double> s : m.stats().entrySet()) lore.add("<gray>Permanent: " + perks.statText(s.getKey(), s.getValue()));
            lore.add("");
            lore.add(claimed ? "<green>✔ Claimed" : "<dark_gray>Reach Prestige " + m.prestige());
            Material icon = claimed ? (m.skin() != null ? Material.DIAMOND_PICKAXE : Material.NAME_TAG) : Material.GRAY_DYE;
            ItemStack it = item(icon, (claimed ? "<light_purple>" : "<gray>") + "Prestige " + m.prestige(), lore, claimed && m.skin() != null);
            if (!claimed) model(it, "ui/locked");
            set(h, MILESTONE_SLOTS[i++], it, null);
        }
        if (Services.find(CosmeticsService.class).isPresent()) {
            set(h, 40, item(Material.ARMOR_STAND, "<#e0c070>Wardrobe", List.of("<gray>Equip your titles and skins.", "", "<yellow>Click to open"), false),
                    pl -> Services.find(CosmeticsService.class).ifPresent(c -> c.openWardrobe(pl)));
        }
        p.openInventory(h.inventory);
    }

    // ------------------------------------------------------------------ black sites

    void openBlackSites(Player p) {
        UUID id = p.getUniqueId();
        int prestige = perks.prestige(id);
        Holder h = holder(36, "<#3a2f44>BLACK SITES");
        set(h, 0, item(Material.ARROW, "<gray>Back", List.of(), false), this::openMain);
        set(h, 4, item(Material.CRYING_OBSIDIAN, "<#d4304a>Black Sites", List.of(
                "<gray>Sealed, condemned sections of each deck.",
                "<gray>Open from the deck's first grade once",
                "<gray>you reach their prestige level.",
                "<gray>Richer ore, but hazardous air and",
                "<gray>hotter drills. Rebreather perks help."), false), null);
        List<MineService.MineInfo> sites = new ArrayList<>();
        Services.find(MineService.class).ifPresent(ms -> ms.mines().forEach(m -> { if (m.requiredPrestige() > 0) sites.add(m); }));
        sites.sort(Comparator.comparingInt(MineService.MineInfo::requiredPrestige));
        int slot = 10;
        for (MineService.MineInfo m : sites) {
            if (slot > 16) break;
            boolean open = prestige >= m.requiredPrestige();
            List<String> lore = new ArrayList<>();
            lore.add((open ? "<green>✔ " : "<red>✘ ") + "<gray>Prestige " + m.requiredPrestige());
            lore.add("<gray>Grade " + m.requiredGrade() + "+");
            lore.add("<gray>Hazard level: <red>" + m.hazardLevel());
            lore.add("<gray>Drill heat: <white>x" + PerkManager.num(m.heatMultiplier()));
            lore.add(m.spawn() == null ? "<dark_gray>Not built yet" : "<gray>Ore left: <white>" + Math.round(m.fillRatio() * 100) + "%");
            lore.add("");
            lore.add(open && m.spawn() != null ? "<yellow>Click to travel" : "<dark_gray>Locked");
            ItemStack it = item(open ? Material.CRYING_OBSIDIAN : Material.GRAY_DYE, (open ? "<#d4304a>" : "<gray>") + m.displayName(), lore, false);
            if (!open) model(it, "ui/locked");
            String mineId = m.id();
            set(h, slot++, it, open ? pl -> { pl.closeInventory(); pl.performCommand("mine " + mineId); } : null);
        }
        p.openInventory(h.inventory);
    }

    // ------------------------------------------------------------------ respec

    private void openRespec(Player p) {
        Holder h = holder(27, "<#3a2f44>RESET PERKS?");
        long refund = perks.respecRefund(p.getUniqueId());
        set(h, 11, item(Material.LIME_CONCRETE, "<green>Reset every perk", List.of(
                "<gray>Refund: <light_purple>◆ " + Numbers.shortFormat(refund),
                "<gray>Cooldown: <white>" + PerkManager.num(perks.cfg().respecCooldownHours) + "h"), false), pl -> {
            long r = perks.respec(pl);
            if (r < 0) Text.send(pl, "<red>You can't reset right now.");
            else Text.send(pl, "<gray>Perk tree cleared. Refunded <light_purple>◆ " + Numbers.shortFormat(r) + "<gray> Shards.");
            openMain(pl);
        });
        set(h, 15, item(Material.RED_CONCRETE, "<red>Cancel", List.of(), false), this::openMain);
        p.openInventory(h.inventory);
    }

    // ------------------------------------------------------------------ plumbing

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Holder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() != e.getView().getTopInventory()) return;
        Consumer<Player> a = h.actions.get(e.getRawSlot());
        if (a != null) a.accept(p);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }

    private static Holder holder(int size, String title) {
        Holder h = new Holder();
        h.inventory = Bukkit.createInventory(h, size, Text.mm(title));
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta fm = filler.getItemMeta();
        fm.setItemModel(new NamespacedKey("spacepunk", "ui/panel"));
        fm.setHideTooltip(true);
        filler.setItemMeta(fm);
        for (int i = 0; i < size; i++) h.inventory.setItem(i, filler);
        return h;
    }

    private static void set(Holder h, int slot, ItemStack it, Consumer<Player> action) {
        if (slot < 0 || slot >= h.inventory.getSize()) return;
        h.inventory.setItem(slot, it);
        if (action != null) h.actions.put(slot, action);
    }

    private static ItemStack item(Material m, String name, List<String> lore, boolean glow) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Text.item(name));
        meta.lore(Text.lore(lore));
        meta.addItemFlags(ItemFlag.values());
        if (glow) meta.setEnchantmentGlintOverride(true);
        it.setItemMeta(meta);
        return it;
    }

    private static void model(ItemStack it, String key) {
        ItemMeta meta = it.getItemMeta();
        meta.setItemModel(new NamespacedKey("spacepunk", key));
        it.setItemMeta(meta);
    }

    private static String duration(long ms) {
        long m = ms / 60_000;
        return m >= 60 ? (m / 60) + "h " + (m % 60) + "m" : Math.max(1, m) + "m";
    }
}
