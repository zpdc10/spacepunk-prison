package dev.spacepunk.prison.prestige;

import dev.spacepunk.prison.prestige.PrestigeConfig.PerkDef;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/** /perks [branch], /milestones, /blacksites and /perkadmin. */
final class PrestigeCommands {
    private static final String ADMIN = "spacepunk.admin";
    private final PrestigeModule module;

    PrestigeCommands(PrestigeModule module) { this.module = module; }

    private PerkManager perks() { return module.perks(); }

    BasicCommand perks() {
        return new BasicCommand() {
            @Override public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (!(src.getSender() instanceof Player p)) { Text.send(src.getSender(), "<red>Players only."); return; }
                if (args.length > 0 && perks().cfg().branches.containsKey(args[0].toLowerCase(Locale.ROOT))) {
                    module.menu().openBranch(p, args[0].toLowerCase(Locale.ROOT));
                } else {
                    module.menu().openMain(p);
                }
            }

            @Override public @NotNull Collection<String> suggest(@NotNull CommandSourceStack src, String @NotNull [] args) {
                String prefix = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
                return args.length > 1 ? List.of() : perks().cfg().branches.keySet().stream().filter(s -> s.startsWith(prefix)).toList();
            }
        };
    }

    BasicCommand milestones() {
        return (src, args) -> {
            if (src.getSender() instanceof Player p) module.menu().openMilestones(p);
            else Text.send(src.getSender(), "<red>Players only.");
        };
    }

    BasicCommand blackSites() {
        return (src, args) -> {
            if (src.getSender() instanceof Player p) module.menu().openBlackSites(p);
            else Text.send(src.getSender(), "<red>Players only.");
        };
    }

    BasicCommand admin() {
        return new BasicCommand() {
            @Override public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
                CommandSender s = src.getSender();
                String sub = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);
                switch (sub) {
                    case "reload" -> {
                        module.reload();
                        Text.send(s, "<green>prestige.yml reloaded: " + perks().cfg().perks.size() + " perks, "
                                + perks().cfg().milestones.size() + " milestones.");
                    }
                    case "costs" -> {
                        StringBuilder sb = new StringBuilder("<gray>Shards to max every perk:");
                        long all = 0;
                        for (String b : perks().cfg().branches.keySet()) {
                            long t = perks().cfg().perksOf(b).stream().mapToLong(PerkDef::totalCost).sum();
                            all += t;
                            sb.append("\n  <white>").append(b).append("<gray>: ").append(Numbers.shortFormat(t));
                        }
                        sb.append("\n  <white>total<gray>: ").append(Numbers.shortFormat(all));
                        Text.send(s, sb.toString());
                    }
                    case "info" -> {
                        Player t = target(s, args);
                        if (t == null) return;
                        PerkData d = perks().data(t.getUniqueId());
                        if (d == null) { Text.send(s, "<red>Not loaded."); return; }
                        StringBuilder sb = new StringBuilder("<white>" + t.getName() + "<gray>: spent " + d.spent + " Shards, milestones "
                                + d.milestones + ", perks:");
                        for (Map.Entry<String, Integer> e : d.perks.entrySet()) sb.append(" ").append(e.getKey()).append("=").append(e.getValue());
                        Text.send(s, sb.toString());
                    }
                    case "set" -> {
                        // /perkadmin set <player> <perk> <level>: free, does not change "spent".
                        if (args.length < 4) { Text.send(s, "<red>/perkadmin set <player> <perk> <level>"); return; }
                        Player t = target(s, args);
                        if (t == null) return;
                        PerkDef def = perks().cfg().perks.get(args[2].toLowerCase(Locale.ROOT));
                        PerkData d = perks().data(t.getUniqueId());
                        if (def == null || d == null) { Text.send(s, "<red>Unknown perk or player not loaded."); return; }
                        int lvl;
                        try {
                            lvl = Math.clamp(Integer.parseInt(args[3]), 0, def.maxLevel());
                        } catch (NumberFormatException e) {
                            Text.send(s, "<red>Level must be a number.");
                            return;
                        }
                        if (lvl == 0) d.perks.remove(def.id());
                        else d.perks.put(def.id(), lvl);
                        perks().recompute(t.getUniqueId());
                        perks().save(t.getUniqueId());
                        Text.send(s, "<green>" + t.getName() + ": " + def.name() + " set to " + lvl + ".");
                    }
                    case "reset" -> {
                        // Clears perks and the respec cooldown, refunding everything spent.
                        Player t = target(s, args);
                        if (t == null) return;
                        PerkData d = perks().data(t.getUniqueId());
                        if (d == null) { Text.send(s, "<red>Not loaded."); return; }
                        d.lastRespec = 0;
                        double refund = perks().cfg().respecRefund;
                        long spent = d.spent;
                        long back = perks().respec(t);
                        if (back >= 0 && refund < 1.0) {
                            long rest = spent - back;
                            if (rest > 0) dev.spacepunk.prison.api.Services.get(dev.spacepunk.prison.api.EconomyService.class)
                                    .give(t.getUniqueId(), dev.spacepunk.prison.api.Currency.SHARDS, rest, "prestige:admin-reset");
                        }
                        d.lastRespec = 0;
                        Text.send(s, "<green>Reset " + t.getName() + "'s perks and refunded " + spent + " Shards.");
                    }
                    case "claim" -> {
                        Player t = target(s, args);
                        if (t == null) return;
                        perks().claimMilestones(t);
                        Text.send(s, "<green>Checked milestones for " + t.getName() + ".");
                    }
                    default -> Text.send(s, "<gray>/perkadmin reload | costs | info <player> | set <player> <perk> <level>"
                            + " | reset <player> | claim <player>");
                }
            }

            @Override public @NotNull Collection<String> suggest(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (args.length <= 1) {
                    String prefix = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
                    return Stream.of("reload", "costs", "info", "set", "reset", "claim").filter(x -> x.startsWith(prefix)).toList();
                }
                if (args.length == 2) return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
                if (args.length == 3 && args[0].equalsIgnoreCase("set")) return List.copyOf(perks().cfg().perks.keySet());
                return List.of();
            }

            @Override public String permission() { return ADMIN; }
        };
    }

    private static Player target(CommandSender s, String[] args) {
        if (args.length < 2) { Text.send(s, "<red>Name a player."); return null; }
        Player t = Bukkit.getPlayerExact(args[1]);
        if (t == null) Text.send(s, "<red>Player not online.");
        return t;
    }
}
