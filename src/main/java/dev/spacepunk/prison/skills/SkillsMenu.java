package dev.spacepunk.prison.skills;

import dev.spacepunk.prison.api.Skills;
import dev.spacepunk.prison.api.TokenDrops;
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
import java.util.Map;
import java.util.UUID;

/** /skills: every skill on one page, a page per skill (level, bonuses, perks), and the Station Rank milestones. */
final class SkillsMenu implements Listener {
    enum View { MAIN, SKILL, RANK }

    static final class Holder implements InventoryHolder {
        final View view;
        final String skill;
        final Map<Integer, String> slots = new java.util.HashMap<>();
        Inventory inventory;

        Holder(View view, String skill) {
            this.view = view;
            this.skill = skill;
        }

        @Override public @NotNull Inventory getInventory() { return inventory; }
    }

    private static final int[] SKILL_SLOTS = {19, 20, 21, 22, 23, 24, 25, 30, 31, 32, 29, 33};
    private static final int[] PERK_SLOTS = {19, 20, 21, 22, 23, 28, 29, 30, 31, 32, 37, 38, 39, 40, 41};

    /** Plain-language names for stats, used to show what a skill's levels add up to. */
    private static final Map<String, String> LABELS = Map.ofEntries(
            Map.entry("workshop.value", "workshop goods value"),
            Map.entry("workshop.heat", "machine heat"),
            Map.entry("workshop.quality", "Refined chance"),
            Map.entry("workshop.locker", "Bay Locker space"),
            Map.entry("workshop.offline", "offline catch-up efficiency"),
            Map.entry("workshop.offline_hours", "hours of offline catch-up"),
            Map.entry("workshop.speed", "bay speed"),
            Map.entry("workshop.discount", "machine prices"),
            Map.entry("workshop.double_craft", "double craft chance"),
            Map.entry("parkour.reward", "daily parkour rewards"),
            Map.entry("parkour.double_roll", "chance to roll the daily reward twice"),
            Map.entry("parkour.core_sense", "blocks of data core sense"),
            Map.entry("parkour.recovery", "seconds of Speed after a fall"),
            Map.entry("agility.hub_speed", "walking speed on the hub"),
            Map.entry("chemistry.cook_speed", "cook speed"),
            Map.entry("chemistry.doses", "doses from your own cooks"),
            Map.entry("chemistry.high", "stim high duration"),
            Map.entry("chemistry.comedown", "comedown duration"),
            Map.entry("chemistry.guard", "time thieves need on your still"),
            Map.entry("smuggling.detect", "scanner detection"),
            Map.entry("smuggling.bribe", "bribe cost"),
            Map.entry("smuggling.hide", "stacks always hidden"),
            Map.entry("smuggling.fence", "fence pay"),
            Map.entry("smuggling.crack", "time to crack stills"),
            Map.entry("guns.spread", "gun spread"),
            Map.entry("guns.recoil", "gun recoil"),
            Map.entry("guns.magazine", "magazine size"),
            Map.entry("guns.ammo_save", "chance to save ammo"),
            Map.entry("combat.reload", "reload time"),
            Map.entry("salvage.scrap", "scrap part odds"),
            Map.entry("salvage.cache", "salvage cache contents"),
            Map.entry("salvage.relic_double", "double relic chance"),
            Map.entry("mining.rare_find", "rare drop odds while mining"),
            Map.entry("commerce.auction_fee", "Black Market listing fees"),
            Map.entry("commerce.auction_listings", "Black Market listing slots"),
            Map.entry("commerce.exchange_tax", "exchange tax"),
            Map.entry("commerce.exchange_orders", "exchange order slots"),
            Map.entry("combat.knockout", "knockout slowness"),
            Map.entry("combat.bounty_xp", "Bounty XP"),
            Map.entry("combat.pve_damage", "damage to monsters"),
            Map.entry("combat.boss_damage", "boss damage"),
            Map.entry("combat.pve_loot", "monster loot"),
            Map.entry("fishing.bite-speed", "bite speed"),
            Map.entry("fishing.strength", "line strength"),
            Map.entry("fishing.treasure", "treasure odds"),
            Map.entry("fishing.zone", "catch zone"),
            Map.entry("fishing.double-catch", "double catch chance"),
            Map.entry("fishing.rare-luck", "rare fish odds"),
            Map.entry("fishing.scales", "Scales from gutting"),
            Map.entry("fishing.creature", "sea creature odds"),
            Map.entry("fishing.harpoon", "damage to sea creatures"),
            Map.entry("fishing.value", "fish value"));

    /** Stats that are plain numbers, not percentages. */
    private static final java.util.Set<String> FLAT = java.util.Set.of("workshop.offline_hours", "parkour.core_sense",
            "parkour.recovery", "smuggling.hide", "commerce.auction_listings", "commerce.exchange_orders", "fishing.harpoon");

    private final SkillsManager skills;

    SkillsMenu(SkillsManager skills) { this.skills = skills; }

    void open(Player p, View view, String skill) {
        UUID id = p.getUniqueId();
        if (!skills.loaded(id)) {
            Text.send(p, "<red>Your profile is still loading.");
            return;
        }
        SkillsConfig.Skill s = skills.cfg().skill(skill);
        if (view == View.SKILL && s == null) view = View.MAIN;
        Holder h = new Holder(view, s == null ? null : s.id());
        String title = switch (view) {
            case MAIN -> "<#3a3028>Skills · Station Rank " + skills.stationRank(id);
            case SKILL -> "<#3a3028>" + s.name() + " · Level " + skills.level(id, s.id());
            case RANK -> "<#3a3028>Station Rank rewards";
        };
        Inventory inv = Bukkit.createInventory(h, 54, Text.mm(title));
        h.inventory = inv;
        filler(inv);
        switch (view) {
            case MAIN -> main(inv, h, p);
            case SKILL -> skill(inv, p, s);
            case RANK -> rank(inv, p);
        }
        p.openInventory(inv);
    }

    private void main(Inventory inv, Holder h, Player p) {
        UUID id = p.getUniqueId();
        inv.setItem(4, rankIcon(p, true));
        int i = 0;
        for (SkillsConfig.Skill s : skills.cfg().skills.values()) {
            if (i >= SKILL_SLOTS.length || !skills.present(id, s)) continue;
            int level = skills.level(id, s.id());
            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + s.summary());
            lore.add("");
            if (s.owned()) {
                SkillsData.Track t = skills.data(id).track(s.id());
                if (t.level >= skills.cfg().maxLevel) lore.add("<#ffd23f>Max level");
                else lore.add(bar(skills.progress(s, t), "<" + s.color() + ">") + " <gray>" + Numbers.shortFormat((long) t.xp)
                        + "/" + Numbers.shortFormat((long) skills.cfg().xpFor(s, t.level)) + " XP");
            }
            lore.add("<gray>" + s.levelText());
            int unlocked = (int) s.perks().stream().filter(pk -> level >= pk.level()).count();
            if (!s.perks().isEmpty()) lore.add("<gray>Perks unlocked <white>" + unlocked + "/" + s.perks().size());
            SkillsConfig.Perk next = s.perks().stream().filter(pk -> level < pk.level()).findFirst().orElse(null);
            if (next != null) lore.add("<dark_gray>Next: " + next.name() + " at level " + next.level());
            lore.add("");
            lore.add("<#c8743a>Click for details");
            ItemStack it = icon(s.icon(), s.colored() + " <white>" + level, lore);
            it.setAmount(Math.max(1, Math.min(64, level)));
            inv.setItem(SKILL_SLOTS[i], it);
            h.slots.put(SKILL_SLOTS[i], s.id());
            i++;
        }
        inv.setItem(49, icon(Material.BARRIER, "<red>Close", List.of()));
    }

    private ItemStack rankIcon(Player p, boolean clickable) {
        UUID id = p.getUniqueId();
        int rank = skills.stationRank(id);
        double avg = skills.averageLevel(id);
        List<String> lore = new ArrayList<>();
        lore.add("<gray>The average level of all your skills.");
        lore.add("<gray>Every skill counts, so try everything.");
        lore.add("");
        lore.add("<gray>Average level <white>" + String.format(java.util.Locale.ROOT, "%.1f", avg));
        if (rank < skills.cfg().maxLevel) lore.add(bar(avg - Math.floor(avg), "<#8fd3ff>") + " <gray>to rank " + (rank + 1));
        SkillsConfig.Milestone next = skills.cfg().milestones.values().stream().filter(m -> m.rank() > rank).findFirst().orElse(null);
        if (next != null) lore.add("<dark_gray>Next reward at rank " + next.rank());
        if (clickable) {
            lore.add("");
            lore.add("<#c8743a>Click for rank rewards");
        }
        return icon(Material.NETHER_STAR, "<#8fd3ff><bold>Station Rank " + rank, lore);
    }

    private void skill(Inventory inv, Player p, SkillsConfig.Skill s) {
        UUID id = p.getUniqueId();
        int level = skills.level(id, s.id());
        List<String> lore = new ArrayList<>();
        lore.add("<gray>" + s.summary());
        lore.add("");
        if (s.owned()) {
            SkillsData.Track t = skills.data(id).track(s.id());
            if (t.level >= skills.cfg().maxLevel) lore.add("<#ffd23f>Max level");
            else lore.add(bar(skills.progress(s, t), "<" + s.color() + ">") + " <gray>" + Numbers.shortFormat((long) t.xp)
                    + "/" + Numbers.shortFormat((long) skills.cfg().xpFor(s, t.level)) + " XP");
            lore.add("<dark_gray>Total XP " + Numbers.shortFormat((long) t.totalXp));
        } else {
            lore.add("<gray>Levels and XP come from <white>/" + switch (s.owner()) {
                case Skills.FISHING -> "fish";
                case Skills.COMBAT -> "combat stats";
                default -> "mining";
            } + "</white>.");
        }
        lore.add("<gray>" + s.levelText());
        lore.add("<gray>Kept when you prestige.");
        Map<String, Double> now = skills.statsOf(s, level);
        if (!now.isEmpty()) {
            lore.add("");
            lore.add("<#ffd23f>Right now:");
            for (Map.Entry<String, Double> e : now.entrySet()) lore.add("<gray>" + describe(e.getKey(), e.getValue()));
        }
        inv.setItem(4, icon(s.icon(), s.colored() + " <white>Level " + level, lore));

        int i = 0;
        for (SkillsConfig.Perk perk : s.perks()) {
            if (i >= PERK_SLOTS.length) break;
            boolean on = level >= perk.level();
            inv.setItem(PERK_SLOTS[i++], icon(on ? Material.LIME_DYE : Material.GRAY_DYE,
                    (on ? "<#9cf27a>" : "<dark_gray>") + perk.name() + " <gray>(level " + perk.level() + ")",
                    List.of("<gray>" + perk.description(), "", on ? "<#9cf27a>Unlocked" : "<red>Unlocks at " + s.name() + " level " + perk.level())));
        }
        if (Skills.MINING.equals(s.owner())) {
            inv.setItem(22, icon(Material.IRON_PICKAXE, "<#c8743a>Mining perks", List.of(
                    "<gray>Mining has its own 9 perks, ore", "<gray>collections and mine events.", "", "<#c8743a>Click to open /mining")));
        }
        inv.setItem(45, icon(Material.OAK_DOOR, "<gray>Back", List.of()));
        inv.setItem(49, icon(Material.BARRIER, "<red>Close", List.of()));
    }

    private void rank(Inventory inv, Player p) {
        UUID id = p.getUniqueId();
        SkillsData d = skills.data(id);
        int rank = skills.stationRank(id);
        inv.setItem(4, rankIcon(p, false));
        int[] slots = {19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
        int i = 0;
        for (SkillsConfig.Milestone m : skills.cfg().milestones.values()) {
            if (i >= slots.length) break;
            boolean got = d.ranksClaimed.contains(m.rank());
            List<String> lore = new ArrayList<>();
            if (m.tokens() > 0) lore.add("<aqua>" + Numbers.shortFormat(Math.max(1, Math.round(m.tokens() * TokenDrops.scale(id)))) + " Tokens <dark_gray>(grows with grade and prestige)");
            if (m.title() != null) lore.add("<gray>Title " + m.title());
            if (m.skin() != null) lore.add("<gray>Drill skin " + m.skin().name());
            lore.add("");
            lore.add(got ? "<#9cf27a>Claimed" : rank >= m.rank() ? "<#ffd23f>Paying out in a moment" : "<red>Reach Station Rank " + m.rank());
            ItemStack it = icon(got ? Material.LIME_DYE : m.skin() != null ? Material.NETHERITE_PICKAXE : m.title() != null ? Material.NAME_TAG : Material.PRISMARINE_CRYSTALS,
                    (got ? "<#9cf27a>" : "<white>") + "Station Rank " + m.rank(), lore);
            inv.setItem(slots[i++], it);
        }
        inv.setItem(45, icon(Material.OAK_DOOR, "<gray>Back", List.of()));
        inv.setItem(49, icon(Material.BARRIER, "<red>Close", List.of()));
    }

    static String describe(String stat, double v) {
        String label = LABELS.getOrDefault(stat, stat);
        if (FLAT.contains(stat)) {
            String n = Math.abs(v - Math.round(v)) < 0.05 ? Long.toString(Math.round(v)) : String.format(java.util.Locale.ROOT, "%.1f", v);
            return (v >= 0 ? "+" : "") + n + " " + label;
        }
        return SkillsManager.pct(v) + " " + label;
    }

    static String bar(double progress, String color) {
        int filled = (int) Math.round(Math.max(0, Math.min(1, progress)) * 20);
        return color + "|".repeat(filled) + "<dark_gray>" + "|".repeat(20 - filled);
    }

    private static void filler(Inventory inv) {
        ItemStack pane = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta meta = pane.getItemMeta();
        meta.setHideTooltip(true);
        pane.setItemMeta(meta);
        for (int i = 0; i < inv.getSize(); i++) inv.setItem(i, pane);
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
        if (slot == 49) { p.closeInventory(); return; }
        switch (h.view) {
            case MAIN -> {
                if (slot == 4) open(p, View.RANK, null);
                else if (h.slots.containsKey(slot)) open(p, View.SKILL, h.slots.get(slot));
            }
            case SKILL -> {
                if (slot == 45) open(p, View.MAIN, null);
                else if (slot == 22 && Skills.MINING.equals(skills.cfg().skill(h.skill).owner())) {
                    p.closeInventory();
                    p.performCommand("mining");
                }
            }
            case RANK -> {
                if (slot == 45) open(p, View.MAIN, null);
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }
}
