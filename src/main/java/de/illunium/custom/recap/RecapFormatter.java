package de.illunium.custom.recap;

import de.illunium.custom.recap.Recap.Milestone;
import de.illunium.custom.recap.Recap.RecordType;
import de.illunium.custom.recap.Recap.Threshold;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.ToLongFunction;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

/** Chat rendering of recaps (Patch v1.6 §7.3): one compact block per message, no coordinates or chat contents. */
public final class RecapFormatter {

    static final int PUBLIC_NAMES = 10, NAMES_PER_PAGE = 20;
    private static final String RULE = "═══════════════════════════════════════════";

    private RecapFormatter() {
    }

    /** One highlight category; tied players share it. */
    record Highlight(String title, String unit, List<UUID> players, long value) {
    }

    private record Category(String title, String unit, ToLongFunction<Map<Metric, Long>> value) {
    }

    private static final List<Category> CATEGORIES = List.of(
            new Category("Baumeister", "Blöcke platziert", l -> l.getOrDefault(Metric.PLACED, 0L)),
            new Category("Bergarbeiter", "Blöcke abgebaut", l -> l.getOrDefault(Metric.MINED, 0L)),
            new Category("Jäger", "Mob-Kills", l -> l.getOrDefault(Metric.MOBS, 0L)),
            new Category("Verzauberer", "Verzauberungen", l -> l.getOrDefault(Metric.ENCHANTS, 0L)),
            new Category("Entdecker", "", l -> l.getOrDefault(Metric.WALK_CM, 0L) + l.getOrDefault(Metric.ELYTRA_CM, 0L)),
            new Category("Angler", "Angelfänge", l -> l.getOrDefault(Metric.FISH, 0L)));

    /**
     * Up to {@code kind.highlights} categories in fixed priority, rotated by one per day of the period end so
     * consecutive recaps feature different categories. Categories whose best value is 0 are skipped.
     */
    static List<Highlight> highlights(Recap recap) {
        List<Highlight> result = new ArrayList<>();
        int offset = (int) Math.floorMod(Math.floorDiv(recap.end(), 86_400_000L), (long) CATEGORIES.size());
        for (int i = 0; i < CATEGORIES.size() && result.size() < recap.kind().highlights; i++) {
            Category category = CATEGORIES.get((offset + i) % CATEGORIES.size());
            long best = 0;
            List<UUID> players = new ArrayList<>();
            for (UUID player : recap.values().keySet()) {
                long value = category.value().applyAsLong(recap.values().get(player));
                if (value > best) {
                    best = value;
                    players.clear();
                }
                if (value == best && value > 0) players.add(player);
            }
            if (best > 0) result.add(new Highlight(category.title(), category.unit(), List.copyOf(players), best));
        }
        return result;
    }

    /** The broadcast and the first lines of the private detail. {@code page} 0 = broadcast (at most ten names). */
    public static Component render(Recap recap, ZoneId zone, Function<UUID, String> names, int page) {
        DateTimeFormatter short_ = DateTimeFormatter.ofPattern("dd.MM. HH:mm", Locale.GERMANY).withZone(zone);
        String command = "/recap " + recap.kind().key() + " " + DateTimeFormatter.ISO_LOCAL_DATE.withZone(zone).format(Instant.ofEpochMilli(recap.end()));
        TextComponent.Builder b = Component.text();
        b.append(Component.text("══════════ ILLUNIUM | " + recap.kind().label.toUpperCase(Locale.ROOT) + " RECAP ══════════",
                NamedTextColor.GOLD, TextDecoration.BOLD));
        line(b, Component.text("Zeitraum: " + short_.format(Instant.ofEpochMilli(recap.start())) + " – "
                + short_.format(Instant.ofEpochMilli(recap.end())), NamedTextColor.GRAY)
                .append(recap.late() ? Component.text(" (nachgetragen)", NamedTextColor.DARK_GRAY) : Component.empty()));
        if (recap.trackedFrom() > recap.start()) {
            line(b, Component.text("Erfassung seit " + short_.format(Instant.ofEpochMilli(recap.trackedFrom())) + " – Zeitraum unvollständig", NamedTextColor.DARK_GRAY));
        }
        b.append(Component.newline());
        List<String> players = recap.values().keySet().stream().map(names).sorted(String.CASE_INSENSITIVE_ORDER).toList();
        line(b, stat("Spieler", players.size() + " aktiv gewesen", "Peak", recap.peak() + " gleichzeitig"));
        if (page == 0 && players.size() > PUBLIC_NAMES) {
            line(b, Component.text("Namensliste: ", NamedTextColor.GRAY).append(link(command, command)));
        } else if (!players.isEmpty()) {
            int pages = Math.max(1, (players.size() + NAMES_PER_PAGE - 1) / NAMES_PER_PAGE), p = Math.max(1, Math.min(page, pages));
            List<String> shown = page == 0 ? players : players.subList((p - 1) * NAMES_PER_PAGE, Math.min(players.size(), p * NAMES_PER_PAGE));
            line(b, Component.text("Dabei: ", NamedTextColor.GRAY).append(Component.text(String.join(", ", shown), NamedTextColor.WHITE)));
            if (page > 0 && pages > 1) {
                line(b, Component.text("Namen Seite " + p + "/" + pages + (p < pages ? " – weiter: " : ""), NamedTextColor.GRAY)
                        .append(p < pages ? link(command + " " + (p + 1), command + " " + (p + 1)) : Component.empty()));
            }
        }
        line(b, stat("Gemeinsame Online-Zeit", duration(recap.total(Metric.ONLINE_MS)), null, null));
        line(b, stat("Blöcke platziert", number(recap.total(Metric.PLACED)), "Abgebaut", number(recap.total(Metric.MINED))));
        line(b, stat("Mob-Kills", number(recap.total(Metric.MOBS)), "Verzauberungen", number(recap.total(Metric.ENCHANTS))));
        line(b, stat("Zu Fuß", distance(recap.total(Metric.WALK_CM)), "Elytra", distance(recap.total(Metric.ELYTRA_CM)))
                .append(Component.text(" | ", NamedTextColor.DARK_GRAY)).append(stat("Angelfänge", number(recap.total(Metric.FISH)), null, null)));
        line(b, stat("Totems", number(recap.total(Metric.TOTEMS)), "Tode", number(recap.total(Metric.DEATHS)))
                .append(Component.text(" | ", NamedTextColor.DARK_GRAY)).append(stat("Spawn-Teleports", number(recap.total(Metric.SPAWNS)), null, null)));

        List<Highlight> highlights = highlights(recap);
        if (!highlights.isEmpty()) b.append(Component.newline());
        for (Highlight h : highlights) {
            String who = String.join(", ", h.players().stream().map(names).sorted(String.CASE_INSENSITIVE_ORDER).toList());
            String value = h.unit().isEmpty() ? distance(h.value()) + " unterwegs" : number(h.value()) + " " + h.unit();
            line(b, Component.text(h.title() + ": ", NamedTextColor.GOLD).append(Component.text(who, NamedTextColor.WHITE))
                    .append(Component.text(" – " + value + (h.players().size() > 1 ? " (gleichauf)" : ""), NamedTextColor.GRAY)));
        }
        if (!recap.newRecords().isEmpty() || !recap.milestones().isEmpty()) b.append(Component.newline());
        for (RecordType type : recap.newRecords()) {
            line(b, Component.text("Neuer Chronik-Rekord: " + type.title + " – " + recordValue(type, recap), NamedTextColor.LIGHT_PURPLE));
        }
        for (Milestone m : recap.milestones()) {
            Threshold t = Threshold.byId(m.id());
            line(b, Component.text("Meilenstein erreicht: " + (t == null ? m.id() : t.title), NamedTextColor.LIGHT_PURPLE));
        }
        b.append(Component.newline());
        line(b, Component.text("Alle Details: ", NamedTextColor.GRAY).append(link(command, "/recap " + recap.kind().key())));
        line(b, Component.text(RULE, NamedTextColor.GOLD));
        return b.build();
    }

    private static String recordValue(RecordType type, Recap recap) {
        return switch (type) {
            case PLAYERS -> recap.values().size() + " Spieler";
            case PEAK -> recap.peak() + " gleichzeitig";
            case PLACED -> number(recap.total(Metric.PLACED)) + " Blöcke";
            case ONLINE -> duration(recap.total(Metric.ONLINE_MS));
        };
    }

    private static void line(TextComponent.Builder b, Component line) {
        b.append(Component.newline()).append(line);
    }

    private static Component stat(String label, String value, String label2, String value2) {
        Component c = Component.text(label + ": ", NamedTextColor.GRAY).append(Component.text(value, NamedTextColor.WHITE));
        return label2 == null ? c : c.append(Component.text(" | ", NamedTextColor.DARK_GRAY))
                .append(Component.text(label2 + ": ", NamedTextColor.GRAY)).append(Component.text(value2, NamedTextColor.WHITE));
    }

    public static Component link(String command, String text) {
        return Component.text(text, NamedTextColor.AQUA).clickEvent(ClickEvent.runCommand(command))
                .hoverEvent(HoverEvent.showText(Component.text(command)));
    }

    public static String number(long value) {
        return String.format(Locale.GERMANY, "%,d", value);
    }

    /** Milliseconds as hours and minutes, e.g. {@code 63h 42m}. */
    public static String duration(long millis) {
        long minutes = millis / 60_000;
        return number(minutes / 60) + "h " + minutes % 60 + "m";
    }

    /** Centimetres as {@code 127,4 km} or {@code 830 m}. */
    public static String distance(long cm) {
        return cm >= 100_000 ? String.format(Locale.GERMANY, "%,.1f km", cm / 100_000.0) : number(cm / 100) + " m";
    }
}
