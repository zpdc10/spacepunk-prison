package dev.spacepunk.prison.combat;

import dev.spacepunk.prison.SpacepunkPrison;
import dev.spacepunk.prison.api.CombatService;
import dev.spacepunk.prison.api.GangService;
import dev.spacepunk.prison.api.HudService;
import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.ProfileService;
import dev.spacepunk.prison.api.ScrapDrops;
import dev.spacepunk.prison.api.DrillService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.TokenDrops;
import dev.spacepunk.prison.api.WarpService;
import dev.spacepunk.prison.api.event.MonsterKilledEvent;
import dev.spacepunk.prison.combat.CombatConfig.BossDef;
import dev.spacepunk.prison.combat.CombatConfig.Loot;
import dev.spacepunk.prison.combat.CombatConfig.ZoneDef;
import dev.spacepunk.prison.combat.CombatManager.Reward;
import dev.spacepunk.prison.combat.Monsters.Bounds;
import dev.spacepunk.prison.combat.Monsters.Monster;
import dev.spacepunk.prison.core.FeatureModule;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Combat (PvE): the Derelict Hulls world with infested hull sections (rogue security bots, vermin, reactor spawn),
 * group bosses summoned with Override Chips, Slayer-style Bounties with per-family levels, the instanced Derelict Run
 * raid, a Combat Rating, melee weapons and Hull Plating from the Quartermaster. See docs/COMBAT.md.
 */
public final class CombatModule implements FeatureModule, CombatService {
    private SpacepunkPrison plugin;
    private CombatConfig cfg;
    private CombatItems items;
    private CombatManager manager;
    private CombatWorld world;
    private Monsters monsters;
    private Zones zones;
    private Bosses bosses;
    private Bounties bounties;
    private Raids raids;
    private Records records;
    private CombatMenus menus;
    private final List<BukkitTask> tasks = new ArrayList<>();
    private final List<Listener> listeners = new ArrayList<>();
    private final List<String> warps = new ArrayList<>();
    /** Set while a boss ability hurts a player, so the damage listener keeps the ability's amount. */
    double pendingAbilityDamage = -1;

    @Override public String id() { return "combat"; }

    @Override
    public void enable(SpacepunkPrison plugin) throws Exception {
        this.plugin = plugin;
        cfg = loadConfig();
        items = new CombatItems(plugin, cfg);
        manager = new CombatManager(this);
        world = new CombatWorld(plugin, cfg);
        monsters = new Monsters(this, plugin);
        zones = new Zones(this);
        bosses = new Bosses(this);
        bounties = new Bounties(this);
        raids = new Raids(this);
        records = new Records(plugin);
        menus = new CombatMenus(this);
        Services.register(CombatService.class, this);

        if (!world.load()) plugin.getLogger().warning("[combat] the Derelict Hulls world is unavailable; PvE disabled");

        listeners.add(new CombatListener(this));
        listeners.add(menus);
        for (Listener l : listeners) plugin.getServer().getPluginManager().registerEvents(l, plugin);

        CombatCommands cmds = new CombatCommands(this);
        plugin.addCommand("combat", "The Derelict Hulls: combat rating, travel and menus", List.of("hulls", "pve"), cmds.combat());
        plugin.addCommand("bounty", "Bounty hunts in the Derelict Hulls", List.of("bounties", "slayer"), cmds.bounty());
        plugin.addCommand("raid", "The Derelict Run raid: party, start, leave", List.of("derelictrun"), cmds.raid());
        plugin.addCommand("combatadmin", "Combat admin", List.of(), cmds.admin());

        var sched = Bukkit.getScheduler();
        tasks.add(sched.runTaskTimer(plugin, monsters::tick, 20L, 20L));
        tasks.add(sched.runTaskTimer(plugin, zones::tick, 40L, 40L));
        tasks.add(sched.runTaskTimer(plugin, bosses::tick, 10L, 10L));
        tasks.add(sched.runTaskTimer(plugin, raids::tick, 10L, 10L));
        tasks.add(sched.runTaskTimer(plugin, this::refreshBoards, 100L, 20L * 30));
        tasks.add(sched.runTaskTimer(plugin, this::minute, 20L * 60, 20L * 60));

        sched.runTaskLater(plugin, world::allowMonsters, 140L);
        sched.runTask(plugin, () -> {
            if (world.world() == null) return;
            monsters.removeAll();
            if (cfg.autoBuild && !world.built()) {
                world.build(() -> {
                    world.spawnDisplays();
                    refreshBoards();
                });
            } else {
                world.spawnDisplays();
                refreshBoards();
            }
        });

        Objectives.register(ObjectiveTypes.KILL_MONSTER, "Kill hull monsters");
        Objectives.register(ObjectiveTypes.KILL_BOSS, "Defeat hull bosses");
        Objectives.register(ObjectiveTypes.BOUNTY_COMPLETE, "Complete bounties");
        Objectives.register(ObjectiveTypes.RAID_CLEAR, "Clear Derelict Runs");
        Services.find(GangService.class).ifPresent(g -> {
            g.registerContractObjective("monsters_slain", "Hull monsters slain");
            g.registerContractObjective("bosses_slain", "Hull bosses slain");
            g.registerContractObjective("bounties_done", "Bounties completed");
            g.registerContractObjective("raids_cleared", "Derelict Runs cleared");
        });
        registerWarps();

        ProfileService profiles = Services.get(ProfileService.class);
        for (Player p : Bukkit.getOnlinePlayers()) profiles.get(p.getUniqueId()).ifPresent(manager::load);
    }

    @Override
    public void disable() {
        tasks.forEach(BukkitTask::cancel);
        tasks.clear();
        if (raids != null) raids.stopAll();
        if (bosses != null) bosses.stopAll();
        if (monsters != null) monsters.removeAll();
        for (Listener l : listeners) HandlerList.unregisterAll(l);
        listeners.clear();
        Services.find(WarpService.class).ifPresent(w -> warps.forEach(w::unregister));
        warps.clear();
        if (menus != null) menus.closeAll();
        if (manager != null) manager.saveAll();
        if (records != null) records.save(true);
        if (world != null) world.shutdown();
    }

    private CombatConfig loadConfig() {
        File file = new File(plugin.getDataFolder(), "combat.yml");
        if (!file.exists()) plugin.saveResource("combat.yml", false);
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        var in = plugin.getResource("combat.yml");
        if (in != null) {
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String key : defaults.getKeys(false)) if (!y.contains(key)) y.set(key, defaults.get(key));
        }
        return new CombatConfig(y, plugin.getLogger());
    }

    void reload() {
        cfg = loadConfig();
        items.config(cfg);
        world.config(cfg);
        world.spawnDisplays();
        registerWarps();
        refreshBoards();
    }

    void rebuild() {
        raids.stopAll();
        bosses.stopAll();
        monsters.removeAll();
        world.removeDisplays();
        world.build(() -> {
            world.spawnDisplays();
            refreshBoards();
        });
    }

    private void registerWarps() {
        WarpService ws = Services.find(WarpService.class).orElse(null);
        if (ws == null) return;
        warps.forEach(ws::unregister);
        warps.clear();
        ws.register(new WarpService.Warp("derelict", cfg.dockName, WarpService.DANGER, Material.IRON_SWORD,
                List.of("<gray>The Derelict Hulls: infested sections,", "<gray>bosses, bounties and the Derelict Run.",
                        "<dark_gray>PvE only. You can't die, only get knocked out."),
                p -> world.dock(), p -> world.world() == null ? "<red>The hulls are sealed." : null));
        warps.add("derelict");
        for (ZoneDef z : cfg.zones.values()) {
            String id = "derelict-" + z.id();
            ws.register(new WarpService.Warp(id, z.name(), WarpService.DANGER, Material.IRON_SWORD,
                    List.of("<#8a8070><i>" + z.description(), "<gray>Combat · " + requirement(z)),
                    p -> world.airlockSpawn(z), p -> zoneLock(p, z)));
            warps.add(id);
        }
    }

    // ------------------------------------------------------------------ rules

    String requirement(ZoneDef z) { return z.prestige() > 0 ? "Prestige " + z.prestige() + "+" : "Grade " + z.grade() + "+"; }

    /** True if the player meets a grade/prestige requirement. Prestiged players count as past every grade gate. */
    boolean meets(UUID id, int grade, int prestige) {
        int p = manager.prestige(id);
        if (p < prestige) return false;
        return p > 0 || manager.grade(id) >= grade;
    }

    String zoneLock(Player p, ZoneDef z) {
        if (world.world() == null) return "<red>The hulls are sealed.";
        return meets(p.getUniqueId(), z.grade(), z.prestige()) ? null : "<red>Needs " + requirement(z);
    }

    /** Safe spots where monsters won't follow or attack: the dock, airlocks and arena alcoves. */
    boolean safeSpot(Location l) {
        if (l == null || !world.isHulls(l.getWorld())) return true;
        int x = l.getBlockX(), z = l.getBlockZ();
        if (Math.abs(x) <= CombatWorld.DOCK_HALF + 1 && Math.abs(z) <= CombatWorld.DOCK_HALF + 1) return true;
        return world.airlockAt(l) != null || world.alcoveAt(l) != null;
    }

    // ------------------------------------------------------------------ CombatService

    @Override public boolean pveZone(Location location) { return location != null && world.isHulls(location.getWorld()); }

    @Override public boolean isMonster(Entity entity) { return entity != null && (monsters.of(entity) != null || monsters.tagged(entity)); }

    @Override public int combatLevel(UUID player) { return manager.level(player); }

    @Override public int bountyLevel(UUID player, String family) { return manager.bountyLevel(manager.data(player), family); }

    // ------------------------------------------------------------------ travel

    void toDock(Player p) {
        WarpService ws = Services.find(WarpService.class).orElse(null);
        if (ws != null && ws.get("derelict").isPresent()) ws.warp(p, "derelict");
        else if (world.dock() != null) p.teleportAsync(world.dock());
    }

    void toZone(Player p, ZoneDef z) {
        String lock = zoneLock(p, z);
        if (lock != null) {
            Text.send(p, lock);
            return;
        }
        if (raids.runOf(p.getUniqueId()) != null) {
            Text.send(p, "<red>Leave your Derelict Run first.");
            return;
        }
        WarpService ws = Services.find(WarpService.class).orElse(null);
        if (ws != null && ws.get("derelict-" + z.id()).isPresent() && !world.isHulls(p.getWorld())) {
            ws.warp(p, "derelict-" + z.id());
            return;
        }
        p.teleportAsync(world.airlockSpawn(z)).thenRun(() -> Text.send(p, "<gray>Arrived at the " + z.name() + " <gray>airlock."));
    }

    void toArena(Player p, ZoneDef z) {
        String lock = zoneLock(p, z);
        if (lock != null) {
            Text.send(p, lock);
            return;
        }
        p.teleportAsync(world.alcoveSpawn(z));
    }

    // ------------------------------------------------------------------ damage hooks

    /** A boss ability hits a player for an exact amount (resists apply in the listener). */
    void abilityHit(Player p, Monster from, double amount) {
        pendingAbilityDamage = amount;
        try {
            p.damage(amount, from.entity);
        } finally {
            pendingAbilityDamage = -1;
        }
    }

    /** Replaces a lethal hit in the hulls: the player wakes up somewhere safe. */
    void knockout(Player p) {
        CombatData d = manager.data(p.getUniqueId());
        if (d != null) d.knockouts++;
        Location to;
        Raids.Run run = raids.runOf(p.getUniqueId());
        if (run != null) {
            to = raids.knockout(run, p);
        } else {
            ZoneDef arena = world.arenaAt(p.getLocation());
            ZoneDef hall = world.zoneAt(p.getLocation());
            to = arena != null ? world.alcoveSpawn(arena) : hall != null ? world.airlockSpawn(hall) : world.dock();
        }
        p.setHealth(Math.max(1, Monsters.maxHealth(p)));
        p.setFireTicks(0);
        p.setFallDistance(0);
        // Field Medic / Quick Recovery (Combat skill perks) shorten the knockout slowness.
        int slow = (int) Math.round(cfg.knockoutSlowness * 20 * dev.spacepunk.prison.api.Perks.multiplier(p.getUniqueId(), dev.spacepunk.prison.api.Perks.KNOCKOUT));
        if (slow > 0) p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, slow, 1, false, true));
        p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 30, 0, false, false));
        if (to != null) p.teleportAsync(to);
        Text.send(p, cfg.knockoutMessage);
        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_HURT, 1f, 0.5f);
    }

    // ------------------------------------------------------------------ kills

    /** A monster died; killer may be null (then the top damage dealer counts). */
    void killed(Monster m, Player killer) {
        if (m.isBoss()) {
            Bosses.Fight f = bosses.fightOf(m);
            if (f != null && Bosses.ZONE.equals(f.type)) zoneBossRewards(f);
            bosses.died(m);
            return;
        }
        if (killer == null && !m.damageBy.isEmpty()) {
            UUID top = Bosses.shares(m).get(0).getKey();
            killer = Bukkit.getPlayer(top);
        }
        if (killer == null) return;
        if (m.hunter != null && !m.hunter.equals(killer.getUniqueId())) return;
        rewardKill(killer, m);
    }

    private void rewardKill(Player p, Monster m) {
        CombatData d = manager.data(p.getUniqueId());
        if (d == null || m.mob == null) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        ZoneDef zone = m.zone == null ? null : cfg.zones.get(m.zone);
        double scale = manager.gradeScale(zone != null ? manager.effectiveGrade(p.getUniqueId(), zone) : manager.grade(p.getUniqueId()));
        double moneyMult = m.rewardMult * ("raid".equals(m.zone) ? 0.5 : 1.0);
        long credits = Math.round(CombatManager.between(m.mob.minCredits(), m.mob.maxCredits()) * scale * moneyMult);
        manager.payCredits(p, credits);
        long xp = Math.max(1, Math.round(m.mob.xp() * m.rewardMult));
        manager.addXp(p, xp);
        StringBuilder extra = new StringBuilder();
        if (r.nextDouble() < cfg.tokenChance * Math.max(1, m.rewardMult)) {
            long t = TokenDrops.roll(p.getUniqueId(), cfg.tokenMin, cfg.tokenMax);
            manager.payTokens(p, t);
            extra.append(" <#ffd23f>+").append(t).append(" ✦");
        }
        double loot = manager.lootMult(p.getUniqueId()) * (m.elite() ? 2.0 : 1.0) * Math.min(1.0, m.rewardMult);
        for (Reward rw : manager.roll(p, m.mob.drops(), loot, 0, scale)) {
            rw.grant(manager, p);
            extra.append(" <dark_gray>·</dark_gray> <white>").append(rw.label());
        }
        if (zone != null && zone.chip() != null && cfg.items.containsKey(zone.chip())
                && r.nextDouble() < cfg.chipChance * (m.elite() ? 10 : 1) * manager.lootMult(p.getUniqueId())) {
            manager.give(p, items.item(zone.chip(), 1));
            Text.send(p, "<#ffb43a>You found an " + items.name(zone.chip()) + "<#ffb43a>! <gray>Insert it at the boss arena's Override Console.");
            p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.2f);
        }
        if (m.elite()) ScrapDrops.roll(p, "combat", 1);
        d.kills++;
        if (m.elite()) d.eliteKills++;
        d.killsByMob.merge(m.id, 1L, Long::sum);
        hud(p, "<#ff5a3c>☠ " + m.name + " <gray>+" + manager.credits(credits) + " <dark_aqua>+" + xp + " XP" + extra);
        bounties.onKill(p, m);
        Objectives.report(p, ObjectiveTypes.KILL_MONSTER, 1, m.id, "family:" + m.family, "zone:" + m.zone, "kind:" + m.kind);
        gangProgress(p, "monsters_slain", 1);
        Bukkit.getPluginManager().callEvent(new MonsterKilledEvent(p, m.id, m.family, m.elite() ? "elite" : "mob", m.zone));
    }

    /** Rolls a rare drill part (drill module, source "boss") at the given chance x monster loot perks. */
    void drillPart(Player p, double chance) {
        if (chance <= 0 || ThreadLocalRandom.current().nextDouble() >= chance * manager.lootMult(p.getUniqueId())) return;
        Services.find(DrillService.class).ifPresent(ds -> ds.rollDrillPart(p, "boss"));
    }

    private void zoneBossRewards(Bosses.Fight f) {
        ZoneDef z = cfg.zones.get(f.zoneId);
        BossDef def = f.def;
        var shares = Bosses.shares(f.boss);
        int n = shares.size();
        List<String> credits = new ArrayList<>();
        boolean first = true;
        for (Map.Entry<UUID, Double> e : shares) {
            Player p = Bukkit.getPlayer(e.getKey());
            boolean top = first;
            first = false;
            if (p == null || e.getValue() < def.minContribution()) continue;
            CombatData d = manager.data(p.getUniqueId());
            double scale = manager.gradeScale(manager.effectiveGrade(p.getUniqueId(), z));
            long cr = Math.round(CombatManager.between(def.minCredits(), def.maxCredits()) * scale);
            long tk = CombatManager.between(def.minTokens(), def.maxTokens());
            manager.payCredits(p, cr);
            manager.payTokens(p, tk);
            manager.addXp(p, def.xp());
            double chance = Math.max(0.5, Math.min(2.0, e.getValue() * n)) * manager.lootMult(p.getUniqueId());
            List<Reward> loot = new ArrayList<>(manager.roll(p, def.loot(), chance, 0, scale));
            if (top) loot.addAll(manager.roll(p, def.loot(), chance, 0, scale));
            drillPart(p, cfg.partZoneBoss * Math.min(1.0, chance) * (top ? 1.5 : 1.0));
            StringBuilder sb = new StringBuilder();
            for (Reward rw : loot) {
                rw.grant(manager, p);
                sb.append(" <dark_gray>·</dark_gray> <white>").append(rw.label());
            }
            Text.send(p, "<#ff5a3c>☠ " + def.name() + " <gray>destroyed! Your share: <white>" + Math.round(e.getValue() * 100) + "%"
                    + (top ? " <#ffd23f>(top damage, bonus roll)" : "") + "<gray> · " + manager.credits(cr) + " · " + manager.tokens(tk)
                    + " <dark_aqua>+" + def.xp() + " XP" + sb);
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.9f);
            if (d != null) {
                d.bossKills++;
                d.bossKillsById.merge(def.id(), 1L, Long::sum);
                manager.changed(p);
            }
            Objectives.report(p, ObjectiveTypes.KILL_BOSS, 1, def.id(), "zone:" + f.zoneId);
            gangProgress(p, "bosses_slain", 1);
            Bukkit.getPluginManager().callEvent(new MonsterKilledEvent(p, def.id(), "boss", "boss", "arena:" + f.zoneId));
            credits.add(p.getName() + " " + Math.round(e.getValue() * 100) + "%");
        }
        if (!credits.isEmpty()) {
            Bukkit.broadcast(Text.mm(Text.PREFIX + "<#ff5a3c>☠ " + def.name() + " <gray>was destroyed in " + f.seconds() + "s by "
                    + String.join(", ", credits.subList(0, Math.min(5, credits.size()))) + (credits.size() > 5 ? " and more" : "")));
        }
    }

    // ------------------------------------------------------------------ zone bosses

    /** Summons a zone's boss at its arena. useChip consumes an Override Chip, otherwise Credits are charged. */
    void summonBoss(Player p, ZoneDef z, boolean useChip) {
        BossDef def = z.boss() == null ? null : cfg.bosses.get(z.boss());
        if (def == null || world.world() == null) {
            Text.send(p, "<red>Nothing answers the console.");
            return;
        }
        String lock = zoneLock(p, z);
        if (lock != null) {
            Text.send(p, lock);
            return;
        }
        if (bosses.fightInArena(z.id()) != null) {
            Text.send(p, "<red>" + def.name() + " <red>is already active.");
            return;
        }
        if (useChip) {
            if (!takeItem(p, z.chip(), 1)) {
                Text.send(p, "<red>You need an " + items.name(z.chip()) + "<red>.");
                return;
            }
        } else {
            long cost = summonCost(p, z);
            if (cost <= 0 || !manager.takeCredits(p, cost, "combat:boss_summon")) {
                Text.send(p, "<red>Summoning without a chip costs " + manager.credits(cost) + ".");
                return;
            }
        }
        Location center = world.arenaCenter(z);
        List<Player> fighters = new ArrayList<>();
        for (Player o : world.world().getPlayers()) {
            if (world.inArena(z, o.getLocation()) || world.arenaAlcove(z).contains(o.getLocation(), 1)) fighters.add(o);
        }
        if (!fighters.contains(p)) fighters.add(p);
        double hp = 1 + def.hpPerPlayer() * Math.max(0, fighters.size() - 1);
        Bounds bounds = new Bounds() {
            @Override public boolean contains(Location l) { return world.inArena(z, l); }
            @Override public Location home() { return world.arenaCenter(z); }
        };
        for (Player o : fighters) {
            o.showTitle(net.kyori.adventure.title.Title.title(Text.mm(def.name()), Text.mm("<gray>summoned by " + p.getName()),
                    net.kyori.adventure.title.Title.Times.times(java.time.Duration.ofMillis(200), java.time.Duration.ofSeconds(2), java.time.Duration.ofMillis(500))));
        }
        Bukkit.broadcast(Text.mm(Text.PREFIX + "<#ff5a3c>☠ " + p.getName() + " woke " + def.name() + " <gray>in the " + z.name() + "<gray> arena!"));
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (bosses.fightInArena(z.id()) != null) return;
            Bosses.Fight f = bosses.start(Bosses.ZONE, def, center.clone(), center, CombatWorld.ARENA_RADIUS, hp, bounds);
            if (f == null) return;
            f.zoneId = z.id();
            f.boss.zone = "arena:" + z.id();
        }, 60L);
    }

    long summonCost(Player p, ZoneDef z) {
        BossDef def = z.boss() == null ? null : cfg.bosses.get(z.boss());
        if (def == null || def.summonCredits() <= 0) return 0;
        return Math.round(def.summonCredits() * manager.gradeScale(manager.effectiveGrade(p.getUniqueId(), z)) / manager.gradeScale(Math.max(1, z.grade())));
    }

    boolean takeItem(Player p, String itemId, int amount) {
        if (itemId == null) return false;
        int have = countItem(p, itemId);
        if (have < amount) return false;
        int left = amount;
        ItemStack[] contents = p.getInventory().getStorageContents();
        for (int i = 0; i < contents.length && left > 0; i++) {
            ItemStack it = contents[i];
            if (!itemId.equals(items.itemId(it))) continue;
            int take = Math.min(left, it.getAmount());
            it.setAmount(it.getAmount() - take);
            left -= take;
            contents[i] = it.getAmount() <= 0 ? null : it;
        }
        p.getInventory().setStorageContents(contents);
        return true;
    }

    int countItem(Player p, String itemId) {
        int n = 0;
        for (ItemStack it : p.getInventory().getStorageContents()) if (itemId.equals(items.itemId(it))) n += it.getAmount();
        return n;
    }

    // ------------------------------------------------------------------ misc

    private void minute() {
        if (world.world() != null) world.world().setTime(18000);
        world.allowMonsters();
        for (Player p : Bukkit.getOnlinePlayers()) {
            CombatData d = manager.data(p.getUniqueId());
            if (d != null && d.totalXp > 0) records.rating(p.getUniqueId(), p.getName(), d.level, d.totalXp);
        }
        records.save(false);
        manager.saveAll();
    }

    void refreshBoards() {
        if (world.world() == null) return;
        StringBuilder lv = new StringBuilder("<#ff5a3c><bold>TOP COMBAT RATINGS</bold>");
        int i = 1;
        for (Records.Rating r : records.topRatings(8)) lv.append("\n<gray>").append(i++).append(". <white>").append(r.name).append(" <gray>Lv ").append(r.level);
        if (i == 1) lv.append("\n<dark_gray>Nobody yet. Be first.");
        StringBuilder rd = new StringBuilder("<#ffd23f><bold>FASTEST DERELICT RUNS</bold>");
        for (var t : cfg.raidTiers.values()) {
            List<Records.Clear> list = records.raids(t.id());
            rd.append("\n").append(t.name()).append(": ");
            if (list.isEmpty()) rd.append("<dark_gray>none yet");
            else rd.append("<white>").append(Raids.clock(list.get(0).seconds)).append(" <gray>").append(String.join(", ", list.get(0).names));
        }
        world.boards(lv.toString(), rd.toString());
    }

    void hud(Player p, String mm) {
        var hud = Services.find(HudService.class);
        if (hud.isPresent()) hud.get().flash(p, mm);
        else p.sendActionBar(Text.mm(mm));
    }

    void gangProgress(Player p, String objective, long amount) {
        Services.find(GangService.class).ifPresent(g -> g.addContractProgress(p.getUniqueId(), objective, amount));
    }

    List<Loot> noLoot() { return List.of(); }

    SpacepunkPrison plugin() { return plugin; }
    CombatConfig cfg() { return cfg; }
    CombatItems items() { return items; }
    CombatManager manager() { return manager; }
    CombatWorld world() { return world; }
    Monsters monsters() { return monsters; }
    Zones zones() { return zones; }
    Bosses bosses() { return bosses; }
    Bounties bounties() { return bounties; }
    Raids raids() { return raids; }
    Records records() { return records; }
    CombatMenus menus() { return menus; }
}
