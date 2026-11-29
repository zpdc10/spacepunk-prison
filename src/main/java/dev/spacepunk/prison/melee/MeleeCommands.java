package dev.spacepunk.prison.melee;

import dev.spacepunk.prison.melee.MeleeItems.State;
import dev.spacepunk.prison.util.Text;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** /armory opens the bench. /melee explains melee; /melee admin give|mark|reveal|reload for staff. */
final class MeleeCommands {
    private static final String ADMIN = "spacepunk.admin";
    private final MeleeModule module;

    MeleeCommands(MeleeModule module) { this.module = module; }

    BasicCommand armory() {
        return new BasicCommand() {
            @Override
            public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (src.getSender() instanceof Player p) module.menu().open(p);
                else Text.send(src.getSender(), "<red>Players only.");
            }
        };
    }

    BasicCommand melee() {
        return new BasicCommand() {
            @Override
            public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
                CommandSender s = src.getSender();
                if (args.length == 0 || !args[0].equalsIgnoreCase("admin") || !s.hasPermission(ADMIN)) {
                    Text.send(s, "<gray>Melee weapons fight in the <white>Undercroft rings</white> and on <white>Derelict Hull</white> "
                            + "monsters. A <white>full swing</white> triggers the weapon's trait, <white>right-click</white> fires its "
                            + "ability. Craft, upgrade (Mk I-V) and retune at the <white>/armory</white>; hull weapons come from the "
                            + "Quartermaster.");
                    return;
                }
                MeleeManager m = module.manager();
                if (args.length >= 2 && args[1].equalsIgnoreCase("reload")) {
                    module.reload();
                    Text.send(s, "<gray>melee.yml reloaded: " + m.cfg().weapons.size() + " weapons.");
                    return;
                }
                if (args.length < 3) { usage(s); return; }
                Player target = Bukkit.getPlayerExact(args[2]);
                if (target == null) { Text.send(s, "<red>Player not online."); return; }
                switch (args[1].toLowerCase(Locale.ROOT)) {
                    case "give" -> {
                        String id = args.length > 3 ? args[3].toLowerCase(Locale.ROOT) : "";
                        ItemStack it = m.items().create(id);
                        if (it == null) { Text.send(s, "<red>Weapons: " + String.join(", ", m.cfg().weapons.keySet())); return; }
                        if (args.length > 4) {
                            int mark = Math.max(1, Math.min(m.cfg().maxMark, parse(args[4], 1)));
                            m.items().write(it, m.items().state(it).withMark(mark));
                        }
                        ArmoryMenu.give(target, it);
                        Text.send(s, "<gray>Gave " + target.getName() + " a " + m.weaponName(id) + "<gray>.");
                    }
                    case "mark", "reveal" -> {
                        ItemStack it = target.getInventory().getItemInMainHand();
                        State st = m.items().state(it);
                        if (st == null) { Text.send(s, "<red>" + target.getName() + " isn't holding a melee weapon."); return; }
                        State next = args[1].equalsIgnoreCase("reveal") ? st.withHits(m.cfg().revealHits, true)
                                : st.withMark(Math.max(1, Math.min(m.cfg().maxMark, args.length > 3 ? parse(args[3], 1) : 1)));
                        m.items().write(it, next);
                        target.getInventory().setItemInMainHand(it);
                        Text.send(s, "<gray>Updated " + target.getName() + "'s " + m.weaponName(st.id()) + "<gray>.");
                    }
                    default -> usage(s);
                }
            }

            @Override
            public @NotNull Collection<String> suggest(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (!src.getSender().hasPermission(ADMIN)) return List.of();
                return switch (args.length) {
                    case 0, 1 -> List.of("admin");
                    case 2 -> List.of("give", "mark", "reveal", "reload");
                    case 3 -> Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
                    case 4 -> args[1].equalsIgnoreCase("give") ? List.copyOf(module.manager().cfg().weapons.keySet())
                            : args[1].equalsIgnoreCase("mark") ? List.of("1", "2", "3", "4", "5") : List.of();
                    case 5 -> args[1].equalsIgnoreCase("give") ? List.of("1", "2", "3", "4", "5") : List.of();
                    default -> List.of();
                };
            }
        };
    }

    private static void usage(CommandSender s) {
        Text.send(s, """
                <gray>/melee admin give <player> <weapon> [mark]
                /melee admin mark <player> <mark>   (held weapon)
                /melee admin reveal <player>        (held weapon's quirk)
                /melee admin reload""");
    }

    private static int parse(String s, int def) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; }
    }
}
