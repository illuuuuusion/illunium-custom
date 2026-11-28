package de.illunium.custom.recipes;

import de.illunium.custom.core.module.FeatureModule;
import de.illunium.custom.core.module.ModuleContext;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.StonecuttingRecipe;
import org.bukkit.plugin.Plugin;

/**
 * Custom recipes. Vanilla recipes are never touched; only keys in our namespace are added/removed. Crafting and furnace
 * recipes are discovered for every player on join (Patch v1.6 §4), so they show up clickable in the vanilla recipe
 * book; stonecutter recipes need no discovery, the stonecutter lists all matching recipes.
 */
public final class RecipesModule implements FeatureModule, Listener {

    private final List<NamespacedKey> registered = new ArrayList<>();
    private final List<NamespacedKey> book = new ArrayList<>();
    private Server server;

    @Override
    public String id() {
        return "recipes";
    }

    /** Every entry is {@link Keyed}. Extension point: append further recipes here. */
    static List<Recipe> recipes(Plugin plugin, boolean woodcutting) {
        return recipes(plugin, woodcutting, cut -> false);
    }

    /** {@code nativeCut}: a stonecut the server already offers natively; it is never doubled or overridden. */
    static List<Recipe> recipes(Plugin plugin, boolean woodcutting, Predicate<Woodcutting.Cut> nativeCut) {
        List<Recipe> recipes = new ArrayList<>(List.of(
                shapeless(plugin, "quartz_from_quartz_block", Material.QUARTZ, 4, Material.QUARTZ_BLOCK),
                shapeless(plugin, "tuff_from_basalt_gravel", Material.TUFF, 4,
                        Material.BASALT, Material.BASALT, Material.GRAVEL, Material.GRAVEL),
                shapeless(plugin, "cinnabar_from_sulfur_dye", Material.CINNABAR, 4,
                        Material.SULFUR, Material.SULFUR, Material.SULFUR, Material.SULFUR, Material.RED_DYE),
                shapeless(plugin, "calcite_from_stone_bonemeal", Material.CALCITE, 2,
                        Material.STONE, Material.STONE, Material.BONE_MEAL, Material.BONE_MEAL),
                shapeless(plugin, "deepslate_from_cobble_basalt", Material.COBBLED_DEEPSLATE, 4,
                        Material.COBBLESTONE, Material.COBBLESTONE, Material.BASALT, Material.BASALT),
                new FurnaceRecipe(new NamespacedKey(plugin, "dead_bush_from_fern"),
                        ItemStack.of(Material.DEAD_BUSH), Material.FERN, 0f, 200)));
        if (woodcutting) {
            for (Woodcutting.Cut cut : Woodcutting.cuts()) {
                if (!nativeCut.test(cut)) recipes.add(new StonecuttingRecipe(new NamespacedKey(plugin, cut.key()), ItemStack.of(cut.result(), cut.amount()), cut.input()));
            }
        }
        return recipes;
    }

    /** One {@code addIngredient} per item, so each listed material occupies its own grid slot. */
    private static ShapelessRecipe shapeless(Plugin plugin, String key, Material result, int amount, Material... ingredients) {
        ShapelessRecipe recipe = new ShapelessRecipe(new NamespacedKey(plugin, key), ItemStack.of(result, amount));
        for (Material ingredient : ingredients) {
            recipe.addIngredient(ingredient);
        }
        return recipe;
    }

    @Override
    public void enable(ModuleContext context) {
        boolean discover = flag(context, "discover-on-join"), woodcutting = flag(context, "woodcutting-enabled");
        server = context.plugin().getServer();
        List<StonecuttingRecipe> natives = nativeStonecutting(context.plugin());
        List<Recipe> recipes = recipes(context.plugin(), woodcutting, cut -> natives.stream().anyMatch(n ->
                n.getResult().getType() == cut.result() && n.getInputChoice().test(ItemStack.of(cut.input()))));
        for (Recipe recipe : recipes) {
            registered.add(((Keyed) recipe).getKey());
            if (!(recipe instanceof StonecuttingRecipe)) {
                book.add(((Keyed) recipe).getKey());
            }
        }
        // Bulk calls resend the recipes once instead of ~200 times. A leftover from an earlier enable in the same
        // JVM (e.g. /reload) is replaced, not duplicated.
        server.removeRecipes(registered);
        if (!server.addRecipes(recipes)) {
            throw new IllegalStateException("Could not register all " + recipes.size() + " recipes");
        }
        if (discover) {
            server.getOnlinePlayers().forEach(player -> player.discoverRecipes(book));
            server.getPluginManager().registerEvents(this, context.plugin());
        }
    }

    private static boolean flag(ModuleContext context, String key) {
        if (!(context.settings().get(key, true) instanceof Boolean value)) {
            throw new IllegalArgumentException("recipes." + key + " must be true or false");
        }
        return value;
    }

    /** Stonecutter recipes outside our namespace. */
    private static List<StonecuttingRecipe> nativeStonecutting(Plugin plugin) {
        List<StonecuttingRecipe> natives = new ArrayList<>();
        String own = new NamespacedKey(plugin, "x").getNamespace();
        for (Iterator<Recipe> it = plugin.getServer().recipeIterator(); it.hasNext(); ) {
            if (it.next() instanceof StonecuttingRecipe cut && !cut.getKey().getNamespace().equals(own)) {
                natives.add(cut);
            }
        }
        return natives;
    }

    /** Only our own keys; other discoveries are never touched. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        event.getPlayer().discoverRecipes(book);
    }

    @Override
    public void disable() {
        HandlerList.unregisterAll(this);
        if (!registered.isEmpty()) {
            server.removeRecipes(registered);
        }
        registered.clear();
        book.clear();
    }
}
