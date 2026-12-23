package dev.deepdaddyttv.deepnullreforged.inventory;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FilterPresetConnectionsTest {
    @Test
    void matches_common_connection_identifiers() {
        assertTrue(FilterPreset.matchesConnectionsIdentifier(ResourceLocation.fromNamespaceAndPath("mekanism", "ultimate_universal_cable")));
        assertTrue(FilterPreset.matchesConnectionsIdentifier(ResourceLocation.fromNamespaceAndPath("pipez", "item_pipe")));
        assertTrue(FilterPreset.matchesConnectionsIdentifier(ResourceLocation.fromNamespaceAndPath("ae2", "storage_bus")));
        assertTrue(FilterPreset.matchesConnectionsIdentifier(ResourceLocation.fromNamespaceAndPath("refinedstorage", "external_storage")));
        assertTrue(FilterPreset.matchesConnectionsIdentifier(ResourceLocation.fromNamespaceAndPath("fluxnetworks", "flux_point")));
    }

    @Test
    void avoids_false_positives_from_plain_substrings() {
        assertFalse(FilterPreset.matchesConnectionsIdentifier(ResourceLocation.fromNamespaceAndPath("minecraft", "tripwire_hook")));
        assertFalse(FilterPreset.matchesConnectionsIdentifier(ResourceLocation.fromNamespaceAndPath("minecraft", "cobblestone")));
    }
}
