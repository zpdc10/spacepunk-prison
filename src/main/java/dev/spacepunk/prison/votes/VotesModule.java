package dev.spacepunk.prison.votes;

import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.ProfileService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.core.FeatureModule;
import dev.spacepunk.prison.data.ProfileLoadedEvent;
import dev.spacepunk.prison.util.Text;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Vote rewards: NuVotifier votes, /vote, offline votes, streaks, milestones, Uplink Surge. See docs/VOTES.md. */
public final class VotesModule implements FeatureModule, Listener {
    private SpacepunkPrison plugin;
    private VotesManager manager;
    private VotesStore store;
    private BukkitTask ticker;
    private String votifier;

    @Override public String id() { return "votes"; }

    @Override
    public void enable(SpacepunkPrison plugin) throws Exception {
        this.plugin = plugin;
        store = new VotesStore(plugin);
        store.load();
        manager = new VotesManager(plugin, store, new VotesConfig(loadYaml(), plugin.getLogger()));
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        Objectives.register(ObjectiveTypes.VOTE, "Vote for the server");

        plugin.addCommand("vote", "Vote sites, your streak and vote rewards", List.of("votes"), new BasicCommand() {
            @Override public void execute(CommandSourceStack src, String[] args) { showVote(src.getSender()); }
        });
        plugin.addCommand("voteadmin", "Admins: vote rewards tools", List.of(), new BasicCommand() {
            @Override public void execute(CommandSourceStack src, String[] args) { admin(src.getSender(), args); }

            @Override
            public Collection<String> suggest(CommandSourceStack src, String[] args) {
                if (!src.getSender().hasPermission("spacepunk.admin")) return List.of();
                if (args.length <= 1) return List.of("test", "uplink", "status", "reload");
                if (args.length == 2 && args[0].equalsIgnoreCase("test")) {
                    return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
                }
                return List.of();
            }

            @Override public String permission() { return "spacepunk.admin"; }
        });

        manager.resumeUplink();
        ticker = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            manager.tickUplink();
            store.flushAsync();
        }, 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(plugin, manager::expirePending, 20L * 60, 20L * 60 * 60);

        // NuVotifier is a softdepend, so it is normally enabled already; check again once every plugin is up.
        hookVotifier();
        if (votifier == null) Bukkit.getScheduler().runTask(plugin, this::hookVotifier);

        Services.find(ProfileService.class).ifPresent(ps -> {
            for (Player p : Bukkit.getOnlinePlayers()) ps.get(p.getUniqueId()).ifPresent(prof -> manager.load(p, prof));
        });
    }

    private void hookVotifier() {
        if (votifier != null) return;
        votifier = VotifierHook.register(plugin, manager::onVote);
        if (votifier != null) plugin.getLogger().info("Vote rewards listening to " + votifier);
    }

    @Override
    public void disable() {
        if (ticker != null) ticker.cancel();
        if (manager != null) manager.shutdown();
        if (store != null) store.flushSync();
    }

    @EventHandler
    public void onLoaded(ProfileLoadedEvent e) { manager.load(e.player(), e.profile()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) { manager.unload(e.getPlayer().getUniqueId()); }

    // ---------------------------------------------------------------- /vote

    private void showVote(CommandSender sender) {
        VotesConfig cfg = manager.cfg();
        Text.send(sender, "<#7fd1c7><b>SIGNAL RELAY</b></#7fd1c7> <gray>Vote for the station on each site once a day.");
        if (cfg.sites.isEmpty()) {
            Text.send(sender, "<gray>No vote sites are listed yet.");
        }
        VotesManager.Data d = sender instanceof Player p ? manager.data(p.getUniqueId()) : null;
        long now = System.currentTimeMillis();
        for (VotesConfig.Site s : cfg.sites) {
            Long last = d == null ? null : d.lastBySite.get(s.service());
            boolean ready = last == null || now - last >= (long) (cfg.minHoursSameSite * 3_600_000L);
            String state = ready ? "<green>ready</green>" : "<dark_gray>voted</dark_gray>";
            sender.sendMessage(Text.mm(" <dark_gray>»</dark_gray> <click:open_url:'" + s.url().replace("'", "")
                    + "'><hover:show_text:'Open " + s.name().replace("'", "") + "'><#7fd1c7><u>" + s.name()
                    + "</u></#7fd1c7></hover></click> " + state));
        }
        if (d != null) {
            int streak = manager.liveStreak(d);
            boolean today = d.lastDay == manager.today();
            Text.send(sender, "<gray>Streak: <white>" + streak + " day" + (streak == 1 ? "" : "s") + "</white>"
                    + (today ? " <green>(voted today)" : streak > 0 ? " <yellow>(vote today to keep it)" : "")
                    + " <dark_gray>|</dark_gray> Best: <white>" + d.bestStreak + "</white> <dark_gray>|</dark_gray> Total: <white>"
                    + d.total + "</white>");
            int bonus = (int) Math.round((cfg.streakMultiplier(Math.max(1, streak)) - 1) * 100);
            if (bonus > 0) Text.send(sender, "<gray>Streak Token bonus: <aqua>+" + bonus + "%");
            Map.Entry<Integer, VotesConfig.Milestone> ns = cfg.streakMilestones.higherEntry(streak);
            if (ns != null) Text.send(sender, "<gray>Next streak bonus: day <white>" + ns.getKey() + "</white>"
                    + (ns.getValue().title() != null ? " <gray>(title)" : ""));
            Map.Entry<Integer, VotesConfig.Milestone> nt = cfg.totalMilestones.higherEntry((int) Math.min(Integer.MAX_VALUE, d.total));
            if (nt != null) Text.send(sender, "<gray>Next vote count bonus: <white>" + nt.getKey() + "</white> votes"
                    + (nt.getValue().title() != null ? " <gray>(title)" : ""));
        }
        VotesStore.State s = store.state();
        if (s.uplinkEndsAt > now) {
            long sec = (s.uplinkEndsAt - now) / 1000;
            Text.send(sender, "<#ffd27f>Uplink Surge running: <gray>" + manager.boostText() + ", <white>" + (sec / 60)
                    + "m " + (sec % 60) + "s</white> left.");
        } else if (cfg.uplinkVotes > 0) {
            Text.send(sender, "<gray>Uplink charge: <white>" + s.uplinkCharge + "/" + cfg.uplinkVotes
                    + "</white> server votes until an Uplink Surge (" + manager.boostText() + " <gray>for "
                    + cfg.uplinkMinutes + " minutes).");
        }
    }

    // ---------------------------------------------------------------- /voteadmin

    private void admin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("spacepunk.admin")) { Text.send(sender, "<red>No permission."); return; }
        String sub = args.length == 0 ? "status" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "test" -> {
                if (args.length < 2) { Text.send(sender, "<red>/voteadmin test <player> [service]"); return; }
                String service = args.length >= 3 ? args[2] : "test";
                Player t = Bukkit.getPlayerExact(args[1]);
                if (t != null && manager.data(t.getUniqueId()) != null) {
                    boolean ok = manager.reward(t, service, System.currentTimeMillis(), true, false);
                    Text.send(sender, ok ? "<green>Test vote paid to " + t.getName() + " (does not charge the Uplink)."
                            : "<yellow>Refused (daily limit).");
                } else {
                    manager.onVote(args[1], service);
                    Text.send(sender, "<green>Sent as a real vote (player offline): saved until they join, if known.");
                }
            }
            case "uplink" -> {
                manager.startUplink(null);
                Text.send(sender, "<green>Uplink Surge started.");
            }
            case "reload" -> {
                try {
                    manager.config(new VotesConfig(loadYaml(), plugin.getLogger()));
                    manager.resumeUplink();
                    Text.send(sender, "<green>votes.yml reloaded (" + manager.cfg().sites.size() + " sites).");
                } catch (Exception e) {
                    Text.send(sender, "<red>Reload failed: " + e.getMessage());
                }
            }
            default -> {
                hookVotifier();
                VotesStore.State s = store.state();
                int pending = s.pending.values().stream().mapToInt(List::size).sum();
                Text.send(sender, "<gray>Votifier: " + (votifier == null ? "<red>not installed" : "<green>" + votifier));
                Text.send(sender, "<gray>Sites: <white>" + manager.cfg().sites.size() + "</white>  Rewarded votes: <white>"
                        + s.votesRewarded + "</white>  Waiting for offline players: <white>" + pending
                        + "</white>  Uplink: <white>" + s.uplinkCharge + "/" + manager.cfg().uplinkVotes
                        + "</white>  Surges run: <white>" + s.uplinksRun);
            }
        }
    }

    private YamlConfiguration loadYaml() {
        File file = new File(plugin.getDataFolder(), "votes.yml");
        if (!file.exists()) plugin.saveResource("votes.yml", false);
        return YamlConfiguration.loadConfiguration(file);
    }
}
