package dev.spacepunk.prison.exchange;

import dev.spacepunk.prison.api.FishingService;
import dev.spacepunk.prison.api.ProgressionService;
import dev.spacepunk.prison.api.ScrapService;
import dev.spacepunk.prison.api.Services;
import dev.spacepunk.prison.api.WorkshopService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * What the exchange trades, and where each kind lives: ore in the cargo hold, workshop goods in the Bay Locker, fish
 * and scrap parts as items in the inventory. Built once every module is up (and on reload).
 */
final class Commodities {
    enum Kind {
        ORE("Ore", "Cargo hold"), FISH("Fish", "Inventory"), GOOD("Workshop goods", "Bay Locker"), PART("Scrap parts", "Inventory");

        final String label, storage;

        Kind(String label, String storage) {
            this.label = label;
            this.storage = storage;
        }
    }

    /**
     * One tradeable thing. id is what commands use ("ore:copper_ore", "fish:rust_minnow", "good:wiring_harness",
     * "part:circuit_board:working"); key is the storage key (cargo item id, fish id, locker key, part id).
     */
    record Commodity(String id, Kind kind, String key, String state, String name, ItemStack sample, double reference) {
        ItemStack icon() { return sample.clone(); }
    }

    private final Map<String, Commodity> all = new LinkedHashMap<>();

    void build(ExchangeConfig cfg) {
        all.clear();
        Services.find(ProgressionService.class).ifPresent(ps -> {
            for (String itemId : cfg.ores) {
                Material m = Material.matchMaterial(itemId);
                if (m == null || !m.isItem()) continue;
                String id = "ore:" + itemId.substring(itemId.indexOf(':') + 1);
                all.put(id, new Commodity(id, Kind.ORE, itemId, null, "<white>" + ps.itemName(itemId), new ItemStack(m), ps.sellPrice(itemId)));
            }
        });
        if (cfg.fish) Services.find(FishingService.class).ifPresent(fs -> {
            for (String fishId : fs.fishIds()) {
                String rarity = fs.fishRarity(fishId);
                if (rarity != null && cfg.fishExcludeRarities.contains(rarity.toLowerCase(Locale.ROOT))) continue;
                Optional<ItemStack> sample = fs.createFish(fishId, 1);
                if (sample.isEmpty()) continue;
                String id = "fish:" + fishId;
                all.put(id, new Commodity(id, Kind.FISH, fishId, null, fs.fishName(fishId), sample.get(), fs.fishValue(fishId)));
            }
        });
        if (cfg.goods) Services.find(WorkshopService.class).ifPresent(ws -> {
            for (String good : ws.goodIds()) {
                for (int q : cfg.goodQualities) {
                    String key = q <= 0 ? good : good + "#" + q;
                    Optional<ItemStack> sample = ws.createItem(key, 1);
                    if (sample.isEmpty()) continue;
                    String id = "good:" + good.substring(good.indexOf(':') + 1) + (q <= 0 ? "" : "#" + q);
                    String quality = q == 1 ? " <gray>(Refined)" : q == 2 ? " <gray>(Pristine)" : "";
                    all.put(id, new Commodity(id, Kind.GOOD, key, null, "<white>" + ws.itemName(good) + quality, sample.get(), ws.baseValue(good)));
                }
            }
        });
        if (cfg.parts) Services.find(ScrapService.class).ifPresent(ss -> {
            for (String part : ss.partIds()) {
                for (String st : cfg.partStates) {
                    ScrapService.State state = ScrapService.State.parse(st);
                    ItemStack sample = ss.create(part, state, 1);
                    if (sample == null) continue;
                    String id = "part:" + part + ":" + state.name().toLowerCase(Locale.ROOT);
                    if (all.containsKey(id)) continue;
                    all.put(id, new Commodity(id, Kind.PART, part, state.name(), ss.partName(part, state), sample, 0));
                }
            }
        });
    }

    Commodity get(String id) { return id == null ? null : all.get(id.toLowerCase(Locale.ROOT)); }

    Map<String, Commodity> all() { return Collections.unmodifiableMap(all); }

    List<Commodity> of(Kind kind) {
        List<Commodity> out = new ArrayList<>();
        for (Commodity c : all.values()) if (c.kind() == kind) out.add(c);
        return out;
    }

    boolean isEmpty() { return all.isEmpty(); }

    // ------------------------------------------------------------------ storage

    /** How many the player has where this commodity lives. */
    long have(Player p, Commodity c) {
        return switch (c.kind()) {
            case ORE -> Services.find(ProgressionService.class).map(ps -> ps.cargoAmount(p.getUniqueId(), c.key())).orElse(0L);
            case GOOD -> Services.find(WorkshopService.class)
                    .map(ws -> ws.lockerContents(p.getUniqueId()).getOrDefault(c.key(), 0L)).orElse(0L);
            case FISH, PART -> {
                long n = 0;
                for (ItemStack it : p.getInventory().getStorageContents()) if (matches(c, it)) n += it.getAmount();
                yield n;
            }
        };
    }

    /** Takes exactly n (all or nothing). */
    boolean take(Player p, Commodity c, long n) {
        if (n <= 0) return true;
        if (have(p, c) < n) return false;
        switch (c.kind()) {
            case ORE -> {
                ProgressionService ps = Services.get(ProgressionService.class);
                long took = ps.cargoWithdraw(p.getUniqueId(), c.key(), n);
                if (took < n) {
                    ps.cargoDeposit(p.getUniqueId(), c.key(), took);
                    return false;
                }
                return true;
            }
            case GOOD -> {
                WorkshopService ws = Services.get(WorkshopService.class);
                long took = ws.lockerTake(p.getUniqueId(), c.key(), n);
                if (took < n) {
                    ws.lockerGive(p.getUniqueId(), c.key(), took);
                    return false;
                }
                return true;
            }
            default -> {
                PlayerInventory inv = p.getInventory();
                ItemStack[] contents = inv.getStorageContents();
                long left = n;
                for (int i = 0; i < contents.length && left > 0; i++) {
                    ItemStack it = contents[i];
                    if (!matches(c, it)) continue;
                    int k = (int) Math.min(left, it.getAmount());
                    left -= k;
                    if (k >= it.getAmount()) contents[i] = null;
                    else it.setAmount(it.getAmount() - k);
                }
                inv.setStorageContents(contents);
                return true;
            }
        }
    }

    /** Gives up to n; returns how many fit. */
    long give(Player p, Commodity c, long n) {
        if (n <= 0) return 0;
        switch (c.kind()) {
            case ORE -> {
                return Services.find(ProgressionService.class).map(ps -> ps.cargoDeposit(p.getUniqueId(), c.key(), n)).orElse(0L);
            }
            case GOOD -> {
                return Services.find(WorkshopService.class).map(ws -> ws.lockerGive(p.getUniqueId(), c.key(), n)).orElse(0L);
            }
            default -> {
                int max = Math.max(1, c.sample().getMaxStackSize());
                long left = n;
                long given = 0;
                while (left > 0) {
                    int k = (int) Math.min(max, left);
                    ItemStack stack = c.sample().clone();
                    stack.setAmount(k);
                    int over = 0;
                    for (ItemStack rest : p.getInventory().addItem(stack).values()) over += rest.getAmount();
                    given += k - over;
                    left -= k;
                    if (over > 0) break;
                }
                return given;
            }
        }
    }

    boolean matches(Commodity c, ItemStack it) {
        if (it == null || it.getType().isAir()) return false;
        return switch (c.kind()) {
            case FISH -> Services.find(FishingService.class).flatMap(fs -> fs.fishId(it)).map(c.key()::equals).orElse(false);
            case PART -> Services.find(ScrapService.class).flatMap(ss -> ss.part(it))
                    .map(part -> part.partId().equals(c.key()) && part.state().name().equals(c.state())).orElse(false);
            default -> false;
        };
    }

    /** The commodity an item is, if it is a tradeable fish or part. */
    Commodity ofItem(ItemStack it) {
        if (it == null || it.getType().isAir()) return null;
        Optional<String> fish = Services.find(FishingService.class).flatMap(fs -> fs.fishId(it));
        if (fish.isPresent()) return all.get("fish:" + fish.get());
        Optional<ScrapService.Part> part = Services.find(ScrapService.class).flatMap(ss -> ss.part(it));
        return part.map(value -> all.get("part:" + value.partId() + ":" + value.state().name().toLowerCase(Locale.ROOT))).orElse(null);
    }
}
