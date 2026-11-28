package de.illunium.custom.recap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class StatsBufferTest {

    private static final long B = RecapSettings.BUCKET_MS;
    private final UUID alex = UUID.randomUUID();

    @Test
    void spansAreSplitExactlyAtBucketBoundaries() {
        StatsBuffer buffer = new StatsBuffer();
        buffer.addSpan(alex, Metric.ONLINE_MS, 10 * B - 400, 10 * B + 600);
        var sums = buffer.take().sums();
        assertEquals(400L, sums.get(new StatsBuffer.Key(9 * B, alex, Metric.ONLINE_MS)));
        assertEquals(600L, sums.get(new StatsBuffer.Key(10 * B, alex, Metric.ONLINE_MS)));
        assertTrue(buffer.isEmpty());
    }

    @Test
    void anEventAtTheCutOffBelongsToTheNextBucketAndNothingIsNegative() {
        StatsBuffer buffer = new StatsBuffer();
        buffer.add(alex, Metric.PLACED, 10 * B, 3);
        buffer.add(alex, Metric.PLACED, 10 * B - 1, 2);
        buffer.add(alex, Metric.WALK_CM, 10 * B, -50);
        buffer.addSpan(alex, Metric.ONLINE_MS, 5, 5);
        var sums = buffer.take().sums();
        assertEquals(3L, sums.get(new StatsBuffer.Key(10 * B, alex, Metric.PLACED)));
        assertEquals(2L, sums.get(new StatsBuffer.Key(9 * B, alex, Metric.PLACED)));
        assertEquals(2, sums.size());
    }

    @Test
    void failedSnapshotsAreMergedBackWithNewerDeltas() {
        StatsBuffer buffer = new StatsBuffer();
        buffer.add(alex, Metric.MINED, B, 4);
        buffer.peak(B, 3);
        StatsBuffer.Snapshot failed = buffer.take();
        buffer.add(alex, Metric.MINED, B, 1);
        buffer.peak(B, 2);
        buffer.restore(failed);
        StatsBuffer.Snapshot retry = buffer.take();
        assertEquals(5L, retry.sums().get(new StatsBuffer.Key(B, alex, Metric.MINED)));
        assertEquals(3, retry.peaks().get(B));
    }
}
