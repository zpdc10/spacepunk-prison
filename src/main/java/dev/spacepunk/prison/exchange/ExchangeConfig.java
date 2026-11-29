package dev.spacepunk.prison.exchange;

import dev.spacepunk.prison.api.Boosts;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** exchange.yml */
final class ExchangeConfig {
    boolean enabled;
    double taxPercent;
    double maxMultiple;
    long maxPrice;
    long maxQuantity;
    int ordersBase, ordersPerPrestige, ordersMax;
    int orderDays;
    int spendLockGrade;
    int chatSeconds;
    List<Long> quickAmounts = new ArrayList<>();
    int keepTrades;

    List<String> ores = new ArrayList<>();
    boolean fish;
    List<String> fishExcludeRarities = new ArrayList<>();
    boolean goods;
    List<Integer> goodQualities = new ArrayList<>();
    boolean parts;
    List<String> partStates = new ArrayList<>();
    boolean useItemModels;

    static ExchangeConfig load(YamlConfiguration y) {
        ExchangeConfig c = new ExchangeConfig();
        c.enabled = y.getBoolean("enabled", true);
        c.taxPercent = Math.max(0, y.getDouble("tax-percent", 2.0));
        c.maxMultiple = Math.max(0, y.getDouble("price-limits.max-multiple-of-value", 25));
        c.maxPrice = Math.max(1, y.getLong("price-limits.max-price", 1_000_000_000_000L));
        c.maxQuantity = Math.max(1, y.getLong("max-quantity", 10_000_000));
        c.ordersBase = Math.max(1, y.getInt("orders.base", 6));
        c.ordersPerPrestige = Math.max(0, y.getInt("orders.per-prestige", 1));
        c.ordersMax = Math.max(c.ordersBase, y.getInt("orders.max", 21));
        c.orderDays = Math.max(0, y.getInt("orders.expire-days", 7));
        c.spendLockGrade = Math.max(0, y.getInt("prestige-lock.spend-lock-grade", 21));
        c.chatSeconds = Math.max(5, y.getInt("chat-input-seconds", 30));
        for (Object o : y.getList("quick-amounts", List.of(1, 64, 1000))) {
            try {
                c.quickAmounts.add(Math.max(1, Long.parseLong(String.valueOf(o))));
            } catch (NumberFormatException ignored) { }
        }
        while (c.quickAmounts.size() < 3) c.quickAmounts.add(c.quickAmounts.isEmpty() ? 1L : c.quickAmounts.getLast() * 10);
        c.keepTrades = Math.max(100, y.getInt("keep-trades", 3000));
        for (String s : y.getStringList("commodities.ores")) {
            String id = s.toLowerCase(Locale.ROOT).trim();
            c.ores.add(id.contains(":") ? id : "minecraft:" + id);
        }
        c.fish = y.getBoolean("commodities.fish.enabled", true);
        for (String s : y.getStringList("commodities.fish.exclude-rarities")) c.fishExcludeRarities.add(s.toLowerCase(Locale.ROOT));
        c.goods = y.getBoolean("commodities.goods.enabled", true);
        c.goodQualities.addAll(y.getIntegerList("commodities.goods.qualities"));
        if (c.goodQualities.isEmpty()) c.goodQualities.add(0);
        c.parts = y.getBoolean("commodities.parts.enabled", true);
        for (String s : y.getStringList("commodities.parts.states")) c.partStates.add(s.toUpperCase(Locale.ROOT));
        if (c.partStates.isEmpty()) c.partStates.addAll(List.of("FRIED", "WORKING", "PRISTINE"));
        c.useItemModels = y.getBoolean("use-item-models", true);
        return c;
    }

    /** Tax on a sale's gross, after server boosts (the Overseer can halve it). */
    long tax(long gross) {
        double pct = taxPercent * Boosts.multiplier(Boosts.EXCHANGE_TAX);
        return (long) Math.floor(gross * pct / 100.0);
    }

    double effectiveTaxPercent() { return taxPercent * Boosts.multiplier(Boosts.EXCHANGE_TAX); }

    int maxOrders(int prestige) { return Math.min(ordersMax, ordersBase + ordersPerPrestige * Math.max(0, prestige)); }

    /** Highest allowed unit price for a commodity with this reference value (0 = unknown). */
    long priceCap(double reference) {
        if (reference <= 0 || maxMultiple <= 0) return maxPrice;
        return Math.max(1, Math.min(maxPrice, (long) Math.ceil(reference * maxMultiple)));
    }
}
