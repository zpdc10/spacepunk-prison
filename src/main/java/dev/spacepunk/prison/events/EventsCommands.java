package dev.spacepunk.prison.events;

import dev.spacepunk.prison.events.EventsConfig.Candidate;
import dev.spacepunk.prison.events.EventsConfig.EventType;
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

/** /events (Station Broadcasts + fund + admin) and /overseer (election). */
final class EventsCommands {
    private static final String ADMIN = "spacepunk.admin";

    private EventsCommands() {}

    /**
     * /events                       menu
     * /events fund <amount>         put Tokens in the Station Fund
     * /events admin start <id> [minutes] | stop | next <minutes> | fund <amount> | elect <candidate> | endterm | reload
     */
    static BasicCommand events(EventsModule module) {
        return new BasicCommand() {
            @Override
            public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
                CommandSender sender = src.getSender();
                EventsManager ev = module.manager();
                String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
                if (sub.equals("admin")) {
                    admin(module, sender, args);
                    return;
                }
                if (!(sender instanceof Player p)) {
                    Text.send(sender, "<gray>/events admin <start|stop|next|fund|elect|endterm|reload>");
                    return;
                }
                switch (sub) {
                    case "fund", "donate" -> {
                        if (args.length < 2) {
                            Text.send(p, "<gray>/events fund <Tokens>");
                            return;
                        }
                        long amount;
                        try {
                            amount = Numbers.parse(args[1]);
                        } catch (NumberFormatException e) {
                            Text.send(p, "<red>Bad amount.");
                            return;
                        }
                        switch (ev.fund(p, amount)) {
                            case OK -> Text.send(p, "<gray>You put <white>" + Numbers.shortFormat(amount) + " Tokens</white> in the Station Fund. <dark_gray>("
                                    + Numbers.shortFormat(ev.state().fund) + "/" + Numbers.shortFormat(ev.cfg().fundGoal) + ")");
                            case TOO_POOR -> Text.send(p, "<red>You don't have that many Tokens.");
                            case BAD_AMOUNT -> Text.send(p, "<red>Bad amount.");
                            case DISABLED -> Text.send(p, "<red>The Station Fund is closed.");
                        }
                        module.menu().refreshAll();
                    }
                    default -> module.menu().open(p, EventsMenu.View.EVENTS);
                }
            }

            @Override
            public @NotNull Collection<String> suggest(@NotNull CommandSourceStack src, String @NotNull [] args) {
                boolean admin = src.getSender().hasPermission(ADMIN);
                if (args.length <= 1) return admin ? List.of("fund", "admin") : List.of("fund");
                String sub = args[0].toLowerCase(Locale.ROOT);
                if (sub.equals("fund") && args.length == 2) {
                    return module.manager().cfg().fundAmounts.stream().map(String::valueOf).toList();
                }
                if (!sub.equals("admin") || !admin) return List.of();
                if (args.length == 2) return List.of("start", "stop", "next", "fund", "elect", "endterm", "reload");
                String a = args[1].toLowerCase(Locale.ROOT);
                if (args.length == 3 && a.equals("start")) return new ArrayList<>(module.manager().cfg().types.keySet());
                if (args.length == 3 && a.equals("elect")) return new ArrayList<>(module.manager().cfg().candidates.keySet());
                return List.of();
            }
        };
    }

    private static void admin(EventsModule module, CommandSender sender, String[] args) {
        if (!sender.hasPermission(ADMIN)) {
            Text.send(sender, "<red>No permission.");
            return;
        }
        EventsManager ev = module.manager();
        String sub = args.length < 2 ? "" : args[1].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "start" -> {
                if (args.length < 3) {
                    Text.send(sender, "<gray>/events admin start <" + String.join("|", ev.cfg().types.keySet()) + "> [minutes]");
                    return;
                }
                EventType t = ev.cfg().types.get(args[2].toLowerCase(Locale.ROOT));
                if (t == null) {
                    Text.send(sender, "<red>Unknown broadcast. <gray>" + String.join(", ", ev.cfg().types.keySet()));
                    return;
                }
                int minutes = -1;
                if (args.length >= 4) {
                    try {
                        minutes = Integer.parseInt(args[3]);
                    } catch (NumberFormatException e) {
                        Text.send(sender, "<red>Bad minutes.");
                        return;
                    }
                }
                ev.startEvent(t, minutes, "admin");
                Text.send(sender, "<gray>Started " + t.name() + "<gray>.");
            }
            case "stop" -> {
                if (ev.activeType() == null) {
                    Text.send(sender, "<gray>No broadcast is running.");
                    return;
                }
                ev.endEvent(true);
                Text.send(sender, "<gray>Stopped.");
            }
            case "next" -> {
                if (args.length < 3) {
                    Text.send(sender, "<gray>/events admin next <minutes from now>");
                    return;
                }
                try {
                    int m = Integer.parseInt(args[2]);
                    ev.state().nextAt = System.currentTimeMillis() + m * 60_000L;
                    ev.state().warned = false;
                    if (ev.state().nextType == null) ev.state().nextType = ev.pickType(null);
                    Text.send(sender, "<gray>Next broadcast in " + m + " minutes.");
                } catch (NumberFormatException e) {
                    Text.send(sender, "<red>Bad minutes.");
                }
            }
            case "fund" -> {
                if (args.length < 3) {
                    Text.send(sender, "<gray>/events admin fund <Tokens to add or remove>");
                    return;
                }
                try {
                    long n = Long.parseLong(args[2]);
                    ev.state().fund = Math.max(0, ev.state().fund + n);
                    Text.send(sender, "<gray>Station Fund is now " + Numbers.shortFormat(ev.state().fund) + "/" + Numbers.shortFormat(ev.cfg().fundGoal)
                            + ". <dark_gray>(It triggers on the next player contribution.)");
                } catch (NumberFormatException e) {
                    Text.send(sender, "<red>Bad number.");
                }
            }
            case "elect" -> {
                if (args.length < 3) {
                    Text.send(sender, "<gray>/events admin elect <candidate> <dark_gray>(sets the Overseer now, keeps the election running)");
                    return;
                }
                Candidate c = ev.cfg().candidates.get(args[2].toLowerCase(Locale.ROOT));
                if (c == null) {
                    Text.send(sender, "<red>Unknown candidate. <gray>" + String.join(", ", ev.cfg().candidates.keySet()));
                    return;
                }
                ev.state().overseer = c.id();
                ev.applyBoosts();
                Text.send(sender, "<gray>Overseer set to " + c.name() + "<gray>.");
            }
            case "endterm" -> {
                ev.concludeElection(System.currentTimeMillis());
                Text.send(sender, "<gray>Election ended early.");
            }
            case "reload" -> {
                module.reload();
                Text.send(sender, "<gray>events.yml reloaded.");
            }
            default -> Text.send(sender, """
                    <gray>/events admin start <id> [minutes]
                    /events admin stop
                    /events admin next <minutes>
                    /events admin fund <+/- Tokens>
                    /events admin elect <candidate>
                    /events admin endterm
                    /events admin reload""");
        }
        module.store().markDirty();
        module.menu().refreshAll();
    }

    /** /overseer [vote <candidate>] */
    static BasicCommand overseer(EventsModule module) {
        return new BasicCommand() {
            @Override
            public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (!(src.getSender() instanceof Player p)) {
                    Text.send(src.getSender(), "<gray>Players only. Admins: /events admin elect|endterm");
                    return;
                }
                EventsManager ev = module.manager();
                if (!ev.cfg().overseerEnabled) {
                    Text.send(p, "<red>Overseer elections are off.");
                    return;
                }
                if (args.length >= 2 && args[0].equalsIgnoreCase("vote")) {
                    String id = args[1].toLowerCase(Locale.ROOT);
                    Candidate c = ev.cfg().candidates.get(id);
                    switch (ev.vote(p, id)) {
                        case OK, CHANGED -> Text.send(p, "<gray>You voted for " + c.name() + "<gray>.");
                        case SAME -> Text.send(p, "<gray>You already voted for " + c.name() + "<gray>.");
                        case LOW_GRADE -> Text.send(p, "<red>Reach Grade " + ev.cfg().voteMinGrade + " to vote.");
                        default -> Text.send(p, "<red>That candidate isn't on the ballot.");
                    }
                    module.menu().refreshAll();
                    return;
                }
                module.menu().open(p, EventsMenu.View.OVERSEER);
            }

            @Override
            public @NotNull Collection<String> suggest(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (args.length <= 1) return List.of("vote");
                if (args.length == 2 && args[0].equalsIgnoreCase("vote")) return new ArrayList<>(module.manager().state().ballot);
                return List.of();
            }
        };
    }
}
