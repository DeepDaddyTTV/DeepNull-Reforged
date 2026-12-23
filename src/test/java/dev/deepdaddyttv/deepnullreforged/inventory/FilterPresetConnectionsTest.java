package dev.deepdaddyttv.deepnullreforged.inventory;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FilterPresetConnectionsTest {
    @Test
    void matches_common_connection_identifiers() {
        assertTrue(FilterPreset.matchesConnectionsIdentifier(Identifier.fromNamespaceAndPath("mekanism", "ultimate_universal_cable")));
        assertTrue(FilterPreset.matchesConnectionsIdentifier(Identifier.fromNamespaceAndPath("pipez", "item_pipe")));
        assertTrue(FilterPreset.matchesConnectionsIdentifier(Identifier.fromNamespaceAndPath("ae2", "storage_bus")));
        assertTrue(FilterPreset.matchesConnectionsIdentifier(Identifier.fromNamespaceAndPath("refinedstorage", "external_storage")));
        assertTrue(FilterPreset.matchesConnectionsIdentifier(Identifier.fromNamespaceAndPath("fluxnetworks", "flux_point")));
    }

    @Test
    void avoids_false_positives_from_plain_substrings() {
        assertFalse(FilterPreset.matchesConnectionsIdentifier(Identifier.fromNamespaceAndPath("minecraft", "tripwire_hook")));
        assertFalse(FilterPreset.matchesConnectionsIdentifier(Identifier.fromNamespaceAndPath("minecraft", "cobblestone")));
    }
}
