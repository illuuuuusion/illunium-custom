package de.illunium.custom.recipes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/** Amount matrix of Patch v1.6 §6.2 against the pinned build's materials. */
class WoodcuttingTest {

    private final List<Woodcutting.Cut> cuts = Woodcutting.cuts();

    private int amount(Material input, Material result) {
        return cuts.stream().filter(c -> c.input() == input && c.result() == result).mapToInt(Woodcutting.Cut::amount)
                .reduce((x, y) -> { throw new AssertionError("duplicate " + input + " -> " + result); }).orElse(0);
    }

    @Test
    void everyWoodFamilyOfTheBuildIsCovered() {
        Set<Material> planks = cuts.stream().map(Woodcutting.Cut::input).filter(m -> m.name().endsWith("_PLANKS")).collect(Collectors.toSet());
        for (Material m : Material.values()) {
            if (!m.isLegacy() && m.name().endsWith("_PLANKS")) assertTrue(planks.contains(m), m.name());
        }
        for (Material m : List.of(Material.OAK_PLANKS, Material.PALE_OAK_PLANKS, Material.CHERRY_PLANKS, Material.MANGROVE_PLANKS,
                Material.CRIMSON_PLANKS, Material.WARPED_PLANKS, Material.BAMBOO_PLANKS)) {
            assertTrue(planks.contains(m), m.name());
        }
        assertEquals(cuts.size(), cuts.stream().map(Woodcutting.Cut::key).distinct().count(), "unique keys");
    }

    @Test
    void amountsMatchTheMatrix() {
        assertEquals(1, amount(Material.OAK_PLANKS, Material.OAK_STAIRS));
        assertEquals(2, amount(Material.OAK_PLANKS, Material.OAK_SLAB));
        assertEquals(1, amount(Material.OAK_PLANKS, Material.OAK_FENCE));
        for (Material log : List.of(Material.OAK_LOG, Material.OAK_WOOD, Material.STRIPPED_OAK_LOG, Material.STRIPPED_OAK_WOOD)) {
            assertEquals(4, amount(log, Material.OAK_PLANKS), log.name());
            assertEquals(4, amount(log, Material.OAK_STAIRS));
            assertEquals(8, amount(log, Material.OAK_SLAB));
            assertEquals(4, amount(log, Material.OAK_FENCE));
        }
        assertEquals(1, amount(Material.OAK_LOG, Material.STRIPPED_OAK_LOG));
        assertEquals(1, amount(Material.OAK_WOOD, Material.STRIPPED_OAK_WOOD));
        assertEquals(4, amount(Material.CRIMSON_HYPHAE, Material.CRIMSON_PLANKS));
        assertEquals(1, amount(Material.WARPED_STEM, Material.STRIPPED_WARPED_STEM));
        assertEquals(8, amount(Material.STRIPPED_CRIMSON_STEM, Material.CRIMSON_SLAB));

        for (Material block : List.of(Material.BAMBOO_BLOCK, Material.STRIPPED_BAMBOO_BLOCK)) {
            assertEquals(2, amount(block, Material.BAMBOO_PLANKS));
            assertEquals(2, amount(block, Material.BAMBOO_STAIRS));
            assertEquals(4, amount(block, Material.BAMBOO_SLAB));
            assertEquals(2, amount(block, Material.BAMBOO_FENCE));
        }
        assertEquals(1, amount(Material.BAMBOO_BLOCK, Material.STRIPPED_BAMBOO_BLOCK));
        assertEquals(1, amount(Material.BAMBOO_PLANKS, Material.BAMBOO_MOSAIC));
        assertEquals(1, amount(Material.BAMBOO_MOSAIC, Material.BAMBOO_MOSAIC_STAIRS));
        assertEquals(2, amount(Material.BAMBOO_MOSAIC, Material.BAMBOO_MOSAIC_SLAB));
        assertEquals(8, amount(Material.BAMBOO_BLOCK, Material.BAMBOO), "8, never 9");
        assertEquals(0, amount(Material.STRIPPED_BAMBOO_BLOCK, Material.BAMBOO));
    }

    @Test
    void noConversionLoopsOrComplexProducts() {
        Set<String> forbidden = Set.of("_DOOR", "_TRAPDOOR", "_FENCE_GATE", "_SIGN", "_BOAT", "_RAFT", "CHEST", "CRAFTING_TABLE",
                "_BUTTON", "_PRESSURE_PLATE", "_SHELF");
        Map<String, Integer> plankValue = Map.of("_PLANKS", 2, "_STAIRS", 2, "_SLAB", 1, "_FENCE", 2, "MOSAIC", 2);
        Set<Material> outputs = new HashSet<>();
        for (Woodcutting.Cut cut : cuts) {
            String in = cut.input().name(), out = cut.result().name();
            outputs.add(cut.result());
            assertFalse(forbidden.stream().anyMatch(out::endsWith), out);
            assertFalse(out.endsWith("_LOG") && !out.startsWith("STRIPPED_") || out.endsWith("_WOOD") && !out.startsWith("STRIPPED_"),
                    "never back to unstripped: " + cut);
            assertFalse(plankValue.keySet().stream().anyMatch(in::endsWith) && (out.endsWith("_LOG") || out.endsWith("_WOOD")
                    || out.endsWith("_STEM") || out.endsWith("_HYPHAE") || out.endsWith("_BLOCK")), "no way back to logs: " + cut);
            String inFamily = family(in), outFamily = family(out);
            if (!out.equals("BAMBOO")) assertEquals(inFamily, outFamily, "no wood-type conversion: " + cut);
            // Shapes from planks/mosaic never yield more plank-halves than they consume.
            plankValue.forEach((suffix, value) -> {
                if (in.endsWith(suffix) && !in.endsWith("MOSAIC_SLAB") && !in.endsWith("MOSAIC_STAIRS")) {
                    String outSuffix = plankValue.keySet().stream().filter(out::endsWith).findFirst().orElseThrow();
                    assertTrue(plankValue.get(outSuffix) * cut.amount() <= value, cut.toString());
                }
            });
        }
        assertFalse(outputs.contains(Material.OAK_LOG));
    }

    private static String family(String name) {
        String n = name.replace("STRIPPED_", "");
        for (String suffix : List.of("_MOSAIC_STAIRS", "_MOSAIC_SLAB", "_MOSAIC", "_PLANKS", "_STAIRS", "_SLAB", "_FENCE", "_LOG",
                "_WOOD", "_STEM", "_HYPHAE", "_BLOCK")) {
            if (n.endsWith(suffix)) return n.substring(0, n.length() - suffix.length());
        }
        return n;
    }
}
