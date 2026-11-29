package dev.spacepunk.prison.combat;

import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.WarpService;
import dev.spacepunk.prison.combat.CombatConfig.BossDef;
import dev.spacepunk.prison.combat.CombatConfig.BountyTier;
import dev.spacepunk.prison.combat.CombatConfig.FamilyDef;
import dev.spacepunk.prison.combat.CombatConfig.ItemDef;
import dev.spacepunk.prison.combat.CombatConfig.RaidTier;
import dev.spacepunk.prison.combat.CombatConfig.Recipe;
import dev.spacepunk.prison.combat.CombatConfig.ZoneDef;
import dev.spacepunk.prison.combat.CombatManager.Reward;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Chest menus for every hull terminal: Hull Map, hatches, Override Consoles, Bounty Board, Quartermaster, Raid Airlock, vault. */
final class CombatMenus implements Listener {
    static final class Menu implements InventoryHolder {
        final UUID owner;
        final String kind;
        Inventory inventory;
        final Map<Integer, Consumer<InventoryClickEvent>> actions = new HashMap<>();

        Menu(UUID owner, String kind) {
            this.owner = owner;
            this.kind = kind;
        }

        void set(int slot, ItemStack item, Consumer<InventoryClickEvent> action) {
            inventory.setItem(slot, item);
            if (action != null) actions.put(slot, action);
            else actions.remove(slot);
        }

        @Override public @NotNull Inventory getInventory() { return inventory; }
    }

    private final CombatModule module;

    CombatMenus(CombatModule module) { this.module = module; }

    private CombatManager m() { return module.manager(); }

    private CombatConfig cfg() { return module.cfg(); }

    private Menu menu(Player p, String kind, int rows, String title) {
        Menu menu = new Menu(p.getUniqueId(), kind);
        menu.inventory = Bukkit.createInventory(menu, rows * 9, Text.mm(title));
        ItemStack filler = icon(Material.GRAY_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < rows * 9; i++) menu.inventory.setItem(i, filler);
        return menu;
    }

    static ItemStack icon(Material mat, String name, List<String> lore) {
        ItemStack it = new ItemStack(mat);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Text.item(name));
        meta.lore(Text.lore(lore));
        meta.addItemFlags(ItemFlag.values());
        it.setItemMeta(meta);
        return it;
    }

    private static void click(Player p) { p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.2f); }

    private static void deny(Player p) { p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.6f, 1f); }

    // ------------------------------------------------------------------ routing

    /** A terminal in the world was used. */
    void terminal(Player p, String tag) {
        String[] parts = tag.split(":", 2);
        String arg = parts.length > 1 ? parts[1] : null;
        switch (parts[0]) {
            case "map" -> map(p, null);
            case "hatch" -> map(p, cfg().zones.get(arg));
            case "bounty" -> bounty(p);
            case "quartermaster" -> quartermaster(p);
            case "raid" -> raid(p);
            case "stats" -> stats(p);
            case "exit" -> Services.find(WarpService.class).ifPresent(w -> w.sendToHub(p));
            case "console" -> console(p, cfg().zones.get(arg));
            case "arena_exit" -> {
                ZoneDef z = cfg().zones.get(arg);
                if (z != null) p.teleportAsync(module.world().airlockSpawn(z));
            }
            case "vault" -> vault(p);
            case "raid_exit" -> {
                if (module.raids().runOf(p.getUniqueId()) != null) module.raids().leave(p);
                else module.toDock(p);
            }
            default -> { }
        }
    }

    void open(Player p, String kind) {
        switch (kind) {
            case "bounty" -> bounty(p);
            case "quartermaster", "qm" -> quartermaster(p);
            case "raid" -> raid(p);
            case "stats" -> stats(p);
            case "vault" -> vault(p);
            default -> map(p, null);
        }
    }

    // ------------------------------------------------------------------ hull map / hatches

    void map(Player p, ZoneDef from) {
        Menu menu = menu(p, "map", 4, from == null ? "<#e05a3a>Hull Map" : from.name() + " <dark_gray>hatch");
        int slot = 10;
        for (ZoneDef z : cfg().zones.values()) {
            String lock = module.zoneLock(p, z);
            BossDef boss = z.boss() == null ? null : cfg().bosses.get(z.boss());
            List<String> lore = new ArrayList<>();
            lore.add("<#8a8070><i>" + z.description());
            lore.add("");
            lore.add("<gray>Needs: <white>" + module.requirement(z));
            lore.add("<gray>Pays like Grade <white>" + (z.fixedGrade() > 0 ? z.fixedGrade() : z.grade() + "-" + z.maxGrade()));
            List<String> mobNames = new ArrayList<>();
            for (String id : z.mobs().keySet()) {
                var def = cfg().mobs.get(id);
                if (def != null) mobNames.add(cfg().families.getOrDefault(def.family(), new FamilyDef("", "", "<white>", Material.STONE)).color() + def.name());
            }
            lore.add("<gray>Threats: " + String.join("<gray>, ", mobNames));
            if (boss != null) lore.add("<gray>Boss: " + boss.name());
            int players = 0;
            for (Player o : module.world().world() == null ? List.<Player>of() : module.world().world().getPlayers()) {
                if (module.world().hall(z).contains(o.getLocation(), 0)) players++;
            }
            lore.add("<gray>Fighters inside: <white>" + players);
            lore.add("");
            lore.add(lock != null ? lock : "<yellow>Click: go to the airlock");
            if (lock == null && boss != null) lore.add("<yellow>Shift-click: go to the boss arena");
            menu.set(slot++, icon(lock == null ? Material.IRON_SWORD : Material.BARRIER, z.name(), lore), e -> {
                if (module.zoneLock(p, z) != null) {
                    deny(p);
                    return;
                }
                click(p);
                p.closeInventory();
                if (e.isShiftClick() && boss != null) module.toArena(p, z);
                else module.toZone(p, z);
            });
        }
        menu.set(31, icon(Material.ENDER_EYE, cfg().dockName, List.of("<gray>Back to the Salvage Dock")), e -> {
            click(p);
            p.closeInventory();
            module.toDock(p);
        });
        p.openInventory(menu.inventory);
    }

    // ------------------------------------------------------------------ Override Console

    void console(Player p, ZoneDef z) {
        if (z == null) return;
        BossDef boss = z.boss() == null ? null : cfg().bosses.get(z.boss());
        if (boss == null) return;
        Menu menu = menu(p, "console", 3, "<#ff5a3c>Override Console");
        Bosses.Fight active = module.bosses().fightInArena(z.id());
        List<String> info = new ArrayList<>();
        info.add("<gray>Health: <white>" + dev.spacepunk.prison.util.Numbers.shortFormat(Math.round(boss.health()))
                + " <gray>(+" + Math.round(boss.hpPerPlayer() * 100) + "% per extra fighter)");
        info.add("<gray>Time limit: <white>" + boss.timeLimit() / 60 + ":" + String.format("%02d", boss.timeLimit() % 60));
        info.add("<gray>Abilities: <white>" + String.join(", ", boss.abilities().keySet()));
        info.add("");
        info.add("<gray>Everyone who deals " + Math.round(boss.minContribution() * 100) + "%+ of the damage gets paid");
        info.add("<gray>and rolls loot. Top damage rolls twice.");
        if (active != null) info.add("<red>Active now: " + Math.round(active.boss.hpShare() * 100) + "% health left");
        menu.set(4, icon(Material.WITHER_SKELETON_SKULL, boss.name(), info), null);
        int chips = module.countItem(p, z.chip());
        menu.set(11, icon(Material.PAPER, "<#ffb43a>Insert Override Chip", List.of(
                "<gray>Uses 1 " + module.items().name(z.chip()),
                "<gray>You have: <white>" + chips,
                "", chips > 0 ? "<yellow>Click to summon" : "<red>Monsters in the " + z.name() + " <red>drop these")), e -> {
            p.closeInventory();
            module.summonBoss(p, z, true);
        });
        long cost = module.summonCost(p, z);
        if (cost > 0) {
            menu.set(15, icon(Material.GOLD_INGOT, "<#ffd23f>Override by force", List.of(
                    "<gray>Costs " + m().credits(cost), "", "<yellow>Click to summon")), e -> {
                p.closeInventory();
                module.summonBoss(p, z, false);
            });
        }
        menu.set(22, icon(Material.RECOVERY_COMPASS, "<#ffb43a>Hatch", List.of("<gray>Back to the airlock")), e -> {
            p.closeInventory();
            p.teleportAsync(module.world().airlockSpawn(z));
        });
        p.openInventory(menu.inventory);
    }

    // ------------------------------------------------------------------ Bounty Board

    void bounty(Player p) {
        CombatData d = m().data(p.getUniqueId());
        if (d == null) return;
        Menu menu = menu(p, "bounty", 5, "<#ffb43a>Bounty Board");
        int row = 0;
        for (FamilyDef f : cfg().families.values()) {
            int base = 9 + row * 9;
            int lvl = m().bountyLevel(d, f.id());
            long next = m().nextBountyXp(d, f.id());
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Bounty Level: <white>" + lvl);
            lore.add("<gray>Experience: <white>" + d.bountyXp(f.id()) + (next > 0 ? "<gray>/" + next : " <gray>(max)"));
            lore.add("<gray>vs " + f.name() + ": <white>+" + Math.round(lvl * cfg().bountyDamagePerLevel * 100) + "% damage, -"
                    + Math.round(Math.min(0.3, lvl * cfg().bountyResistPerLevel) * 100) + "% taken");
            menu.set(base + 1, icon(f.icon(), f.colored() + " bounties", lore), null);
            int col = 3;
            for (BountyTier t : cfg().bountyTiers) {
                if (col > 7) break;
                BossDef target = module.bounties().target(f.id(), t.tier());
                String lock = module.bounties().lockReason(p, f.id(), t);
                List<String> tl = new ArrayList<>();
                tl.add("<gray>Target: " + (target == null ? "?" : target.name()));
                tl.add("<gray>Fee: <white>" + m().credits(t.fee()));
                tl.add("<gray>Progress to flush it out: <white>" + t.progress());
                tl.add("<gray>Reward: <white>" + m().credits(t.minCredits()) + "-" + m().credits(t.maxCredits()) + "<gray>, "
                        + t.minTokens() + "-" + t.maxTokens() + " Tokens, <#ffb43a>" + t.bountyXp() + " bounty XP");
                tl.add("");
                tl.add(lock != null ? lock : d.bounty != null ? "<gray>Finish your open bounty first" : "<yellow>Click to take the contract");
                Material mat = lock != null ? Material.GRAY_DYE : switch (t.tier()) {
                    case 1 -> Material.LIME_DYE;
                    case 2 -> Material.YELLOW_DYE;
                    case 3 -> Material.ORANGE_DYE;
                    case 4 -> Material.RED_DYE;
                    default -> Material.PURPLE_DYE;
                };
                menu.set(base + col++, icon(mat, f.color() + f.name() + " " + t.roman(), tl), e -> {
                    if (module.bounties().start(p, f.id(), t.tier())) {
                        click(p);
                        p.closeInventory();
                    } else deny(p);
                });
            }
            row++;
            if (row >= 3) break;
        }
        if (d.bounty != null) {
            BountyTier t = module.bounties().tier(d.bounty.tier);
            FamilyDef f = module.bounties().family(d.bounty.family);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Progress: <white>" + d.bounty.progress + "/" + (t == null ? "?" : t.progress()));
            lore.add(d.bounty.summoned ? "<red>The target is hunting you!" : "<gray>Kill " + f.name() + " in the hulls");
            lore.add("");
            boolean ready = t != null && d.bounty.progress >= t.progress() && !d.bounty.summoned;
            if (ready) lore.add("<yellow>Click: flush it out (stand in a hall)");
            lore.add("<red>Shift-click: cancel (no refund)");
            menu.set(40, icon(Material.TARGET, "<#ffb43a>Open bounty: " + f.colored() + " " + (t == null ? "" : t.roman()), lore), e -> {
                if (e.isShiftClick()) {
                    module.bounties().cancel(p);
                    p.closeInventory();
                } else if (ready) {
                    p.closeInventory();
                    module.bounties().trySummon(p);
                }
            });
        } else {
            menu.set(40, icon(Material.BOOK, "<#ffb43a>How bounties work", List.of(
                    "<gray>1. Take a contract on a threat family.",
                    "<gray>2. Kill that family anywhere in the hulls.",
                    "<gray>3. When the bar fills, the target spawns",
                    "<gray>   next to you. Only you can fight it.",
                    "<gray>4. Kill it before the timer for big rewards",
                    "<gray>   and Bounty experience for that family.")), null);
        }
        p.openInventory(menu.inventory);
    }

    // ------------------------------------------------------------------ Quartermaster

    void quartermaster(Player p) {
        CombatData d = m().data(p.getUniqueId());
        if (d == null) return;
        Menu menu = menu(p, "quartermaster", 6, "<#9aa4b0>Quartermaster");
        int slot = 10;
        for (Recipe r : cfg().recipes.values()) {
            if (slot == 17 || slot == 26 || slot == 35) slot += 2;
            if (slot > 43) break;
            ItemStack preview = previewOf(r);
            if (preview == null) continue;
            List<String> lore = new ArrayList<>();
            boolean claimed = r.freeOnce() && Boolean.TRUE.equals(d.claimed.get(r.id()));
            long cost = r.credits();
            if (r.freeOnce()) lore.add(claimed ? "<gray>Already claimed" : "<#6fd35a>Free, once");
            else if (cost > 0) lore.add("<gray>Cost: <white>" + m().credits(cost));
            for (var need : r.items().entrySet()) {
                int have = module.countItem(p, need.getKey());
                lore.add((have >= need.getValue() ? "<#6fd35a>" : "<red>") + need.getValue() + "x " + "<gray>" + Text.MM.stripTags(module.items().name(need.getKey()))
                        + " <dark_gray>(" + have + ")");
            }
            if (r.combatLevel() > 0) lore.add((d.level >= r.combatLevel() ? "<gray>" : "<red>") + "Needs Combat Rating " + r.combatLevel());
            if (r.prestige() > 0) lore.add("<gray>Needs Prestige " + r.prestige());
            if (r.amount() > 1) lore.add("<gray>Makes <white>" + r.amount());
            lore.add("");
            lore.add(r.eachPiece() ? "<yellow>Click: pick a piece (each piece costs this)" : "<yellow>Click to craft");
            ItemMeta meta = preview.getItemMeta();
            List<net.kyori.adventure.text.Component> l = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
            l.add(Text.item(""));
            l.addAll(Text.lore(lore));
            meta.lore(l);
            preview.setItemMeta(meta);
            menu.set(slot++, preview, e -> {
                if (r.eachPiece()) pieces(p, r);
                else craft(p, r, null);
            });
        }
        long value = sellValue(p);
        menu.set(49, icon(Material.EMERALD, "<#6fd35a>Sell salvage", List.of(
                "<gray>Sells every combat salvage item in your", "<gray>inventory (not chips or consumables).",
                "<gray>Worth: <white>" + m().credits(value), "", "<yellow>Click to sell")), e -> {
            long got = sellAll(p);
            if (got > 0) {
                Text.send(p, "<gray>Sold salvage for " + m().credits(got) + ".");
                p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
            } else deny(p);
            quartermaster(p);
        });
        if (dev.spacepunk.prison.api.Services.find(dev.spacepunk.prison.api.MeleeService.class).isPresent()) {
            menu.set(51, icon(Material.SMITHING_TABLE, "<#ffb43a>Armory", List.of(
                    "<gray>Upgrade melee weapons to <white>Mk V</white>,", "<gray>retune their hidden quirks and craft",
                    "<gray>street weapons.", "", "<yellow>Click to open <dark_gray>(/armory)")), e -> p.performCommand("armory"));
        }
        p.openInventory(menu.inventory);
    }

    private ItemStack previewOf(Recipe r) {
        String[] parts = r.result().split(":");
        if (parts[0].equals("plating") && parts.length > 1) return module.items().plating(parts[1], "chest");
        return module.items().create(r.result(), r.amount());
    }

    private void pieces(Player p, Recipe r) {
        String[] parts = r.result().split(":");
        if (parts.length < 2) return;
        Menu menu = menu(p, "pieces", 3, "<#9aa4b0>Pick a piece");
        int slot = 10;
        for (String piece : CombatItems.PLATING_SLOTS) {
            ItemStack it = module.items().plating(parts[1], piece);
            if (it == null) continue;
            menu.set(slot, it, e -> craft(p, r, piece));
            slot += 2;
        }
        menu.set(22, icon(Material.ARROW, "<gray>Back", List.of()), e -> quartermaster(p));
        p.openInventory(menu.inventory);
    }

    private void craft(Player p, Recipe r, String piece) {
        CombatData d = m().data(p.getUniqueId());
        if (d == null) return;
        if (r.freeOnce() && Boolean.TRUE.equals(d.claimed.get(r.id()))) {
            deny(p);
            Text.send(p, "<gray>You already claimed that.");
            return;
        }
        if (d.level < r.combatLevel() || m().prestige(p.getUniqueId()) < r.prestige()) {
            deny(p);
            Text.send(p, "<red>You don't meet the requirements.");
            return;
        }
        for (var need : r.items().entrySet()) {
            if (module.countItem(p, need.getKey()) < need.getValue()) {
                deny(p);
                Text.send(p, "<red>You're missing salvage for that.");
                return;
            }
        }
        if (r.credits() > 0 && m().balance(p) < r.credits()) {
            deny(p);
            Text.send(p, "<red>That costs " + m().credits(r.credits()) + ".");
            return;
        }
        if (r.credits() > 0 && !m().takeCredits(p, r.credits(), "combat:quartermaster")) return;
        for (var need : r.items().entrySet()) module.takeItem(p, need.getKey(), need.getValue());
        String result = piece != null ? r.result() + ":" + piece : r.result();
        ItemStack it = module.items().create(result, r.amount());
        if (it == null) return;
        m().give(p, it);
        if (r.freeOnce()) d.claimed.put(r.id(), true);
        m().changed(p);
        p.playSound(p.getLocation(), Sound.BLOCK_SMITHING_TABLE_USE, 1f, 1f);
        var name = it.getItemMeta().displayName();
        p.sendMessage(Text.mm(Text.PREFIX + "<gray>The Quartermaster hands you " + (r.amount() > 1 ? r.amount() + "x " : ""))
                .append(name == null ? Text.mm("<white>your order") : name));
        quartermaster(p);
    }

    long sellValue(Player p) {
        long total = 0;
        double scale = m().gradeScale(m().grade(p.getUniqueId()));
        for (ItemStack it : p.getInventory().getStorageContents()) {
            String id = module.items().itemId(it);
            ItemDef def = id == null ? null : cfg().items.get(id);
            if (def != null && def.sell() > 0) total += Math.round(def.sell() * scale) * it.getAmount();
        }
        return total;
    }

    long sellAll(Player p) {
        long total = 0;
        double scale = m().gradeScale(m().grade(p.getUniqueId()));
        ItemStack[] contents = p.getInventory().getStorageContents();
        for (int i = 0; i < contents.length; i++) {
            String id = module.items().itemId(contents[i]);
            ItemDef def = id == null ? null : cfg().items.get(id);
            if (def == null || def.sell() <= 0) continue;
            total += Math.round(def.sell() * scale) * contents[i].getAmount();
            contents[i] = null;
        }
        p.getInventory().setStorageContents(contents);
        m().payCredits(p, total);
        return total;
    }

    // ------------------------------------------------------------------ Raid Airlock

    void raid(Player p) {
        Menu menu = menu(p, "raid", 4, "<#ff5a3c>Raid Airlock");
        Raids.Party party = module.raids().party(p.getUniqueId());
        int slot = 11;
        for (RaidTier t : cfg().raidTiers.values()) {
            BossDef boss = cfg().bosses.get(t.boss());
            boolean ok = module.meets(p.getUniqueId(), t.grade(), t.prestige());
            List<String> lore = new ArrayList<>(List.of(
                    "<gray>Needs: <white>" + (t.prestige() > 0 ? "Prestige " + t.prestige() : "Grade " + t.grade()),
                    "<gray>Entry: <white>" + m().credits(t.fee()) + " <gray>each",
                    "<gray>3 rooms x " + t.waves() + " waves, then " + (boss == null ? "a boss" : boss.name()),
                    "<gray>Time limit: <white>" + t.timeLimit() / 60 + " min",
                    "<gray>Clear pay: <white>" + m().credits(t.minCredits()) + "-" + m().credits(t.maxCredits()),
                    "<gray>Vault rolls: <white>" + t.vaultRolls() + " <gray>+ rank bonus",
                    ""));
            List<Records.Clear> best = module.records().raids(t.id());
            if (!best.isEmpty()) lore.add("<gray>Record: <white>" + Raids.clock(best.get(0).seconds) + " <gray>" + String.join(", ", best.get(0).names));
            lore.add(ok ? "<yellow>Click: start with your party" : "<red>Locked");
            menu.set(slot, icon(ok ? Material.IRON_DOOR : Material.BARRIER, t.name() + " <gray>Derelict Run", lore), e -> {
                p.closeInventory();
                module.raids().start(p, t.id());
            });
            slot += 2;
        }
        List<String> pl = new ArrayList<>();
        if (party == null) pl.add("<gray>Solo (start alone, or /raid invite <player>)");
        else for (UUID id : party.members) {
            Player o = Bukkit.getPlayer(id);
            pl.add((id.equals(party.leader) ? "<#ffd23f>★ " : "<gray>· ") + "<white>" + (o == null ? "offline" : o.getName()));
        }
        pl.add("");
        pl.add("<gray>/raid invite <player> · /raid accept");
        pl.add("<gray>/raid leave · /raid kick <player>");
        menu.set(29, icon(Material.PLAYER_HEAD, "<#ff5a3c>Your party", pl), null);
        menu.set(33, icon(Material.BOOK, "<#ff5a3c>How the Derelict Run works", List.of(
                "<gray>Everyone pays their own entry.",
                "<gray>Doors seal behind you. Clear every wave.",
                "<gray>Knockouts spend a shared life; run out",
                "<gray>and the run fails.",
                "<gray>Each run rolls a modifier (more loot).",
                "<gray>Faster clears with no knockouts rank higher",
                "<gray>and add vault rolls.")), null);
        p.openInventory(menu.inventory);
    }

    // ------------------------------------------------------------------ vault

    void vault(Player p) {
        List<Reward> loot = module.raids().vaultOf(p.getUniqueId());
        if (loot == null) {
            Text.send(p, "<gray>The vault is sealed. Clear a Derelict Run to open it.");
            return;
        }
        Menu menu = menu(p, "vault", 4, "<#ffd23f>Salvage Vault");
        int slot = 0;
        for (Reward r : new ArrayList<>(loot)) {
            if (slot >= 27) break;
            ItemStack show = r.item() != null ? r.item().clone() : icon(Material.SUNFLOWER, "<#ffd23f>" + r.label(), List.of("<gray>Click to claim"));
            menu.set(slot++, show, e -> {
                if (!loot.remove(r)) return;
                r.grant(m(), p);
                p.playSound(p.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.8f, 1.1f);
                vault(p);
            });
        }
        menu.set(31, icon(Material.CHEST, "<#ffd23f>Claim everything", List.of("<gray>" + loot.size() + " left")), e -> {
            for (Reward r : new ArrayList<>(loot)) {
                loot.remove(r);
                r.grant(m(), p);
            }
            p.playSound(p.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.8f, 1f);
            p.closeInventory();
        });
        p.openInventory(menu.inventory);
    }

    void closeVault(Player p) {
        if (p.getOpenInventory().getTopInventory().getHolder() instanceof Menu m && "vault".equals(m.kind)) p.closeInventory();
    }

    // ------------------------------------------------------------------ stats

    void stats(Player p) {
        CombatData d = m().data(p.getUniqueId());
        if (d == null) return;
        Menu menu = menu(p, "stats", 3, "<#6fb7ff>Service Record");
        long need = m().xpToNext(d.level);
        menu.set(10, icon(Material.IRON_SWORD, "<#ff5a3c>Combat Rating " + d.level, List.of(
                d.level >= cfg().maxLevel ? "<gray>Max level" : "<gray>XP: <white>" + d.xp + "/" + need,
                "<gray>Damage to monsters: <white>+" + Math.round((d.level - 1) * cfg().damagePerLevel * 100) + "%",
                "<gray>Damage taken: <white>-" + Math.round(Math.min(cfg().maxResist, (d.level - 1) * cfg().resistPerLevel) * 100) + "%",
                "<gray>Hull Plating worn: <white>-" + Math.round(module.items().platingResist(p) * 100) + "%")), null);
        menu.set(12, icon(Material.SKELETON_SKULL, "<#ff5a3c>Kills", List.of(
                "<gray>Monsters: <white>" + d.kills, "<gray>Elites: <white>" + d.eliteKills,
                "<gray>Bosses: <white>" + d.bossKills, "<gray>Knockouts taken: <white>" + d.knockouts)), null);
        List<String> b = new ArrayList<>();
        for (FamilyDef f : cfg().families.values()) b.add(f.colored() + "<gray>: level <white>" + m().bountyLevel(d, f.id()) + " <gray>(" + d.bountyXp(f.id()) + " XP)");
        b.add("<gray>Bounties done: <white>" + d.bountiesDone);
        menu.set(14, icon(Material.TARGET, "<#ffb43a>Bounty Levels", b), null);
        List<String> r = new ArrayList<>();
        r.add("<gray>Clears: <white>" + d.raidsCleared);
        for (RaidTier t : cfg().raidTiers.values()) {
            Integer best = d.bestRaid.get(t.id());
            r.add(t.name() + "<gray>: " + (best == null ? "-" : "<white>" + Raids.clock(best)));
        }
        menu.set(16, icon(Material.IRON_DOOR, "<#ffd23f>Derelict Runs", r), null);
        p.openInventory(menu.inventory);
    }

    // ------------------------------------------------------------------ events

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Menu menu)) return;
        e.setCancelled(true);
        if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()) return;
        Consumer<InventoryClickEvent> a = menu.actions.get(e.getSlot());
        if (a != null) a.accept(e);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Menu) e.setCancelled(true);
    }

    void closeAll() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof Menu) p.closeInventory();
        }
    }
}
