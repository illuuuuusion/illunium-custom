package de.illunium.custom.history;

import static de.illunium.custom.core.command.Chat.error;
import static de.illunium.custom.recap.RecapFormatter.distance;
import static de.illunium.custom.recap.RecapFormatter.duration;
import static de.illunium.custom.recap.RecapFormatter.link;
import static de.illunium.custom.recap.RecapFormatter.number;

import de.illunium.custom.core.command.Chat;
import de.illunium.custom.core.module.FeatureModule;
import de.illunium.custom.core.module.ModuleContext;
import de.illunium.custom.playtime.PlaytimeReadService;
import de.illunium.custom.recap.Metric;
import de.illunium.custom.recap.Recap.Best;
import de.illunium.custom.recap.Recap.Milestone;
import de.illunium.custom.recap.Recap.RecordType;
import de.illunium.custom.recap.Recap.Threshold;
import de.illunium.custom.recap.RecapKind;
import de.illunium.custom.recap.RecapModule;
import de.illunium.custom.recap.RecapRepository;
import de.illunium.custom.recap.RecapRepository.History;
import de.illunium.custom.recap.RecapSettings;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;

/**
 * {@code /history} (Patch v1.6 §2): world age, community, totals, records and milestones of the Forever-World. Read
 * only: everything comes from the recap archive and newer buckets in one queued DB read, nothing is rebuilt from
 * offline players. Without the recap module the stored history is still shown. No data before v1.6 is invented;
 * the pre-v1.6 {@code /playtime} total is shown separately and is never mixed into the v1.6 totals.
 */
public final class HistoryModule implements FeatureModule, BasicCommand {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final RecapModule recap;
    private final PlaytimeReadService playtime;
    private ModuleContext context;
    private RecapRepository repository;
    private RecapSettings settings;
    private LocalDate launch;

    public HistoryModule(RecapModule recap, PlaytimeReadService playtime) {
        this.recap = recap;
        this.playtime = playtime;
    }

    @Override
    public String id() {
        return "history";
    }

    @Override
    public void enable(ModuleContext context) {
        launch = launchDate(context.settings().get("launch-date", ""));
        settings = recap.available() ? recap.settings() : RecapSettings.parse(context.plugin().getConfig().getConfigurationSection("recap"));
        this.context = context;
        repository = new RecapRepository(context.database());
        context.plugin().registerCommand("history", "Chronik der Forever-World", List.of(), this);
    }

    static LocalDate launchDate(Object value) {
        if (!(value instanceof String text)) throw new IllegalArgumentException("history.launch-date must be a quoted 'YYYY-MM-DD' or ''");
        if (text.isBlank()) return null;
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("history.launch-date must be 'YYYY-MM-DD' or '', got '" + text + "'");
        }
    }

    @Override
    public void disable() {
    }

    /** OPs and configured test accounts are no community members. */
    private Set<UUID> excluded() {
        Set<UUID> ids = context.plugin().getServer().getOperators().stream().map(OfflinePlayer::getUniqueId).collect(Collectors.toSet());
        ids.addAll(settings.excluded());
        return ids;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        String sub = args.length == 0 ? "" : args[0].toLowerCase(java.util.Locale.ROOT);
        if (args.length > 1 || !List.of("", "milestones", "records").contains(sub)) {
            sender.sendMessage(error("Usage: /history [milestones|records]"));
            return;
        }
        Set<UUID> excluded = excluded();
        Set<UUID> community = new HashSet<>(context.identities().knownPlayers().keySet());
        community.removeAll(excluded);
        CompletableFuture<Map<UUID, Long>> times = sub.isEmpty() && playtime.available() ? playtime.snapshot() : CompletableFuture.completedFuture(null);
        context.reply(repository.history().thenCombine(times, (history, totals) -> switch (sub) {
            case "milestones" -> milestones(history, settings.zone());
            case "records" -> records(history, settings.zone());
            default -> overview(history, community.size(), totals == null ? null
                    : totals.entrySet().stream().filter(e -> !excluded.contains(e.getKey())).mapToLong(Map.Entry::getValue).sum());
        }), sender, sender::sendMessage);
    }

    Component overview(History h, int community, Long playtimeSeconds) {
        ZoneId zone = settings.zone();
        TextComponent.Builder b = header("CHRONIK");
        LocalDate today = LocalDate.now(zone);
        line(b, launch == null ? text("Projektstart nicht hinterlegt", NamedTextColor.GRAY)
                : stat("Projektstart", launch.format(DATE)).append(text(" · ", NamedTextColor.DARK_GRAY))
                .append(stat("Weltalter", number(Math.max(0, ChronoUnit.DAYS.between(launch, today))) + " Tage")));
        line(b, stat("Community", community + " Spieler"));
        if (h.trackingStart() == null) {
            line(b, text("Gemeinschaftsstatistiken: noch nicht erfasst", NamedTextColor.GRAY));
        } else {
            line(b, stat("Erfassung seit", DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(zone).format(Instant.ofEpochMilli(h.trackingStart()))));
            if (!recap.available()) line(b, text("Recap-Erfassung deaktiviert – gezeigt wird die gespeicherte Historie.", NamedTextColor.DARK_GRAY));
            Map<Metric, Long> t = h.totals();
            line(b, stat("Gemeinsame Online-Zeit", duration(t.getOrDefault(Metric.ONLINE_MS, 0L))));
            line(b, pair("Blöcke platziert", number(t.getOrDefault(Metric.PLACED, 0L)), "Abgebaut", number(t.getOrDefault(Metric.MINED, 0L))));
            line(b, pair("Mob-Kills", number(t.getOrDefault(Metric.MOBS, 0L)), "Verzauberungen", number(t.getOrDefault(Metric.ENCHANTS, 0L))));
            line(b, pair("Zu Fuß", distance(t.getOrDefault(Metric.WALK_CM, 0L)), "Elytra", distance(t.getOrDefault(Metric.ELYTRA_CM, 0L)))
                    .append(sep()).append(stat("Angelfänge", number(t.getOrDefault(Metric.FISH, 0L)))));
            line(b, pair("Totems", number(t.getOrDefault(Metric.TOTEMS, 0L)), "Tode", number(t.getOrDefault(Metric.DEATHS, 0L)))
                    .append(sep()).append(stat("Spawn-Teleports", number(t.getOrDefault(Metric.SPAWNS, 0L)))));
        }
        if (playtimeSeconds != null) {
            line(b, stat("Historische /playtime-Summe", duration(playtimeSeconds * 1000))
                    .append(text(" (seit Playtime-Modul, ohne Vanish-Filter, separat)", NamedTextColor.DARK_GRAY)));
        }
        b.append(Component.newline());
        for (Best best : h.records()) {
            if (best.type() != RecordType.PEAK) line(b, stat(best.type().title, recordValue(best) + " (" + date(best.periodEnd(), zone) + ")"));
        }
        if (h.records().isEmpty()) line(b, stat("Rekorde", "noch nicht erfasst"));
        line(b, text("Meilensteine: " + h.milestones().size() + " erreicht – ", NamedTextColor.GRAY).append(link("/history milestones", "/history milestones"))
                .append(sep()).append(link("/history records", "/history records")));
        TextComponent.Builder recaps = Component.text().append(text("Rückblicke: ", NamedTextColor.GRAY));
        for (RecapKind kind : RecapKind.values()) {
            if (kind != RecapKind.DAILY) recaps.append(text(" · ", NamedTextColor.DARK_GRAY));
            Long end = h.latest().get(kind);
            recaps.append(end == null ? text(kind.label + " –", NamedTextColor.DARK_GRAY)
                    : link("/recap " + kind.key() + " " + DateTimeFormatter.ISO_LOCAL_DATE.withZone(zone).format(Instant.ofEpochMilli(end)),
                    kind.label + " " + date(end, zone)));
        }
        line(b, recaps.build());
        return footer(b);
    }

    static Component records(History h, ZoneId zone) {
        TextComponent.Builder b = header("REKORDE");
        for (RecordType type : RecordType.values()) {
            Best best = h.records().stream().filter(r -> r.type() == type).findFirst().orElse(null);
            line(b, stat(type.title, best == null ? "noch nicht erfasst" : recordValue(best) + " (" + date(best.periodEnd(), zone) + ")"));
        }
        line(b, text("Rekordtage stammen aus den gespeicherten Daily-Recaps (ab v1.6).", NamedTextColor.DARK_GRAY));
        return footer(b);
    }

    static Component milestones(History h, ZoneId zone) {
        TextComponent.Builder b = header("MEILENSTEINE");
        if (h.milestones().isEmpty()) line(b, text("Noch keine Meilensteine erreicht.", NamedTextColor.GRAY));
        for (Milestone m : h.milestones()) {
            Threshold t = Threshold.byId(m.id());
            if (t == null) continue;
            String value = t.metric == Metric.ONLINE_MS ? duration(m.value()) : number(m.value()) + " Blöcke";
            line(b, text("✔ " + t.title, NamedTextColor.GOLD).append(text(" – " + date(m.reachedAt(), zone) + ", Stand " + value, NamedTextColor.GRAY)));
        }
        return footer(b);
    }

    private static String recordValue(Best best) {
        return switch (best.type()) {
            case PLAYERS -> best.value() + " Spieler";
            case PEAK -> best.value() + " gleichzeitig";
            case PLACED -> number(best.value()) + " Blöcke";
            case ONLINE -> duration(best.value());
        };
    }

    private static String date(long millis, ZoneId zone) {
        return DATE.withZone(zone).format(Instant.ofEpochMilli(millis));
    }

    private static TextComponent.Builder header(String title) {
        return Component.text().append(text("══════════ ILLUNIUM | " + title + " ══════════", NamedTextColor.GOLD).decorate(TextDecoration.BOLD));
    }

    private static Component footer(TextComponent.Builder b) {
        line(b, text("═══════════════════════════════════════════", NamedTextColor.GOLD));
        return b.build();
    }

    private static void line(TextComponent.Builder b, Component line) {
        b.append(Component.newline()).append(line);
    }

    private static Component text(String text, NamedTextColor color) {
        return Component.text(text, color);
    }

    private static Component sep() {
        return text(" | ", NamedTextColor.DARK_GRAY);
    }

    private static Component stat(String label, String value) {
        return text(label + ": ", NamedTextColor.GRAY).append(text(value, NamedTextColor.WHITE));
    }

    private static Component pair(String a, String av, String b, String bv) {
        return stat(a, av).append(sep()).append(stat(b, bv));
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return args.length <= 1 ? Chat.complete(args, Stream.of("milestones", "records")) : List.of();
    }

    @Override
    public String permission() {
        return "illuniumcustom.use";
    }
}
