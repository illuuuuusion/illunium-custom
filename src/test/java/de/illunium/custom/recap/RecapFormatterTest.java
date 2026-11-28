package de.illunium.custom.recap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class RecapFormatterTest {

    private static final long DAY = 86_400_000L;
    private final Map<UUID, String> names = new HashMap<>();

    private UUID player(String name) {
        UUID id = UUID.randomUUID();
        names.put(id, name);
        return id;
    }

    private static Recap recap(RecapKind kind, long end, Map<UUID, Map<Metric, Long>> values) {
        return new Recap(kind, end - DAY, end, end - DAY, false, 2, values, Set.of(), List.of());
    }

    @Test
    void highlightsRotateDailySkipZerosAndShareTies() {
        UUID a = player("Alex"), b = player("Bea");
        Map<UUID, Map<Metric, Long>> values = Map.of(
                a, Map.of(Metric.PLACED, 10L, Metric.MOBS, 4L, Metric.WALK_CM, 100L),
                b, Map.of(Metric.PLACED, 10L, Metric.MINED, 3L));
        var day0 = RecapFormatter.highlights(recap(RecapKind.DAILY, 0, values));
        assertEquals(List.of("Baumeister", "Bergarbeiter", "Jäger"), day0.stream().map(RecapFormatter.Highlight::title).toList());
        assertEquals(Set.of(a, b), Set.copyOf(day0.getFirst().players()), "tie lists both");
        var day1 = RecapFormatter.highlights(recap(RecapKind.DAILY, DAY, values));
        assertEquals(List.of("Bergarbeiter", "Jäger", "Entdecker"), day1.stream().map(RecapFormatter.Highlight::title).toList(),
                "rotated by one; Verzauberer has no value and is skipped");
        var weekly = RecapFormatter.highlights(recap(RecapKind.WEEKLY, 0, values));
        assertEquals(4, weekly.size(), "at most five, zero categories never celebrated");
        assertTrue(RecapFormatter.highlights(recap(RecapKind.DAILY, 0, Map.of())).isEmpty());
    }

    @Test
    void broadcastListsAtMostTenNamesAndTheDetailPaginates() {
        Map<UUID, Map<Metric, Long>> values = new HashMap<>();
        for (int i = 0; i < 25; i++) values.put(player(String.format("P%02d", i)), Map.of(Metric.ONLINE_MS, 3_600_000L));
        Recap recap = recap(RecapKind.DAILY, 1_764_369_000_000L, values);
        ZoneId zone = ZoneId.of("Europe/Berlin");
        String broadcast = plain(RecapFormatter.render(recap, zone, names::get, 0));
        assertTrue(broadcast.contains("DAILY RECAP"));
        assertTrue(broadcast.contains("25 aktiv gewesen"));
        assertTrue(broadcast.contains("Gemeinsame Online-Zeit: 25h 0m"));
        assertTrue(broadcast.contains("Namensliste: /recap daily 2025-11-28"), broadcast);
        assertFalse(broadcast.contains("P00"));
        String page1 = plain(RecapFormatter.render(recap, zone, names::get, 1));
        assertTrue(page1.contains("P00") && page1.contains("P19") && !page1.contains("P20"), page1);
        assertTrue(page1.contains("Namen Seite 1/2"));
        String page2 = plain(RecapFormatter.render(recap, zone, names::get, 2));
        assertTrue(page2.contains("P24") && !page2.contains("P19"));
    }

    @Test
    void numbersUseGermanFormats() {
        assertEquals("28.492", RecapFormatter.number(28_492));
        assertEquals("63h 42m", RecapFormatter.duration((63 * 60 + 42) * 60_000L + 59_000));
        assertEquals("127,4 km", RecapFormatter.distance(12_740_000));
        assertEquals("830 m", RecapFormatter.distance(83_050));
    }

    private static String plain(net.kyori.adventure.text.Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }
}
