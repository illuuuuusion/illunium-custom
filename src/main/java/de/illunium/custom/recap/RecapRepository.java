package de.illunium.custom.recap;

import de.illunium.custom.recap.Recap.Best;
import de.illunium.custom.recap.Recap.Milestone;
import de.illunium.custom.recap.Recap.RecordType;
import de.illunium.custom.recap.Recap.Threshold;
import de.illunium.custom.storage.Database;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * SQL of the v1.6 statistics (schema v6), shared by {@code recap} (writes) and {@code history} (reads only).
 * Buckets are summed into an immutable archive entry per kind and cut-off; once every kind has archived past a
 * bucket, the bucket is no longer needed and pruned. History totals are the daily archive plus newer buckets.
 */
public final class RecapRepository {

    static final String COMMUNITY = "*", PEAK = "peak";

    /** Everything {@code /history} shows; {@code trackingStart} is null before the first enable of {@code recap}. */
    public record History(Long trackingStart, Map<Metric, Long> totals, List<Best> records, List<Milestone> milestones,
                          Map<RecapKind, Long> latest) {
    }

    private final Database db;

    public RecapRepository(Database db) {
        this.db = db;
    }

    /** The first call stores {@code now}; every later call returns the stored start of tracking. */
    CompletableFuture<Long> startTracking(long now) {
        return db.transaction(c -> {
            try (PreparedStatement s = c.prepareStatement("INSERT OR IGNORE INTO stats_meta VALUES ('tracking_started_at', ?)")) {
                s.setLong(1, now);
                s.executeUpdate();
            }
            return trackingStart(c);
        });
    }

    CompletableFuture<Map<RecapKind, Long>> latestEnds() {
        return db.transaction(RecapRepository::latest);
    }

    CompletableFuture<Void> save(StatsBuffer.Snapshot snapshot) {
        return db.transaction(c -> {
            save(c, snapshot);
            return null;
        });
    }

    /**
     * Writes {@code snapshot} and archives {@code [start, end)} in one transaction. Empty if this kind and end was
     * archived before (restart, retry): the archive is never rewritten, so nothing is broadcast twice.
     */
    CompletableFuture<Optional<Recap>> archive(StatsBuffer.Snapshot snapshot, RecapKind kind, long start, long end,
                                               long trackedFrom, boolean late, long now) {
        return db.transaction(c -> {
            save(c, snapshot);
            long peak;
            try (PreparedStatement s = c.prepareStatement("SELECT COALESCE(MAX(value), 0) FROM stat_buckets"
                    + " WHERE player_uuid = ? AND metric = ? AND bucket_start >= ? AND bucket_start < ?")) {
                s.setString(1, COMMUNITY);
                s.setString(2, PEAK);
                s.setLong(3, start);
                s.setLong(4, end);
                try (ResultSet r = s.executeQuery()) {
                    peak = r.getLong(1);
                }
            }
            try (PreparedStatement s = c.prepareStatement("INSERT OR IGNORE INTO recaps VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                s.setString(1, kind.key());
                s.setLong(2, end);
                s.setLong(3, start);
                s.setLong(4, trackedFrom);
                s.setInt(5, late ? 1 : 0);
                s.setLong(6, peak);
                s.setLong(7, now);
                if (s.executeUpdate() == 0) return Optional.empty();
            }
            try (PreparedStatement s = c.prepareStatement("""
                    INSERT INTO recap_values SELECT ?, ?, player_uuid, metric, SUM(value) FROM stat_buckets
                    WHERE player_uuid != ? AND bucket_start >= ? AND bucket_start < ?
                    GROUP BY player_uuid, metric HAVING SUM(value) > 0""")) {
                s.setString(1, kind.key());
                s.setLong(2, end);
                s.setString(3, COMMUNITY);
                s.setLong(4, start);
                s.setLong(5, end);
                s.executeUpdate();
            }
            if (kind == RecapKind.DAILY) storeMilestones(c, end);
            try (PreparedStatement s = c.prepareStatement("""
                    DELETE FROM stat_buckets WHERE bucket_start < (SELECT CASE WHEN COUNT(*) = 3 THEN MIN(e) END
                    FROM (SELECT MAX(period_end) AS e FROM recaps GROUP BY kind))""")) {
                s.executeUpdate();
            }
            return load(c, kind, end);
        });
    }

    public CompletableFuture<Optional<Recap>> latest(RecapKind kind) {
        return endingIn(kind, Long.MIN_VALUE, Long.MAX_VALUE);
    }

    /** The latest recap of {@code kind} whose end lies in {@code [from, to)}. */
    public CompletableFuture<Optional<Recap>> endingIn(RecapKind kind, long from, long to) {
        return db.transaction(c -> {
            try (PreparedStatement s = c.prepareStatement(
                    "SELECT MAX(period_end) FROM recaps WHERE kind = ? AND period_end >= ? AND period_end < ?")) {
                s.setString(1, kind.key());
                s.setLong(2, from);
                s.setLong(3, to);
                try (ResultSet r = s.executeQuery()) {
                    long end = r.getLong(1);
                    return r.wasNull() ? Optional.empty() : load(c, kind, end);
                }
            }
        });
    }

    public CompletableFuture<History> history() {
        return db.transaction(c -> {
            Map<RecapKind, Long> latest = latest(c);
            Map<Metric, Long> totals = new EnumMap<>(Metric.class);
            try (PreparedStatement s = c.prepareStatement("SELECT metric, SUM(value) FROM recap_values WHERE kind = 'daily' GROUP BY metric")) {
                sums(s, totals);
            }
            try (PreparedStatement s = c.prepareStatement(
                    "SELECT metric, SUM(value) FROM stat_buckets WHERE player_uuid != ? AND bucket_start >= ? GROUP BY metric")) {
                s.setString(1, COMMUNITY);
                s.setLong(2, latest.getOrDefault(RecapKind.DAILY, Long.MIN_VALUE));
                sums(s, totals);
            }
            List<Best> records = new ArrayList<>();
            for (RecordType type : RecordType.values()) {
                best(c, type, Long.MAX_VALUE).ifPresent(records::add);
            }
            List<Milestone> milestones = new ArrayList<>();
            try (PreparedStatement s = c.prepareStatement("SELECT milestone, reached_at, value FROM history_milestones ORDER BY reached_at, value");
                 ResultSet r = s.executeQuery()) {
                while (r.next()) milestones.add(new Milestone(r.getString(1), r.getLong(2), r.getLong(3)));
            }
            return new History(trackingStart(c), Map.copyOf(totals), List.copyOf(records), List.copyOf(milestones), latest);
        });
    }

    private static void sums(PreparedStatement s, Map<Metric, Long> totals) throws SQLException {
        try (ResultSet r = s.executeQuery()) {
            while (r.next()) totals.merge(Metric.byKey(r.getString(1)), r.getLong(2), Long::sum);
        }
    }

    private static Long trackingStart(Connection c) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("SELECT value FROM stats_meta WHERE key = 'tracking_started_at'");
             ResultSet r = s.executeQuery()) {
            return r.next() ? r.getLong(1) : null;
        }
    }

    private static Map<RecapKind, Long> latest(Connection c) throws SQLException {
        Map<RecapKind, Long> latest = new EnumMap<>(RecapKind.class);
        try (PreparedStatement s = c.prepareStatement("SELECT kind, MAX(period_end) FROM recaps GROUP BY kind");
             ResultSet r = s.executeQuery()) {
            while (r.next()) latest.put(RecapKind.find(r.getString(1)), r.getLong(2));
        }
        return Map.copyOf(latest);
    }

    private static void save(Connection c, StatsBuffer.Snapshot snapshot) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("""
                INSERT INTO stat_buckets VALUES (?, ?, ?, ?)
                ON CONFLICT (bucket_start, player_uuid, metric) DO UPDATE SET value = value + excluded.value""")) {
            for (var entry : snapshot.sums().entrySet()) {
                s.setLong(1, entry.getKey().bucket());
                s.setString(2, entry.getKey().player().toString());
                s.setString(3, entry.getKey().metric().key);
                s.setLong(4, entry.getValue());
                s.addBatch();
            }
            s.executeBatch();
        }
        try (PreparedStatement s = c.prepareStatement("""
                INSERT INTO stat_buckets VALUES (?, ?, ?, ?)
                ON CONFLICT (bucket_start, player_uuid, metric) DO UPDATE SET value = MAX(value, excluded.value)""")) {
            for (var entry : snapshot.peaks().entrySet()) {
                s.setLong(1, entry.getKey());
                s.setString(2, COMMUNITY);
                s.setString(3, PEAK);
                s.setLong(4, entry.getValue());
                s.addBatch();
            }
            s.executeBatch();
        }
    }

    /** After a daily: thresholds the cumulative daily archive has passed, each stored once with that day's end. */
    private static void storeMilestones(Connection c, long end) throws SQLException {
        Map<Metric, Long> totals = new EnumMap<>(Metric.class);
        try (PreparedStatement s = c.prepareStatement("SELECT metric, SUM(value) FROM recap_values WHERE kind = 'daily' GROUP BY metric")) {
            sums(s, totals);
        }
        try (PreparedStatement s = c.prepareStatement("INSERT OR IGNORE INTO history_milestones VALUES (?, ?, ?)")) {
            for (Threshold t : Threshold.values()) {
                long total = totals.getOrDefault(t.metric, 0L);
                if (total >= t.threshold) {
                    s.setString(1, t.id);
                    s.setLong(2, end);
                    s.setLong(3, total);
                    s.executeUpdate();
                }
            }
        }
    }

    /** The best daily of {@code type} ending before {@code before}; ties go to the earlier day. Never a zero day. */
    private static Optional<Best> best(Connection c, RecordType type, long before) throws SQLException {
        String sql = switch (type) {
            case PLAYERS -> "SELECT period_end, COUNT(DISTINCT player_uuid) AS v FROM recap_values WHERE kind = 'daily' AND period_end < ? GROUP BY period_end";
            case PEAK -> "SELECT period_end, peak_players AS v FROM recaps WHERE kind = 'daily' AND period_end < ?";
            case PLACED -> "SELECT period_end, SUM(value) AS v FROM recap_values WHERE kind = 'daily' AND metric = 'placed' AND period_end < ? GROUP BY period_end";
            case ONLINE -> "SELECT period_end, SUM(value) AS v FROM recap_values WHERE kind = 'daily' AND metric = 'online_ms' AND period_end < ? GROUP BY period_end";
        };
        try (PreparedStatement s = c.prepareStatement("SELECT period_end, v FROM (" + sql + ") WHERE v > 0 ORDER BY v DESC, period_end LIMIT 1")) {
            s.setLong(1, before);
            try (ResultSet r = s.executeQuery()) {
                return r.next() ? Optional.of(new Best(type, r.getLong(2), r.getLong(1))) : Optional.empty();
            }
        }
    }

    private static Optional<Recap> load(Connection c, RecapKind kind, long end) throws SQLException {
        long start, trackedFrom;
        boolean late;
        int peak;
        try (PreparedStatement s = c.prepareStatement("SELECT period_start, tracked_from, late, peak_players FROM recaps WHERE kind = ? AND period_end = ?")) {
            s.setString(1, kind.key());
            s.setLong(2, end);
            try (ResultSet r = s.executeQuery()) {
                if (!r.next()) return Optional.empty();
                start = r.getLong(1);
                trackedFrom = r.getLong(2);
                late = r.getInt(3) == 1;
                peak = r.getInt(4);
            }
        }
        Map<UUID, Map<Metric, Long>> values = new HashMap<>();
        try (PreparedStatement s = c.prepareStatement("SELECT player_uuid, metric, value FROM recap_values WHERE kind = ? AND period_end = ?")) {
            s.setString(1, kind.key());
            s.setLong(2, end);
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    values.computeIfAbsent(UUID.fromString(r.getString(1)), id -> new EnumMap<>(Metric.class))
                            .put(Metric.byKey(r.getString(2)), r.getLong(3));
                }
            }
        }
        Map<UUID, Map<Metric, Long>> frozen = new HashMap<>();
        values.forEach((id, v) -> frozen.put(id, Map.copyOf(v)));
        Set<RecordType> records = EnumSet.noneOf(RecordType.class);
        if (kind == RecapKind.DAILY) {
            // A record is only "new" when it beats an earlier documented day; the first day sets no record.
            for (RecordType type : RecordType.values()) {
                Optional<Best> before = best(c, type, end);
                Optional<Best> upTo = best(c, type, end + 1);
                if (before.isPresent() && upTo.isPresent() && upTo.get().periodEnd() == end) records.add(type);
            }
        }
        List<Milestone> milestones = new ArrayList<>();
        try (PreparedStatement s = c.prepareStatement(
                "SELECT milestone, reached_at, value FROM history_milestones WHERE reached_at > ? AND reached_at <= ? ORDER BY reached_at, value")) {
            s.setLong(1, start);
            s.setLong(2, end);
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) milestones.add(new Milestone(r.getString(1), r.getLong(2), r.getLong(3)));
            }
        }
        return Optional.of(new Recap(kind, start, end, trackedFrom, late, peak, Map.copyOf(frozen), Set.copyOf(records), List.copyOf(milestones)));
    }
}
