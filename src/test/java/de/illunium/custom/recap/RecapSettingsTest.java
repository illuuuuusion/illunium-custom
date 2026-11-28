package de.illunium.custom.recap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Cut-offs of Patch v1.6 §7.1 in Europe/Berlin: 23:30 daily, Sunday 22:00, last day of month 18:00. */
class RecapSettingsTest {

    private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");
    private final RecapSettings settings = RecapSettings.defaults();

    private static Instant at(String local) {
        return ZonedDateTime.of(java.time.LocalDateTime.parse(local), BERLIN).toInstant();
    }

    @Test
    void defaultsMatchThePlanAndThePackagedConfig() throws Exception {
        assertEquals(BERLIN, settings.zone());
        YamlConfiguration yaml = new YamlConfiguration();
        try (var in = getClass().getResourceAsStream("/config.yml")) {
            yaml.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
        }
        assertEquals(settings, RecapSettings.parse(yaml.getConfigurationSection("recap")));
    }

    @Test
    void dailyEndsAt2330AndAnEndBelongsToTheNextPeriod() {
        assertEquals(at("2026-11-28T23:30"), settings.nextEnd(RecapKind.DAILY, at("2026-11-28T12:00")));
        assertEquals(at("2026-11-29T23:30"), settings.nextEnd(RecapKind.DAILY, at("2026-11-28T23:30")), "strictly after");
        assertEquals(at("2026-11-28T23:30"), settings.nextEnd(RecapKind.DAILY, at("2026-11-28T23:29:59.999")));
        assertEquals(at("2026-11-27T23:30"), settings.previousEnd(RecapKind.DAILY, at("2026-11-28T23:30")));
    }

    @Test
    void weeklyEndsSunday2200() {
        assertEquals(at("2026-11-29T22:00"), settings.nextEnd(RecapKind.WEEKLY, at("2026-11-25T10:00")));
        assertEquals(at("2026-11-29T22:00"), settings.nextEnd(RecapKind.WEEKLY, at("2026-11-29T21:59")));
        assertEquals(at("2026-12-06T22:00"), settings.nextEnd(RecapKind.WEEKLY, at("2026-11-29T22:00")));
        assertEquals(at("2026-11-22T22:00"), settings.previousEnd(RecapKind.WEEKLY, at("2026-11-29T22:00")));
    }

    @Test
    void monthlyEndsOnTheLastDayAt1800ForEveryMonthLength() {
        assertEquals(at("2027-01-31T18:00"), settings.nextEnd(RecapKind.MONTHLY, at("2026-12-31T18:00")));
        assertEquals(at("2027-02-28T18:00"), settings.nextEnd(RecapKind.MONTHLY, at("2027-01-31T18:00")));
        assertEquals(at("2028-02-29T18:00"), settings.nextEnd(RecapKind.MONTHLY, at("2028-02-01T00:00")), "leap year");
        assertEquals(at("2027-04-30T18:00"), settings.nextEnd(RecapKind.MONTHLY, at("2027-04-30T17:59")));
        assertEquals(at("2027-05-31T18:00"), settings.nextEnd(RecapKind.MONTHLY, at("2027-04-30T18:00")));
        assertEquals(at("2027-03-31T18:00"), settings.previousEnd(RecapKind.MONTHLY, at("2027-04-30T18:00")));
    }

    @Test
    void daylightSavingKeepsLocalCutOffsAndPeriodsGapless() {
        Instant spring = settings.nextEnd(RecapKind.DAILY, at("2027-03-28T00:00")); // clocks jump 02:00 -> 03:00
        assertEquals(Duration.ofHours(23), Duration.between(settings.previousEnd(RecapKind.DAILY, spring), spring));
        Instant autumn = settings.nextEnd(RecapKind.DAILY, at("2027-10-31T00:00")); // 03:00 -> 02:00
        assertEquals(Duration.ofHours(25), Duration.between(settings.previousEnd(RecapKind.DAILY, autumn), autumn));
        assertEquals(23, autumn.atZone(BERLIN).getHour());

        for (RecapKind kind : RecapKind.values()) {
            Instant end = settings.nextEnd(kind, at("2026-11-28T00:00"));
            for (int i = 0; i < 120; i++) {
                Instant next = settings.nextEnd(kind, end);
                assertEquals(end, settings.previousEnd(kind, next), kind + " gapless at " + next);
                assertEquals(0, next.toEpochMilli() % RecapSettings.BUCKET_MS, "on a bucket boundary");
                end = next;
            }
        }
    }

    @Test
    void invalidSettingsAreRejectedWithTheKey() {
        assertInvalid("daily: '23:45'", "recap.daily");
        assertInvalid("daily: 23:30", "recap.daily"); // unquoted YAML sexagesimal number
        assertInvalid("weekly-day: SONNTAG", "recap.weekly-day");
        assertInvalid("timezone: Mars/Base", "recap.timezone");
        assertInvalid("timezone: Asia/Kathmandu", "recap.timezone"); // +05:45 cuts through buckets
        assertInvalid("excluded-uuids: [nope]", "recap.excluded-uuids");
        assertInvalid("broadcast-missed: 'yes'", "recap.broadcast-missed");
        UUID test = UUID.randomUUID();
        assertTrue(RecapSettings.parse(yaml("excluded-uuids: ['" + test + "']\ninclude-visible-survival-ops: true"))
                .excluded().contains(test));
    }

    private static void assertInvalid(String text, String key) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> RecapSettings.parse(yaml(text)));
        assertTrue(e.getMessage().contains(key), e.getMessage());
    }

    private static YamlConfiguration yaml(String text) {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(text);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return yaml;
    }
}
