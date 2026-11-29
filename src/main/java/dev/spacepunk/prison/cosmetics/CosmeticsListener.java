package dev.spacepunk.prison.cosmetics;

import dev.spacepunk.prison.data.ProfileLoadedEvent;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

final class CosmeticsListener implements Listener {
    private final CosmeticsManager cm;

    CosmeticsListener(CosmeticsManager cm) { this.cm = cm; }

    @EventHandler
    public void onLoaded(ProfileLoadedEvent e) { cm.load(e.player().getUniqueId(), e.profile()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) { cm.unload(e.getPlayer().getUniqueId()); }

    /** Server chat format: [title] [gang] name » message. Gang crew chat is cancelled earlier (LOW) and skipped. */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onChat(AsyncChatEvent e) {
        if (!cm.cfg().chatEnabled) return;
        e.renderer((source, displayName, message, viewer) -> cm.renderChat(source, displayName, message));
    }
}
