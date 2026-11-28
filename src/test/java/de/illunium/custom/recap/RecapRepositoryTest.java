package de.illunium.custom.recap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.illunium.custom.recap.Recap.RecordType;
import de.illunium.custom.storage.Database;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RecapRepositoryTest {

    private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");
    private final RecapSettings settings = RecapSettings.defaults();
    private final UUID alex = UUID.randomUUID(), bob = UUID.randomUUID(), carol = UUID.randomUUID(), dave = UUID.randomUUID();
    @TempDir Path dir;

    private static long at(String local) {
        return ZonedDateTime.of(LocalDateTime.parse(local), BERLIN).toInstant().toEpochMilli();
    }

    private Recap archive(RecapRepository repository, StatsBuffer buffer, RecapKind kind, long end, long trackingStart) {
        long start = settings.previousEnd(kind, Instant.ofEpochMilli(end)).toEpochMilli();
        return repository.archive(buffer.take(), kind, start, end, Math.max(start, trackingStart), false, end).join().orElseThrow();
    }

    @Test
    void archivesHalfOpenPeriodsOnceAndKeepsHistoryAcrossPruneAndRestart() throws Exception {
        long tracking = at("2026-11-28T10:00"), d1 = at("2026-11-28T23:30"), w1 = at("2026-11-29T22:00"),
                d2 = at("2026-11-29T23:30"), m1 = at("2026-11-30T18:00");
        Path file = dir.resolve("data.db");
        try (Database db = Database.open(file)) {
            RecapRepository repository = new RecapRepository(db);
            assertEquals(tracking, repository.startTracking(tracking).join());
            assertEquals(tracking, repository.startTracking(tracking + 999).join(), "first start is kept");

            StatsBuffer buffer = new StatsBuffer();
            buffer.add(alex, Metric.PLACED, at("2026-11-28T12:00"), 5);
            buffer.addSpan(alex, Metric.ONLINE_MS, at("2026-11-28T12:00"), at("2026-11-28T13:00"));
            buffer.add(bob, Metric.MINED, d1 - 1, 2);
            buffer.add(alex, Metric.PLACED, d1, 7); // exactly on the cut-off: next period
            buffer.peak(at("2026-11-28T12:00"), 2);
            Recap daily = archive(repository, buffer, RecapKind.DAILY, d1, tracking);
            assertEquals(at("2026-11-27T23:30"), daily.start());
            assertEquals(tracking, daily.trackedFrom(), "first period marked as partial");
            assertEquals(5, daily.total(Metric.PLACED));
            assertEquals(2, daily.total(Metric.MINED));
            assertEquals(3_600_000, daily.total(Metric.ONLINE_MS));
            assertEquals(Set.of(alex, bob), daily.values().keySet());
            assertEquals(2, daily.peak());
            assertTrue(daily.newRecords().isEmpty(), "the first day sets no record");
            assertFalse(repository.archive(new StatsBuffer().take(), RecapKind.DAILY, daily.start(), d1, tracking, false, d1 + 5)
                    .join().isPresent(), "re-archiving the same end never creates or broadcasts again");

            buffer.add(carol, Metric.PLACED, at("2026-11-29T15:00"), 100_000);
            buffer.add(alex, Metric.WALK_CM, at("2026-11-29T21:59"), 500);
            Recap weekly = archive(repository, buffer, RecapKind.WEEKLY, w1, tracking);
            assertEquals(100_012, weekly.total(Metric.PLACED), "weekly sums its own period, not daily recaps");
            assertEquals(Set.of(alex, bob, carol), weekly.values().keySet());

            Recap second = archive(repository, buffer, RecapKind.DAILY, d2, tracking);
            assertEquals(100_007, second.total(Metric.PLACED));
            assertEquals(Set.of(RecordType.PLACED), second.newRecords(), "players tie (2 = 2) is no new record");
            assertEquals(1, second.milestones().size());
            assertEquals("placed_100000", second.milestones().getFirst().id());
            assertEquals(second.newRecords(), repository.latest(RecapKind.DAILY).join().orElseThrow().newRecords(), "same on reload");

            buffer.add(dave, Metric.MINED, at("2026-11-30T12:00"), 1);
            Recap monthly = archive(repository, buffer, RecapKind.MONTHLY, m1, tracking);
            assertEquals(100_012, monthly.total(Metric.PLACED));
            assertEquals(3, monthly.total(Metric.MINED));
            assertEquals(1, monthly.milestones().size(), "milestones of the period are listed");
            assertEquals(1L, db.transaction(c -> {
                try (var s = c.createStatement(); var r = s.executeQuery("SELECT COUNT(*) FROM stat_buckets")) {
                    return r.getLong(1);
                }
            }).join(), "buckets every kind archived past are pruned");

            var history = repository.history().join();
            assertEquals(100_012, history.totals().get(Metric.PLACED));
            assertEquals(3, history.totals().get(Metric.MINED), "daily archive plus newer buckets");
            assertEquals(1, history.milestones().size());
            assertEquals(d2, history.records().stream().filter(r -> r.type() == RecordType.PLACED).findFirst().orElseThrow().periodEnd());
        }
        try (Database db = Database.open(file)) {
            RecapRepository repository = new RecapRepository(db);
            LocalDate day = LocalDate.of(2026, 11, 29);
            Recap reloaded = repository.endingIn(RecapKind.DAILY, day.atStartOfDay(BERLIN).toInstant().toEpochMilli(),
                    day.plusDays(1).atStartOfDay(BERLIN).toInstant().toEpochMilli()).join().orElseThrow();
            assertEquals(d2, reloaded.end());
            assertEquals(100_007, reloaded.total(Metric.PLACED));
            assertEquals(tracking, repository.history().join().trackingStart());
            assertEquals(java.util.Map.of(RecapKind.DAILY, d2, RecapKind.WEEKLY, w1, RecapKind.MONTHLY, m1), repository.latestEnds().join());
        }
    }

    @Test
    void historyWithoutTrackingSaysNotRecorded() throws Exception {
        try (Database db = Database.open(dir.resolve("empty.db"))) {
            var history = new RecapRepository(db).history().join();
            assertEquals(null, history.trackingStart());
            assertTrue(history.totals().isEmpty() && history.records().isEmpty() && history.milestones().isEmpty());
        }
    }
}
