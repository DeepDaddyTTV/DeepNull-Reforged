package dev.deepdaddyttv.deepnullreforged.gametest;

import java.lang.reflect.Method;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Every test force-loads the chunks round it and starts a few ticks later. A test placed at a chunk edge would
 * otherwise have blocks in a neighbouring chunk that don't tick and drops hidden from entity lookups.
 */
interface ChunkLoadedGameTest extends FabricGameTest {
    int SETUP_DELAY_TICKS = 3;

    @Override
    default void invokeTestMethod(GameTestHelper helper, Method method) {
        DeepNullGameTestSupport.forceLoadAround(helper);
        // A sequence, not runAfterDelay: a body that schedules its own delays would change the delay map while the
        // test is walking it.
        helper.startSequence().thenIdle(SETUP_DELAY_TICKS).thenExecute(() -> FabricGameTest.super.invokeTestMethod(helper, method));
    }
}
