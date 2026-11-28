package de.illunium.custom.history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.illunium.custom.recap.Recap;
import de.illunium.custom.recap.RecapRepository.History;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class HistoryModuleTest {

    @Test
    void launchDateIsOptionalButNeverGuessed() {
        assertNull(HistoryModule.launchDate(""));
        assertEquals(LocalDate.of(2026, 3, 1), HistoryModule.launchDate("2026-03-01"));
        assertThrows(IllegalArgumentException.class, () -> HistoryModule.launchDate("01.03.2026"));
        assertThrows(IllegalArgumentException.class, () -> HistoryModule.launchDate(20260301));
    }

    @Test
    void missingHistoryIsShownAsNotRecordedInsteadOfZero() {
        History empty = new History(null, Map.of(), List.of(), List.of(), Map.of());
        ZoneId zone = ZoneId.of("Europe/Berlin");
        String records = PlainTextComponentSerializer.plainText().serialize(HistoryModule.records(empty, zone));
        assertTrue(records.contains("Aktivster Tag: noch nicht erfasst"), records);
        assertTrue(PlainTextComponentSerializer.plainText().serialize(HistoryModule.milestones(empty, zone)).contains("Noch keine Meilensteine"));
        History one = new History(0L, Map.of(), List.of(), List.of(new Recap.Milestone("online_1000h", 1_764_369_000_000L, 3_600_000_000L)), Map.of());
        String milestones = PlainTextComponentSerializer.plainText().serialize(HistoryModule.milestones(one, zone));
        assertTrue(milestones.contains("1.000 Stunden Community-Spielzeit – 28.11.2025, Stand 1.000h 0m"), milestones);
    }
}
