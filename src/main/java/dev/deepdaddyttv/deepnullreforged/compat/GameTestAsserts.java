package dev.deepdaddyttv.deepnullreforged.compat;

import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.Objects;

/** The message-taking GameTest assertions from later versions. */
public final class GameTestAsserts {
    private GameTestAsserts() {
    }

    public static void assertTrue(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    public static void assertFalse(GameTestHelper helper, boolean condition, String message) {
        if (condition) {
            throw new GameTestAssertException(message);
        }
    }

    public static <T> void assertValueEqual(GameTestHelper helper, T actual, T expected, String name) {
        if (!Objects.equals(actual, expected)) {
            throw new GameTestAssertException("Expected " + name + " to be " + expected + ", but was " + actual);
        }
    }
}
