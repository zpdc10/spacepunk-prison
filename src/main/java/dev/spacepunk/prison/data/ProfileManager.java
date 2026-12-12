package dev.spacepunk.prison.data;

import dev.spacepunk.prison.api.ProfileService;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/** Loads profiles async on join, saves async on quit and on a timer. */
public final class ProfileManager implements ProfileService, Listener, dev.spacepunk.prison.api.Checkpoints {
    private final Plugin plugin;
    private final ProfileStorage storage;
    private final CheckpointWriter writer;
    private final Map<String, String> initial;
    private final Set<String> opened = new java.util.HashSet<>();
    private final Map<String, java.util.function.Supplier<String>> changed = new java.util.HashMap<>();
    private final Map<Long, String> trades = new java.util.HashMap<>();
    private final java.util.List<Runnable> hooks = new java.util.ArrayList<>();
    private final LoginSessions<Player> sessions = new LoginSessions<>();
    private final Map<UUID, PlayerProfile> departed = new java.util.HashMap<>();
    private boolean urgent;
    private final Map<UUID, PlayerProfile> loaded = new ConcurrentHashMap<>();
    private final Set<UUID> dirty = ConcurrentHashMap.newKeySet();
    private BukkitTask autosave;

    public ProfileManager(Plugin plugin, ProfileStorage storage) throws java.sql.SQLException {
        this.plugin = plugin;
        this.storage = storage;
        try {
            initial = storage.documents();
        } catch (java.sql.SQLException | RuntimeException failure) {
            storage.close();
            throw failure;
        }
        writer = new CheckpointWriter(storage, plugin.getLogger());
    }

    public void start(int autosaveSeconds) {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        long ticks = Math.max(1, autosaveSeconds) * 20L;
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (urgent) saveDirty();
        }, 1L, 1L);
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!changed.isEmpty() || !departed.isEmpty()) saveDirty();
        }, 20L, 20L);
        autosave = Bukkit.getScheduler().runTaskTimer(plugin, this::saveDirty, ticks, ticks);
        for (Player p : Bukkit.getOnlinePlayers()) load(p); // /reload safety
    }

    public void shutdown() {
        if (autosave != null) autosave.cancel();
        sessions.clear();
        dirty.addAll(loaded.keySet());
        try { saveDirty(); } finally { writer.close(); }
    }

    @Override public String read(String key, java.io.File legacy) {
        if (!opened.add(key)) throw new IllegalStateException("Duplicate document " + key);
        String json = initial.remove(key);
        if (json != null) return json;
        if (!legacy.exists()) return null;
        try {
            String imported = Schemas.upgrade(key, 0, java.nio.file.Files.readString(legacy.toPath()));
            dirty(key, () -> imported);
            return imported;
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    @Override public void beforeSave(Runnable hook) { hooks.add(hook); }

    @Override public void dirty(String key, java.util.function.Supplier<String> snapshot) {
        changed.put(key, snapshot);
        if (key.equals("auction") || key.equals("trade") || key.equals("exchange")) urgent = true;
    }

    @Override public void trade(long id, String payload) {
        trades.put(id, payload);
        urgent = true;
    }

    @Override public Optional<PlayerProfile> get(UUID player) { return Optional.ofNullable(loaded.get(player)); }

    @Override public PlayerProfile require(UUID player) {
        PlayerProfile p = loaded.get(player);
        if (p == null) throw new IllegalStateException("Profile not loaded for " + player);
        return p;
    }

    @Override public void markDirty(UUID player) { dirty.add(player); }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent e) { load(e.getPlayer()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        if (!sessions.current(id, e.getPlayer())) return;
        sessions.remove(id);
        PlayerProfile p = loaded.remove(id);
        dirty.remove(e.getPlayer().getUniqueId());
        if (p != null) {
            departed.put(id, p);
            saveDirty();
        }
    }

    private void load(Player player) {
        UUID id = player.getUniqueId();
        String name = player.getName();
        sessions.begin(id, player);
        Runnable unavailable = () -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (sessions.current(id, player) && player.isOnline())
                player.kick(net.kyori.adventure.text.Component.text("Profile unavailable. Try again shortly."));
        });
        if (departed.containsKey(id)) {
            unavailable.run();
            return;
        }
        writer.load(() -> {
            try {
                PlayerProfile p = storage.loadOrCreate(id, name);
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!sessions.current(id, player) || !player.isOnline()) return;
                    p.lastName(name);
                    loaded.put(id, p);
                    dirty.add(id);
                    Bukkit.getPluginManager().callEvent(new ProfileLoadedEvent(player, p));
                });
            } catch (Exception ex) {
                plugin.getLogger().log(Level.SEVERE, "Failed to load profile for " + name, ex);
                unavailable.run();
            }
        }, unavailable);
    }

    private void saveDirty() {
        for (Runnable hook : hooks) hook.run();
        Map<UUID, ProfileStorage.Snapshot> profiles = new java.util.HashMap<>();
        departed.forEach((id, player) -> profiles.put(id, ProfileStorage.Snapshot.of(player)));
        for (UUID id : dirty) {
            PlayerProfile p = loaded.get(id);
            if (p != null) profiles.put(id, ProfileStorage.Snapshot.of(p));
        }
        Map<String, String> documents = new java.util.HashMap<>();
        changed.forEach((key, snapshot) -> documents.put(key, snapshot.get()));
        writer.enqueue(new ProfileStorage.Batch(UUID.randomUUID(), profiles, documents, Map.copyOf(trades)));
        departed.clear();
        changed.clear();
        dirty.clear();
        trades.clear();
        urgent = false;
    }
}
