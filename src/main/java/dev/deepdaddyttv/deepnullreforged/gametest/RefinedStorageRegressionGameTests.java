package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterEntry;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterList;
import net.minecraft.core.component.DataComponentPatch;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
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
 * classpath (it needs NeoForge 26.1.2.22 or newer); otherwise each test passes without checking anything.
 */
@PrefixGameTestTemplate(false)
public final class RefinedStorageRegressionGameTests {
    private static final String COMPAT = "dev.deepdaddyttv.deepnullreforged.integration.refinedstorage.RefinedStorageTransferCompat";
    private static final String STORAGE = "com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent";
    private static final String ACTOR = "com.refinedmods.refinedstorage.api.storage.Actor";

    private RefinedStorageRegressionGameTests() {
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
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
        Method moveTo = compat.getMethod("moveFluidsToStorage", DeepNullInventory.class, storageClass, actorClass);
        helper.assertTrue((Boolean) moveTo.invoke(null, push, pushStorage.proxy(), actor), "Fluid push should move stored fluids into the network");
        helper.assertValueEqual(pushStorage.amount(fluidKey.newInstance(Fluids.WATER, DataComponentPatch.EMPTY)), (long) FluidType.BUCKET_VOLUME * 2, "The network receives water");
        helper.assertValueEqual(pushStorage.amount(fluidKey.newInstance(Fluids.LAVA, DataComponentPatch.EMPTY)), (long) FluidType.BUCKET_VOLUME, "The network receives lava");

        DeepNullInventory refill = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        refill.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);
        FakeNetworkStorage refillStorage = new FakeNetworkStorage(storageClass);
        refillStorage.put(fluidKey.newInstance(Fluids.WATER, DataComponentPatch.EMPTY), FluidType.BUCKET_VOLUME * 3L);
        refillStorage.put(fluidKey.newInstance(Fluids.LAVA, DataComponentPatch.EMPTY), FluidType.BUCKET_VOLUME * 4L);
        Method refillFluids = compat.getMethod("refillStoredFluidTypes", DeepNullInventory.class, storageClass, actorClass);
        helper.assertTrue((Boolean) refillFluids.invoke(null, refill, refillStorage.proxy(), actor), "Refill pulls matching fluids");
        helper.assertValueEqual(refill.getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME * 4, "Matching fluid is refilled");
        helper.assertValueEqual(refillStorage.amount(fluidKey.newInstance(Fluids.LAVA, DataComponentPatch.EMPTY)), FluidType.BUCKET_VOLUME * 4L, "Other fluids stay in the network");
        helper.succeed();
    }

    /** What the filter blocks has to stay in the network: taking it out with nowhere to put it would destroy it. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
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
        compat.getMethod("refillStoredFluidTypes", DeepNullInventory.class, storageClass, actorClass).invoke(null, fluids, storage.proxy(), source);
        helper.assertValueEqual(fluids.getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME, "The blocked fluid is not refilled");
        helper.assertValueEqual(storage.amount(water), 6000L, "and stays in the network");
        helper.succeed();
    }

    /** Crouch-right-click with a Null on a Grid and on an Interface of a real network moves its items in. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void crouch_click_on_a_real_grid_or_interface_moves_items(GameTestHelper helper) {
        if (!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(rs("interface"))) {
            helper.succeed();
            return;
        }
        var level = helper.getLevel();
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(3.5D, 2.0D, 4.5D)));
        String[] blocks = {"creative_controller", "creative_storage_block", "grid", "interface"};
        for (int x = 0; x < blocks.length; x++) {
            var pos = new net.minecraft.core.BlockPos(1 + x, 1, 2);
            helper.setBlock(pos.below(), net.minecraft.world.level.block.Blocks.STONE);
            helper.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
            helper.setBlock(pos.south(), net.minecraft.world.level.block.Blocks.AIR);
            var floor = helper.absolutePos(pos.below());
            ItemStack stack = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(rs(blocks[x])));
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
            player.gameMode.useItemOn(player, level, stack, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(floor).add(0, 0.5D, 0),
                            net.minecraft.core.Direction.UP, floor, false));
            if (level.getBlockEntity(helper.absolutePos(pos)) == null) {
                // The storage block's item refuses a player without a profile here; set it directly.
                helper.setBlock(pos, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(rs(blocks[x])));
            }
            helper.assertTrue(level.getBlockEntity(helper.absolutePos(pos)) != null, blocks[x] + " is placed, found " + level.getBlockState(helper.absolutePos(pos)));
        }
        helper.runAfterDelay(40, () -> {
            for (int x = 2; x < blocks.length; x++) {
                var target = helper.absolutePos(new net.minecraft.core.BlockPos(1 + x, 1, 2));
                ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
                DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, nullStack, level.registryAccess(), null);
                inventory.setStackInSlot(0, new ItemStack(COBBLESTONE, 20));
                inventory.setSelectedSlot(0);
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, nullStack);
                player.setShiftKeyDown(true);
                player.gameMode.useItemOn(player, level, nullStack, net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(target).add(0, 0, 0.5D),
                                net.minecraft.core.Direction.SOUTH, target, false));
                player.setShiftKeyDown(false);
                helper.assertFalse(level.getBlockState(target.south()).is(net.minecraft.world.level.block.Blocks.COBBLESTONE), "No cobblestone is placed at the " + blocks[x]);
                helper.assertValueEqual(new DeepNullInventory(DeepNullTier.IRON, player.getMainHandItem(), level.registryAccess(), null).getStackInSlot(0).getCount(), 1,
                        "The " + blocks[x] + " takes 19 and the Null keeps 1");
            }
            helper.succeed();
        });
    }

    private static net.minecraft.resources.ResourceLocation rs(String path) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("refinedstorage", path);
    }

    private static boolean classPresent(String className) {
        try {
            Class.forName(className, false, RefinedStorageRegressionGameTests.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError exception) {
            return false;
        }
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
