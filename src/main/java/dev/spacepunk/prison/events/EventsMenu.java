package dev.spacepunk.prison.events;

import dev.spacepunk.prison.api.Boosts;
import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.events.EventsConfig.Candidate;
import dev.spacepunk.prison.events.EventsConfig.EventType;
import dev.spacepunk.prison.events.EventsConfig.Perk;
import dev.spacepunk.prison.events.EventsStore.State;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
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
import java.util.function.Consumer;

/** The Station Broadcasts menu (/events) and the Overseer election menu (/overseer). */
final class EventsMenu implements Listener {
    enum View { EVENTS, OVERSEER }

    static final class Holder implements InventoryHolder {
        View view;
        Inventory inventory;
        final Map<Integer, Consumer<InventoryClickEvent>> actions = new HashMap<>();
        @Override public @NotNull Inventory getInventory() { return inventory; }
    }

    private final EventsManager events;

    EventsMenu(EventsManager events) { this.events = events; }

    void open(Player p, View view) {
        Holder h = new Holder();
        h.view = view;
        h.inventory = Bukkit.createInventory(h, view == View.EVENTS ? 36 : 36,
                Text.mm(view == View.EVENTS ? "<dark_gray>Station Broadcasts" : "<dark_gray>Station Overseer Election"));
        render(p, h);
        p.openInventory(h.inventory);
    }

    void refreshAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof Holder h) render(p, h);
        }
    }

    private void render(Player p, Holder h) {
        h.inventory.clear();
        h.actions.clear();
        ItemStack filler = icon(Material.GRAY_STAINED_GLASS_PANE, "ui/panel", " ", List.of());
        ItemMeta fm = filler.getItemMeta();
        fm.setHideTooltip(true);
        filler.setItemMeta(fm);
        for (int i = 0; i < h.inventory.getSize(); i++) h.inventory.setItem(i, filler);
        if (h.view == View.EVENTS) renderEvents(p, h);
        else renderOverseer(p, h);
        set(h, 35, icon(Material.BARRIER, "ui/close", "<red>Close", List.of()), e -> p.closeInventory());
    }

    private void renderEvents(Player p, Holder h) {
        EventsConfig cfg = events.cfg();
        State s = events.state();
        long now = System.currentTimeMillis();
        EventType active = events.activeType();
        List<String> lore = new ArrayList<>();
        if (active != null) {
            lore.add("<gray>" + active.description());
            lore.addAll(EventsConfig.describe(active.boosts()));
            lore.add("");
            lore.add("<gray>Ends in <white>" + EventsManager.shortTime(s.activeEndsAt - now));
            set(h, 4, icon(active.icon(), null, "<#e0a050>⚡ LIVE: " + active.name(), lore), null);
        } else {
            EventType next = s.nextType == null ? null : cfg.types.get(s.nextType);
            lore.add("<gray>No broadcast is running.");
            if (cfg.broadcastsEnabled && next != null) {
                lore.add("<gray>Next: " + next.name() + " <gray>in <white>" + EventsManager.shortTime(s.nextAt - now));
            }
            if (!s.queue.isEmpty()) lore.add("<gray>Paid for and waiting: <white>" + s.queue.size());
            set(h, 4, icon(Material.LIGHTNING_ROD, "ui/info", "<gray>Station Broadcasts", lore), null);
        }

        // Every broadcast type.
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};
        int i = 0;
        for (EventType t : cfg.types.values()) {
            if (i >= slots.length) break;
            List<String> tl = new ArrayList<>();
            tl.add("<gray>" + t.description());
            tl.addAll(EventsConfig.describe(t.boosts()));
            tl.add("<dark_gray>Lasts " + t.minutes() + " minutes");
            if (t.id().equals(s.active)) tl.add("<green>Running now");
            set(h, slots[i++], icon(t.icon(), null, t.name(), tl), null);
        }

        // What is boosted right now, from every source.
        List<String> bl = new ArrayList<>();
        Map<String, Map<String, Double>> sources = Boosts.sources();
        if (sources.isEmpty()) bl.add("<gray>Nothing right now.");
        for (Map.Entry<String, Map<String, Double>> src : sources.entrySet()) {
            String label = switch (src.getKey()) {
                case EventsManager.SRC_EVENT -> "Broadcast";
                case EventsManager.SRC_OVERSEER -> "Overseer";
                default -> src.getKey();
            };
            bl.add("<#c8743a>" + label + ":");
            for (String line : EventsConfig.describe(src.getValue())) bl.add("<dark_gray>· " + line);
        }
        set(h, 29, icon(Material.GLOWSTONE_DUST, "ui/upgrade", "<#e0a050>Active boosts", bl), null);

        // Station Fund.
        if (cfg.fundEnabled) {
            EconomyService eco = Services.get(EconomyService.class);
            List<String> fl = new ArrayList<>();
            fl.add("<gray>Put Tokens in the station's pot. When it");
            fl.add("<gray>reaches the goal, a random broadcast starts");
            fl.add("<gray>for everyone.");
            fl.add("");
            fl.add("<gray>Fund: <white>" + Numbers.shortFormat(s.fund) + " <gray>/ " + Numbers.shortFormat(cfg.fundGoal) + " Tokens");
            fl.add(bar(s.fund, cfg.fundGoal));
            List<String> top = events.topBackers(3);
            if (!top.isEmpty()) fl.add("<gray>Top backers: <white>" + String.join("<gray>, <white>", top));
            long mine = s.backers.getOrDefault(p.getUniqueId().toString(), 0L);
            if (mine > 0) fl.add("<gray>You put in: <white>" + Numbers.shortFormat(mine));
            fl.add("<gray>Your Tokens: " + eco.format(Currency.TOKENS, eco.balance(p.getUniqueId(), Currency.TOKENS)));
            fl.add("");
            List<Long> amounts = cfg.fundAmounts;
            fl.add("<#c8743a>Left-click <gray>put in " + Numbers.shortFormat(amounts.get(0)));
            if (amounts.size() > 1) fl.add("<#c8743a>Right-click <gray>put in " + Numbers.shortFormat(amounts.get(1)));
            if (amounts.size() > 2) fl.add("<#c8743a>Shift-click <gray>put in " + Numbers.shortFormat(amounts.get(2)));
            set(h, 31, icon(Material.HOPPER, "ui/add", "<#e0a050>Station Fund", fl), e -> {
                long amount = amounts.get(0);
                if (e.isShiftClick() && amounts.size() > 2) amount = amounts.get(2);
                else if (e.getClick() == ClickType.RIGHT && amounts.size() > 1) amount = amounts.get(1);
                EventsManager.FundResult r = events.fund(p, amount);
                switch (r) {
                    case OK -> {
                        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.3f);
                        Text.send(p, "<gray>You put <white>" + Numbers.shortFormat(amount) + " Tokens</white> in the Station Fund.");
                    }
                    case TOO_POOR -> deny(p, "You don't have " + Numbers.shortFormat(amount) + " Tokens.");
                    default -> deny(p, "The Station Fund is closed.");
                }
                refreshAll();
            });
        }

        if (cfg.overseerEnabled) {
            Candidate c = events.overseer();
            List<String> ol = new ArrayList<>();
            if (c == null) ol.add("<gray>No Overseer yet: the first election is running.");
            else {
                ol.add("<gray>Overseer: " + c.name() + " <gray>" + c.title());
                for (Perk perk : c.perks()) ol.add("<dark_gray>· <white>" + perk.name());
            }
            ol.add("<gray>Election ends in <white>" + EventsManager.shortTime(s.termEndsAt - now));
            ol.add("");
            ol.add("<#c8743a>Click to vote");
            set(h, 33, icon(Material.PLAYER_HEAD, "ui/rank", "<#c8743a>Station Overseer", ol), e -> open(p, View.OVERSEER));
        }
    }

    private void renderOverseer(Player p, Holder h) {
        EventsConfig cfg = events.cfg();
        State s = events.state();
        long now = System.currentTimeMillis();
        Candidate current = events.overseer();
        List<String> cl = new ArrayList<>();
        if (current == null) {
            cl.add("<gray>The station has no Overseer yet.");
            cl.add("<gray>The first election picks one.");
        } else {
            cl.add("<gray>" + current.title());
            cl.add("<dark_gray>Term " + Math.max(1, s.term - 1));
            cl.add("");
            for (Perk perk : current.perks()) {
                cl.add("<white>" + perk.name() + "<gray>: " + perk.description());
                for (String line : EventsConfig.describe(perk.boosts())) cl.add("<dark_gray>  · " + line);
            }
        }
        cl.add("");
        cl.add("<gray>Term ends in <white>" + EventsManager.shortTime(s.termEndsAt - now));
        set(h, 4, icon(current == null ? Material.SKELETON_SKULL : current.icon(), null,
                current == null ? "<gray>No Overseer" : "<#c8743a>Overseer " + current.name(), cl), null);

        List<Candidate> ballot = events.ballot();
        Map<String, Integer> tally = events.tally();
        int total = Math.max(1, s.votes.size());
        String mine = events.voteOf(p.getUniqueId());
        int[] slots = switch (ballot.size()) {
            case 1 -> new int[]{13};
            case 2 -> new int[]{11, 15};
            case 3 -> new int[]{11, 13, 15};
            case 4 -> new int[]{10, 12, 14, 16};
            case 5 -> new int[]{11, 12, 13, 14, 15};
            case 6 -> new int[]{10, 11, 12, 14, 15, 16};
            default -> new int[]{10, 11, 12, 13, 14, 15, 16};
        };
        for (int i = 0; i < Math.min(ballot.size(), slots.length); i++) {
            Candidate c = ballot.get(i);
            int votes = tally.getOrDefault(c.id(), 0);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + c.title());
            if (!c.lore().isEmpty()) lore.add("<dark_gray><italic>" + c.lore());
            lore.add("");
            for (Perk perk : c.perks()) {
                lore.add("<white>" + perk.name() + "<gray>: " + perk.description());
                for (String line : EventsConfig.describe(perk.boosts())) lore.add("<dark_gray>  · " + line);
            }
            lore.add("");
            lore.add("<gray>Votes: <white>" + votes + " <gray>(" + Math.round(votes * 100.0 / total) + "%)");
            lore.add(bar(votes, total));
            lore.add("");
            lore.add(c.id().equals(mine) ? "<green>✔ Your vote" : "<#c8743a>Click to vote");
            ItemStack item = icon(c.icon(), null, (c.id().equals(mine) ? "<green>✔ " : "") + c.name(), lore);
            if (c.id().equals(mine)) {
                ItemMeta m = item.getItemMeta();
                m.setEnchantmentGlintOverride(true);
                item.setItemMeta(m);
            }
            set(h, slots[i], item, e -> {
                switch (events.vote(p, c.id())) {
                    case OK -> {
                        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.2f);
                        Text.send(p, "<gray>You voted for " + c.name() + "<gray>."
                                + (cfg.voteRewardTokens > 0 ? " <gray>Thanks for voting: <white>+" + cfg.voteRewardTokens + " Tokens" : ""));
                    }
                    case CHANGED -> {
                        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.0f);
                        Text.send(p, "<gray>You changed your vote to " + c.name() + "<gray>.");
                    }
                    case SAME -> { }
                    case LOW_GRADE -> deny(p, "Reach Grade " + cfg.voteMinGrade + " to vote.");
                    default -> deny(p, "That candidate isn't on the ballot.");
                }
                refreshAll();
            });
        }

        List<String> il = new ArrayList<>();
        il.add("<gray>Every " + EventsManager.days(cfg.termDays) + " the station elects an");
        il.add("<gray>Overseer. The winner's perks apply to");
        il.add("<gray>everyone for their whole term.");
        il.add("<gray>One vote per player (Grade " + cfg.voteMinGrade + "+). You can");
        il.add("<gray>change it until the election ends.");
        il.add("<gray>Most votes wins; ties are drawn by lot.");
        if (!cfg.incumbentCanRun) il.add("<gray>The sitting Overseer can't run again.");
        il.add("");
        il.add("<gray>Voters so far: <white>" + s.votes.size());
        il.add("<gray>Election ends in <white>" + EventsManager.shortTime(s.termEndsAt - now));
        set(h, 31, icon(Material.WRITABLE_BOOK, "ui/info", "<gray>How the election works", il), null);

        if (!s.history.isEmpty()) {
            List<String> hl = new ArrayList<>();
            for (EventsStore.Past past : s.history) {
                Candidate c = cfg.candidates.get(past.candidate);
                hl.add("<dark_gray>Term " + past.term + ": <white>" + (c == null ? past.candidate : c.name())
                        + " <gray>(" + past.votes + "/" + past.voters + " votes)");
            }
            set(h, 29, icon(Material.BOOKSHELF, null, "<gray>Past Overseers", hl), null);
        }
        set(h, 27, icon(Material.ARROW, "ui/back", "<gray>Back to Station Broadcasts", List.of()), e -> open(p, View.EVENTS));
    }

    private static String bar(long have, long goal) {
        int cells = 20;
        int filled = (int) Math.max(0, Math.min(cells, Math.round((double) have / Math.max(1, goal) * cells)));
        return "<#e0a050>" + "|".repeat(filled) + "<dark_gray>" + "|".repeat(cells - filled);
    }

    private void set(Holder h, int slot, ItemStack item, Consumer<InventoryClickEvent> action) {
        h.inventory.setItem(slot, item);
        if (action != null) h.actions.put(slot, action);
    }

    private static void deny(Player p, String msg) {
        p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.6f, 1f);
        Text.send(p, "<red>" + msg);
    }

    private ItemStack icon(Material mat, String model, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Text.item(name));
        if (lore != null && !lore.isEmpty()) meta.lore(Text.lore(lore));
        if (model != null && events.cfg().useItemModels) meta.setItemModel(new NamespacedKey("spacepunk", model));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        item.setItemMeta(meta);
        dev.spacepunk.prison.util.Tooltips.custom(item);
        return item;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Holder h)) return;
        e.setCancelled(true);
        if (e.getClickedInventory() != e.getView().getTopInventory()) return;
        Consumer<InventoryClickEvent> a = h.actions.get(e.getRawSlot());
        if (a != null) a.accept(e);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }
}
