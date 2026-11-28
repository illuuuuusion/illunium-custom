package de.illunium.custom.recap;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;

/**
 * Validated {@code recap:} settings and the cut-off schedule (Patch v1.6 §7.1). Periods are half-open
 * {@code [previous end, end)} and gapless per kind; ends are real wall-clock times in {@link #zone}, DST included.
 */
public record RecapSettings(ZoneId zone, LocalTime daily, DayOfWeek weeklyDay, LocalTime weekly, LocalTime monthly,
                            boolean broadcastMissed, boolean includeVisibleSurvivalOps, Set<UUID> excluded) {

    /** Statistics are bucketed in 30 minutes; every cut-off must fall on a bucket boundary. */
    public static final long BUCKET_MS = 30 * 60_000L;

    public static RecapSettings defaults() {
        return parse(new MemoryConfiguration());
    }

    /** {@code section} may be null (defaults). Throws {@link IllegalArgumentException} naming every bad key. */
    public static RecapSettings parse(ConfigurationSection section) {
        ConfigurationSection s = section == null ? new MemoryConfiguration() : section;
        ZoneId zone;
        try {
            zone = ZoneId.of(string(s, "timezone", "Europe/Berlin"));
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("recap.timezone: unknown time zone " + s.get("timezone"));
        }
        DayOfWeek day;
        try {
            day = DayOfWeek.valueOf(string(s, "weekly-day", "SUNDAY").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("recap.weekly-day: must be MONDAY..SUNDAY");
        }
        Set<UUID> excluded = new HashSet<>();
        Object list = s.get("excluded-uuids", List.of());
        if (!(list instanceof List<?> entries)) throw new IllegalArgumentException("recap.excluded-uuids: must be a list of UUIDs");
        for (Object entry : entries) {
            try {
                excluded.add(UUID.fromString(String.valueOf(entry)));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("recap.excluded-uuids: not a UUID: " + entry);
            }
        }
        RecapSettings settings = new RecapSettings(zone, time(s, "daily", "23:30"), day, time(s, "weekly", "22:00"),
                time(s, "monthly", "18:00"), bool(s, "broadcast-missed", false), bool(s, "include-visible-survival-ops", false),
                Set.copyOf(excluded));
        // Odd zone offsets (e.g. +05:45) would cut through a bucket; checked on the real upcoming ends.
        Instant now = Instant.now();
        for (RecapKind kind : RecapKind.values()) {
            if (settings.nextEnd(kind, now).toEpochMilli() % BUCKET_MS != 0) {
                throw new IllegalArgumentException("recap.timezone: " + zone + " does not align with 30-minute statistics");
            }
        }
        return settings;
    }

    /** The first cut-off of {@code kind} strictly after {@code after}. */
    public Instant nextEnd(RecapKind kind, Instant after) {
        LocalDate today = after.atZone(zone).toLocalDate();
        Instant candidate = end(kind, today);
        return candidate.isAfter(after) ? candidate : end(kind, switch (kind) {
            case DAILY -> today.plusDays(1);
            case WEEKLY -> today.with(TemporalAdjusters.next(weeklyDay));
            case MONTHLY -> YearMonth.from(today).plusMonths(1).atDay(1);
        });
    }

    /** The cut-off of {@code kind} before {@code end}, i.e. the start of the period ending at {@code end}. */
    public Instant previousEnd(RecapKind kind, Instant end) {
        Instant e = nextEnd(kind, end.minus(Duration.ofDays(kind == RecapKind.MONTHLY ? 32 : 8)));
        for (Instant n = nextEnd(kind, e); n.isBefore(end); n = nextEnd(kind, n)) {
            e = n;
        }
        return e;
    }

    /** The cut-off of the period that contains {@code date} (today's, this week's or this month's). */
    private Instant end(RecapKind kind, LocalDate date) {
        return switch (kind) {
            case DAILY -> ZonedDateTime.of(date, daily, zone).toInstant();
            case WEEKLY -> ZonedDateTime.of(date.with(TemporalAdjusters.nextOrSame(weeklyDay)), weekly, zone).toInstant();
            case MONTHLY -> ZonedDateTime.of(YearMonth.from(date).atEndOfMonth(), monthly, zone).toInstant();
        };
    }

    private static LocalTime time(ConfigurationSection s, String key, String fallback) {
        String value = string(s, key, fallback);
        LocalTime time;
        try {
            time = LocalTime.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("recap." + key + ": must be HH:MM, got '" + value + "'");
        }
        if (time.getSecond() != 0 || time.getNano() != 0 || time.getMinute() % 30 != 0) {
            throw new IllegalArgumentException("recap." + key + ": must be on the full or half hour, got '" + value + "'");
        }
        return time;
    }

    private static String string(ConfigurationSection s, String key, String fallback) {
        Object value = s.get(key, fallback);
        if (!(value instanceof String text)) throw new IllegalArgumentException("recap." + key + ": must be a quoted string");
        return text;
    }

    private static boolean bool(ConfigurationSection s, String key, boolean fallback) {
        if (!(s.get(key, fallback) instanceof Boolean value)) throw new IllegalArgumentException("recap." + key + ": must be true or false");
        return value;
    }
}
