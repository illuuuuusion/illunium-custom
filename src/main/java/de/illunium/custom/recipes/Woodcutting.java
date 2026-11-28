package de.illunium.custom.recipes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.bukkit.Material;

/**
 * Stonecutter recipes for every wood family of the running build (Patch v1.6 §6). Families are found by their
 * {@code *_PLANKS} material, so new wood types are picked up without a list; only materials that exist are used.
 * Simple shapes only (stairs, slabs, fences, planks, stripping); doors, signs, boats etc. stay crafting-only.
 * No recipe yields more than vanilla allows over any cycle: no wood-type conversion, no way back to logs.
 */
final class Woodcutting {

    record Cut(Material input, Material result, int amount) {
        String key() {
            return "woodcut_" + input.name().toLowerCase(Locale.ROOT) + "_to_" + result.name().toLowerCase(Locale.ROOT);
        }
    }

    private Woodcutting() {
    }

    static List<Cut> cuts() {
        List<Cut> cuts = new ArrayList<>();
        Arrays.stream(Material.values()).filter(m -> !m.isLegacy() && m.name().endsWith("_PLANKS")).forEach(planks -> {
            String family = planks.name().substring(0, planks.name().length() - "_PLANKS".length());
            boolean bamboo = family.equals("BAMBOO");
            // Vanilla: one log makes 4 planks, one bamboo block only 2.
            int perBlock = bamboo ? 2 : 4;
            List<Material> logs = bamboo ? existing("BAMBOO_BLOCK", "STRIPPED_BAMBOO_BLOCK")
                    : existing(family + "_LOG", family + "_WOOD", "STRIPPED_" + family + "_LOG", "STRIPPED_" + family + "_WOOD",
                    family + "_STEM", family + "_HYPHAE", "STRIPPED_" + family + "_STEM", "STRIPPED_" + family + "_HYPHAE");
            shapes(cuts, planks, family, 1);
            for (Material log : logs) {
                cuts.add(new Cut(log, planks, perBlock));
                shapes(cuts, log, family, perBlock);
                Material stripped = Material.getMaterial("STRIPPED_" + log.name());
                if (stripped != null) cuts.add(new Cut(log, stripped, 1));
            }
            if (bamboo) {
                Material mosaic = Material.getMaterial("BAMBOO_MOSAIC");
                if (mosaic != null) {
                    cuts.add(new Cut(planks, mosaic, 1));
                    add(cuts, mosaic, "BAMBOO_MOSAIC_STAIRS", 1);
                    add(cuts, mosaic, "BAMBOO_MOSAIC_SLAB", 2);
                }
                // 8, not 9: crafting 9 bamboo into the block and cutting it back must never gain bamboo.
                add(cuts, Material.BAMBOO_BLOCK, "BAMBOO", 8);
            }
        });
        return List.copyOf(cuts);
    }

    /** Stairs 1:1, slabs 1:2 and fences 1:1 per plank, scaled by the planks one input block is worth. */
    private static void shapes(List<Cut> cuts, Material input, String family, int planks) {
        add(cuts, input, family + "_STAIRS", planks);
        add(cuts, input, family + "_SLAB", 2 * planks);
        add(cuts, input, family + "_FENCE", planks);
    }

    private static void add(List<Cut> cuts, Material input, String result, int amount) {
        Material material = Material.getMaterial(result);
        if (material != null) cuts.add(new Cut(input, material, amount));
    }

    private static List<Material> existing(String... names) {
        return Arrays.stream(names).map(Material::getMaterial).filter(m -> m != null).toList();
    }
}
