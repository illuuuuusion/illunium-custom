package de.illunium.custom.afk;

import static de.illunium.custom.core.command.Chat.error;
import static de.illunium.custom.core.command.Chat.info;

import de.illunium.custom.core.module.FeatureModule;
import de.illunium.custom.core.module.ModuleContext;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.scheduler.BukkitTask;

/**
 * AFK status (Patch v1.6 §3). Session only: nothing is stored, quit forgets it. Activity is a real player input
 * (movement keys incl. vehicle/elytra steering, camera rotation, chat, other commands, interactions); passive drift,
 * knockback, pistons and teleports only move the position and never count. AFK only reports to the appearance service
 * (tablist name dark grey + italic) and to the player; no broadcasts, no effect on playtime, farms or damage.
 * Hidden players are reported as not AFK, so nothing about them reaches other clients. Main thread only.
 */
public final class AfkModule implements FeatureModule, Listener, BasicCommand {

    private final Map<UUID, Long> lastActive = new HashMap<>();
    private final Set<UUID> afk = new HashSet<>();
    private ModuleContext context;
    private BukkitTask timer;
    private boolean automatic;
    private long idleNanos;

    @Override
    public String id() {
        return "afk";
    }

    @Override
    public void enable(ModuleContext context) {
        Object auto = context.settings().get("automatic", true);
        Object seconds = context.settings().get("idle-seconds", 300);
        if (!(auto instanceof Boolean b)) throw new IllegalArgumentException("afk.automatic must be true or false");
        if (!(seconds instanceof Integer s) || s < 30 || s > 86_400) throw new IllegalArgumentException("afk.idle-seconds must be 30..86400");
        automatic = b;
        idleNanos = s * 1_000_000_000L;
        this.context = context;
        long now = System.nanoTime();
        context.plugin().getServer().getOnlinePlayers().forEach(p -> lastActive.put(p.getUniqueId(), now));
        context.plugin().getServer().getPluginManager().registerEvents(this, context.plugin());
        context.visibility().onChange(this::render);
        context.plugin().registerCommand("afk", "AFK-Status umschalten", List.of(), this);
        if (automatic) timer = context.plugin().getServer().getScheduler().runTaskTimer(context.plugin(), this::check, 20, 20);
    }

    @Override
    public void disable() {
        if (timer != null) timer.cancel();
        HandlerList.unregisterAll(this);
        if (context != null) afk.forEach(id -> context.appearance().setAfk(id, false));
        afk.clear();
        lastActive.clear();
    }

    /** Whether {@code player} is AFK; for tests and other modules. */
    public boolean isAfk(UUID player) {
        return afk.contains(player);
    }

    private void check() {
        long now = System.nanoTime();
        for (Player player : context.plugin().getServer().getOnlinePlayers()) {
            UUID id = player.getUniqueId();
            if (!afk.contains(id) && now - lastActive.getOrDefault(id, now) >= idleNanos) {
                set(player, true);
                player.sendMessage(info("Du bist jetzt AFK. Bewege dich, um zurückzukehren."));
            }
        }
    }

    private void set(Player player, boolean away) {
        UUID id = player.getUniqueId();
        if (away ? afk.add(id) : afk.remove(id)) render(id);
    }

    private void render(UUID player) {
        if (context != null && context.plugin().isEnabled()) {
            context.appearance().setAfk(player, afk.contains(player) && context.visibility().isPubliclyVisible(player));
        }
    }

    /** Any real input: resets the idle clock and ends AFK immediately. */
    private void active(Player player) {
        lastActive.put(player.getUniqueId(), System.nanoTime());
        if (afk.contains(player.getUniqueId())) {
            set(player, false);
            player.sendMessage(info("Du bist nicht mehr AFK."));
        }
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        if (!(source.getSender() instanceof Player player)) {
            source.getSender().sendMessage(error("Nur Spieler können AFK sein."));
            return;
        }
        boolean away = !afk.contains(player.getUniqueId());
        lastActive.put(player.getUniqueId(), System.nanoTime());
        set(player, away);
        player.sendMessage(info(away ? "Du bist jetzt AFK." : "Du bist nicht mehr AFK."));
    }

    @Override
    public String permission() {
        return "illuniumcustom.use";
    }

    /** {@code /afk} itself (incl. namespaced form) is no activity, so it cannot clear the status it just set. */
    static boolean isAfkCommand(String message) {
        String label = message.substring(1).split(" ", 2)[0].toLowerCase(Locale.ROOT);
        return label.equals("afk") || label.endsWith(":afk");
    }

    /** Only a changed view direction is the player's own doing; position changes may be water, pistons or knockback. */
    static boolean rotated(Location from, Location to) {
        return to != null && (Float.compare(from.getYaw(), to.getYaw()) != 0 || Float.compare(from.getPitch(), to.getPitch()) != 0);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        lastActive.put(event.getPlayer().getUniqueId(), System.nanoTime());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        lastActive.remove(event.getPlayer().getUniqueId());
        afk.remove(event.getPlayer().getUniqueId()); // the appearance service forgets the player on quit itself
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInput(PlayerInputEvent event) {
        active(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (rotated(event.getFrom(), event.getTo())) active(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChat(AsyncChatEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        context.mainThread().execute(() -> {
            Player player = context.plugin().getServer().getPlayer(id);
            if (player != null) active(player);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        if (!isAfkCommand(event.getMessage())) active(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInteract(PlayerInteractEvent event) { active(event.getPlayer()); }
    @EventHandler(priority = EventPriority.MONITOR)
    public void onInteractEntity(PlayerInteractEntityEvent event) { active(event.getPlayer()); }
    @EventHandler(priority = EventPriority.MONITOR)
    public void onHeld(PlayerItemHeldEvent event) { active(event.getPlayer()); }
    @EventHandler(priority = EventPriority.MONITOR)
    public void onDrop(PlayerDropItemEvent event) { active(event.getPlayer()); }
    @EventHandler(priority = EventPriority.MONITOR)
    public void onSwap(PlayerSwapHandItemsEvent event) { active(event.getPlayer()); }
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlace(BlockPlaceEvent event) { active(event.getPlayer()); }
    @EventHandler(priority = EventPriority.MONITOR)
    public void onBreak(BlockBreakEvent event) { active(event.getPlayer()); }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player) active(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player player) active(player);
    }
}
