package de.illunium.custom.recap;

import java.util.Arrays;

/** Per-player community statistics of Patch v1.6 §7.2. No ore-type, PvP or K/D metrics by design. */
public enum Metric {
    ONLINE_MS("online_ms"),
    PLACED("placed"),
    MINED("mined"),
    MOBS("mob_kills"),
    ENCHANTS("enchants"),
    WALK_CM("walk_cm"),
    ELYTRA_CM("elytra_cm"),
    FISH("fish"),
    TOTEMS("totems"),
    SPAWNS("spawns"),
    DEATHS("deaths");

    /** Stored in SQLite; never rename a shipped key. */
    public final String key;

    Metric(String key) {
        this.key = key;
    }

    static Metric byKey(String key) {
        return Arrays.stream(values()).filter(m -> m.key.equals(key)).findFirst()
                .orElseThrow(() -> new IllegalStateException("Unknown stored metric " + key));
    }
}
