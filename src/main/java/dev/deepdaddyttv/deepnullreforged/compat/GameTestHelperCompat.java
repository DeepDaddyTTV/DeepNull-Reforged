package dev.deepdaddyttv.deepnullreforged.compat;

import java.util.Objects;
import net.minecraft.gametest.framework.GameTestAssertException;

/**
 * GameTestHelper assertions added after 1.20.1. Loom injects this interface into GameTestHelper
 * (fabric.mod.json "loom:injected_interfaces") and GameTestHelperCompatMixin applies it.
 */
public interface GameTestHelperCompat {
    default void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    default void assertFalse(boolean condition, String message) {
        if (condition) {
            throw new GameTestAssertException(message);
        }
    }

    default <N> void assertValueEqual(N actual, N expected, String name) {
        if (!Objects.equals(actual, expected)) {
            throw new GameTestAssertException("Expected " + name + " to be " + expected + ", but was " + actual);
        }
    }
}
