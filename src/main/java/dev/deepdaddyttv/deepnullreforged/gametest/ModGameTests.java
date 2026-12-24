package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

public final class ModGameTests {
    private static final Identifier EMPTY_STRUCTURE = DeepNullReforged.id("empty");
    private static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, DeepNullReforged.MODID);
    private static final List<RegisteredGameTest> REGISTERED_TESTS = new ArrayList<>();

    static {
        registerSuite("deepnull", DeepNullRegressionGameTests.class);
        registerSuite("ender_channel", EnderChannelGameTests.class);
        registerSuite("dock_energy", DockEnergyGameTests.class);
        registerSuite("dockable_add_on", DockableNullGameTests.class);
        registerSuite("automation_transfer", AutomationTransferGameTests.class);
        registerSuite("workbench", NullWorkbenchRegressionGameTests.class);
        registerSuite("crafting_transfer", CraftingTransferRegressionGameTests.class);
        registerSuite("ae2", Ae2RegressionGameTests.class);
        registerSuite("refined_storage", RefinedStorageRegressionGameTests.class);
        registerSuite("mekanism", MekanismRegressionGameTests.class);
        registerSuite("theme_layout", ThemeLayoutGameTests.class);
        registerSuite("dampnull_recipes", DampNullRecipeGameTests.class);
        registerSuite("null_controller", NullControllerGameTests.class);
        registerSuite("fuzzy_upgrade", FuzzyUpgradeGameTests.class);
        registerSuite("unlimited_fluids", UnlimitedFluidGameTests.class);
        registerSuite("balloon_upgrade", BalloonGameTests.class);
        registerSuite("null_filter", NullFilterGameTests.class);
        registerSuite("void_limit", VoidLimitGameTests.class);
        registerSuite("advancements", AdvancementGameTests.class);
        registerSuite("pack_recipes", PackRecipeGameTests.class);
    }

    private ModGameTests() {
    }

    public static void register(IEventBus modEventBus) {
        TEST_FUNCTIONS.register(modEventBus);
        DockableNullGameTests.registerItem(modEventBus);
        TestTank.register(modEventBus);
        modEventBus.addListener(ModGameTests::registerGameTests);
    }

    private static void registerSuite(String suiteName, Class<?> testClass) {
        List<Method> testMethods = java.util.Arrays.stream(testClass.getDeclaredMethods())
                .filter(method -> Modifier.isPublic(method.getModifiers()))
                .filter(method -> Modifier.isStatic(method.getModifiers()))
                .filter(method -> method.getReturnType() == Void.TYPE)
                .filter(method -> method.getParameterCount() == 1)
                .filter(method -> method.getParameterTypes()[0] == GameTestHelper.class)
                .sorted(Comparator.comparing(Method::getName))
                .toList();
        if (testMethods.isEmpty()) {
            throw new IllegalStateException("No GameTest methods found in " + testClass.getName());
        }

        for (Method method : testMethods) {
            String path = suiteName + "/" + method.getName();
            Identifier id = DeepNullReforged.id(path);
            TEST_FUNCTIONS.register(path, () -> helper -> runAfterChunksLoad(method, helper));
            REGISTERED_TESTS.add(new RegisteredGameTest(id, ResourceKey.create(Registries.TEST_FUNCTION, id)));
        }
    }

    private static void registerGameTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(
                DeepNullReforged.id("default_gametest_env"),
                new TestEnvironmentDefinition.AllOf()
        );

        for (RegisteredGameTest test : REGISTERED_TESTS) {
            TestData<Holder<TestEnvironmentDefinition<?>>> data = new TestData<>(
                    environment,
                    net.minecraft.world.level.Level.OVERWORLD,
                    EMPTY_STRUCTURE,
                    760,
                    0,
                    true,
                    Rotation.NONE,
                    false,
                    1,
                    1,
                    false,
                    0
            );
            event.registerTest(test.id(), testData -> new FunctionGameTestInstance(test.functionKey(), testData), data);
        }
    }

    /**
     * Every test force-loads the chunks round it and starts a few ticks later. A test placed at a chunk edge would
     * otherwise have blocks in a neighbouring chunk that don't tick and drops hidden from entity lookups.
     */
    private static void runAfterChunksLoad(Method method, GameTestHelper helper) {
        DeepNullGameTestSupport.forceLoadAround(helper);
        // A sequence, not runAfterDelay: a body that schedules its own delays would change the delay map while the
        // test is walking it.
        // A sequence only catches assertion failures, so any other exception becomes one here instead of escaping the
        // server tick.
        helper.startSequence()
                .thenIdle(SETUP_DELAY_TICKS)
                // Then wait until the chunks round the test tick entities (at most CHUNK_WAIT_LIMIT_TICKS): at a chunk
                // edge a test's drops or blocks can sit in the next chunk, which a slower machine hasn't readied yet.
                .thenWaitUntil(() -> DeepNullGameTestSupport.assertEntityTickingAround(helper, CHUNK_WAIT_LIMIT_TICKS))
                .thenExecute(() -> {
            try {
                invoke(method, helper);
            } catch (net.minecraft.gametest.framework.GameTestException exception) {
                throw exception;
            } catch (RuntimeException exception) {
                DeepNullReforged.LOGGER.error("GameTest {} threw", method.getName(), exception);
                helper.fail(exception.toString());
            }
        });
    }

    private static final int SETUP_DELAY_TICKS = 3;

    /** The test starts by this tick even if a chunk round it isn't ticking entities yet. */

    private static final long CHUNK_WAIT_LIMIT_TICKS = 300L;

    private static void invoke(Method method, GameTestHelper helper) {
        try {
            method.invoke(null, helper);
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new RuntimeException("Failed to run GameTest " + method.getDeclaringClass().getSimpleName() + "#" + method.getName(), cause);
        } catch (ReflectiveOperationException exception) {
            throw new RuntimeException("Failed to invoke GameTest " + method.getDeclaringClass().getSimpleName() + "#" + method.getName(), exception);
        }
    }

    private record RegisteredGameTest(Identifier id, ResourceKey<Consumer<GameTestHelper>> functionKey) {
    }
}
