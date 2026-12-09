package dev.deepdaddyttv.deepnullreforged.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeepNullUpdateCheckerTest {
    @Test
    void aNewerReleaseIsReported() {
        assertTrue(DeepNullUpdateChecker.isNewerVersion("v4.3.1", "4.3.0"));
        assertTrue(DeepNullUpdateChecker.isNewerVersion("v4.4.0-neoforge-26.1", "4.3.0"));
    }

    @Test
    void theLoaderAndMinecraftVersionInATagAreIgnored() {
        assertFalse(DeepNullUpdateChecker.isNewerVersion("v4.3.0-forge-1.16.5", "4.3.0"));
        assertFalse(DeepNullUpdateChecker.isNewerVersion("v4.2.1-forge-1.16.5", "4.3.0"));
        assertFalse(DeepNullUpdateChecker.isNewerVersion("v4.3.0", "4.3.0"));
    }
}
