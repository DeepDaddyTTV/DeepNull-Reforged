package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.StructureUtils;
import net.minecraft.gametest.framework.TestFunction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Registers every DeepNull GameTest so it force-loads the chunks round it and starts once those chunks tick entities. A test placed at
 * a chunk edge would otherwise have blocks in a neighbouring chunk that don't tick and drops hidden from entity lookups.
 * Test names and templates are built the same way as for a plain {@code @GameTest} method.
 */
@GameTestHolder(DeepNullReforged.MODID)
public final class ChunkLoadedGameTests {
    private static final int SETUP_DELAY_TICKS = 3;
    /** Added to every test's timeout: the time the chunks round it may take to start ticking entities. */
    private static final int CHUNK_WAIT_TICKS = 400;
    /** The test starts by this tick even if a chunk round it isn't ticking entities yet. */
    private static final long CHUNK_WAIT_LIMIT_TICKS = 300L;

    private static final String[] TEST_CLASSES = {
            "DeepNullRegressionGameTests",
            "NullWorkbenchRegressionGameTests",
            "CraftingTransferRegressionGameTests",
            "DampNullRecipeGameTests",
            "DockEnergyGameTests",
            "DockSidesGameTests",
            "DockableNullGameTests",
            "EnderChannelGameTests",
            "FuzzyUpgradeGameTests",
            "NullFilterGameTests",
            "ChemicalFilterGameTests",
            "BalloonGameTests",
            "NullControllerGameTests",
            "ThemeLayoutGameTests",
            "UnlimitedFluidGameTests",
            "AdvancementGameTests",
            "PackRecipeGameTests",
            "Ae2RegressionGameTests",
            "MekanismRegressionGameTests",
            "IssueRegressionGameTests",
            "RefinedStorageRegressionGameTests",
    };

    private ChunkLoadedGameTests() {
    }

    @GameTestGenerator
    public static Collection<TestFunction> allTests() {
        List<TestFunction> functions = new ArrayList<>();
        for (String simpleName : TEST_CLASSES) {
            Class<?> testClass;
            Method[] methods;
            try {
                testClass = Class.forName(ChunkLoadedGameTests.class.getPackageName() + "." + simpleName);
                methods = testClass.getDeclaredMethods();
            } catch (ClassNotFoundException | LinkageError exception) {
                DeepNullReforged.LOGGER.warn("Skipping GameTests in {}", simpleName, exception);
                continue;
            }
            for (Method method : methods) {
                GameTest test = method.getAnnotation(GameTest.class);
                if (test != null) {
                    functions.add(toTestFunction(testClass, method, test));
                }
            }
        }
        return functions;
    }

    private static TestFunction toTestFunction(Class<?> testClass, Method method, GameTest test) {
        PrefixGameTestTemplate prefixSetting = testClass.getAnnotation(PrefixGameTestTemplate.class);
        String prefix = prefixSetting == null || prefixSetting.value() ? testClass.getSimpleName().toLowerCase() + "." : "";
        String testName = prefix + method.getName().toLowerCase();
        String template = DeepNullReforged.MODID + ":" + (test.template().isEmpty() ? testName : prefix + test.template());
        // Same argument order as GameTestRegistry uses for annotated methods.
        return new TestFunction(test.batch(), testName, template, StructureUtils.getRotationForRotationSteps(test.rotationSteps()),
                test.timeoutTicks() + CHUNK_WAIT_TICKS, test.setupTicks(), test.required(), test.manualOnly(), test.requiredSuccesses(), test.attempts(),
                test.skyAccess(), helper -> runAfterChunksLoad(method, helper));
    }

    private static void runAfterChunksLoad(Method method, GameTestHelper helper) {
        DeepNullGameTestSupport.forceLoadAround(helper);
        // A sequence, not runAfterDelay: a body that schedules its own delays would change the delay map while the
        // test is walking it.
        helper.startSequence()
                .thenIdle(SETUP_DELAY_TICKS)
                // Then wait until every loaded chunk ticks entities: at a chunk edge, a test's drops or blocks can sit
                // in the next chunk, which isn't ready after a fixed few ticks on a slower machine.
                // Wait at most CHUNK_WAIT_LIMIT_TICKS, then start anyway: under load a far chunk can take longer, and
                // failing every test in that row helps nobody.
                .thenWaitUntil(() -> DeepNullGameTestSupport.assertEntityTickingAround(helper, CHUNK_WAIT_LIMIT_TICKS))
                .thenExecute(() -> invoke(method, helper));
    }

    private static void invoke(Method method, GameTestHelper helper) {
        try {
            method.invoke(null, helper);
        } catch (InvocationTargetException exception) {
            if (exception.getCause() instanceof GameTestAssertException assertion) {
                throw assertion;
            }
            // The body now runs inside a sequence, which only turns assertion errors into a failed test. Anything else
            // would escape the test tick, so report it as a failure here.
            DeepNullReforged.LOGGER.error("GameTest {} threw", method.getName(), exception.getCause());
            throw new GameTestAssertException(method.getName() + " threw " + exception.getCause());
        } catch (IllegalAccessException exception) {
            throw new GameTestAssertException(method.getName() + " could not be called: " + exception);
        }
    }
}
