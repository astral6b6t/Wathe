package dev.doctor4t.wathe.game.hidden;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class HiddenRoles {
    private final Map<HiddenRole, Set<UUID>> players = new EnumMap<>(HiddenRole.class);

    public void add(HiddenRole role, UUID uuid) {
        this.players.computeIfAbsent(role, key -> new HashSet<>()).add(uuid);
    }

    public boolean has(HiddenRole role, UUID uuid) {
        return this.get(role).contains(uuid);
    }

    public boolean hasAny(UUID uuid) {
        for (Set<UUID> uuids : this.players.values()) {
            if (uuids.contains(uuid)) return true;
        }
        return false;
    }

    public Set<UUID> get(HiddenRole role) {
        return Collections.unmodifiableSet(this.players.getOrDefault(role, Collections.emptySet()));
    }

    public void clear() {
        this.players.clear();
    }
}
