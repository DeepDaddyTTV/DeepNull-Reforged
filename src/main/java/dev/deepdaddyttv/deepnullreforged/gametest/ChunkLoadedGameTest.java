package dev.deepdaddyttv.deepnullreforged.gametest;

import java.lang.reflect.Method;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.gametest.framework.GameTestAssertException;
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
        // A sequence only catches assertion failures, so any other exception becomes one here instead of escaping the
        // server tick.
        helper.startSequence().thenIdle(SETUP_DELAY_TICKS).thenExecute(() -> {
            try {
                FabricGameTest.super.invokeTestMethod(helper, method);
            } catch (GameTestAssertException exception) {
                throw exception;
            } catch (RuntimeException exception) {
                DeepNullReforged.LOGGER.error("GameTest {} threw", method.getName(), exception);
                helper.fail(exception.toString());
            }
        });
    }
}
