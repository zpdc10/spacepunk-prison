package dev.spacepunk.prison.achievements;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/** A chest menu: every click is cancelled and routed to the slot's action. */
final class Menu implements InventoryHolder {
    Inventory inventory;
    final Map<Integer, Consumer<InventoryClickEvent>> actions = new HashMap<>();

    void set(int slot, ItemStack item, Consumer<InventoryClickEvent> action) {
        inventory.setItem(slot, item);
        if (action != null) actions.put(slot, action);
        else actions.remove(slot);
    }

    @Override public @NotNull Inventory getInventory() { return inventory; }
}
