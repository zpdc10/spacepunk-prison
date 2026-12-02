package dev.spacepunk.prison.votes;

import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.function.BiConsumer;

/**
 * Listens to NuVotifier's VotifierEvent without a compile-time dependency (its Maven repo is not reachable from every
 * build machine, and the plugin is optional). NuVotifier registers itself as plugin "Votifier".
 */
final class VotifierHook implements Listener {
    static final String EVENT_CLASS = "com.vexsoftware.votifier.model.VotifierEvent";

    private VotifierHook() {}

    /**
     * Registers the listener if NuVotifier is installed. The callback gets (username, serviceName) on the main thread.
     * Returns the plugin's name and version, or null when it is missing.
     */
    static String register(Plugin owner, BiConsumer<String, String> onVote) {
        Plugin votifier = Bukkit.getPluginManager().getPlugin("Votifier");
        if (votifier == null || !votifier.isEnabled()) return null;
        try {
            Class<? extends Event> cls = Class.forName(EVENT_CLASS, true, votifier.getClass().getClassLoader())
                    .asSubclass(Event.class);
            Method getVote = cls.getMethod("getVote");
            VotifierHook listener = new VotifierHook();
            Bukkit.getPluginManager().registerEvent(cls, listener, EventPriority.MONITOR, (l, ev) -> {
                if (!cls.isInstance(ev)) return;
                try {
                    Object vote = getVote.invoke(ev);
                    if (vote == null) return;
                    Object user = vote.getClass().getMethod("getUsername").invoke(vote);
                    Object service = vote.getClass().getMethod("getServiceName").invoke(vote);
                    String u = user == null ? "" : user.toString().trim();
                    String s = service == null || service.toString().isBlank() ? "unknown" : service.toString().trim();
                    if (u.isEmpty()) return;
                    if (Bukkit.isPrimaryThread()) onVote.accept(u, s);
                    else Bukkit.getScheduler().runTask(owner, () -> onVote.accept(u, s));
                } catch (ReflectiveOperationException e) {
                    owner.getLogger().warning("Could not read a NuVotifier vote: " + e);
                }
            }, owner, false);
            return votifier.getName() + " " + votifier.getPluginMeta().getVersion();
        } catch (ReflectiveOperationException | ClassCastException e) {
            owner.getLogger().warning("Votifier is installed but its vote event was not found: " + e);
            return null;
        }
    }
}
