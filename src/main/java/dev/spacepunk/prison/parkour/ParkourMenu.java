package dev.spacepunk.prison.parkour;

import dev.spacepunk.prison.api.MineService;
import dev.spacepunk.prison.api.Services;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * /parkour: every mine's run, one row per deck, with today's reward status, best times, weekly place and data cores.
 * Left-click goes to the run, right-click to its expert run, shift-click shows the weekly board.
 */
final class ParkourMenu implements Listener {
    private final ParkourManager parkour;
    private final ParkourCommands commands;

    ParkourMenu(ParkourManager parkour, ParkourCommands commands) {
        this.parkour = parkour;
        this.commands = commands;
    }

    private static final class Holder implements InventoryHolder {
        Inventory inventory;
        final Map<Integer, String> slots = new HashMap<>();
        @Override public @NotNull Inventory getInventory() { return inventory; }
    }

    void open(Player p) {
        Holder h = new Holder();
        h.inventory = Bukkit.createInventory(h, 54, Text.mm("<#3a3028>MAINTENANCE RUNS"));
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta fm = filler.getItemMeta();
        fm.setItemModel(new NamespacedKey("spacepunk", "ui/panel"));
        fm.setHideTooltip(true);
        filler.setItemMeta(fm);
        for (int i = 0; i < 54; i++) h.inventory.setItem(i, filler);

        List<MineService.MineInfo> mines = new ArrayList<>();
        Services.find(MineService.class).ifPresent(ms -> mines.addAll(ms.mines()));
        int[] perDeck = new int[6];
        for (MineService.MineInfo m : mines) {
            int deck = ParkourConfig.deckOf(m.requiredGrade());
            int col = perDeck[deck]++;
            if (col > 6) continue;
            int slot = (deck - 1) * 9 + 1 + col;
            Course c = parkour.courses().get(m.id());
            h.inventory.setItem(slot, icon(p, m, c));
            if (c != null) h.slots.put(slot, m.id());
        }
        for (int d = 1; d <= 5; d++) {
            ParkourConfig.Tier t = parkour.cfg().tier(d);
            ParkourConfig.Tier x = parkour.cfg().tier(d, true);
            List<String> lore = new ArrayList<>(List.of("<gray>Gaps " + t.gapMin() + "-" + t.gapMax()
                    + ", checkpoint every " + t.checkpointEvery() + " jumps"));
            if (parkour.cfg().expertEnabled) lore.add("<#ff5a3c>Expert: <gray>" + x.name() + ", checkpoint every " + x.checkpointEvery());
            h.inventory.setItem((d - 1) * 9, item(Material.LADDER, ParkourManager.deckColor(d * 5) + "<bold>" + t.name(), lore, false));
        }
        ParkourConfig cfg = parkour.cfg();
        h.inventory.setItem(48, item(Material.GOLD_INGOT, "<#e0c040>Weekly time trials", weeklyLore(cfg), false));
        h.inventory.setItem(49, item(Material.CLOCK, "<#e0c040>Daily rewards", List.of(
                "<gray>Each run pays one reward roll a day,", "<gray>with a small chance at something rare.",
                "<gray>Expert runs have their own, better roll.",
                "<gray>Rolls reset in <white>" + parkour.untilReset()), false));
        if (cfg.coresEnabled) {
            int[] t = parkour.coreTotals(p.getUniqueId());
            List<String> lore = new ArrayList<>(List.of("<gray>Hidden on side ledges off each run.", "<gray>Make the detour jump and grab one",
                    "<gray>for Tokens. Sparks give them away.", "", "<gray>Recovered: <white>" + t[0] + "/" + t[1]));
            for (ParkourConfig.Milestone m : cfg.milestones) {
                if (m.count() > t[0]) {
                    lore.add("<gray>Next milestone: <white>" + m.count() + "</white> " + ParkourManager.prizeText(new ParkourConfig.Prize(m.tokens(), m.shards())));
                    break;
                }
            }
            h.inventory.setItem(50, item(Material.HEAVY_CORE, "<#8fd3ff>Data cores", lore, false));
        }
        p.openInventory(h.inventory);
        p.playSound(p.getLocation(), Sound.BLOCK_CHAIN_PLACE, 0.6f, 1f);
    }

    private ItemStack icon(Player p, MineService.MineInfo m, Course c) {
        String color = ParkourManager.deckColor(m.requiredGrade());
        if (c == null) return item(Material.GRAY_DYE, "<gray>" + m.displayName(), List.of("<dark_gray>No run built yet"), false);
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Grade " + c.grade + " · " + c.jumps + " jumps · " + c.checkpoints.size() + " checkpoints");
        boolean open = parkour.canRun(p, c);
        boolean ready = parkour.rewardReady(p.getUniqueId(), c.id);
        describe(p, c, lore);
        if (!open) lore.add("<red>Needs Grade " + c.grade);
        else lore.add(ready ? "<green>Reward roll ready today" : "<dark_gray>Reward claimed, resets in " + parkour.untilReset());

        Course x = parkour.courses().get(Course.idFor(c.mineId, true));
        boolean expertReady = false;
        if (x != null) {
            lore.add("");
            lore.add("<#ff5a3c><bold>Expert run</bold> <gray>" + x.jumps + " jumps · " + x.checkpoints.size() + " checkpoints");
            if (!parkour.expertUnlocked(p, x)) lore.add("<dark_gray>Finish the normal run once to unlock");
            else {
                describe(p, x, lore);
                expertReady = open && parkour.rewardReady(p.getUniqueId(), x.id);
                if (open) lore.add(expertReady ? "<green>Expert reward roll ready today" : "<dark_gray>Expert reward claimed today");
            }
        }
        lore.add("");
        if (open) {
            lore.add("<yellow>Click to go to the start");
            if (x != null && parkour.expertUnlocked(p, x)) lore.add("<yellow>Right-click for the expert run");
        }
        lore.add("<yellow>Shift-click for the weekly board (right: expert)");
        Material mat = !open ? Material.IRON_BARS : ready ? Material.LIME_CONCRETE : expertReady ? Material.RED_CONCRETE : Material.CLOCK;
        return item(mat, color + m.displayName(), lore, open && (ready || expertReady));
    }

    /** Best, record, weekly place and data cores for one course. */
    private void describe(Player p, Course c, List<String> lore) {
        ParkourManager.Stats s = parkour.stats(p.getUniqueId(), c.id);
        lore.add(s != null && s.best > 0 ? "<gray>Your best: <white>" + ParkourManager.time(s.best) + " <dark_gray>(" + s.completions + " runs)"
                : "<gray>Your best: <dark_gray>none yet");
        parkour.record(c.id).ifPresent(r -> lore.add("<gray>Record: <gold>" + ParkourManager.time(r.millis()) + " <gray>by " + r.name()));
        WeeklyBoard wb = parkour.weekly();
        int rank = wb.rank(c.id, p.getUniqueId());
        var top = wb.top(c.id, 1);
        String leader = top.isEmpty() ? "<dark_gray>no times yet" : "<gold>" + ParkourManager.time(top.get(0).getValue().millis) + " <gray>by "
                + top.get(0).getValue().name;
        lore.add("<gray>This week: " + leader + (rank > 0 ? " <dark_gray>· you #" + rank + "/" + wb.entrants(c.id) : ""));
        if (!c.cores.isEmpty()) lore.add("<#8fd3ff>Data cores: <white>" + parkour.coresFound(p.getUniqueId(), c) + "/" + c.cores.size());
    }

    private List<String> weeklyLore(ParkourConfig cfg) {
        List<String> lore = new ArrayList<>(List.of("<gray>Every run (and expert run) has its", "<gray>own board of best times this week.",
                "<gray>Top places are paid every Monday:"));
        for (int i = 0; i < 3; i++) {
            ParkourConfig.Prize pr = cfg.weeklyPrize(i, 1, false);
            if (pr != null) lore.add(" <gold>#" + (i + 1) + " <gray>" + ParkourManager.prizeText(pr) + " <dark_gray>(Scrapyard)");
        }
        lore.add("<gray>Deeper decks pay more, expert runs x" + new java.text.DecimalFormat("0.##").format(cfg.weeklyExpertMultiplier) + ".");
        lore.add("<gray>A board needs " + cfg.weeklyMinEntrants + "+ runners to pay.");
        lore.add("<gray>Settles in <white>" + WeeklyBoard.untilReset(cfg.zone));
        List<String> last = parkour.weekly().lastWinners();
        if (!last.isEmpty()) {
            lore.add("");
            lore.add("<gray>Last week's winners:");
            for (int i = 0; i < Math.min(5, last.size()); i++) lore.add(" <white>" + last.get(i));
            if (last.size() > 5) lore.add(" <dark_gray>+" + (last.size() - 5) + " more");
        }
        return lore;
    }

    private static ItemStack item(Material m, String name, List<String> lore, boolean glow) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Text.item(name));
        meta.lore(Text.lore(lore));
        if (glow) meta.setEnchantmentGlintOverride(true);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        it.setItemMeta(meta);
        dev.spacepunk.prison.util.Tooltips.custom(it);
        return it;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Holder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || e.getClickedInventory() != e.getView().getTopInventory()) return;
        String id = h.slots.get(e.getRawSlot());
        if (id == null) return;
        p.closeInventory();
        if (e.isShiftClick()) commands.top(p, e.isRightClick() ? Course.idFor(id, true) : id);
        else if (e.isRightClick() && parkour.courses().containsKey(Course.idFor(id, true))) commands.go(p, Course.idFor(id, true));
        else commands.go(p, id);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }
}
