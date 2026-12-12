package dev.spacepunk.prison.exchange;

import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.exchange.Commodities.Commodity;
import dev.spacepunk.prison.exchange.Commodities.Kind;
import dev.spacepunk.prison.exchange.ExchangeManager.Level;
import dev.spacepunk.prison.exchange.ExchangeManager.Outcome;
import dev.spacepunk.prison.exchange.ExchangeStore.Order;
import dev.spacepunk.prison.exchange.ExchangeStore.Side;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** Commodity Exchange menus: the board (by category), one commodity's book, your orders; plus chat input for orders. */
final class ExchangeMenu implements Listener {
    static final int GRID = 36;

    enum View { BOARD, DETAIL, ORDERS }

    static final class Holder implements InventoryHolder {
        View view = View.BOARD;
        Kind kind = Kind.ORE;
        int page;
        String commodity;
        Inventory inventory;
        final Map<Integer, Consumer<InventoryClickEvent>> actions = new HashMap<>();
        @Override public @NotNull Inventory getInventory() { return inventory; }
    }

    /** A pending "type amount and price" chat answer. */
    record Prompt(String commodity, Side side, long expiresAt) {}

    private final Plugin plugin;
    private final ExchangeManager ex;
    private final Map<UUID, Prompt> prompts = new ConcurrentHashMap<>();

    ExchangeMenu(Plugin plugin, ExchangeManager ex) {
        this.plugin = plugin;
        this.ex = ex;
    }

    private static EconomyService eco() { return Services.get(EconomyService.class); }

    private static String cr(long n) { return Numbers.shortFormat(n) + " Credits"; }

    void open(Player p, View view, Kind kind, String commodity) {
        Holder h = new Holder();
        h.view = view;
        if (kind != null) h.kind = kind;
        h.commodity = commodity;
        show(p, h);
    }

    private void show(Player p, Holder h) {
        String title = switch (h.view) {
            case BOARD -> "<dark_gray>Commodity Exchange · " + h.kind.label;
            case DETAIL -> "<dark_gray>Commodity Exchange · Trade";
            case ORDERS -> "<dark_gray>Commodity Exchange · Your Orders";
        };
        h.inventory = Bukkit.createInventory(h, 54, Text.mm(title));
        render(p, h);
        p.openInventory(h.inventory);
    }

    void refreshAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof Holder h) render(p, h);
        }
    }

    private void render(Player p, Holder h) {
        Inventory inv = h.inventory;
        inv.clear();
        h.actions.clear();
        ItemStack filler = icon(Material.GRAY_STAINED_GLASS_PANE, "ui/panel", " ", List.of());
        ItemMeta fm = filler.getItemMeta();
        fm.setHideTooltip(true);
        filler.setItemMeta(fm);
        for (int i = 0; i < 54; i++) inv.setItem(i, filler);
        switch (h.view) {
            case BOARD -> board(p, h);
            case DETAIL -> {
                Commodity c = ex.commodities().get(h.commodity);
                if (c == null) {
                    h.view = View.BOARD;
                    board(p, h);
                } else detail(p, h, c);
            }
            case ORDERS -> orders(p, h);
        }
        footer(p, h);
    }

    private void footer(Player p, Holder h) {
        if (h.view != View.BOARD) set(h, 45, icon(Material.ARROW, "ui/back", "<gray>Back", List.of()), e -> {
            h.view = View.BOARD;
            show(p, h);
        });
        int open = ex.ordersOf(p.getUniqueId()).size();
        set(h, 48, icon(Material.WRITABLE_BOOK, "ui/info", "<#c8743a>Your orders", List.of(
                "<gray>Open: <white>" + open + "<gray>/" + ex.maxOrders(p.getUniqueId()),
                "<dark_gray>Each prestige adds one more slot.", "", "<#c8743a>Click to view")), e -> {
            h.view = View.ORDERS;
            h.page = 0;
            show(p, h);
        });
        Map<String, Long> stock = ex.stockOf(p.getUniqueId());
        List<String> sl = new ArrayList<>();
        if (stock.isEmpty()) sl.add("<gray>Nothing waiting.");
        else {
            sl.add("<gray>Bought or returned goods that didn't");
            sl.add("<gray>fit in your storage yet:");
            int n = 0;
            for (Map.Entry<String, Long> s : stock.entrySet()) {
                if (n++ >= 8) {
                    sl.add("<dark_gray>...");
                    break;
                }
                Commodity c = ex.commodities().get(s.getKey());
                sl.add("<dark_gray>· <white>" + Numbers.shortFormat(s.getValue()) + "x " + (c == null ? s.getKey() : c.name()));
            }
            sl.add("");
            sl.add("<#c8743a>Click to collect");
        }
        set(h, 49, icon(stock.isEmpty() ? Material.BARREL : Material.CHEST_MINECART, "ui/cargo", "<#c8743a>Collect", sl), e -> {
            long[] r = ex.collect(p);
            if (r[0] == 0 && r[1] == 0) deny(p, "Nothing to collect.");
            else if (r[0] == 0) deny(p, "No room: free up space in your cargo hold, Bay Locker or inventory.");
            else {
                click(p);
                Text.send(p, "<gray>Collected <white>" + Numbers.shortFormat(r[0]) + "</white> units."
                        + (r[1] > 0 ? " <yellow>" + Numbers.shortFormat(r[1]) + " still don't fit." : ""));
            }
            render(p, h);
        });
        double tax = ex.cfg().effectiveTaxPercent();
        set(h, 50, icon(Material.PAPER, "ui/info", "<gray>How the exchange works", List.of(
                "<gray>Players post <white>buy orders</white> and <white>sell offers</white>",
                "<gray>for ore, fish, workshop goods and scrap parts.",
                "<gray>Orders match best price first, then oldest.",
                "<gray>A trade happens at the waiting order's price.",
                "",
                "<gray>Buy orders hold your Credits; sell offers",
                "<gray>hold your goods, until they fill or you cancel.",
                "<gray>Sellers pay <white>" + trim(tax) + "%</white> tax.",
                "<gray>Ore goes to your cargo hold, workshop goods",
                "<gray>to your Bay Locker, fish and parts to your",
                "<gray>inventory.",
                "",
                "<dark_gray>Prestige is blocked while you have open",
                "<dark_gray>orders or uncollected goods.")), null);
        set(h, 53, icon(Material.BARRIER, "ui/close", "<red>Close", List.of()), e -> p.closeInventory());
    }

    // ------------------------------------------------------------------ board

    private void board(Player p, Holder h) {
        Kind[] kinds = Kind.values();
        int[] tabSlots = {1, 3, 5, 7};
        for (int i = 0; i < kinds.length && i < tabSlots.length; i++) {
            Kind k = kinds[i];
            List<Commodity> list = ex.commodities().of(k);
            if (list.isEmpty()) continue;
            ItemStack tab = list.getFirst().icon();
            ItemMeta m = tab.getItemMeta();
            m.displayName(Text.item((k == h.kind ? "<#e0a050>▶ " : "<gray>") + k.label));
            m.lore(Text.lore(List.of("<gray>" + list.size() + " commodities", "<dark_gray>Stored in: " + k.storage)));
            m.setEnchantmentGlintOverride(k == h.kind);
            m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            tab.setItemMeta(m);
            dev.spacepunk.prison.util.Tooltips.custom(tab);
            tab.setAmount(1);
            set(h, tabSlots[i], tab, e -> {
                h.kind = k;
                h.page = 0;
                show(p, h);
            });
        }
        List<Commodity> list = ex.commodities().of(h.kind);
        int pages = Math.max(1, (list.size() + GRID - 1) / GRID);
        h.page = Math.max(0, Math.min(h.page, pages - 1));
        for (int i = 0; i < GRID; i++) {
            int idx = h.page * GRID + i;
            if (idx >= list.size()) break;
            Commodity c = list.get(idx);
            set(h, 9 + i, commodityIcon(p, c, true), e -> {
                h.view = View.DETAIL;
                h.commodity = c.id();
                show(p, h);
            });
        }
        if (h.page > 0) set(h, 46, icon(Material.ARROW, "ui/previous", "<gray>Previous page", List.of()), e -> {
            h.page--;
            render(p, h);
        });
        if (h.page < pages - 1) set(h, 52, icon(Material.ARROW, "ui/next", "<gray>Next page <dark_gray>(" + (h.page + 2) + "/" + pages + ")", List.of()), e -> {
            h.page++;
            render(p, h);
        });
    }

    private ItemStack commodityIcon(Player p, Commodity c, boolean clickHint) {
        ItemStack item = c.icon();
        ItemMeta m = item.getItemMeta();
        m.displayName(Text.item(c.name()));
        List<String> lore = new ArrayList<>();
        long ask = ex.bestAsk(c.id()), bid = ex.bestBid(c.id()), last = ex.lastPrice(c.id());
        List<Level> asks = ex.levels(c.id(), Side.SELL, 1), bids = ex.levels(c.id(), Side.BUY, 1);
        lore.add("<gray>Buy now from: " + (ask > 0 ? "<white>" + cr(ask) + " <dark_gray>(" + Numbers.shortFormat(asks.getFirst().quantity()) + " on offer)" : "<dark_gray>no offers"));
        lore.add("<gray>Sell now for: " + (bid > 0 ? "<white>" + cr(bid) + " <dark_gray>(" + Numbers.shortFormat(bids.getFirst().quantity()) + " wanted)" : "<dark_gray>no buy orders"));
        lore.add("<gray>Last trade: " + (last > 0 ? "<white>" + cr(last) : "<dark_gray>none") + " <dark_gray>· 24h volume " + Numbers.shortFormat(ex.volume24h(c.id())));
        if (c.kind() == Kind.ORE && c.reference() > 0) lore.add("<dark_gray>Station buys at " + Numbers.shortFormat((long) c.reference()) + " base");
        else if (c.reference() > 0) lore.add("<dark_gray>Base value " + trim(c.reference()));
        lore.add("<gray>You have: <white>" + Numbers.shortFormat(ex.commodities().have(p, c)) + " <dark_gray>(" + c.kind().storage + ")");
        if (clickHint) {
            lore.add("");
            lore.add("<#c8743a>Click to trade");
        }
        lore.add("<dark_gray>" + c.id());
        m.lore(Text.lore(lore));
        m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
        item.setItemMeta(m);
        dev.spacepunk.prison.util.Tooltips.custom(item);
        item.setAmount(1);
        return item;
    }

    // ------------------------------------------------------------------ detail

    private void detail(Player p, Holder h, Commodity c) {
        set(h, 4, commodityIcon(p, c, false), null);
        List<Long> amounts = ex.cfg().quickAmounts;
        long have = ex.commodities().have(p, c);
        long balance = eco().balance(p.getUniqueId(), Currency.CREDITS);
        int[] buySlots = {10, 11, 12};
        for (int i = 0; i < 3; i++) {
            long n = amounts.get(i);
            long[] q = ex.quoteBuy(p.getUniqueId(), c.id(), n);
            List<String> lore = new ArrayList<>();
            if (q[1] <= 0) lore.add("<dark_gray>Nobody is selling.");
            else {
                lore.add("<gray>Buys <white>" + Numbers.shortFormat(q[1]) + "</white>" + (q[1] < n ? " <dark_gray>(all on offer)" : ""));
                lore.add("<gray>Cost: " + (balance >= q[0] ? "<white>" : "<red>") + cr(q[0]));
                lore.add("<dark_gray>~" + trim((double) q[0] / q[1]) + " each");
            }
            if (ex.spendLocked(p.getUniqueId())) lore.add("<red>Locked from Grade " + ex.cfg().spendLockGrade + " (prestige wipes Credits)");
            lore.add("");
            lore.add("<#c8743a>Click to buy now");
            set(h, buySlots[i], icon(Material.LIME_DYE, "ui/add", "<green>Buy " + Numbers.shortFormat(n) + " now", lore), e -> {
                report(p, c, ex.instantBuy(p, c, n), "buy");
                render(p, h);
            });
        }
        int[] sellSlots = {14, 15, 16};
        for (int i = 0; i < 3; i++) {
            boolean all = i == 2;
            long n = all ? Math.max(1, have) : amounts.get(i);
            long[] q = ex.quoteSell(p.getUniqueId(), c.id(), Math.min(n, Math.max(have, 0)));
            List<String> lore = new ArrayList<>();
            if (have <= 0) lore.add("<dark_gray>You have none.");
            else if (q[1] <= 0) lore.add("<dark_gray>Nobody has a buy order.");
            else {
                long net = q[0] - ex.cfg().tax(q[0]);
                lore.add("<gray>Sells <white>" + Numbers.shortFormat(q[1]) + "</white>" + (q[1] < Math.min(n, have) ? " <dark_gray>(all that's wanted)" : ""));
                lore.add("<gray>You get: <white>" + cr(net) + " <dark_gray>(after tax)");
            }
            lore.add("");
            lore.add("<#c8743a>Click to sell now");
            set(h, sellSlots[i], icon(Material.RED_DYE, "ui/sell", "<red>Sell " + (all ? "all" : Numbers.shortFormat(n)) + " now", lore), e -> {
                long amount = all ? ex.commodities().have(p, c) : n;
                report(p, c, ex.instantSell(p, c, Math.max(1, amount)), "sell");
                render(p, h);
            });
        }
        long cap = ex.priceCap(c);
        set(h, 19, icon(Material.EMERALD, "ui/confirm", "<green>Place a buy order", List.of(
                "<gray>Name an amount and the most you'll pay",
                "<gray>each. Matching offers fill right away;",
                "<gray>the rest waits until a seller comes.",
                "<gray>Your Credits are held until then.",
                "<dark_gray>Max price " + Numbers.shortFormat(cap) + " each",
                "", "<#c8743a>Click, then type in chat")), e -> prompt(p, c, Side.BUY));
        set(h, 25, icon(Material.REDSTONE, "ui/cancel", "<red>Place a sell offer", List.of(
                "<gray>Name an amount and the least you'll take",
                "<gray>each. Matching buy orders fill right away;",
                "<gray>the rest waits for a buyer. Your goods are",
                "<gray>held until then.",
                "<dark_gray>You have " + Numbers.shortFormat(have),
                "", "<#c8743a>Click, then type in chat")), e -> prompt(p, c, Side.SELL));

        // The book: sell offers (cheapest first) and buy orders (highest first).
        List<String> al = new ArrayList<>();
        for (Level l : ex.levels(c.id(), Side.SELL, 10)) al.add("<white>" + Numbers.shortFormat(l.quantity()) + "x <gray>at <white>" + cr(l.price())
                + " <dark_gray>(" + l.orders() + ")");
        if (al.isEmpty()) al.add("<dark_gray>No sell offers.");
        set(h, 21, icon(Material.ORANGE_STAINED_GLASS_PANE, null, "<#e0a050>Sell offers <gray>(cheapest first)", al), null);
        List<String> bl = new ArrayList<>();
        for (Level l : ex.levels(c.id(), Side.BUY, 10)) bl.add("<white>" + Numbers.shortFormat(l.quantity()) + "x <gray>at <white>" + cr(l.price())
                + " <dark_gray>(" + l.orders() + ")");
        if (bl.isEmpty()) bl.add("<dark_gray>No buy orders.");
        set(h, 23, icon(Material.LIGHT_BLUE_STAINED_GLASS_PANE, null, "<#8fd3ff>Buy orders <gray>(highest first)", bl), null);

        // Your orders on this commodity.
        int slot = 37;
        for (Order o : ex.ordersOf(p.getUniqueId())) {
            if (!o.commodity.equals(c.id())) continue;
            if (slot > 43) break;
            set(h, slot++, orderIcon(c, o), e -> cancelClick(p, h, o, e));
        }
    }

    // ------------------------------------------------------------------ orders

    private void orders(Player p, Holder h) {
        List<Order> list = ex.ordersOf(p.getUniqueId());
        set(h, 4, icon(Material.WRITABLE_BOOK, "ui/info", "<#c8743a>Your orders", List.of(
                "<gray>Open: <white>" + list.size() + "<gray>/" + ex.maxOrders(p.getUniqueId()),
                "<gray>Orders expire after " + ex.cfg().orderDays + " days.",
                "<gray>Shift-right-click an order to cancel it.")), null);
        for (int i = 0; i < Math.min(GRID, list.size()); i++) {
            Order o = list.get(i);
            Commodity c = ex.commodities().get(o.commodity);
            if (c == null) continue;
            set(h, 9 + i, orderIcon(c, o), e -> cancelClick(p, h, o, e));
        }
    }

    private ItemStack orderIcon(Commodity c, Order o) {
        ItemStack item = c.icon();
        ItemMeta m = item.getItemMeta();
        boolean buy = o.side == Side.BUY;
        m.displayName(Text.item((buy ? "<#8fd3ff>BUY " : "<#e0a050>SELL ") + "<white>" + c.name() + " <dark_gray>#" + o.id));
        long days = Math.max(0, ex.cfg().orderDays - (System.currentTimeMillis() - o.createdAt) / 86_400_000L);
        m.lore(Text.lore(List.of(
                "<gray>Price: <white>" + cr(o.price) + " each",
                "<gray>Filled: <white>" + Numbers.shortFormat(o.quantity - o.remaining) + "<gray>/" + Numbers.shortFormat(o.quantity),
                buy ? "<gray>Credits held: <white>" + cr(o.remaining * o.price) : "<gray>Goods held: <white>" + Numbers.shortFormat(o.remaining),
                ex.cfg().orderDays > 0 ? "<dark_gray>Expires in about " + days + " days" : "<dark_gray>Never expires",
                "",
                "<#c8743a>Shift-right-click to cancel")));
        m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        item.setItemMeta(m);
        dev.spacepunk.prison.util.Tooltips.custom(item);
        item.setAmount(1);
        return item;
    }

    private void cancelClick(Player p, Holder h, Order o, InventoryClickEvent e) {
        if (e.getClick() != ClickType.SHIFT_RIGHT) {
            Text.send(p, "<gray>Shift-right-click the order to cancel it.");
            return;
        }
        if (ex.cancel(p, o.id, false) == ExchangeManager.Result.OK) {
            click(p);
            Text.send(p, "<gray>Cancelled order #" + o.id + ". " + (o.side == Side.BUY ? "Held Credits returned." : "Unsold goods returned."));
        } else deny(p, "That order is gone.");
        render(p, h);
    }

    // ------------------------------------------------------------------ chat input

    void prompt(Player p, Commodity c, Side side) {
        if (side == Side.BUY && ex.spendLocked(p.getUniqueId())) {
            deny(p, "From Grade " + ex.cfg().spendLockGrade + " you can't buy on the exchange: prestige wipes Credits.");
            return;
        }
        prompts.put(p.getUniqueId(), new Prompt(c.id(), side, System.currentTimeMillis() + ex.cfg().chatSeconds * 1000L));
        p.closeInventory();
        long ask = ex.bestAsk(c.id()), bid = ex.bestBid(c.id());
        Text.send(p, (side == Side.BUY ? "<green>Buy order</green> for " : "<red>Sell offer</red> for ") + c.name()
                + "<gray>: type <white>amount price</white> in chat, e.g. <white>500 12</white> (12 Credits each). <white>cancel</white> to stop."
                + "\n<dark_gray>Cheapest offer: " + (ask > 0 ? Numbers.shortFormat(ask) : "none") + " · highest buy order: "
                + (bid > 0 ? Numbers.shortFormat(bid) : "none")
                + (side == Side.SELL ? " · you have " + Numbers.shortFormat(ex.commodities().have(p, c)) : ""));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent e) {
        Prompt pr = prompts.get(e.getPlayer().getUniqueId());
        if (pr == null) return;
        if (System.currentTimeMillis() > pr.expiresAt()) {
            prompts.remove(e.getPlayer().getUniqueId(), pr);
            return;
        }
        e.setCancelled(true);
        String msg = PlainTextComponentSerializer.plainText().serialize(e.message()).trim();
        Bukkit.getScheduler().runTask(plugin, () -> typed(e.getPlayer(), pr, msg));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) { prompts.remove(e.getPlayer().getUniqueId()); }

    private void typed(Player p, Prompt pr, String msg) {
        if (!p.isOnline() || !prompts.remove(p.getUniqueId(), pr)) return;
        Commodity c = ex.commodities().get(pr.commodity());
        if (c == null || msg.equalsIgnoreCase("cancel")) {
            Text.send(p, "<gray>Cancelled.");
            return;
        }
        String[] parts = msg.replace(",", "").split("\\s+");
        long qty, price;
        try {
            if (parts.length < 2) throw new NumberFormatException();
            qty = parts[0].equalsIgnoreCase("all") && pr.side() == Side.SELL ? ex.commodities().have(p, c) : Numbers.parse(parts[0]);
            price = Numbers.parse(parts[1]);
        } catch (NumberFormatException ex2) {
            Text.send(p, "<red>Type two numbers: amount and price each, e.g. <white>500 12</white>. Click the button again to retry.");
            return;
        }
        Outcome o = pr.side() == Side.BUY ? ex.placeBuy(p, c, qty, price) : ex.placeSell(p, c, qty, price);
        report(p, c, o, pr.side() == Side.BUY ? "buy" : "sell");
        if (o.result() == ExchangeManager.Result.OK) open(p, View.DETAIL, c.kind(), c.id());
    }

    // ------------------------------------------------------------------ feedback

    /** Tells the player how an order went. what = "buy" or "sell". */
    void report(Player p, Commodity c, Outcome o, String what) {
        boolean buy = what.equals("buy");
        switch (o.result()) {
            case OK -> {
                click(p);
                StringBuilder sb = new StringBuilder();
                if (o.filled() > 0) {
                    sb.append(buy ? "<green>Bought " : "<green>Sold ").append(Numbers.shortFormat(o.filled())).append("x</green> ").append(c.name())
                            .append(buy ? " <gray>for <white>" : " <gray>for <white>").append(cr(o.credits()))
                            .append(buy ? "" : " <dark_gray>(after tax)").append("<gray>.");
                    if (buy) sb.append(" <dark_gray>(").append(c.kind().storage).append(")");
                }
                if (o.rested() > 0) {
                    if (!sb.isEmpty()) sb.append(" ");
                    sb.append("<gray>Order <white>#").append(o.orderId()).append("</white> is waiting for <white>")
                            .append(Numbers.shortFormat(o.rested())).append("</white> more")
                            .append(buy ? " (Credits held)." : " (goods held).");
                }
                if (sb.isEmpty()) sb.append("<gray>Nothing traded.");
                Text.send(p, sb.toString());
                long waiting = ex.stockOf(p.getUniqueId()).getOrDefault(c.id(), 0L);
                if (waiting > 0) Text.send(p, "<yellow>" + Numbers.shortFormat(waiting) + " didn't fit in your " + c.kind().storage.toLowerCase(Locale.ROOT)
                        + ". <gray>Make room, then <white>/exchange collect</white>.");
            }
            case DISABLED -> deny(p, "The exchange is closed.");
            case NOT_LOADED -> deny(p, "Your profile is still loading.");
            case UNKNOWN -> deny(p, "Unknown commodity.");
            case BAD_QUANTITY -> deny(p, "Amount must be between 1 and " + Numbers.shortFormat(ex.cfg().maxQuantity) + ".");
            case BAD_PRICE -> deny(p, "Price must be between 1 and " + Numbers.shortFormat(ex.priceCap(c)) + " Credits each.");
            case TOO_POOR -> deny(p, "You can't afford that.");
            case NOT_ENOUGH -> deny(p, "You don't have that many in your " + c.kind().storage.toLowerCase(Locale.ROOT) + ".");
            case TOO_MANY_ORDERS -> deny(p, "You have " + ex.maxOrders(p.getUniqueId()) + " open orders, your limit. Cancel one or wait for fills.");
            case SPEND_LOCKED -> deny(p, "From Grade " + ex.cfg().spendLockGrade + " you can't buy on the exchange: prestige wipes Credits.");
            case NO_OFFERS -> deny(p, buy ? "Nobody is selling that right now. Place a buy order instead." : "Nobody wants that right now. Place a sell offer instead.");
            case NOT_FOUND -> deny(p, "No such order.");
        }
    }

    private static String trim(double d) {
        if (Math.abs(d - Math.rint(d)) < 1e-9) return String.valueOf((long) Math.rint(d));
        return String.format(Locale.ROOT, "%.2f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private static void click(Player p) { p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.7f, 1.4f); }

    private static void deny(Player p, String msg) {
        p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.6f, 1f);
        Text.send(p, "<red>" + msg);
    }

    private void set(Holder h, int slot, ItemStack item, Consumer<InventoryClickEvent> action) {
        h.inventory.setItem(slot, item);
        if (action != null) h.actions.put(slot, action);
    }

    private ItemStack icon(Material mat, String model, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Text.item(name));
        if (lore != null && !lore.isEmpty()) meta.lore(Text.lore(lore));
        if (model != null && ex.cfg().useItemModels) meta.setItemModel(new NamespacedKey("spacepunk", model));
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
