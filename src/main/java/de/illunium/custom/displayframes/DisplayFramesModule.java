package de.illunium.custom.displayframes;

import de.illunium.custom.core.module.FeatureModule;
import de.illunium.custom.core.module.ModuleContext;
import io.papermc.paper.event.player.PlayerItemFrameChangeEvent;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Container;
import org.bukkit.entity.Entity;
import org.bukkit.entity.GlowItemFrame;
import org.bukkit.entity.ItemFrame;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Invisible display frames (Patch v1.6 §5). The item is a vanilla item frame with our PDC marker; placing copies the
 * marker to the entity. The frame is visible exactly while empty: visibility is re-derived from the real content one
 * tick after any change, so cancelled interactions change nothing. Vanilla drops a plain frame when a frame breaks;
 * that one drop is swapped for the marked item, the content drops untouched by vanilla. No extra drop ever exists.
 * The frame drop fires no {@code EntityDropItemEvent} on Paper 26.3 build 207 (verified), only {@link ItemSpawnEvent},
 * which carries no source; it is matched to the broken frame by its exact spawn position.
 * Vanilla frames are never touched. Main thread only.
 */
public final class DisplayFramesModule implements FeatureModule, Listener {

    private JavaPlugin plugin;
    private Server server;
    private NamespacedKey marker;
    private NamespacedKey recipeKey;
    /** Marked frames broken in this tick whose plain frame drop has not been swapped yet, with their position. */
    private final Map<UUID, Location> breaking = new HashMap<>();
    private boolean recipeAdded;

    @Override
    public String id() {
        return "displayframes";
    }

    @Override
    public void enable(ModuleContext context) {
        plugin = context.plugin();
        server = plugin.getServer();
        marker = new NamespacedKey(plugin, "display_frame");
        recipeKey = new NamespacedKey(plugin, "display_frame_from_frame_pane");
        ShapelessRecipe recipe = new ShapelessRecipe(recipeKey, item());
        recipe.addIngredient(Material.ITEM_FRAME);
        recipe.addIngredient(Material.GLASS_PANE);
        server.removeRecipe(recipeKey);
        if (!server.addRecipe(recipe)) throw new IllegalStateException("Could not register recipe " + recipeKey);
        recipeAdded = true;
        server.getOnlinePlayers().forEach(p -> p.discoverRecipe(recipeKey));
        for (World world : server.getWorlds()) world.getEntitiesByClass(ItemFrame.class).forEach(this::sync);
        server.getPluginManager().registerEvents(this, plugin);
    }

    /** Loaded special frames become visible again, so nothing is left invisible while the module is off. */
    @Override
    public void disable() {
        if (server == null) return;
        HandlerList.unregisterAll(this);
        for (World world : server.getWorlds()) {
            world.getEntitiesByClass(ItemFrame.class).stream().filter(this::isMarked).forEach(f -> f.setVisible(true));
        }
        if (recipeAdded) server.removeRecipe(recipeKey);
        recipeAdded = false;
        breaking.clear();
    }

    /** One marked display frame item. */
    public ItemStack item() {
        ItemStack item = ItemStack.of(Material.ITEM_FRAME);
        item.editMeta(meta -> {
            meta.customName(Component.text("Unsichtbarer Itemrahmen").decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(Component.text("Sichtbar, solange leer", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)));
            meta.getPersistentDataContainer().set(marker, PersistentDataType.BOOLEAN, true);
        });
        return item;
    }

    /** The marker alone decides; a renamed plain frame is no display frame. */
    public boolean isMarked(ItemStack item) {
        return item != null && item.getType() == Material.ITEM_FRAME && item.getPersistentDataContainer().has(marker);
    }

    public boolean isMarked(Entity entity) {
        return entity instanceof ItemFrame && !(entity instanceof GlowItemFrame) && entity.getPersistentDataContainer().has(marker);
    }

    /** Visible exactly while empty; plain frames are left alone. */
    void sync(ItemFrame frame) {
        if (isMarked(frame) && frame.isValid()) {
            boolean empty = frame.getItem().isEmpty();
            if (frame.isVisible() != empty) frame.setVisible(empty);
        }
    }

    private void syncNextTick(ItemFrame frame) {
        server.getScheduler().runTask(plugin, () -> sync(frame));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(HangingPlaceEvent event) {
        if (event.getEntity() instanceof ItemFrame frame && !(frame instanceof GlowItemFrame) && isMarked(event.getItemStack())) {
            frame.getPersistentDataContainer().set(marker, PersistentDataType.BOOLEAN, true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChange(PlayerItemFrameChangeEvent event) {
        if (isMarked(event.getItemFrame())) syncNextTick(event.getItemFrame());
    }

    /** Projectiles and other non-player hits pop the content out as well. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof ItemFrame frame && isMarked(frame)) syncNextTick(frame);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLoad(EntitiesLoadEvent event) {
        for (Entity entity : event.getEntities()) {
            if (entity instanceof ItemFrame frame) sync(frame);
        }
    }

    /**
     * Fires for every way a frame breaks (player, explosion, lost support, obstruction) before vanilla drops. Vanilla
     * then drops the frame first and the content second, and nothing in creative or without entity drops; the mark
     * is cleared next tick either way.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(HangingBreakEvent event) {
        UUID id = event.getEntity().getUniqueId();
        if (isMarked(event.getEntity()) && breaking.put(id, event.getEntity().getLocation()) == null) {
            server.getScheduler().runTask(plugin, () -> breaking.remove(id));
        }
    }

    /**
     * Vanilla spawns the frame drop 0.15 blocks in front of the frame (measured on build 207), before the content.
     * Frames on other faces or blocks sit at least ~0.7 blocks away, so 0.25 blocks never matches a neighbour.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(ItemSpawnEvent event) {
        ItemStack dropped = event.getEntity().getItemStack();
        if (breaking.isEmpty() || dropped.getType() != Material.ITEM_FRAME || dropped.getAmount() != 1 || isMarked(dropped)) return;
        Location at = event.getLocation();
        for (Iterator<Location> it = breaking.values().iterator(); it.hasNext(); ) {
            Location frame = it.next();
            if (frame.getWorld().equals(at.getWorld()) && frame.distanceSquared(at) < 0.0625) {
                it.remove();
                event.getEntity().setItemStack(item());
                return;
            }
        }
    }

    /** Only our recipe makes the item; a marked frame is never an ingredient (e.g. vanilla glow frame crafting). */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepare(PrepareItemCraftEvent event) {
        for (ItemStack ingredient : event.getInventory().getMatrix()) {
            if (isMarked(ingredient)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        if (event.getBlock().getState(false) instanceof Container crafter) {
            for (ItemStack ingredient : crafter.getInventory().getContents()) {
                if (isMarked(ingredient)) {
                    event.setCancelled(true);
                    return;
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        event.getPlayer().discoverRecipe(recipeKey);
    }
}
