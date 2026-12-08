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

    /** GameTestHelper#getEntities(type, pos, radius) from 1.19, which 1.18.2 lacks. */
    public static <T extends net.minecraft.world.entity.Entity> java.util.List<T> getEntities(GameTestHelper helper,
            net.minecraft.world.entity.EntityType<T> type, net.minecraft.core.BlockPos pos, double radius) {
        net.minecraft.world.phys.Vec3 center = net.minecraft.world.phys.Vec3.atBottomCenterOf(helper.absolutePos(pos));
        return helper.getLevel().getEntities(type, new net.minecraft.world.phys.AABB(center, center).inflate(radius),
                entity -> entity.isAlive() && entity.position().closerThan(center, radius));
    }

    public static <T> void assertValueEqual(GameTestHelper helper, T actual, T expected, String name) {
        if (!Objects.equals(actual, expected)) {
            throw new GameTestAssertException("Expected " + name + " to be " + expected + ", but was " + actual);
        }
    }
}
