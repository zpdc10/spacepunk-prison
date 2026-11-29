package dev.spacepunk.prison.mining;

import dev.spacepunk.prison.api.MineService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.util.Text;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** /mining (player) and /miningadmin. */
final class MiningCommands {
    private static final String ADMIN = "spacepunk.admin";

    private MiningCommands() {}

    private static List<String> filter(Collection<String> options, String prefix) {
        String p = prefix.toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(p)).toList();
    }

    static BasicCommand player(MiningModule module) {
        return new BasicCommand() {
            @Override
            public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (!(src.getSender() instanceof Player p)) {
                    Text.send(src.getSender(), "<gray>Players only.");
                    return;
                }
                String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
                switch (sub) {
                    case "collections", "collection", "ores" -> module.menu().open(p, MiningMenu.View.COLLECTIONS, 0);
                    case "events", "event" -> module.menu().open(p, MiningMenu.View.EVENTS, 0);
                    case "help" -> Text.send(p, "<gray>/mining <dark_gray>level + perks · <gray>/mining collections · <gray>/mining events");
                    default -> module.menu().open(p, MiningMenu.View.MAIN, 0);
                }
            }

            @Override
            public @NotNull Collection<String> suggest(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (args.length <= 1) return filter(List.of("collections", "events", "help"), args.length == 0 ? "" : args[0]);
                return List.of();
            }
        };
    }

    static BasicCommand admin(MiningModule module) {
        return new BasicCommand() {
            @Override
            public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
                CommandSender s = src.getSender();
                if (!s.hasPermission(ADMIN)) {
                    Text.send(s, "<red>No permission.");
                    return;
                }
                String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
                MiningManager m = module.manager();
                switch (sub) {
                    case "reload" -> {
                        String err = module.reload();
                        Text.send(s, err == null ? "<gray>mining.yml reloaded." : "<red>" + err);
                    }
                    case "event" -> {
                        // /miningadmin event <type|random> [mine]
                        String type = args.length >= 2 && !args[1].equalsIgnoreCase("random") ? args[1].toLowerCase(Locale.ROOT) : null;
                        MineService.MineInfo mine = args.length >= 3 ? mine(args[2]) : (s instanceof Player p ? m.events().roomOf(p) : null);
                        if (mine == null) {
                            Text.send(s, "<red>Stand in a mine or name one: /miningadmin event [type|random] [mine id]");
                            return;
                        }
                        String err = m.events().startEvent(mine, type);
                        Text.send(s, err == null ? "<gray>Started an event in " + mine.displayName() + "." : "<red>" + err);
                    }
                    case "stop" -> {
                        MineService.MineInfo mine = args.length >= 2 ? mine(args[1]) : (s instanceof Player p ? m.events().roomOf(p) : null);
                        MineEvent e = mine == null ? null : m.events().activeIn(mine.id());
                        if (e == null) {
                            Text.send(s, "<red>No event running there.");
                            return;
                        }
                        m.events().end(e, "<gray>Event stopped by staff.", false);
                        Text.send(s, "<gray>Stopped.");
                    }
                    case "setlevel", "addxp" -> {
                        if (args.length < 3) {
                            Text.send(s, "<red>/miningadmin " + sub + " [player] [amount]");
                            return;
                        }
                        Player t = Bukkit.getPlayerExact(args[1]);
                        if (t == null || m.data(t.getUniqueId()) == null) {
                            Text.send(s, "<red>Player not online (or still loading).");
                            return;
                        }
                        long n;
                        try {
                            n = Long.parseLong(args[2]);
                        } catch (NumberFormatException e) {
                            Text.send(s, "<red>Not a number.");
                            return;
                        }
                        if (sub.equals("setlevel")) m.setLevel(t, (int) n);
                        else m.addXp(t, n);
                        m.save(t.getUniqueId());
                        Text.send(s, "<gray>" + t.getName() + " is now Mining level " + m.level(t.getUniqueId()) + ".");
                    }
                    default -> Text.send(s, """
                            <gray>/miningadmin event [ore_surge|gas_leak|cave_in|patrol_drone|random] [mine]
                            <gray>/miningadmin stop [mine]
                            <gray>/miningadmin setlevel|addxp [player] [amount]
                            <gray>/miningadmin reload""");
                }
            }

            @Override
            public @NotNull Collection<String> suggest(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (!src.getSender().hasPermission(ADMIN)) return List.of();
                if (args.length <= 1) return filter(List.of("event", "stop", "setlevel", "addxp", "reload"), args.length == 0 ? "" : args[0]);
                String sub = args[0].toLowerCase(Locale.ROOT);
                if (sub.equals("event") && args.length == 2) {
                    List<String> o = new ArrayList<>(module.manager().cfg().events.keySet());
                    o.add("random");
                    return filter(o, args[1]);
                }
                if ((sub.equals("event") && args.length == 3) || (sub.equals("stop") && args.length == 2)) {
                    List<String> ids = new ArrayList<>();
                    Services.find(MineService.class).ifPresent(ms -> ms.mines().forEach(x -> ids.add(x.id())));
                    return filter(ids, args[args.length - 1]);
                }
                if ((sub.equals("setlevel") || sub.equals("addxp")) && args.length == 2) {
                    return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[1]);
                }
                return List.of();
            }
        };
    }

    private static MineService.MineInfo mine(String id) {
        MineService ms = Services.find(MineService.class).orElse(null);
        if (ms == null) return null;
        for (MineService.MineInfo m : ms.mines()) if (m.id().equalsIgnoreCase(id)) return m;
        return null;
    }
}
