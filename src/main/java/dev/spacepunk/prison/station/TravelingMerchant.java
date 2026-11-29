package dev.spacepunk.prison.station;

import dev.spacepunk.prison.api.Currency;
import dev.spacepunk.prison.api.EconomyService;
import dev.spacepunk.prison.api.ProgressionService;
import dev.spacepunk.prison.api.ScrapService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.WorkshopService;
import dev.spacepunk.prison.util.Numbers;
import dev.spacepunk.prison.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.WanderingTrader;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Transformation;
import org.jetbrains.annotations.NotNull;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * The traveling merchant: docks at the Rustbucket stall in the Shuttle Bay on a fixed schedule (stay, then away),
 * with a new handful of offers from the station.yml pool every visit and one of them marked down as the deal.
 *
 * The schedule is pure arithmetic on the clock (visit = (now - epoch) / (stay + away)), so restarts never lose or
 * repeat a visit and every server shows the same stock. Stock limits are per player per visit and kept in
 * station-data.yml. Admins can force an arrival or departure with /stationadmin merchant.
 */
final class TravelingMerchant implements Listener {
    static final String TAG = "spacepunk_merchant";
    private static final long MINUTE = 60_000L;

    /** One possible offer, from merchant.pool in station.yml. */
    record Offer(String id, String name, Material icon, List<String> lore, Currency currency, long amount,
                 double rankupPercent, long min, int stock, int weight, int minGrade, int minPrestige, List<String> gives) {}

    /** A visit: index (seeds the stock), whether docked now, and when that changes. */
    record State(long visit, boolean docked, long changesAt) {}

    private final StationModule module;
    private Location npcSpot, statusSpot;
    private WanderingTrader npc;
    private TextDisplay status;
    private boolean lastDocked;
    private long lastVisit = Long.MIN_VALUE;

    TravelingMerchant(StationModule module) { this.module = module; }

    private ConfigurationSection cfg() {
        ConfigurationSection s = module.config().getConfigurationSection("merchant");
        return s == null ? new YamlConfiguration() : s;
    }

    private YamlConfiguration data() { return module.data(); }

    boolean enabled() { return cfg().getBoolean("enabled", true); }

    // ------------------------------------------------------------------ schedule

    private long stayMs() { return Math.max(1, cfg().getLong("stay-minutes", 180)) * MINUTE; }
    private long awayMs() { return Math.max(0, cfg().getLong("away-minutes", 60)) * MINUTE; }

    State state() {
        long now = System.currentTimeMillis();
        // An admin override wins until it runs out.
        long until = data().getLong("merchant.override.until", 0);
        if (until > now) {
            return new State(data().getLong("merchant.override.visit"), data().getBoolean("merchant.override.docked"), until);
        }
        long cycle = stayMs() + awayMs();
        long t = now - cfg().getLong("epoch-ms", 0);
        long visit = Math.floorDiv(t, cycle);
        long into = Math.floorMod(t, cycle);
        long start = now - into;
        boolean docked = into < stayMs();
        return new State(visit, docked, docked ? start + stayMs() : start + cycle);
    }

    /** Admin: dock now with fresh stock (for stay minutes), or leave now (until the next scheduled visit). */
    void force(boolean dock) {
        State s = state();
        long now = System.currentTimeMillis();
        data().set("merchant.override.visit", dock ? s.visit() + 1_000_000L + (now / MINUTE) : s.visit());
        data().set("merchant.override.docked", dock);
        long scheduledNext = s.docked() ? s.changesAt() + awayMs() : s.changesAt();
        data().set("merchant.override.until", dock ? now + stayMs() : Math.max(now + MINUTE, scheduledNext));
        module.saveData();
        tick();
    }

    // ------------------------------------------------------------------ stock

    List<Offer> pool() {
        List<Offer> out = new ArrayList<>();
        ConfigurationSection pool = cfg().getConfigurationSection("pool");
        if (pool == null) return out;
        for (String id : pool.getKeys(false)) {
            ConfigurationSection s = pool.getConfigurationSection(id);
            if (s == null) continue;
            Material icon = Material.matchMaterial(s.getString("icon", "CHEST"));
            ConfigurationSection cost = s.getConfigurationSection("cost");
            Currency cur;
            try {
                cur = Currency.valueOf(cost == null ? "CREDITS" : cost.getString("currency", "CREDITS").toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                module.plugin().getLogger().warning("[station] merchant offer " + id + " has an unknown currency");
                continue;
            }
            out.add(new Offer(id, s.getString("name", id), icon == null || !icon.isItem() ? Material.CHEST : icon,
                    s.getStringList("lore"), cur,
                    cost == null ? 0 : cost.getLong("amount", 0), cost == null ? 0 : cost.getDouble("rankup-percent", 0),
                    cost == null ? 0 : cost.getLong("min", 0),
                    Math.max(1, s.getInt("stock", 1)), Math.max(0, s.getInt("weight", 1)),
                    s.getInt("min-grade", 0), s.getInt("min-prestige", 0), s.getStringList("give")));
        }
        return out;
    }

    /** This visit's offers, in shelf order. The same visit always rolls the same stock. */
    List<Offer> stock(long visit) {
        List<Offer> pool = new ArrayList<>(pool());
        Random rng = new Random(visit * 0x9E3779B97F4A7C15L + cfg().getLong("seed", 1));
        int n = Math.max(1, Math.min(7, cfg().getInt("offers-per-visit", 6)));
        List<Offer> out = new ArrayList<>();
        while (out.size() < n && !pool.isEmpty()) {
            int total = 0;
            for (Offer o : pool) total += o.weight();
            if (total <= 0) break;
            int roll = rng.nextInt(total);
            for (int i = 0; i < pool.size(); i++) {
                roll -= pool.get(i).weight();
                if (roll < 0) { out.add(pool.remove(i)); break; }
            }
        }
        return out;
    }

    /** The offer marked down this visit. */
    String dealOf(long visit, List<Offer> stock) {
        if (stock.isEmpty()) return "";
        return stock.get((int) Math.floorMod(visit * 31 + 7, (long) stock.size())).id();
    }

    /** What this offer costs this player right now (rank-up-scaled prices follow their grade). */
    long price(Player p, Offer o, boolean deal) {
        double base = o.amount();
        if (o.rankupPercent() > 0) {
            long ref = Services.find(ProgressionService.class).map(ps -> ps.nextGradeCost(p.getUniqueId())).orElse(-1L);
            if (ref <= 0) ref = cfg().getLong("max-grade-reference", 25_000_000L);
            base = Math.max(o.min(), ref * o.rankupPercent() / 100.0);
        }
        if (deal) base *= 1 - Math.max(0, Math.min(0.9, cfg().getDouble("deal-discount", 0.3)));
        return round(Math.max(1, (long) Math.ceil(base)));
    }

    /** Rounds to two significant figures so prices read like a shop's, not a spreadsheet's. */
    static long round(long v) {
        if (v < 100) return v;
        long mag = 1;
        while (v / mag >= 100) mag *= 10;
        return Math.round((double) v / mag) * mag;
    }

    private int bought(long visit, UUID player, String offer) {
        return data().getInt("merchant.bought." + visit + "." + player + "." + offer, 0);
    }

    private String lockReason(Player p, Offer o) {
        var ps = Services.find(ProgressionService.class);
        int grade = ps.map(s -> s.grade(p.getUniqueId())).orElse(1);
        int prestige = ps.map(s -> s.prestige(p.getUniqueId())).orElse(0);
        if (prestige < o.minPrestige()) return "Requires Prestige " + o.minPrestige();
        if (prestige == 0 && grade < o.minGrade()) return "Requires Grade " + o.minGrade();
        for (String g : o.gives()) {
            String type = g.split(":", 2)[0].toLowerCase(Locale.ROOT);
            if (type.equals("part") && Services.find(ScrapService.class).isEmpty()) return "Not available";
            if (type.equals("good") && Services.find(WorkshopService.class).isEmpty()) return "Not available";
        }
        return null;
    }

    // ------------------------------------------------------------------ menu

    private static final class Holder implements InventoryHolder {
        Inventory inventory;
        long visit;
        final Map<Integer, String> slots = new HashMap<>();
        @Override public @NotNull Inventory getInventory() { return inventory; }
    }

    private String npcName() { return cfg().getString("name", "<#e0b354>Juno Vex"); }

    void open(Player p) {
        if (!enabled()) { Text.send(p, "<gray>The merchant's berth is closed."); return; }
        State s = state();
        if (!s.docked()) {
            Text.send(p, "<gray>The Rustbucket is out on a run. It docks again in <white>"
                    + shortDuration(s.changesAt() - System.currentTimeMillis()) + "<gray>.");
            return;
        }
        List<Offer> stock = stock(s.visit());
        String deal = dealOf(s.visit(), stock);
        Holder h = new Holder();
        h.visit = s.visit();
        Inventory inv = Bukkit.createInventory(h, 36, Text.mm("<dark_gray>The Rustbucket · traveling merchant"));
        h.inventory = inv;
        ItemStack pane = icon(Material.GRAY_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < 36; i++) inv.setItem(i, pane);
        inv.setItem(4, icon(Material.CLOCK, npcName(), List.of(
                "<gray>" + cfg().getString("greeting", "Fresh off the freight lanes. Don't ask where."),
                "",
                "<gray>Leaves in <white>" + shortDuration(s.changesAt() - System.currentTimeMillis()),
                "<gray>New stock every visit. Limits are per visit.")));
        int[] shelf = {19, 20, 21, 22, 23, 24, 25};
        int start = (shelf.length - stock.size()) / 2;
        EconomyService eco = Services.find(EconomyService.class).orElse(null);
        for (int i = 0; i < stock.size(); i++) {
            Offer o = stock.get(i);
            boolean isDeal = o.id().equals(deal);
            long price = price(p, o, isDeal);
            int left = o.stock() - bought(s.visit(), p.getUniqueId(), o.id());
            String lock = lockReason(p, o);
            List<String> lore = new ArrayList<>(o.lore());
            lore.add("");
            if (isDeal) lore.add("<#7fd65a><bold>DEAL OF THE VISIT</bold> <gray>-"
                    + Math.round(cfg().getDouble("deal-discount", 0.3) * 100) + "%");
            lore.add("<gray>Price: " + (eco == null ? Numbers.shortFormat(price) + " " + o.currency() : eco.format(o.currency(), price)));
            lore.add("<gray>Stock: <white>" + Math.max(0, left) + "<gray>/" + o.stock() + " this visit");
            lore.add("");
            if (lock != null) lore.add("<red>" + lock);
            else if (left <= 0) lore.add("<red>Sold out for you this visit");
            else if (eco != null && eco.balance(p.getUniqueId(), o.currency()) < price) lore.add("<red>You can't afford this");
            else lore.add("<green>Click to buy");
            ItemStack it = icon(lock != null || left <= 0 ? Material.BARRIER : o.icon(), (isDeal ? "<#7fd65a>✦ " : "") + o.name(), lore);
            if (isDeal) {
                ItemMeta m = it.getItemMeta();
                m.setEnchantmentGlintOverride(true);
                it.setItemMeta(m);
            }
            inv.setItem(shelf[start + i], it);
            h.slots.put(shelf[start + i], o.id());
        }
        p.openInventory(inv);
        p.playSound(p.getLocation(), Sound.ENTITY_WANDERING_TRADER_YES, 0.6f, 0.9f);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Holder h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p) || e.getClickedInventory() != e.getInventory()) return;
        String id = h.slots.get(e.getRawSlot());
        if (id == null) return;
        buy(p, h.visit, id);
        open(p);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder() instanceof Holder) e.setCancelled(true);
    }

    private void buy(Player p, long visit, String id) {
        State s = state();
        if (!s.docked() || s.visit() != visit) { Text.send(p, "<red>The merchant has moved on."); return; }
        List<Offer> stock = stock(visit);
        Offer o = stock.stream().filter(x -> x.id().equals(id)).findFirst().orElse(null);
        if (o == null) return;
        String lock = lockReason(p, o);
        if (lock != null) { fail(p, lock + "."); return; }
        int have = bought(visit, p.getUniqueId(), id);
        if (have >= o.stock()) { fail(p, "You've bought all of those this visit."); return; }
        EconomyService eco = Services.find(EconomyService.class).orElse(null);
        if (eco == null) return;
        long price = price(p, o, id.equals(dealOf(visit, stock)));
        if (!eco.take(p.getUniqueId(), o.currency(), price, "merchant:buy")) {
            fail(p, "You need " + eco.format(o.currency(), price) + "<red>.");
            return;
        }
        data().set("merchant.bought." + visit + "." + p.getUniqueId() + "." + id, have + 1);
        module.saveData();
        for (String g : o.gives()) give(p, g);
        p.playSound(p.getLocation(), Sound.ENTITY_WANDERING_TRADER_TRADE, 0.8f, 1f);
        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.6f, 1.4f);
        Text.send(p, "<gray>Bought " + o.name() + " <gray>for " + eco.format(o.currency(), price) + "<gray>.");
        module.plugin().getLogger().info("[station] merchant: " + p.getName() + " bought " + id + " for " + price + " " + o.currency());
    }

    private static void fail(Player p, String msg) {
        Text.send(p, "<red>" + msg);
        p.playSound(p.getLocation(), Sound.ENTITY_WANDERING_TRADER_NO, 0.6f, 1f);
    }

    /**
     * Hands over one "give" line: tokens:N, shards:N, credits:N, part:ID:STATE:N (scrap part), good:ID:N (workshop
     * good item) or console:COMMAND (run by the console, {player} replaced).
     */
    private void give(Player p, String line) {
        String[] a = line.split(":", 2);
        String type = a[0].trim().toLowerCase(Locale.ROOT);
        String arg = a.length > 1 ? a[1].trim() : "";
        try {
            switch (type) {
                case "tokens", "shards", "credits" -> Services.find(EconomyService.class).ifPresent(eco ->
                        eco.give(p.getUniqueId(), Currency.valueOf(type.toUpperCase(Locale.ROOT)), Long.parseLong(arg), "merchant:goods"));
                case "part" -> {
                    String[] b = arg.split(":");
                    Services.find(ScrapService.class).ifPresent(ss -> {
                        ItemStack it = ss.create(b[0], ScrapService.State.parse(b.length > 1 ? b[1] : "working"),
                                b.length > 2 ? Integer.parseInt(b[2]) : 1);
                        if (it != null) ss.give(p, it);
                    });
                }
                case "good" -> {
                    int cut = arg.lastIndexOf(':');
                    boolean counted = cut > arg.indexOf(':') && cut > 0 && arg.substring(cut + 1).chars().allMatch(Character::isDigit);
                    String itemId = counted ? arg.substring(0, cut) : arg;
                    int amount = counted ? Integer.parseInt(arg.substring(cut + 1)) : 1;
                    Services.find(WorkshopService.class).flatMap(ws -> ws.createItem(itemId, amount)).ifPresent(it -> {
                        for (ItemStack left : p.getInventory().addItem(it).values()) p.getWorld().dropItem(p.getLocation(), left);
                    });
                }
                case "console" -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), arg.replace("{player}", p.getName()));
                default -> module.plugin().getLogger().warning("[station] merchant: unknown give '" + line + "'");
            }
        } catch (RuntimeException e) {
            module.plugin().getLogger().warning("[station] merchant: could not give '" + line + "' to " + p.getName() + ": " + e);
        }
    }

    private static ItemStack icon(Material m, String name, List<String> lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Text.item(name));
        meta.lore(Text.lore(lore));
        meta.addItemFlags(ItemFlag.values());
        it.setItemMeta(meta);
        return it;
    }

    static String shortDuration(long ms) {
        Duration d = Duration.ofMillis(Math.max(0, ms));
        long h = d.toHours();
        long m = d.toMinutesPart();
        return h > 0 ? h + "h " + m + "m" : Math.max(1, m) + "m";
    }

    // ------------------------------------------------------------------ NPC, sign, arrivals

    void place(World world, HubLayout.Spot npc, HubLayout.Spot sign) {
        removeEntities(world);
        npcSpot = npc == null ? null : new Location(world, npc.x(), npc.y(), npc.z(), npc.yaw(), 0f);
        statusSpot = sign == null ? null : new Location(world, sign.x(), sign.y(), sign.z());
    }

    void removeEntities(World world) {
        if (npc != null && npc.isValid()) npc.remove();
        if (status != null && status.isValid()) status.remove();
        npc = null;
        status = null;
        if (world == null) return;
        for (Entity e : new ArrayList<>(world.getEntities())) {
            if (e.getScoreboardTags().contains(TAG)) e.remove();
        }
    }

    /** Every few seconds: arrivals and departures, the NPC, the status sign, and clearing old stock limits. */
    void tick() {
        if (npcSpot == null || npcSpot.getWorld() == null || module.building()) return;
        State s = state();
        boolean docked = enabled() && s.docked();
        if (lastVisit != Long.MIN_VALUE && (docked != lastDocked || (docked && s.visit() != lastVisit))) announce(docked);
        if (s.visit() != lastVisit) {
            // Old visits' purchase counts are no longer needed.
            ConfigurationSection b = data().getConfigurationSection("merchant.bought");
            if (b != null) {
                boolean changed = false;
                for (String k : b.getKeys(false)) if (!k.equals(String.valueOf(s.visit()))) { data().set("merchant.bought." + k, null); changed = true; }
                if (changed) module.saveData();
            }
        }
        lastDocked = docked;
        lastVisit = s.visit();

        World w = npcSpot.getWorld();
        if (!w.isChunkLoaded(npcSpot.getBlockX() >> 4, npcSpot.getBlockZ() >> 4)) return;
        if (docked && (npc == null || !npc.isValid())) {
            npc = w.spawn(npcSpot, WanderingTrader.class, t -> {
                t.setAI(false);
                t.setInvulnerable(true);
                t.setSilent(true);
                t.setPersistent(false);
                t.setCollidable(false);
                t.setDespawnDelay(0);
                t.customName(Text.mm(npcName() + " <dark_gray>· <gray>" + cfg().getString("title", "Traveling Merchant")));
                t.setCustomNameVisible(true);
                t.addScoreboardTag(TAG);
            });
            w.spawnParticle(Particle.CLOUD, npcSpot.clone().add(0, 1, 0), 20, 0.4, 0.6, 0.4, 0.02);
        } else if (!docked && npc != null) {
            if (npc.isValid()) {
                w.spawnParticle(Particle.CLOUD, npc.getLocation().add(0, 1, 0), 20, 0.4, 0.6, 0.4, 0.02);
                npc.remove();
            }
            npc = null;
        }
        if (statusSpot != null) {
            if (status == null || !status.isValid()) {
                status = w.spawn(statusSpot, TextDisplay.class, t -> {
                    t.setBillboard(Display.Billboard.CENTER);
                    t.setShadowed(true);
                    t.setBackgroundColor(Color.fromARGB(150, 12, 10, 14));
                    t.setPersistent(false);
                    t.addScoreboardTag(TAG);
                    t.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(),
                            new Vector3f(0.9f, 0.9f, 0.9f), new AxisAngle4f()));
                });
            }
            long left = s.changesAt() - System.currentTimeMillis();
            status.text(Text.mm(!enabled() ? "<dark_gray>BERTH CLOSED"
                    : docked ? "<#7fd65a>● DOCKED <gray>· leaves in <white>" + shortDuration(left) + "\n<gray>Right-click the merchant or the console"
                    : "<#ff7a5a>● AWAY <gray>· docks in <white>" + shortDuration(left)));
        }
    }

    private void announce(boolean docked) {
        if (!cfg().getBoolean("announce", true)) return;
        String msg = docked
                ? cfg().getString("arrive-message", "<#e0b354>The Rustbucket has docked in the Shuttle Bay.</#e0b354> <gray>Fresh stock for a few hours.")
                : cfg().getString("leave-message", "<gray>The Rustbucket has cast off. It'll be back.");
        for (Player p : Bukkit.getOnlinePlayers()) {
            Text.send(p, msg);
            if (docked) p.playSound(p.getLocation(), Sound.ENTITY_WANDERING_TRADER_REAPPEARED, 0.5f, 1f);
        }
    }

    // ------------------------------------------------------------------ NPC interaction

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEntityEvent e) {
        if (!e.getRightClicked().getScoreboardTags().contains(TAG)) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND) return;
        open(e.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity().getScoreboardTags().contains(TAG)) e.setCancelled(true);
    }
}
