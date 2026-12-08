package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.capability.DeepNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.event.CommonEvents;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.StoredChemical;
import dev.deepdaddyttv.deepnullreforged.inventory.StoneworksMaterial;
import dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferDirectionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode;
import dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.ListTag;
import net.minecraft.core.component.DataComponents;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

public final class DeepNullRegressionGameTests implements FabricGameTest {
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void docked_stoneworks_makes_clay_next_to_a_docked_water_dampnull(GameTestHelper helper) {
        BlockPos deepPos = new BlockPos(1, 1, 1);
        BlockPos dampPos = new BlockPos(2, 2, 2);
        BlockPos farPos = new BlockPos(4, 1, 1);
        helper.setBlock(deepPos, ModBlocks.DEEP_NULL_DOCK.get());
        helper.setBlock(dampPos, ModBlocks.DEEP_NULL_DOCK.get());
        helper.setBlock(farPos, ModBlocks.DEEP_NULL_DOCK.get());
        var deepDock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(deepPos));
        var dampDock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(dampPos));
        var farDock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(farPos));

        deepDock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        DeepNullInventory deep = deepDock.createInventory();
        deep.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.STONEWORKS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.STONEWORKS));
        deep.setStoneworksTargetStacks(4);
        deep.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        deep.setStoneworksMonitoring(StoneworksMaterial.CLAY, true);

        farDock.setStoredDeepNull(DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD));
        farDock.createInventory().fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);
        BlockPos absoluteDeep = helper.absolutePos(deepPos);
        helper.assertFalse(DeepNullDockBlockEntity.hasNearbyWaterDampNull(helper.getLevel(), absoluteDeep), "A DampNull two blocks away does not count");

        dampDock.setStoredDeepNull(DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD));
        helper.assertFalse(DeepNullDockBlockEntity.hasNearbyWaterDampNull(helper.getLevel(), absoluteDeep), "An empty DampNull does not count");
        dampDock.createInventory().fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);
        helper.assertTrue(DeepNullDockBlockEntity.hasNearbyWaterDampNull(helper.getLevel(), absoluteDeep), "A touching dock with water counts, corners included");

        helper.assertTrue(deepDock.createInventory().runStoneworksCycle(true), "Water support lets Stoneworks make clay");
        helper.assertTrue(DeepNullGameTestSupport.storedItemCount(deepDock.createInventory(), Items.CLAY) > 0, "Clay is produced");
        helper.assertValueEqual(dampDock.createInventory().getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME, "The water is not used up");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void fluid_names_use_the_fluid_not_its_bucket(GameTestHelper helper) {
        net.minecraft.network.chat.Component name = new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000).getHoverName();
        helper.assertTrue(name.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents translatable
                && translatable.getKey().equals("block.minecraft.water"), "Water should be named by its fluid key, not the bucket's: " + name);
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void fabric_fluid_adapter_preserves_fractional_amounts(GameTestHelper helper) throws Exception {
        var storage = new net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant>() {
            protected net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant getBlankVariant() {
                return net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.blank();
            }
            protected long getCapacity(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant variant) {
                return 161;
            }
        };
        storage.variant = net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(Fluids.WATER);
        storage.amount = 80;
        var constructor = Class.forName("dev.deepdaddyttv.deepnullreforged.registry.ModCapabilities$FabricFluidHandler")
                .getDeclaredConstructor(net.fabricmc.fabric.api.transfer.v1.storage.Storage.class);
        constructor.setAccessible(true);
        var handler = (net.neoforged.neoforge.fluids.capability.IFluidHandler) constructor.newInstance(storage);
        var execute = net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
        helper.assertTrue(handler.drain(1000, execute).isEmpty(), "Sub-mB drain must be a no-op");
        helper.assertTrue(storage.amount == 80, "Sub-mB fluid must not disappear");
        storage.amount = 161;
        helper.assertValueEqual(handler.drain(1000, execute).getAmount(), 1, "Drain must report whole mB");
        helper.assertTrue(storage.amount == 80, "Fractional remainder must remain in source");
        helper.assertValueEqual(handler.fill(new FluidStack(Fluids.WATER, 2), execute), 1, "Fill must accept only whole mB");
        helper.assertTrue(storage.amount == 161, "Fill must conserve exact Fabric units");
        helper.assertValueEqual(handler.fill(new FluidStack(Fluids.WATER, 1), execute), 0, "Full storage must reject insertion");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void world_bucket_pickups_fill_matching_tanks(GameTestHelper helper) throws Exception {
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        var stack = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        var inventory = new DeepNullInventory(DeepNullTier.REDSTONE, stack, helper.getLevel().registryAccess(), null);
        var pickup = dev.deepdaddyttv.deepnullreforged.item.DeepNullItem.class.getDeclaredMethod(
                "tryPickUpSourceFluid", net.minecraft.world.level.Level.class,
                net.minecraft.world.entity.player.Player.class, ItemStack.class, DeepNullInventory.class,
                BlockPos.class, net.minecraft.core.Direction.class);
        pickup.setAccessible(true);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int i = 0; i < 17; i++) {
            helper.getLevel().setBlock(pos, net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 3);
            pickup.invoke(null, helper.getLevel(), player, stack, inventory, pos, net.minecraft.core.Direction.UP);
        }
        helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), 16000, "First tank should fill before overflow");
        helper.assertValueEqual(inventory.getFluidInSlot(1).getAmount(), 1000, "Only overflow should enter the second tank");
        helper.assertTrue(inventory.getFluidInSlot(0).getFluid() == Fluids.WATER, "Bucket fluid must be the source variant");
        var lava = net.neoforged.neoforge.fluids.FluidUtil.getFluidContained(new ItemStack(Items.LAVA_BUCKET)).orElseThrow();
        helper.assertTrue(lava.getFluid() == Fluids.LAVA, "Lava buckets must also use the source variant");
        var legacy = new FluidStack(Fluids.FLOWING_WATER, 3000).save();
        var restored = FluidStack.parseOptional(helper.getLevel().registryAccess(), legacy);
        helper.assertTrue(restored.getFluid() == Fluids.WATER, "Existing flowing-water tanks must migrate to source water");
        helper.assertValueEqual(restored.getAmount(), 3000, "Migration must retain every stored millibucket");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void control_throw_is_bounded_to_one_stack(GameTestHelper helper) {
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        var stack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        player.getInventory().setItem(0, stack);
        var inventory = new DeepNullInventory(DeepNullTier.EMERALD, stack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.CLAY, 500000));
        var menu = DeepNullMenu.forItem(1, player.getInventory(), 0, DeepNullTier.EMERALD, DeepNullMenu.ViewMode.MAIN);
        menu.clicked(0, 1, net.minecraft.world.inventory.ClickType.THROW, player);
        helper.assertValueEqual(menu.getSlot(0).getItem().getCount(), 499936, "Ctrl+Q must remove only one vanilla stack");
        menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.THROW, player);
        helper.assertValueEqual(menu.getSlot(0).getItem().getCount(), 499935, "Q must remove only one item");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void sponge_pickups_reuse_matching_tank(GameTestHelper helper) throws Exception {
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        var stack = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        var inventory = new DeepNullInventory(DeepNullTier.REDSTONE, stack, helper.getLevel().registryAccess(), null);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.SPONGE.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.SPONGE));
        var sponge = dev.deepdaddyttv.deepnullreforged.item.DeepNullItem.class.getDeclaredMethod(
                "tryUseSpongeAbsorption", net.minecraft.world.level.Level.class,
                net.minecraft.world.entity.player.Player.class, ItemStack.class, DeepNullInventory.class, BlockPos.class);
        sponge.setAccessible(true);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        for (int i = 0; i < 3; i++) {
            helper.getLevel().setBlock(pos, net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 3);
            sponge.invoke(null, helper.getLevel(), player, stack, inventory, pos);
        }
        helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), 3000, "Sponge must fill the matching tank");
        helper.assertTrue(inventory.getFluidInSlot(1).isEmpty(), "Sponge must leave other tanks empty");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void breaking_dock_preserves_attached_contents(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get().defaultBlockState(), 3);
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(pos);
        var stack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        var inventory = new DeepNullInventory(DeepNullTier.EMERALD, stack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.CLAY, 500000));
        dock.setStoredDeepNull(stack);
        helper.getLevel().destroyBlock(pos, true);
        var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(2),
                entity -> entity.getItem().is(stack.getItem()));
        helper.assertValueEqual(drops.size(), 1, "Breaking a dock must drop exactly one attached Null");
        var restored = new DeepNullInventory(DeepNullTier.EMERALD, drops.getFirst().getItem(), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(restored.getStackInSlot(0).getCount(), 500000, "Dropped Null must retain stored contents");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void tier_support_matrix_and_defaults_stay_stable(GameTestHelper helper) {
        DeepNullInventory deepRedstone = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        DeepNullInventory deepIron = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.IRON);
        DeepNullInventory deepDiamond = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.DIAMOND);
        DeepNullInventory deepEmerald = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.EMERALD);
        DeepNullInventory dampRedstone = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);

        helper.assertFalse(deepRedstone.supportsUpgrade(DeepNullUpgradeType.FILTER), "Redstone DeepNull should not support Filter Upgrade");
        helper.assertTrue(deepRedstone.supportsUpgrade(DeepNullUpgradeType.FLUID), "Redstone DeepNull should support Fluid Upgrade");
        helper.assertFalse(deepRedstone.supportsUpgrade(DeepNullUpgradeType.ENERGY), "Redstone DeepNull should not support Energy Upgrade");
        helper.assertTrue(deepIron.supportsUpgrade(DeepNullUpgradeType.FILTER), "Iron DeepNull should support Filter Upgrade");
        helper.assertTrue(deepDiamond.supportsUpgrade(DeepNullUpgradeType.ENERGY), "Diamond DeepNull should support Energy Upgrade");
        helper.assertTrue(deepEmerald.supportsUpgrade(DeepNullUpgradeType.DEEP_ENERGY), "Emerald DeepNull should support Deep Energy Upgrade");
        helper.assertTrue(dampRedstone.supportsUpgrade(DeepNullUpgradeType.SPONGE), "Redstone DampNull should support Sponge Upgrade");
        helper.assertTrue(dampRedstone.supportsUpgrade(DeepNullUpgradeType.GAS), "Redstone DampNull should support Gas Upgrade");
        helper.assertFalse(dampRedstone.supportsUpgrade(DeepNullUpgradeType.FILTER), "DampNull should not expose DeepNull-only upgrades");

        helper.assertTrue(DeepNullConfig.voidFullItemsOnPickup(), "voidFullItemsOnPickup should default to true");
        helper.assertTrue(DeepNullConfig.voidFullFluidsOnSponge(), "voidFullFluidsOnSponge should default to true");
        helper.assertValueEqual(DeepNullTier.EMERALD.spongeRangeWidth(), 16, "Emerald sponge width");
        helper.assertValueEqual(DeepNullTier.EMERALD.spongeRangeHeight(), 12, "Emerald sponge height");
        helper.assertValueEqual(DeepNullTier.EMERALD.fluidCapacity(), 512_000, "Emerald DampNull tank capacity");
        helper.assertValueEqual(DeepNullTier.GOLD.dampNullTankCount(), 18, "Gold DampNull tank count");
        helper.assertValueEqual(DeepNullConfig.defaultStoneworksAmount(), 1, "Default Stoneworks amount");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void extraction_zero_apply_all_and_empty_reset_stay_stable(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        inventory.insertItem(0, new ItemStack(Items.COBBLESTONE, 8), false);
        inventory.insertItem(1, new ItemStack(Items.DIRT, 5), false);

        inventory.setCustomExtractionMinimum(0, 0);
        helper.assertValueEqual(inventory.getExtractionMode(0), ItemExtractionMode.KEEP_NONE, "Slot 0 extraction mode after setting zero");
        helper.assertValueEqual(inventory.getExtractionMinimum(0), 0, "Slot 0 extraction minimum after setting zero");

        helper.assertTrue(inventory.setCustomExtractionMinimumAllOccupied(16), "Apply-all extraction should report a change");
        helper.assertValueEqual(inventory.getExtractionMinimum(0), 16, "Occupied slot 0 extraction minimum");
        helper.assertValueEqual(inventory.getExtractionMinimum(1), 16, "Occupied slot 1 extraction minimum");
        helper.assertValueEqual(inventory.getExtractionMinimum(2), 1, "Empty slots should remain at Keep 1");

        inventory.setStackInSlot(0, ItemStack.EMPTY);
        helper.assertValueEqual(inventory.getExtractionMode(0), ItemExtractionMode.KEEP_1, "Cleared slot should reset to Keep 1");
        helper.assertValueEqual(inventory.getExtractionMinimum(0), 1, "Cleared slot minimum should reset to 1");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void style_defaults_variants_and_reset_round_trip(GameTestHelper helper) {
        DeepNullInventory deepInventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.EMERALD);
        int deepDefaultFrame = deepInventory.getFrameColor();
        int deepDefaultGlass = deepInventory.getGlassColor();

        helper.assertFalse(DeepNullInventory.hasCustomStyle(deepInventory.backingStack()), "Fresh DeepNull should not be marked as custom styled");
        deepInventory.setStyle(deepDefaultFrame, deepDefaultGlass, StyleGlassVariant.CREEPER);

        DeepNullInventory deepReload = new DeepNullInventory(DeepNullTier.EMERALD, deepInventory.backingStack(), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(deepReload.getStyleVariant(), StyleGlassVariant.CREEPER, "DeepNull secret variant should persist");

        deepReload.setStyleColors(0x123456, 0x654321);
        DeepNullInventory recoloredDeep = new DeepNullInventory(DeepNullTier.EMERALD, deepInventory.backingStack(), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(recoloredDeep.getStyleVariant(), StyleGlassVariant.CREEPER, "Recoloring should keep the DeepNull variant");
        helper.assertValueEqual(recoloredDeep.getFrameColor(), 0x123456, "DeepNull custom frame color");
        helper.assertValueEqual(recoloredDeep.getGlassColor(), 0x654321, "DeepNull custom glass color");

        recoloredDeep.resetStyleColors();
        DeepNullInventory resetDeep = new DeepNullInventory(DeepNullTier.EMERALD, deepInventory.backingStack(), helper.getLevel().registryAccess(), null);
        helper.assertFalse(DeepNullInventory.hasCustomStyle(resetDeep.backingStack()), "Reset DeepNull should no longer be marked as custom styled");
        helper.assertValueEqual(resetDeep.getStyleVariant(), StyleGlassVariant.DEFAULT, "Reset DeepNull variant");
        helper.assertValueEqual(resetDeep.getFrameColor(), deepDefaultFrame, "Reset DeepNull frame color");
        helper.assertValueEqual(resetDeep.getGlassColor(), deepDefaultGlass, "Reset DeepNull glass color");

        DeepNullInventory dampInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.LAPIS);
        int dampDefaultFrame = dampInventory.getFrameColor();
        int dampDefaultGlass = dampInventory.getGlassColor();
        dampInventory.setStyle(dampDefaultFrame, dampDefaultGlass, StyleGlassVariant.FISH);

        DeepNullInventory dampReload = new DeepNullInventory(DeepNullTier.LAPIS, dampInventory.backingStack(), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(dampReload.getStyleVariant(), StyleGlassVariant.FISH, "DampNull secret variant should persist");
        dampReload.resetStyleColors();
        DeepNullInventory resetDamp = new DeepNullInventory(DeepNullTier.LAPIS, dampInventory.backingStack(), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(resetDamp.getStyleVariant(), StyleGlassVariant.DEFAULT, "Reset DampNull variant");
        helper.assertValueEqual(resetDamp.getFrameColor(), dampDefaultFrame, "Reset DampNull frame color");
        helper.assertValueEqual(resetDamp.getGlassColor(), dampDefaultGlass, "Reset DampNull glass color");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void pickup_overflow_void_logic_only_matches_existing_full_slots(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);

        ItemStack fullCobble = new ItemStack(Items.COBBLESTONE);
        fullCobble.setCount(inventory.getSlotLimit(0));
        inventory.setStackInSlot(0, fullCobble);

        helper.assertTrue(inventory.shouldVoidOverflowingPickup(new ItemStack(Items.COBBLESTONE)), "Matching full slot should void pickup overflow");
        helper.assertFalse(inventory.shouldVoidOverflowingPickup(new ItemStack(Items.DIRT)), "Unstored item should not void on pickup");

        ItemStack notFullCobble = new ItemStack(Items.COBBLESTONE);
        notFullCobble.setCount(inventory.getSlotLimit(0) - 1);
        inventory.setStackInSlot(0, notFullCobble);
        helper.assertFalse(inventory.shouldVoidOverflowingPickup(new ItemStack(Items.COBBLESTONE)), "Non-full matching slot should still accept pickup");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void pickup_event_voids_only_matching_full_slots(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, deepNullStack);

        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        ItemStack fullCobble = new ItemStack(Items.COBBLESTONE);
        fullCobble.setCount(inventory.getSlotLimit(0));
        inventory.setStackInSlot(0, fullCobble);

        ItemEntity matchingOverflow = new ItemEntity(helper.getLevel(), 1.5D, 1.5D, 1.5D, new ItemStack(Items.COBBLESTONE, 5));
        helper.getLevel().addFreshEntity(matchingOverflow);
        boolean matchingHandled = CommonEvents.handleItemPickup(player, matchingOverflow);

        helper.assertTrue(matchingHandled, "Matching overflow pickup should be handled after DeepNull auto-pickup logic runs");
        helper.assertTrue(matchingOverflow.isRemoved(), "Matching overflow item should be discarded after being voided");
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), inventory.getSlotLimit(0), "Voiding overflow must not change the stored full stack");

        ItemEntity unrelatedPickup = new ItemEntity(helper.getLevel(), 2.5D, 1.5D, 1.5D, new ItemStack(Items.DIRT, 3));
        helper.getLevel().addFreshEntity(unrelatedPickup);
        boolean unrelatedHandled = CommonEvents.handleItemPickup(player, unrelatedPickup);

        helper.assertFalse(unrelatedHandled, "Unrelated pickups should remain untouched by overflow void logic");
        helper.assertFalse(unrelatedPickup.isRemoved(), "Unrelated pickups should not be discarded");
        helper.assertValueEqual(unrelatedPickup.getItem().getCount(), 3, "Unrelated pickup stack should remain unchanged");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void player_tossed_items_get_a_ten_second_pickup_delay(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, deepNullStack);

        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 8));

        ItemEntity tossed = new ItemEntity(helper.getLevel(), 1.5D, 1.5D, 1.5D, new ItemStack(Items.COBBLESTONE, 2));
        helper.getLevel().addFreshEntity(tossed);

        CommonEvents.markPlayerTossedItem(player, tossed);
        boolean handled = CommonEvents.handleItemPickup(player, tossed);

        helper.assertTrue(tossed.hasPickUpDelay(), "Player-tossed items should wait before pickup");
        helper.assertTrue(tossed.getOwner() == player, "Player-tossed items should record the tossing player as the owner");
        helper.assertFalse(handled, "Thrown items should not be absorbed by DeepNull while pickup delay is active");
        helper.assertFalse(tossed.isRemoved(), "Thrown item entity should remain while pickup delay is active");
        helper.assertValueEqual(tossed.getItem().getCount(), 2, "Thrown stack should remain unchanged while pickup delay is active");
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 8, "Stored DeepNull contents should not change during thrown-item pickup delay");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void player_tossed_unmatched_items_do_not_get_a_pickup_delay(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, deepNullStack);

        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 8));

        ItemEntity tossed = new ItemEntity(helper.getLevel(), 1.5D, 1.5D, 1.5D, new ItemStack(Items.DIRT, 2));
        tossed.setPickUpDelay(0);
        helper.getLevel().addFreshEntity(tossed);

        CommonEvents.markPlayerTossedItem(player, tossed);
        boolean handled = CommonEvents.handleItemPickup(player, tossed);

        helper.assertFalse(tossed.hasPickUpDelay(), "Unmatched tossed items should not receive a DeepNull pickup delay");
        helper.assertFalse(handled, "Unmatched tossed items should not be intercepted by DeepNull pickup handling");
        helper.assertFalse(tossed.isRemoved(), "Unmatched tossed item entity should remain untouched");
        helper.assertValueEqual(tossed.getItem().getCount(), 2, "Unmatched tossed stack should remain unchanged");
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 8, "Stored DeepNull contents should not change for unmatched tossed items");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void visible_item_handler_round_trip_preserves_large_stored_counts(GameTestHelper helper) {
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 100));

        IItemHandler visibleHandler = dev.deepdaddyttv.deepnullreforged.registry.ModCapabilities.getItemHandler(deepNullStack);
        helper.assertTrue(visibleHandler != null, "DeepNull should expose a visible item handler");
        helper.assertValueEqual(visibleHandler.getStackInSlot(0).getCount(), 100, "Visible item handler should expose the full stored stack count");

        ItemStack roundTripped = visibleHandler.getStackInSlot(0).copy();
        ((net.neoforged.neoforge.items.IItemHandlerModifiable) visibleHandler).setStackInSlot(0, roundTripped);

        DeepNullInventory reloaded = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(reloaded.getStackInSlot(0).getCount(), 100, "Round-tripping a visible stored stack should not collapse it to one vanilla stack");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_fluid_storage_side_queries_share_live_state(GameTestHelper helper) {
        BlockPos relativeDockPos = new BlockPos(1, 1, 1);
        BlockPos absoluteDockPos = helper.absolutePos(relativeDockPos);
        helper.setBlock(relativeDockPos, ModBlocks.DEEP_NULL_DOCK.get());
        if (!(helper.getLevel().getBlockEntity(absoluteDockPos) instanceof DeepNullDockBlockEntity dock)) {
            helper.fail("Expected DeepNull Dock block entity at " + relativeDockPos);
            return;
        }

        dock.setStoredDeepNull(DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory inventory = dock.createInventory();
        if (inventory == null) {
            helper.fail("Docked DampNull inventory was not created");
            return;
        }
        inventory.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME * 2), false);
        dock.setAutoExportEnabled(true);

        var water = net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(Fluids.WATER);
        long bucket = net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET;
        var north = net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(helper.getLevel(), absoluteDockPos, net.minecraft.core.Direction.NORTH);
        var south = net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(helper.getLevel(), absoluteDockPos, net.minecraft.core.Direction.SOUTH);
        helper.assertTrue(north != null, "Dock should expose fluid storage for the stored DampNull");
        helper.assertTrue(south != null, "Dock should expose fluid storage on multiple sides");

        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            helper.assertValueEqual(north.extract(water, bucket, transaction), bucket, "Dock fluid storage should extract one bucket");
            transaction.abort();
        }
        helper.assertValueEqual(dock.createInventory().getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME * 2, "Aborted extraction must restore the docked fluid");

        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            helper.assertValueEqual(north.extract(water, bucket, transaction), bucket, "Dock fluid storage should extract one bucket");
            transaction.commit();
        }

        long southAmount = 0;
        for (var view : south) {
            southAmount += view.getAmount();
        }
        helper.assertValueEqual(southAmount, bucket, "Storage queried from another side should reflect the committed drain");
        helper.assertValueEqual(dock.createInventory().getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME, "Docked DampNull should persist the drained amount");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_item_storage_extracts_generator_buffer(GameTestHelper helper) {
        BlockPos relativeDockPos = new BlockPos(1, 1, 1);
        BlockPos absoluteDockPos = helper.absolutePos(relativeDockPos);
        helper.setBlock(relativeDockPos, ModBlocks.DEEP_NULL_DOCK.get());
        if (!(helper.getLevel().getBlockEntity(absoluteDockPos) instanceof DeepNullDockBlockEntity dock)) {
            helper.fail("Expected DeepNull Dock block entity at " + relativeDockPos);
            return;
        }

        dock.setStoredDeepNull(DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory inventory = dock.createInventory();
        if (inventory == null) {
            helper.fail("Docked DampNull inventory was not created");
            return;
        }
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.STONE_GENERATOR.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.STONE_GENERATOR));
        dock.restoreState(new DeepNullDockBlockEntity.DockState(dock.getStoredDeepNull().copy(), new ItemStack(Items.COBBLESTONE, 20), true));

        var storage = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(helper.getLevel(), absoluteDockPos, net.minecraft.core.Direction.NORTH);
        helper.assertTrue(storage != null, "Dock should expose item storage while the generator buffer is visible");
        var cobble = net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.COBBLESTONE);
        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            helper.assertValueEqual(storage.extract(cobble, 64, transaction), 20L, "Item storage should extract the full generator buffer");
            transaction.commit();
        }
        helper.assertTrue(dock.getGeneratorBuffer().isEmpty(), "Generator buffer should be empty after extraction");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_item_storage_reports_full_slot_capacity_and_large_counts(GameTestHelper helper) {
        BlockPos relativeDockPos = new BlockPos(1, 1, 1);
        BlockPos absoluteDockPos = helper.absolutePos(relativeDockPos);
        helper.setBlock(relativeDockPos, ModBlocks.DEEP_NULL_DOCK.get());
        if (!(helper.getLevel().getBlockEntity(absoluteDockPos) instanceof DeepNullDockBlockEntity dock)) {
            helper.fail("Expected DeepNull Dock block entity at " + relativeDockPos);
            return;
        }

        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory inventory = dock.createInventory();
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 100));

        var storage = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(helper.getLevel(), absoluteDockPos, net.minecraft.core.Direction.UP);
        helper.assertTrue(storage instanceof net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage<?>, "Dock item storage should be slotted");
        var slot = ((net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>) storage).getSlot(0);
        helper.assertValueEqual(slot.getAmount(), 100L, "Dock item storage should expose the full stored count");
        helper.assertValueEqual(slot.getCapacity(), (long) inventory.getSlotLimit(0), "Dock item storage should report the DeepNull slot limit");

        var cobble = net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.COBBLESTONE);
        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            helper.assertValueEqual(storage.insert(cobble, 20, transaction), 20L, "Dock item storage should accept matching items");
            transaction.abort();
        }
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 100, "Aborted insertion must leave the docked count unchanged");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void global_auto_pickup_toggle_blocks_item_absorption_for_that_player(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, deepNullStack);

        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 8));
        DeepNullPlayerState.setGlobalAutoPickupEnabled(player, false);

        ItemEntity dropped = new ItemEntity(helper.getLevel(), 1.5D, 1.5D, 1.5D, new ItemStack(Items.COBBLESTONE, 4));
        helper.getLevel().addFreshEntity(dropped);
        boolean handled = CommonEvents.handleItemPickup(player, dropped);

        helper.assertFalse(handled, "Global auto-pickup disable should leave pickup handling untouched");
        helper.assertFalse(dropped.isRemoved(), "Global auto-pickup disable should not consume the dropped entity");
        helper.assertValueEqual(dropped.getItem().getCount(), 4, "Dropped stack should remain unchanged while global auto-pickup is disabled");
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 8, "Stored stack should not change when global auto-pickup is disabled");

        DeepNullPlayerState.setGlobalAutoPickupEnabled(player, true);
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dampnull_fluid_storage_round_trip(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.IRON);
        helper.assertTrue(inventory.supportsFluidStorage(), "DampNull should support fluid storage");
        helper.assertValueEqual(inventory.getFluidSlotCount(), DeepNullTier.IRON.dampNullTankCount(), "DampNull tank count");

        int filled = inventory.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME * 2), false);
        helper.assertValueEqual(filled, FluidType.BUCKET_VOLUME * 2, "Filled water amount");
        helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME * 2, "Stored water amount");

        FluidStack drained = inventory.drainFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);
        helper.assertValueEqual(drained.getAmount(), FluidType.BUCKET_VOLUME, "Drained water amount");
        helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME, "Remaining water amount");

        helper.assertValueEqual(inventory.getChemicalInSlot(0), StoredChemical.EMPTY, "Filling fluid should not populate chemical storage");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dampnull_item_fluid_capability_fills_only_selected_tank(GameTestHelper helper) {
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, dampNull, helper.getLevel().registryAccess(), null);
        inventory.setSelectedSlot(2);

        DeepNullFluidHandler handler = new DeepNullFluidHandler(inventory, dampNull, true);
        int filled = handler.fill(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME * 3), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);

        helper.assertValueEqual(filled, FluidType.BUCKET_VOLUME * 3, "Held DampNull capability should accept the fluid");
        helper.assertTrue(inventory.getFluidInSlot(0).isEmpty(), "Held DampNull capability should not spread the fill into tank 0");
        helper.assertTrue(inventory.getFluidInSlot(1).isEmpty(), "Held DampNull capability should not spread the fill into tank 1");
        helper.assertValueEqual(inventory.getFluidInSlot(2).getAmount(), FluidType.BUCKET_VOLUME * 3, "Held DampNull capability should fill only the selected tank");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dampnull_gas_upgrade_rejects_normal_fluid_insertion(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.GAS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS));

        helper.assertFalse(inventory.acceptsNormalFluids(), "Gas-upgraded DampNulls should reject normal fluid insertion");
        helper.assertValueEqual(inventory.findFluidInsertSlot(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME)), -1, "Gas-upgraded DampNulls should not expose a fluid insert slot");
        helper.assertValueEqual(inventory.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false), 0, "Gas-upgraded DampNulls should not accept water fills");

        DeepNullFluidHandler handler = new DeepNullFluidHandler(inventory, inventory.backingStack(), true);
        helper.assertFalse(handler.isFluidValid(0, new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME)), "Held DampNull fluid capability should reject normal fluid insertion when Gas Upgrade is installed");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void docked_dampnull_accepts_fluid_container_right_click_transfer(GameTestHelper helper) {
        BlockPos relativeDockPos = new BlockPos(1, 1, 1);
        BlockPos absoluteDockPos = helper.absolutePos(relativeDockPos);
        helper.setBlock(relativeDockPos, ModBlocks.DEEP_NULL_DOCK.get());
        if (!(helper.getLevel().getBlockEntity(absoluteDockPos) instanceof DeepNullDockBlockEntity dock)) {
            helper.fail("Expected DeepNull Dock block entity at " + relativeDockPos);
            return;
        }

        dock.setStoredDeepNull(DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory inventory = dock.createInventory();
        if (inventory == null) {
            helper.fail("Docked DampNull inventory was not created");
            return;
        }
        inventory.setSelectedSlot(0);

        ItemStack emptiedBucket = DeepNullDockBlock.transferFluidContainerWithDockedDampNull(dock, new ItemStack(Items.WATER_BUCKET), false);
        helper.assertTrue(emptiedBucket != null && emptiedBucket.is(Items.BUCKET), "Docked DampNull should accept a water bucket and return an empty bucket");

        DeepNullInventory filledInventory = dock.createInventory();
        helper.assertValueEqual(filledInventory.getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME, "Docked DampNull should receive bucket fluid into the selected tank");

        ItemStack refilledBucket = DeepNullDockBlock.transferFluidContainerWithDockedDampNull(dock, new ItemStack(Items.BUCKET), false);
        helper.assertTrue(refilledBucket != null && refilledBucket.is(Items.WATER_BUCKET), "Docked DampNull should fill an empty bucket from the selected tank");

        DeepNullInventory drainedInventory = dock.createInventory();
        helper.assertTrue(drainedInventory.getFluidInSlot(0).isEmpty(), "Docked DampNull should drain the transferred fluid back out");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void stoneworks_respects_literal_item_target_count(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.STONEWORKS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.STONEWORKS));
        inventory.setStoneworksTargetStacks(4);

        ItemStack cobble = new ItemStack(Items.COBBLESTONE, 10);
        inventory.setStackInSlot(0, cobble);
        inventory.setStackInSlot(1, new ItemStack(Items.DIRT, 1));
        for (int slot = 2; slot < inventory.getSlots(); slot++) {
            inventory.setStackInSlot(slot, new ItemStack(Items.STICK, 1));
        }
        for (StoneworksMaterial material : StoneworksMaterial.values()) {
            inventory.setStoneworksMonitoring(material, true);
        }

        helper.assertTrue(inventory.runStoneworksCycle(false), "Stoneworks should produce dirt while below the configured target");
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(inventory, Items.DIRT), 4, "Stoneworks should stop exactly at the configured item target");
        helper.assertFalse(inventory.runStoneworksCycle(false), "Stoneworks should stop once the target item count is reached");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void stoneworks_target_allows_full_integer_range(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.EMERALD);
        inventory.setStoneworksTargetStacks(Integer.MAX_VALUE);

        helper.assertValueEqual(inventory.getStoneworksTargetStacks(), Integer.MAX_VALUE, "Stoneworks target should allow the full integer range");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void returned_crafting_items_prefer_matching_slots(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        inventory.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 10));

        ItemStack leftoverIron = new ItemStack(Items.IRON_INGOT, 5);
        ItemStack ironRemainder = inventory.insertReturnedCraftingStack(leftoverIron, false);
        helper.assertTrue(ironRemainder.isEmpty(), "Matching crafting leftovers should fit back into the DeepNull");
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 15, "Matching leftovers should merge into the existing stored slot");

        ItemStack leftoverGold = new ItemStack(Items.GOLD_INGOT, 3);
        ItemStack goldRemainder = inventory.insertReturnedCraftingStack(leftoverGold, false);
        helper.assertTrue(goldRemainder.isEmpty(), "New crafting leftovers should use an empty slot when available");
        helper.assertValueEqual(inventory.getStackInSlot(1).getCount(), 3, "New leftovers should land in the first empty slot");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void transfer_output_mode_and_direction_respect_matching_push_and_pull_rules(GameTestHelper helper) {
        DeepNullInventory pushInventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        pushInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 70));
        pushInventory.setStackInSlot(1, new ItemStack(Items.DIRT, 6));
        pushInventory.setCustomExtractionMinimum(0, 0);
        pushInventory.setCustomExtractionMinimum(1, 0);
        pushInventory.setTransferOutputMode(TransferOutputMode.MATCHING);

        ItemStackHandler target = new ItemStackHandler(3);
        target.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 60));
        target.setStackInSlot(1, ItemStack.EMPTY);
        target.setStackInSlot(2, new ItemStack(Items.STICK, 1));

        helper.assertTrue(pushInventory.transferItemsToTarget(target), "Matching output mode should move matching stored items");
        helper.assertValueEqual(target.getStackInSlot(0).getCount(), 64, "Matching target stack should be filled first");
        helper.assertValueEqual(target.getStackInSlot(1).getCount(), 64, "Matching output mode should use empty target slots once the target already contains a matching item");
        helper.assertValueEqual(pushInventory.getStackInSlot(1).getCount(), 6, "Non-matching stored items should remain in the DeepNull");

        DeepNullInventory reloaded = new DeepNullInventory(DeepNullTier.REDSTONE, pushInventory.backingStack(), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(reloaded.getTransferOutputMode(), TransferOutputMode.MATCHING, "Transfer output mode should persist");
        reloaded.setTransferDirectionMode(TransferDirectionMode.INSERT);
        DeepNullInventory directionReload = new DeepNullInventory(DeepNullTier.REDSTONE, pushInventory.backingStack(), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(directionReload.getTransferDirectionMode(), TransferDirectionMode.INSERT, "Transfer direction mode should persist");

        DeepNullInventory pullInventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        pullInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 1));

        ItemStackHandler pullSource = new ItemStackHandler(2);
        pullSource.setStackInSlot(0, new ItemStack(Items.DIRT, 3));
        pullSource.setStackInSlot(1, new ItemStack(Items.COBBLESTONE, 2));

        helper.assertTrue(pullInventory.transferItemsFromTargetMatching(pullSource), "Pull should still work for matching items");
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(pullInventory, Items.COBBLESTONE), 3, "Matching pulled items should be added");
        helper.assertValueEqual(pullSource.getStackInSlot(0).getCount(), 3, "Non-matching pull source contents should remain untouched");
        helper.assertTrue(pullSource.getStackInSlot(1).isEmpty(), "Matching pull source contents should be removed");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void stoneworks_dust_excludes_redstone_and_only_accepts_block_dust(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.IRON);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.STONEWORKS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.STONEWORKS));
        inventory.setStackInSlot(0, new ItemStack(Items.REDSTONE, 16));

        helper.assertTrue(inventory.getStoneworksDisplayStack(StoneworksMaterial.DUST).isEmpty(), "Redstone dust must not be treated as the Stoneworks dust output");
        helper.assertFalse(inventory.getVisibleStoneworksMaterials().contains(StoneworksMaterial.DUST), "Stoneworks dust output should stay hidden when only redstone dust is stored");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_and_workbench_require_pickaxe_and_break_faster_with_it(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        BlockPos dockPos = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockPos workbenchPos = helper.absolutePos(new BlockPos(3, 1, 1));

        helper.setBlock(new BlockPos(1, 1, 1), ModBlocks.DEEP_NULL_DOCK.get());
        DeepNullGameTestSupport.placeWorkbench(helper, new BlockPos(3, 1, 1));

        assertPickaxeBlockBehavior(helper, player, dockPos, ModBlocks.DEEP_NULL_DOCK.get().defaultBlockState(), new ItemStack(ModBlocks.DEEP_NULL_DOCK.get().asItem()));
        assertPickaxeBlockBehavior(helper, player, workbenchPos, helper.getLevel().getBlockState(workbenchPos), new ItemStack(ModBlocks.NULL_WORKBENCH.get().asItem()));
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_automation_extracts_default_keep_one_fully_but_respects_explicit_keep_amounts(GameTestHelper helper) {
        BlockPos relativeDockPos = new BlockPos(1, 1, 1);
        BlockPos absoluteDockPos = helper.absolutePos(relativeDockPos);
        helper.setBlock(relativeDockPos, ModBlocks.DEEP_NULL_DOCK.get());
        if (!(helper.getLevel().getBlockEntity(absoluteDockPos) instanceof DeepNullDockBlockEntity dock)) {
            helper.fail("Expected DeepNull Dock block entity at " + relativeDockPos);
            return;
        }

        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory defaultInventory = dock.createInventory();
        if (defaultInventory == null) {
            helper.fail("Docked DeepNull inventory was not created");
            return;
        }
        defaultInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 20));
        dock.setAutoExportEnabled(true);

        IItemHandler dockHandler = dock.getAutomationHandler(null);
        ItemStack fullyExtracted = dockHandler.extractItem(0, 64, false);
        helper.assertValueEqual(fullyExtracted.getCount(), 20, "Dock automation should fully extract a default Keep 1 slot");
        helper.assertTrue(dock.createInventory().getStackInSlot(0).isEmpty(), "Dock automation should leave the slot empty after full extraction from a default Keep 1 slot");

        DeepNullInventory limitedInventory = dock.createInventory();
        if (limitedInventory == null) {
            helper.fail("Docked DeepNull inventory was not recreated");
            return;
        }
        limitedInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 20));
        limitedInventory.setExtractionMode(0, ItemExtractionMode.KEEP_16);

        ItemStack partiallyExtracted = dockHandler.extractItem(0, 64, false);
        helper.assertValueEqual(partiallyExtracted.getCount(), 4, "Dock automation should still respect explicit Keep 16 extraction settings");
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 16, "Explicit Keep 16 extraction should leave the configured amount behind");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void upgrade_slot_mapping_matches_visible_placeholder_order(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().setItem(0, DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        player.getInventory().setItem(1, DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD));

        DeepNullMenu deepMenu = DeepNullMenu.forItem(1, player.getInventory(), 0, DeepNullTier.EMERALD, DeepNullMenu.ViewMode.UPGRADES);
        DeepNullMenu dampMenu = DeepNullMenu.forItem(2, player.getInventory(), 1, DeepNullTier.EMERALD, DeepNullMenu.ViewMode.UPGRADES);

        assertUpgradeSlotMapping(helper, deepMenu, "DeepNull");
        assertUpgradeSlotMapping(helper, dampMenu, "DampNull");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dampnull_sponge_toggle_persists(GameTestHelper helper) {
        DeepNullInventory dampInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.EMERALD);
        dampInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.SPONGE.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.SPONGE));

        helper.assertTrue(dampInventory.isSpongeEnabled(), "Sponge should default to enabled when the upgrade is installed");
        dampInventory.setSpongeEnabled(false);

        DeepNullInventory disabledReload = new DeepNullInventory(DeepNullTier.EMERALD, dampInventory.backingStack(), helper.getLevel().registryAccess(), null);
        helper.assertFalse(disabledReload.isSpongeEnabled(), "Disabled sponge state should persist");

        disabledReload.setSpongeEnabled(true);
        DeepNullInventory enabledReload = new DeepNullInventory(DeepNullTier.EMERALD, dampInventory.backingStack(), helper.getLevel().registryAccess(), null);
        helper.assertTrue(enabledReload.isSpongeEnabled(), "Re-enabled sponge state should persist");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void synchronizer_configuration_round_trip(GameTestHelper helper) {
        DeepNullInventory source = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.GOLD);
        source.setAutoPickupEnabled(false);
        source.setStyle(0x0A0B0C, 0x1A1B1C, StyleGlassVariant.PICKAXE);
        CompoundTag configuration = source.exportConfiguration();

        ItemStack synchronizer = new ItemStack(ModItems.SYNCHRONIZER.get());
        SynchronizerItem.storeConfiguration(synchronizer, configuration, source.tier(), source.isFluidOnly());
        helper.assertTrue(SynchronizerItem.hasConfiguration(synchronizer), "Synchronizer should store a copied configuration");
        helper.assertTrue(SynchronizerItem.matchesNullType(synchronizer, false), "Stored synchronizer should match DeepNull type");
        helper.assertFalse(SynchronizerItem.matchesNullType(synchronizer, true), "DeepNull synchronizer data should not match DampNull type");
        helper.assertTrue(SynchronizerItem.getConfiguration(synchronizer) != null, "Stored configuration should be readable");

        SynchronizerItem.clearConfiguration(synchronizer);
        helper.assertFalse(SynchronizerItem.hasConfiguration(synchronizer), "Synchronizer should clear stored configuration");
        helper.succeed();
    }

    private static void assertPickaxeBlockBehavior(GameTestHelper helper, ServerPlayer player, BlockPos pos, BlockState state, ItemStack expectedDrop) {
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        float handProgress = state.getDestroyProgress(player, helper.getLevel(), pos);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        float pickaxeProgress = state.getDestroyProgress(player, helper.getLevel(), pos);

        helper.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE), expectedDrop.getHoverName().getString() + " should be tagged as pickaxe-mineable");
        helper.assertTrue(state.requiresCorrectToolForDrops(), expectedDrop.getHoverName().getString() + " should advertise a pickaxe as the proper tool");
        helper.assertTrue(pickaxeProgress > handProgress * 2.0F, expectedDrop.getHoverName().getString() + " should break at least twice as fast with a pickaxe");

        BlockEntity blockEntity = helper.getLevel().getBlockEntity(pos);
        helper.assertTrue(
                Block.getDrops(state, helper.getLevel(), pos, blockEntity).stream().anyMatch(stack -> ItemStack.isSameItemSameComponents(stack, expectedDrop)),
                expectedDrop.getHoverName().getString() + " should drop itself when broken"
        );
    }

    private static void assertUpgradeSlotMapping(GameTestHelper helper, DeepNullMenu menu, String label) {
        for (int index = 0; index < menu.getUpgradeSlotCount(); index++) {
            helper.assertTrue(menu.slots.get(menu.getUpgradeSlotStartIndex() + index) instanceof DeepNullMenu.UpgradeSlot,
                    label + " upgrade slot " + index + " should be an upgrade slot");
            DeepNullMenu.UpgradeSlot slot = (DeepNullMenu.UpgradeSlot) menu.slots.get(menu.getUpgradeSlotStartIndex() + index);
            helper.assertValueEqual(slot.getUpgradeType(), menu.getUpgradeTypeAt(index),
                    label + " upgrade slot " + index + " should map to the same upgrade type as the visible placeholder order");
        }
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void linked_dampnull_preview_uses_mirrored_fluid_and_chemical_storage(GameTestHelper helper) {
        ItemStack fluidStack = linkedDampNullStack(helper, new FluidStack(Fluids.LAVA, 500), null);
        setPreviewStorage(
                fluidStack,
                "EnderMirrorFluids",
                new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME).saveOptional(helper.getLevel().registryAccess())
        );

        DeepNullInventory.SelectedRenderPreview fluidPreview = DeepNullInventory.peekSelectedForRender(
                fluidStack,
                true,
                helper.getLevel().registryAccess()
        );
        helper.assertValueEqual(fluidPreview.fluidStack().getFluid(), Fluids.WATER, "Linked DampNull preview should use mirrored fluid identity");
        helper.assertValueEqual(fluidPreview.fluidStack().getAmount(), FluidType.BUCKET_VOLUME, "Linked DampNull preview should use mirrored fluid amount");

        StoredChemical localChemical = new StoredChemical("minecraft:local_test", 250L, "", 0xFFFFFFFF, "", true);
        StoredChemical mirroredChemical = new StoredChemical("minecraft:mirror_test", 750L, "", 0xFFFFFFFF, "", true);
        ItemStack chemicalStack = linkedDampNullStack(helper, FluidStack.EMPTY, localChemical);
        setPreviewStorage(chemicalStack, "EnderMirrorChemicals", mirroredChemical.save());

        DeepNullInventory.SelectedRenderPreview chemicalPreview = DeepNullInventory.peekSelectedForRender(
                chemicalStack,
                true,
                helper.getLevel().registryAccess()
        );
        helper.assertValueEqual(chemicalPreview.chemicalStack().chemicalId(), mirroredChemical.chemicalId(), "Linked DampNull preview should use mirrored chemical identity");
        helper.assertValueEqual(chemicalPreview.chemicalStack().amount(), mirroredChemical.amount(), "Linked DampNull preview should use mirrored chemical amount");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void ender_only_deepnull_tick_refreshes_mirrored_storage(GameTestHelper helper) {
        BlockPos relativeDockPos = new BlockPos(1, 1, 1);
        BlockPos absoluteDockPos = helper.absolutePos(relativeDockPos);
        helper.setBlock(relativeDockPos, ModBlocks.DEEP_NULL_DOCK.get());
        if (!(helper.getLevel().getBlockEntity(absoluteDockPos) instanceof DeepNullDockBlockEntity dock)) {
            helper.fail("Expected DeepNull Dock block entity at " + relativeDockPos);
            return;
        }
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));

        ItemStack handheld = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory handheldInventory = new DeepNullInventory(DeepNullTier.REDSTONE, handheld, helper.getLevel().registryAccess(), null);
        handheldInventory.setSelectedSlot(0);
        handheldInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 1));
        ItemStack enderUpgrade = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        EnderUpgradeItem.setLink(enderUpgrade, helper.getLevel().dimension(), absoluteDockPos, false, DeepNullTier.REDSTONE);
        handheldInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENDER.slot(), enderUpgrade);

        DeepNullInventory dockInventory = dock.createInventory();
        if (dockInventory == null) {
            helper.fail("Docked DeepNull inventory was not created");
            return;
        }
        dockInventory.setStackInSlot(0, new ItemStack(Items.DIRT, 1));

        DeepNullInventory.SelectedRenderPreview stalePreview = DeepNullInventory.peekSelectedForRender(
                handheld,
                false,
                helper.getLevel().registryAccess()
        );
        helper.assertTrue(stalePreview.itemStack().is(Items.COBBLESTONE), "Handheld mirror should remain stale until its inventory tick");
        helper.assertTrue(DeepNullInventory.peekHasAnyUpgrade(handheld, DeepNullUpgradeType.ENDER), "Test DeepNull should contain only the Ender ticking upgrade");

        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        int slotId = (int) Math.floorMod(helper.getLevel().getGameTime(), 5L);
        ((DeepNullItem) handheld.getItem()).inventoryTick(handheld, helper.getLevel(), player, slotId, false);

        DeepNullInventory.SelectedRenderPreview refreshedPreview = DeepNullInventory.peekSelectedForRender(
                handheld,
                false,
                helper.getLevel().registryAccess()
        );
        helper.assertTrue(refreshedPreview.itemStack().is(Items.DIRT), "Ender-only inventory tick should refresh mirrored dock storage");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void malformed_fluid_and_chemical_preview_entries_render_as_empty(GameTestHelper helper) {
        ItemStack malformedFluidStack = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        new DeepNullInventory(DeepNullTier.REDSTONE, malformedFluidStack, helper.getLevel().registryAccess(), null).setSelectedSlot(0);
        CompoundTag malformedFluid = (CompoundTag) new FluidStack(Fluids.WATER, 1000).saveOptional(helper.getLevel().registryAccess());
        // Corrupt the fluid id under whichever key this platform's FluidStack writes.
        for (String key : malformedFluid.getAllKeys()) {
            if (malformedFluid.contains(key, Tag.TAG_STRING)) {
                malformedFluid.putString(key, ":");
            }
        }
        setPreviewStorage(malformedFluidStack, "Fluids", malformedFluid);

        DeepNullInventory.SelectedRenderPreview fluidPreview = DeepNullInventory.peekSelectedForRender(
                malformedFluidStack,
                true,
                helper.getLevel().registryAccess()
        );
        helper.assertTrue(fluidPreview.fluidStack().isEmpty(), "Malformed fluid preview data should be skipped");

        ItemStack malformedChemicalStack = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        new DeepNullInventory(DeepNullTier.REDSTONE, malformedChemicalStack, helper.getLevel().registryAccess(), null).setSelectedSlot(0);
        CompoundTag malformedChemical = new CompoundTag();
        malformedChemical.putString("Id", ":");
        malformedChemical.putLong("Amount", 1000L);
        setPreviewStorage(malformedChemicalStack, "Chemicals", malformedChemical);

        DeepNullInventory.SelectedRenderPreview chemicalPreview = DeepNullInventory.peekSelectedForRender(
                malformedChemicalStack,
                true,
                helper.getLevel().registryAccess()
        );
        helper.assertTrue(chemicalPreview.chemicalStack().isEmpty(), "Malformed chemical preview data should be skipped");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void empty_whitelist_rejects_items_while_empty_blacklist_allows_them(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.IRON);
        inventory.getUpgradeHandler().setStackInSlot(
                DeepNullUpgradeType.FILTER.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER)
        );

        helper.assertFalse(inventory.isItemValid(0, new ItemStack(Items.COBBLESTONE)), "An empty whitelist should reject incoming items");
        inventory.setFilterMode(DeepNullFilterMode.BLACKLIST);
        helper.assertTrue(inventory.isItemValid(0, new ItemStack(Items.COBBLESTONE)), "An empty blacklist should allow incoming items");
        helper.succeed();
    }

    private static ItemStack linkedDampNullStack(GameTestHelper helper, FluidStack localFluid, StoredChemical localChemical) {
        ItemStack stack = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, stack, helper.getLevel().registryAccess(), null);
        inventory.setSelectedSlot(0);
        if (!localFluid.isEmpty()) {
            inventory.fillFluid(0, localFluid, false);
        }
        if (localChemical != null && !localChemical.isEmpty()) {
            setPreviewStorage(stack, "Chemicals", localChemical.save());
        }

        ItemStack enderUpgrade = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        EnderUpgradeItem.setLink(enderUpgrade, helper.getLevel().dimension(), helper.absolutePos(new BlockPos(1, 1, 1)), true, DeepNullTier.REDSTONE);
        ItemStackHandler upgrades = new ItemStackHandler(DeepNullUpgradeType.values().length);
        upgrades.setStackInSlot(DeepNullUpgradeType.ENDER.slot(), enderUpgrade);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            CompoundTag root = tag.contains("DeepNull", Tag.TAG_COMPOUND) ? tag.getCompound("DeepNull").copy() : new CompoundTag();
            root.put("Upgrades", upgrades.serializeNBT(helper.getLevel().registryAccess()));
            tag.put("DeepNull", root);
        });
        return stack;
    }

    private static void setPreviewStorage(ItemStack stack, String key, Tag storedValue) {
        CompoundTag entry = new CompoundTag();
        entry.putInt("Slot", 0);
        entry.put("Stack", storedValue);
        ListTag entries = new ListTag();
        entries.add(entry);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            CompoundTag root = tag.contains("DeepNull", Tag.TAG_COMPOUND) ? tag.getCompound("DeepNull").copy() : new CompoundTag();
            root.put(key, entries);
            tag.put("DeepNull", root);
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void ender_linked_placement_decrements_the_docked_inventory(GameTestHelper helper) {
        BlockPos relativeDockPos = new BlockPos(1, 1, 1);
        BlockPos absoluteDockPos = helper.absolutePos(relativeDockPos);
        helper.setBlock(relativeDockPos, ModBlocks.DEEP_NULL_DOCK.get());
        if (!(helper.getLevel().getBlockEntity(absoluteDockPos) instanceof DeepNullDockBlockEntity dock)) {
            helper.fail("Expected DeepNull Dock block entity at " + relativeDockPos);
            return;
        }

        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory dockInventory = dock.createInventory();
        if (dockInventory == null) {
            helper.fail("Docked DeepNull inventory was not created");
            return;
        }
        dockInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 4));
        dockInventory.setSelectedSlot(0);

        ItemStack heldDeepNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory heldInventory = new DeepNullInventory(DeepNullTier.REDSTONE, heldDeepNull, helper.getLevel().registryAccess(), null);
        heldInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 2));
        heldInventory.setSelectedSlot(0);
        ItemStack enderUpgrade = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        EnderUpgradeItem.setLink(enderUpgrade, helper.getLevel().dimension(), absoluteDockPos, false, DeepNullTier.REDSTONE);
        heldInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENDER.slot(), enderUpgrade);
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 6, "Installing Ender Upgrade should merge the handheld items into the dock");

        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getAbilities().instabuild = false;
        player.setItemInHand(InteractionHand.MAIN_HAND, heldDeepNull);
        BlockPos clickedPos = new BlockPos(3, 1, 1);
        helper.setBlock(clickedPos, Blocks.STONE);
        BlockPos absoluteClickedPos = helper.absolutePos(clickedPos);
        BlockHitResult hit = new BlockHitResult(
                Vec3.atBottomCenterOf(absoluteClickedPos.above()),
                Direction.UP,
                absoluteClickedPos,
                false
        );

        ((DeepNullItem) heldDeepNull.getItem()).useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));

        helper.assertBlockPresent(Blocks.COBBLESTONE, clickedPos.above());
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 5, "Placing from a linked handheld DeepNull must decrement the docked inventory");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void linked_ender_install_merges_both_item_inventories(GameTestHelper helper) {
        BlockPos relativeDockPos = new BlockPos(1, 1, 1);
        BlockPos absoluteDockPos = helper.absolutePos(relativeDockPos);
        helper.setBlock(relativeDockPos, ModBlocks.DEEP_NULL_DOCK.get());
        if (!(helper.getLevel().getBlockEntity(absoluteDockPos) instanceof DeepNullDockBlockEntity dock)) {
            helper.fail("Expected DeepNull Dock block entity at " + relativeDockPos);
            return;
        }

        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory dockInventory = dock.createInventory();
        if (dockInventory == null) {
            helper.fail("Docked DeepNull inventory was not created");
            return;
        }
        dockInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 7));

        ItemStack heldDeepNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory heldInventory = new DeepNullInventory(DeepNullTier.REDSTONE, heldDeepNull, helper.getLevel().registryAccess(), null);
        heldInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 5));
        heldInventory.setStackInSlot(1, new ItemStack(Items.DIRT, 3));
        ItemStack enderUpgrade = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        EnderUpgradeItem.setLink(enderUpgrade, helper.getLevel().dimension(), absoluteDockPos, false, DeepNullTier.REDSTONE);
        heldInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENDER.slot(), enderUpgrade);

        DeepNullInventory mergedDock = dock.createInventory();
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(mergedDock, Items.COBBLESTONE), 12, "Ender install should combine matching item counts");
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(mergedDock, Items.DIRT), 3, "Ender install should preserve distinct handheld items");
        DeepNullInventory mirroredHeld = new DeepNullInventory(DeepNullTier.REDSTONE, heldDeepNull, helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(mirroredHeld, Items.COBBLESTONE), 12, "Handheld mirror should immediately reflect the merged dock");
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(mirroredHeld, Items.DIRT), 3, "Handheld mirror should include all merged item types");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_empty_hand_crouch_click_toggles_empty_dock(GameTestHelper helper) {
        assertDockEmptyHandToggle(helper, false);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_empty_hand_crouch_click_preserves_docked_null(GameTestHelper helper) {
        assertDockEmptyHandToggle(helper, true);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_automation_extraction_requires_auto_export(GameTestHelper helper) {
        BlockPos relativeDockPos = new BlockPos(1, 1, 1);
        BlockPos absoluteDockPos = helper.absolutePos(relativeDockPos);
        helper.setBlock(relativeDockPos, ModBlocks.DEEP_NULL_DOCK.get());
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(absoluteDockPos);
        dock.setStoredDeepNull(DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE));
        dock.createInventory().fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);

        var water = net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(Fluids.WATER);
        var storage = net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(helper.getLevel(), absoluteDockPos, Direction.NORTH);
        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            helper.assertValueEqual(storage.extract(water, net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, transaction), 0L,
                    "Automation must not drain a dock while Auto-Export is off");
            helper.assertTrue(storage.insert(water, net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, transaction) > 0,
                    "Automation may still fill a dock while Auto-Export is off");
        }
        helper.succeed();
    }

    private static void assertDockEmptyHandToggle(GameTestHelper helper, boolean filled) {
        BlockPos relativePos = new BlockPos(1, 1, 1);
        helper.setBlock(relativePos, ModBlocks.DEEP_NULL_DOCK.get());
        BlockPos pos = helper.absolutePos(relativePos);
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(pos);
        ItemStack stored = filled ? DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE) : ItemStack.EMPTY;
        if (filled) {
            dock.setStoredDeepNull(stored.copy());
        }
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        try {
            helper.assertFalse(dock.isAutoExportEnabled(), "Auto-Export must start off");
            helper.assertTrue(player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY,
                    InteractionHand.MAIN_HAND, hit).consumesAction(), "Empty-hand toggle must consume the actual block interaction");
            helper.assertTrue(dock.isAutoExportEnabled(), "First crouch click must enable Auto-Export");
            player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            helper.assertFalse(dock.isAutoExportEnabled(), "Second crouch click must disable Auto-Export");
            helper.assertValueEqual(dock.hasStoredDeepNull(), filled, "Toggle must not eject the docked Null");
            helper.assertTrue(player.getInventory().isEmpty(), "Toggle must not move the docked Null to the player");
        } finally {
            player.setShiftKeyDown(false);
        }
        helper.succeed();
    }
}
