package dev.spacepunk.prison.parkour;

import dev.spacepunk.prison.api.MineService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.util.Text;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/** /parkour [leave|cp|go MINE|expert MINE|top MINE] and /parkouradmin. */
final class ParkourCommands {
    private static final String ADMIN = "spacepunk.admin";
    private final ParkourModule module;

    ParkourCommands(ParkourModule module) { this.module = module; }

    private ParkourManager mgr() { return module.manager(); }

    private Stream<String> mineIds() {
        return Services.find(MineService.class).map(ms -> ms.mines().stream().map(MineService.MineInfo::id).toList())
                .orElse(List.of()).stream();
    }

    private Optional<? extends MineService.MineInfo> mine(String id) {
        return Services.find(MineService.class).flatMap(ms -> ms.mines().stream()
                .filter(m -> m.id().equalsIgnoreCase(id) || String.valueOf(m.requiredGrade()).equals(id)).findFirst());
    }

    /** Teleports a player to a course start if they may run it. id is a course id (mine id, or mine id + -expert). */
    void go(Player p, String id) {
        Course c = mgr().courses().get(id);
        if (c == null) { Text.send(p, "<red>No run built for " + id + "."); return; }
        if (!mgr().canRun(p, c)) { Text.send(p, "<red>That run needs Grade " + c.grade + "."); return; }
        if (!mgr().expertUnlocked(p, c)) {
            Text.send(p, "<red>Finish the normal " + mgr().mineName(c.mineId) + " run first to unlock its expert run.");
            return;
        }
        World w = c.bukkitWorld();
        if (w == null) { Text.send(p, "<red>That run's world is not loaded."); return; }
        p.teleportAsync(c.respawns.get(0).at(w));
        Text.send(p, "<gray>" + (c.expert ? "<#ff5a3c>Expert run</#ff5a3c>: " : "Maintenance run: ") + ParkourManager.deckColor(c.grade)
                + mgr().mineName(c.mineId) + " <dark_gray>- <gray>step on the plate to start.");
    }

    /** Resolves "MINE" (id or grade number) plus an expert flag to a course id. */
    private String courseId(String mineArg, boolean expert) {
        String mineId = mine(mineArg).map(MineService.MineInfo::id).orElse(mineArg.toLowerCase(Locale.ROOT));
        if (mineId.endsWith(Course.EXPERT_SUFFIX)) return mineId;
        return Course.idFor(mineId, expert);
    }

    /** Chat view of a course's weekly board and all-time record. */
    void top(Player p, String id) {
        Course c = mgr().courses().get(id);
        if (c == null) { Text.send(p, "<red>No run built for " + id + "."); return; }
        WeeklyBoard wb = mgr().weekly();
        ParkourConfig cfg = mgr().cfg();
        int deck = ParkourConfig.deckOf(c.grade);
        StringBuilder sb = new StringBuilder(ParkourManager.deckColor(c.grade) + "<bold>" + mgr().courseName(c) + "</bold> <gray>weekly time trial"
                + " <dark_gray>(" + wb.entrants(id) + " runners, pays out in " + WeeklyBoard.untilReset(cfg.zone) + ")");
        var top = wb.top(id, cfg.weeklyBoardSize);
        if (top.isEmpty()) sb.append("\n <dark_gray>No times this week yet.");
        for (int i = 0; i < top.size(); i++) {
            WeeklyBoard.Entry e = top.get(i).getValue();
            ParkourConfig.Prize prize = cfg.weeklyPrize(i, deck, c.expert);
            sb.append("\n ").append(i < 3 ? "<gold>" : "<gray>").append("#").append(i + 1).append(" <white>").append(e.name)
                    .append(" <gray>").append(ParkourManager.time(e.millis))
                    .append(prize == null ? "" : " <dark_gray>→ " + ParkourManager.prizeText(prize));
        }
        int rank = wb.rank(id, p.getUniqueId());
        if (rank > top.size()) sb.append("\n <gray>You: <white>#").append(rank).append(" ").append(ParkourManager.time(wb.entry(id, p.getUniqueId()).millis));
        if (wb.entrants(id) < cfg.weeklyMinEntrants) {
            sb.append("\n <dark_gray>Prizes need at least ").append(cfg.weeklyMinEntrants).append(" runners on the board.");
        }
        mgr().record(id).ifPresent(r -> sb.append("\n <gray>All-time record: <gold>").append(ParkourManager.time(r.millis())).append(" <gray>by ").append(r.name()));
        Text.send(p, sb.toString());
    }

    BasicCommand player() {
        return new BasicCommand() {
            @Override public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
                if (!(src.getSender() instanceof Player p)) { Text.send(src.getSender(), "<red>Players only."); return; }
                if (args.length == 0) { module.menu().open(p); return; }
                switch (args[0].toLowerCase(Locale.ROOT)) {
                    case "leave", "stop", "quit" -> {
                        if (mgr().run(p.getUniqueId()) == null) Text.send(p, "<gray>You are not on a run.");
                        else mgr().endRun(p, "<gray>Run stopped.");
                    }
                    case "cp", "checkpoint", "reset" -> {
                        ParkourManager.Run run = mgr().run(p.getUniqueId());
                        Course c = run == null ? null : mgr().courses().get(run.course);
                        if (c == null) Text.send(p, "<gray>You are not on a run.");
                        else mgr().respawn(p, c, run);
                    }
                    case "go", "tp" -> {
                        if (args.length < 2) { Text.send(p, "<red>/parkour go MINE [expert]"); return; }
                        go(p, courseId(args[1], args.length > 2 && args[2].equalsIgnoreCase("expert")));
                    }
                    case "expert", "hard" -> {
                        String mineArg = args.length > 1 ? args[1] : currentMine(p);
                        if (mineArg == null) { Text.send(p, "<red>/parkour expert MINE"); return; }
                        go(p, courseId(mineArg, true));
                    }
                    case "top", "leaderboard", "lb", "weekly" -> {
                        String mineArg = args.length > 1 ? args[1] : currentMine(p);
                        if (mineArg == null) { Text.send(p, "<red>/parkour top MINE [expert]"); return; }
                        top(p, courseId(mineArg, args.length > 2 && args[2].equalsIgnoreCase("expert")));
                    }
                    default -> module.menu().open(p);
                }
            }

            @Override public @NotNull Collection<String> suggest(@NotNull CommandSourceStack src, String @NotNull [] args) {
                String prefix = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
                if (args.length <= 1) return Stream.of("leave", "cp", "go", "expert", "top").filter(s -> s.startsWith(prefix)).toList();
                if (args.length == 2 && List.of("go", "expert", "top").contains(args[0].toLowerCase(Locale.ROOT))) {
                    return mgr().courses().values().stream().filter(c -> !c.expert).map(c -> c.mineId).filter(s -> s.startsWith(prefix)).toList();
                }
                if (args.length == 3 && List.of("go", "top").contains(args[0].toLowerCase(Locale.ROOT))) {
                    return Stream.of("expert").filter(s -> s.startsWith(prefix)).toList();
                }
                return List.of();
            }
        };
    }

    BasicCommand admin() {
        return new BasicCommand() {
            @Override public void execute(@NotNull CommandSourceStack src, String @NotNull [] args) {
                CommandSender s = src.getSender();
                if (args.length == 0) { help(s); return; }
                switch (args[0].toLowerCase(Locale.ROOT)) {
                    case "generate" -> generate(s, args.length > 1 ? args[1] : "all", args.length > 2 ? args[2] : "0");
                    case "clear" -> {
                        String which = args.length > 1 ? args[1] : "";
                        if (which.isEmpty()) { Text.send(s, "<red>/parkouradmin clear all|MINE"); return; }
                        int n = 0;
                        for (String id : which.equalsIgnoreCase("all") ? List.copyOf(mgr().courses().keySet()) : List.of(which.toLowerCase(Locale.ROOT))) {
                            if (mgr().clear(id)) n++;
                        }
                        Text.send(s, "<green>Removed " + n + " run(s).");
                    }
                    case "week", "weekly" -> {
                        String sub = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "info";
                        switch (sub) {
                            case "settle" -> {
                                mgr().checkWeek(true);
                                Text.send(s, "<green>Settled this week's time trials and started a new week.");
                            }
                            case "clear" -> {
                                mgr().weekly().clear();
                                mgr().weekly().save(false);
                                Text.send(s, "<green>Wiped this week's times (no prizes paid).");
                            }
                            default -> {
                                WeeklyBoard wb = mgr().weekly();
                                StringBuilder sb = new StringBuilder("<gray>Week <white>" + wb.week() + "</white>, settles in "
                                        + WeeklyBoard.untilReset(mgr().cfg().zone) + ". Last week " + wb.lastWeek() + " winners:");
                                for (String w : wb.lastWinners()) sb.append("\n  <white>").append(w);
                                Text.send(s, sb.toString());
                            }
                        }
                    }
                    case "reload" -> {
                        module.reload();
                        Text.send(s, "<green>parkour.yml reloaded. Regenerate to apply layout changes; rewards apply now.");
                    }
                    case "list", "info" -> {
                        StringBuilder sb = new StringBuilder("<gray>" + mgr().courses().size() + " runs built");
                        for (Course c : mgr().courses().values()) {
                            sb.append("\n  <white>").append(c.id).append(" <gray>G").append(c.grade).append(" ").append(c.jumps)
                                    .append("/").append(mgr().cfg().jumps(c.grade, c.expert)).append(" jumps, ").append(c.checkpoints.size())
                                    .append(" CP, ").append(c.cores.size()).append(" cores, start ").append(c.start)
                                    .append(mgr().record(c.id).map(r -> " <gold>" + ParkourManager.time(r.millis()) + " " + r.name()).orElse(""));
                        }
                        Text.send(s, sb.toString());
                    }
                    default -> help(s);
                }
            }

            @Override public @NotNull Collection<String> suggest(@NotNull CommandSourceStack src, String @NotNull [] args) {
                String prefix = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
                if (args.length <= 1) return Stream.of("generate", "clear", "list", "week", "reload").filter(x -> x.startsWith(prefix)).toList();
                if (args.length == 2 && args[0].equalsIgnoreCase("week")) {
                    return Stream.of("info", "settle", "clear").filter(x -> x.startsWith(prefix)).toList();
                }
                if (args.length == 2 && List.of("generate", "clear").contains(args[0].toLowerCase(Locale.ROOT))) {
                    return Stream.concat(Stream.of("all", "short"), mineIds()).filter(x -> x.startsWith(prefix)).toList();
                }
                return List.of();
            }

            @Override public String permission() { return ADMIN; }
        };
    }

    private void generate(CommandSender s, String which, String seedArg) {
        MineService ms = Services.find(MineService.class).orElse(null);
        if (ms == null) { Text.send(s, "<red>The mines module is not running."); return; }
        long seed;
        try {
            seed = Long.parseLong(seedArg);
        } catch (NumberFormatException e) {
            seed = seedArg.hashCode();
        }
        List<MineService.MineInfo> targets = new ArrayList<>();
        if (which.equalsIgnoreCase("all")) targets.addAll(ms.mines());
        else if (which.equalsIgnoreCase("short")) {
            // Rebuild only runs that came out with fewer jumps than their grade calls for.
            for (MineService.MineInfo m : ms.mines()) if (isShort(m.id())) targets.add(m);
            if (targets.isEmpty()) { Text.send(s, "<green>Every built run already has its full length."); return; }
        }
        else mine(which).ifPresent(targets::add);
        if (targets.isEmpty()) { Text.send(s, "<red>No mine called " + which + "."); return; }
        int built = 0;
        List<String> errors = new ArrayList<>();
        for (MineService.MineInfo m : targets) {
            String err = mgr().generate(m, seed);
            if (err == null) built++;
            else errors.add(err);
        }
        StringBuilder shortRuns = new StringBuilder();
        for (MineService.MineInfo m : targets) {
            for (boolean expert : new boolean[]{false, true}) {
                Course c = mgr().courses().get(Course.idFor(m.id(), expert));
                if (c != null && c.jumps < mgr().cfg().jumps(c.grade, expert)) {
                    shortRuns.append(" ").append(c.id).append(" (").append(c.jumps).append("/").append(mgr().cfg().jumps(c.grade, expert)).append(")");
                }
            }
        }
        Text.send(s, "<green>Built " + built + " maintenance run(s)." + (errors.isEmpty() ? "" : " <red>" + String.join(" ", errors))
                + (shortRuns.isEmpty() ? "" : " <yellow>Still short:" + shortRuns + ". Try generate MINE with another seed."));
    }

    /** True if a mine's normal or expert run came out shorter than its grade calls for. */
    private boolean isShort(String mineId) {
        for (boolean expert : new boolean[]{false, true}) {
            Course c = mgr().courses().get(Course.idFor(mineId, expert));
            if (c != null && c.jumps < mgr().cfg().jumps(c.grade, expert)) return true;
        }
        return false;
    }

    /** The mine of the run the player is on, or the run they're standing next to. */
    private String currentMine(Player p) {
        ParkourManager.Run run = mgr().run(p.getUniqueId());
        if (run != null) return run.course;
        for (Course c : mgr().courses().values()) if (c.near(p.getLocation(), 4)) return c.id;
        return null;
    }

    private static void help(CommandSender s) {
        Text.send(s, """
                <gray>/parkouradmin <white>generate [all|short|MINE] [SEED]</white> <dark_gray>- build runs north of each mine's spawn (rebuilds; short = only runs below full length)
                <gray>/parkouradmin <white>clear all|MINE</white> <dark_gray>- remove runs and restore the rim
                <gray>/parkouradmin <white>week [info|settle|clear]</white> <dark_gray>- weekly time trials: settle pays prizes now and starts a new week
                <gray>/parkouradmin <white>list</white> | <white>reload</white>""");
    }
}
