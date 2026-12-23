package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterEntry;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterList;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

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
 * classpath (-PincludeRefinedStorageRuntime=true); otherwise each test passes without checking anything. Fluids are
 * counted in droplets on the network side, as Refined Storage does on Fabric.
 */
public final class RefinedStorageRegressionGameTests implements ChunkLoadedGameTest {
    private static final String COMPAT = "dev.deepdaddyttv.deepnullreforged.integration.refinedstorage.RefinedStorageTransferCompat";
    private static final String STORAGE = "com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent";
    private static final String ACTOR = "com.refinedmods.refinedstorage.api.storage.Actor";

    private static final long DROPLETS_PER_MILLIBUCKET = 81L;

    public RefinedStorageRegressionGameTests() {
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void refined_storage_grid_without_network_refuses_crouch_click(GameTestHelper helper) {
        var gridId = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("refinedstorage", "grid");
        if (!net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(gridId)) {
            helper.succeed();
            return;
        }
        net.minecraft.core.BlockPos gridPos = new net.minecraft.core.BlockPos(1, 1, 1);
        helper.setBlock(gridPos, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(gridId));
        net.minecraft.core.BlockPos absoluteGridPos = helper.absolutePos(gridPos);
        ItemStack held = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory heldInventory = new DeepNullInventory(DeepNullTier.REDSTONE, held, helper.getLevel().registryAccess(), null);
        heldInventory.setStackInSlot(0, new ItemStack(COBBLESTONE, 8));
        heldInventory.setSelectedSlot(0);
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held);
        player.setShiftKeyDown(true);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(absoluteGridPos),
                net.minecraft.core.Direction.UP, absoluteGridPos, false);
        try {
            var result = held.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
            helper.assertValueEqual(result, net.minecraft.world.InteractionResult.FAIL, "A Grid with no network refuses");
            helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.AIR, gridPos.above());
        } finally {
            player.setShiftKeyDown(false);
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void refined_storage_item_transfer_pushes_and_refills_only_matching_types(GameTestHelper helper) throws ReflectiveOperationException {
        if (!classPresent(STORAGE)) {
            helper.succeed();
            return;
        }
        Class<?> compat = Class.forName(COMPAT);
        Class<?> storageClass = Class.forName(STORAGE);
        Class<?> actorClass = Class.forName(ACTOR);
        Object actor = actorClass.getField("EMPTY").get(null);
        Class<?> itemResource = Class.forName("com.refinedmods.refinedstorage.common.support.resource.ItemResource");
        Method itemKey = itemResource.getMethod("ofItemStack", ItemStack.class);

        DeepNullInventory push = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        push.setStackInSlot(0, new ItemStack(COBBLESTONE, 8));
        push.setStackInSlot(1, new ItemStack(DIRT, 5));
        push.setCustomExtractionMinimum(0, 0);
        push.setCustomExtractionMinimum(1, 0);
        FakeNetworkStorage pushStorage = new FakeNetworkStorage(storageClass);
        Method moveTo = compat.getMethod("moveItemsToStorage", DeepNullInventory.class, storageClass, actorClass);
        helper.assertTrue((Boolean) moveTo.invoke(null, push, pushStorage.proxy(), actor), "Item push should move stored items into the network");
        helper.assertValueEqual(pushStorage.amount(itemKey.invoke(null, new ItemStack(COBBLESTONE))), 8L, "The network receives cobblestone");
        helper.assertValueEqual(pushStorage.amount(itemKey.invoke(null, new ItemStack(DIRT))), 5L, "The network receives dirt");

        DeepNullInventory refill = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        refill.setStackInSlot(0, new ItemStack(COBBLESTONE, 1));
        FakeNetworkStorage refillStorage = new FakeNetworkStorage(storageClass);
        refillStorage.put(itemKey.invoke(null, new ItemStack(COBBLESTONE)), 6L);
        refillStorage.put(itemKey.invoke(null, new ItemStack(STICK)), 9L);
        Method refillItems = compat.getMethod("refillStoredItemTypes", DeepNullInventory.class, storageClass, actorClass);
        helper.assertTrue((Boolean) refillItems.invoke(null, refill, refillStorage.proxy(), actor), "Refill pulls matching items");
        helper.assertValueEqual(refill.getStackInSlot(0).getCount(), 7, "Matching items are refilled");
        helper.assertTrue(refill.getStackInSlot(1).isEmpty(), "Other network items do not create new stacks");
        helper.assertValueEqual(refillStorage.amount(itemKey.invoke(null, new ItemStack(STICK))), 9L, "Other items stay in the network");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void refined_storage_fluid_transfer_pushes_and_refills_only_matching_types(GameTestHelper helper) throws ReflectiveOperationException {
        if (!classPresent(STORAGE)) {
            helper.succeed();
            return;
        }
        Class<?> compat = Class.forName(COMPAT);
        Class<?> storageClass = Class.forName(STORAGE);
        Class<?> actorClass = Class.forName(ACTOR);
        Object actor = actorClass.getField("EMPTY").get(null);
        Class<?> fluidResource = Class.forName("com.refinedmods.refinedstorage.common.support.resource.FluidResource");
        var fluidKey = fluidResource.getConstructor(Fluid.class, DataComponentPatch.class);

        DeepNullInventory push = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        push.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME * 2), false);
        push.fillFluid(new FluidStack(Fluids.LAVA, FluidType.BUCKET_VOLUME), false);
        FakeNetworkStorage pushStorage = new FakeNetworkStorage(storageClass);
        Method moveTo = compat.getMethod("moveFluidsToStorage", DeepNullInventory.class, storageClass, actorClass, long.class);
        helper.assertTrue((Boolean) moveTo.invoke(null, push, pushStorage.proxy(), actor, DROPLETS_PER_MILLIBUCKET), "Fluid push should move stored fluids into the network");
        helper.assertValueEqual(pushStorage.amount(fluidKey.newInstance(Fluids.WATER, DataComponentPatch.EMPTY)), FluidType.BUCKET_VOLUME * 2 * DROPLETS_PER_MILLIBUCKET, "The network receives water");
        helper.assertValueEqual(pushStorage.amount(fluidKey.newInstance(Fluids.LAVA, DataComponentPatch.EMPTY)), FluidType.BUCKET_VOLUME * DROPLETS_PER_MILLIBUCKET, "The network receives lava");

        DeepNullInventory refill = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        refill.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);
        FakeNetworkStorage refillStorage = new FakeNetworkStorage(storageClass);
        refillStorage.put(fluidKey.newInstance(Fluids.WATER, DataComponentPatch.EMPTY), FluidType.BUCKET_VOLUME * 3L * DROPLETS_PER_MILLIBUCKET + 40L);
        refillStorage.put(fluidKey.newInstance(Fluids.LAVA, DataComponentPatch.EMPTY), FluidType.BUCKET_VOLUME * 4L * DROPLETS_PER_MILLIBUCKET);
        Method refillFluids = compat.getMethod("refillStoredFluidTypes", DeepNullInventory.class, storageClass, actorClass, long.class);
        helper.assertTrue((Boolean) refillFluids.invoke(null, refill, refillStorage.proxy(), actor, DROPLETS_PER_MILLIBUCKET), "Refill pulls matching fluids");
        helper.assertValueEqual(refill.getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME * 4, "Matching fluid is refilled");
        helper.assertValueEqual(refillStorage.amount(fluidKey.newInstance(Fluids.LAVA, DataComponentPatch.EMPTY)), FluidType.BUCKET_VOLUME * 4L * DROPLETS_PER_MILLIBUCKET, "Other fluids stay in the network");
        helper.assertValueEqual(refillStorage.amount(fluidKey.newInstance(Fluids.WATER, DataComponentPatch.EMPTY)), 40L, "Droplets short of a millibucket stay in the network");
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

    /** What the filter blocks has to stay in the network: taking it out with nowhere to put it would destroy it. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void refill_leaves_what_the_filter_blocks_in_the_refined_storage_network(GameTestHelper helper) throws ReflectiveOperationException {
        if (!classPresent(STORAGE)) {
            helper.succeed();
            return;
        }
        Class<?> compat = Class.forName(COMPAT);
        Class<?> storageClass = Class.forName(STORAGE);
        Class<?> actorClass = Class.forName(ACTOR);
        Object source = actorClass.getField("EMPTY").get(null);
        FakeNetworkStorage storage = new FakeNetworkStorage(storageClass);

        DeepNullInventory items = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.IRON);
        items.setStackInSlot(0, new ItemStack(COBBLESTONE, 1));
        items.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.FILTER.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER));
        items.setFilterEntry(FilterList.BLOCKED, 0, FilterEntry.of(new ItemStack(COBBLESTONE)));
        Object cobblestone = Class.forName("com.refinedmods.refinedstorage.common.support.resource.ItemResource").getConstructor(net.minecraft.world.item.Item.class, DataComponentPatch.class)
                .newInstance(COBBLESTONE, DataComponentPatch.EMPTY);
        storage.put(cobblestone, 6L);
        compat.getMethod("refillStoredItemTypes", DeepNullInventory.class, storageClass, actorClass).invoke(null, items, storage.proxy(), source);
        helper.assertValueEqual(items.getStackInSlot(0).getCount(), 1, "The blocked item is not refilled");
        helper.assertValueEqual(storage.amount(cobblestone), 6L, "and stays in the network");

        DeepNullInventory fluids = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.IRON);
        fluids.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);
        fluids.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.FILTER.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER));
        fluids.setFilterEntry(FilterList.BLOCKED, 0, FilterEntry.of(new FluidStack(Fluids.WATER, 1)));
        Object water = Class.forName("com.refinedmods.refinedstorage.common.support.resource.FluidResource").getConstructor(Fluid.class, DataComponentPatch.class)
                .newInstance(Fluids.WATER, DataComponentPatch.EMPTY);
        storage.put(water, 6000L);
        compat.getMethod("refillStoredFluidTypes", DeepNullInventory.class, storageClass, actorClass, long.class).invoke(null, fluids, storage.proxy(), source, 1L);
        helper.assertValueEqual(fluids.getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME, "The blocked fluid is not refilled");
        helper.assertValueEqual(storage.amount(water), 6000L, "and stays in the network");
        helper.succeed();
    }

    /** Stand-in for a network's storage: an unlimited map honouring SIMULATE and EXECUTE. */
    private static final class FakeNetworkStorage implements InvocationHandler {
        private final Map<Object, Long> contents = new HashMap<>();
        private final Object proxy;

        private FakeNetworkStorage(Class<?> storageClass) {
            this.proxy = Proxy.newProxyInstance(storageClass.getClassLoader(), new Class<?>[]{storageClass}, this);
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
                case "insert" -> insert(args[0], ((Number) args[1]).longValue(), args[2]);
                case "extract" -> extract(args[0], ((Number) args[1]).longValue(), args[2]);
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                case "toString" -> "FakeNetworkStorage";
                default -> throw new UnsupportedOperationException("Unsupported storage method in test: " + method.getName());
            };
        }

        private static boolean execute(Object action) {
            return "EXECUTE".equals(((Enum<?>) action).name());
        }

        private long insert(Object key, long amount, Object action) {
            if (amount <= 0L) {
                return 0L;
            }
            if (execute(action)) {
                contents.merge(key, amount, Long::sum);
            }
            return amount;
        }

        private long extract(Object key, long amount, Object action) {
            long available = contents.getOrDefault(key, 0L);
            long extracted = Math.min(amount, available);
            if (execute(action) && extracted > 0L) {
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
