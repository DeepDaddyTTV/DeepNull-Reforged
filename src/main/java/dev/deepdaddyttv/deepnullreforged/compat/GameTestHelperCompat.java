package dev.deepdaddyttv.deepnullreforged.compat;

import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTestAssertException;

/**
 * GameTestHelper assertions added after 1.19.2. Loom injects this interface into GameTestHelper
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

    /** Entities of a type within a radius of a structure-relative position (added to GameTestHelper in 1.19). */
    default <E extends Entity> List<E> getEntities(EntityType<E> type, BlockPos relativePos, double radius) {
        GameTestHelper helper = (GameTestHelper) (Object) this;
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(relativePos));
        return helper.getLevel().getEntities(type, new AABB(center, center).inflate(radius), entity -> entity.isAlive());
    }
}
