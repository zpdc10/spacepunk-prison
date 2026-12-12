package dev.spacepunk.prison.melee;

import dev.spacepunk.prison.api.event.GunHitEvent;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Wires Bukkit events into {@link MeleeManager}. */
final class MeleeListener implements Listener {
    private final MeleeManager m;

    MeleeListener(MeleeManager m) { this.m = m; }

    /** Swing charge is reset before the damage event fires, so read it here first. */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onPreAttack(PrePlayerAttackEntityEvent e) {
        m.charge.put(e.getPlayer().getUniqueId(), e.getPlayer().getAttackCooldown());
    }

    /** Runs before the combat module (NORMAL) so its monster multipliers scale the whole melee hit. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent e) {
        if (m.applying) return;
        if (!(e.getDamager() instanceof Player p) || !(e.getEntity() instanceof LivingEntity t)) return;
        if (e.getCause() == EntityDamageEvent.DamageCause.ENTITY_SWEEP_ATTACK) {
            if (!m.cfg().allowSweep && m.held(p) != null) e.setCancelled(true);
            return;
        }
        if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        double dmg = m.modify(e, p, t, e.getDamage());
        if (dmg != e.getDamage()) e.setDamage(dmg);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLanded(EntityDamageByEntityEvent e) {
        if (m.applying) {
            m.appliedOk = true;
            return;
        }
        m.landed(e, e.getFinalDamage());
    }

    /** Anchor: less damage taken from anything (guns too) while planted. Late, so safe-zone cancels win first. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHurt(EntityDamageEvent e) {
        if (!(e.getEntity() instanceof Player p)) return;
        double cut = m.anchorCut(p);
        if (cut > 0) e.setDamage(e.getDamage() * (1 - cut));
    }

    /** A gun hit after a melee hit names the gun in the kill feed instead. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGunHit(GunHitEvent e) {
        if (e.target() instanceof Player v) m.clearLastHit(v.getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent e) {
        LivingEntity dead = e.getEntity();
        Player killer = dead.getKiller();
        if (killer != null && killer != dead) m.kill(killer, dead);
        m.forgetEntity(dead.getUniqueId());
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onUse(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Action a = e.getAction();
        if (a != Action.RIGHT_CLICK_AIR && a != Action.RIGHT_CLICK_BLOCK) return;
        Player p = e.getPlayer();
        if (m.held(p) == null) return;
        // Doors, levers, lab stills and crates keep working with a weapon in hand.
        if (a == Action.RIGHT_CLICK_BLOCK && e.getClickedBlock() != null && usesBlock(e.getClickedBlock())) return;
        m.useAbility(p);
    }

    private static boolean usesBlock(org.bukkit.block.Block block) {
        var data = block.getBlockData();
        if (data instanceof org.bukkit.block.data.Openable
                || data instanceof org.bukkit.block.data.type.Switch
                || block.getState(false) instanceof org.bukkit.block.TileState) return true;
        return switch (block.getType()) {
            case CRAFTING_TABLE, CARTOGRAPHY_TABLE, FLETCHING_TABLE, SMITHING_TABLE, STONECUTTER,
                 GRINDSTONE, LOOM, ANVIL, CHIPPED_ANVIL, DAMAGED_ANVIL, COMPOSTER, REPEATER,
                 COMPARATOR, NOTE_BLOCK, ENDER_CHEST -> true;
            default -> false;
        };
    }

    /** Right-clicking straight at an enemy fires the ability too (terminals and NPCs are left alone). */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onUseAt(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        if (m.held(p) == null || !m.valid(p, e.getRightClicked())) return;
        if (m.useAbility(p)) e.setCancelled(true);
    }

    /** Old weapons pick up config changes (stats, names) when they're next held. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHeld(PlayerItemHeldEvent e) {
        ItemStack it = e.getPlayer().getInventory().getItem(e.getNewSlot());
        if (m.items().id(it) == null) return;
        if (m.items().needsRefresh(it)) {
            m.items().refresh(it);
            e.getPlayer().getInventory().setItem(e.getNewSlot(), it);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        ItemStack[] c = e.getPlayer().getInventory().getContents();
        for (int i = 0; i < c.length; i++) {
            if (m.items().id(c[i]) != null && m.items().needsRefresh(c[i])) {
                m.items().refresh(c[i]);
                e.getPlayer().getInventory().setItem(i, c[i]);
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) { m.forget(e.getPlayer()); }

    @EventHandler
    public void onCraft(PrepareItemCraftEvent e) {
        for (ItemStack it : e.getInventory().getMatrix()) {
            if (m.items().id(it) != null) {
                e.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler
    public void onSmith(PrepareSmithingEvent e) {
        for (ItemStack it : e.getInventory().getContents()) {
            if (m.items().id(it) != null) {
                e.setResult(null);
                return;
            }
        }
    }
}
