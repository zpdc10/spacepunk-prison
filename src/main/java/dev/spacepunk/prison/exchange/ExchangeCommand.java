package dev.spacepunk.prison.exchange;

import dev.spacepunk.prison.exchange.Commodities.Commodity;
import dev.spacepunk.prison.exchange.Commodities.Kind;
import dev.spacepunk.prison.exchange.ExchangeManager.Level;
import dev.spacepunk.prison.exchange.ExchangeStore.Side;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * /exchange [ore|fish|goods|parts]                 the board
 * /exchange <commodity>                            one commodity's book
 * /exchange buy <commodity> <amount> <price>       buy order
 * /exchange sell <commodity> <amount|all> <price>  sell offer
 * /exchange instabuy <commodity> <amount>          buy now at the best offers
 * /exchange instasell <commodity> <amount|all>     sell now into the best buy orders
 * /exchange hand                                   the book for the fish or part you're holding
 * /exchange orders | cancel <id> | collect | price <commodity>
 * /exchange admin reload | cancel <id>
 */
final class ExchangeCommand implements BasicCommand {
    private static final String ADMIN = "spacepunk.admin";
    private final ExchangeModule module;

    ExchangeCommand(ExchangeModule module) { this.module = module; }

    @Override
    public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
        CommandSender sender = src.getSender();
        ExchangeManager ex = module.manager();
        ExchangeMenu menu = module.menu();
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("admin")) {
            admin(sender, args);
            return;
        }
        if (!(sender instanceof Player p)) {
            Text.send(sender, "<gray>/exchange admin <reload|cancel <id>>");
            return;
        }
        module.ensureCommodities();
        switch (sub) {
            case "" -> menu.open(p, ExchangeMenu.View.BOARD, Kind.ORE, null);
            case "ore", "ores" -> menu.open(p, ExchangeMenu.View.BOARD, Kind.ORE, null);
            case "fish" -> menu.open(p, ExchangeMenu.View.BOARD, Kind.FISH, null);
            case "goods", "good", "workshop" -> menu.open(p, ExchangeMenu.View.BOARD, Kind.GOOD, null);
            case "parts", "part", "scrap" -> menu.open(p, ExchangeMenu.View.BOARD, Kind.PART, null);
            case "orders", "mine" -> menu.open(p, ExchangeMenu.View.ORDERS, null, null);
            case "collect", "claim" -> {
                long[] r = ex.collect(p);
                if (r[0] == 0 && r[1] == 0) Text.send(p, "<gray>Nothing to collect.");
                else Text.send(p, "<gray>Collected <white>" + Numbers.shortFormat(r[0]) + "</white> units."
                        + (r[1] > 0 ? " <yellow>" + Numbers.shortFormat(r[1]) + " still don't fit." : ""));
            }
            case "cancel" -> {
                if (args.length < 2) {
                    Text.send(p, "<gray>/exchange cancel <order id> <dark_gray>(see /exchange orders)");
                    return;
                }
                try {
                    long id = Long.parseLong(args[1].replace("#", ""));
                    Text.send(p, ex.cancel(p, id, false) == ExchangeManager.Result.OK ? "<gray>Cancelled order #" + id + "." : "<red>No such order.");
                } catch (NumberFormatException e) {
                    Text.send(p, "<red>Bad order id.");
                }
            }
            case "hand" -> {
                Commodity c = ex.commodities().ofItem(p.getInventory().getItemInMainHand());
                if (c == null) Text.send(p, "<red>Hold a fish or a scrap part. <gray>Ore and workshop goods trade from your cargo hold and Bay Locker: <white>/exchange");
                else menu.open(p, ExchangeMenu.View.DETAIL, c.kind(), c.id());
            }
            case "price", "info" -> {
                Commodity c = args.length < 2 ? null : ex.commodities().get(args[1]);
                if (c == null) {
                    Text.send(p, "<gray>/exchange price <commodity>");
                    return;
                }
                StringBuilder sb = new StringBuilder(c.name() + " <dark_gray>(" + c.id() + ")");
                sb.append("\n<#e0a050>Sell offers:");
                List<Level> asks = ex.levels(c.id(), Side.SELL, 5);
                if (asks.isEmpty()) sb.append(" <dark_gray>none");
                for (Level l : asks) sb.append("\n <white>").append(Numbers.shortFormat(l.quantity())).append("x <gray>at ").append(Numbers.shortFormat(l.price()));
                sb.append("\n<#8fd3ff>Buy orders:");
                List<Level> bids = ex.levels(c.id(), Side.BUY, 5);
                if (bids.isEmpty()) sb.append(" <dark_gray>none");
                for (Level l : bids) sb.append("\n <white>").append(Numbers.shortFormat(l.quantity())).append("x <gray>at ").append(Numbers.shortFormat(l.price()));
                Text.send(p, sb.toString());
            }
            case "buy", "sell" -> {
                if (args.length < 4) {
                    Text.send(p, "<gray>/exchange " + sub + " <commodity> <amount" + (sub.equals("sell") ? "|all" : "") + "> <price each>");
                    return;
                }
                Commodity c = ex.commodities().get(args[1]);
                if (c == null) {
                    Text.send(p, "<red>Unknown commodity. <gray>Tab-complete it, e.g. <white>ore:copper_ore");
                    return;
                }
                long qty, price;
                try {
                    qty = sub.equals("sell") && args[2].equalsIgnoreCase("all") ? ex.commodities().have(p, c) : Numbers.parse(args[2]);
                    price = Numbers.parse(args[3]);
                } catch (NumberFormatException e) {
                    Text.send(p, "<red>Bad number.");
                    return;
                }
                menu.report(p, c, sub.equals("buy") ? ex.placeBuy(p, c, qty, price) : ex.placeSell(p, c, qty, price), sub);
            }
            case "instabuy", "instasell" -> {
                boolean buy = sub.equals("instabuy");
                if (args.length < 3) {
                    Text.send(p, "<gray>/exchange " + sub + " <commodity> <amount" + (buy ? "" : "|all") + ">");
                    return;
                }
                Commodity c = ex.commodities().get(args[1]);
                if (c == null) {
                    Text.send(p, "<red>Unknown commodity.");
                    return;
                }
                long qty;
                try {
                    qty = !buy && args[2].equalsIgnoreCase("all") ? Math.max(1, ex.commodities().have(p, c)) : Numbers.parse(args[2]);
                } catch (NumberFormatException e) {
                    Text.send(p, "<red>Bad number.");
                    return;
                }
                menu.report(p, c, buy ? ex.instantBuy(p, c, qty) : ex.instantSell(p, c, qty), buy ? "buy" : "sell");
            }
            default -> {
                Commodity c = ex.commodities().get(sub);
                if (c != null) menu.open(p, ExchangeMenu.View.DETAIL, c.kind(), c.id());
                else help(p);
            }
        }
        menu.refreshAll();
    }

    private void admin(CommandSender sender, String[] args) {
        if (!sender.hasPermission(ADMIN)) {
            Text.send(sender, "<red>No permission.");
            return;
        }
        String sub = args.length < 2 ? "" : args[1].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "reload" -> {
                module.reload();
                Text.send(sender, "<gray>exchange.yml reloaded (" + module.manager().commodities().all().size() + " commodities).");
            }
            case "cancel" -> {
                if (args.length < 3) {
                    Text.send(sender, "<gray>/exchange admin cancel <id>");
                    return;
                }
                try {
                    long id = Long.parseLong(args[2].replace("#", ""));
                    Text.send(sender, module.manager().cancel(null, id, true) == ExchangeManager.Result.OK
                            ? "<gray>Cancelled #" + id + " (Credits or goods returned to the owner)." : "<red>No such order.");
                } catch (NumberFormatException e) {
                    Text.send(sender, "<red>Bad id.");
                }
            }
            default -> Text.send(sender, "<gray>/exchange admin reload\n/exchange admin cancel <id> <dark_gray>· tax collected so far: "
                    + Numbers.shortFormat(module.manager().state().taxCollected));
        }
        module.menu().refreshAll();
    }

    private void help(Player p) {
        Text.send(p, """
                <#c8743a>Commodity Exchange</#c8743a>
                <white>/exchange</white> <gray>the board (ore, fish, goods, parts)
                <white>/exchange buy <commodity> <amount> <price></white> <gray>buy order
                <white>/exchange sell <commodity> <amount|all> <price></white> <gray>sell offer
                <white>/exchange instabuy|instasell <commodity> <amount></white> <gray>trade now
                <white>/exchange orders</white> <gray>· <white>cancel <id></white> <gray>· <white>collect</white> <gray>· <white>hand</white>""");
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack src, String @NotNull [] args) {
        module.ensureCommodities();
        if (args.length <= 1) {
            List<String> out = new ArrayList<>(List.of("ore", "fish", "goods", "parts", "buy", "sell", "instabuy", "instasell", "orders",
                    "cancel", "collect", "price", "hand"));
            if (src.getSender().hasPermission(ADMIN)) out.add("admin");
            String typed = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
            return out.stream().filter(s -> s.startsWith(typed)).toList();
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("admin")) return args.length == 2 && src.getSender().hasPermission(ADMIN) ? List.of("reload", "cancel") : List.of();
        if (args.length == 2 && List.of("buy", "sell", "instabuy", "instasell", "price", "info").contains(sub)) {
            String typed = args[1].toLowerCase(Locale.ROOT);
            return module.manager().commodities().all().keySet().stream().filter(id -> id.startsWith(typed) || id.contains(":" + typed)).limit(80).toList();
        }
        if (args.length == 2 && sub.equals("cancel") && src.getSender() instanceof Player p) {
            return module.manager().ordersOf(p.getUniqueId()).stream().map(o -> String.valueOf(o.id)).toList();
        }
        if (args.length == 3 && List.of("buy", "sell", "instabuy", "instasell").contains(sub)) {
            return sub.endsWith("sell") ? List.of("all", "64", "1000") : List.of("1", "64", "1000");
        }
        return List.of();
    }
}
