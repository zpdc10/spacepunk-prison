package dev.spacepunk.prison.exchange;

import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.ProfileService;
import dev.spacepunk.prison.api.ProgressionService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.exchange.Commodities.Commodity;
import dev.spacepunk.prison.exchange.ExchangeStore.Order;
import dev.spacepunk.prison.exchange.ExchangeStore.Side;
import dev.spacepunk.prison.exchange.ExchangeStore.State;
import dev.spacepunk.prison.exchange.ExchangeStore.Trade;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Commodity Exchange order book: limit buy/sell orders per commodity, matched best price first, then oldest
 * first. A fill trades at the resting order's price. Buy orders hold their Credits, sell orders hold their goods.
 * Bought units land in the buyer's exchange stock and are delivered to their storage when there's room.
 *
 * Credits moved here use the reasons exchange:escrow / exchange:refund / exchange:sale, never income:, so they don't
 * count as server income for prestige.
 */
final class ExchangeManager {
    private static final long DAY = 86_400_000L;

    enum Result { OK, DISABLED, NOT_LOADED, UNKNOWN, BAD_QUANTITY, BAD_PRICE, TOO_POOR, NOT_ENOUGH, TOO_MANY_ORDERS, SPEND_LOCKED, NO_OFFERS, NOT_FOUND }

    /** filled = units traded now; credits = Credits spent (buy) or earned after tax (sell); rested = units left as an order. */
    record Outcome(Result result, long filled, long credits, long rested, long orderId) {
        static Outcome of(Result r) { return new Outcome(r, 0, 0, 0, 0); }
    }

    /** One price level of the book. */
    record Level(long price, long quantity, int orders) {}

    private final ExchangeStore store;
    private final Commodities commodities;
    private ExchangeConfig cfg;

    ExchangeManager(ExchangeStore store, Commodities commodities, ExchangeConfig cfg) {
        this.store = store;
        this.commodities = commodities;
        this.cfg = cfg;
    }

    ExchangeConfig cfg() { return cfg; }

    void config(ExchangeConfig c) { this.cfg = c; }

    Commodities commodities() { return commodities; }

    State state() { return store.state(); }

    private static EconomyService eco() { return Services.get(EconomyService.class); }

    // ------------------------------------------------------------------ book

    List<Order> book(String commodity, Side side) {
        List<Order> out = new ArrayList<>();
        for (Order o : state().orders) if (o.commodity.equals(commodity) && o.side == side && o.remaining > 0) out.add(o);
        Comparator<Order> byPrice = Comparator.comparingLong(o -> o.price);
        out.sort((side == Side.SELL ? byPrice : byPrice.reversed()).thenComparingLong(o -> o.id));
        return out;
    }

    /** Aggregated price levels, best first. */
    List<Level> levels(String commodity, Side side, int max) {
        Map<Long, long[]> agg = new LinkedHashMap<>();
        for (Order o : book(commodity, side)) {
            long[] a = agg.computeIfAbsent(o.price, k -> new long[2]);
            a[0] += o.remaining;
            a[1]++;
        }
        List<Level> out = new ArrayList<>();
        for (Map.Entry<Long, long[]> e : agg.entrySet()) {
            if (out.size() >= max) break;
            out.add(new Level(e.getKey(), e.getValue()[0], (int) e.getValue()[1]));
        }
        return out;
    }

    /** Lowest sell offer (what you'd pay), or 0. */
    long bestAsk(String commodity) {
        List<Level> l = levels(commodity, Side.SELL, 1);
        return l.isEmpty() ? 0 : l.getFirst().price();
    }

    /** Highest buy order (what you'd get), or 0. */
    long bestBid(String commodity) {
        List<Level> l = levels(commodity, Side.BUY, 1);
        return l.isEmpty() ? 0 : l.getFirst().price();
    }

    List<Order> ordersOf(UUID player) {
        List<Order> out = new ArrayList<>();
        String id = player.toString();
        for (Order o : state().orders) if (o.owner.equals(id)) out.add(o);
        out.sort(Comparator.comparingLong(o -> o.id));
        return out;
    }

    Order order(long id) {
        for (Order o : state().orders) if (o.id == id) return o;
        return null;
    }

    int maxOrders(UUID player) {
        int prestige = Services.find(ProgressionService.class).map(ps -> ps.prestige(player)).orElse(0);
        // Order Book perks (Commerce skill) add slots.
        int extra = (int) Math.floor(Math.max(0, dev.spacepunk.prison.api.Perks.value(player, dev.spacepunk.prison.api.Perks.EXCHANGE_ORDERS)));
        return cfg.maxOrders(prestige) + extra;
    }

    Map<String, Long> stockOf(UUID player) {
        Map<String, Long> m = state().stock.get(player.toString());
        return m == null ? Map.of() : m;
    }

    long stockUnits(UUID player) { return stockOf(player).values().stream().mapToLong(Long::longValue).sum(); }

    /** Last traded price and 24h volume (units). */
    long lastPrice(String commodity) {
        List<Trade> t = state().trades;
        for (int i = t.size() - 1; i >= 0; i--) if (t.get(i).commodity.equals(commodity)) return t.get(i).price;
        return 0;
    }

    long volume24h(String commodity) {
        long since = System.currentTimeMillis() - DAY;
        long v = 0;
        for (Trade t : state().trades) if (t.at >= since && t.commodity.equals(commodity)) v += t.quantity;
        return v;
    }

    /** Credits to buy n right now from the book (excluding your own offers), and how many are on offer. */
    long[] quoteBuy(UUID buyer, String commodity, long n) {
        long cost = 0, got = 0;
        for (Order o : book(commodity, Side.SELL)) {
            if (got >= n) break;
            if (o.owner.equals(buyer.toString())) continue;
            long k = Math.min(n - got, o.remaining);
            cost += k * o.price;
            got += k;
        }
        return new long[]{cost, got};
    }

    /** Credits (before tax) for selling n right now into buy orders (excluding your own), and how many they take. */
    long[] quoteSell(UUID seller, String commodity, long n) {
        long value = 0, got = 0;
        for (Order o : book(commodity, Side.BUY)) {
            if (got >= n) break;
            if (o.owner.equals(seller.toString())) continue;
            long k = Math.min(n - got, o.remaining);
            value += k * o.price;
            got += k;
        }
        return new long[]{value, got};
    }

    // ------------------------------------------------------------------ checks

    private Result checkCommon(Player p, Commodity c, long qty) {
        if (!cfg.enabled) return Result.DISABLED;
        if (c == null) return Result.UNKNOWN;
        if (Services.find(ProfileService.class).flatMap(ps -> ps.get(p.getUniqueId())).isEmpty()) return Result.NOT_LOADED;
        if (qty <= 0 || qty > cfg.maxQuantity) return Result.BAD_QUANTITY;
        return Result.OK;
    }

    boolean spendLocked(UUID player) {
        if (cfg.spendLockGrade <= 0) return false;
        return Services.find(ProgressionService.class).map(ps -> ps.grade(player) >= cfg.spendLockGrade).orElse(false);
    }

    long priceCap(Commodity c) { return cfg.priceCap(c.reference()); }

    // ------------------------------------------------------------------ orders

    /** Limit buy: fills against sell offers at or under price, the rest rests as a buy order. */
    Outcome placeBuy(Player p, Commodity c, long qty, long price) {
        Result r = checkCommon(p, c, qty);
        if (r != Result.OK) return Outcome.of(r);
        if (spendLocked(p.getUniqueId())) return Outcome.of(Result.SPEND_LOCKED);
        if (price < 1 || price > priceCap(c)) return Outcome.of(Result.BAD_PRICE);
        long total;
        try {
            total = Math.multiplyExact(qty, price);
        } catch (ArithmeticException e) {
            return Outcome.of(Result.BAD_QUANTITY);
        }
        // Will anything rest? Only then count against the order limit.
        long fillable = 0;
        for (Order o : book(c.id(), Side.SELL)) {
            if (o.price > price || fillable >= qty) break;
            if (!o.owner.equals(p.getUniqueId().toString())) fillable += Math.min(qty - fillable, o.remaining);
        }
        if (fillable < qty && ordersOf(p.getUniqueId()).size() >= maxOrders(p.getUniqueId())) return Outcome.of(Result.TOO_MANY_ORDERS);
        if (!eco().take(p.getUniqueId(), Currency.CREDITS, total, "exchange:escrow")) return Outcome.of(Result.TOO_POOR);
        long[] res = fillBuy(p, c, qty, price);
        long filled = res[0], spent = res[1];
        long refund = filled * price - spent;
        if (refund > 0) eco().give(p.getUniqueId(), Currency.CREDITS, refund, "exchange:refund");
        long rest = qty - filled;
        long orderId = 0;
        if (rest > 0) orderId = rest(p, c, Side.BUY, rest, price);
        deliver(p, c);
        store.markDirty();
        return new Outcome(Result.OK, filled, spent, rest, orderId);
    }

    /** Limit sell: takes the goods now, fills against buy orders at or over price, the rest rests as a sell offer. */
    Outcome placeSell(Player p, Commodity c, long qty, long price) {
        Result r = checkCommon(p, c, qty);
        if (r != Result.OK) return Outcome.of(r);
        if (price < 1 || price > priceCap(c)) return Outcome.of(Result.BAD_PRICE);
        long fillable = 0;
        for (Order o : book(c.id(), Side.BUY)) {
            if (o.price < price || fillable >= qty) break;
            if (!o.owner.equals(p.getUniqueId().toString())) fillable += Math.min(qty - fillable, o.remaining);
        }
        if (fillable < qty && ordersOf(p.getUniqueId()).size() >= maxOrders(p.getUniqueId())) return Outcome.of(Result.TOO_MANY_ORDERS);
        if (!commodities.take(p, c, qty)) return Outcome.of(Result.NOT_ENOUGH);
        long[] res = fillSell(p, c, qty, price);
        long filled = res[0], earned = res[1];
        long rest = qty - filled;
        long orderId = 0;
        if (rest > 0) orderId = rest(p, c, Side.SELL, rest, price);
        store.markDirty();
        return new Outcome(Result.OK, filled, earned, rest, orderId);
    }

    /** Buys up to qty right now at the best offers. Nothing rests. */
    Outcome instantBuy(Player p, Commodity c, long qty) {
        Result r = checkCommon(p, c, qty);
        if (r != Result.OK) return Outcome.of(r);
        if (spendLocked(p.getUniqueId())) return Outcome.of(Result.SPEND_LOCKED);
        long[] q = quoteBuy(p.getUniqueId(), c.id(), qty);
        if (q[1] <= 0) return Outcome.of(Result.NO_OFFERS);
        if (!eco().take(p.getUniqueId(), Currency.CREDITS, q[0], "exchange:escrow")) return Outcome.of(Result.TOO_POOR);
        long[] res = fillBuy(p, c, q[1], Long.MAX_VALUE);
        long over = q[0] - res[1];
        if (over > 0) eco().give(p.getUniqueId(), Currency.CREDITS, over, "exchange:refund");
        deliver(p, c);
        store.markDirty();
        return new Outcome(Result.OK, res[0], res[1], 0, 0);
    }

    /** Sells up to qty right now into the best buy orders. */
    Outcome instantSell(Player p, Commodity c, long qty) {
        Result r = checkCommon(p, c, qty);
        if (r != Result.OK) return Outcome.of(r);
        long have = commodities.have(p, c);
        if (have <= 0) return Outcome.of(Result.NOT_ENOUGH);
        long n = Math.min(qty, have);
        long[] q = quoteSell(p.getUniqueId(), c.id(), n);
        if (q[1] <= 0) return Outcome.of(Result.NO_OFFERS);
        if (!commodities.take(p, c, q[1])) return Outcome.of(Result.NOT_ENOUGH);
        long[] res = fillSell(p, c, q[1], 1);
        long unsold = q[1] - res[0];
        if (unsold > 0) addStock(p.getUniqueId(), c.id(), unsold);
        deliver(p, c);
        store.markDirty();
        return new Outcome(Result.OK, res[0], res[1], 0, 0);
    }

    /** Matches an incoming buy against sell offers. Returns {units filled, Credits paid at the offers' prices}. */
    private long[] fillBuy(Player buyer, Commodity c, long qty, long limit) {
        long filled = 0, spent = 0;
        String me = buyer.getUniqueId().toString();
        for (Order o : book(c.id(), Side.SELL)) {
            if (filled >= qty || o.price > limit) break;
            if (o.owner.equals(me)) continue;
            long k = Math.min(qty - filled, o.remaining);
            o.remaining -= k;
            filled += k;
            spent += k * o.price;
            addStock(buyer.getUniqueId(), c.id(), k);
            long net = paySeller(UUID.fromString(o.owner), k * o.price);
            notifyOwner(o, c, k, net);
            record(c.id(), k, o.price);
        }
        state().orders.removeIf(o -> o.remaining <= 0);
        return new long[]{filled, spent};
    }

    /** Matches an incoming sell against buy orders. Returns {units filled, Credits earned after tax}. */
    private long[] fillSell(Player seller, Commodity c, long qty, long limit) {
        long filled = 0, earned = 0;
        String me = seller.getUniqueId().toString();
        for (Order o : book(c.id(), Side.BUY)) {
            if (filled >= qty || o.price < limit) break;
            if (o.owner.equals(me)) continue;
            long k = Math.min(qty - filled, o.remaining);
            o.remaining -= k;
            filled += k;
            earned += paySeller(seller.getUniqueId(), k * o.price);
            UUID buyer = UUID.fromString(o.owner);
            addStock(buyer, c.id(), k);
            Player online = Bukkit.getPlayer(buyer);
            if (online != null) deliver(online, c);
            notifyOwner(o, c, k, k * o.price);
            record(c.id(), k, o.price);
        }
        state().orders.removeIf(o -> o.remaining <= 0);
        return new long[]{filled, earned};
    }

    private long rest(Player p, Commodity c, Side side, long qty, long price) {
        Order o = new Order();
        o.id = state().nextId++;
        o.owner = p.getUniqueId().toString();
        o.ownerName = p.getName();
        o.commodity = c.id();
        o.side = side;
        o.price = price;
        o.quantity = qty;
        o.remaining = qty;
        o.createdAt = System.currentTimeMillis();
        state().orders.add(o);
        return o.id;
    }

    /** Pays a sale (gross minus tax) to the seller, now or on their next join. Returns the net. */
    private long paySeller(UUID seller, long gross) {
        long tax = cfg.tax(gross);
        // Commerce skill: an online seller pays less tax (per level and Tax Lawyer perks) and earns Commerce XP from it.
        Player online = Bukkit.getPlayer(seller);
        if (online != null && tax > 0) {
            tax = Math.max(0, Math.round(tax * dev.spacepunk.prison.api.Perks.multiplier(seller, dev.spacepunk.prison.api.Perks.EXCHANGE_TAX)));
            dev.spacepunk.prison.api.Skills.activity(online, dev.spacepunk.prison.api.Skills.COMMERCE, "fee", tax);
            dev.spacepunk.prison.api.Skills.activity(online, dev.spacepunk.prison.api.Skills.COMMERCE, "sale", 1);
        }
        long net = gross - tax;
        state().taxCollected += tax;
        pay(seller, net, "exchange:sale");
        return net;
    }

    private void pay(UUID who, long amount, String reason) {
        if (amount <= 0) return;
        Player online = Bukkit.getPlayer(who);
        if (online != null && Services.find(ProfileService.class).flatMap(ps -> ps.get(who)).isPresent()) {
            eco().give(who, Currency.CREDITS, amount, reason);
        } else {
            state().pending.merge(who.toString(), amount, Long::sum);
        }
    }

    /** Tells a resting order's owner about a fill (now, or on their next join). */
    private void notifyOwner(Order o, Commodity c, long k, long credits) {
        String msg = o.side == Side.SELL
                ? "<gray>Exchange: sold <white>" + Numbers.shortFormat(k) + "x</white> " + c.name() + " <gray>at " + Numbers.shortFormat(o.price)
                + " each, <green>+" + Numbers.shortFormat(credits) + " Credits</green> <dark_gray>(after tax)"
                : "<gray>Exchange: bought <white>" + Numbers.shortFormat(k) + "x</white> " + c.name() + " <gray>at " + Numbers.shortFormat(o.price)
                + " each. <dark_gray>(" + c.kind().storage + ", or /exchange collect)";
        if (o.remaining <= 0) msg += " <dark_gray>Order #" + o.id + " is complete.";
        UUID owner = UUID.fromString(o.owner);
        Player online = Bukkit.getPlayer(owner);
        if (online != null) {
            Text.send(online, msg);
            online.playSound(online.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 0.6f, 1.4f);
        } else {
            List<String> list = state().notices.computeIfAbsent(o.owner, k2 -> new ArrayList<>());
            if (list.size() < 20) list.add(msg);
        }
    }

    private void record(String commodity, long qty, long price) {
        Trade t = new Trade();
        t.at = System.currentTimeMillis();
        t.commodity = commodity;
        t.quantity = qty;
        t.price = price;
        List<Trade> trades = state().trades;
        trades.add(t);
        while (trades.size() > cfg.keepTrades) trades.removeFirst();
    }

    void addStock(UUID who, String commodity, long n) {
        if (n <= 0) return;
        state().stock.computeIfAbsent(who.toString(), k -> new LinkedHashMap<>()).merge(commodity, n, Long::sum);
    }

    /** Moves waiting stock of one commodity into the player's storage. Returns units moved. */
    long deliver(Player p, Commodity c) {
        Map<String, Long> mine = state().stock.get(p.getUniqueId().toString());
        if (mine == null) return 0;
        long waiting = mine.getOrDefault(c.id(), 0L);
        if (waiting <= 0) return 0;
        long moved = commodities.give(p, c, waiting);
        if (moved >= waiting) mine.remove(c.id());
        else mine.put(c.id(), waiting - moved);
        if (mine.isEmpty()) state().stock.remove(p.getUniqueId().toString());
        if (moved > 0) store.markDirty();
        return moved;
    }

    /** Moves all waiting stock into storage. Returns {units moved, units still waiting}. */
    long[] collect(Player p) {
        long moved = 0;
        Map<String, Long> mine = state().stock.get(p.getUniqueId().toString());
        if (mine == null) return new long[]{0, 0};
        for (String id : new ArrayList<>(mine.keySet())) {
            Commodity c = commodities.get(id);
            if (c != null) moved += deliver(p, c);
        }
        return new long[]{moved, stockUnits(p.getUniqueId())};
    }

    /** Cancels an order: Credits back for a buy, goods to the owner's stock for a sell. */
    Result cancel(Player by, long id, boolean admin) {
        Order o = order(id);
        if (o == null) return Result.NOT_FOUND;
        if (!admin && (by == null || !o.owner.equals(by.getUniqueId().toString()))) return Result.NOT_FOUND;
        close(o, null);
        return Result.OK;
    }

    private void close(Order o, String why) {
        state().orders.remove(o);
        UUID owner = UUID.fromString(o.owner);
        Commodity c = commodities.get(o.commodity);
        String name = c == null ? o.commodity : c.name();
        if (o.side == Side.BUY) pay(owner, o.remaining * o.price, "exchange:refund");
        else addStock(owner, o.commodity, o.remaining);
        Player online = Bukkit.getPlayer(owner);
        if (online != null && c != null && o.side == Side.SELL) deliver(online, c);
        if (why != null) {
            String msg = "<gray>Exchange: order #" + o.id + " (" + name + "<gray>) " + why + " "
                    + (o.side == Side.BUY ? "Held Credits were returned." : "Unsold goods were returned.");
            if (online != null) Text.send(online, msg);
            else state().notices.computeIfAbsent(o.owner, k -> new ArrayList<>()).add(msg);
        }
        store.markDirty();
    }

    /** Every minute: expires old orders and trims the trade log. */
    void tick() {
        long now = System.currentTimeMillis();
        if (cfg.orderDays > 0) {
            long cutoff = now - cfg.orderDays * DAY;
            for (Order o : new ArrayList<>(state().orders)) if (o.createdAt < cutoff) close(o, "expired after " + cfg.orderDays + " days.");
        }
        Iterator<Trade> it = state().trades.iterator();
        long keepSince = now - 7 * DAY;
        while (it.hasNext()) if (it.next().at < keepSince) it.remove(); else break;
    }

    /** On profile load: Credits owed, notices, and stock that now fits. */
    void onLoad(Player p) {
        String id = p.getUniqueId().toString();
        Long owed = state().pending.remove(id);
        if (owed != null && owed > 0) {
            eco().give(p.getUniqueId(), Currency.CREDITS, owed, "exchange:sale");
            Text.send(p, "<gray>Exchange: <green>+" + Numbers.shortFormat(owed) + " Credits</green> from orders that filled while you were away.");
        }
        List<String> notes = state().notices.remove(id);
        if (notes != null) for (String n : notes) Text.send(p, n);
        if (!stockOf(p.getUniqueId()).isEmpty()) {
            long[] r = collect(p);
            if (r[1] > 0) Text.send(p, "<gray>Exchange: <white>" + Numbers.shortFormat(r[1]) + "</white> units are waiting for room. <white>/exchange collect");
        }
        store.markDirty();
    }

    /** What still holds this player's value on the exchange (for the prestige lock). */
    String heldSummary(UUID player) {
        int orders = ordersOf(player).size();
        long stock = stockUnits(player);
        if (orders == 0 && stock == 0) return null;
        List<String> parts = new ArrayList<>();
        if (orders > 0) parts.add(orders + " open order" + (orders == 1 ? "" : "s"));
        if (stock > 0) parts.add(Numbers.shortFormat(stock) + " uncollected units");
        return String.join(" and ", parts);
    }
}
