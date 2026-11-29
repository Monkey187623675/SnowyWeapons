package net.snowysmp.weapons;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Cooldowns {
    private final Map<UUID, Map<String, Long>> map = new HashMap<>();

    public long remainingMs(UUID id, String key) {
        Long until = map.getOrDefault(id, Map.of()).get(key);
        return until == null ? 0 : Math.max(0, until - System.currentTimeMillis());
    }

    public void set(UUID id, String key, long ms) {
        map.computeIfAbsent(id, k -> new HashMap<>()).put(key, System.currentTimeMillis() + ms);
    }

    public void clear(UUID id) { map.remove(id); }
}
