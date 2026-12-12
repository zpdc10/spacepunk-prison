package dev.spacepunk.prison.gangs;

import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.Services;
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
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The crew terminal (/gang): overview, bank, upgrades, contracts and roster. */
final class GangMenu implements Listener {
    private static final int SIZE = 54;
    private static final int SLOT_HEADER = 4;
    private static final int SLOT_BANK = 10;
    private static final int SLOT_UPGRADES = 12, SLOT_HIDEOUT = 13, SLOT_BOOSTERS = 14, SLOT_WARS = 15;
    private static final int[] UPGRADE_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
    private static final int[] BOOSTER_SLOTS = {11, 13, 15, 29, 31, 33};
    private static final int[] WAR_SLOTS = {19, 20, 21, 22, 23, 24, 25};
    private static final int[] RIVAL_SLOTS = {37, 38, 39, 40, 41, 42, 43};
    private static final int SLOT_BACK = 45;
    private static final int SLOT_TOP = 16;
    private static final int[] CONTRACT_SLOTS = {20, 21, 22, 23, 24};
    private static final int MEMBERS_FROM = 27, MEMBERS_TO = 44;
    private static final int SLOT_CHAT = 47;
    private static final int SLOT_CLOSE = 49;
    private static final int SLOT_LOG = 51;

    private final GangManager gangs;

    GangMenu(GangManager gangs) { this.gangs = gangs; }

    enum Page { MAIN, UPGRADES, BOOSTERS, WARS }

    static final class Holder implements InventoryHolder {
        final UUID owner;
        Page page = Page.MAIN;
        final Map<Integer, String> upgradeAt = new HashMap<>();
        final Map<Integer, String> boosterAt = new HashMap<>();
        /** slot -> war id (your wars) */
        final Map<Integer, String> warAt = new HashMap<>();
        /** slot -> gang id (rivals) */
        final Map<Integer, String> rivalAt = new HashMap<>();
        Inventory inventory;

        Holder(UUID owner) { this.owner = owner; }

        @Override public @NotNull Inventory getInventory() { return inventory; }
    }

    void open(Player p) { open(p, Page.MAIN); }

    void openBoosters(Player p) { open(p, Page.BOOSTERS); }

    void openWars(Player p) { open(p, Page.WARS); }

    void openUpgrades(Player p) { open(p, Page.UPGRADES); }

    void open(Player p, Page page) {
        Gang g = gangs.requireGang(p);
        if (g == null) return;
        Holder h = new Holder(p.getUniqueId());
        h.page = page;
        String title = switch (page) {
            case MAIN -> "CREW TERMINAL · ";
            case UPGRADES -> "CREW UPGRADES · ";
            case BOOSTERS -> "BOOSTER RIG · ";
            case WARS -> "WAR TABLE · ";
        };
        h.inventory = Bukkit.createInventory(h, SIZE, Text.mm("<#3a3028>" + title + g.tag));
        render(p, g, h);
        p.openInventory(h.inventory);
        p.playSound(p.getLocation(), Sound.BLOCK_IRON_DOOR_OPEN, 0.6f, 0.9f);
    }

    private void render(Player p, Gang g, Holder h) {
        h.upgradeAt.clear();
        h.boosterAt.clear();
        h.warAt.clear();
        h.rivalAt.clear();
        switch (h.page) {
            case MAIN -> renderMain(p, g, h);
            case UPGRADES -> renderUpgrades(p, g, h);
            case BOOSTERS -> renderBoosters(p, g, h);
            case WARS -> renderWars(p, g, h);
        }
    }

    private void renderMain(Player p, Gang g, Holder h) {
        GangsConfig c = gangs.cfg();
        EconomyService eco = Services.get(EconomyService.class);
        Inventory inv = h.inventory;
        ItemStack filler = icon(Material.GRAY_STAINED_GLASS_PANE, "ui/panel", "<dark_gray> ", null);
        for (int i = 0; i < SIZE; i++) inv.setItem(i, filler);

        // Header
        List<String> head = new ArrayList<>();
        head.add("<gray>Level <white>" + g.level() + "</white>  <dark_gray>·</dark_gray>  " + Numbers.shortFormat(g.points) + " points");
        long next = c.nextLevelPoints(g.points);
        if (next > 0) head.add("<dark_gray>Next level at " + Numbers.shortFormat(next));
        head.add("<gray>This week <white>" + Numbers.shortFormat(g.weeklyPoints) + "</white> pts  <dark_gray>·</dark_gray>  rank #" + weeklyRank(g));
        head.add("<gray>Crew <white>" + g.members.size() + "/" + c.maxMembers(g));
        head.add("");
        head.add("<gray>Upkeep <white>" + eco.format(Currency.CREDITS, c.upkeep(g)) + "</white><gray> every " + c.upkeepIntervalHours + "h");
        if (g.perksSuspended) head.add("<red>Perks offline: the bank couldn't pay upkeep.");
        if (!gangs.territories().isEmpty()) {
            List<String> held = new ArrayList<>();
            for (var e : gangs.territories().entrySet()) if (e.getValue().equals(g.id)) held.add(gangs.territoryName(e.getKey()));
            if (!held.isEmpty()) head.add("<gray>Turf " + String.join("<gray>, ", held));
        }
        if (!g.motd.isBlank()) {
            head.add("");
            head.add("<white>" + Text.MM.escapeTags(g.motd));
        }
        inv.setItem(SLOT_HEADER, icon(Material.WHITE_BANNER, "ui/rank", "<dark_gray>[" + g.coloredTag() + "<dark_gray>]</dark_gray> <white><b>" + g.name, head));

        // Bank
        UUID id = p.getUniqueId();
        List<String> bank = new ArrayList<>();
        bank.add("<gray>Balance " + eco.format(Currency.CREDITS, g.bank) + "<dark_gray> / " + Numbers.shortFormat(c.bankCapacity(g)));
        bank.add("<gray>You can withdraw " + eco.format(Currency.CREDITS, g.rank(id).atLeast(c.rankWithdraw) ? gangs.withdrawable(g, id) : Math.min(gangs.parkedBy(g, id), g.bank)));
        long parked = gangs.parkedBy(g, id);
        if (parked > 0) bank.add("<gray>Parked by you this run <white>" + Numbers.shortFormat(parked));
        bank.add("");
        bank.add("<#8a8070>Prestige lock: what you deposit is parked");
        bank.add("<#8a8070>under your name for this run. From Grade " + c.depositLockGrade);
        bank.add("<#8a8070>it's locked, and prestiging wipes it with");
        bank.add("<#8a8070>your wallet. Gang spending isn't affected.");
        bank.add("");
        bank.add("<#c8743a>/gang deposit <amount|all>");
        bank.add("<#c8743a>/gang withdraw <amount|all>");
        inv.setItem(SLOT_BANK, icon(Material.GOLD_NUGGET, "currency/credit", "<gold>Gang Bank", bank));

        // Section buttons
        int owned = 0, total = 0;
        for (GangsConfig.UpgradeDef d : c.upgrades.values()) { owned += g.upgrade(d.id()); total += d.maxLevel(); }
        inv.setItem(SLOT_UPGRADES, icon(Material.SMITHING_TABLE, null, "<#c8743a>Crew Upgrades",
                List.of("<gray>" + owned + "<dark_gray>/" + total + "</dark_gray> upgrade levels owned.",
                        "<gray>Bunks, Strongbox, Fence Network, Hideout,", "<gray>Sniffers, Plating, Broker, Rig, War Room...", "",
                        "<#c8743a>Click</#c8743a> <gray>to open")));
        HideoutManager hm = gangs.hideouts();
        List<String> hl = new ArrayList<>();
        if (hm != null && hm.has(g)) {
            hl.add("<gray>Level <white>" + g.upgrade("hideout") + "</white><dark_gray> / " + c.maxLevel("hideout"));
            hl.add("<gray>Stash " + (c.stashRows(g) > 0 ? "<white>" + c.stashRows(g) * 9 + " slots" : "<dark_gray>not built"));
            hl.add("<gray>Booster Rig " + (g.upgrade("rig") > 0 ? "<white>" + g.upgrade("rig") : "<dark_gray>not built"));
            hl.add("<gray>War Table " + (g.upgrade("war_room") > 0 ? "<white>" + g.upgrade("war_room") : "<dark_gray>not built"));
            hl.add("<gray>Trophies <white>" + g.warsWon);
            hl.add("");
            hl.add("<#c8743a>Click</#c8743a> <gray>to travel there");
        } else {
            hl.add("<#8a8070>A private den for the crew, with a shared");
            hl.add("<#8a8070>stash, a booster rig and a war table.");
            hl.add("");
            hl.add("<gray>Buy <white>Crew Hideout</white> in upgrades");
            hl.add("<gray>(gang level " + c.minGangLevel("hideout") + ").");
        }
        inv.setItem(SLOT_HIDEOUT, icon(Material.IRON_DOOR, null, "<#c8743a>Crew Hideout", hl));
        List<String> bl = new ArrayList<>();
        for (GangsConfig.BoosterDef b : c.boosters.values()) {
            if (g.boosted(b.id())) bl.add("<light_purple>● " + b.name() + " <gray>" + mins(g.boosterEnds.get(b.id()) - System.currentTimeMillis()) + " left");
        }
        if (bl.isEmpty()) bl.add("<dark_gray>No boosters running.");
        bl.add("");
        bl.add(g.upgrade("rig") > 0 ? "<#c8743a>Click</#c8743a> <gray>to open the rig" : "<gray>Needs the <white>Booster Rig</white> upgrade.");
        inv.setItem(SLOT_BOOSTERS, icon(Material.BREWING_STAND, null, "<light_purple>Crew Boosters", bl));
        WarManager wm = gangs.wars();
        List<String> wl = new ArrayList<>();
        wl.add("<gray>Record <green>" + g.warsWon + "W</green> <red>" + g.warsLost + "L</red> <gray>" + g.warsDrawn + "D");
        if (wm != null) {
            int active = 0;
            for (War w : wm.of(g)) if (w.active()) active++;
            wl.add("<gray>Wars booked or live: <white>" + active);
            wl.add("<gray>Windows: <white>" + wm.windowsLabel());
        }
        wl.add("");
        wl.add("<#c8743a>Click</#c8743a> <gray>to open the war table");
        inv.setItem(SLOT_WARS, icon(Material.CROSSBOW, null, "<dark_red>Gang Wars", wl));

        // Leaderboard
        List<String> top = new ArrayList<>();
        top.add("<gray>This week:");
        List<Gang> ranked = gangs.top(true);
        for (int r = 0; r < Math.min(5, ranked.size()); r++) {
            Gang o = ranked.get(r);
            top.add("<gray>#" + (r + 1) + " [" + o.coloredTag() + "<gray>] <white>" + o.name + "</white> <dark_gray>" + Numbers.shortFormat(o.weeklyPoints));
        }
        top.add("");
        long left = gangs.nextWeekStart() - System.currentTimeMillis();
        top.add("<gray>Resets in <white>" + (left / 86_400_000L) + "d " + (left / 3_600_000L % 24) + "h");
        top.add("<dark_gray>/gang top · /gang top level");
        inv.setItem(SLOT_TOP, icon(Material.GOLDEN_HELMET, "ui/prestige", "<gold>Crew Standings", top));

        // Contracts
        for (int s : CONTRACT_SLOTS) inv.setItem(s, icon(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "ui/panel_rust", "<dark_gray>No contract", null));
        for (int k = 0; k < Math.min(g.contracts.size(), CONTRACT_SLOTS.length); k++) {
            Gang.Contract ct = g.contracts.get(k);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + gangs.objectives().getOrDefault(ct.objective, ct.objective) + ": <white>"
                    + Numbers.shortFormat(ct.progress) + "</white><dark_gray> / " + Numbers.shortFormat(ct.target));
            lore.add(bar(ct.progress, ct.target));
            lore.add("");
            lore.add("<gray>Reward <white>" + Numbers.shortFormat(ct.points) + "</white> points"
                    + (ct.credits > 0 ? " + " + eco.format(Currency.CREDITS, ct.credits) : ""));
            lore.add("<dark_gray>Weekly. New contracts at the reset.");
            ItemStack it = icon(ct.done ? Material.FILLED_MAP : Material.MAP, "ui/info", (ct.done ? "<green>✔ " : "<#c8743a>") + ct.name, lore);
            inv.setItem(CONTRACT_SLOTS[k], it);
        }

        // Members
        int slot = MEMBERS_FROM;
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");
        List<Map.Entry<String, Gang.Member>> roster = new ArrayList<>(g.members.entrySet());
        roster.sort((a, b) -> b.getValue().rank.ordinal() - a.getValue().rank.ordinal());
        for (Map.Entry<String, Gang.Member> e : roster) {
            if (slot > MEMBERS_TO) break;
            Gang.Member m = e.getValue();
            UUID mid = UUID.fromString(e.getKey());
            boolean online = Bukkit.getPlayer(mid) != null;
            List<String> lore = new ArrayList<>();
            lore.add(m.rank.colored());
            lore.add("<gray>Grade <white>" + m.grade);
            lore.add("<gray>Points <white>" + Numbers.shortFormat(m.pointsEarned) + "</white> <dark_gray>(" + Numbers.shortFormat(m.weeklyPoints) + " this week)");
            lore.add("<gray>Deposited <white>" + Numbers.shortFormat(m.deposited));
            lore.add("<dark_gray>Joined " + df.format(new Date(m.joined)));
            ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta sm = (SkullMeta) skull.getItemMeta();
            sm.setPlayerProfile(Bukkit.createProfile(mid, m.name));
            sm.displayName(Text.item((online ? "<green>● " : "<dark_gray>● ") + "<white>" + m.name));
            sm.lore(Text.lore(lore));
            skull.setItemMeta(sm);
            inv.setItem(slot++, skull);
        }

        boolean chat = gangs.chatToggled(id);
        inv.setItem(SLOT_CHAT, icon(chat ? Material.LIME_DYE : Material.GRAY_DYE, "ui/info", "<white>Crew chat: " + (chat ? "<green>on" : "<gray>off"),
                List.of("<gray>Click to send your chat to the crew.", "<dark_gray>Or /gc <message> for one line.")));
        List<String> log = new ArrayList<>();
        SimpleDateFormat tf = new SimpleDateFormat("MM-dd HH:mm");
        for (int k = 0; k < Math.min(10, g.log.size()); k++) {
            Gang.LogEntry le = g.log.get(k);
            log.add("<dark_gray>" + tf.format(new Date(le.at)) + " <gray>" + le.who + " " + le.what + " "
                    + (le.amount >= 0 ? "<green>+" : "<red>") + Numbers.shortFormat(le.amount));
        }
        if (log.isEmpty()) log.add("<dark_gray>Nothing yet.");
        inv.setItem(SLOT_LOG, icon(Material.PAPER, "ui/info", "<white>Bank Log", log));
        inv.setItem(SLOT_CLOSE, icon(Material.BARRIER, "ui/close", "<red>Close", null));
    }

    private void frame(Holder h) {
        Inventory inv = h.inventory;
        ItemStack filler = icon(Material.GRAY_STAINED_GLASS_PANE, "ui/panel", "<dark_gray> ", null);
        for (int i = 0; i < SIZE; i++) inv.setItem(i, filler);
        inv.setItem(SLOT_BACK, icon(Material.ARROW, "ui/back", "<gray>Back", null));
        inv.setItem(SLOT_CLOSE, icon(Material.BARRIER, "ui/close", "<red>Close", null));
    }

    private void renderUpgrades(Player p, Gang g, Holder h) {
        GangsConfig c = gangs.cfg();
        frame(h);
        Inventory inv = h.inventory;
        inv.setItem(SLOT_HEADER, icon(Material.SMITHING_TABLE, null, "<#c8743a><b>CREW UPGRADES",
                List.of("<gray>Paid from the gang bank: <gold>" + Numbers.shortFormat(g.bank) + " Credits",
                        "<gray>Gang level <white>" + g.level(),
                        "<dark_gray>Each level adds " + Numbers.shortFormat(c.upkeepPerUpgradeLevel) + " to upkeep.",
                        g.perksSuspended ? "<red>Perks offline: upkeep unpaid." : "")));
        int i = 0;
        boolean canBuy = g.rank(p.getUniqueId()).atLeast(c.rankUpgrade);
        for (GangsConfig.UpgradeDef d : c.upgrades.values()) {
            if (i >= UPGRADE_SLOTS.length) break;
            int lvl = g.upgrade(d.id());
            List<String> lore = new ArrayList<>();
            lore.add("<#8a8070>" + d.description());
            lore.add("");
            lore.add("<gray>Level <white>" + lvl + "</white><dark_gray> / " + d.maxLevel());
            if (lvl < d.maxLevel()) {
                long cost = d.cost(lvl + 1);
                int need = d.minLevelFor(lvl + 1);
                lore.add("<gray>Next costs " + (g.bank >= cost ? "<gold>" : "<red>") + Numbers.shortFormat(cost) + " Credits</gray> <dark_gray>(bank)");
                if (g.level() < need) lore.add("<red>Needs gang level " + need);
                String missing = gangs.missingRequirement(g, d);
                if (missing != null) lore.add("<red>Needs " + missing);
                lore.add("");
                lore.add(canBuy ? "<#c8743a>Click</#c8743a> <gray>to buy" : "<dark_gray>" + c.rankUpgrade.display + "s and up can buy");
            } else {
                lore.add("<gold><b>MAXED");
            }
            inv.setItem(UPGRADE_SLOTS[i], icon(d.icon(), null, "<#c8743a>" + d.name() + (lvl > 0 ? " <white>" + lvl : ""), lore));
            h.upgradeAt.put(UPGRADE_SLOTS[i], d.id());
            i++;
        }
    }

    private void renderBoosters(Player p, Gang g, Holder h) {
        GangsConfig c = gangs.cfg();
        EconomyService eco = Services.get(EconomyService.class);
        frame(h);
        Inventory inv = h.inventory;
        int rig = g.upgrade("rig");
        inv.setItem(SLOT_HEADER, icon(Material.BREWING_STAND, null, "<light_purple><b>BOOSTER RIG <white>" + rig,
                List.of("<gray>Crew-wide boosts for every member, online or not.", "<gray>Paid from the bank: <gold>" + Numbers.shortFormat(g.bank) + " Credits",
                        "<dark_gray>" + c.rankBoost.display + "s and up can start them.")));
        long now = System.currentTimeMillis();
        int i = 0;
        for (GangsConfig.BoosterDef b : c.boosters.values()) {
            if (i >= BOOSTER_SLOTS.length) break;
            List<String> lore = new ArrayList<>();
            lore.add("<white>" + GangManager.boosterEffect(b) + " <gray>for " + b.minutes() + " minutes");
            lore.add("<gray>Cost " + eco.format(Currency.CREDITS, b.cost()) + " <dark_gray>· cooldown " + b.cooldownHours() + "h");
            lore.add("");
            boolean running = g.boosted(b.id());
            long ready = g.boosterReady.getOrDefault(b.id(), 0L);
            if (rig < b.rigLevel()) lore.add("<red>Needs Booster Rig " + b.rigLevel());
            else if (running) lore.add("<light_purple>Running: " + mins(g.boosterEnds.get(b.id()) - now) + " left");
            else if (ready > now) lore.add("<red>Cooling down: " + mins(ready - now));
            else lore.add("<#c8743a>Click</#c8743a> <gray>to start");
            ItemStack it = icon(running ? Material.DRAGON_BREATH : b.icon(), null, (running ? "<light_purple>● " : "<light_purple>") + b.name(), lore);
            inv.setItem(BOOSTER_SLOTS[i], it);
            h.boosterAt.put(BOOSTER_SLOTS[i], b.id());
            i++;
        }
    }

    private void renderWars(Player p, Gang g, Holder h) {
        GangsConfig c = gangs.cfg();
        EconomyService eco = Services.get(EconomyService.class);
        WarManager wm = gangs.wars();
        frame(h);
        Inventory inv = h.inventory;
        int room = g.upgrade("war_room");
        List<String> head = new ArrayList<>();
        head.add("<gray>Record <green>" + g.warsWon + "W</green> <red>" + g.warsLost + "L</red> <gray>" + g.warsDrawn + "D");
        head.add("<gray>War Room <white>" + room + (room > 0 ? "</white> <dark_gray>· stake " + Numbers.shortFormat(c.warMinStake) + "-"
                + Numbers.shortFormat(c.warMaxStake(room)) + ", " + c.warsPerWindow(room) + "/window" : " <red>(needed to declare)"));
        if (wm != null) {
            long next = wm.nextWindow(System.currentTimeMillis() + c.warNoticeMinutes * 60_000L);
            head.add("<gray>Windows <white>" + wm.windowsLabel() + "</white> <dark_gray>(" + c.warDurationMinutes + " min)");
            if (next > 0) head.add("<gray>A war declared now starts <white>" + wm.when(next));
        }
        head.add("");
        head.add("<#8a8070>Fought in the Undercroft. Score: enemy kills");
        head.add("<#8a8070>(" + c.warKillScore + " x ring), lab captures (" + c.warCaptureScore + "), labs held (" + c.warHoldScore + "/min).");
        head.add("<#8a8070>Accepted wars: winner takes both stakes (-" + Math.round(c.warTax * 100) + "%).");
        head.add("<#c8743a>/gang war declare <crew> [stake]");
        inv.setItem(SLOT_HEADER, icon(Material.CARTOGRAPHY_TABLE, null, "<dark_red><b>WAR TABLE", head));

        for (int s : WAR_SLOTS) inv.setItem(s, icon(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "ui/panel_rust", "<dark_gray>No war", null));
        if (wm != null) {
            int k = 0;
            for (War w : wm.of(g)) {
                if (k >= WAR_SLOTS.length) break;
                boolean att = g.id.equals(w.attacker);
                String enemy = att ? w.defenderName : w.attackerName;
                long mine = att ? w.attackerScore : w.defenderScore, theirs = att ? w.defenderScore : w.attackerScore;
                List<String> lore = new ArrayList<>();
                lore.add("<gray>" + (att ? "You declared" : "Declared on you") + " <dark_gray>·</dark_gray> stake " + eco.format(Currency.CREDITS, w.stake)
                        + (w.accepted ? " <green>(accepted)" : " <dark_gray>(not accepted)"));
                Material mat;
                String name;
                switch (w.state) {
                    case BOOKED -> {
                        mat = Material.PAPER;
                        name = "<#c8743a>vs " + enemy;
                        lore.add("<gray>Starts <white>" + wm.when(w.startsAt));
                        if (!att && !w.accepted) {
                            lore.add("");
                            lore.add("<gold>Shift-click</gold> <gray>to accept (bank pays " + Numbers.shortFormat(w.stake) + ")");
                        }
                    }
                    case LIVE -> {
                        mat = Material.CROSSBOW;
                        name = "<dark_red>⚔ LIVE vs " + enemy;
                        lore.add("<gray>Score " + (mine >= theirs ? "<green>" : "<red>") + mine + " <dark_gray>-</dark_gray> <white>" + theirs);
                        lore.add("<gray>Ends in <white>" + mins(w.endsAt - System.currentTimeMillis()));
                    }
                    default -> {
                        boolean won = g.id.equals(w.winner);
                        mat = w.winner == null ? Material.GRAY_BANNER : won ? Material.RED_BANNER : Material.BLACK_BANNER;
                        name = (w.winner == null ? "<gray>Draw" : won ? "<green>Won" : "<red>Lost") + " <gray>vs " + enemy;
                        lore.add("<gray>Final " + mine + " <dark_gray>-</dark_gray> " + theirs + (w.endedBy != null ? " <dark_gray>(" + w.endedBy + ")" : ""));
                    }
                }
                inv.setItem(WAR_SLOTS[k], icon(mat, null, name, lore));
                h.warAt.put(WAR_SLOTS[k], w.id);
                k++;
            }
        }

        // Rivals: other crews by level, shift-click to declare at the minimum stake.
        List<Gang> rivals = gangs.top(false);
        rivals.remove(g);
        int r = 0;
        for (Gang o : rivals) {
            if (r >= RIVAL_SLOTS.length) break;
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Level <white>" + o.level() + "</white> <dark_gray>·</dark_gray> crew " + o.members.size());
            lore.add("<gray>Record <green>" + o.warsWon + "W</green> <red>" + o.warsLost + "L");
            int labs = WarManager.labsHeld(gangs, o.id);
            if (labs > 0) lore.add("<gray>Holds <white>" + labs + "</white> lab" + (labs == 1 ? "" : "s"));
            lore.add("");
            lore.add(room > 0 ? "<gold>Shift-click</gold> <gray>to declare war (stake " + Numbers.shortFormat(c.warMinStake) + ")"
                    : "<dark_gray>Needs a War Room to declare.");
            inv.setItem(RIVAL_SLOTS[r], icon(Material.WHITE_BANNER, null, "<dark_gray>[" + o.coloredTag() + "<dark_gray>]</dark_gray> <white>" + o.name, lore));
            h.rivalAt.put(RIVAL_SLOTS[r], o.id);
            r++;
        }
    }

    private static String mins(long ms) {
        long m = Math.max(0, ms) / 60_000L;
        return m >= 60 ? (m / 60) + "h " + (m % 60) + "m" : m + "m";
    }

    private int weeklyRank(Gang g) {
        List<Gang> ranked = gangs.top(true);
        return ranked.indexOf(g) + 1;
    }

    private static String bar(long progress, long target) {
        int filled = target <= 0 ? 20 : (int) Math.min(20, progress * 20 / target);
        return "<#c8743a>" + "|".repeat(filled) + "<dark_gray>" + "|".repeat(20 - filled);
    }

    static ItemStack icon(Material mat, String model, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Text.item(name));
        if (lore != null && !lore.isEmpty()) meta.lore(Text.lore(lore));
        if (model != null) meta.setItemModel(new NamespacedKey("spacepunk", model));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        item.setItemMeta(meta);
        dev.spacepunk.prison.util.Tooltips.custom(item);
        return item;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Holder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || e.getClickedInventory() != e.getView().getTopInventory()) return;
        int slot = e.getRawSlot();
        if (slot == SLOT_CLOSE) { p.closeInventory(); return; }
        Gang g0 = gangs.gangFor(p.getUniqueId());
        if (g0 == null) { p.closeInventory(); return; }
        if (h.page != Page.MAIN && slot == SLOT_BACK) {
            h.page = Page.MAIN;
        } else if (h.page == Page.MAIN) {
            if (slot == SLOT_CHAT) gangs.toggleChat(p);
            else if (slot == SLOT_UPGRADES) h.page = Page.UPGRADES;
            else if (slot == SLOT_BOOSTERS) h.page = Page.BOOSTERS;
            else if (slot == SLOT_WARS) h.page = Page.WARS;
            else if (slot == SLOT_HIDEOUT) {
                if (gangs.hideouts() != null && gangs.hideouts().has(g0)) { p.closeInventory(); gangs.hideouts().teleport(p); return; }
                h.page = Page.UPGRADES;
            } else return;
        } else if (h.upgradeAt.containsKey(slot)) {
            gangs.buyUpgrade(p, h.upgradeAt.get(slot));
        } else if (h.boosterAt.containsKey(slot)) {
            gangs.startBooster(p, h.boosterAt.get(slot));
        } else if (h.warAt.containsKey(slot) && gangs.wars() != null) {
            War w = null;
            for (War x : gangs.wars().all()) if (x.id.equals(h.warAt.get(slot))) w = x;
            if (w == null || !e.isShiftClick()) return;
            if (g0.id.equals(w.defender) && !w.accepted && w.state == War.State.BOOKED) gangs.wars().accept(p, w.attackerName);
            else return;
        } else if (h.rivalAt.containsKey(slot) && gangs.wars() != null) {
            Gang t = gangs.byId(h.rivalAt.get(slot));
            if (t == null || !e.isShiftClick()) return;
            gangs.wars().declare(p, t.name, null);
        } else return;
        Gang g = gangs.gangFor(p.getUniqueId());
        if (g == null) { p.closeInventory(); return; }
        render(p, g, h);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }
}
