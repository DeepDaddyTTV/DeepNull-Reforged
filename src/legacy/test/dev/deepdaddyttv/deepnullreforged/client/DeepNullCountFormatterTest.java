package dev.deepdaddyttv.deepnullreforged.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeepNullCountFormatterTest {
    @Test
    void compactCounts() {
        assertEquals("999", DeepNullCountFormatter.formatCompact(999));
        assertEquals("1K", DeepNullCountFormatter.formatCompact(1000));
        assertEquals("1.5K", DeepNullCountFormatter.formatCompact(1599));
        assertEquals("499K", DeepNullCountFormatter.formatCompact(499936));
        assertEquals("2.1B", DeepNullCountFormatter.formatCompact(Integer.MAX_VALUE));
    }

    @Test
    void exactCounts() {
        assertEquals("64", DeepNullCountFormatter.formatExact(64));
        assertEquals("499,936", DeepNullCountFormatter.formatExact(499936));
    }

    @Test
    void updateVersions() {
        assertTrue(DeepNullUpdateChecker.isNewerVersion("4.3.1", "4.3.0"));
        assertFalse(DeepNullUpdateChecker.isNewerVersion("v4.3.0", "4.3.0"));
        assertFalse(DeepNullUpdateChecker.isNewerVersion("4.2.1", "4.3.0"));
    }
}
