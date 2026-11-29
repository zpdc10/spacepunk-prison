package dev.spacepunk.prison.skills;

import dev.spacepunk.prison.util.Numbers;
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

/** /skills (player) and /skillsadmin. */
final class SkillsCommands {
    private static final String ADMIN = "spacepunk.admin";

    private SkillsCommands() {}

    private static List<String> filter(Collection<String> options, String prefix) {
        String p = prefix.toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(p)).toList();
    }

    static BasicCommand player(SkillsModule module) {
        return new BasicCommand() {
            @Override
            public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (!(src.getSender() instanceof Player p)) {
                    Text.send(src.getSender(), "<gray>Players only.");
                    return;
                }
                String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
                if (sub.equals("rank")) module.menu().open(p, SkillsMenu.View.RANK, null);
                else if (module.manager().cfg().skill(sub) != null) module.menu().open(p, SkillsMenu.View.SKILL, sub);
                else module.menu().open(p, SkillsMenu.View.MAIN, null);
            }

            @Override
            public @NotNull Collection<String> suggest(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (args.length > 1) return List.of();
                List<String> opts = new ArrayList<>(module.manager().cfg().skills.keySet());
                opts.add("rank");
                return filter(opts, args.length == 0 ? "" : args[0]);
            }
        };
    }

    static BasicCommand admin(SkillsModule module) {
        return new BasicCommand() {
            @Override
            public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
                CommandSender s = src.getSender();
                if (!s.hasPermission(ADMIN)) {
                    Text.send(s, "<red>No permission.");
                    return;
                }
                String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
                SkillsManager m = module.manager();
                switch (sub) {
                    case "reload" -> {
                        String err = module.reload();
                        Text.send(s, err == null ? "<gray>skills.yml reloaded." : "<red>" + err);
                    }
                    case "give", "set" -> {
                        // /skillsadmin give <player> <skill> <xp>  ·  /skillsadmin set <player> <skill> <level>
                        if (args.length < 4) {
                            Text.send(s, "<red>/skillsadmin " + sub + " <player> <skill> <" + (sub.equals("give") ? "xp" : "level") + ">");
                            return;
                        }
                        Player target = Bukkit.getPlayerExact(args[1]);
                        SkillsConfig.Skill skill = m.cfg().skill(args[2]);
                        if (target == null) { Text.send(s, "<red>Player not online."); return; }
                        if (skill == null || !skill.owned()) {
                            Text.send(s, "<red>Unknown skill, or one owned by another module (use /miningadmin, /fishadmin, /combatadmin).");
                            return;
                        }
                        long n;
                        try {
                            n = Numbers.parse(args[3]);
                        } catch (RuntimeException e) {
                            Text.send(s, "<red>Not a number: " + args[3]);
                            return;
                        }
                        if (sub.equals("give")) m.xp(target, skill.id(), n, "admin");
                        else m.setLevel(target, skill.id(), (int) n);
                        Text.send(s, "<gray>" + target.getName() + " is now " + skill.name() + " level <white>" + m.level(target.getUniqueId(), skill.id()));
                    }
                    case "info" -> {
                        Player target = args.length >= 2 ? Bukkit.getPlayerExact(args[1]) : s instanceof Player p ? p : null;
                        if (target == null) { Text.send(s, "<red>/skillsadmin info <player>"); return; }
                        StringBuilder b = new StringBuilder("<gray>" + target.getName() + " · Station Rank <white>" + m.stationRank(target.getUniqueId()));
                        for (SkillsConfig.Skill sk : m.cfg().skills.values()) {
                            b.append("\n<gray> ").append(sk.colored()).append(" <white>").append(m.level(target.getUniqueId(), sk.id()));
                        }
                        Text.send(s, b.toString());
                    }
                    default -> Text.send(s, "<gray>/skillsadmin reload · give <player> <skill> <xp> · set <player> <skill> <level> · info [player]");
                }
            }

            @Override
            public @NotNull Collection<String> suggest(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (args.length <= 1) return filter(List.of("reload", "give", "set", "info"), args.length == 0 ? "" : args[0]);
                if (args.length == 2) return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), args[1]);
                if (args.length == 3) return filter(module.manager().cfg().skills.values().stream()
                        .filter(SkillsConfig.Skill::owned).map(SkillsConfig.Skill::id).toList(), args[2]);
                return List.of();
            }
        };
    }
}
