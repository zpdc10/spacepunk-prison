package dev.spacepunk.prison.combat;

import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.event.MonsterKilledEvent;
import dev.spacepunk.prison.api.event.RaidCompletedEvent;
import dev.spacepunk.prison.combat.CombatConfig.BossDef;
import dev.spacepunk.prison.combat.CombatConfig.MobDef;
import dev.spacepunk.prison.combat.CombatConfig.Modifier;
import dev.spacepunk.prison.combat.CombatConfig.RaidTier;
import dev.spacepunk.prison.combat.CombatManager.Reward;
import dev.spacepunk.prison.combat.CombatWorld.Room;
import dev.spacepunk.prison.combat.Monsters.Bounds;
import dev.spacepunk.prison.combat.Monsters.Monster;
import dev.spacepunk.prison.util.Text;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The Derelict Run: parties of 1-4 take an instanced slot (start room, three infested rooms fought in waves, a boss
 * room and a loot vault). Doors seal behind the party. A shared pool of lives covers knockouts; when it runs out the
 * run fails. Clear time and knockouts give a rank that adds vault rolls.
 */
final class Raids {
    enum State { COUNTDOWN, TRAVEL, FIGHT, BOSS, VAULT }

    static final class Party {
        UUID leader;
        final Set<UUID> members = new LinkedHashSet<>();
    }

    final class Run {
        final int slot;
        final RaidTier tier;
        final Modifier mod;
        final List<UUID> members = new ArrayList<>();
        final List<Room> rooms;
        final BossBar bar;
        final long startedAt = System.currentTimeMillis();
        final Map<UUID, List<Reward>> vault = new HashMap<>();
        State state = State.COUNTDOWN;
        int room;           // room being travelled to or fought in
        int wave;
        int lives;
        int knockouts;
        int countdown;
        long nextWaveAt;
        boolean ended;
        String rank;
        Bosses.Fight fight;

        Run(int slot, RaidTier tier, Modifier mod, List<UUID> members) {
            this.slot = slot;
            this.tier = tier;
            this.mod = mod;
            this.members.addAll(members);
            this.rooms = module.world().raidRooms(slot);
            this.lives = module.cfg().livesBase + module.cfg().livesPerPlayer * members.size();
            this.countdown = module.cfg().raidCountdown;
            this.bar = BossBar.bossBar(Text.mm("Derelict Run"), 1f, BossBar.Color.RED, BossBar.Overlay.PROGRESS);
        }

        int seconds() { return (int) ((System.currentTimeMillis() - startedAt) / 1000); }

        List<Player> online() {
            List<Player> out = new ArrayList<>();
            for (UUID id : members) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) out.add(p);
            }
            return out;
        }

        Room current() { return rooms.get(Math.min(room, rooms.size() - 1)); }
    }

    private final CombatModule module;
    private final Map<UUID, Party> parties = new HashMap<>();   // by member
    private final Map<UUID, UUID> invites = new HashMap<>();    // invitee -> leader
    private final List<Run> runs = new ArrayList<>();

    Raids(CombatModule module) { this.module = module; }

    // ------------------------------------------------------------------ parties

    Party party(UUID id) { return parties.get(id); }

    Run runOf(UUID id) {
        for (Run r : runs) if (r.members.contains(id)) return r;
        return null;
    }

    Run runAtSlot(int slot) {
        for (Run r : runs) if (r.slot == slot) return r;
        return null;
    }

    List<Run> runs() { return runs; }

    Party ensureParty(Player p) {
        Party pa = parties.get(p.getUniqueId());
        if (pa != null) return pa;
        pa = new Party();
        pa.leader = p.getUniqueId();
        pa.members.add(p.getUniqueId());
        parties.put(p.getUniqueId(), pa);
        return pa;
    }

    void invite(Player leader, Player target) {
        if (target == null || target.equals(leader)) {
            Text.send(leader, "<red>Invite who?");
            return;
        }
        Party pa = ensureParty(leader);
        if (!pa.leader.equals(leader.getUniqueId())) {
            Text.send(leader, "<red>Only the party leader can invite.");
            return;
        }
        if (pa.members.size() >= module.cfg().maxParty) {
            Text.send(leader, "<red>Your party is full (" + module.cfg().maxParty + ").");
            return;
        }
        if (parties.containsKey(target.getUniqueId())) {
            Text.send(leader, "<red>" + target.getName() + " is already in a raid party.");
            return;
        }
        invites.put(target.getUniqueId(), leader.getUniqueId());
        Text.send(leader, "<gray>Invited " + target.getName() + " to your raid party.");
        Text.send(target, "<#ff5a3c>" + leader.getName() + " invited you to a Derelict Run party. <gray>Type <white>/raid accept</white> to join.");
    }

    void accept(Player p) {
        UUID leaderId = invites.remove(p.getUniqueId());
        Party pa = leaderId == null ? null : parties.get(leaderId);
        if (pa == null || !pa.leader.equals(leaderId)) {
            Text.send(p, "<gray>You have no raid invite.");
            return;
        }
        if (parties.containsKey(p.getUniqueId())) leave(p);
        if (pa.members.size() >= module.cfg().maxParty) {
            Text.send(p, "<red>That party is full.");
            return;
        }
        pa.members.add(p.getUniqueId());
        parties.put(p.getUniqueId(), pa);
        tellParty(pa, "<gray>" + p.getName() + " joined the raid party (" + pa.members.size() + "/" + module.cfg().maxParty + ").");
    }

    void leave(Player p) {
        Run r = runOf(p.getUniqueId());
        if (r != null) dropOut(r, p, "left the run");
        Party pa = parties.remove(p.getUniqueId());
        if (pa == null) return;
        pa.members.remove(p.getUniqueId());
        if (pa.members.isEmpty()) return;
        if (pa.leader.equals(p.getUniqueId())) pa.leader = pa.members.iterator().next();
        tellParty(pa, "<gray>" + p.getName() + " left the raid party.");
    }

    void kick(Player leader, String name) {
        Party pa = parties.get(leader.getUniqueId());
        Player t = Bukkit.getPlayerExact(name);
        if (pa == null || !pa.leader.equals(leader.getUniqueId()) || t == null || !pa.members.contains(t.getUniqueId())) {
            Text.send(leader, "<red>You can't kick them.");
            return;
        }
        leave(t);
        Text.send(t, "<gray>You were removed from the raid party.");
    }

    private void tellParty(Party pa, String mm) {
        for (UUID id : pa.members) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) Text.send(p, mm);
        }
    }

    // ------------------------------------------------------------------ starting

    /** Reason a player can't join this tier, or null. */
    String lockReason(Player p, RaidTier t) {
        if (!module.meets(p.getUniqueId(), t.grade(), t.prestige())) {
            return p.getName() + " needs " + (t.prestige() > 0 ? "Prestige " + t.prestige() : "Grade " + t.grade());
        }
        if (module.manager().balance(p) < t.fee()) return p.getName() + " can't pay the " + module.manager().credits(t.fee()) + " entry";
        if (runOf(p.getUniqueId()) != null) return p.getName() + " is already in a run";
        if (!module.world().isHulls(p.getWorld())) return p.getName() + " isn't in the Derelict Hulls";
        return null;
    }

    void start(Player leader, String tierId) {
        RaidTier t = module.cfg().raidTiers.get(tierId);
        if (t == null) {
            Text.send(leader, "<red>Unknown raid tier.");
            return;
        }
        Party pa = ensureParty(leader);
        if (!pa.leader.equals(leader.getUniqueId())) {
            Text.send(leader, "<red>Only the party leader can start the run.");
            return;
        }
        List<Player> team = new ArrayList<>();
        for (UUID id : pa.members) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) {
                Text.send(leader, "<red>Everyone in the party has to be online.");
                return;
            }
            String lock = lockReason(p, t);
            if (lock != null) {
                Text.send(leader, "<red>" + lock + ".");
                return;
            }
            team.add(p);
        }
        int slot = -1;
        for (int s = 0; s < module.cfg().raidSlots; s++) if (runAtSlot(s) == null) { slot = s; break; }
        if (slot < 0) {
            Text.send(leader, "<red>Every raid airlock is in use. <gray>Try again in a few minutes.");
            return;
        }
        for (Player p : team) {
            if (!module.manager().takeCredits(p, t.fee(), "combat:raid_fee")) {
                Text.send(leader, "<red>" + p.getName() + " couldn't pay the entry.");
                return;
            }
        }
        Modifier mod = pickModifier();
        List<UUID> ids = team.stream().map(Player::getUniqueId).toList();
        Run r = new Run(slot, t, mod, ids);
        runs.add(r);
        // Reset the slot: doors shut, lights per modifier, no leftovers.
        module.monsters().removeIf(m -> m.owner instanceof Run rr && rr.slot == r.slot);
        for (int i = 0; i + 1 < r.rooms.size(); i++) module.world().door(slot, r.rooms.get(i), false);
        module.world().lights(slot, !mod.blackout());
        Location entry = module.world().roomEntry(slot, r.rooms.get(0));
        for (Player p : team) {
            p.teleportAsync(entry);
            p.showBossBar(r.bar);
            Text.send(p, "<#ff5a3c>Derelict Run: " + t.name() + " <dark_gray>·</dark_gray> " + mod.name()
                    + " <dark_gray>·</dark_gray> <gray>Lives: <white>" + r.lives);
        }
    }

    private Modifier pickModifier() {
        Map<String, Double> w = new HashMap<>();
        for (Modifier m : module.cfg().modifiers.values()) w.put(m.id(), m.weight());
        Modifier m = module.cfg().modifiers.get(CombatManager.weighted(w));
        return m != null ? m : module.cfg().modifiers.values().iterator().next();
    }

    // ------------------------------------------------------------------ tick (every 10 ticks)

    void tick() {
        Iterator<Run> it = runs.iterator();
        List<Runnable> after = new ArrayList<>();
        while (it.hasNext()) {
            Run r = it.next();
            if (r.ended) {
                it.remove();
                continue;
            }
            // Drop anyone who logged off or left the slot some other way.
            for (UUID id : new ArrayList<>(r.members)) {
                Player p = Bukkit.getPlayer(id);
                if (p == null || module.world().raidSlotAt(p.getLocation()) != r.slot) {
                    if (p != null && p.getLocation().getWorld().equals(module.world().world()) && System.currentTimeMillis() - r.startedAt < 5000) continue; // still teleporting in
                    after.add(() -> dropOut(r, p, id, "left the run"));
                }
            }
            if (r.members.isEmpty()) {
                after.add(() -> end(r, false, null));
                continue;
            }
            if (r.seconds() >= r.tier.timeLimit()) {
                after.add(() -> end(r, false, "time ran out"));
                continue;
            }
            after.add(() -> step(r));
        }
        after.forEach(Runnable::run);
    }

    private void step(Run r) {
        if (r.ended) return;
        updateBar(r);
        switch (r.state) {
            case COUNTDOWN -> {
                if (r.countdown-- > 0) {
                    if (r.countdown % 2 == 0) for (Player p : r.online()) {
                        p.showTitle(Title.title(Text.mm("<#ff5a3c>" + (r.countdown / 2 + 1)), Text.mm("<gray>Doors opening"),
                                Title.Times.times(Duration.ZERO, Duration.ofMillis(900), Duration.ofMillis(200))));
                    }
                    return;
                }
                module.world().door(r.slot, r.rooms.get(0), true);
                r.room = 1;
                r.state = State.TRAVEL;
                for (Player p : r.online()) Text.send(p, "<#ff5a3c>The airlock opens. <gray>Clear every room and kill the Overseer.");
            }
            case TRAVEL -> {
                Room target = r.current();
                boolean inside = false;
                for (Player p : r.online()) if (target.contains(p.getLocation(), -1)) { inside = true; break; }
                if (inside) enterRoom(r, target);
            }
            case FIGHT -> {
                int alive = module.monsters().count(m -> m.owner == r);
                if (alive > 0) return;
                long now = System.currentTimeMillis();
                if (r.nextWaveAt == 0) {
                    r.nextWaveAt = now + 3000;
                    return;
                }
                if (now < r.nextWaveAt) return;
                r.nextWaveAt = 0;
                if (r.wave + 1 < r.tier.waves()) {
                    r.wave++;
                    spawnWave(r);
                } else {
                    roomCleared(r);
                }
            }
            case BOSS, VAULT -> { }
        }
    }

    private void enterRoom(Run r, Room room) {
        // Seal the door behind and pull stragglers in.
        Room prev = r.rooms.get(room.index() - 1);
        module.world().door(r.slot, prev, false);
        Location entry = module.world().roomEntry(r.slot, room);
        for (Player p : r.online()) if (!room.contains(p.getLocation(), -1)) p.teleportAsync(entry);
        int bossIndex = CombatWorld.RAID_ROOMS + 1;
        if (room.index() <= CombatWorld.RAID_ROOMS) {
            r.state = State.FIGHT;
            r.wave = 0;
            r.nextWaveAt = 0;
            for (Player p : r.online()) p.showTitle(Title.title(Text.mm("<#ff5a3c>ROOM " + room.index() + "/" + CombatWorld.RAID_ROOMS),
                    Text.mm("<gray>" + r.tier.waves() + " waves"), Title.Times.times(Duration.ofMillis(100), Duration.ofSeconds(1), Duration.ofMillis(300))));
            spawnWave(r);
        } else if (room.index() == bossIndex) {
            r.state = State.BOSS;
            startBoss(r, room);
        } else {
            r.state = State.VAULT;
            vault(r);
        }
    }

    private Bounds roomBounds(Run r, Room room) {
        return new Bounds() {
            @Override public boolean contains(Location l) {
                return module.world().isHulls(l.getWorld()) && room.contains(l, 1) && l.getY() > module.cfg().baseY - 4;
            }

            @Override public Location home() {
                return new Location(module.world().world(), room.cx() + 0.5, module.cfg().baseY, room.cz() + 0.5);
            }
        };
    }

    private void spawnWave(Run r) {
        Room room = r.current();
        int n = r.online().size();
        double hp = (1 + module.cfg().raidHpPerPlayer * Math.max(0, n - 1)) * r.mod.health();
        int count = (int) Math.round(r.tier.waveSize() * (1 + module.cfg().raidCountPerPlayer * Math.max(0, n - 1)) * r.mod.count()) + r.wave;
        List<Location> avoid = r.online().stream().map(Player::getLocation).toList();
        Bounds b = roomBounds(r, room);
        for (int i = 0; i < count; i++) {
            String id = CombatManager.weighted(r.tier.mobs());
            MobDef def = id == null ? null : module.cfg().mobs.get(id);
            if (def == null) continue;
            Location at = module.world().randomSpot(room.x0() + 2, room.z0() + 2, room.x1() - 2, room.z1() - 2, avoid, 6);
            if (at == null) at = b.home();
            boolean elite = ThreadLocalRandom.current().nextDouble() < module.cfg().eliteChance * 2;
            Monster m = module.monsters().spawnMob(def, at, elite ? "elite" : "raid", hp * (elite ? 3 : 1),
                    r.mod.damage() * (elite ? 1.5 : 1), r.mod.speed());
            if (m == null) continue;
            m.owner = r;
            m.zone = "raid";
            m.bounds = b;
            if (elite) m.rewardMult = 2.0;
        }
        for (Player p : r.online()) p.playSound(p.getLocation(), Sound.ENTITY_ZOMBIE_VILLAGER_CONVERTED, 0.6f, 0.6f);
    }

    private void roomCleared(Run r) {
        Room room = r.current();
        for (Player p : r.online()) {
            long credits = CombatManager.between(r.tier.minRoomCredits(), r.tier.maxRoomCredits());
            module.manager().payCredits(p, credits);
            Text.send(p, "<#6fd35a>Room " + room.index() + " cleared! <gray>Salvage: " + module.manager().credits(credits));
            p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 1f, 1.4f);
        }
        module.world().door(r.slot, room, true);
        r.room++;
        r.state = State.TRAVEL;
    }

    private void startBoss(Run r, Room room) {
        BossDef def = module.cfg().bosses.get(r.tier.boss());
        if (def == null) {
            r.state = State.FIGHT; // no boss configured: treat it as cleared
            roomCleared(r);
            return;
        }
        int n = r.online().size();
        double hp = (1 + def.hpPerPlayer() * Math.max(0, n - 1)) * r.mod.health();
        Location center = new Location(module.world().world(), room.cx() + 0.5, module.cfg().baseY, room.cz() + 0.5);
        Bosses.Fight f = module.bosses().start(Bosses.RAID, def, center.clone().add(room.half() / 2.0, 0, 0), center, room.half() + 1, hp, roomBounds(r, room));
        if (f == null) {
            roomCleared(r);
            return;
        }
        f.owner = r;
        f.boss.owner = r;
        f.boss.zone = "raid";
        r.fight = f;
        f.onWin = fight -> {
            if (r.ended) return;
            for (Player p : r.online()) {
                p.showTitle(Title.title(Text.mm("<#ffd23f>OVERSEER DOWN"), Text.mm("<gray>The vault is open"),
                        Title.Times.times(Duration.ofMillis(100), Duration.ofSeconds(2), Duration.ofMillis(400))));
                Bukkit.getPluginManager().callEvent(new MonsterKilledEvent(p, def.id(), "boss", "raid_boss", "raid"));
            }
            module.world().door(r.slot, room, true);
            r.room++;
            r.state = State.TRAVEL;
        };
        f.onFail = fight -> end(r, false, "the Overseer held the line");
    }

    private void vault(Run r) {
        int secs = r.seconds();
        String rank = "C";
        for (String k : List.of("S", "A", "B")) {
            Integer limit = module.cfg().rankTimes.get(k);
            if (limit != null && secs <= limit) { rank = k; break; }
        }
        // Each knockout drops the rank one step.
        String[] order = {"S", "A", "B", "C"};
        int idx = java.util.Arrays.asList(order).indexOf(rank);
        rank = order[Math.min(3, idx + r.knockouts)];
        r.rank = rank;
        int rolls = r.tier.vaultRolls() + module.cfg().rankRolls.getOrDefault(rank, 0) + r.mod.rolls();
        List<Player> team = r.online();
        for (Player p : team) {
            CombatData d = module.manager().data(p.getUniqueId());
            double scale = module.manager().gradeScale(r.tier.prestige() > 0 ? 25 : Math.max(r.tier.grade(), module.manager().grade(p.getUniqueId())));
            long credits = CombatManager.between(r.tier.minCredits(), r.tier.maxCredits());
            long tokens = CombatManager.between(r.tier.minTokens(), r.tier.maxTokens());
            module.manager().payCredits(p, credits);
            module.manager().payTokens(p, tokens);
            module.manager().addXp(p, r.tier.xp());
            List<Reward> loot = new ArrayList<>();
            int myRolls = rolls + (ThreadLocalRandom.current().nextDouble() < module.manager().lootMult(p.getUniqueId()) - 1 ? 1 : 0);
            for (int i = 0; i < myRolls; i++) {
                Reward rw = module.manager().rollOne(p, r.tier.vault(), scale);
                if (rw != null) loot.add(rw);
            }
            r.vault.put(p.getUniqueId(), loot);
            if (d != null) {
                d.raidsCleared++;
                Integer best = d.bestRaid.get(r.tier.id());
                if (best == null || secs < best) d.bestRaid.put(r.tier.id(), secs);
                module.manager().changed(p);
            }
            p.showTitle(Title.title(Text.mm("<#ffd23f>RANK " + rank), Text.mm("<gray>Cleared in " + clock(secs) + " · " + myRolls + " vault rolls"),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(3), Duration.ofMillis(500))));
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
            Text.send(p, "<#ffd23f>Derelict Run cleared! <gray>" + r.tier.name() + " <gray>in " + clock(secs) + " · rank <white>" + rank
                    + "</white> · " + module.manager().credits(credits) + " · " + module.manager().tokens(tokens)
                    + ". <gray>Open the <white>Salvage Vault</white> for your loot.");
            Objectives.report(p, ObjectiveTypes.RAID_CLEAR, 1, r.tier.id(), "rank:" + rank);
            module.drillPart(p, module.cfg().partRaidClear * (1 + 0.5 * r.tier.vaultRolls() / 3.0));
            module.gangProgress(p, "raids_cleared", 1);
        }
        module.records().raid(r.tier.id(), team.stream().map(Player::getName).toList(), secs);
        Bukkit.broadcast(Text.mm(Text.PREFIX + "<#ff5a3c>" + String.join(", ", team.stream().map(Player::getName).toList())
                + " cleared a " + r.tier.name() + " <#ff5a3c>Derelict Run in " + clock(secs) + " (rank " + rank + ")!"));
        Bukkit.getPluginManager().callEvent(new RaidCompletedEvent(team, r.tier.id(), rank, secs));
        // Everyone gets 90 seconds in the vault before the run closes.
        Bukkit.getScheduler().runTaskLater(module.plugin(), () -> {
            if (!r.ended) end(r, true, null);
        }, 20L * 90);
    }

    List<Reward> vaultOf(UUID id) {
        Run r = runOf(id);
        return r == null || r.state != State.VAULT ? null : r.vault.get(id);
    }

    static String clock(int secs) { return secs / 60 + ":" + String.format("%02d", secs % 60); }

    private void updateBar(Run r) {
        int left = Math.max(0, r.tier.timeLimit() - r.seconds());
        String where = switch (r.state) {
            case COUNTDOWN -> "Airlock";
            case TRAVEL -> r.room > CombatWorld.RAID_ROOMS + 1 ? "To the vault" : r.room == CombatWorld.RAID_ROOMS + 1 ? "To the Overseer" : "To room " + r.room;
            case FIGHT -> "Room " + r.room + "/" + CombatWorld.RAID_ROOMS + " · wave " + (r.wave + 1) + "/" + r.tier.waves()
                    + " · " + module.monsters().count(m -> m.owner == r) + " left";
            case BOSS -> "Overseer";
            case VAULT -> "Vault · rank " + r.rank;
        };
        r.bar.name(Text.mm("<#ff5a3c>Derelict Run</#ff5a3c> " + r.tier.name() + " <gray>· " + where + " · <red>❤ " + Math.max(0, r.lives)
                + " <gray>· " + clock(left)));
        r.bar.progress((float) Math.max(0, Math.min(1, left / (double) r.tier.timeLimit())));
    }

    // ------------------------------------------------------------------ knockouts, leaving, ending

    /** A player in a run was knocked out. Returns where they wake up. */
    Location knockout(Run r, Player p) {
        r.knockouts++;
        r.lives--;
        for (Player o : r.online()) Text.send(o, "<#ff5a3c>" + p.getName() + " is down! <gray>Lives left: <white>" + Math.max(0, r.lives));
        if (r.lives < 0) {
            Bukkit.getScheduler().runTask(module.plugin(), () -> end(r, false, "the party ran out of lives"));
            return module.world().dock();
        }
        Room room = r.state == State.TRAVEL ? r.rooms.get(Math.max(0, r.room - 1)) : r.current();
        return module.world().roomEntry(r.slot, room);
    }

    private void dropOut(Run r, Player p, String why) { dropOut(r, p, p.getUniqueId(), why); }

    private void dropOut(Run r, Player p, UUID id, String why) {
        if (!r.members.remove(id)) return;
        if (p != null) {
            p.hideBossBar(r.bar);
            grantVault(r, p);
            if (module.world().raidSlotAt(p.getLocation()) == r.slot) p.teleportAsync(module.world().dock());
            Text.send(p, "<gray>You left the Derelict Run.");
        }
        String name = p != null ? p.getName() : "A raider";
        for (Player o : r.online()) Text.send(o, "<gray>" + name + " " + why + ".");
    }

    private void grantVault(Run r, Player p) {
        List<Reward> left = r.vault.remove(p.getUniqueId());
        if (left == null) return;
        for (Reward rw : left) rw.grant(module.manager(), p);
        if (!left.isEmpty()) Text.send(p, "<gray>Your unclaimed vault loot was sent to your inventory.");
        module.menus().closeVault(p);
    }

    void end(Run r, boolean cleared, String why) {
        if (r.ended) return;
        r.ended = true;
        runs.remove(r);
        if (r.fight != null && !r.fight.over) module.bosses().fail(r.fight, "the run ended");
        module.monsters().removeIf(m -> m.owner == r);
        for (Player p : r.online()) {
            p.hideBossBar(r.bar);
            grantVault(r, p);
            if (module.world().raidSlotAt(p.getLocation()) == r.slot) p.teleportAsync(module.world().dock());
            if (!cleared) {
                p.showTitle(Title.title(Text.mm("<red>RUN FAILED"), Text.mm("<gray>" + (why == null ? "" : why)),
                        Title.Times.times(Duration.ofMillis(100), Duration.ofSeconds(2), Duration.ofMillis(400))));
                Text.send(p, "<red>The Derelict Run failed" + (why == null ? "." : ": " + why + "."));
            }
        }
        module.world().lights(r.slot, true);
        for (int i = 0; i + 1 < r.rooms.size(); i++) module.world().door(r.slot, r.rooms.get(i), false);
    }

    void quit(Player p) {
        invites.remove(p.getUniqueId());
        Run r = runOf(p.getUniqueId());
        if (r != null) {
            // Their loot is paid out now (they're still online during the quit event).
            grantVault(r, p);
            r.members.remove(p.getUniqueId());
            p.hideBossBar(r.bar);
            p.teleport(module.world().dock());
            for (Player o : r.online()) Text.send(o, "<gray>" + p.getName() + " disconnected and left the run.");
        }
        Party pa = parties.remove(p.getUniqueId());
        if (pa != null) {
            pa.members.remove(p.getUniqueId());
            if (!pa.members.isEmpty() && pa.leader.equals(p.getUniqueId())) pa.leader = pa.members.iterator().next();
        }
    }

    void stopAll() {
        for (Run r : new ArrayList<>(runs)) end(r, false, "the station is restarting");
        runs.clear();
    }
}
