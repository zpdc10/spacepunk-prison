package dev.spacepunk.prison.combat;

import dev.spacepunk.prison.api.ObjectiveTypes;
import dev.spacepunk.prison.api.Objectives;
import dev.spacepunk.prison.api.event.MonsterKilledEvent;
import dev.spacepunk.prison.combat.CombatConfig.BossDef;
import dev.spacepunk.prison.combat.CombatConfig.BountyTier;
import dev.spacepunk.prison.combat.CombatConfig.FamilyDef;
import dev.spacepunk.prison.combat.CombatConfig.ZoneDef;
import dev.spacepunk.prison.combat.CombatManager.Reward;
import dev.spacepunk.prison.combat.Monsters.Monster;
import dev.spacepunk.prison.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.List;

/**
 * Bounties (Slayer-style). Take a contract on a threat family at the Bounty Board, kill that family anywhere in the
 * hulls to fill the progress bar, then the target spawns next to you in a hall. Only you can hurt it and it only
 * hunts you. Each clear earns Bounty experience for that family; Bounty Levels unlock higher tiers and make you
 * hit that family harder and take less from it.
 */
final class Bounties {
    private final CombatModule module;

    Bounties(CombatModule module) { this.module = module; }

    BountyTier tier(int n) {
        for (BountyTier t : module.cfg().bountyTiers) if (t.tier() == n) return t;
        return null;
    }

    BossDef target(String family, int tier) {
        return module.cfg().bosses.get("bounty_" + family + "_" + tier);
    }

    /** Why this player can't take that bounty, or null. */
    String lockReason(Player p, String family, BountyTier t) {
        CombatData d = module.manager().data(p.getUniqueId());
        if (d == null) return "<red>Your records are still loading.";
        if (target(family, t.tier()) == null) return "<red>No target is posted for that tier.";
        int lvl = module.manager().bountyLevel(d, family);
        if (lvl < t.level()) return "<red>Needs " + family(family).name() + " Bounty Level " + t.level();
        if (!module.meets(p.getUniqueId(), t.grade(), t.prestige())) {
            return t.prestige() > 0 ? "<red>Needs Prestige " + t.prestige() : "<red>Needs Grade " + t.grade();
        }
        return null;
    }

    FamilyDef family(String id) {
        FamilyDef f = module.cfg().families.get(id);
        return f != null ? f : new FamilyDef(id, id, "<white>", org.bukkit.Material.SKELETON_SKULL);
    }

    boolean start(Player p, String family, int tierN) {
        CombatData d = module.manager().data(p.getUniqueId());
        BountyTier t = tier(tierN);
        if (d == null || t == null || !module.cfg().families.containsKey(family)) return false;
        if (d.bounty != null) {
            Text.send(p, "<red>You already have a bounty open. <gray>Finish it or /bounty cancel.");
            return false;
        }
        String lock = lockReason(p, family, t);
        if (lock != null) {
            Text.send(p, lock);
            return false;
        }
        if (!module.manager().takeCredits(p, t.fee(), "combat:bounty_fee")) {
            Text.send(p, "<red>The contract fee is " + module.manager().credits(t.fee()) + ".");
            return false;
        }
        CombatData.Bounty b = new CombatData.Bounty();
        b.family = family;
        b.tier = tierN;
        b.startedAt = System.currentTimeMillis();
        d.bounty = b;
        module.manager().changed(p);
        FamilyDef f = family(family);
        Text.send(p, "<#ffb43a>Bounty taken: " + f.colored() + " " + t.roman() + "<gray>. Kill " + f.name()
                + " in the hulls to flush out the target (" + t.progress() + " progress).");
        p.playSound(p.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1f, 0.8f);
        return true;
    }

    void cancel(Player p) {
        CombatData d = module.manager().data(p.getUniqueId());
        if (d == null || d.bounty == null) {
            Text.send(p, "<gray>You have no open bounty.");
            return;
        }
        Bosses.Fight f = module.bosses().bountyFight(p.getUniqueId());
        if (f != null) module.bosses().fail(f, "the contract was cancelled");
        d.bounty = null;
        module.manager().changed(p);
        Text.send(p, "<gray>Bounty cancelled. The fee isn't refunded.");
    }

    /** A kill by this player: counts toward an open bounty of that family, and may flush out the target. */
    void onKill(Player p, Monster m) {
        if (m.mob == null || m.hunter != null) return;
        CombatData d = module.manager().data(p.getUniqueId());
        if (d == null || d.bounty == null || d.bounty.summoned || !d.bounty.family.equals(m.family)) return;
        BountyTier t = tier(d.bounty.tier);
        if (t == null) return;
        d.bounty.progress = Math.min(t.progress(), d.bounty.progress + Math.max(1, Math.round(m.mob.bountyXp() * Math.max(1, m.rewardMult))));
        if (d.bounty.progress >= t.progress()) trySummon(p);
        else module.hud(p, "<#ffb43a>Bounty " + family(d.bounty.family).name() + " " + t.roman() + " <gray>" + d.bounty.progress + "/" + t.progress());
    }

    /** Spawns the target next to the hunter if the bar is full and they're in a hall. */
    boolean trySummon(Player p) {
        CombatData d = module.manager().data(p.getUniqueId());
        if (d == null || d.bounty == null || d.bounty.summoned) return false;
        BountyTier t = tier(d.bounty.tier);
        if (t == null || d.bounty.progress < t.progress()) return false;
        ZoneDef z = module.world().zoneAt(p.getLocation());
        if (z == null) {
            Text.send(p, "<#ffb43a>Your bounty target is ready. <gray>Step into an infested hall to flush it out.");
            return false;
        }
        BossDef def = target(d.bounty.family, d.bounty.tier);
        if (def == null) return false;
        CombatWorld.Box b = module.world().hall(z);
        Location at = module.world().randomSpot(Math.max(b.x0() + 1, p.getLocation().getBlockX() - 8), Math.max(b.z0() + 1, p.getLocation().getBlockZ() - 8),
                Math.min(b.x1() - 1, p.getLocation().getBlockX() + 8), Math.min(b.z1() - 1, p.getLocation().getBlockZ() + 8), List.of(p.getLocation()), 4);
        if (at == null) at = p.getLocation().clone();
        Bosses.Fight f = module.bosses().start(Bosses.BOUNTY, def, at, p.getLocation().clone(), 26, 1.0, module.zones().hallBounds(z));
        if (f == null) return false;
        f.hunter = p.getUniqueId();
        f.boss.hunter = p.getUniqueId();
        f.boss.zone = "bounty";
        String family = d.bounty.family;
        int tierN = d.bounty.tier;
        f.onWin = fight -> win(fight, family, tierN);
        f.onFail = fight -> escaped(fight);
        d.bounty.summoned = true;
        module.manager().changed(p);
        p.showTitle(Title.title(Text.mm(def.name()), Text.mm("<gray>Your bounty target has appeared!"),
                Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(400))));
        p.playSound(p.getLocation(), Sound.ENTITY_ELDER_GUARDIAN_CURSE, 0.6f, 1.2f);
        return true;
    }

    private void win(Bosses.Fight f, String family, int tierN) {
        Player p = Bukkit.getPlayer(f.hunter);
        if (p == null) return;
        CombatData d = module.manager().data(p.getUniqueId());
        BountyTier t = tier(tierN);
        if (d == null || t == null) return;
        int before = module.manager().bountyLevel(d, family);
        // Bounty Hunter / Bounty Veteran (Combat skill perks) earn more Bounty XP.
        long bxp = Math.round(t.bountyXp() * dev.spacepunk.prison.api.Perks.multiplier(p.getUniqueId(), dev.spacepunk.prison.api.Perks.BOUNTY_XP));
        d.bountyXp.merge(family, bxp, Long::sum);
        int after = module.manager().bountyLevel(d, family);
        d.bounty = null;
        d.bountiesDone++;
        long credits = CombatManager.between(t.minCredits(), t.maxCredits());
        long tokens = CombatManager.between(t.minTokens(), t.maxTokens());
        module.manager().payCredits(p, credits);
        module.manager().payTokens(p, tokens);
        module.manager().addXp(p, f.def.xp());
        StringBuilder loot = new StringBuilder();
        List<CombatConfig.Loot> lines = module.cfg().bountyLoot.getOrDefault(family, List.of());
        for (Reward r : module.manager().roll(p, lines, module.manager().lootMult(p.getUniqueId()), tierN, 1.0)) {
            r.grant(module.manager(), p);
            loot.append(" <dark_gray>·</dark_gray> <white>").append(r.label());
        }
        module.drillPart(p, module.cfg().partBounty * tierN / 3.0);
        FamilyDef fam = family(family);
        Text.send(p, "<#ffb43a>Bounty complete: " + f.def.name() + " <gray>down in " + f.seconds() + "s. "
                + module.manager().credits(credits) + " <dark_gray>·</dark_gray> " + module.manager().tokens(tokens)
                + " <dark_gray>·</dark_gray> <#ffb43a>+" + bxp + " " + fam.name() + " bounty XP" + loot);
        if (after > before) {
            p.showTitle(Title.title(Text.mm(fam.color() + fam.name().toUpperCase() + " BOUNTY " + after),
                    Text.mm("<gray>+" + Math.round(module.cfg().bountyDamagePerLevel * 100) + "% damage to " + fam.name()),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(2), Duration.ofMillis(500))));
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9f, 1f);
            if (after >= 5) Bukkit.broadcast(Text.mm(Text.PREFIX + "<#ffb43a>" + p.getName() + " reached " + fam.colored() + " Bounty Level " + after + "<gray>!"));
        } else {
            p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.2f);
        }
        if (tierN >= 4) Bukkit.broadcast(Text.mm(Text.PREFIX + "<#ffb43a>" + p.getName() + " collected a tier " + t.roman() + " bounty on " + f.def.name() + "<gray>!"));
        module.manager().changed(p);
        Objectives.report(p, ObjectiveTypes.BOUNTY_COMPLETE, 1, "family:" + family, "tier:" + tierN);
        module.gangProgress(p, "bounties_done", 1);
        Bukkit.getPluginManager().callEvent(new MonsterKilledEvent(p, f.def.id(), family, "bounty", "bounty"));
    }

    private void escaped(Bosses.Fight f) {
        Player p = Bukkit.getPlayer(f.hunter);
        CombatData d = module.manager().data(f.hunter);
        if (d == null || d.bounty == null) return;
        BountyTier t = tier(d.bounty.tier);
        d.bounty.summoned = false;
        d.bounty.progress = t == null ? 0 : t.progress() / 2;
        module.manager().save(f.hunter);
        if (p != null) Text.send(p, "<#ffb43a>Your target escaped! <gray>The contract is still open: kill more to flush it out again.");
    }
}
