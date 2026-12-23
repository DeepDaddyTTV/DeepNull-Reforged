package dev.deepdaddyttv.deepnullreforged.gametest;

import java.lang.reflect.Method;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Every test force-loads the chunks round it and starts a few ticks later. A test placed at a chunk edge would
 * otherwise have blocks in a neighbouring chunk that don't tick and drops hidden from entity lookups.
 */
interface ChunkLoadedGameTest extends FabricGameTest {
    int SETUP_DELAY_TICKS = 3;
    /** The test starts by this tick even if a chunk round it isn't ticking entities yet. */
    long CHUNK_WAIT_LIMIT_TICKS = 300L;

    @Override
    default void invokeTestMethod(GameTestHelper helper, Method method) {
        GameTest settings = method.getAnnotation(GameTest.class);
        if (settings != null && settings.timeoutTicks() < DeepNullGameTestSupport.TIMEOUT_TICKS) {
            helper.fail("Set timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS, or a slow chunk load can time this test out");
            return;
        }
        DeepNullGameTestSupport.forceLoadAround(helper);
        // A sequence, not runAfterDelay: a body that schedules its own delays would change the delay map while the
        // test is walking it.
        // A sequence only catches assertion failures, so any other exception becomes one here instead of escaping the
        // server tick.
        helper.startSequence().thenIdle(SETUP_DELAY_TICKS)
                // Then wait (at most CHUNK_WAIT_LIMIT_TICKS) until the chunks round the test tick entities: at a chunk
                // edge a test's drops or blocks can sit in the next chunk, which a slower machine hasn't readied yet.
                .thenWaitUntil(() -> DeepNullGameTestSupport.assertEntityTickingAround(helper, CHUNK_WAIT_LIMIT_TICKS))
                .thenExecute(() -> {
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
