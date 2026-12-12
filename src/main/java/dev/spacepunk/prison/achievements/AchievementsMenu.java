package dev.spacepunk.prison.achievements;

import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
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
import java.util.Map;
import java.util.function.Consumer;

/** /achievements: category overview, then one page per category with progress bars. */
final class AchievementsMenu implements Listener {
    private static final int PER_PAGE = 36;
    private final AchievementsManager am;
    private boolean useModels = true;

    AchievementsMenu(AchievementsManager am) { this.am = am; }

    void useModels(boolean b) { useModels = b; }

    void openOverview(Player p) {
        AchievementData d = am.data(p.getUniqueId());
        if (d == null) return;
        AchievementsConfig cfg = am.cfg();
        Menu m = new Menu();
        m.inventory = Bukkit.createInventory(m, 45, Text.mm("<#e0b354>Achievements"));
        fill(m, 45);
        m.set(4, summary(p), null);
        int[] slots = {19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
        int i = 0;
        for (AchievementsConfig.Category c : cfg.categories.values()) {
            if (i >= slots.length) break;
            int done = 0, total = 0;
            for (AchievementsConfig.Def a : cfg.achievements.values()) {
                if (!a.category().equals(c.id())) continue;
                total++;
                if (d.unlocked.containsKey(a.id())) done++;
            }
            if (total == 0) continue;
            List<String> lore = List.of(bar(total == 0 ? 0 : (double) done / total) + " <white>" + done + "<gray>/" + total,
                    "", "<#c8743a>Click</#c8743a> <gray>to view");
            m.set(slots[i++], icon(c.icon(), null, c.name(), lore, done == total), e -> openCategory(p, c.id(), 0));
        }
        p.openInventory(m.inventory);
    }

    private ItemStack summary(Player p) {
        AchievementsConfig cfg = am.cfg();
        int pts = am.points(p.getUniqueId());
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Points: <#e0b354>" + pts + "</#e0b354><gray>/" + cfg.totalPoints());
        lore.add("<gray>Unlocked: <white>" + am.unlockedCount(p.getUniqueId()) + "</white><gray>/" + cfg.achievements.size());
        Map.Entry<Integer, List<String>> next = cfg.pointRewards.higherEntry(pts);
        if (next != null) lore.add("<gray>Next milestone: <white>" + next.getKey() + " pts</white> <dark_gray>(cosmetic reward)");
        return icon(Material.NETHER_STAR, null, "<#e0b354><bold>Your record", lore, false);
    }

    void openCategory(Player p, String category, int page) {
        AchievementData d = am.data(p.getUniqueId());
        if (d == null) return;
        AchievementsConfig cfg = am.cfg();
        AchievementsConfig.Category cat = cfg.categories.get(category);
        Menu m = new Menu();
        m.inventory = Bukkit.createInventory(m, 54, Text.mm(cat == null ? "Achievements" : cat.name()));
        fill(m, 54);
        List<AchievementsConfig.Def> list = new ArrayList<>();
        for (AchievementsConfig.Def a : cfg.achievements.values()) if (a.category().equals(category)) list.add(a);
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        int pg = Math.max(0, Math.min(page, pages - 1));
        for (int i = 0; i < PER_PAGE; i++) {
            int idx = pg * PER_PAGE + i;
            if (idx >= list.size()) break;
            AchievementsConfig.Def a = list.get(idx);
            boolean done = d.unlocked.containsKey(a.id());
            List<String> lore = new ArrayList<>();
            if (a.hidden() && !done) {
                m.set(9 + i, icon(Material.GRAY_DYE, null, "<dark_gray>???", List.of("<dark_gray>A hidden achievement.",
                        "<#e0b354>" + a.points() + " pts"), false), null);
                continue;
            }
            lore.add("<gray>" + a.description());
            lore.add("");
            long prog = Math.min(a.amount(), am.progress(p, a));
            lore.add(bar(done ? 1 : (double) prog / a.amount()) + " <white>" + Numbers.shortFormat(done ? a.amount() : prog)
                    + "<gray>/" + Numbers.shortFormat(a.amount()));
            lore.add("<#e0b354>" + a.points() + " pts");
            String rewards = am.rewardLore(a.rewards());
            if (!rewards.isEmpty()) lore.add("<gray>Reward: " + rewards);
            if (done) lore.add("<green>✔ Unlocked");
            m.set(9 + i, icon(done ? a.icon() : Material.GRAY_DYE, null, (done ? "<#e0b354>" : "<gray>") + a.name(), lore, done), null);
        }
        m.set(49, icon(Material.ARROW, "ui/back", "<gray>Back", List.of()), e -> openOverview(p));
        if (pg > 0) m.set(45, icon(Material.ARROW, "ui/previous", "<gray>Previous page", List.of()), e -> openCategory(p, category, pg - 1));
        if (pg < pages - 1) m.set(53, icon(Material.ARROW, "ui/next", "<gray>Next page", List.of()), e -> openCategory(p, category, pg + 1));
        m.set(4, summary(p), null);
        p.openInventory(m.inventory);
    }

    private void fill(Menu m, int size) {
        ItemStack filler = icon(Material.GRAY_STAINED_GLASS_PANE, "ui/panel", " ", List.of());
        ItemMeta fm = filler.getItemMeta();
        fm.setHideTooltip(true);
        filler.setItemMeta(fm);
        for (int i = 0; i < size; i++) {
            if (size == 54 && i >= 9 && i < 45) continue;
            m.set(i, filler, null);
        }
    }

    private static String bar(double f) {
        int n = (int) Math.round(Math.max(0, Math.min(1, f)) * 20);
        return "<#e0b354>" + "|".repeat(n) + "<dark_gray>" + "|".repeat(20 - n);
    }

    private ItemStack icon(Material mat, String model, String name, List<String> lore) {
        return icon(mat, model, name, lore, false);
    }

    private ItemStack icon(Material mat, String model, String name, List<String> lore, boolean glint) {
        ItemStack it = new ItemStack(mat);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Text.item(name));
        meta.lore(Text.lore(lore));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        if (glint) meta.setEnchantmentGlintOverride(true);
        if (model != null && useModels) meta.setItemModel(new NamespacedKey("spacepunk", model));
        it.setItemMeta(meta);
        dev.spacepunk.prison.util.Tooltips.custom(it);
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
