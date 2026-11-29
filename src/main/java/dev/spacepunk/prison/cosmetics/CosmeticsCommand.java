package dev.spacepunk.prison.cosmetics;

import dev.spacepunk.prison.api.CosmeticsService.Definition;
import dev.spacepunk.prison.api.CosmeticsService.Kind;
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

/** /cosmetics [shop|titles|skins|trails|hidetrails] and admin: /cosmetics give|take|list|reload. */
final class CosmeticsCommand implements BasicCommand {
    static final String ADMIN = "spacepunk.admin";
    private final CosmeticsModule module;

    CosmeticsCommand(CosmeticsModule module) { this.module = module; }

    @Override
    public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
        CommandSender sender = src.getSender();
        CosmeticsManager cm = module.manager();
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (sender.hasPermission(ADMIN) && List.of("give", "take", "list", "reload").contains(sub)) {
            admin(sender, sub, args);
            return;
        }
        if (!(sender instanceof Player p)) { Text.send(sender, "<red>Players only."); return; }
        if (cm.data(p.getUniqueId()) == null) { Text.send(p, "<red>Your profile is still loading."); return; }
        switch (sub) {
            case "shop", "boutique", "buy" -> module.menu().openBoutique(p, Kind.TITLE, 0);
            case "titles", "title" -> module.menu().openWardrobe(p, Kind.TITLE, 0);
            case "skins", "skin" -> module.menu().openWardrobe(p, Kind.DRILL_SKIN, 0);
            case "trails", "trail" -> module.menu().openWardrobe(p, Kind.TRAIL, 0);
            case "hidetrails" -> cm.toggleHideTrails(p);
            default -> module.menu().openWardrobe(p, Kind.TITLE, 0);
        }
    }

    private void admin(CommandSender sender, String sub, String[] args) {
        CosmeticsManager cm = module.manager();
        switch (sub) {
            case "reload" -> {
                module.reload();
                Text.send(sender, "<green>cosmetics.yml reloaded.");
            }
            case "list" -> {
                for (Kind k : Kind.values()) {
                    List<String> ids = cm.all(k).stream().map(Definition::id).toList();
                    Text.send(sender, "<gray>" + CosmeticsManager.kindName(k) + "s: <white>" + String.join(", ", ids));
                }
            }
            case "give", "take" -> {
                if (args.length < 3) { Text.send(sender, "<red>/cosmetics " + sub + " <player> <id>"); return; }
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t == null) { Text.send(sender, "<red>Player not online."); return; }
                boolean ok = sub.equals("give") ? cm.grant(t.getUniqueId(), args[2], "Admin") : cm.revoke(t.getUniqueId(), args[2]);
                Text.send(sender, ok ? "<green>Done." : "<red>Unknown id, or nothing to change.");
            }
            default -> {}
        }
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack src, String @NotNull [] args) {
        CommandSender s = src.getSender();
        List<String> out = new ArrayList<>();
        if (args.length <= 1) {
            out.addAll(List.of("shop", "titles", "skins", "trails", "hidetrails"));
            if (s.hasPermission(ADMIN)) out.addAll(List.of("give", "take", "list", "reload"));
        } else if (args.length == 2 && s.hasPermission(ADMIN) && List.of("give", "take").contains(args[0].toLowerCase(Locale.ROOT))) {
            for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
        } else if (args.length == 3 && s.hasPermission(ADMIN)) {
            for (Kind k : Kind.values()) for (Definition d : module.manager().all(k)) out.add(d.id());
        }
        String last = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        return out.stream().filter(x -> x.toLowerCase(Locale.ROOT).startsWith(last)).toList();
    }
}
