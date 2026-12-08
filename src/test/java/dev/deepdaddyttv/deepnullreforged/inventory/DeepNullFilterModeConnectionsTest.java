package dev.deepdaddyttv.deepnullreforged.inventory;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeepNullFilterModeConnectionsTest {
    @Test
    void matches_common_connection_identifiers() {
        assertTrue(DeepNullFilterMode.matchesConnectionsIdentifier(new ResourceLocation("mekanism", "ultimate_universal_cable")));
        assertTrue(DeepNullFilterMode.matchesConnectionsIdentifier(new ResourceLocation("pipez", "item_pipe")));
        assertTrue(DeepNullFilterMode.matchesConnectionsIdentifier(new ResourceLocation("ae2", "storage_bus")));
        assertTrue(DeepNullFilterMode.matchesConnectionsIdentifier(new ResourceLocation("refinedstorage", "external_storage")));
        assertTrue(DeepNullFilterMode.matchesConnectionsIdentifier(new ResourceLocation("fluxnetworks", "flux_point")));
    }

    @Test
    void avoids_false_positives_from_plain_substrings() {
        assertFalse(DeepNullFilterMode.matchesConnectionsIdentifier(new ResourceLocation("minecraft", "tripwire_hook")));
        assertFalse(DeepNullFilterMode.matchesConnectionsIdentifier(new ResourceLocation("minecraft", "cobblestone")));
    }
}
