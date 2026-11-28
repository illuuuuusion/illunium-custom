package de.illunium.custom.displayframes;

import de.illunium.custom.core.VisibilityService;
import de.illunium.custom.core.command.AdminCommand;
import de.illunium.custom.core.module.ModuleContext;
import de.illunium.custom.recipes.RecipesModule;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemFrame;
import org.bukkit.inventory.CraftingRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.StonecuttingRecipe;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Opt-in Paper probe for Patch v1.6 recipes, woodcutting and display frames on a disposable server, as the only
 * plugin. Needs no players, so it never replaces client E2E (recipe book UI, hand placement, tablist, recaps).
 * Prints V16_PROBE_PASS, then V16_PROBE_RESTART_PASS after a second start of the same server.
 */
public final class V16PaperProbe extends JavaPlugin {

    private static final int X = 8, Y = 250, Z = 8; // spawn chunks, high in the air: no generation, no terrain

    private World world;
    private final RecipesModule recipes = new RecipesModule();
    private final DisplayFramesModule frames = new DisplayFramesModule();

    @Override
    public void onEnable() {
        try {
            world = getServer().getWorlds().getFirst();
            if (Files.exists(getDataPath().resolve("restart-marker"))) {
                restart();
                return;
            }
            recipes();
            frames();
        } catch (Throwable e) {
            fail(e);
        }
    }

    private void recipes() throws Exception {
        long nativeCuts = count(r -> r instanceof StonecuttingRecipe s && s.getKey().getNamespace().equals("minecraft"));
        recipes.enable(context(new YamlConfiguration()));
        long crafting = count(r -> own(r) && !(r instanceof StonecuttingRecipe));
        long cuts = count(r -> own(r) && r instanceof StonecuttingRecipe);
        check(crafting == 6, "six crafting/furnace recipes, got " + crafting);
        check(cuts > 150, "woodcutting recipes for all families, got " + cuts);
        cut("oak_log_to_oak_stairs", Material.OAK_LOG, Material.OAK_STAIRS, 4);
        cut("oak_planks_to_oak_slab", Material.OAK_PLANKS, Material.OAK_SLAB, 2);
        cut("pale_oak_log_to_stripped_pale_oak_log", Material.PALE_OAK_LOG, Material.STRIPPED_PALE_OAK_LOG, 1);
        cut("crimson_hyphae_to_crimson_fence", Material.CRIMSON_HYPHAE, Material.CRIMSON_FENCE, 4);
        cut("bamboo_block_to_bamboo", Material.BAMBOO_BLOCK, Material.BAMBOO, 8);
        cut("stripped_bamboo_block_to_bamboo_slab", Material.STRIPPED_BAMBOO_BLOCK, Material.BAMBOO_SLAB, 4);
        check(getServer().getRecipe(new NamespacedKey(this, "woodcut_stripped_bamboo_block_to_bamboo")) == null, "stripped bamboo gives no bamboo");
        check(getServer().getRecipe(new NamespacedKey(this, "woodcut_oak_planks_to_oak_log")) == null, "no way back to logs");
        check(count(r -> r instanceof StonecuttingRecipe s && s.getKey().getNamespace().equals("minecraft")) == nativeCuts && nativeCuts > 0,
                "vanilla stonecutter recipes untouched: " + nativeCuts);
        Recipe quartz = getServer().getCraftingRecipe(items(Material.QUARTZ_BLOCK), world);
        check(quartz != null && own(quartz) && getServer().craftItemResult(items(Material.QUARTZ_BLOCK), world).getResult().getAmount() == 4, "quartz kept");
        recipes.disable();
        check(count(this::own) == 0, "disable removes all own recipes");
        recipes.enable(context(yaml("woodcutting-enabled: false\ndiscover-on-join: false")));
        check(count(this::own) == 6, "woodcutting off: only the six v1.5 recipes");
        recipes.disable();
        recipes.enable(context(new YamlConfiguration()));
        check(count(r -> own(r) && r instanceof StonecuttingRecipe) == cuts, "re-enable without duplicates");
        expectInvalid("woodcutting-enabled: 'yes'", "woodcutting-enabled");
    }

    private void frames() throws Exception {
        frames.enable(context(new YamlConfiguration()));
        ItemStack[] craft = items(Material.ITEM_FRAME, Material.GLASS_PANE);
        Recipe recipe = getServer().getCraftingRecipe(craft, world);
        check(recipe instanceof CraftingRecipe && own(recipe), "frame + glass pane matches our recipe: " + recipe);
        ItemStack made = getServer().craftItemResult(craft, world).getResult();
        check(frames.isMarked(made) && made.getAmount() == 1 && made.getType() == Material.ITEM_FRAME, "crafted marked frame: " + made);
        ItemStack renamed = ItemStack.of(Material.ITEM_FRAME);
        renamed.editMeta(m -> m.customName(made.getItemMeta().customName()));
        check(!frames.isMarked(renamed), "the name alone is no display frame");
        Recipe stained = getServer().getCraftingRecipe(items(Material.ITEM_FRAME, Material.RED_STAINED_GLASS_PANE), world);
        check(stained == null || !own(stained), "stained pane does not count");
        getLogger().info("V16_PROBE_INFO glow crafting with a marked frame (no player, PrepareItemCraftEvent not fired here): "
                + getServer().craftItemResult(new ItemStack[]{made, ItemStack.of(Material.GLOW_INK_SAC), ItemStack.empty(), ItemStack.empty(),
                ItemStack.empty(), ItemStack.empty(), ItemStack.empty(), ItemStack.empty(), ItemStack.empty()}, world).getResult());

        for (int dz = 0; dz <= 48; dz += 16) world.setChunkForceLoaded(X >> 4, (Z + dz) >> 4, true);
        ItemFrame shown = frame(0, true);
        frames.sync(shown);
        check(shown.isVisible(), "empty special frame visible");
        shown.setItem(ItemStack.of(Material.DIAMOND));
        frames.sync(shown);
        check(!shown.isVisible() && shown.getItem().getType() == Material.DIAMOND, "filled special frame invisible, item kept");
        shown.setItem(ItemStack.empty());
        frames.sync(shown);
        check(shown.isVisible(), "visible again after removal");
        ItemFrame plain = frame(4, false);
        plain.setItem(ItemStack.of(Material.EMERALD));
        frames.sync(plain);
        check(plain.isVisible(), "vanilla frame never changed");

        ItemFrame kept = frame(8, true);
        kept.setItem(ItemStack.of(Material.DIAMOND));
        frames.sync(kept);

        ItemFrame exploded = frame(32, true);
        exploded.setItem(ItemStack.of(Material.GOLD_INGOT));
        ItemFrame support = frame(16, true);
        support.setItem(ItemStack.of(Material.IRON_INGOT));
        ItemFrame plainSupport = frame(24, false);
        plainSupport.setItem(ItemStack.of(Material.COPPER_INGOT));
        ItemFrame nested = frame(44, true);
        nested.setItem(ItemStack.of(Material.ITEM_FRAME));
        Location boom = exploded.getLocation(), boom2 = nested.getLocation();
        world.createExplosion(boom, 1.5f, false, false);
        world.createExplosion(boom2, 1.5f, false, false);
        await(() -> !exploded.isValid() && !nested.isValid(), 5, "explosion breaks the frames", () -> {
            drops(boom, Material.GOLD_INGOT, "explosion");
            drops(boom2, Material.ITEM_FRAME, "explosion with a plain frame as content");
            world.getBlockAt(X, Y, Z + 16).setType(Material.AIR, false);
            world.getBlockAt(X, Y, Z + 24).setType(Material.AIR, false);
            Location lost = support.getLocation(), lostPlain = plainSupport.getLocation();
            await(() -> !support.isValid() && !plainSupport.isValid(), 220, "lost support breaks the frames", () -> {
                drops(lost, Material.IRON_INGOT, "lost support");
                List<Item> plainDrops = new ArrayList<>(world.getNearbyEntitiesByType(Item.class, lostPlain, 2));
                check(plainDrops.stream().anyMatch(i -> i.getItemStack().getType() == Material.ITEM_FRAME && !frames.isMarked(i.getItemStack())),
                        "plain frame drops plain");
                frames.disable();
                check(kept.isVisible(), "orderly disable makes loaded special frames visible");
                check(frames.isMarked(kept) && kept.getItem().getType() == Material.DIAMOND, "disable keeps marker and item");
                frames.enable(context(new YamlConfiguration()));
                check(!kept.isVisible(), "re-enable restores invisibility from the content");
                try {
                    Files.createDirectories(getDataPath());
                    Files.writeString(getDataPath().resolve("restart-marker"), "frame");
                } catch (Exception e) {
                    fail(e);
                    return;
                }
                getLogger().info("V16_PROBE_PASS: recipes (6 + " + cuts() + " woodcuts, bamboo 8, no loops, vanilla intact), display frame recipe/marker, "
                        + "visibility, explosion and lost-support drops exactly once, disable/enable; restart to verify persistence");
                Bukkit.shutdown();
            });
        });
    }

    private void drops(Location at, Material content, String what) {
        List<Item> items = new ArrayList<>(world.getNearbyEntitiesByType(Item.class, at, 2));
        long marked = items.stream().filter(i -> frames.isMarked(i.getItemStack())).mapToInt(i -> i.getItemStack().getAmount()).sum();
        long contents = items.stream().filter(i -> i.getItemStack().getType() == content && !frames.isMarked(i.getItemStack()))
                .mapToInt(i -> i.getItemStack().getAmount()).sum();
        long total = items.stream().mapToInt(i -> i.getItemStack().getAmount()).sum();
        check(marked == 1 && contents == 1 && total == 2, what + ": exactly one marked frame and one content, got " + items.stream().map(Item::getItemStack).toList());
        items.forEach(Item::remove);
    }

    private long cuts() {
        return count(r -> own(r) && r instanceof StonecuttingRecipe);
    }

    private void restart() {
        frames.enable(context(new YamlConfiguration()));
        await(() -> !world.getNearbyEntitiesByType(ItemFrame.class, new Location(world, X + 1.5, Y + 0.5, Z + 8.5), 1).isEmpty(), 200,
                "frame loaded after restart", () -> {
                    ItemFrame kept = world.getNearbyEntitiesByType(ItemFrame.class, new Location(world, X + 1.5, Y + 0.5, Z + 8.5), 1).iterator().next();
                    check(frames.isMarked(kept), "marker survives restart");
                    check(kept.getItem().getType() == Material.DIAMOND && !kept.isVisible(), "content and invisibility survive restart");
                    kept.setItem(ItemStack.empty());
                    frames.sync(kept);
                    check(kept.isVisible(), "removal after restart shows the frame");
                    frames.disable();
                    getLogger().info("V16_PROBE_RESTART_PASS: marker, content and visibility persist through a real restart");
                    Bukkit.shutdown();
                });
    }

    /** A frame facing east on a stone block at {@code X, Y, Z + dz}. */
    private ItemFrame frame(int dz, boolean marked) {
        Block block = world.getBlockAt(X, Y, Z + dz);
        block.setType(Material.STONE, false);
        Block air = block.getRelative(BlockFace.EAST);
        air.setType(Material.AIR, false);
        return world.spawn(air.getLocation(), ItemFrame.class, f -> {
            f.setFacingDirection(BlockFace.EAST, true);
            if (marked) f.getPersistentDataContainer().set(new NamespacedKey(this, "display_frame"), PersistentDataType.BOOLEAN, true);
        });
    }

    private void cut(String key, Material input, Material result, int amount) {
        Recipe recipe = getServer().getRecipe(new NamespacedKey(this, "woodcut_" + key));
        check(recipe instanceof StonecuttingRecipe s && s.getInputChoice().test(ItemStack.of(input))
                && s.getResult().getType() == result && s.getResult().getAmount() == amount, key + ": " + recipe);
    }

    private boolean own(Recipe recipe) {
        return recipe instanceof Keyed k && k.getKey().getNamespace().equals(new NamespacedKey(this, "x").getNamespace());
    }

    private long count(java.util.function.Predicate<Recipe> filter) {
        long n = 0;
        for (Iterator<Recipe> it = getServer().recipeIterator(); it.hasNext(); ) if (filter.test(it.next())) n++;
        return n;
    }

    private static ItemStack[] items(Material... slots) {
        ItemStack[] matrix = new ItemStack[9];
        for (int i = 0; i < 9; i++) matrix[i] = i < slots.length && slots[i] != null ? ItemStack.of(slots[i]) : ItemStack.empty();
        return matrix;
    }

    private void expectInvalid(String text, String key) {
        RecipesModule module = new RecipesModule();
        try {
            module.enable(context(yaml(text)));
            throw new AssertionError("accepted " + text);
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage().contains(key), "error names " + key);
        } finally {
            module.disable();
        }
    }

    private ModuleContext context(YamlConfiguration settings) {
        return new ModuleContext(this, settings, null, null, null, new VisibilityService(getServer()),
                new AdminCommand("probe", 0, new ArrayList<>()), task -> getServer().getScheduler().runTask(this, task));
    }

    private static YamlConfiguration yaml(String text) {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(text);
        } catch (Exception e) {
            throw new IllegalArgumentException(e);
        }
        return yaml;
    }

    private void await(BooleanSupplier condition, int maxTicks, String what, Runnable then) {
        int[] ticks = {0};
        getServer().getScheduler().runTaskTimer(this, task -> {
            try {
                if (condition.getAsBoolean()) {
                    task.cancel();
                    then.run();
                } else if (++ticks[0] > maxTicks) {
                    task.cancel();
                    throw new AssertionError("timeout: " + what);
                }
            } catch (Throwable e) {
                task.cancel();
                fail(e);
            }
        }, 1, 1);
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    private void fail(Throwable error) {
        getLogger().log(Level.SEVERE, "V16_PROBE_FAIL", error);
        Bukkit.shutdown();
    }
}
