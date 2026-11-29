package dev.spacepunk.prison.combat;

import dev.spacepunk.prison.combat.CombatConfig.BossDef;
import dev.spacepunk.prison.combat.CombatConfig.MobDef;
import dev.spacepunk.prison.combat.CombatConfig.ZoneDef;
import dev.spacepunk.prison.util.Text;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** /combat, /bounty, /raid and /combatadmin. */
final class CombatCommands {
    private static final String ADMIN = "spacepunk.admin";
    private final CombatModule module;

    CombatCommands(CombatModule module) { this.module = module; }

    private static List<String> filter(Collection<String> options, String prefix) {
        String p = prefix.toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(p)).toList();
    }

    private static List<String> online() { return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(); }

    BasicCommand combat() {
        return new BasicCommand() {
            @Override
            public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (!(src.getSender() instanceof Player p)) {
                    Text.send(src.getSender(), "<gray>Players only. Admins: /combatadmin");
                    return;
                }
                String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
                switch (sub) {
                    case "" -> {
                        if (module.world().isHulls(p.getWorld())) module.menus().map(p, null);
                        else module.toDock(p);
                    }
                    case "dock", "go" -> module.toDock(p);
                    case "map", "zones" -> module.menus().map(p, null);
                    case "stats", "record" -> module.menus().stats(p);
                    case "qm", "quartermaster", "shop" -> {
                        if (!module.world().isHulls(p.getWorld())) Text.send(p, "<gray>The Quartermaster is at the Salvage Dock: <white>/combat dock");
                        else module.menus().quartermaster(p);
                    }
                    case "zone" -> {
                        ZoneDef z = args.length > 1 ? module.cfg().zones.get(args[1].toLowerCase(Locale.ROOT)) : null;
                        if (z == null) Text.send(p, "<gray>Zones: " + String.join(", ", module.cfg().zones.keySet()));
                        else module.toZone(p, z);
                    }
                    default -> Text.send(p, "<gray>/combat [dock|map|stats|qm|zone <id>]");
                }
            }

            @Override
            public @NotNull Collection<String> suggest(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (args.length <= 1) return filter(List.of("dock", "map", "stats", "qm", "zone"), args.length == 0 ? "" : args[0]);
                if (args.length == 2 && args[0].equalsIgnoreCase("zone")) return filter(module.cfg().zones.keySet(), args[1]);
                return List.of();
            }
        };
    }

    BasicCommand bounty() {
        return new BasicCommand() {
            @Override
            public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (!(src.getSender() instanceof Player p)) return;
                String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
                CombatData d = module.manager().data(p.getUniqueId());
                switch (sub) {
                    case "" -> {
                        if (module.world().isHulls(p.getWorld())) module.menus().bounty(p);
                        else status(p, d);
                    }
                    case "status" -> status(p, d);
                    case "cancel" -> module.bounties().cancel(p);
                    case "summon" -> {
                        if (!module.bounties().trySummon(p)) Text.send(p, "<gray>Nothing to flush out yet.");
                    }
                    case "start" -> {
                        if (args.length < 3) {
                            Text.send(p, "<gray>/bounty start <family> <tier>");
                            return;
                        }
                        int tier;
                        try {
                            tier = Integer.parseInt(args[2]);
                        } catch (NumberFormatException e) {
                            Text.send(p, "<red>Tier is a number (1-" + module.cfg().bountyTiers.size() + ").");
                            return;
                        }
                        if (!module.world().isHulls(p.getWorld())) {
                            Text.send(p, "<gray>Take bounties at the Bounty Board in the Salvage Dock.");
                            return;
                        }
                        module.bounties().start(p, args[1].toLowerCase(Locale.ROOT), tier);
                    }
                    default -> Text.send(p, "<gray>/bounty [status|start <family> <tier>|summon|cancel]");
                }
            }

            private void status(Player p, CombatData d) {
                if (d == null || d.bounty == null) {
                    Text.send(p, "<gray>No open bounty. Take one at the Bounty Board in the Salvage Dock.");
                    return;
                }
                var t = module.bounties().tier(d.bounty.tier);
                Text.send(p, "<#ffb43a>Bounty: " + module.bounties().family(d.bounty.family).colored() + " " + (t == null ? "" : t.roman())
                        + " <gray>" + d.bounty.progress + "/" + (t == null ? "?" : t.progress()) + (d.bounty.summoned ? " <red>(target active)" : ""));
            }

            @Override
            public @NotNull Collection<String> suggest(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (args.length <= 1) return filter(List.of("status", "start", "summon", "cancel"), args.length == 0 ? "" : args[0]);
                if (args.length == 2 && args[0].equalsIgnoreCase("start")) return filter(module.cfg().families.keySet(), args[1]);
                if (args.length == 3 && args[0].equalsIgnoreCase("start")) return filter(List.of("1", "2", "3", "4", "5"), args[2]);
                return List.of();
            }
        };
    }

    BasicCommand raid() {
        return new BasicCommand() {
            @Override
            public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (!(src.getSender() instanceof Player p)) return;
                String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
                Raids r = module.raids();
                switch (sub) {
                    case "" -> {
                        if (module.world().isHulls(p.getWorld())) module.menus().raid(p);
                        else Text.send(p, "<gray>The Raid Airlock is in the Salvage Dock: <white>/combat dock");
                    }
                    case "invite" -> r.invite(p, args.length > 1 ? Bukkit.getPlayerExact(args[1]) : null);
                    case "accept", "join" -> r.accept(p);
                    case "leave", "quit" -> {
                        if (r.party(p.getUniqueId()) == null && r.runOf(p.getUniqueId()) == null) Text.send(p, "<gray>You're not in a raid party.");
                        else {
                            r.leave(p);
                            Text.send(p, "<gray>You left the raid party.");
                        }
                    }
                    case "kick" -> {
                        if (args.length > 1) r.kick(p, args[1]);
                    }
                    case "start" -> r.start(p, args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "standard");
                    case "vault", "loot" -> module.menus().vault(p);
                    default -> Text.send(p, "<gray>/raid [invite <player>|accept|leave|kick <player>|start <tier>|vault]");
                }
            }

            @Override
            public @NotNull Collection<String> suggest(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (args.length <= 1) return filter(List.of("invite", "accept", "leave", "kick", "start", "vault"), args.length == 0 ? "" : args[0]);
                if (args.length == 2 && (args[0].equalsIgnoreCase("invite") || args[0].equalsIgnoreCase("kick"))) return filter(online(), args[1]);
                if (args.length == 2 && args[0].equalsIgnoreCase("start")) return filter(module.cfg().raidTiers.keySet(), args[1]);
                return List.of();
            }
        };
    }

    BasicCommand admin() {
        return new BasicCommand() {
            @Override
            public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
                var s = src.getSender();
                if (!s.hasPermission(ADMIN)) {
                    Text.send(s, "<red>No permission.");
                    return;
                }
                String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
                switch (sub) {
                    case "reload" -> {
                        module.reload();
                        Text.send(s, "<gray>combat.yml reloaded.");
                    }
                    case "rebuild" -> {
                        module.rebuild();
                        Text.send(s, "<gray>Rebuilding the Derelict Hulls over the next few seconds.");
                    }
                    case "clear" -> {
                        module.bosses().stopAll();
                        module.monsters().removeAll();
                        Text.send(s, "<gray>Removed every hull monster.");
                    }
                    case "spawn" -> {
                        if (!(s instanceof Player p) || args.length < 2) {
                            Text.send(s, "<gray>/combatadmin spawn <mob> [elite]");
                            return;
                        }
                        MobDef def = module.cfg().mobs.get(args[1]);
                        if (def == null) {
                            Text.send(s, "<red>Unknown mob.");
                            return;
                        }
                        boolean elite = args.length > 2 && args[2].equalsIgnoreCase("elite");
                        var m = module.monsters().spawnMob(def, p.getLocation(), elite ? "elite" : "mob", elite ? 3 : 1, elite ? 1.5 : 1, 1);
                        if (m != null) {
                            ZoneDef z = module.world().zoneAt(p.getLocation());
                            if (z != null) {
                                m.zone = z.id();
                                m.bounds = module.zones().hallBounds(z);
                            }
                        }
                    }
                    case "boss" -> {
                        if (!(s instanceof Player p) || args.length < 2) {
                            Text.send(s, "<gray>/combatadmin boss <zone> (summons for free, as you)");
                            return;
                        }
                        ZoneDef z = module.cfg().zones.get(args[1]);
                        BossDef b = z == null || z.boss() == null ? null : module.cfg().bosses.get(z.boss());
                        if (b == null) {
                            Text.send(s, "<red>Unknown zone.");
                            return;
                        }
                        module.manager().give(p, module.items().item(z.chip(), 1));
                        module.summonBoss(p, z, true);
                    }
                    case "give" -> {
                        if (args.length < 3) {
                            Text.send(s, "<gray>/combatadmin give <player> <item:id|melee:id|plating:set:slot> [amount]");
                            return;
                        }
                        Player t = Bukkit.getPlayerExact(args[1]);
                        int n = 1;
                        try {
                            if (args.length > 3) n = Integer.parseInt(args[3]);
                        } catch (NumberFormatException ignored) {
                            // default 1
                        }
                        String id = args[2].contains(":") ? args[2] : "item:" + args[2];
                        ItemStack it = module.items().create(id, n);
                        if (t == null || it == null) {
                            Text.send(s, "<red>Unknown player or item.");
                            return;
                        }
                        module.manager().give(t, it);
                        Text.send(s, "<gray>Given.");
                    }
                    case "xp" -> {
                        Player t = args.length > 2 ? Bukkit.getPlayerExact(args[1]) : null;
                        if (t == null) {
                            Text.send(s, "<gray>/combatadmin xp <player> <amount>");
                            return;
                        }
                        try {
                            module.manager().addXp(t, Long.parseLong(args[2]));
                            module.manager().changed(t);
                        } catch (NumberFormatException e) {
                            Text.send(s, "<red>Amount must be a number.");
                        }
                    }
                    case "tp" -> {
                        if (s instanceof Player p) module.toDock(p);
                    }
                    case "endraids" -> {
                        for (Raids.Run r : new ArrayList<>(module.raids().runs())) module.raids().end(r, false, "an admin closed the airlocks");
                        Text.send(s, "<gray>Every Derelict Run was ended.");
                    }
                    default -> Text.send(s, "<gray>/combatadmin reload|rebuild|clear|spawn <mob> [elite]|boss <zone>|give <player> <id> [n]|xp <player> <n>|tp|endraids");
                }
            }

            @Override
            public @NotNull Collection<String> suggest(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (args.length <= 1) return filter(List.of("reload", "rebuild", "clear", "spawn", "boss", "give", "xp", "tp", "endraids"), args.length == 0 ? "" : args[0]);
                String sub = args[0].toLowerCase(Locale.ROOT);
                if (args.length == 2 && sub.equals("spawn")) return filter(module.cfg().mobs.keySet(), args[1]);
                if (args.length == 2 && sub.equals("boss")) return filter(module.cfg().zones.keySet(), args[1]);
                if (args.length == 2 && (sub.equals("give") || sub.equals("xp"))) return filter(online(), args[1]);
                if (args.length == 3 && sub.equals("give")) {
                    List<String> ids = new ArrayList<>();
                    module.cfg().items.keySet().forEach(i -> ids.add("item:" + i));
                    dev.spacepunk.prison.api.Services.find(dev.spacepunk.prison.api.MeleeService.class)
                            .ifPresent(m -> m.weaponIds().forEach(i -> ids.add("melee:" + i)));
                    module.cfg().plating.keySet().forEach(i -> ids.add("plating:" + i + ":chest"));
                    return filter(ids, args[2]);
                }
                return List.of();
            }
        };
    }
}
