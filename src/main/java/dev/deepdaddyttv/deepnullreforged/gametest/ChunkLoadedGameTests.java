package dev.deepdaddyttv.deepnullreforged.gametest;

import net.fabricmc.fabric.api.gametest.v1.CustomTestMethodInvoker;
import net.minecraft.gametest.framework.GameTestHelper;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * Runs every test once the chunks round it are force-loaded and entity-ticking. A test near a chunk edge could
 * otherwise miss its own entities or blocks in a neighbouring chunk that isn't ticking yet.
 * Uses a sequence, not runAfterDelay: a body that schedules its own delays would change the test's delay map while
 * it is being walked and crash the server.
 */
interface ChunkLoadedGameTests extends CustomTestMethodInvoker {
    /**
     * How long a test may wait for its chunks: 30 seconds, as each waiting tick is slowed to 25 ms.
     * Every test adds the ticks it needs itself to this in its maxTicks.
     */
    int CHUNK_WAIT_TICKS = 1200;

    @Override
    default void invokeTestMethod(GameTestHelper helper, Method method) {
        DeepNullGameTestSupport.forceLoadAround(helper);
        // A sequence only catches assertion failures, so any other exception becomes one here instead of escaping the
        // server tick.
        helper.startSequence()
                .thenIdle(3)
                // Then wait until the chunks round the test tick entities (at most CHUNK_WAIT_TICKS): at a chunk
                // edge a test's drops or blocks can sit in the next chunk, which a slower machine hasn't readied yet.
                // Every test's maxTicks allows for this wait.
                .thenWaitUntil(() -> DeepNullGameTestSupport.assertEntityTickingAround(helper))
                .thenExecute(() -> {
            try {
                invoke(helper, method);
            } catch (net.minecraft.gametest.framework.GameTestException exception) {
                throw exception;
            } catch (RuntimeException exception) {
                dev.deepdaddyttv.deepnullreforged.DeepNullReforged.LOGGER.error("GameTest {} threw", method.getName(), exception);
                helper.fail(exception.toString());
            }
        });
    }

    private void invoke(GameTestHelper helper, Method method) {
        try {
            method.invoke(this, helper);
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getTargetException();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new RuntimeException("Failed to invoke test method " + method.getName(), cause);
        } catch (IllegalAccessException exception) {
            throw new RuntimeException("Failed to invoke test method " + method.getName(), exception);
        }
    }
}
