package de.illunium.custom.recap;

import java.util.Arrays;
import java.util.Locale;

public enum RecapKind {
    DAILY("Daily", 3),
    WEEKLY("Weekly", 5),
    MONTHLY("Monthly", 5);

    public final String label;
    /** Public highlights per recap (Patch v1.6 §7.2). */
    final int highlights;

    RecapKind(String label, int highlights) {
        this.label = label;
        this.highlights = highlights;
    }

    /** Stored in SQLite and used as command argument. */
    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static RecapKind find(String key) {
        return Arrays.stream(values()).filter(k -> k.key().equalsIgnoreCase(key)).findFirst().orElse(null);
    }
}
