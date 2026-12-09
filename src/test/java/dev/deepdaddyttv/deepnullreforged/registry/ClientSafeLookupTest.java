package dev.deepdaddyttv.deepnullreforged.registry;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** DeepPC crash: a DampNull right-clicking a source with no storage (water, Tech Reborn oil) on the client. */
class ClientSafeLookupTest {
    private static Object refuse() {
        throw new IllegalArgumentException("Sided fluid storage may only be queried for a server world.");
    }

    @Test
    void aClientWorldRefusalReadsAsNoStorage() {
        assertNull(ModCapabilities.clientSafeLookup(true, ClientSafeLookupTest::refuse));
    }

    @Test
    void storageFoundOnTheClientIsStillReturned() {
        assertEquals("tank", ModCapabilities.clientSafeLookup(true, () -> "tank"));
    }

    @Test
    void aServerWorldStillReportsTheError() {
        assertThrows(IllegalArgumentException.class, () -> ModCapabilities.clientSafeLookup(false, ClientSafeLookupTest::refuse));
    }
}
