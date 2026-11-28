package de.illunium.custom.recap;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * One archived, immutable recap. {@code values} holds only eligible players with a non-zero value; a player is
 * "online gewesen" when present. {@code newRecords} and {@code milestones} are derived from the archive, so a later
 * {@code /recap} shows the same as the broadcast.
 */
public record Recap(RecapKind kind, long start, long end, long trackedFrom, boolean late, int peak,
                    Map<UUID, Map<Metric, Long>> values, Set<RecordType> newRecords, List<Milestone> milestones) {

    public long total(Metric metric) {
        return values.values().stream().mapToLong(v -> v.getOrDefault(metric, 0L)).sum();
    }

    public long value(UUID player, Metric metric) {
        return values.getOrDefault(player, Map.of()).getOrDefault(metric, 0L);
    }

    /** Community records over the daily archive (Patch v1.6 §2.1). */
    public enum RecordType {
        PLAYERS("Aktivster Tag"),
        PEAK("Höchster Peak"),
        PLACED("Größter Bau-Tag"),
        ONLINE("Höchste Tages-Spielzeit");

        public final String title;

        RecordType(String title) {
            this.title = title;
        }
    }

    /** A reached cosmetic milestone; stored once, never changed. */
    public record Milestone(String id, long reachedAt, long value) {
    }

    /** A documented record day. */
    public record Best(RecordType type, long value, long periodEnd) {
    }

    /** Milestone thresholds: placed blocks and community online time (Patch v1.6 §2.1). */
    public enum Threshold {
        PLACED_100K("placed_100000", Metric.PLACED, 100_000, "100.000 Blöcke platziert"),
        PLACED_1M("placed_1000000", Metric.PLACED, 1_000_000, "1 Mio. Blöcke platziert"),
        PLACED_10M("placed_10000000", Metric.PLACED, 10_000_000, "10 Mio. Blöcke platziert"),
        ONLINE_1K("online_1000h", Metric.ONLINE_MS, 1_000L * 3_600_000, "1.000 Stunden Community-Spielzeit"),
        ONLINE_10K("online_10000h", Metric.ONLINE_MS, 10_000L * 3_600_000, "10.000 Stunden Community-Spielzeit"),
        ONLINE_100K("online_100000h", Metric.ONLINE_MS, 100_000L * 3_600_000, "100.000 Stunden Community-Spielzeit");

        public final String id;
        public final Metric metric;
        public final long threshold;
        public final String title;

        Threshold(String id, Metric metric, long threshold, String title) {
            this.id = id;
            this.metric = metric;
            this.threshold = threshold;
            this.title = title;
        }

        public static Threshold byId(String id) {
            for (Threshold t : values()) if (t.id.equals(id)) return t;
            return null;
        }
    }
}
