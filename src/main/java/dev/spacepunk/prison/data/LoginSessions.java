package dev.spacepunk.prison.data;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** A player object belongs to one connection. UUID equality alone cannot identify its callbacks. */
final class LoginSessions<T> {
    private final Map<UUID, T> active = new HashMap<>();
    void begin(UUID id, T session) { active.put(id, session); }
    boolean current(UUID id, T session) { return active.get(id) == session; }
    void remove(UUID id) { active.remove(id); }
    void clear() { active.clear(); }
}
