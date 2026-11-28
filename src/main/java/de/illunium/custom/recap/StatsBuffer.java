package de.illunium.custom.recap;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Unflushed statistic deltas per 30-minute bucket, player and metric, plus the concurrent peak per bucket. An event
 * at a cut-off belongs to the bucket that starts there, i.e. to the next period. Main thread only.
 */
final class StatsBuffer {

    record Key(long bucket, UUID player, Metric metric) {
    }

    record Snapshot(Map<Key, Long> sums, Map<Long, Integer> peaks) {
        boolean isEmpty() {
            return sums.isEmpty() && peaks.isEmpty();
        }
    }

    private Map<Key, Long> sums = new HashMap<>();
    private Map<Long, Integer> peaks = new HashMap<>();

    static long bucket(long millis) {
        return Math.floorDiv(millis, RecapSettings.BUCKET_MS) * RecapSettings.BUCKET_MS;
    }

    void add(UUID player, Metric metric, long at, long value) {
        if (value > 0) sums.merge(new Key(bucket(at), player, metric), value, Long::sum);
    }

    /** Adds the milliseconds of {@code [from, to)} to each bucket they fall into. */
    void addSpan(UUID player, Metric metric, long from, long to) {
        while (from < to) {
            long end = Math.min(to, bucket(from) + RecapSettings.BUCKET_MS);
            add(player, metric, from, end - from);
            from = end;
        }
    }

    void peak(long at, int players) {
        if (players > 0) peaks.merge(bucket(at), players, Math::max);
    }

    /** Hands out everything buffered so far; the buffer starts empty again. */
    Snapshot take() {
        Snapshot snapshot = new Snapshot(Map.copyOf(sums), Map.copyOf(peaks));
        sums = new HashMap<>();
        peaks = new HashMap<>();
        return snapshot;
    }

    /** Puts a snapshot whose write failed back, merged with anything recorded meanwhile. */
    void restore(Snapshot snapshot) {
        snapshot.sums().forEach((key, value) -> sums.merge(key, value, Long::sum));
        snapshot.peaks().forEach((bucket, players) -> peaks.merge(bucket, players, Math::max));
    }

    boolean isEmpty() {
        return sums.isEmpty() && peaks.isEmpty();
    }
}
