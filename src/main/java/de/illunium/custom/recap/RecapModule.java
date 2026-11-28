package de.illunium.custom.recap;

import static de.illunium.custom.core.command.Chat.error;
import static de.illunium.custom.core.command.Chat.info;

import de.illunium.custom.core.command.Chat;
import de.illunium.custom.core.module.FeatureModule;
import de.illunium.custom.core.module.ModuleContext;
import de.illunium.custom.spawn.SpawnTeleportSucceeded;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Statistic;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockMultiPlaceEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityResurrectEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

/**
 * Daily, weekly and monthly community recaps (Patch v1.6 §7). Once a second every online player is sampled: online
 * time (wall clock, split exactly at bucket boundaries) and the deltas of the vanilla movement, fishing, mob-kill and
 * death statistics; place, break, enchant, totem and spawn come from events. Only eligible activity counts (visible,
 * survival/adventure, not excluded, OPs only if allowed): eligibility is the state at the last sample, so changes
 * apply exactly from the next one. Deltas are buffered per 30-minute bucket and written every
 * {@value #CHECKPOINT_MS} ms; a crash loses at most that. A due recap writes the buffer and its archive in one
 * transaction, at most one write is in flight, and only a newly inserted archive is broadcast. Main thread only.
 */
public final class RecapModule implements FeatureModule, Listener, BasicCommand {

    static final long CHECKPOINT_MS = 60_000, LATE_MS = 5 * 60_000, MAX_GAP_MS = 5 * 60_000, RETRY_MS = 10_000;

    private static final class Session {
        boolean eligible;
        long last, walk, elytra, fish, mobs, deaths;
    }

    private final StatsBuffer buffer = new StatsBuffer();
    private final Map<UUID, Session> sessions = new HashMap<>();
    private final Map<RecapKind, Long> lastEnd = new EnumMap<>(RecapKind.class);
    private ModuleContext context;
    private RecapSettings settings;
    private RecapRepository repository;
    private long trackingStart, nextWrite, retryAt;
    private BukkitTask timer;
    private boolean active;
    private CompletableFuture<Optional<Recap>> inFlight;
    private StatsBuffer.Snapshot writing;
    private RecapKind archivingKind;
    private long archivingEnd;

    @Override
    public String id() {
        return "recap";
    }

    @Override
    public void enable(ModuleContext context) {
        settings = RecapSettings.parse(context.settings());
        this.context = context;
        repository = new RecapRepository(context.database());
        long now = System.currentTimeMillis();
        trackingStart = repository.startTracking(now).join();
        lastEnd.putAll(repository.latestEnds().join());
        nextWrite = now + CHECKPOINT_MS;
        context.plugin().getServer().getOnlinePlayers().forEach(p -> begin(p, now));
        context.plugin().getServer().getPluginManager().registerEvents(this, context.plugin());
        context.visibility().onChange(this::visibilityChanged);
        context.plugin().registerCommand("recap", "Community-Rückblicke", List.of(), this);
        active = true;
        timer = context.plugin().getServer().getScheduler().runTaskTimer(context.plugin(), this::tick, 20, 20);
    }

    /** Whether recaps are being recorded (for {@code /history}). */
    public boolean available() {
        return active;
    }

    public RecapSettings settings() {
        return settings;
    }

    @Override
    public void disable() {
        if (!active) return;
        active = false;
        if (timer != null) timer.cancel();
        HandlerList.unregisterAll(this);
        long now = System.currentTimeMillis();
        context.plugin().getServer().getOnlinePlayers().forEach(p -> sample(p, now));
        sessions.clear();
        if (inFlight != null) settle(now, false);
        for (int attempt = 0; attempt < 3 && !buffer.isEmpty(); attempt++) {
            writing = buffer.take();
            inFlight = repository.save(writing).thenApply(v -> Optional.empty());
            settle(now, false);
        }
        if (!buffer.isEmpty()) context.plugin().getLogger().severe("Recap shutdown: uncommitted statistics remain; database unavailable");
    }

    // --- tracking ---

    private boolean eligible(Player player, GameMode mode) {
        UUID id = player.getUniqueId();
        return (mode == GameMode.SURVIVAL || mode == GameMode.ADVENTURE) && context.visibility().isPubliclyVisible(id)
                && !settings.excluded().contains(id) && (settings.includeVisibleSurvivalOps() || !player.isOp());
    }

    private boolean eligible(Player player) {
        return active && sessions.containsKey(player.getUniqueId()) && eligible(player, player.getGameMode());
    }

    private void begin(Player player, long now) {
        Session s = new Session();
        s.last = now;
        read(player, s);
        s.eligible = eligible(player, player.getGameMode());
        sessions.put(player.getUniqueId(), s);
    }

    private static void read(Player player, Session s) {
        s.walk = (long) player.getStatistic(Statistic.WALK_ONE_CM) + player.getStatistic(Statistic.SPRINT_ONE_CM)
                + player.getStatistic(Statistic.CROUCH_ONE_CM);
        s.elytra = player.getStatistic(Statistic.AVIATE_ONE_CM);
        s.fish = player.getStatistic(Statistic.FISH_CAUGHT);
        s.mobs = player.getStatistic(Statistic.MOB_KILLS);
        s.deaths = player.getStatistic(Statistic.DEATHS);
    }

    /**
     * Credits everything since the last sample under the eligibility of the last sample, then re-evaluates it.
     * Decreasing statistics (reset by an admin) only move the baseline; nothing is ever negative.
     */
    private void sample(Player player, long now) {
        UUID id = player.getUniqueId();
        Session s = sessions.get(id);
        if (s == null) return;
        Session before = new Session();
        before.walk = s.walk;
        before.elytra = s.elytra;
        before.fish = s.fish;
        before.mobs = s.mobs;
        before.deaths = s.deaths;
        read(player, s);
        if (s.eligible) {
            // A wall-clock jump forward is capped; one backwards credits nothing.
            if (now > s.last) buffer.addSpan(id, Metric.ONLINE_MS, Math.max(s.last, now - MAX_GAP_MS), now);
            buffer.add(id, Metric.WALK_CM, now, s.walk - before.walk);
            buffer.add(id, Metric.ELYTRA_CM, now, s.elytra - before.elytra);
            buffer.add(id, Metric.FISH, now, s.fish - before.fish);
            buffer.add(id, Metric.MOBS, now, s.mobs - before.mobs);
            buffer.add(id, Metric.DEATHS, now, s.deaths - before.deaths);
        }
        s.last = now;
        s.eligible = eligible(player, player.getGameMode());
    }

    private void count(Player player, Metric metric, long amount) {
        if (eligible(player)) buffer.add(player.getUniqueId(), metric, System.currentTimeMillis(), amount);
    }

    private void tick() {
        long now = System.currentTimeMillis();
        int eligible = 0;
        for (Player player : context.plugin().getServer().getOnlinePlayers()) {
            sample(player, now);
            Session s = sessions.get(player.getUniqueId());
            if (s != null && s.eligible) eligible++;
        }
        buffer.peak(now, eligible);
        if (inFlight != null) {
            if (!inFlight.isDone()) return;
            settle(now, true);
        }
        if (now < retryAt) return;
        Map.Entry<RecapKind, Long> due = due(now);
        if (now < nextWrite && due == null) return;
        writing = buffer.take();
        if (due == null) {
            inFlight = repository.save(writing).thenApply(v -> Optional.empty());
        } else {
            archivingKind = due.getKey();
            archivingEnd = due.getValue();
            Long last = lastEnd.get(archivingKind);
            long start = last != null ? last : settings.previousEnd(archivingKind, Instant.ofEpochMilli(archivingEnd)).toEpochMilli();
            inFlight = repository.archive(writing, archivingKind, start, archivingEnd, Math.max(start, trackingStart),
                    now - archivingEnd > LATE_MS, now);
        }
        nextWrite = now + CHECKPOINT_MS;
    }

    /** The earliest cut-off of any kind that is due and not yet archived. */
    private Map.Entry<RecapKind, Long> due(long now) {
        Map.Entry<RecapKind, Long> due = null;
        for (RecapKind kind : RecapKind.values()) {
            long end = settings.nextEnd(kind, Instant.ofEpochMilli(lastEnd.getOrDefault(kind, trackingStart))).toEpochMilli();
            if (end <= now && (due == null || end < due.getValue())) due = Map.entry(kind, end);
        }
        return due;
    }

    private void settle(long now, boolean announce) {
        try {
            Optional<Recap> recap = inFlight.join();
            if (archivingKind != null) {
                lastEnd.put(archivingKind, archivingEnd);
                if (announce) recap.ifPresent(r -> announce(r, now));
            }
        } catch (RuntimeException e) {
            buffer.restore(writing);
            retryAt = now + RETRY_MS;
            context.plugin().getLogger().log(Level.SEVERE, "Could not store recap statistics; retained for retry", e);
        }
        inFlight = null;
        writing = null;
        archivingKind = null;
    }

    /** On time: to everyone online. Late (server was offline): archived only, optionally the newest per kind. */
    private void announce(Recap recap, long now) {
        context.plugin().getLogger().info(recap.kind().label + " recap archived for period ending " + Instant.ofEpochMilli(recap.end())
                + (recap.late() ? " (late)" : ""));
        boolean newest = settings.nextEnd(recap.kind(), Instant.ofEpochMilli(recap.end())).toEpochMilli() > now;
        if (recap.late() && !(settings.broadcastMissed() && newest)) return;
        Component message = RecapFormatter.render(recap, settings.zone(), this::name, 0);
        context.plugin().getServer().getOnlinePlayers().forEach(p -> p.sendMessage(message));
    }

    private String name(UUID id) {
        return context.identities().name(id).orElse(id.toString().substring(0, 8));
    }

    private void visibilityChanged(UUID id) {
        Player player = context.plugin().getServer().getPlayer(id);
        if (player != null && active) sample(player, System.currentTimeMillis());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        begin(event.getPlayer(), System.currentTimeMillis());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        sample(event.getPlayer(), System.currentTimeMillis());
        sessions.remove(event.getPlayer().getUniqueId());
    }

    /** Fires before the change: credit the old mode, then apply the new one. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameMode(PlayerGameModeChangeEvent event) {
        sample(event.getPlayer(), System.currentTimeMillis());
        Session s = sessions.get(event.getPlayer().getUniqueId());
        if (s != null) s.eligible = eligible(event.getPlayer(), event.getNewGameMode());
    }

    /** Same rule as the leaderboard: multi-block placements (beds, doors) count each distinct position once. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!event.canBuild()) return;
        long count = event instanceof BlockMultiPlaceEvent multi
                ? multi.getReplacedBlockStates().stream().map(state -> state.getLocation()).distinct().count() : 1;
        count(event.getPlayer(), Metric.PLACED, count);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        count(event.getPlayer(), Metric.MINED, 1);
    }

    /** One successful enchanting-table use = one, regardless of how many enchantments it adds. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEnchant(EnchantItemEvent event) {
        count(event.getEnchanter(), Metric.ENCHANTS, 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTotem(EntityResurrectEvent event) {
        if (event.getHand() != null && event.getEntity() instanceof Player player) count(player, Metric.TOTEMS, 1);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSpawn(SpawnTeleportSucceeded event) {
        Player player = context.plugin().getServer().getPlayer(event.player());
        if (player != null) count(player, Metric.SPAWNS, 1);
    }

    // --- /recap ---

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        RecapKind kind = args.length == 0 ? RecapKind.DAILY : RecapKind.find(args[0]);
        if (kind == null || args.length > 3) {
            sender.sendMessage(error("Usage: /recap [daily|weekly|monthly] [JJJJ-MM-TT] [Seite]"));
            return;
        }
        CompletableFuture<Optional<Recap>> found;
        int page = 1;
        String missing;
        try {
            if (args.length >= 2) {
                LocalDate date = LocalDate.parse(args[1]);
                found = repository.endingIn(kind, date.atStartOfDay(settings.zone()).toInstant().toEpochMilli(),
                        date.plusDays(1).atStartOfDay(settings.zone()).toInstant().toEpochMilli());
                missing = "Kein " + kind.label + "-Recap mit Abschluss am " + date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) + ".";
            } else {
                found = repository.latest(kind);
                missing = "Noch kein " + kind.label + "-Recap gespeichert. Erfassung seit "
                        + DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(settings.zone()).format(Instant.ofEpochMilli(trackingStart)) + ".";
            }
            if (args.length == 3) page = Integer.parseInt(args[2]);
        } catch (DateTimeParseException | NumberFormatException e) {
            sender.sendMessage(error("Datum als JJJJ-MM-TT (Abschlusstag), Seite als Zahl angeben."));
            return;
        }
        int shownPage = Math.max(1, page);
        context.reply(found, sender, recap -> sender.sendMessage(recap
                .map(r -> RecapFormatter.render(r, settings.zone(), this::name, shownPage)).orElse(info(missing))));
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        return args.length <= 1 ? Chat.complete(args, Arrays.stream(RecapKind.values()).map(RecapKind::key)) : List.of();
    }

    @Override
    public String permission() {
        return "illuniumcustom.use";
    }
}
