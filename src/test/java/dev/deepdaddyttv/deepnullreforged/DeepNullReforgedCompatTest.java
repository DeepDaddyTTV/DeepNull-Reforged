package dev.deepdaddyttv.deepnullreforged;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import com.google.gson.JsonParser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;

class DeepNullReforgedCompatTest {
    @Test
    void legacyFluidCapacityDefaultsMigrateToDoubledValues() {
        assertArrayEquals(
                new int[]{16_000, 32_000, 64_000, 128_000, 256_000, 512_000, Integer.MAX_VALUE},
                DeepNullConfig.normalizeFluidCapacityByTier(List.of(8_000, 16_000, 32_000, 64_000, 128_000, 256_000, Integer.MAX_VALUE))
        );
        assertArrayEquals(
                new int[]{12_000, 24_000, 48_000, 96_000, 192_000, 384_000, Integer.MAX_VALUE},
                DeepNullConfig.normalizeFluidCapacityByTier(List.of(12_000, 24_000, 48_000, 96_000, 192_000, 384_000, Integer.MAX_VALUE))
        );
    }

    @Test
    void wikiMatchesFiniteDampNullDefaults() throws Exception {
        // 1.18.2 has no GuideME, so the wiki page is the documentation that must match the defaults.
        try (var input = java.nio.file.Files.newInputStream(java.nio.file.Path.of("docs/wiki/DampNulls.md"))) {
            var rows = new String(input.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
            for (var tier : dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.values()) {
                if (tier.creative()) continue;
                String name = tier.name().substring(0, 1) + tier.name().substring(1).toLowerCase(java.util.Locale.ROOT);
                String row = String.format(java.util.Locale.US, "| %s | %d | %,d mB |",
                        name, tier.dampNullTankCount(), tier.fluidCapacity());
                org.junit.jupiter.api.Assertions.assertTrue(rows.contains(row), row);
            }
        }
    }

    @Test
    void inventorySorterBlacklistsStayStable() {
        assertIterableEquals(
                List.of(
                        "dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu$StorageSlot",
                        "dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu$DockStorageSlot",
                        "dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu$FluidStorageSlot"
                ),
                DeepNullReforged.inventorySorterSlotBlacklists()
        );
        assertEquals("deepnullreforged:deep_null", DeepNullReforged.inventorySorterContainerBlacklist().toString());
    }

    @Test
    void inventoryEssentialsIgnoresOnlyOurStorageSlots() throws Exception {
        try (var reader = new InputStreamReader(Objects.requireNonNull(getClass().getResourceAsStream(
                "/inventoryessentials/extensions/deepnullreforged.json")), StandardCharsets.UTF_8)) {
            var rules = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("ignores");
            assertEquals(DeepNullReforged.inventorySorterSlotBlacklists(), java.util.stream.StreamSupport.stream(rules.spliterator(), false).map(entry -> {
                var rule = entry.getAsJsonObject();
                assertEquals("deepnullreforged:deep_null", rule.get("menuType").getAsString());
                return rule.get("slotClass").getAsString();
            }).toList());
        }
    }
}
