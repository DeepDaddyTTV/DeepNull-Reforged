package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import static net.minecraft.world.item.Items.COBBLESTONE;
import static net.minecraft.world.item.Items.DIRT;
import static net.minecraft.world.item.Items.STICK;

/**
 * Refined Storage shift-click transfer, against a stand-in network storage. Runs only when Refined Storage is on the
 * classpath (Refined Storage 1.12 for Forge 1.20.1); otherwise each test passes without checking anything.
 */
@GameTestHolder(DeepNullReforged.MODID)
@PrefixGameTestTemplate(false)
public final class RefinedStorageRegressionGameTests {
    private static final String COMPAT = "dev.deepdaddyttv.deepnullreforged.integration.refinedstorage.RefinedStorageTransferCompat";
    private static final String NETWORK = "com.refinedmods.refinedstorage.api.network.INetwork";

    private RefinedStorageRegressionGameTests() {
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void refined_storage_item_transfer_pushes_and_refills_only_matching_types(GameTestHelper helper) throws ReflectiveOperationException {
        if (!classPresent(NETWORK)) {
            helper.succeed();
            return;
        }
        Class<?> compat = Class.forName(COMPAT);
        Class<?> networkClass = Class.forName(NETWORK);

        DeepNullInventory push = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        push.setStackInSlot(0, new ItemStack(COBBLESTONE, 8));
        push.setStackInSlot(1, new ItemStack(DIRT, 5));
        push.setCustomExtractionMinimum(0, 0);
        push.setCustomExtractionMinimum(1, 0);
        FakeNetwork pushStorage = new FakeNetwork(networkClass);
        Method moveTo = compat.getMethod("moveItemsToStorage", DeepNullInventory.class, networkClass);
        helper.assertTrue((Boolean) moveTo.invoke(null, push, pushStorage.proxy()), "Item push should move stored items into the network");
        DeepNullGameTestSupport.assertValueEqual(helper, pushStorage.amount(COBBLESTONE), 8L, "The network receives cobblestone");
        DeepNullGameTestSupport.assertValueEqual(helper, pushStorage.amount(DIRT), 5L, "The network receives dirt");

        DeepNullInventory refill = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        refill.setStackInSlot(0, new ItemStack(COBBLESTONE, 1));
        FakeNetwork refillStorage = new FakeNetwork(networkClass);
        refillStorage.put(COBBLESTONE, 6L);
        refillStorage.put(STICK, 9L);
        Method refillItems = compat.getMethod("refillStoredItemTypes", DeepNullInventory.class, networkClass);
        helper.assertTrue((Boolean) refillItems.invoke(null, refill, refillStorage.proxy()), "Refill pulls matching items");
        DeepNullGameTestSupport.assertValueEqual(helper, refill.getStackInSlot(0).getCount(), 7, "Matching items are refilled");
        helper.assertTrue(refill.getStackInSlot(1).isEmpty(), "Other network items do not create new stacks");
        DeepNullGameTestSupport.assertValueEqual(helper, refillStorage.amount(STICK), 9L, "Other items stay in the network");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void refined_storage_fluid_transfer_pushes_and_refills_only_matching_types(GameTestHelper helper) throws ReflectiveOperationException {
        if (!classPresent(NETWORK)) {
            helper.succeed();
            return;
        }
        Class<?> compat = Class.forName(COMPAT);
        Class<?> networkClass = Class.forName(NETWORK);

        DeepNullInventory push = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        push.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME * 2), false);
        push.fillFluid(new FluidStack(Fluids.LAVA, FluidType.BUCKET_VOLUME), false);
        FakeNetwork pushStorage = new FakeNetwork(networkClass);
        Method moveTo = compat.getMethod("moveFluidsToStorage", DeepNullInventory.class, networkClass);
        helper.assertTrue((Boolean) moveTo.invoke(null, push, pushStorage.proxy()), "Fluid push should move stored fluids into the network");
        DeepNullGameTestSupport.assertValueEqual(helper, pushStorage.amount(Fluids.WATER), (long) FluidType.BUCKET_VOLUME * 2, "The network receives water");
        DeepNullGameTestSupport.assertValueEqual(helper, pushStorage.amount(Fluids.LAVA), (long) FluidType.BUCKET_VOLUME, "The network receives lava");

        DeepNullInventory refill = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        refill.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);
        FakeNetwork refillStorage = new FakeNetwork(networkClass);
        refillStorage.put(Fluids.WATER, FluidType.BUCKET_VOLUME * 3L);
        refillStorage.put(Fluids.LAVA, FluidType.BUCKET_VOLUME * 4L);
        Method refillFluids = compat.getMethod("refillStoredFluidTypes", DeepNullInventory.class, networkClass);
        helper.assertTrue((Boolean) refillFluids.invoke(null, refill, refillStorage.proxy()), "Refill pulls matching fluids");
        DeepNullGameTestSupport.assertValueEqual(helper, refill.getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME * 4, "Matching fluid is refilled");
        DeepNullGameTestSupport.assertValueEqual(helper, refillStorage.amount(Fluids.LAVA), FluidType.BUCKET_VOLUME * 4L, "Other fluids stay in the network");
        helper.succeed();
    }

    private static boolean classPresent(String className) {
        try {
            Class.forName(className, false, RefinedStorageRegressionGameTests.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError exception) {
            return false;
        }
    }

    /** Stand-in for a network: an unlimited map keyed by item or fluid, honouring SIMULATE and PERFORM. */
    private static final class FakeNetwork implements InvocationHandler {
        private final Map<Object, Long> contents = new HashMap<>();
        private final Object proxy;

        private FakeNetwork(Class<?> networkClass) {
            this.proxy = Proxy.newProxyInstance(networkClass.getClassLoader(), new Class<?>[]{networkClass}, this);
        }

        private Object proxy() {
            return proxy;
        }

        private long amount(Object key) {
            return contents.getOrDefault(key, 0L);
        }

        private void put(Object key, long amount) {
            contents.put(key, amount);
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            return switch (method.getName()) {
                case "insertItem" -> {
                    ItemStack stack = (ItemStack) args[0];
                    insert(stack.getItem(), (Integer) args[1], args[2]);
                    yield ItemStack.EMPTY;
                }
                case "extractItem" -> {
                    ItemStack stack = (ItemStack) args[0];
                    long moved = extract(stack.getItem(), (Integer) args[1], args[args.length - 1]);
                    yield moved <= 0 ? ItemStack.EMPTY : stack.copyWithCount((int) moved);
                }
                case "insertFluid" -> {
                    FluidStack stack = (FluidStack) args[0];
                    insert(stack.getFluid(), (Integer) args[1], args[2]);
                    yield FluidStack.EMPTY;
                }
                case "extractFluid" -> {
                    FluidStack stack = (FluidStack) args[0];
                    long moved = extract(stack.getFluid(), (Integer) args[1], args[args.length - 1]);
                    yield moved <= 0 ? FluidStack.EMPTY : new FluidStack(stack.getFluid(), (int) moved);
                }
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                case "toString" -> "FakeNetwork";
                default -> throw new UnsupportedOperationException("Unsupported network method in test: " + method.getName());
            };
        }

        private static boolean perform(Object action) {
            return "PERFORM".equals(((Enum<?>) action).name());
        }

        private void insert(Object key, long amount, Object action) {
            if (amount > 0L && perform(action)) {
                contents.merge(key, amount, Long::sum);
            }
        }

        private long extract(Object key, long amount, Object action) {
            long available = contents.getOrDefault(key, 0L);
            long extracted = Math.min(amount, available);
            if (perform(action) && extracted > 0L) {
                if (available - extracted <= 0L) {
                    contents.remove(key);
                } else {
                    contents.put(key, available - extracted);
                }
            }
            return extracted;
        }
    }
}
