package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.capability.DeepNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.compat.items.IItemHandler;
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
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidType;
import dev.deepdaddyttv.deepnullreforged.compat.items.ItemStackHandler;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class DeepNullRegressionGameTests implements ChunkLoadedGameTests {
    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void fabric_fluid_bridge_preserves_unrepresentable_amounts(GameTestHelper helper) {
        var storage = new net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant>() {
            @Override protected net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant getBlankVariant() { return net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.blank(); }
            @Override protected long getCapacity(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant variant) { return 81000; }
        };
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlock(pos, net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState(), 3);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks((level, blockPos, state, blockEntity, side) -> storage, net.minecraft.world.level.block.Blocks.BARREL);
        storage.variant = net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(Fluids.WATER);
        storage.amount = 82;
        var handler = dev.deepdaddyttv.deepnullreforged.registry.ModCapabilities.getBlockFluidHandler(helper.getLevel(), pos, net.minecraft.core.Direction.UP);
        helper.assertTrue(handler.drain(2, dev.deepdaddyttv.deepnullreforged.compat.fluids.capability.IFluidHandler.FluidAction.EXECUTE).isEmpty(), "Fractional extraction is rejected");
        helper.assertValueEqual(storage.amount, 82L, "Rejected extraction rolls back source");
        storage.amount = 81;
        helper.assertValueEqual(handler.drain(1, dev.deepdaddyttv.deepnullreforged.compat.fluids.capability.IFluidHandler.FluidAction.EXECUTE).getAmount(), 1, "Whole millibucket transfers");
        helper.assertValueEqual(storage.amount, 0L, "Only transferred fluid is removed");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void fabric_energy_lookup_commits_and_rolls_back(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.DIAMOND);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENERGY.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENERGY));
        player.setItemInHand(InteractionHand.MAIN_HAND, inventory.backingStack());
        var context = net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.ofPlayerHand(player, InteractionHand.MAIN_HAND);
        var storage = context.find(team.reborn.energy.api.EnergyStorage.ITEM);
        helper.assertTrue(storage != null, "Fabric chargers can find item energy");
        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            helper.assertValueEqual(storage.insert(100, transaction), 100L, "Item accepts energy");
        }
        helper.assertValueEqual(storage.getAmount(), 0L, "Aborted item insertion rolls back");
        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            storage.insert(100, transaction);
            transaction.commit();
        }
        helper.assertValueEqual(storage.getAmount(), 100L, "Committed item energy persists");
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get().defaultBlockState(), 3);
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(pos);
        dock.setStoredDeepNull(player.getMainHandItem());
        var dockStorage = team.reborn.energy.api.EnergyStorage.SIDED.find(helper.getLevel(), pos, net.minecraft.core.Direction.UP);
        helper.assertTrue(dockStorage != null, "Fabric cables can find dock energy");
        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            dockStorage.insert(100, transaction);
        }
        helper.assertValueEqual(dockStorage.getAmount(), 100L, "Aborted dock insertion rolls back");
        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            dockStorage.insert(100, transaction);
            transaction.commit();
        }
        helper.assertValueEqual(dockStorage.getAmount(), 200L, "Committed dock energy persists");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void throw_from_bulk_storage_is_bounded(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().setItem(0, DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        DeepNullMenu menu = DeepNullMenu.forItem(0, player.getInventory(), 0, DeepNullTier.EMERALD);
        menu.getDankInventory().setStackInSlot(0, new ItemStack(Items.CLAY, 500_000));
        menu.clicked(0, 1, net.minecraft.world.inventory.ContainerInput.THROW, player);
        helper.assertValueEqual(menu.getDankInventory().getStackInSlot(0).getCount(), 499_936, "Ctrl+Q removes only 64 items");
        menu.clicked(0, 0, net.minecraft.world.inventory.ContainerInput.THROW, player);
        helper.assertValueEqual(menu.getDankInventory().getStackInSlot(0).getCount(), 499_935, "Q removes one item");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void bucket_pickups_use_source_fluid_identity(GameTestHelper helper) {
        helper.assertTrue(new FluidStack(Fluids.FLOWING_WATER, 1000).getFluid() == Fluids.WATER, "Legacy flowing water is normalized on load");
        helper.assertTrue(new FluidStack(Fluids.FLOWING_LAVA, 1000).getFluid() == Fluids.LAVA, "Legacy flowing lava is normalized on load");
        for (var bucket : java.util.List.of(Items.WATER_BUCKET, Items.LAVA_BUCKET)) {
            FluidStack fluid = dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidUtil.getFluidContained(new ItemStack(bucket)).orElseThrow();
            helper.assertTrue(fluid.getFluid() == (bucket == Items.WATER_BUCKET ? Fluids.WATER : Fluids.LAVA), "Bucket fluid must be the source variant");
            DeepNullInventory inventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
            for (int i = 0; i < 3; i++) {
                inventory.fillFluid(inventory.findFluidInsertSlot(fluid), fluid, false);
            }
            helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), 3000, "Repeated buckets fill the same tank");
        }
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void hopper_rollbacks_keep_the_docked_null_an_open_screen_uses(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get().defaultBlockState(), 3);
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(pos);
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.EMERALD);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        dock.setStoredDeepNull(inventory.backingStack());
        ItemStack bound = dock.getStoredDeepNull();
        var storage = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(helper.getLevel(), pos, Direction.UP);
        helper.assertTrue(storage != null, "The dock exposes item storage");
        var cobblestone = net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.COBBLESTONE);

        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            storage.insert(cobblestone, 10, transaction);
            storage.extract(cobblestone, 5, transaction);
        }
        helper.assertTrue(dock.getStoredDeepNull() == bound, "A rolled-back hopper transfer keeps the same docked Null stack");
        helper.assertValueEqual(new DeepNullInventory(DeepNullTier.EMERALD, bound, helper.getLevel().registryAccess(), null)
                .getStackInSlot(0).getCount(), 64, "The rollback restores the contents");

        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            storage.insert(cobblestone, 10, transaction);
            transaction.commit();
        }
        helper.assertTrue(dock.getStoredDeepNull() == bound, "A committed transfer keeps the same docked Null stack");
        helper.assertValueEqual(new DeepNullInventory(DeepNullTier.EMERALD, bound, helper.getLevel().registryAccess(), null)
                .getStackInSlot(0).getCount(), 74, "The committed insert is stored");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void rolled_back_dock_extraction_loses_no_items(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get().defaultBlockState(), 3);
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(pos);
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.EMERALD);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 19));
        dock.setStoredDeepNull(inventory.backingStack());
        var storage = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(helper.getLevel(), pos, Direction.DOWN);
        var cobblestone = net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.COBBLESTONE);

        // Hoppers try a move and roll it back when the target is full; then a later move commits.
        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            helper.assertValueEqual((int) storage.extract(cobblestone, 5, transaction), 5, "The trial extract takes 5");
        }
        long taken;
        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            taken = storage.extract(cobblestone, 1, transaction);
            transaction.commit();
        }
        helper.assertValueEqual((int) taken, 1, "The committed extract takes 1");
        int left = new DeepNullInventory(DeepNullTier.EMERALD, dock.getStoredDeepNull(), helper.getLevel().registryAccess(), null)
                .getStackInSlot(0).getCount();
        helper.assertValueEqual(left, 18, "Only the committed item leaves the docked Null");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 600)
    public void hopper_drains_a_docked_null_into_a_chest_without_loss(GameTestHelper helper) {
        BlockPos dockPos = new BlockPos(1, 3, 1);
        BlockPos hopperPos = dockPos.below();
        BlockPos chestPos = hopperPos.below();
        helper.setBlock(chestPos, Blocks.CHEST);
        helper.setBlock(hopperPos, Blocks.HOPPER.defaultBlockState().setValue(net.minecraft.world.level.block.HopperBlock.FACING, Direction.DOWN));
        helper.setBlock(dockPos, ModBlocks.DEEP_NULL_DOCK.get());
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(dockPos));
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.EMERALD);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 19));
        dock.setStoredDeepNull(inventory.backingStack());
        helper.succeedWhen(() -> {
            var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(chestPos));
            var hopper = (net.minecraft.world.level.block.entity.HopperBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(hopperPos));
            int inChest = chest.countItem(Items.COBBLESTONE);
            int inHopper = hopper.countItem(Items.COBBLESTONE);
            int inDock = new DeepNullInventory(DeepNullTier.EMERALD, dock.getStoredDeepNull(), helper.getLevel().registryAccess(), null)
                    .getStackInSlot(0).getCount();
            helper.assertValueEqual(inChest + inHopper + inDock, 19, "No cobblestone is lost (chest " + inChest + ", hopper " + inHopper + ", dock " + inDock + ")");
            helper.assertValueEqual(inChest, 18, "The hopper moves everything but the kept 1 into the chest");
        });
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void destroyed_dock_preserves_attached_null(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get().defaultBlockState(), 3);
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(pos);
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.EMERALD);
        inventory.setStackInSlot(0, new ItemStack(Items.CLAY, 500_000));
        dock.setStoredDeepNull(inventory.backingStack());
        helper.getLevel().destroyBlock(pos, true);
        var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(1),
                entity -> entity.getItem().is(ModItems.EMERALD_DEEP_NULL.get()));
        helper.assertValueEqual(drops.size(), 1, "Breaking a dock drops exactly one stored Null");
        DeepNullInventory recovered = new DeepNullInventory(DeepNullTier.EMERALD, drops.getFirst().getItem(), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(recovered.getStackInSlot(0).getCount(), 500_000, "Dock drop retains contents");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void tier_support_matrix_and_defaults_stay_stable(GameTestHelper helper) {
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

        helper.assertTrue(Boolean.TRUE.equals(DeepNullConfig.SERVER_SPEC.getSpec().<net.minecraftforge.common.ForgeConfigSpec.ValueSpec>get("features.voidFullItemsOnPickup").getDefault()), "voidFullItemsOnPickup should default to true");
        helper.assertTrue(Boolean.TRUE.equals(DeepNullConfig.SERVER_SPEC.getSpec().<net.minecraftforge.common.ForgeConfigSpec.ValueSpec>get("features.voidFullFluidsOnSponge").getDefault()), "voidFullFluidsOnSponge should default to true");
        helper.assertValueEqual(DeepNullTier.EMERALD.spongeRangeWidth(), 16, "Emerald sponge width");
        helper.assertValueEqual(DeepNullTier.EMERALD.spongeRangeHeight(), 12, "Emerald sponge height");
        helper.assertValueEqual(DeepNullTier.EMERALD.fluidCapacity(), 512_000, "Emerald DampNull tank capacity");
        helper.assertValueEqual(DeepNullTier.GOLD.dampNullTankCount(), 18, "Gold DampNull tank count");
        helper.assertValueEqual(DeepNullConfig.defaultStoneworksAmount(), 1, "Default Stoneworks amount");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void extraction_zero_apply_all_and_empty_reset_stay_stable(GameTestHelper helper) {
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
        helper.assertValueEqual(inventory.getExtractionMode(0), ItemExtractionMode.KEEP_16, "A cleared slot keeps its extraction mode");
        helper.assertValueEqual(inventory.getExtractionMinimum(0), 16, "A cleared slot keeps its custom amount");
        DeepNullInventory reopened = new DeepNullInventory(DeepNullTier.REDSTONE, inventory.backingStack(), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(reopened.getExtractionMinimum(0), 16, "The kept setting survives a save and reload");
        reopened.insertItem(0, new ItemStack(Items.COBBLESTONE, 20), false);
        helper.assertValueEqual(reopened.getExtractionMinimum(0), 16, "Refilling the slot uses the remembered setting");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void style_defaults_variants_and_reset_round_trip(GameTestHelper helper) {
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

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void pickup_overflow_void_logic_only_matches_existing_full_slots(GameTestHelper helper) {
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

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void pickup_event_voids_only_matching_full_slots(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, deepNullStack);

        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        ItemStack fullCobble = new ItemStack(Items.COBBLESTONE);
        fullCobble.setCount(inventory.getSlotLimit(0));
        inventory.setStackInSlot(0, fullCobble);

        ItemEntity matchingOverflow = atTestPos(helper, 1.5D, 1.5D, 1.5D, new ItemStack(Items.COBBLESTONE, 5));
        helper.getLevel().addFreshEntity(matchingOverflow);
        boolean matchingHandled = CommonEvents.handleItemPickup(player, matchingOverflow);

        helper.assertTrue(matchingHandled, "Matching overflow pickup should be handled after DeepNull auto-pickup logic runs");
        helper.assertTrue(matchingOverflow.isRemoved(), "Matching overflow item should be discarded after being voided");
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), inventory.getSlotLimit(0), "Voiding overflow must not change the stored full stack");

        ItemEntity unrelatedPickup = atTestPos(helper, 2.5D, 1.5D, 1.5D, new ItemStack(Items.DIRT, 3));
        helper.getLevel().addFreshEntity(unrelatedPickup);
        boolean unrelatedHandled = CommonEvents.handleItemPickup(player, unrelatedPickup);

        helper.assertFalse(unrelatedHandled, "Unrelated pickups should remain untouched by overflow void logic");
        helper.assertFalse(unrelatedPickup.isRemoved(), "Unrelated pickups should not be discarded");
        helper.assertValueEqual(unrelatedPickup.getItem().getCount(), 3, "Unrelated pickup stack should remain unchanged");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void menu_open_before_held_item_sync_uses_announced_layout(GameTestHelper helper) {
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        for (boolean openingFluid : new boolean[]{false, true}) {
            var deep = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
            var damp = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
            var expected = openingFluid ? damp : deep;
            var tier = openingFluid ? DeepNullTier.REDSTONE : DeepNullTier.EMERALD;
            player.getInventory().setItem(0, openingFluid ? deep : damp);
            var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), helper.getLevel().registryAccess());
            try {
                DeepNullMenu.OpenData.STREAM_CODEC.encode(buf, DeepNullMenu.OpenData.forItem(
                        tier,
                        openingFluid ? DeepNullMenu.ViewMode.FLUID : DeepNullMenu.ViewMode.MAIN,
                        0, 0, 0, false, BlockPos.ZERO, expected, -1));
                var menu = new DeepNullMenu(15, player.getInventory(), DeepNullMenu.OpenData.STREAM_CODEC.decode(buf));
                helper.assertTrue(menu.getDankInventory().isFluidOnly() == openingFluid, "Use server family before mirror arrives");
                helper.assertValueEqual(menu.getStorageSlotCount(), openingFluid ? tier.dampNullTankCount() : tier.slotCount(), "Server layout");
                for (var slot : menu.slots) slot.hasItem();
            } finally {
                buf.release();
            }
        }
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void one_charging_tick_conserves_energy_between_two_finite_nulls(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        var source = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        var destination = source.copy();
        int sourceSlot = Math.floorMod(level.getGameTime(), 5);
        player.getInventory().setItem(sourceSlot, source);
        player.getInventory().setItem(9, destination);
        for (var stack : java.util.List.of(source, destination)) {
            var inventory = new DeepNullInventory(DeepNullTier.EMERALD, stack, level.registryAccess(), null);
            inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENERGY.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENERGY));
        }
        var inventory = new DeepNullInventory(DeepNullTier.EMERALD, source, level.registryAccess(), null);
        inventory.receiveEnergy(1000, false);
        inventory.setChargingEnabled(true);
        source.getItem().inventoryTick(source, level, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        helper.assertValueEqual(new DeepNullInventory(DeepNullTier.EMERALD, player.getInventory().getItem(sourceSlot), level.registryAccess(), null).getEnergyStored(), 0, "Source debited once");
        helper.assertValueEqual(new DeepNullInventory(DeepNullTier.EMERALD, player.getInventory().getItem(9), level.registryAccess(), null).getEnergyStored(), 1000, "Destination credited once");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void pickup_overflow_with_a_filter_and_void_off_goes_to_the_inventory(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        player.getInventory().setItem(0, deepNullStack);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.EMERALD, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.FILTER.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER));
        inventory = new DeepNullInventory(DeepNullTier.EMERALD, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.setFilterOthersAllowed(true);
        int limit = inventory.getSlotLimit(0);
        inventory.setStackInSlot(0, new ItemStack(Items.EMERALD_BLOCK, limit - 2));

        boolean voidBefore = DeepNullConfig.voidFullItemsOnPickup();
        DeepNullConfig.setVoidFullItemsOnPickupForTests(false);
        int carried;
        try {
            ItemEntity first = atTestPos(helper, 1.5D, 1.5D, 1.5D, new ItemStack(Items.EMERALD_BLOCK, 5));
            first.setNoPickUpDelay();
            helper.getLevel().addFreshEntity(first);
            first.playerTouch(player);
            ItemEntity second = atTestPos(helper, 1.5D, 1.5D, 1.5D, new ItemStack(Items.EMERALD_BLOCK, 3));
            second.setNoPickUpDelay();
            helper.getLevel().addFreshEntity(second);
            second.playerTouch(player);
        } finally {
            DeepNullConfig.setVoidFullItemsOnPickupForTests(voidBefore);
        }
        var after = new DeepNullInventory(DeepNullTier.EMERALD, deepNullStack, helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(after.getStackInSlot(0).getCount(), limit, "The slot fills to its limit");
        carried = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(Items.EMERALD_BLOCK)) carried += stack.getCount();
        }
        int elsewhere = 0;
        for (int slot = 1; slot < after.getSlots(); slot++) {
            if (after.getStackInSlot(slot).is(Items.EMERALD_BLOCK)) elsewhere += after.getStackInSlot(slot).getCount();
        }
        helper.assertValueEqual(elsewhere, 0, "The overflow never starts a second Null slot");
        helper.assertValueEqual(carried, 6, "The 3 + 3 that didn't fit go to the inventory, nothing is voided");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void pickup_overflow_with_a_filter_and_void_on_is_voided(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        player.getInventory().setItem(0, deepNullStack);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.EMERALD, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.FILTER.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER));
        inventory = new DeepNullInventory(DeepNullTier.EMERALD, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.setFilterOthersAllowed(true);
        int limit = inventory.getSlotLimit(0);
        inventory.setStackInSlot(0, new ItemStack(Items.EMERALD_BLOCK, limit - 2));

        boolean voidBefore = DeepNullConfig.voidFullItemsOnPickup();
        DeepNullConfig.setVoidFullItemsOnPickupForTests(true);
        ItemEntity pickup = atTestPos(helper, 1.5D, 1.5D, 1.5D, new ItemStack(Items.EMERALD_BLOCK, 5));
        try {
            pickup.setNoPickUpDelay();
            helper.getLevel().addFreshEntity(pickup);
            pickup.playerTouch(player);
        } finally {
            DeepNullConfig.setVoidFullItemsOnPickupForTests(voidBefore);
        }
        var after = new DeepNullInventory(DeepNullTier.EMERALD, deepNullStack, helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(after.getStackInSlot(0).getCount(), limit, "The slot fills to its limit");
        for (int slot = 1; slot < after.getSlots(); slot++) {
            helper.assertTrue(after.getStackInSlot(slot).isEmpty(), "The overflow never starts a second Null slot (slot " + slot + ")");
        }
        int carried = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(Items.EMERALD_BLOCK)) carried += player.getInventory().getItem(slot).getCount();
        }
        helper.assertValueEqual(carried, 0, "The 3 that didn't fit are voided, not carried");
        helper.assertTrue(pickup.isRemoved(), "Nothing is left on the ground");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void visible_item_capability_round_trip_preserves_large_stored_counts(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 100));
        player.setItemInHand(InteractionHand.MAIN_HAND, deepNullStack);

        var storage = (net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>)
                net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.ofPlayerHand(player, InteractionHand.MAIN_HAND)
                        .find(net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.ITEM);
        helper.assertTrue(storage != null, "Held DeepNulls expose Fabric item storage");
        var slot = storage.getSlot(0);
        helper.assertValueEqual(slot.getAmount(), 100L, "Item storage exposes the full stored stack count");
        var key = slot.getResource();
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            helper.assertValueEqual(slot.extract(key, 64, tx), 64L, "Extract normal stack");
            helper.assertValueEqual(slot.insert(key, 64, tx), 64L, "Return normal stack");
            tx.commit();
        }
        DeepNullInventory reloaded = new DeepNullInventory(DeepNullTier.IRON, player.getMainHandItem(), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(reloaded.getStackInSlot(0).getCount(), 100, "Round-tripping a stored stack should not collapse it to one vanilla stack");
        helper.assertValueEqual((int) slot.getCapacity(), inventory.getSlotLimit(0), "Item storage reports the full DeepNull slot capacity");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void construction_stick_accounts_for_survival_placements(GameTestHelper helper) {
        if (!dev.deepdaddyttv.deepnullreforged.compat.fml.ModList.get().isLoaded("constructionstick")) {
            helper.succeed();
            return;
        }
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        BlockPos face = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(face.getX() + 0.5, face.getY() - 1, face.getZ() + 3.5);
        player.setYRot(180);
        player.setXRot(0);
        Item stick = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("constructionstick:diamond_stick"));
        ItemStack tool = new ItemStack(stick);
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        var hit = new BlockHitResult(Vec3.atCenterOf(face).add(0, 0, 0.5), net.minecraft.core.Direction.SOUTH, face, false);
        var nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        var inv = new DeepNullInventory(DeepNullTier.EMERALD, nullStack, helper.getLevel().registryAccess(), null);
        inv.setStackInSlot(0, new ItemStack(Items.QUARTZ_BLOCK, 317));
        for (boolean withNull : new boolean[]{false, true}) {
            player.getInventory().setItem(10, withNull ? ItemStack.EMPTY : new ItemStack(Items.QUARTZ_BLOCK, 16));
            player.setItemInHand(InteractionHand.OFF_HAND, withNull ? nullStack : ItemStack.EMPTY);
            for (int dx = -1; dx <= 1; dx++) {
                helper.getLevel().setBlockAndUpdate(face.offset(dx, 0, 0), net.minecraft.world.level.block.Blocks.QUARTZ_BLOCK.defaultBlockState());
                helper.getLevel().setBlockAndUpdate(face.offset(dx, 0, 1), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
            tool.getItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            for (int dx = -1; dx <= 1; dx++) helper.assertTrue(helper.getLevel().getBlockState(face.offset(dx, 0, 1)).is(net.minecraft.world.level.block.Blocks.QUARTZ_BLOCK), "Stick should place three blocks");
            if (withNull) {
                var actual = new DeepNullInventory(DeepNullTier.EMERALD, player.getOffhandItem(), helper.getLevel().registryAccess(), null);
                helper.assertValueEqual(actual.getStackInSlot(0).getCount(), 314, "Three stored quartz consumed");
            } else {
                helper.assertValueEqual(player.getInventory().countItem(Items.QUARTZ_BLOCK), 13, "Control: three loose quartz consumed");
            }
        }
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void held_item_access_commits_and_aborts_offhand_extractions(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack stack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.EMERALD, stack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.QUARTZ_BLOCK, 317));
        player.setItemInHand(InteractionHand.OFF_HAND, stack);
        var storage = (net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>)
                net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.ofPlayerHand(player, InteractionHand.OFF_HAND)
                        .find(net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.ITEM);
        var slot = storage.getSlot(0);
        var quartz = net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.QUARTZ_BLOCK);
        try (var root = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            helper.assertValueEqual(slot.extract(quartz, 3, root), 3L, "Extraction offered");
            try (var inner = root.openNested()) {
                helper.assertValueEqual(slot.extract(quartz, 2, inner), 2L, "Nested extraction");
            }
            helper.assertValueEqual(slot.getAmount(), 314L, "Nested rollback preserves outer edit");
        }
        helper.assertValueEqual(slot.getAmount(), 317L, "Aborted extraction restores stock");
        try (var root = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            helper.assertValueEqual(slot.extract(quartz, 3, root), 3L, "Construction Sticks extraction");
            root.commit();
        }
        DeepNullInventory actual = new DeepNullInventory(DeepNullTier.EMERALD, player.getOffhandItem(), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(actual.getStackInSlot(0).getCount(), 314, "Three placements must debit the actual offhand Null");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dampnull_menu_stacked_bucket_click_conserves_contents(GameTestHelper helper) {
        verifyMenuBucketAccounting(helper, Items.WATER_BUCKET);
        if (dev.deepdaddyttv.deepnullreforged.compat.fml.ModList.get().isLoaded("allthemodium")) {
            Item soulBucket = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("allthemodium:soul_lava_bucket"));
            helper.assertTrue(soulBucket != Items.AIR, "Allthemodium must register its Soul Lava bucket");
            verifyMenuBucketAccounting(helper, soulBucket);
        }
        helper.succeed();
    }

    private static void verifyMenuBucketAccounting(GameTestHelper helper, Item bucket) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().setItem(0, DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD));
        var menu = DeepNullMenu.forItem(41, player.getInventory(), 0, DeepNullTier.EMERALD, DeepNullMenu.ViewMode.FLUID);
        ItemStack filled = new ItemStack(bucket, 8);
        if (bucket == Items.WATER_BUCKET) filled.set(DataComponents.MAX_STACK_SIZE, 64);
        menu.setCarried(filled);
        menu.clicked(0, 1, ContainerInput.PICKUP, player);
        helper.assertValueEqual(menu.getCarried().getCount(), 7, "Leave seven filled buckets on cursor");
        helper.assertTrue(menu.getCarried().is(bucket), "Cursor retains the filled bucket type");
        helper.assertValueEqual(player.getInventory().countItem(Items.BUCKET), 1, "Return one empty bucket");
        helper.assertValueEqual(menu.getDankInventory().getFluidInSlot(0).getAmount(), 1000, "Deposit one bucket");
        var deposited = menu.getDankInventory().getFluidInSlot(0);
        menu.getDankInventory().fillFluid(0, deposited.copyWithAmount(menu.getDankInventory().getFluidCapacity() - 1001), false);
        int before = menu.getDankInventory().getFluidInSlot(0).getAmount();
        menu.clicked(0, 1, ContainerInput.PICKUP, player);
        helper.assertValueEqual(menu.getDankInventory().getFluidInSlot(0).getAmount(), before, "A bucket cannot be partially emptied");
        helper.assertValueEqual(menu.getCarried().getCount(), 7, "Rejected transfer retains filled buckets");
        menu.getDankInventory().drainFluid(deposited.copyWithAmount(before), false);
        player.getInventory().setItem(9, menu.getCarried());
        menu.setCarried(ItemStack.EMPTY);
        menu.quickMoveStack(player, menu.getPlayerInventorySlotStartIndex());
        helper.assertValueEqual(player.getInventory().getItem(9).getCount(), 6, "Shift-click consumes one filled bucket");
        helper.assertValueEqual(player.getInventory().countItem(Items.BUCKET), 2, "Shift-click returns one empty bucket");
        helper.assertValueEqual(menu.getDankInventory().getFluidInSlot(0).getAmount(), 1000, "Shift-click deposits one bucket");
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void linked_item_access_rolls_back_and_commits_authoritative_stock(GameTestHelper helper) {
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.QUARTZ_BLOCK, 317));
        var held = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        var inv = new DeepNullInventory(DeepNullTier.EMERALD, held, helper.getLevel().registryAccess(), null);
        var upgrade = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        EnderUpgradeItem.setLink(upgrade, helper.getLevel().dimension(), helper.absolutePos(pos), false, DeepNullTier.EMERALD);
        inv.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENDER.slot(), upgrade);
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        var storage = (net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>)
                net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.ofPlayerHand(player, InteractionHand.MAIN_HAND)
                        .find(net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.ITEM);
        var slot = storage.getSlot(0);
        var quartz = net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.QUARTZ_BLOCK);
        for (boolean commit : new boolean[]{false, true}) {
            try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                helper.assertValueEqual(slot.extract(quartz, 3, tx), 3L, "Offer three linked quartz");
                if (commit) tx.commit();
            }
            int expected = commit ? 314 : 317;
            helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), expected, "Authoritative stock");
            helper.assertValueEqual(slot.getAmount(), (long) expected, "Handheld stock");
        }
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 400)
    public void dampnull_tank_left_click_fills_the_held_container(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().setItem(0, DeepNullGameTestSupport.dampNullStack(DeepNullTier.GOLD));
        var menu = DeepNullMenu.forItem(42, player.getInventory(), 0, DeepNullTier.GOLD, DeepNullMenu.ViewMode.FLUID);
        var tanks = menu.getDankInventory();
        tanks.fillFluid(0, new FluidStack(Fluids.WATER, 2500), false);

        // A stack of empty buckets: one is filled and handed back, the rest stay on the cursor.
        menu.setCarried(new ItemStack(Items.BUCKET, 3));
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        helper.assertValueEqual(menu.getCarried().getCount(), 2, "Two empty buckets stay on the cursor");
        helper.assertTrue(menu.getCarried().is(Items.BUCKET), "Cursor still holds empty buckets");
        helper.assertValueEqual(player.getInventory().countItem(Items.WATER_BUCKET), 1, "The filled bucket goes to the inventory");
        helper.assertValueEqual(tanks.getFluidInSlot(0).getAmount(), 1500, "1000 mB leaves the tank");

        // A single bucket is replaced on the cursor.
        menu.setCarried(new ItemStack(Items.BUCKET));
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(Items.WATER_BUCKET), "A single bucket is filled in place");
        helper.assertValueEqual(tanks.getFluidInSlot(0).getAmount(), 500, "Another 1000 mB leaves the tank");

        // Not enough for a bucket: nothing happens.
        menu.setCarried(new ItemStack(Items.BUCKET));
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(Items.BUCKET), "A partial bucket is never filled");
        helper.assertValueEqual(tanks.getFluidInSlot(0).getAmount(), 500, "A partial tank keeps its fluid");

        // Empty tank: nothing happens.
        menu.clicked(1, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(Items.BUCKET), "An empty tank fills nothing");

        // Left-click with a filled bucket does not pour it in.
        menu.setCarried(new ItemStack(Items.LAVA_BUCKET));
        menu.clicked(1, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(Items.LAVA_BUCKET), "Left-click never empties the held container");
        helper.assertTrue(tanks.getFluidInSlot(1).isEmpty(), "Left-click never inserts fluid");

        // Right-click pours it in.
        menu.clicked(1, 1, ContainerInput.PICKUP, player);
        helper.assertTrue(menu.getCarried().is(Items.BUCKET), "Right-click empties the held bucket");
        helper.assertValueEqual(tanks.getFluidInSlot(1).getAmount(), 1000, "Right-click inserts the fluid");
        helper.assertTrue(tanks.getFluidInSlot(1).getFluid() == Fluids.LAVA, "Right-click inserts lava");
        helper.succeed();
    }
    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 400)
    public void dampnull_tank_left_click_fills_another_dampnull(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().setItem(0, DeepNullGameTestSupport.dampNullStack(DeepNullTier.GOLD));
        var menu = DeepNullMenu.forItem(43, player.getInventory(), 0, DeepNullTier.GOLD, DeepNullMenu.ViewMode.FLUID);
        var tanks = menu.getDankInventory();
        tanks.fillFluid(0, new FluidStack(Fluids.WATER, 5000), false);

        ItemStack target = DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON);
        menu.setCarried(target);
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        var carried = menu.getCarried();
        var inner = new DeepNullInventory(DeepNullTier.IRON, carried, helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(inner.getFluidInSlot(0).getAmount(), 5000, "The held DampNull takes the whole tank");
        helper.assertTrue(tanks.getFluidInSlot(0).isEmpty(), "The source tank is emptied");
        helper.succeed();
    }
    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void storage_bus_probe_rollback_preserves_stock_and_slot_settings(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        dock.setAutoExportEnabled(true);
        var inventory = dock.createInventory();
        inventory.setStackInSlot(0, new ItemStack(Items.IRON_INGOT));
        inventory.setCustomExtractionMinimum(0, 0);
        inventory.setSelectedSlot(0);
        var data = dock.getStoredDeepNull().get(DataComponents.CUSTOM_DATA);
        var storage = (net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant>)
                net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(pos), net.minecraft.core.Direction.NORTH);
        var slot = storage.getSlot(0);
        for (int i = 0; i < 10; i++) {
            try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                helper.assertValueEqual(slot.extract(slot.getResource(), 1, tx), 1L, "Storage bus extractability probe");
                helper.assertValueEqual(slot.getAmount(), 0L, "Speculative extraction visible in transaction");
            }
            helper.assertTrue(java.util.Objects.equals(dock.getStoredDeepNull().get(DataComponents.CUSTOM_DATA), data), "Restore exact data, including selected slot and extraction minimum");
        }
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.DIAMOND, 50));
        helper.assertValueEqual(slot.getAmount(), 50L, "External edits invalidate the read view");
        helper.assertTrue(slot.getResource().isOf(Items.DIAMOND), "Resource reflects external edit");
        helper.succeed();
    }

    /**
     * Spawns item entities inside this test's own area. Absolute coordinates would put entities from different tests
     * in the same spot, where they can merge with each other mid-test.
     */
    private static ItemEntity atTestPos(GameTestHelper helper, double x, double y, double z, ItemStack stack) {
        Vec3 pos = helper.absoluteVec(new Vec3(x, y, z));
        return new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack);
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void pickup_into_a_nearly_full_null_without_void_adds_only_the_rest_to_the_inventory(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, deepNullStack);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        int limit = inventory.getSlotLimit(0);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, limit - 12));

        ItemEntity pickup = atTestPos(helper, 1.5D, 1.5D, 1.5D, new ItemStack(Items.COBBLESTONE, 20));
        pickup.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(pickup);
        boolean voidBefore = DeepNullConfig.voidFullItemsOnPickup();
        DeepNullConfig.setVoidFullItemsOnPickupForTests(false);
        try {
            // The real pickup path, through the playerTouch mixin and vanilla's own inventory add.
            pickup.playerTouch(player);
        } finally {
            DeepNullConfig.setVoidFullItemsOnPickupForTests(voidBefore);
        }

        var after = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(after.getStackInSlot(0).getCount(), limit, "The Null fills to its limit");
        int carried = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(Items.COBBLESTONE)) carried += stack.getCount();
        }
        helper.assertValueEqual(carried, 8, "Only the 8 that didn't fit go into the inventory");
        helper.assertTrue(pickup.isRemoved() || pickup.getItem().isEmpty(), "Nothing is left on the ground");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dropped_and_screen_thrown_items_get_the_same_pickup_delay(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null)
                .setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 8));
        player.getInventory().setItem(0, deepNullStack);
        player.getInventory().setSelectedSlot(1);

        // The drop key, one item and then the whole stack, and a throw out of a screen.
        player.getInventory().setItem(1, new ItemStack(Items.COBBLESTONE, 5));
        player.drop(false);
        assertDropDelay(helper, player, Items.COBBLESTONE, 1, 100, "drop key");
        player.drop(true);
        assertDropDelay(helper, player, Items.COBBLESTONE, 4, 100, "drop key with Ctrl");
        player.drop(new ItemStack(Items.COBBLESTONE, 3), true, net.minecraft.util.Prediction.PREDICTED);
        assertDropDelay(helper, player, Items.COBBLESTONE, 3, 100, "screen throw");

        // Items the Null wouldn't take, and items not thrown by hand, keep the vanilla two seconds.
        player.getInventory().setItem(1, new ItemStack(Items.DIRT, 2));
        player.drop(true);
        assertDropDelay(helper, player, Items.DIRT, 2, 40, "item the Null doesn't hold");
        helper.getLevel().addFreshEntity(player.createItemStackToDrop(new ItemStack(Items.COBBLESTONE, 6), true, false));
        assertDropDelay(helper, player, Items.COBBLESTONE, 6, 40, "scattered on death");
        helper.succeed();
    }

    /** Finds the one item entity of this size near the player, checks its pickup delay and removes it. */
    private static void assertDropDelay(GameTestHelper helper, ServerPlayer player, net.minecraft.world.item.Item item, int count, int delay, String how) {
        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(3.0D),
                entity -> entity.getItem().is(item) && entity.getItem().getCount() == count);
        helper.assertValueEqual(dropped.size(), 1, how + ": item entities dropped");
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        dropped.getFirst().saveWithoutId(output);
        helper.assertValueEqual((int) output.buildResult().getShort("PickupDelay").orElse((short) -1), delay, how + ": pickup delay");
        dropped.getFirst().discard();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void player_tossed_items_get_a_five_second_pickup_delay(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, deepNullStack);

        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 8));

        ItemEntity tossed = atTestPos(helper, 1.5D, 1.5D, 1.5D, new ItemStack(Items.COBBLESTONE, 2));
        helper.getLevel().addFreshEntity(tossed);

        CommonEvents.markPlayerTossedItem(player, tossed);
        boolean handled = CommonEvents.handleItemPickup(player, tossed);

        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        tossed.saveWithoutId(output);
        CompoundTag saved = output.buildResult();
        helper.assertValueEqual((int) saved.getShort("PickupDelay").orElse((short) -1), 100, "Eligible player-tossed items should wait five seconds before pickup");
        helper.assertTrue(tossed.getOwner() == player, "Player-tossed items should record the tossing player as the owner");
        helper.assertFalse(handled, "Thrown items should not be absorbed by DeepNull while pickup delay is active");
        helper.assertFalse(tossed.isRemoved(), "Thrown item entity should remain while pickup delay is active");
        helper.assertValueEqual(tossed.getItem().getCount(), 2, "Thrown stack should remain unchanged while pickup delay is active");
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 8, "Stored DeepNull contents should not change during thrown-item pickup delay");
        tossed.setNoGravity(true);
        tossed.setDeltaMovement(Vec3.ZERO);
        for (int tick = 0; tick < 99; tick++) tossed.tick();
        CommonEvents.handleItemPickup(player, tossed);
        helper.assertFalse(tossed.isRemoved(), "Pickup must still be blocked at tick 99");
        tossed.tick();
        CommonEvents.handleItemPickup(player, tossed);
        helper.assertTrue(tossed.isRemoved(), "The DeepNull must accept the tossed stack at tick 100");
        var afterPickup = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(afterPickup.getStackInSlot(0).getCount(), 10, "Pickup must add exactly the two tossed items");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void player_tossed_unmatched_items_do_not_get_a_pickup_delay(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, deepNullStack);

        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 8));

        ItemEntity tossed = atTestPos(helper, 1.5D, 1.5D, 1.5D, new ItemStack(Items.DIRT, 2));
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

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void visible_item_handler_round_trip_preserves_large_stored_counts(GameTestHelper helper) {
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 100));

        IItemHandler visibleHandler = dev.deepdaddyttv.deepnullreforged.registry.ModCapabilities.getItemHandler(deepNullStack);
        helper.assertTrue(visibleHandler != null, "DeepNull should expose a visible item handler");
        helper.assertValueEqual(visibleHandler.getStackInSlot(0).getCount(), 100, "Visible item handler should expose the full stored stack count");

        ItemStack roundTripped = visibleHandler.getStackInSlot(0).copy();
        ((dev.deepdaddyttv.deepnullreforged.compat.items.IItemHandlerModifiable) visibleHandler).setStackInSlot(0, roundTripped);

        DeepNullInventory reloaded = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(reloaded.getStackInSlot(0).getCount(), 100, "Round-tripping a visible stored stack should not collapse it to one vanilla stack");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dock_fluid_storage_side_queries_share_live_state(GameTestHelper helper) {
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

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dock_item_storage_extracts_generator_buffer(GameTestHelper helper) {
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
        dock.restoreState(new DeepNullDockBlockEntity.DockState(dock.getStoredDeepNull().copy(), new ItemStack(Items.COBBLESTONE, 20)));
        dock.setAutoExportEnabled(true);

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

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dock_item_storage_reports_full_slot_capacity_and_large_counts(GameTestHelper helper) {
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
        helper.assertValueEqual(slot.getAmount(), 99L, "Dock item storage shows the stored count minus the default Keep 1");
        helper.assertValueEqual(slot.getCapacity(), (long) inventory.getSlotLimit(0), "Dock item storage should report the DeepNull slot limit");

        var cobble = net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(Items.COBBLESTONE);
        try (var transaction = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            helper.assertValueEqual(storage.insert(cobble, 100, transaction), 100L, "Dock item storage should accept matching items");
            transaction.abort();
        }
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 100, "Aborted insertion must leave the docked count unchanged");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void global_auto_pickup_toggle_blocks_item_absorption_for_that_player(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, deepNullStack);

        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 8));
        DeepNullPlayerState.setGlobalAutoPickupEnabled(player, false);

        ItemEntity dropped = atTestPos(helper, 1.5D, 1.5D, 1.5D, new ItemStack(Items.COBBLESTONE, 4));
        helper.getLevel().addFreshEntity(dropped);
        boolean handled = CommonEvents.handleItemPickup(player, dropped);

        helper.assertFalse(handled, "Global auto-pickup disable should leave pickup handling untouched");
        helper.assertFalse(dropped.isRemoved(), "Global auto-pickup disable should not consume the dropped entity");
        helper.assertValueEqual(dropped.getItem().getCount(), 4, "Dropped stack should remain unchanged while global auto-pickup is disabled");
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 8, "Stored stack should not change when global auto-pickup is disabled");

        DeepNullPlayerState.setGlobalAutoPickupEnabled(player, true);
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 400)
    public void an_empty_auto_smelt_whitelist_smelts_everything(GameTestHelper helper) {
        ItemStack stack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.GOLD, stack, helper.getLevel().registryAccess(), null);
        inventory.getUpgradeHandler().setStackInSlot(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType.AUTO_SMELTING.slot(),
                new ItemStack(dev.deepdaddyttv.deepnullreforged.registry.ModItems.AUTO_SMELTING_UPGRADE.get()));
        inventory.setAutoSmeltFilterMode(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode.WHITELIST);
        helper.assertTrue(inventory.autoSmeltFilterAllows(new ItemStack(net.minecraft.world.item.Items.RAW_IRON)), "An empty Whitelist smelts raw iron");
        inventory.setAutoSmeltFilterStack(0, new ItemStack(net.minecraft.world.item.Items.RAW_GOLD));
        helper.assertFalse(inventory.autoSmeltFilterAllows(new ItemStack(net.minecraft.world.item.Items.RAW_IRON)), "A Whitelist with items only smelts those");
        helper.assertTrue(inventory.autoSmeltFilterAllows(new ItemStack(net.minecraft.world.item.Items.RAW_GOLD)), "It smelts what it lists");
        helper.succeed();
    }
    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dampnull_right_click_picks_up_a_water_source(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, dampNull);
        BlockPos sourcePos = new BlockPos(1, 2, 1);
        helper.setBlock(sourcePos.below(), Blocks.STONE);
        helper.setBlock(sourcePos, Blocks.WATER);
        player.setPos(helper.absoluteVec(new Vec3(1.5D, 3.2D, 1.5D)));
        player.setXRot(90.0F);
        player.setYRot(0.0F);

        dampNull.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.assertFalse(helper.getLevel().getFluidState(helper.absolutePos(sourcePos)).isSource(), "The water source is taken");
        var tanks = new DeepNullInventory(DeepNullTier.REDSTONE, player.getItemInHand(InteractionHand.MAIN_HAND), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(tanks.getFluidInSlot(0).getAmount(), 1000, "The DampNull holds the 1000 mB it picked up");
        helper.assertTrue(tanks.getFluidInSlot(0).getFluid() == Fluids.WATER, "It holds water");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void full_dampnull_voids_a_fluid_it_already_holds(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory tanks = new DeepNullInventory(DeepNullTier.REDSTONE, dampNull, helper.getLevel().registryAccess(), null);
        int capacity = tanks.getFluidCapacity();
        tanks.fillFluid(0, new FluidStack(Fluids.WATER, capacity), false);
        for (int slot = 1; slot < tanks.getFluidSlotCount(); slot++) {
            tanks.fillFluid(slot, new FluidStack(Fluids.LAVA, capacity), false);
        }
        tanks.setSelectedSlot(1);
        player.setItemInHand(InteractionHand.MAIN_HAND, dampNull);
        BlockPos sourcePos = new BlockPos(1, 2, 1);
        helper.setBlock(sourcePos.below(), Blocks.STONE);
        helper.setBlock(sourcePos, Blocks.WATER);
        player.setPos(helper.absoluteVec(new Vec3(1.5D, 3.2D, 1.5D)));
        player.setXRot(90.0F);
        player.setYRot(0.0F);

        dampNull.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.assertFalse(helper.getLevel().getFluidState(helper.absolutePos(sourcePos)).isSource(),
                "A full DampNull still takes a source of a fluid it holds and voids it");
        var after = new DeepNullInventory(DeepNullTier.REDSTONE, player.getItemInHand(InteractionHand.MAIN_HAND), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(after.getFluidInSlot(0).getAmount(), capacity, "The water tank stays full");

        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void full_tank_voids_its_fluid_instead_of_starting_a_second_tank(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory tanks = new DeepNullInventory(DeepNullTier.REDSTONE, dampNull, helper.getLevel().registryAccess(), null);
        int capacity = tanks.getFluidCapacity();
        tanks.fillFluid(0, new FluidStack(Fluids.WATER, capacity), false);
        tanks.setSelectedSlot(1);
        player.setItemInHand(InteractionHand.MAIN_HAND, dampNull);
        BlockPos sourcePos = new BlockPos(1, 2, 1);
        helper.setBlock(sourcePos.below(), Blocks.STONE);
        helper.setBlock(sourcePos, Blocks.WATER);
        player.setPos(helper.absoluteVec(new Vec3(1.5D, 3.2D, 1.5D)));
        player.setXRot(90.0F);
        player.setYRot(0.0F);

        dampNull.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.assertFalse(helper.getLevel().getFluidState(helper.absolutePos(sourcePos)).isSource(), "The source is taken and voided");
        var after = new DeepNullInventory(DeepNullTier.REDSTONE, player.getItemInHand(InteractionHand.MAIN_HAND), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(after.getFluidInSlot(0).getAmount(), capacity, "The water tank stays full");
        for (int slot = 1; slot < after.getFluidSlotCount(); slot++) {
            helper.assertTrue(after.getFluidInSlot(slot).isEmpty(), "No second tank of water is started (tank " + slot + ")");
        }
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void nearly_full_dampnull_tops_up_and_voids_the_rest(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory tanks = new DeepNullInventory(DeepNullTier.REDSTONE, dampNull, helper.getLevel().registryAccess(), null);
        int capacity = tanks.getFluidCapacity();
        tanks.fillFluid(0, new FluidStack(Fluids.WATER, capacity - 400), false);
        for (int slot = 1; slot < tanks.getFluidSlotCount(); slot++) {
            tanks.fillFluid(slot, new FluidStack(Fluids.LAVA, capacity), false);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, dampNull);
        BlockPos sourcePos = new BlockPos(1, 2, 1);
        helper.setBlock(sourcePos.below(), Blocks.STONE);
        helper.setBlock(sourcePos, Blocks.WATER);
        player.setPos(helper.absoluteVec(new Vec3(1.5D, 3.2D, 1.5D)));
        player.setXRot(90.0F);
        player.setYRot(0.0F);

        dampNull.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.assertFalse(helper.getLevel().getFluidState(helper.absolutePos(sourcePos)).isSource(), "The source is taken");
        var after = new DeepNullInventory(DeepNullTier.REDSTONE, player.getItemInHand(InteractionHand.MAIN_HAND), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(after.getFluidInSlot(0).getAmount(), capacity, "The water tank is topped up to full");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void full_dampnull_refuses_a_fluid_it_does_not_hold(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory tanks = new DeepNullInventory(DeepNullTier.REDSTONE, dampNull, helper.getLevel().registryAccess(), null);
        for (int slot = 0; slot < tanks.getFluidSlotCount(); slot++) {
            tanks.fillFluid(slot, new FluidStack(Fluids.LAVA, tanks.getFluidCapacity()), false);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, dampNull);
        BlockPos sourcePos = new BlockPos(1, 2, 1);
        helper.setBlock(sourcePos.below(), Blocks.STONE);
        helper.setBlock(sourcePos, Blocks.WATER);
        player.setPos(helper.absoluteVec(new Vec3(1.5D, 3.2D, 1.5D)));
        player.setXRot(90.0F);
        player.setYRot(0.0F);

        dampNull.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        helper.assertTrue(helper.getLevel().getFluidState(helper.absolutePos(sourcePos)).isSource(), "Water stays when no tank holds water");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dampnull_places_fluid_next_to_a_replaceable_block_like_a_bucket(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory tanks = new DeepNullInventory(DeepNullTier.REDSTONE, dampNull, helper.getLevel().registryAccess(), null);
        tanks.fillFluid(0, new FluidStack(Fluids.WATER, 4000), false);
        tanks.setSelectedSlot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, dampNull);
        // Look straight up from below the test area so the source lookup finds nothing.
        player.setPos(helper.absoluteVec(new Vec3(4.5D, -3.0D, 4.5D)));
        player.setXRot(-90.0F);

        // Replaceable blocks (short grass, a snow layer) stay; the water goes on the clicked face, as a water bucket does.
        BlockPos[] spots = {new BlockPos(1, 2, 1), new BlockPos(1, 2, 3)};
        net.minecraft.world.level.block.Block[] blocks = {Blocks.SHORT_GRASS, Blocks.SNOW};
        for (int i = 0; i < spots.length; i++) {
            helper.setBlock(spots[i].below(), Blocks.DIRT);
            helper.setBlock(spots[i], blocks[i]);
            BlockPos absolute = helper.absolutePos(spots[i]);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
            ((DeepNullItem) player.getItemInHand(InteractionHand.MAIN_HAND).getItem()).useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            helper.assertTrue(helper.getLevel().getBlockState(absolute).is(blocks[i]), "The clicked " + blocks[i] + " is kept");
            helper.assertTrue(helper.getLevel().getFluidState(absolute.above()).getType() == Fluids.WATER, "The water is placed on the clicked face of " + blocks[i]);
        }

        // A waterloggable block takes the water in place.
        BlockPos slabPos = new BlockPos(3, 2, 1);
        helper.setBlock(slabPos.below(), Blocks.STONE);
        helper.setBlock(slabPos, Blocks.STONE_SLAB);
        BlockPos absoluteSlab = helper.absolutePos(slabPos);
        BlockHitResult slabHit = new BlockHitResult(Vec3.atCenterOf(absoluteSlab), Direction.UP, absoluteSlab, false);
        ((DeepNullItem) player.getItemInHand(InteractionHand.MAIN_HAND).getItem()).useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, slabHit));
        helper.assertTrue(helper.getLevel().getBlockState(absoluteSlab).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED), "The slab is waterlogged");
        var after = new DeepNullInventory(DeepNullTier.REDSTONE, player.getItemInHand(InteractionHand.MAIN_HAND), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(after.getFluidInSlot(0).getAmount(), 1000, "Three buckets were used");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void a_source_the_dampnull_cannot_store_is_put_back(GameTestHelper helper) {
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory tanks = new DeepNullInventory(DeepNullTier.REDSTONE, dampNull, helper.getLevel().registryAccess(), null);
        for (int tank = 0; tank < tanks.getFluidSlotCount(); tank++) {
            tanks.fillFluid(tank, new FluidStack(Fluids.LAVA, tanks.getFluidCapacity()), false);
        }
        BlockPos sourcePos = new BlockPos(1, 2, 1);
        BlockPos absolute = helper.absolutePos(sourcePos);
        helper.setBlock(sourcePos.below(), Blocks.STONE);
        helper.setBlock(sourcePos, Blocks.WATER);
        var original = helper.getLevel().getBlockState(absolute);
        var plan = new DeepNullItem.SourceAbsorbPlan(0, new FluidStack(Fluids.WATER, 1000), false);

        // The pickup already took the block, then the fluid couldn't be stored: a refused insert.
        helper.getLevel().setBlock(absolute, Blocks.AIR.defaultBlockState(), 3);
        boolean stored = DeepNullItem.storeOrRestorePickedUpSource(helper.getLevel(), absolute, original, new FluidStack(Fluids.WATER, 1000), tanks, dampNull, plan);
        helper.assertFalse(stored, "Full lava tanks can't take water");
        helper.assertTrue(helper.getLevel().getFluidState(absolute).isSource(), "The water source is put back");

        // The block handed back an item that holds no fluid (not a bucket the DampNull understands).
        helper.getLevel().setBlock(absolute, Blocks.AIR.defaultBlockState(), 3);
        FluidStack fromItem = DeepNullItem.fluidInPickedUpItem(new ItemStack(Items.POWDER_SNOW_BUCKET));
        helper.assertTrue(fromItem.isEmpty(), "Powder snow has no fluid");
        helper.assertFalse(DeepNullItem.storeOrRestorePickedUpSource(helper.getLevel(), absolute, original, fromItem, tanks, dampNull, plan), "Nothing to store");
        helper.assertTrue(helper.getLevel().getFluidState(absolute).isSource(), "The water source is put back again");
        for (int tank = 0; tank < tanks.getFluidSlotCount(); tank++) {
            helper.assertValueEqual(tanks.getFluidInSlot(tank).getAmount(), tanks.getFluidCapacity(), "Tank " + tank + " is unchanged");
        }

        // A different fluid than planned goes to a tank that fits it.
        ItemStack emptyDamp = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory empty = new DeepNullInventory(DeepNullTier.REDSTONE, emptyDamp, helper.getLevel().registryAccess(), null);
        empty.fillFluid(0, new FluidStack(Fluids.WATER, 1000), false);
        helper.getLevel().setBlock(absolute, Blocks.AIR.defaultBlockState(), 3);
        FluidStack lava = DeepNullItem.fluidInPickedUpItem(new ItemStack(Items.LAVA_BUCKET));
        helper.assertTrue(DeepNullItem.storeOrRestorePickedUpSource(helper.getLevel(), absolute, original, lava, empty, emptyDamp, plan), "Lava fits in an empty tank");
        helper.assertValueEqual(empty.getFluidInSlot(1).getAmount(), 1000, "The lava went into the next tank");
        helper.assertTrue(helper.getLevel().getBlockState(absolute).isAir(), "A stored pickup isn't put back");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dampnull_fluid_storage_round_trip(GameTestHelper helper) {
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

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void upgrade_peek_reads_saved_upgrades_for_energy_gating(GameTestHelper helper) {
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.DIAMOND);
        helper.assertFalse(
                DeepNullInventory.peekHasAnyUpgrade(deepNullStack, DeepNullUpgradeType.ENERGY, DeepNullUpgradeType.DEEP_ENERGY),
                "A DeepNull without an energy upgrade should not report one"
        );
        helper.assertTrue(
                dev.deepdaddyttv.deepnullreforged.registry.ModCapabilities.getEnergyStorage(
                        deepNullStack, net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.withConstant(deepNullStack)) == null,
                "A DeepNull without an energy upgrade should not expose energy"
        );

        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.DIAMOND, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENERGY.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENERGY));

        helper.assertTrue(
                DeepNullInventory.peekHasAnyUpgrade(deepNullStack, DeepNullUpgradeType.ENERGY, DeepNullUpgradeType.DEEP_ENERGY),
                "The upgrade peek should find a saved energy upgrade"
        );
        helper.assertTrue(
                dev.deepdaddyttv.deepnullreforged.registry.ModCapabilities.getEnergyStorage(
                        deepNullStack, net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.withConstant(deepNullStack)) != null,
                "A DeepNull with an energy upgrade should still expose energy after the peek gate"
        );
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void empty_whitelist_rejects_items_while_empty_blacklist_allows_them(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.IRON);
        inventory.getUpgradeHandler().setStackInSlot(
                DeepNullUpgradeType.FILTER.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER)
        );

        helper.assertTrue(inventory.getFilter().othersAllowed(), "A new filter allows everything");
        helper.assertTrue(inventory.isItemValid(0, new ItemStack(Items.COBBLESTONE)), "A new filter lets items in");
        inventory.setFilterOthersAllowed(false);
        helper.assertFalse(inventory.isItemValid(0, new ItemStack(Items.COBBLESTONE)), "An empty whitelist should reject incoming items");
        inventory.setFilterOthersAllowed(true);
        helper.assertTrue(inventory.isItemValid(0, new ItemStack(Items.COBBLESTONE)), "An empty blacklist should allow incoming items");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void ender_linked_dampnull_render_preview_uses_mirrored_fluid(GameTestHelper helper) {
        BlockPos relativeDockPos = new BlockPos(1, 1, 1);
        BlockPos absoluteDockPos = helper.absolutePos(relativeDockPos);
        helper.setBlock(relativeDockPos, ModBlocks.DEEP_NULL_DOCK.get());
        if (!(helper.getLevel().getBlockEntity(absoluteDockPos) instanceof DeepNullDockBlockEntity dock)) {
            helper.fail("Expected DeepNull Dock block entity at " + relativeDockPos);
            return;
        }

        dock.setStoredDeepNull(DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory dockInventory = dock.createInventory();
        if (dockInventory == null) {
            helper.fail("Docked DampNull inventory was not created");
            return;
        }
        dockInventory.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);

        ItemStack heldDampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory heldInventory = new DeepNullInventory(DeepNullTier.REDSTONE, heldDampNull, helper.getLevel().registryAccess(), null);
        heldInventory.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);
        ItemStack enderUpgrade = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        EnderUpgradeItem.setLink(enderUpgrade, helper.getLevel().dimension(), absoluteDockPos, true, DeepNullTier.REDSTONE);
        heldInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENDER.slot(), enderUpgrade);

        DeepNullInventory changedDockInventory = dock.createInventory();
        if (changedDockInventory == null) {
            helper.fail("Docked DampNull inventory was not recreated");
            return;
        }
        changedDockInventory.clearFluidSlot(0);
        changedDockInventory.fillFluid(new FluidStack(Fluids.LAVA, FluidType.BUCKET_VOLUME), false);

        new DeepNullInventory(DeepNullTier.REDSTONE, heldDampNull, helper.getLevel().registryAccess(), null);
        DeepNullInventory.SelectedRenderPreview preview = DeepNullInventory.peekSelectedForRender(heldDampNull, true);
        helper.assertTrue(preview.fluidStack().getFluid() == Fluids.LAVA, "Linked DampNull preview should use the dock's mirrored fluid");
        helper.assertValueEqual(preview.fluidStack().getAmount(), FluidType.BUCKET_VOLUME, "Linked DampNull preview should preserve the mirrored fluid amount");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void ender_only_inventory_tick_refreshes_linked_mirror(GameTestHelper helper) {
        BlockPos relativeDockPos = new BlockPos(1, 1, 1);
        BlockPos absoluteDockPos = helper.absolutePos(relativeDockPos);
        helper.setBlock(relativeDockPos, ModBlocks.DEEP_NULL_DOCK.get());
        if (!(helper.getLevel().getBlockEntity(absoluteDockPos) instanceof DeepNullDockBlockEntity dock)) {
            helper.fail("Expected DeepNull Dock block entity at " + relativeDockPos);
            return;
        }

        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        DeepNullInventory dockInventory = dock.createInventory();
        if (dockInventory == null) {
            helper.fail("Docked DeepNull inventory was not created");
            return;
        }
        dockInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 4));
        dockInventory.setSelectedSlot(0);

        ItemStack heldDeepNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        DeepNullInventory heldInventory = new DeepNullInventory(DeepNullTier.IRON, heldDeepNull, helper.getLevel().registryAccess(), null);
        heldInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 4));
        heldInventory.setSelectedSlot(0);
        ItemStack enderUpgrade = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        EnderUpgradeItem.setLink(enderUpgrade, helper.getLevel().dimension(), absoluteDockPos, false, DeepNullTier.IRON);
        heldInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENDER.slot(), enderUpgrade);

        DeepNullInventory changedDockInventory = dock.createInventory();
        if (changedDockInventory == null) {
            helper.fail("Docked DeepNull inventory was not recreated");
            return;
        }
        changedDockInventory.setStackInSlot(0, new ItemStack(Items.DIRT, 7));
        changedDockInventory.setSelectedSlot(0);

        DeepNullInventory.SelectedRenderPreview stalePreview = DeepNullInventory.peekSelectedForRender(heldDeepNull, false);
        helper.assertTrue(stalePreview.itemStack().is(Items.COBBLESTONE), "Held mirror should remain stale until its scheduled inventory tick");

        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        int tickSlot = Math.floorMod((int) helper.getLevel().getGameTime(), 5);
        player.getInventory().setItem(tickSlot, heldDeepNull);
        ItemStack tickingStack = player.getInventory().getItem(tickSlot);
        ((DeepNullItem) tickingStack.getItem()).inventoryTick(tickingStack, helper.getLevel(), player, EquipmentSlot.MAINHAND);

        DeepNullInventory.SelectedRenderPreview refreshedPreview = DeepNullInventory.peekSelectedForRender(tickingStack, false);
        helper.assertTrue(refreshedPreview.itemStack().is(Items.DIRT), "An Ender-only DeepNull should refresh its linked dock mirror during inventory tick");
        helper.assertValueEqual(refreshedPreview.itemStack().getCount(), 7, "The refreshed mirror should preserve the docked stack count");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void ender_linked_placement_decrements_the_docked_inventory(GameTestHelper helper) {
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

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void linked_ender_install_merges_both_item_inventories(GameTestHelper helper) {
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

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void malformed_render_storage_returns_an_empty_preview(GameTestHelper helper) {
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        CustomData.update(DataComponents.CUSTOM_DATA, dampNull, tag -> {
            CompoundTag root = new CompoundTag();
            root.putInt("Selected", 0);

            CompoundTag malformedFluid = new CompoundTag();
            malformedFluid.putInt("Slot", 0);
            malformedFluid.putString("Stack", "not-a-fluid-stack");
            ListTag fluids = new ListTag();
            fluids.add(malformedFluid);
            root.put("Fluids", fluids);

            CompoundTag malformedChemical = new CompoundTag();
            malformedChemical.putInt("Slot", 0);
            malformedChemical.putString("Stack", "not-a-chemical-stack");
            ListTag chemicals = new ListTag();
            chemicals.add(malformedChemical);
            root.put("Chemicals", chemicals);
            tag.put("DeepNull", root);
        });

        DeepNullInventory.SelectedRenderPreview preview = DeepNullInventory.peekSelectedForRender(dampNull, true);
        helper.assertTrue(preview.fluidStack().isEmpty(), "Malformed fluid render data should produce an empty preview");
        helper.assertTrue(preview.chemicalStack().isEmpty(), "Malformed chemical render data should produce an empty preview");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dampnull_item_fluid_capability_fills_only_selected_tank(GameTestHelper helper) {
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, dampNull, helper.getLevel().registryAccess(), null);
        inventory.setSelectedSlot(2);

        DeepNullFluidHandler handler = new DeepNullFluidHandler(inventory, dampNull, true);
        int filled = handler.fill(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME * 3), dev.deepdaddyttv.deepnullreforged.compat.fluids.capability.IFluidHandler.FluidAction.EXECUTE);

        helper.assertValueEqual(filled, FluidType.BUCKET_VOLUME * 3, "Held DampNull capability should accept the fluid");
        helper.assertTrue(inventory.getFluidInSlot(0).isEmpty(), "Held DampNull capability should not spread the fill into tank 0");
        helper.assertTrue(inventory.getFluidInSlot(1).isEmpty(), "Held DampNull capability should not spread the fill into tank 1");
        helper.assertValueEqual(inventory.getFluidInSlot(2).getAmount(), FluidType.BUCKET_VOLUME * 3, "Held DampNull capability should fill only the selected tank");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dampnull_gas_upgrade_rejects_normal_fluid_insertion(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.GAS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS));

        helper.assertFalse(inventory.acceptsNormalFluids(), "Gas-upgraded DampNulls should reject normal fluid insertion");
        helper.assertValueEqual(inventory.findFluidInsertSlot(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME)), -1, "Gas-upgraded DampNulls should not expose a fluid insert slot");
        helper.assertValueEqual(inventory.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false), 0, "Gas-upgraded DampNulls should not accept water fills");

        DeepNullFluidHandler handler = new DeepNullFluidHandler(inventory, inventory.backingStack(), true);
        helper.assertFalse(handler.isFluidValid(0, new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME)), "Held DampNull fluid capability should reject normal fluid insertion when Gas Upgrade is installed");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void docked_dampnull_accepts_fluid_container_right_click_transfer(GameTestHelper helper) {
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

        DeepNullDockBlock.FluidContainerTransfer emptiedBucket = DeepNullDockBlock.transferFluidContainerWithDockedDampNull(
                dock,
                new ItemStack(Items.WATER_BUCKET),
                false
        );
        helper.assertTrue(emptiedBucket != null && emptiedBucket.heldStack().is(Items.BUCKET), "Docked DampNull should accept a water bucket and return an empty bucket");
        helper.assertTrue(emptiedBucket.returnedContainer().isEmpty(), "A single transferred bucket should stay in the hand");

        DeepNullInventory filledInventory = dock.createInventory();
        helper.assertValueEqual(filledInventory.getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME, "Docked DampNull should receive bucket fluid into the selected tank");

        DeepNullDockBlock.FluidContainerTransfer refilledBucket = DeepNullDockBlock.transferFluidContainerWithDockedDampNull(
                dock,
                new ItemStack(Items.BUCKET),
                false
        );
        helper.assertTrue(refilledBucket != null && refilledBucket.heldStack().is(Items.WATER_BUCKET), "Docked DampNull should fill an empty bucket from the selected tank");
        helper.assertTrue(refilledBucket.returnedContainer().isEmpty(), "A single filled bucket should stay in the hand");

        DeepNullInventory drainedInventory = dock.createInventory();
        helper.assertTrue(drainedInventory.getFluidInSlot(0).isEmpty(), "Docked DampNull should drain the transferred fluid back out");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void docked_dampnull_stacked_containers_conserve_fluid_and_items(GameTestHelper helper) {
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

        DeepNullDockBlock.FluidContainerTransfer emptied = DeepNullDockBlock.transferFluidContainerWithDockedDampNull(
                dock,
                new ItemStack(Items.WATER_BUCKET, 2),
                false
        );
        helper.assertTrue(emptied != null, "A stacked water container should transfer one container into the DampNull");
        helper.assertTrue(emptied.heldStack().is(Items.WATER_BUCKET), "The unconsumed filled container should remain in hand");
        helper.assertValueEqual(emptied.heldStack().getCount(), 1, "Exactly one filled container should remain in hand");
        helper.assertTrue(emptied.returnedContainer().is(Items.BUCKET), "The transformed empty container should be returned separately");
        helper.assertValueEqual(emptied.returnedContainer().getCount(), 1, "Exactly one empty container should be returned");
        helper.assertValueEqual(dock.createInventory().getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME, "The DampNull should gain exactly one bucket of fluid");

        DeepNullDockBlock.FluidContainerTransfer filled = DeepNullDockBlock.transferFluidContainerWithDockedDampNull(
                dock,
                new ItemStack(Items.BUCKET, 2),
                false
        );
        helper.assertTrue(filled != null, "A stacked empty container should receive one container of fluid from the DampNull");
        helper.assertTrue(filled.heldStack().is(Items.BUCKET), "The unconsumed empty container should remain in hand");
        helper.assertValueEqual(filled.heldStack().getCount(), 1, "Exactly one empty container should remain in hand");
        helper.assertTrue(filled.returnedContainer().is(Items.WATER_BUCKET), "The transformed filled container should be returned separately");
        helper.assertValueEqual(filled.returnedContainer().getCount(), 1, "Exactly one filled container should be returned");
        helper.assertTrue(dock.createInventory().getFluidInSlot(0).isEmpty(), "The DampNull should lose exactly the returned bucket of fluid");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void stoneworks_respects_literal_item_target_count(GameTestHelper helper) {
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

        helper.assertTrue(inventory.runStoneworksCycle(DeepNullInventory.StoneworksWater.NONE), "Stoneworks should produce dirt while below the configured target");
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(inventory, Items.DIRT), 4, "Stoneworks should stop exactly at the configured item target");
        helper.assertFalse(inventory.runStoneworksCycle(DeepNullInventory.StoneworksWater.NONE), "Stoneworks should stop once the target item count is reached");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 100)
    public void docked_stoneworks_makes_clay_next_to_a_docked_water_dampnull(GameTestHelper helper) {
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

        // A control Null with the same setup and nothing touching its dock makes no clay.
        BlockPos controlPos = new BlockPos(4, 1, 4);
        helper.setBlock(controlPos, ModBlocks.DEEP_NULL_DOCK.get());
        var controlDock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(controlPos));
        controlDock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        DeepNullInventory control = controlDock.createInventory();
        control.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.STONEWORKS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.STONEWORKS));
        control.setStoneworksTargetStacks(4);
        control.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        control.setStoneworksMonitoring(StoneworksMaterial.CLAY, true);

        // Docks run Stoneworks once a second; give both docks two runs.
        helper.runAfterDelay(45, () -> {
        int clay = DeepNullGameTestSupport.storedItemCount(deepDock.createInventory(), Items.CLAY);
        helper.assertTrue(clay > 0, "Clay is produced next to the water DampNull");
        helper.assertTrue(DeepNullGameTestSupport.storedItemCount(deepDock.createInventory(), Items.DIRT) > 0, "Other Stoneworks outputs still run");
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(controlDock.createInventory(), Items.CLAY), 0, "No clay without a water DampNull");
        helper.assertTrue(DeepNullGameTestSupport.storedItemCount(controlDock.createInventory(), Items.DIRT) > 0, "The control still makes dirt");
        int water = dampDock.createInventory().getFluidInSlot(0).getAmount();
        helper.assertValueEqual(water, FluidType.BUCKET_VOLUME - clay * DeepNullInventory.STONEWORKS_CLAY_WATER, "Each clay uses water from the DampNull");
        helper.assertValueEqual(farDock.createInventory().getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME, "A DampNull that is not touching is not used");
        helper.succeed();
        });
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 100)
    public void docked_stoneworks_ignores_a_nearby_players_dampnull(GameTestHelper helper) {
        BlockPos dockPos = new BlockPos(1, 1, 1);
        helper.setBlock(dockPos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(dockPos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        DeepNullInventory docked = dock.createInventory();
        docked.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.STONEWORKS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.STONEWORKS));
        docked.setStoneworksTargetStacks(4);
        docked.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        docked.setStoneworksMonitoring(StoneworksMaterial.CLAY, true);

        // A player three blocks away carries a water DampNull and, in its own slot, a Stoneworks Null.
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        BlockPos near = helper.absolutePos(new BlockPos(4, 1, 1));
        player.setPos(near.getX() + 0.5D, near.getY(), near.getZ() + 0.5D);
        ItemStack damp = DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD);
        new DeepNullInventory(DeepNullTier.EMERALD, damp, helper.getLevel().registryAccess(), null)
                .fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);
        player.getInventory().setItem(0, damp);
        ItemStack carried = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        DeepNullInventory carriedInventory = new DeepNullInventory(DeepNullTier.EMERALD, carried, helper.getLevel().registryAccess(), null);
        carriedInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.STONEWORKS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.STONEWORKS));
        carriedInventory.setStoneworksTargetStacks(4);
        carriedInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        carriedInventory.setStoneworksMonitoring(StoneworksMaterial.CLAY, true);
        player.getInventory().setItem(1, carried);

        for (int tick = 1; tick <= 45; tick++) {
            helper.runAfterDelay(tick, () -> {
                for (int slot = 0; slot < 2; slot++) {
                    ItemStack stack = player.getInventory().getItem(slot);
                    stack.getItem().inventoryTick(stack, helper.getLevel(), player, null);
                }
            });
        }
        helper.runAfterDelay(46, () -> {
            helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(dock.createInventory(), Items.CLAY), 0,
                    "A docked Stoneworks Null never draws water from a nearby player");
            helper.assertTrue(DeepNullGameTestSupport.storedItemCount(dock.createInventory(), Items.DIRT) > 0, "The dock still makes dirt");
            ItemStack carriedNow = player.getInventory().getItem(1);
            int carriedClay = DeepNullGameTestSupport.storedItemCount(
                    new DeepNullInventory(DeepNullTier.EMERALD, carriedNow, helper.getLevel().registryAccess(), null), Items.CLAY);
            helper.assertTrue(carriedClay > 0, "A carried Stoneworks Null uses its own player's DampNull");
            int water = new DeepNullInventory(DeepNullTier.EMERALD, player.getInventory().getItem(0), helper.getLevel().registryAccess(), null)
                    .getFluidInSlot(0).getAmount();
            helper.assertValueEqual(water, FluidType.BUCKET_VOLUME - carriedClay * DeepNullInventory.STONEWORKS_CLAY_WATER,
                    "Only the carried Null's clay used the player's water");
            helper.succeed();
        });
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void stoneworks_target_allows_full_integer_range(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.EMERALD);
        inventory.setStoneworksTargetStacks(Integer.MAX_VALUE);

        helper.assertValueEqual(inventory.getStoneworksTargetStacks(), Integer.MAX_VALUE, "Stoneworks target should allow the full integer range");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void returned_crafting_items_prefer_matching_slots(GameTestHelper helper) {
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

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void transfer_output_mode_and_direction_respect_matching_push_and_pull_rules(GameTestHelper helper) {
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

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void stoneworks_dust_excludes_redstone_and_only_accepts_block_dust(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.IRON);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.STONEWORKS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.STONEWORKS));
        inventory.setStackInSlot(0, new ItemStack(Items.REDSTONE, 16));

        helper.assertTrue(inventory.getStoneworksDisplayStack(StoneworksMaterial.DUST).isEmpty(), "Redstone dust must not be treated as the Stoneworks dust output");
        helper.assertFalse(inventory.getVisibleStoneworksMaterials().contains(StoneworksMaterial.DUST), "Stoneworks dust output should stay hidden when only redstone dust is stored");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dock_and_workbench_require_pickaxe_and_break_faster_with_it(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        BlockPos dockPos = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockPos workbenchPos = helper.absolutePos(new BlockPos(3, 1, 1));

        helper.setBlock(new BlockPos(1, 1, 1), ModBlocks.DEEP_NULL_DOCK.get());
        DeepNullGameTestSupport.placeWorkbench(helper, new BlockPos(3, 1, 1));

        assertPickaxeBlockBehavior(helper, player, dockPos, ModBlocks.DEEP_NULL_DOCK.get().defaultBlockState(), new ItemStack(ModBlocks.DEEP_NULL_DOCK.get().asItem()));
        assertPickaxeBlockBehavior(helper, player, workbenchPos, helper.getLevel().getBlockState(workbenchPos), new ItemStack(ModBlocks.NULL_WORKBENCH.get().asItem()));
        helper.succeed();
    }


    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dock_empty_hand_crouch_click_toggles_empty_dock(GameTestHelper helper) {
        assertDockEmptyHandToggle(helper, false);
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void extraction_edit_syncs_the_applied_setting_to_the_client_copy(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        ItemStack heldNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        player.getInventory().setItem(0, heldNull);
        new DeepNullInventory(DeepNullTier.EMERALD, heldNull, helper.getLevel().registryAccess(), null)
                .setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
        DeepNullMenu serverMenu = DeepNullMenu.forItem(1, player.getInventory(), 0, DeepNullTier.EMERALD);
        // Stands in for the client's copy, loaded when the screen opened.
        DeepNullMenu clientMenu = DeepNullMenu.forItem(1, player.getInventory(), 0, DeepNullTier.EMERALD);

        helper.assertTrue(serverMenu.beginExtractionEdit(1L, 0, false), "Begin the edit");
        helper.assertTrue(serverMenu.setExtractionEdit(1L, ItemExtractionMode.KEEP_16, 0), "Apply Keep 16");
        helper.assertValueEqual(clientMenu.getDankInventory().getExtractionMode(0), ItemExtractionMode.KEEP_1, "Before the sync the client copy is stale");

        List<Integer> slots = serverMenu.extractionEditSlots();
        List<Integer> modes = slots.stream().map(slot -> serverMenu.getDankInventory().getExtractionMode(slot).protocolId()).toList();
        List<Integer> amounts = slots.stream().map(slot -> serverMenu.getDankInventory().getCustomExtractionAmount(slot)).toList();
        clientMenu.acceptExtractionSettings(slots, modes, amounts, List.of(0));
        helper.assertValueEqual(clientMenu.getDankInventory().getExtractionMode(0), ItemExtractionMode.KEEP_16, "The Info tab reads the applied setting");

        helper.assertTrue(serverMenu.undoExtractionEdit(1L), "Undo");
        modes = slots.stream().map(slot -> serverMenu.getDankInventory().getExtractionMode(slot).protocolId()).toList();
        amounts = slots.stream().map(slot -> serverMenu.getDankInventory().getCustomExtractionAmount(slot)).toList();
        clientMenu.acceptExtractionSettings(slots, modes, amounts, List.of(0));
        helper.assertValueEqual(clientMenu.getDankInventory().getExtractionMode(0), ItemExtractionMode.KEEP_1, "Undo is synced too");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void docked_null_contents_hold_still_when_dock_animation_is_off(GameTestHelper helper) {
        long millis = 5_000L;
        helper.assertValueEqual(dev.deepdaddyttv.deepnullreforged.client.render.ContainedSpin.degrees(
                net.minecraft.world.item.ItemDisplayContext.NONE, millis, false), 0.0F, "Docked contents don't spin with animation off");
        helper.assertTrue(dev.deepdaddyttv.deepnullreforged.client.render.ContainedSpin.degrees(
                net.minecraft.world.item.ItemDisplayContext.NONE, millis, true) > 0.0F, "Docked contents spin with animation on");
        helper.assertTrue(dev.deepdaddyttv.deepnullreforged.client.render.ContainedSpin.degrees(
                net.minecraft.world.item.ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, millis, false) > 0.0F, "A held Null keeps spinning");
        float first = dev.deepdaddyttv.deepnullreforged.client.render.ContainedSpin.dockedNullDegrees(1_000L, true);
        float later = dev.deepdaddyttv.deepnullreforged.client.render.ContainedSpin.dockedNullDegrees(2_000L, true);
        helper.assertTrue(later > first, "A docked Null turns steadily with animation on");
        helper.assertValueEqual(dev.deepdaddyttv.deepnullreforged.client.render.ContainedSpin.dockedNullDegrees(2_000L, false),
                dev.deepdaddyttv.deepnullreforged.client.render.ContainedSpin.dockedNullDegrees(9_000L, false), "and holds still with it off");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dock_screen_shift_click_and_hotbar_swap_leave_the_keep_amount(GameTestHelper helper) {
        BlockPos relativePos = new BlockPos(1, 1, 1);
        helper.setBlock(relativePos, ModBlocks.DEEP_NULL_DOCK.get());
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(relativePos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        DeepNullInventory dockInventory = dock.createInventory();
        dockInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
        dockInventory.setExtractionMode(0, ItemExtractionMode.KEEP_16);
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();

        DeepNullMenu dockMenu = DeepNullMenu.forDock(1, player.getInventory(), dock);
        dockMenu.quickMoveStack(player, 0);
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 16, "Shift-click from the dock screen leaves Keep 16");
        helper.assertValueEqual(player.getInventory().countItem(Items.COBBLESTONE), 24, "The player gets only the extra 24");

        player.getInventory().setItem(0, new ItemStack(Items.DIRT, 5));
        dockMenu.clicked(0, 0, ContainerInput.SWAP, player);
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 16, "A hotbar swap can't take the kept items");
        helper.assertValueEqual(player.getInventory().getItem(0).getCount(), 5, "The hotbar item stays put");

        dockMenu.clicked(0, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(dockMenu.getCarried().isEmpty(), "Picking up from a slot at its keep amount takes nothing");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void number_key_swap_on_a_docked_null_keeps_the_keep_amount(GameTestHelper helper) {
        BlockPos relativePos = new BlockPos(1, 1, 1);
        helper.setBlock(relativePos, ModBlocks.DEEP_NULL_DOCK.get());
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(relativePos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        DeepNullInventory dockInventory = dock.createInventory();
        dockInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
        dockInventory.setExtractionMode(0, ItemExtractionMode.KEEP_16);
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        DeepNullMenu dockMenu = DeepNullMenu.forDock(1, player.getInventory(), dock);

        player.getInventory().setItem(0, new ItemStack(Items.DIRT, 5));
        dockMenu.clicked(0, 0, ContainerInput.SWAP, player);
        helper.assertValueEqual(player.getInventory().getItem(0).getCount(), 24, "Key 1 gives the cobblestone past Keep 16");
        helper.assertTrue(player.getInventory().getItem(0).is(Items.COBBLESTONE), "The hotbar now holds the cobblestone");
        DeepNullInventory after = dock.createInventory();
        helper.assertValueEqual(after.getStackInSlot(0).getCount(), 16, "The slot keeps 16");
        helper.assertTrue(after.containsMatchingStack(new ItemStack(Items.DIRT)), "The dirt went into the Null");

        dockMenu.clicked(0, 1, ContainerInput.SWAP, player);
        helper.assertTrue(player.getInventory().getItem(1).isEmpty(), "Nothing past the keep amount is left to take");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void offhand_upgrade_installs_into_the_held_null(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        // The mock player starts in creative, which never uses up the upgrade.
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        ItemStack heldNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        player.setItemInHand(InteractionHand.MAIN_HAND, heldNull);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.FILTER_UPGRADE.get(), 2));
        player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        DeepNullInventory installed = new DeepNullInventory(DeepNullTier.EMERALD, player.getMainHandItem(), helper.getLevel().registryAccess(), null);
        helper.assertTrue(installed.hasUpgrade(DeepNullUpgradeType.FILTER), "Right-click installs the off-hand upgrade");
        helper.assertValueEqual(player.getOffhandItem().getCount(), 1, "One upgrade is used");

        player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        helper.assertValueEqual(player.getOffhandItem().getCount(), 1, "A slot that already has one takes no second upgrade");

        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.SPONGE_UPGRADE.get()));
        helper.assertTrue(player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND).consumesAction(),
                "An invalid upgrade uses up the click, so the Null screen doesn't open");
        helper.assertValueEqual(player.getOffhandItem().getCount(), 1, "An upgrade the Upgrades screen would refuse is not installed");
        helper.assertTrue(player.containerMenu == player.inventoryMenu, "No screen opens");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dock_crouch_click_with_an_upgrade_installs_it(GameTestHelper helper) {
        BlockPos relativePos = new BlockPos(1, 1, 1);
        helper.setBlock(relativePos, ModBlocks.DEEP_NULL_DOCK.get());
        BlockPos pos = helper.absolutePos(relativePos);
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(pos);
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        // The mock player starts in creative, which never uses up the upgrade.
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        ItemStack upgrade = new ItemStack(ModItems.FILTER_UPGRADE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, upgrade);
        player.setShiftKeyDown(true);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        try {
            player.gameMode.useItemOn(player, helper.getLevel(), upgrade, InteractionHand.MAIN_HAND, hit);
            helper.assertTrue(dock.hasStoredDeepNull(), "An upgrade does not take the Null out");
            helper.assertTrue(new DeepNullInventory(DeepNullTier.EMERALD, dock.getStoredDeepNull(), helper.getLevel().registryAccess(), null)
                    .hasUpgrade(DeepNullUpgradeType.FILTER), "The docked Null gets the upgrade");
            helper.assertTrue(player.getMainHandItem().isEmpty(), "The upgrade is used");

            ItemStack head = new ItemStack(Items.CREEPER_HEAD);
            player.setItemInHand(InteractionHand.MAIN_HAND, head);
            player.gameMode.useItemOn(player, helper.getLevel(), head, InteractionHand.MAIN_HAND, hit);
            helper.assertFalse(dock.hasStoredDeepNull(), "Any other item still takes the Null out");
        } finally {
            player.setShiftKeyDown(false);
        }
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dock_outline_follows_the_model(GameTestHelper helper) {
        BlockPos relativePos = new BlockPos(1, 1, 1);
        helper.setBlock(relativePos, ModBlocks.DEEP_NULL_DOCK.get());
        BlockPos pos = helper.absolutePos(relativePos);
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(pos);
        var state = helper.getLevel().getBlockState(pos);
        var empty = state.getShape(helper.getLevel(), pos);
        helper.assertValueEqual(empty.max(Direction.Axis.Y), 5.5D / 16.0D, "An empty dock's corner posts are 5.5 px tall");
        helper.assertTrue(containsPixel(empty, 1, 3, 1), "The corner posts are inside the outline");
        helper.assertFalse(containsPixel(empty, 8, 4, 1), "No outline over the open deck between the posts");
        helper.assertTrue(containsPixel(empty, 8, 2, 8), "The cradle is inside the outline");

        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        var filled = state.getShape(helper.getLevel(), pos);
        helper.assertValueEqual(filled.max(Direction.Axis.Y), 11.68D / 16.0D, "The docked Null outline is the 8 px cube, topping out at 11.68 px");
        helper.assertFalse(containsPixel(filled, 3, 8, 8), "The outline stays inside the spinning cube");
        helper.assertTrue(containsPixel(filled, 8, 8, 8), "The docked Null is inside the outline");
        helper.assertFalse(containsPixel(filled, 1, 10, 1), "No overhanging outline past the Null");
        helper.assertFalse(containsPixel(filled, 2, 8, 2), "The corners around the spinning Null stay open for clicks");
        helper.assertFalse(containsPixel(filled, 13, 8, 13), "The corners around the spinning Null stay open for clicks");
        helper.assertFalse(containsPixel(filled, 2, 8, 8), "The outline no longer reaches past the cube mid-spin");
        helper.assertFalse(state.getCollisionShape(helper.getLevel(), pos).isEmpty(), "The dock still has collision");

        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        player.setShiftKeyDown(true);
        ItemStack head = new ItemStack(Items.CREEPER_HEAD);
        player.setItemInHand(InteractionHand.MAIN_HAND, head);
        try {
            player.gameMode.useItemOn(player, helper.getLevel(), head, InteractionHand.MAIN_HAND, hit);
            helper.assertFalse(dock.hasStoredDeepNull(), "Crouch-click still takes the Null out");
        } finally {
            player.setShiftKeyDown(false);
        }
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dock_goes_on_walls_and_ceilings_and_its_outline_turns_with_it(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();

        // A wall: click the north face of a stone block, like hanging a button.
        BlockPos wallRel = new BlockPos(2, 2, 2);
        helper.setBlock(wallRel, Blocks.STONE);
        BlockPos wall = helper.absolutePos(wallRel);
        ItemStack dockItem = new ItemStack(ModBlocks.DEEP_NULL_DOCK.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, dockItem);
        player.gameMode.useItemOn(player, helper.getLevel(), dockItem, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(wall).relative(Direction.NORTH, 0.5D), Direction.NORTH, wall, false));
        BlockPos wallDock = wall.north();
        var wallState = helper.getLevel().getBlockState(wallDock);
        helper.assertTrue(wallState.is(ModBlocks.DEEP_NULL_DOCK.get()), "The dock hangs on the wall");
        helper.assertValueEqual(wallState.getValue(DeepNullDockBlock.FACING), Direction.NORTH, "A wall dock points out of the wall");
        var wallEmpty = wallState.getShape(helper.getLevel(), wallDock);
        helper.assertTrue(containsPixel(wallEmpty, 8, 8, 15), "The base plate sits against the wall");
        helper.assertFalse(containsPixel(wallEmpty, 8, 8, 8), "An empty wall dock is only 3 px deep");

        // Dock a Null on it through a real click on the cradle.
        ItemStack deepNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        player.setItemInHand(InteractionHand.MAIN_HAND, deepNull);
        BlockHitResult wallHit = new BlockHitResult(Vec3.atCenterOf(wallDock), Direction.NORTH, wallDock, false);
        player.gameMode.useItemOn(player, helper.getLevel(), deepNull, InteractionHand.MAIN_HAND, wallHit);
        DeepNullDockBlockEntity wallDockEntity = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(wallDock);
        helper.assertTrue(wallDockEntity.hasStoredDeepNull(), "A Null docks on a wall dock");
        var wallFilled = wallState.getShape(helper.getLevel(), wallDock);
        helper.assertTrue(containsPixel(wallFilled, 8, 8, 5), "The docked Null sticks out of the wall");
        helper.assertFalse(containsPixel(wallFilled, 8, 8, 3), "The outline stops where the Null does");
        helper.assertFalse(containsPixel(wallFilled, 2, 2, 8), "The corners stay open on a wall too");

        // A ceiling: click the underside of a stone block.
        BlockPos roofRel = new BlockPos(5, 4, 5);
        helper.setBlock(roofRel, Blocks.STONE);
        BlockPos roof = helper.absolutePos(roofRel);
        dockItem = new ItemStack(ModBlocks.DEEP_NULL_DOCK.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, dockItem);
        player.gameMode.useItemOn(player, helper.getLevel(), dockItem, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(roof).relative(Direction.DOWN, 0.5D), Direction.DOWN, roof, false));
        BlockPos roofDock = roof.below();
        var roofState = helper.getLevel().getBlockState(roofDock);
        helper.assertTrue(roofState.is(ModBlocks.DEEP_NULL_DOCK.get()), "The dock hangs upside down");
        helper.assertValueEqual(roofState.getValue(DeepNullDockBlock.FACING), Direction.DOWN, "A ceiling dock points down");
        DeepNullDockBlockEntity roofDockEntity = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(roofDock);
        roofDockEntity.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        var roofFilled = roofState.getShape(helper.getLevel(), roofDock);
        helper.assertValueEqual(roofFilled.max(Direction.Axis.Y), 1.0D, "The base plate is on the ceiling");
        helper.assertValueEqual(roofFilled.min(Direction.Axis.Y), 4.32D / 16.0D, "The Null cube hangs 11.68 px down");

        // Crouch-click with an item still takes the Null off the wall dock.
        player.setShiftKeyDown(true);
        ItemStack head = new ItemStack(Items.CREEPER_HEAD);
        player.setItemInHand(InteractionHand.MAIN_HAND, head);
        try {
            player.gameMode.useItemOn(player, helper.getLevel(), head, InteractionHand.MAIN_HAND, wallHit);
            helper.assertFalse(wallDockEntity.hasStoredDeepNull(), "Crouch-click takes the Null off a wall dock");
        } finally {
            player.setShiftKeyDown(false);
        }
        helper.succeed();
    }

    private static boolean containsPixel(net.minecraft.world.phys.shapes.VoxelShape shape, int x, int y, int z) {
        double px = (x + 0.5D) / 16.0D;
        double py = (y + 0.5D) / 16.0D;
        double pz = (z + 0.5D) / 16.0D;
        return shape.toAabbs().stream().anyMatch(box -> box.contains(px, py, pz));
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dock_crouch_click_with_an_ender_upgrade_still_links_the_channel(GameTestHelper helper) {
        BlockPos relativePos = new BlockPos(1, 1, 1);
        helper.setBlock(relativePos, ModBlocks.DEEP_NULL_DOCK.get());
        BlockPos pos = helper.absolutePos(relativePos);
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(pos);
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        ItemStack card = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        player.setItemInHand(InteractionHand.MAIN_HAND, card);
        player.setShiftKeyDown(true);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        try {
            // Through the real interaction path, not useOn directly.
            player.gameMode.useItemOn(player, helper.getLevel(), card, InteractionHand.MAIN_HAND, hit);
            helper.assertTrue(dock.hasStoredDeepNull(), "The Null stays docked");
            helper.assertTrue(EnderUpgradeItem.getChannel(player.getMainHandItem()) != null, "The card is linked to a channel");
        } finally {
            player.setShiftKeyDown(false);
        }
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void installed_linked_ender_card_keeps_its_channel(GameTestHelper helper) {
        BlockPos relativePos = new BlockPos(1, 1, 1);
        helper.setBlock(relativePos, ModBlocks.DEEP_NULL_DOCK.get());
        BlockPos pos = helper.absolutePos(relativePos);
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(pos);
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.LAPIS));
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.getInventory().clearContent();
        ItemStack card = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        player.setItemInHand(InteractionHand.MAIN_HAND, card);
        player.setShiftKeyDown(true);
        try {
            player.gameMode.useItemOn(player, helper.getLevel(), card, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        } finally {
            player.setShiftKeyDown(false);
        }
        ItemStack linked = player.getMainHandItem().copy();
        java.util.UUID channel = EnderUpgradeItem.getChannel(linked);
        helper.assertTrue(channel != null, "The card is linked");

        // Through the upgrade handler (the upgrade screen).
        ItemStack screenNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.LAPIS);
        DeepNullInventory screenInventory = new DeepNullInventory(DeepNullTier.LAPIS, screenNull, helper.getLevel().registryAccess(), null);
        screenInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENDER.slot(), linked.copy());
        ItemStack installed = new DeepNullInventory(DeepNullTier.LAPIS, screenNull, helper.getLevel().registryAccess(), null)
                .getUpgradeHandler().getStackInSlot(DeepNullUpgradeType.ENDER.slot());
        helper.assertValueEqual(EnderUpgradeItem.getChannel(installed), channel, "A card installed from the upgrade screen keeps its channel");

        // Off-hand quick install.
        ItemStack heldNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.LAPIS);
        player.setItemInHand(InteractionHand.MAIN_HAND, heldNull);
        player.setItemInHand(InteractionHand.OFF_HAND, linked.copy());
        player.gameMode.useItem(player, helper.getLevel(), heldNull, InteractionHand.MAIN_HAND);
        ItemStack held = player.getMainHandItem();
        ItemStack offhandInstalled = new DeepNullInventory(DeepNullTier.LAPIS, held, helper.getLevel().registryAccess(), null)
                .getUpgradeHandler().getStackInSlot(DeepNullUpgradeType.ENDER.slot());
        helper.assertTrue(!offhandInstalled.isEmpty(), "The off-hand card is installed");
        helper.assertValueEqual(EnderUpgradeItem.getChannel(offhandInstalled), channel, "A card installed from the off-hand keeps its channel");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dock_crouch_click_with_item_in_hand_takes_the_docked_null(GameTestHelper helper) {
        BlockPos relativePos = new BlockPos(1, 1, 1);
        helper.setBlock(relativePos, ModBlocks.DEEP_NULL_DOCK.get());
        BlockPos pos = helper.absolutePos(relativePos);
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(pos);
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        ItemStack head = new ItemStack(Items.CREEPER_HEAD);
        player.setItemInHand(InteractionHand.MAIN_HAND, head);
        player.setShiftKeyDown(true);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        try {
            // Goes through the real interaction path, which skips block use when sneaking with an item.
            helper.assertTrue(player.gameMode.useItemOn(player, helper.getLevel(), head,
                    InteractionHand.MAIN_HAND, hit).consumesAction(), "Crouch click with an item must reach the dock");
            helper.assertFalse(dock.hasStoredDeepNull(), "The docked Null comes out");
            helper.assertTrue(helper.getLevel().getBlockState(pos.above()).isAir(), "The held creeper head is not placed");
            helper.assertTrue(player.getMainHandItem().is(Items.CREEPER_HEAD), "The creeper head stays in hand");
            boolean gotNull = false;
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                gotNull |= player.getInventory().getItem(slot).getItem() instanceof DeepNullItem;
            }
            helper.assertTrue(gotNull, "The player gets the Null");
        } finally {
            player.setShiftKeyDown(false);
        }
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dock_empty_hand_crouch_click_preserves_docked_null(GameTestHelper helper) {
        assertDockEmptyHandToggle(helper, true);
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
            boolean consumed = player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY,
                    InteractionHand.MAIN_HAND, hit).consumesAction();
            helper.assertValueEqual(consumed, filled, "Crouch empty-hand click acts only on a filled dock");
            helper.assertFalse(dock.hasStoredDeepNull(), "Crouch empty-hand click takes the docked Null back");
            helper.assertValueEqual(player.getInventory().isEmpty(), !filled, "The docked Null goes to the player");
            helper.assertFalse(dock.isAutoExportEnabled(), "Crouch click no longer changes what the sides push");
        } finally {
            player.setShiftKeyDown(false);
        }
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dock_automation_extracts_default_keep_one_fully_but_respects_explicit_keep_amounts(GameTestHelper helper) {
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

        IItemHandler dockHandler = dock.getAutomationHandler(null);
        helper.assertFalse(dock.isAutoExportEnabled(), "Auto-Export is off by default");
        // Auto-Export is the dock pushing out on its own; pulling works either way.
        ItemStack keepOneExtracted = dockHandler.extractItem(0, 64, false);
        helper.assertValueEqual(keepOneExtracted.getCount(), 19, "Dock automation respects a default Keep 1 slot");
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 1, "Keep 1 leaves one item behind");
        helper.assertTrue(dockHandler.extractItem(0, 64, false).isEmpty(), "Nothing more comes out of a Keep 1 slot holding one");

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

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 160)
    public void hopper_pulls_from_a_dock_with_auto_export_off_and_respects_extraction_settings(GameTestHelper helper) {
        BlockPos dockPos = new BlockPos(1, 2, 1);
        BlockPos hopperPos = new BlockPos(1, 1, 1);
        helper.setBlock(hopperPos, Blocks.HOPPER);
        helper.setBlock(dockPos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(dockPos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        DeepNullInventory docked = dock.createInventory();
        docked.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 4));
        docked.setStackInSlot(1, new ItemStack(Items.DIRT, 3));
        docked.setStackInSlot(2, new ItemStack(Items.SAND, 2));
        docked.setExtractionMode(2, ItemExtractionMode.KEEP_ALL);
        // Auto-Export stays off: a hopper pulling from the dock doesn't need it.
        helper.assertFalse(dock.isAutoExportEnabled(), "Auto-Export is off");

        helper.runAfterDelay(120, () -> {
            DeepNullInventory after = dock.createInventory();
            helper.assertValueEqual(after.getStackInSlot(0).getCount(), 1, "Keep 1 leaves one cobblestone in the docked Null");
            helper.assertValueEqual(after.getStackInSlot(1).getCount(), 1, "Keep 1 leaves one dirt in the docked Null");
            helper.assertValueEqual(after.getStackInSlot(2).getCount(), 2, "Keep All gives the hopper nothing");
            helper.assertContainerContains(hopperPos, Items.COBBLESTONE);
            helper.assertContainerContains(hopperPos, Items.DIRT);
            helper.succeed();
        });
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void compression_still_converts_when_output_fits(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.GOLD);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ADVANCED_COMPRESSION.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ADVANCED_COMPRESSION));
        inventory.setStackInSlot(0, new ItemStack(Items.IRON_BLOCK));
        helper.assertTrue(inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 9), true).isEmpty(),
                "Compression simulation should accept a complete craft");
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 1, "Simulation must not create output");
        helper.assertTrue(inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 9), false).isEmpty(),
                "Compression should still consume all nine ingots");
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 2, "Compression must produce exactly one additional block");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void full_compression_output_does_not_block_raw_item_reinsertion(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.GOLD);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.BASIC_COMPRESSION.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.BASIC_COMPRESSION));
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ADVANCED_COMPRESSION.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ADVANCED_COMPRESSION));
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            inventory.setStackInSlot(slot, new ItemStack(Items.IRON_BLOCK, inventory.getSlotLimit(slot)));
        }
        inventory.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 64));
        helper.assertTrue(inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), true).isEmpty(),
                "A full compression destination must not reject raw ingots with room to stack");
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 64, "Simulation must not insert anything");
        helper.assertTrue(inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), false).isEmpty(),
                "Manual reinsertion must fall back to the existing raw stack");
        helper.assertTrue(inventory.insertPickedUpIntoMatchingSlots(new ItemStack(Items.IRON_INGOT, 64), false).isEmpty(),
                "Pickup must fall back to the existing raw stack");
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 192, "Both inserts must be conserved");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void mining_filled_dock_preserves_null_contents_and_generator_buffer(GameTestHelper helper) {
        // Wait for the force-loaded chunks so the drops are visible to the entity lookup even at a chunk edge.
        DeepNullGameTestSupport.forceLoadAround(helper);
        // Mine, then poll for the drops: at a chunk edge they can land in the next chunk a tick later.
        Object[] mined = new Object[2];
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> mineFilledDock(helper, mined))
                .thenWaitUntil(() -> assertMinedDockDrops(helper, (ItemStack) mined[0], (DeepNullDockBlockEntity) mined[1]))
                .thenSucceed();
    }

    private static void mineFilledDock(GameTestHelper helper, Object[] mined) {
        BlockPos relativeDockPos = new BlockPos(1, 1, 1);
        BlockPos absoluteDockPos = helper.absolutePos(relativeDockPos);
        helper.setBlock(relativeDockPos, ModBlocks.DEEP_NULL_DOCK.get());
        if (!(helper.getLevel().getBlockEntity(absoluteDockPos) instanceof DeepNullDockBlockEntity dock)) {
            helper.fail("Expected DeepNull Dock block entity at " + relativeDockPos);
            return;
        }

        ItemStack storedNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        DeepNullInventory storedInventory = new DeepNullInventory(DeepNullTier.EMERALD, storedNull, helper.getLevel().registryAccess(), null);
        ItemStack namedDiamonds = new ItemStack(Items.DIAMOND, 1_307);
        namedDiamonds.set(DataComponents.CUSTOM_NAME, Component.literal("Dock-preserved diamonds"));
        storedInventory.setStackInSlot(0, namedDiamonds);
        storedInventory.setSelectedSlot(0);

        BlockPos relativeLinkedDockPos = new BlockPos(4, 1, 1);
        BlockPos preservedLinkPos = helper.absolutePos(relativeLinkedDockPos);
        helper.setBlock(relativeLinkedDockPos, ModBlocks.DEEP_NULL_DOCK.get());
        if (!(helper.getLevel().getBlockEntity(preservedLinkPos) instanceof DeepNullDockBlockEntity linkedDock)) {
            helper.fail("Expected linked DeepNull Dock block entity at " + relativeLinkedDockPos);
            return;
        }
        linkedDock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));

        ItemStack enderUpgrade = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        EnderUpgradeItem.setLink(enderUpgrade, helper.getLevel().dimension(), preservedLinkPos, false, DeepNullTier.EMERALD);
        storedInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENDER.slot(), enderUpgrade);
        dock.restoreState(new DeepNullDockBlockEntity.DockState(storedNull, new ItemStack(Items.COBBLESTONE, 20)));
        dock.setAutoExportEnabled(false);
        ItemStack expectedNull = dock.getStoredDeepNull().copy();

        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        helper.assertTrue(helper.getLevel().destroyBlock(absoluteDockPos, true, player, 512), "Survival mining should remove the filled dock");
        mined[0] = expectedNull;
        mined[1] = linkedDock;
    }

    private static void assertMinedDockDrops(GameTestHelper helper, ItemStack expectedNull, DeepNullDockBlockEntity linkedDock) {
        List<ItemEntity> drops = helper.getEntities(EntityTypes.ITEM, new BlockPos(1, 1, 1), 3.0D);
        List<ItemEntity> nullDrops = drops.stream().filter(entity -> entity.getItem().getItem() instanceof DeepNullItem).toList();
        helper.assertValueEqual(nullDrops.size(), 1, "A mined filled dock must drop exactly one stored Null");
        helper.assertTrue(ItemStack.isSameItemSameComponents(nullDrops.getFirst().getItem(), expectedNull), "The dropped Null must preserve all stored data and components");
        helper.assertValueEqual(droppedItemCount(drops, ModBlocks.DEEP_NULL_DOCK.get().asItem()), 1, "The dock block must drop exactly once");
        helper.assertValueEqual(droppedItemCount(drops, Items.COBBLESTONE), 20, "The generator buffer must be preserved without duplication");

        DeepNullInventory droppedInventory = new DeepNullInventory(DeepNullTier.EMERALD, nullDrops.getFirst().getItem(), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(droppedInventory.getStackInSlot(0).getCount(), 1_307, "The dropped Null must preserve its large stored count");
        helper.assertValueEqual(droppedInventory.getStackInSlot(0).get(DataComponents.CUSTOM_NAME), Component.literal("Dock-preserved diamonds"), "The dropped Null must preserve stored item components");
        helper.assertValueEqual(droppedInventory.getSelectedSlot(), 0, "The dropped Null must preserve its selected slot");
        java.util.UUID preservedChannel = EnderUpgradeItem.getChannel(droppedInventory.getUpgradeHandler().getStackInSlot(DeepNullUpgradeType.ENDER.slot()));
        helper.assertTrue(preservedChannel != null && preservedChannel.equals(linkedDock.createInventory().getEnderChannelId()), "The dropped Null must preserve its Ender channel");
    }

    /** A Gold DeepNull with Advanced Compression: 64 raw ingots, then full block slots with room for one more block. */
    private static DeepNullInventory nearlyFullCompressionNull(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.GOLD);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ADVANCED_COMPRESSION.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ADVANCED_COMPRESSION));
        for (int slot = 1; slot < inventory.getSlots(); slot++) {
            inventory.setStackInSlot(slot, new ItemStack(Items.IRON_BLOCK, inventory.getSlotLimit(slot) - (slot == 1 ? 1 : 0)));
        }
        inventory.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 64));
        return inventory;
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void partly_blocked_compression_stores_the_leftover_raw_items(GameTestHelper helper) {
        java.util.Map<String, java.util.function.BiFunction<DeepNullInventory, Boolean, ItemStack>> inserts = java.util.Map.of(
                "manual", (inventory, simulate) -> inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), simulate),
                "matching", (inventory, simulate) -> inventory.insertIntoMatchingSlots(new ItemStack(Items.IRON_INGOT, 64), simulate),
                "pickup", (inventory, simulate) -> inventory.insertPickedUpIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), simulate),
                "matching pickup", (inventory, simulate) -> inventory.insertPickedUpIntoMatchingSlots(new ItemStack(Items.IRON_INGOT, 64), simulate));
        inserts.forEach((name, insert) -> {
            DeepNullInventory inventory = nearlyFullCompressionNull(helper);
            helper.assertTrue(insert.apply(inventory, true).isEmpty(), name + ": the simulation accepts the whole stack");
            helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 64, name + ": the simulation changes nothing");
            helper.assertTrue(insert.apply(inventory, false).isEmpty(), name + ": the whole stack is accepted");
            helper.assertValueEqual(inventory.getStackInSlot(1).getCount(), inventory.getSlotLimit(1), name + ": nine ingots fill the last block space");
            helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 64 + 55, name + ": the other 55 ingots are stored raw");
        });

        // Raw items short of room too: only what fits is taken, and the simulation agrees with the insert.
        DeepNullInventory tight = nearlyFullCompressionNull(helper);
        tight.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, tight.getSlotLimit(0) - 10));
        ItemStack simulated = tight.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), true);
        ItemStack inserted = tight.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), false);
        helper.assertValueEqual(simulated.getCount(), 45, "Nine ingots compress, ten fit raw, 45 are left over (simulated)");
        helper.assertValueEqual(inserted.getCount(), 45, "Nine ingots compress, ten fit raw, 45 are left over");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void ingots_short_of_a_block_stay_in_the_null(GameTestHelper helper) {
        java.util.Map<String, java.util.function.BiFunction<DeepNullInventory, Boolean, ItemStack>> inserts = java.util.Map.of(
                "manual", (inventory, simulate) -> inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), simulate),
                "matching", (inventory, simulate) -> inventory.insertIntoMatchingSlots(new ItemStack(Items.IRON_INGOT, 64), simulate),
                "pickup", (inventory, simulate) -> inventory.insertPickedUpIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), simulate),
                "matching pickup", (inventory, simulate) -> inventory.insertPickedUpIntoMatchingSlots(new ItemStack(Items.IRON_INGOT, 64), simulate));
        inserts.forEach((name, insert) -> {
            // 64 ingots make seven blocks and leave one ingot, which joins the ingots already stored.
            DeepNullInventory stored = compressionNull(helper, 64);
            helper.assertTrue(insert.apply(stored, true).isEmpty(), name + ": the simulation accepts the whole stack");
            helper.assertValueEqual(stored.getStackInSlot(0).getCount(), 64, name + ": the simulation stores no ingots");
            helper.assertValueEqual(stored.getStackInSlot(1).getCount(), 1, name + ": the simulation makes no blocks");
            helper.assertTrue(insert.apply(stored, false).isEmpty(), name + ": the whole stack is accepted");
            helper.assertValueEqual(stored.getStackInSlot(1).getCount(), 8, name + ": seven blocks are made");
            helper.assertValueEqual(stored.getStackInSlot(0).getCount(), 65, name + ": the odd ingot is stored");

            // No room for the odd ingot: it is handed back, and the simulation says so too.
            DeepNullInventory full = compressionNull(helper, 0);
            for (int slot = 0; slot < full.getSlots(); slot++) {
                if (slot != 1) {
                    full.setStackInSlot(slot, new ItemStack(slot == 0 ? Items.IRON_INGOT : Items.DIRT, full.getSlotLimit(slot)));
                }
            }
            helper.assertValueEqual(insert.apply(full, true).getCount(), 1, name + ": a full Null hands the odd ingot back (simulated)");
            ItemStack back = insert.apply(full, false);
            helper.assertTrue(back.is(Items.IRON_INGOT) && back.getCount() == 1, name + ": a full Null hands the odd ingot back");
            helper.assertValueEqual(full.getStackInSlot(1).getCount(), 8, name + ": the blocks are still made");
        });

        // With no ingots stored, an insert that may start a new slot does so; one that only fills matching slots doesn't.
        DeepNullInventory fresh = compressionNull(helper, 0);
        helper.assertTrue(fresh.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 10), false).isEmpty(), "The odd ingot takes an empty slot");
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(fresh, Items.IRON_INGOT), 1, "One ingot is stored");
        DeepNullInventory matching = compressionNull(helper, 0);
        helper.assertValueEqual(matching.insertPickedUpIntoMatchingSlots(new ItemStack(Items.IRON_INGOT, 10), false).getCount(), 1, "A matching-only insert starts no new slot");
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(matching, Items.IRON_INGOT), 0, "No ingot is stored");
        helper.succeed();
    }

    /** A Gold DeepNull with Advanced Compression, {@code ingots} iron ingots in slot 0 and one iron block in slot 1. */
    private static DeepNullInventory compressionNull(GameTestHelper helper, int ingots) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.GOLD);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ADVANCED_COMPRESSION.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ADVANCED_COMPRESSION));
        if (ingots > 0) {
            inventory.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, ingots));
        }
        inventory.setStackInSlot(1, new ItemStack(Items.IRON_BLOCK));
        return inventory;
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void a_recipe_making_several_items_only_stores_whole_crafts(GameTestHelper helper) {
        // 4 stone make 4 stone bricks. Sixteen stone want 16 bricks; only whole crafts that fit may be made.
        for (int room : new int[]{0, 3, 6, 11, 16}) {
            DeepNullInventory inventory = nullWithRoomFor(helper, DeepNullUpgradeType.BASIC_COMPRESSION, Items.STONE, Items.STONE_BRICKS, room);
            int bricks = inventory.getStackInSlot(1).getCount();
            int crafted = room / 4 * 4;
            helper.assertTrue(inventory.insertPickedUpIntoMatchingSlots(new ItemStack(Items.STONE, 16), true).isEmpty(), "Room for " + room + ": the simulation takes all the stone");
            helper.assertTrue(inventory.insertPickedUpIntoMatchingSlots(new ItemStack(Items.STONE, 16), false).isEmpty(), "Room for " + room + ": all the stone is taken");
            helper.assertValueEqual(inventory.getStackInSlot(1).getCount() - bricks, crafted, "Bricks made with room for " + room);
            helper.assertValueEqual(inventory.getStackInSlot(0).getCount() - 64, 16 - crafted, "Stone stored raw with room for " + room);
        }

        // No vanilla smelting recipe makes several items, so a stick makes three glass for this check.
        withSmeltingRecipe(helper, Items.STICK, Items.GLASS, 3, () -> {
            for (int room : new int[]{0, 2, 7, 12}) {
                DeepNullInventory inventory = nullWithRoomFor(helper, DeepNullUpgradeType.AUTO_SMELTING, Items.STICK, Items.GLASS, room);
                int glass = inventory.getStackInSlot(1).getCount();
                int smelted = room / 3;
                helper.assertTrue(inventory.insertPickedUpIntoMatchingSlots(new ItemStack(Items.STICK, 4), true).isEmpty(), "Room for " + room + ": the simulation takes all the sticks");
                helper.assertTrue(inventory.insertPickedUpIntoMatchingSlots(new ItemStack(Items.STICK, 4), false).isEmpty(), "Room for " + room + ": all the sticks are taken");
                helper.assertValueEqual(inventory.getStackInSlot(1).getCount() - glass, smelted * 3, "Glass made with room for " + room);
                helper.assertValueEqual(inventory.getStackInSlot(0).getCount() - 64, 4 - smelted, "Sticks stored raw with room for " + room);
            }
        });
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void blocked_auto_smelting_stores_the_raw_items(GameTestHelper helper) {
        java.util.Map<String, java.util.function.BiFunction<DeepNullInventory, Boolean, ItemStack>> pickups = java.util.Map.of(
                "pickup", (inventory, simulate) -> inventory.insertPickedUpIntoFirstAvailableSlot(new ItemStack(Items.RAW_IRON, 64), simulate),
                "matching pickup", (inventory, simulate) -> inventory.insertPickedUpIntoMatchingSlots(new ItemStack(Items.RAW_IRON, 64), simulate));
        pickups.forEach((name, pickup) -> {
            for (boolean compressing : new boolean[]{false, true}) {
                for (int room : new int[]{0, 5, 64}) {
                    String label = name + ", room for " + room + (compressing ? ", compressing" : "") + ": ";
                    DeepNullInventory inventory = nullWithRoomFor(helper, DeepNullUpgradeType.AUTO_SMELTING, Items.RAW_IRON, Items.IRON_INGOT, room);
                    if (compressing) {
                        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ADVANCED_COMPRESSION.slot(),
                                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ADVANCED_COMPRESSION));
                    }
                    int ingots = inventory.getStackInSlot(1).getCount();
                    helper.assertTrue(pickup.apply(inventory, true).isEmpty(), label + "the simulation accepts the whole stack");
                    helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 64, label + "the simulation stores nothing raw");
                    helper.assertValueEqual(inventory.getStackInSlot(1).getCount(), ingots, label + "the simulation smelts nothing");
                    helper.assertTrue(pickup.apply(inventory, false).isEmpty(), label + "the whole stack is accepted");
                    helper.assertValueEqual(inventory.getStackInSlot(1).getCount() - ingots, room, label + "ingots smelted");
                    helper.assertValueEqual(inventory.getStackInSlot(0).getCount() - 64, 64 - room, label + "raw iron stored");
                }
            }

            // Raw items short of room too: only what fits is taken, and the simulation agrees with the insert.
            DeepNullInventory tight = nullWithRoomFor(helper, DeepNullUpgradeType.AUTO_SMELTING, Items.RAW_IRON, Items.IRON_INGOT, 5);
            tight.setStackInSlot(0, new ItemStack(Items.RAW_IRON, tight.getSlotLimit(0) - 10));
            helper.assertValueEqual(pickup.apply(tight, true).getCount(), 49, name + ": five smelt, ten fit raw, 49 are left over (simulated)");
            helper.assertValueEqual(pickup.apply(tight, false).getCount(), 49, name + ": five smelt, ten fit raw, 49 are left over");
        });

        // No slot holds or can take raw iron: what doesn't smelt is handed back.
        DeepNullInventory lastSlot = nullWithRoomFor(helper, DeepNullUpgradeType.AUTO_SMELTING, Items.IRON_INGOT, Items.DIRT, 0);
        lastSlot.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, lastSlot.getSlotLimit(0)));
        lastSlot.setStackInSlot(1, new ItemStack(Items.IRON_INGOT, lastSlot.getSlotLimit(1) - 3));
        helper.assertValueEqual(lastSlot.insertPickedUpIntoFirstAvailableSlot(new ItemStack(Items.RAW_IRON, 8), true).getCount(), 5, "No raw slot: five are left over (simulated)");
        helper.assertValueEqual(lastSlot.insertPickedUpIntoFirstAvailableSlot(new ItemStack(Items.RAW_IRON, 8), false).getCount(), 5, "No raw slot: five are left over");
        helper.succeed();
    }

    /** Empty slots free: what no longer fits the output's slot stays raw instead of starting a second output slot. */
    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 400)
    public void converted_pickups_never_start_a_second_output_slot(GameTestHelper helper) {
        for (boolean compress : new boolean[]{false, true}) {
            var upgrade = compress ? DeepNullUpgradeType.ADVANCED_COMPRESSION : DeepNullUpgradeType.AUTO_SMELTING;
            var raw = compress ? Items.IRON_INGOT : Items.RAW_IRON;
            var output = compress ? Items.IRON_BLOCK : Items.IRON_INGOT;
            for (boolean filter : new boolean[]{false, true}) {
                for (boolean matching : new boolean[]{false, true}) {
                    for (boolean rawSlot : new boolean[]{false, true}) {
                        String label = output + (filter ? ", filter" : "") + (matching ? ", matching" : "") + (rawSlot ? ", raw slot" : "") + ": ";
                        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
                        inventory.getUpgradeHandler().setStackInSlot(upgrade.slot(), DeepNullGameTestSupport.upgradeStack(upgrade));
                        if (filter) {
                            inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.FILTER.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER));
                        }
                        inventory.setAutoSmeltingEnabled(true);
                        int limit = inventory.getSlotLimit(0);
                        inventory.setStackInSlot(0, new ItemStack(output, limit - 1));
                        if (rawSlot) {
                            inventory.setStackInSlot(1, new ItemStack(raw, 10));
                        }
                        int used = compress ? 9 : 1;
                        ItemStack picked = new ItemStack(raw, 27);
                        ItemStack simulated = matching ? inventory.insertPickedUpIntoMatchingSlots(picked.copy(), true) : inventory.insertPickedUpIntoFirstAvailableSlot(picked.copy(), true);
                        ItemStack left = matching ? inventory.insertPickedUpIntoMatchingSlots(picked.copy(), false) : inventory.insertPickedUpIntoFirstAvailableSlot(picked.copy(), false);
                        helper.assertValueEqual(simulated.getCount(), left.getCount(), label + "the simulation agrees");
                        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), limit, label + "the output slot fills up");
                        boolean stored = rawSlot || !matching;
                        helper.assertValueEqual(left.getCount(), stored ? 0 : 27 - used, label + "left over");
                        ItemStack kept = inventory.getStackInSlot(1);
                        helper.assertValueEqual(kept.getCount(), (rawSlot ? 10 : 0) + (stored ? 27 - used : 0), label + "kept raw");
                        helper.assertTrue(kept.isEmpty() || kept.is(raw), label + "slot 1 is raw");
                        helper.assertTrue(inventory.getStackInSlot(2).isEmpty(), label + "no other slot is started");
                    }
                }
            }
        }

        // Without a slot of their own yet, smelted items still start one. (Compression only runs once its output is stored.)
        DeepNullInventory fresh = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        fresh.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.AUTO_SMELTING.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.AUTO_SMELTING));
        fresh.setAutoSmeltingEnabled(true);
        fresh.setStackInSlot(0, new ItemStack(Items.RAW_IRON, 10));
        helper.assertTrue(fresh.insertPickedUpIntoMatchingSlots(new ItemStack(Items.RAW_IRON, 18), false).isEmpty(), "All of it goes in");
        helper.assertValueEqual(fresh.getStackInSlot(1).getCount(), 18, "The first ingots start a slot");
        helper.succeed();
    }

    /** A Gold DeepNull with 64 raw items in slot 0 and every other slot full of the output, except {@code room} spaces in slot 1. */
    private static DeepNullInventory nullWithRoomFor(GameTestHelper helper, DeepNullUpgradeType upgrade, net.minecraft.world.item.Item raw, net.minecraft.world.item.Item output, int room) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.GOLD);
        inventory.getUpgradeHandler().setStackInSlot(upgrade.slot(), DeepNullGameTestSupport.upgradeStack(upgrade));
        inventory.setStackInSlot(0, new ItemStack(raw, 64));
        for (int slot = 1; slot < inventory.getSlots(); slot++) {
            inventory.setStackInSlot(slot, new ItemStack(output, inventory.getSlotLimit(slot) - (slot == 1 ? room : 0)));
        }
        return inventory;
    }

    /** Vanilla only builds a recipe map from a registry lookup, so this uses its private constructor. */
    private static net.minecraft.world.item.crafting.RecipeMap recipeMap(List<net.minecraft.world.item.crafting.RecipeHolder<?>> recipes) throws ReflectiveOperationException {
        var byType = com.google.common.collect.ImmutableMultimap.<net.minecraft.world.item.crafting.RecipeType<?>, net.minecraft.world.item.crafting.RecipeHolder<?>>builder();
        var byKey = com.google.common.collect.ImmutableMap.<net.minecraft.resources.ResourceKey<net.minecraft.world.item.crafting.Recipe<?>>, net.minecraft.world.item.crafting.RecipeHolder<?>>builder();
        for (var recipe : recipes) {
            byType.put(recipe.value().getType(), recipe);
            byKey.put(recipe.id(), recipe);
        }
        var constructor = net.minecraft.world.item.crafting.RecipeMap.class.getDeclaredConstructor(com.google.common.collect.Multimap.class, java.util.Map.class);
        constructor.setAccessible(true);
        return constructor.newInstance(byType.build(), byKey.build());
    }

    /** Runs {@code body} with one more smelting recipe loaded, then puts the server's recipes back. */
    private static void withSmeltingRecipe(GameTestHelper helper, net.minecraft.world.item.Item input, net.minecraft.world.item.Item output, int count, Runnable body) {
        var manager = helper.getLevel().getServer().getRecipeManager();
        var recipe = new net.minecraft.world.item.crafting.SmeltingRecipe(
                new net.minecraft.world.item.crafting.Recipe.CommonInfo(false),
                new net.minecraft.world.item.crafting.AbstractCookingRecipe.CookingBookInfo(net.minecraft.world.item.crafting.CookingBookCategory.MISC, ""),
                net.minecraft.world.item.crafting.Ingredient.of(input),
                new net.minecraft.world.item.ItemStackTemplate(output, count), 0.0F, 200);
        List<net.minecraft.world.item.crafting.RecipeHolder<?>> recipes = new java.util.ArrayList<>(manager.getRecipes());
        recipes.add(new net.minecraft.world.item.crafting.RecipeHolder<>(net.minecraft.resources.ResourceKey.create(
                net.minecraft.core.registries.Registries.RECIPE, dev.deepdaddyttv.deepnullreforged.DeepNullReforged.id("gametest_smelting")), recipe));
        try {
            java.lang.reflect.Field field = net.minecraft.world.item.crafting.RecipeManager.class.getDeclaredField("recipes");
            field.setAccessible(true);
            Object before = field.get(manager);
            field.set(manager, recipeMap(recipes));
            try {
                body.run();
            } finally {
                field.set(manager, before);
            }
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not add a test recipe", exception);
        }
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void simulated_compression_into_an_ender_linked_null_creates_nothing(GameTestHelper helper) {
        BlockPos dockPos = new BlockPos(1, 1, 1);
        helper.setBlock(dockPos, ModBlocks.DEEP_NULL_DOCK.get());
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(dockPos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.IRON_BLOCK));
        ItemStack card = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        EnderUpgradeItem.setLink(card, helper.getLevel().dimension(), helper.absolutePos(dockPos), false, DeepNullTier.EMERALD);
        ItemStack held = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        DeepNullInventory linked = new DeepNullInventory(DeepNullTier.EMERALD, held, helper.getLevel().registryAccess(), null);
        linked.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENDER.slot(), card);
        linked.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ADVANCED_COMPRESSION.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ADVANCED_COMPRESSION));

        linked = new DeepNullInventory(DeepNullTier.EMERALD, held, helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(linked.getStackInSlot(0).getCount(), 1, "The held Null shows the linked storage");
        helper.assertTrue(linked.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 9), true).isEmpty(), "The simulation accepts nine ingots");
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 1, "Simulating must not add a block to the linked storage");
        linked = new DeepNullInventory(DeepNullTier.EMERALD, held, helper.getLevel().registryAccess(), null);
        helper.assertTrue(linked.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 9), false).isEmpty(), "Nine ingots are taken");
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 2, "Nine ingots add exactly one block");

        dock.createInventory().setStackInSlot(2, new ItemStack(Items.IRON_INGOT));
        linked = new DeepNullInventory(DeepNullTier.EMERALD, held, helper.getLevel().registryAccess(), null);
        helper.assertTrue(linked.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 11), true).isEmpty(), "The simulation accepts eleven ingots");
        helper.assertValueEqual(dock.createInventory().getStackInSlot(2).getCount(), 1, "Simulating must not add leftover ingots to the linked storage");
        linked = new DeepNullInventory(DeepNullTier.EMERALD, held, helper.getLevel().registryAccess(), null);
        helper.assertTrue(linked.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 11), false).isEmpty(), "Eleven ingots are taken");
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 3, "Nine of them add one block");
        helper.assertValueEqual(dock.createInventory().getStackInSlot(2).getCount(), 3, "The other two are stored as ingots");

        dock.createInventory().setStackInSlot(1, new ItemStack(Items.GOLD_INGOT));
        linked = new DeepNullInventory(DeepNullTier.EMERALD, held, helper.getLevel().registryAccess(), null);
        linked.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.AUTO_SMELTING.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.AUTO_SMELTING));
        linked.setAutoSmeltingEnabled(true);
        helper.assertTrue(linked.insertPickedUpIntoFirstAvailableSlot(new ItemStack(Items.RAW_GOLD, 5), true).isEmpty(), "The simulation accepts five raw gold");
        helper.assertValueEqual(dock.createInventory().getStackInSlot(1).getCount(), 1, "Simulating must not add smelted gold to the linked storage");
        linked = new DeepNullInventory(DeepNullTier.EMERALD, held, helper.getLevel().registryAccess(), null);
        helper.assertTrue(linked.insertPickedUpIntoFirstAvailableSlot(new ItemStack(Items.RAW_GOLD, 5), false).isEmpty(), "Five raw gold are taken");
        helper.assertValueEqual(dock.createInventory().getStackInSlot(1).getCount(), 6, "Five raw gold add exactly five ingots");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void upgrade_slot_mapping_matches_visible_placeholder_order(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().setItem(0, DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        player.getInventory().setItem(1, DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD));

        DeepNullMenu deepMenu = DeepNullMenu.forItem(1, player.getInventory(), 0, DeepNullTier.EMERALD, DeepNullMenu.ViewMode.UPGRADES);
        DeepNullMenu dampMenu = DeepNullMenu.forItem(2, player.getInventory(), 1, DeepNullTier.EMERALD, DeepNullMenu.ViewMode.UPGRADES);

        assertUpgradeSlotMapping(helper, deepMenu, "DeepNull");
        assertUpgradeSlotMapping(helper, dampMenu, "DampNull");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dampnull_sponge_toggle_persists(GameTestHelper helper) {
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

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void synchronizer_configuration_round_trip(GameTestHelper helper) {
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

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void direct_cursor_storage_uses_tier_capacity_and_conserves_the_cursor(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, nullStack);
        DeepNullMenu menu = DeepNullMenu.forItem(31, player.getInventory(), 0, DeepNullTier.REDSTONE, DeepNullMenu.ViewMode.MAIN);
        int capacity = menu.getDankInventory().getSlotLimit(0);

        menu.getDankInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, capacity - 2));
        menu.setCarried(new ItemStack(Items.COBBLESTONE, 10));
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        helper.assertValueEqual(menu.getDankInventory().getStackInSlot(0).getCount(), capacity, "Left-click should fill to the actual tier capacity");
        helper.assertValueEqual(menu.getCarried().getCount(), 8, "Left-click should conserve cursor overflow");

        menu.setCarried(new ItemStack(Items.DIRT, 10));
        menu.clicked(1, 1, ContainerInput.PICKUP, player);
        helper.assertValueEqual(menu.getDankInventory().getStackInSlot(1).getCount(), 1, "Right-click should insert one item");
        helper.assertValueEqual(menu.getCarried().getCount(), 9, "Right-click should remove exactly one cursor item");

        ItemStack unsupported = new ItemStack(Items.DIAMOND, 3);
        DeepNullMenu upgradeMenu = DeepNullMenu.forItem(33, player.getInventory(), 0, DeepNullTier.REDSTONE, DeepNullMenu.ViewMode.UPGRADES);
        upgradeMenu.setCarried(unsupported.copy());
        upgradeMenu.clicked(0, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(ItemStack.matches(upgradeMenu.getCarried(), unsupported), "Upgrade interactions must not use direct storage insertion");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void combined_compression_upgrades_accept_inputs_and_reinsert_withdrawn_stacks(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.EMERALD);
        inventory.getUpgradeHandler().setStackInSlot(
                DeepNullUpgradeType.BASIC_COMPRESSION.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.BASIC_COMPRESSION)
        );
        inventory.getUpgradeHandler().setStackInSlot(
                DeepNullUpgradeType.ADVANCED_COMPRESSION.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ADVANCED_COMPRESSION)
        );
        inventory.setStackInSlot(0, new ItemStack(Items.CLAY, 1));
        inventory.setStackInSlot(1, new ItemStack(Items.IRON_INGOT, 1));

        ItemStack clayRemainder = inventory.insertIntoMatchingSlots(new ItemStack(Items.CLAY_BALL, 8), false);
        helper.assertTrue(clayRemainder.isEmpty(), "Basic compression should consume matching 2x2 inputs when both upgrades are installed");
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 3, "Eight clay balls should add two clay blocks to the stored seed");

        ItemStack nuggetRemainder = inventory.insertIntoMatchingSlots(new ItemStack(Items.IRON_NUGGET, 18), false);
        helper.assertTrue(nuggetRemainder.isEmpty(), "Advanced compression should consume matching 3x3 inputs when both upgrades are installed");
        helper.assertValueEqual(inventory.getStackInSlot(1).getCount(), 3, "Eighteen iron nuggets should add two iron ingots to the stored seed");

        ItemStack withdrawn = inventory.extractItem(1, 1, false);
        helper.assertTrue(withdrawn.is(Items.IRON_INGOT), "The compressed result should remain withdrawable");
        helper.assertTrue(inventory.insertIntoMatchingSlots(withdrawn, false).isEmpty(), "A withdrawn compressed stack should be insertable again");
        helper.assertValueEqual(inventory.getStackInSlot(1).getCount(), 3, "Withdrawing and reinserting should conserve the compressed stack");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 100)
    public void storage_throw_is_bounded_and_respects_extraction_modes(GameTestHelper helper) {
        // Wait for the force-loaded chunks so the drops are visible to the entity lookup even at a chunk edge.
        DeepNullGameTestSupport.forceLoadAround(helper);
        helper.startSequence().thenIdle(3).thenExecute(() -> throwFromHeldNull(helper));
        // The body's own sequence waits for the drops and succeeds the test.
    }

    private static void throwFromHeldNull(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack deepNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        player.getInventory().setItem(0, deepNull);
        dropAtFeet(player);
        DeepNullMenu menu = DeepNullMenu.forItem(1, player.getInventory(), 0, DeepNullTier.EMERALD);
        DeepNullInventory inventory = menu.getDankInventory();
        inventory.setStackInSlot(0, new ItemStack(Items.CLAY, 500_000));

        inventory.setExtractionMode(0, ItemExtractionMode.KEEP_ALL);
        menu.clicked(0, 1, ContainerInput.THROW, player);
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 500_000, "KEEP_ALL must prevent Ctrl+Q extraction");

        inventory.setExtractionMode(0, ItemExtractionMode.KEEP_1);
        menu.clicked(0, 1, ContainerInput.THROW, player);
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 499_936, "Ctrl+Q must remove at most one normal stack");

        menu.clicked(0, 0, ContainerInput.THROW, player);
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 499_935, "Q must remove exactly one stored item");

        // KEEP_ALL drops nothing, Ctrl+Q one stack of 64 and Q one item: two clay entities holding 65.
        helper.startSequence()
                .thenWaitUntil(() -> assertThrownDrops(helper, player, Items.CLAY, 65, 2, "Ctrl+Q must drop one normal stack and Q one item"))
                .thenSucceed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 100)
    public void docked_and_ender_linked_storage_throw_is_bounded(GameTestHelper helper) {
        // Wait for the force-loaded chunks so the drops are visible to the entity lookup even at a chunk edge.
        DeepNullGameTestSupport.forceLoadAround(helper);
        helper.startSequence().thenIdle(3).thenExecute(() -> throwFromDockedAndLinkedNull(helper));
        // The body's own sequence waits for the drops and succeeds the test.
    }

    private static void throwFromDockedAndLinkedNull(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        BlockPos relativeDockPos = new BlockPos(1, 1, 1);
        BlockPos absoluteDockPos = helper.absolutePos(relativeDockPos);
        helper.setBlock(relativeDockPos, ModBlocks.DEEP_NULL_DOCK.get());
        if (!(helper.getLevel().getBlockEntity(absoluteDockPos) instanceof DeepNullDockBlockEntity dock)) {
            helper.fail("Expected DeepNull Dock block entity at " + relativeDockPos);
            return;
        }

        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        DeepNullInventory dockInventory = dock.createInventory();
        if (dockInventory == null) {
            helper.fail("Expected docked DeepNull inventory");
            return;
        }
        dockInventory.setStackInSlot(0, new ItemStack(Items.CLAY, 500_000));
        dockInventory.setExtractionMode(0, ItemExtractionMode.KEEP_1);

        // Stand beside the dock, not inside it.
        player.setPos(helper.absoluteVec(new Vec3(2.5D, 1.0D, 1.5D)));
        dropAtFeet(player);
        DeepNullMenu dockMenu = DeepNullMenu.forDock(1, player.getInventory(), dock);
        dockMenu.clicked(0, 1, ContainerInput.THROW, player);
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 499_936, "Docked Ctrl+Q must be bounded");

        ItemStack heldNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        player.getInventory().setItem(0, heldNull);
        DeepNullInventory heldInventory = new DeepNullInventory(DeepNullTier.EMERALD, heldNull, helper.getLevel().registryAccess(), null);
        ItemStack enderUpgrade = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        EnderUpgradeItem.setLink(enderUpgrade, helper.getLevel().dimension(), absoluteDockPos, false, DeepNullTier.EMERALD);
        heldInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENDER.slot(), enderUpgrade);

        DeepNullMenu linkedMenu = DeepNullMenu.forItem(2, player.getInventory(), 0, DeepNullTier.EMERALD);
        linkedMenu.clicked(0, 1, ContainerInput.THROW, player);
        helper.assertValueEqual(dock.createInventory().getStackInSlot(0).getCount(), 499_872, "Ender-linked Ctrl+Q must remove only one normal stack from the dock");

        // One bounded stack of 64 from the dock screen and one from the Ender-linked screen.
        helper.startSequence()
                .thenWaitUntil(() -> assertThrownDrops(helper, player, Items.CLAY, 128, 2, "Docked and Ender-linked Ctrl+Q must each drop one normal stack"))
                .thenSucceed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dampnull_fluid_transfers_preserve_rejected_and_partial_contents(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        inventory.fillFluid(0, new FluidStack(Fluids.WATER, 4_000), false);

        FluidTank partialTarget = new FluidTank(1_000);
        helper.assertTrue(inventory.transferFluidsToTarget(partialTarget), "A partial target should accept available fluid");
        helper.assertValueEqual(partialTarget.getFluidAmount(), 1_000, "The target should receive exactly its capacity");
        helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), 3_000, "Partial transfer must preserve the unaccepted DampNull fluid");

        FluidTank rejectingTarget = new FluidTank(1_000);
        rejectingTarget.setFluid(new FluidStack(Fluids.LAVA, 1_000));
        helper.assertFalse(inventory.transferFluidsToTarget(rejectingTarget), "A full mismatched tank should reject the transfer");
        helper.assertValueEqual(inventory.getFluidInSlot(0).getAmount(), 3_000, "Rejected transfer must not consume DampNull fluid");
        helper.assertValueEqual(rejectingTarget.getFluid().getAmount(), 1_000, "Rejected transfer must not alter the target tank");

        DeepNullInventory receivingInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        receivingInventory.fillFluid(0, new FluidStack(Fluids.WATER, 1_000), false);
        FluidTank source = new FluidTank(4_000);
        source.setFluid(new FluidStack(Fluids.WATER, 3_000));
        helper.assertTrue(receivingInventory.transferFluidsFromTargetMatching(source), "Matching pull should transfer fluid into the DampNull");
        helper.assertValueEqual(receivingInventory.getFluidInSlot(0).getAmount(), 4_000, "Pulled fluid must be conserved in the DampNull");
        helper.assertTrue(source.isEmpty(), "Successful pull must remove only the transferred source fluid");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void item_merge_sort_selection_metadata_and_extraction_undo_are_stable(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        int capacity = inventory.getSlotLimit(0);
        ItemStack namedCobble = new ItemStack(Items.COBBLESTONE, 20);
        namedCobble.set(DataComponents.CUSTOM_NAME, Component.literal("Stable source"));
        ItemStack matchingCobble = namedCobble.copyWithCount(capacity - 5);
        inventory.setStackInSlot(2, namedCobble);
        inventory.setStackInSlot(5, matchingCobble);
        inventory.setSelectedSlot(2);
        inventory.setExtractionSetting(2, ItemExtractionMode.CUSTOM, 7);

        helper.assertTrue(inventory.mergeSlot(2, 5), "Matching item and component stacks should merge partially");
        helper.assertValueEqual(inventory.getStackInSlot(2).getCount(), 15, "Partial merge source remainder");
        helper.assertValueEqual(inventory.getStackInSlot(5).getCount(), capacity, "Partial merge destination capacity");
        helper.assertValueEqual(inventory.getSelectedSlot(), 5, "Source selection should follow a merge to its destination");

        ItemStack mismatched = new ItemStack(Items.COBBLESTONE, 1);
        mismatched.set(DataComponents.CUSTOM_NAME, Component.literal("Different components"));
        inventory.setStackInSlot(8, mismatched);
        helper.assertFalse(inventory.mergeSlot(8, 5), "Different components must not merge");

        inventory.setSelectedSlot(2);
        helper.assertTrue(inventory.compactItemSlots(), "DeepNull Sorting should pack occupied entries into gaps");
        helper.assertValueEqual(inventory.getStackInSlot(0).getHoverName().getString(), "Stable source", "Sorting should preserve the first entry and its metadata");
        helper.assertValueEqual(inventory.getExtractionMode(0), ItemExtractionMode.CUSTOM, "Sorting should move extraction metadata with its entry");
        helper.assertValueEqual(inventory.getExtractionMinimum(0), 7, "Sorting should preserve custom extraction amounts");
        helper.assertValueEqual(inventory.getSelectedSlot(), 0, "Selection should follow its sorted entry");

        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack menuStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, menuStack);
        DeepNullMenu menu = DeepNullMenu.forItem(32, player.getInventory(), 0, DeepNullTier.REDSTONE, DeepNullMenu.ViewMode.MAIN);
        menu.getDankInventory().setStackInSlot(0, new ItemStack(Items.STONE, 8));
        menu.getDankInventory().setStackInSlot(1, new ItemStack(Items.DIRT, 8));
        menu.getDankInventory().setExtractionSetting(0, ItemExtractionMode.KEEP_1, 1);
        menu.getDankInventory().setExtractionSetting(1, ItemExtractionMode.KEEP_16, 16);
        helper.assertTrue(menu.beginExtractionEdit(40L, 0, true), "Apply All should begin with a complete occupied-entry snapshot");
        helper.assertTrue(menu.setExtractionEdit(40L, ItemExtractionMode.CUSTOM, 37), "Apply All should update all snapshotted entries");
        helper.assertValueEqual(menu.getDankInventory().getExtractionMinimum(1), 37, "Apply All custom amount");
        helper.assertTrue(menu.undoExtractionEdit(40L), "Undo should restore the complete snapshot");
        helper.assertValueEqual(menu.getDankInventory().getExtractionMode(0), ItemExtractionMode.KEEP_1, "Undo slot 0 mode");
        helper.assertValueEqual(menu.getDankInventory().getExtractionMode(1), ItemExtractionMode.KEEP_16, "Undo slot 1 mode");
        helper.assertTrue(menu.beginExtractionEdit(41L, 0, true), "A newer extraction edit should replace the completed session");
        helper.assertFalse(menu.setExtractionEdit(40L, ItemExtractionMode.KEEP_ALL, 0), "A stale update must be rejected");
        helper.assertTrue(menu.setExtractionEdit(41L, ItemExtractionMode.KEEP_ALL, 0), "A stale update must not cancel the active session");
        helper.assertFalse(menu.undoExtractionEdit(40L), "A stale undo must be rejected");
        helper.assertTrue(menu.undoExtractionEdit(41L), "A stale undo must not erase the active rollback snapshot");
        helper.assertTrue(menu.invalidateExtractionEdit(41L), "Closing should invalidate the active extraction edit");
        helper.assertFalse(menu.setExtractionEdit(41L, ItemExtractionMode.KEEP_ALL, 0), "Invalidated edits must reject stale updates");
        helper.assertTrue(menu.beginExtractionEdit(42L, 0, true), "An edit should begin against the current handheld Null instance");
        player.getInventory().setItem(0, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        helper.assertFalse(menu.setExtractionEdit(42L, ItemExtractionMode.KEEP_NONE, 0), "Replacing the source Null must invalidate its edit session");
        helper.assertFalse(menu.undoExtractionEdit(42L), "An invalidated source must not retain a stale undo path");
        helper.assertTrue(menu.acceptStorageActionNonce(1L), "First action nonce should be accepted");
        helper.assertFalse(menu.acceptStorageActionNonce(1L), "Replayed action nonce should be rejected");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 20)
    public void dampnull_swap_merge_clear_and_type_boundaries_persist(GameTestHelper helper) {
        DeepNullInventory fluidInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        fluidInventory.fillFluid(0, new FluidStack(Fluids.WATER, 4_000), false);
        fluidInventory.fillFluid(1, new FluidStack(Fluids.WATER, 2_000), false);
        fluidInventory.setSelectedSlot(0);
        helper.assertTrue(fluidInventory.mergeTankSlot(0, 1), "Matching fluids should merge");
        helper.assertValueEqual(fluidInventory.getFluidInSlot(1).getAmount(), 6_000, "Merged fluid amount");
        helper.assertValueEqual(fluidInventory.getSelectedSlot(), 1, "Fluid source selection should follow the merge");
        helper.assertTrue(fluidInventory.moveTankSlot(1, 2), "Fluid tanks should swap with empty tanks");
        helper.assertTrue(fluidInventory.getFluidInSlot(1).isEmpty(), "Swap should empty the old tank");
        helper.assertValueEqual(fluidInventory.getFluidInSlot(2).getAmount(), 6_000, "Swap should preserve the fluid amount");

        DeepNullInventory fluidReload = new DeepNullInventory(DeepNullTier.REDSTONE, fluidInventory.backingStack(), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(fluidReload.getFluidInSlot(2).getAmount(), 6_000, "Fluid swap should survive save and reload");
        helper.assertTrue(fluidReload.clearFluidSlot(2), "Destructive fluid clear should accept occupied tanks");
        helper.assertTrue(fluidReload.getFluidInSlot(2).isEmpty(), "Destructive fluid clear should void contents");

        DeepNullInventory chemicalInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        chemicalInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.GAS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS));
        StoredChemical steam = new StoredChemical("mekanism:steam", 3_000L, "mekanism:chemical/steam", 0xFFBBDDEE, "chemical.mekanism.steam", true);
        StoredChemical oxygen = new StoredChemical("mekanism:oxygen", 1_000L, "mekanism:chemical/oxygen", 0xFF88AACC, "chemical.mekanism.oxygen", true);
        helper.assertTrue(steam.isSameChemical(steam.copyWithAmount(1L)), "Chemical identity comparisons must ignore amount");
        helper.assertFalse(steam.isSameChemical(oxygen), "Chemical identity comparisons must reject cross-type conversion");
        helper.assertValueEqual(steam.copyWithAmount(9L).tint(), 0xFFBBDDEE, "Chemical copies should preserve tint");
        if (!dev.deepdaddyttv.deepnullreforged.compat.fml.ModList.get().isLoaded("mekanism")) {
            helper.succeed();
            return;
        }
        helper.assertTrue(chemicalInventory.setChemicalInSlot(0, steam), "Chemical storage should retain its identity and tint");
        helper.assertTrue(chemicalInventory.setChemicalInSlot(1, steam.copyWithAmount(2_000L)), "Matching chemical target");
        helper.assertTrue(chemicalInventory.mergeTankSlot(0, 1), "Matching chemicals should merge without conversion");
        helper.assertValueEqual(chemicalInventory.getChemicalInSlot(1).amount(), 5_000L, "Merged chemical amount");
        helper.assertValueEqual(chemicalInventory.getChemicalInSlot(1).tint(), 0xFFBBDDEE, "Chemical tint should survive merging");
        helper.assertTrue(chemicalInventory.setChemicalInSlot(2, oxygen), "Different chemical target");
        helper.assertFalse(chemicalInventory.mergeTankSlot(1, 2), "Different chemicals must not merge");

        DeepNullInventory chemicalReload = new DeepNullInventory(DeepNullTier.REDSTONE, chemicalInventory.backingStack(), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(chemicalReload.getChemicalInSlot(1).chemicalId(), "mekanism:steam", "Chemical identity should survive save and reload");
        helper.assertValueEqual(chemicalReload.getChemicalInSlot(1).tint(), 0xFFBBDDEE, "Chemical tint should survive save and reload");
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

    /**
     * Counts the items this test's player threw. A new item entity can take a tick or more to show up in
     * entity lookups when tests run side by side, so callers wait for this inside a sequence instead of
     * counting straight after the throw. Matching on the thrower keeps neighbouring tests' drops out.
     */
    private static void assertThrownDrops(GameTestHelper helper, ServerPlayer player, Item item, int expectedCount, int expectedEntities, String message) {
        List<ItemEntity> drops = helper.getLevel().getEntities(EntityTypes.ITEM, helper.getBounds().inflate(8.0D),
                entity -> entity.isAlive() && entity.getOwner() == player && entity.getItem().is(item));
        helper.assertValueEqual(droppedItemCount(drops, item), expectedCount, message);
        helper.assertValueEqual(drops.size(), expectedEntities, message + " (item entities)");
    }

    /**
     * Thrown stacks fly out along the look direction and can land in a neighbouring test's area, which is cleared when
     * that test ends. Looking straight down keeps them at the player's feet, inside this test.
     */
    private static void dropAtFeet(ServerPlayer player) {
        player.setXRot(90.0F);
        player.setYRot(0.0F);
    }

    private static int droppedItemCount(List<ItemEntity> drops, Item item) {
        return drops.stream()
                .filter(entity -> entity.getItem().is(item))
                .mapToInt(entity -> entity.getItem().getCount())
                .sum();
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

    private static final class FluidTank implements dev.deepdaddyttv.deepnullreforged.compat.fluids.capability.IFluidHandler {
        private final int capacity;
        private FluidStack fluid = FluidStack.EMPTY;

        private FluidTank(int capacity) {
            this.capacity = capacity;
        }

        FluidStack getFluid() {
            return fluid;
        }

        void setFluid(FluidStack stack) {
            fluid = stack.copy();
        }

        int getFluidAmount() {
            return fluid.getAmount();
        }

        boolean isEmpty() {
            return fluid.isEmpty();
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return fluid;
        }

        @Override
        public int getTankCapacity(int tank) {
            return capacity;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return true;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || (!fluid.isEmpty() && !FluidStack.isSameFluidSameComponents(fluid, resource))) {
                return 0;
            }
            int accepted = Math.min(capacity - fluid.getAmount(), resource.getAmount());
            if (accepted > 0 && action == FluidAction.EXECUTE) {
                fluid = resource.copyWithAmount(fluid.getAmount() + accepted);
            }
            return accepted;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !FluidStack.isSameFluidSameComponents(fluid, resource)) {
                return FluidStack.EMPTY;
            }
            return drain(resource.getAmount(), action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            int drained = Math.min(maxDrain, fluid.getAmount());
            if (drained <= 0) {
                return FluidStack.EMPTY;
            }
            FluidStack result = fluid.copyWithAmount(drained);
            if (action == FluidAction.EXECUTE) {
                fluid = fluid.getAmount() == drained ? FluidStack.EMPTY : fluid.copyWithAmount(fluid.getAmount() - drained);
            }
            return result;
        }
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 400)
    public void items_from_a_removed_mod_stay_in_the_null(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.GOLD, nullStack, registries, null);
        inventory.insertItem(0, new ItemStack(Items.COBBLESTONE, 10), false);
        nullStack = inventory.backingStack();
        // Slot 2 holds an item whose mod is gone.
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, nullStack, tag -> {
            var list = tag.getCompoundOrEmpty("DeepNull").getListOrEmpty("Inventory");
            var entry = new net.minecraft.nbt.CompoundTag();
            entry.putInt("Slot", 2);
            entry.putInt("Count", 500);
            var stack = new net.minecraft.nbt.CompoundTag();
            stack.putString("id", "removedmod:widget");
            stack.putInt("count", 1);
            entry.put("Stack", stack);
            list.add(entry);
            var root = tag.getCompoundOrEmpty("DeepNull");
            root.put("Inventory", list);
            tag.put("DeepNull", root);
        });
        inventory = new DeepNullInventory(DeepNullTier.GOLD, nullStack, registries, null);
        helper.assertTrue(inventory.getStackInSlot(2).isEmpty(), "The unreadable item shows as an empty slot");
        helper.assertTrue(inventory.insertItem(1, new ItemStack(Items.DIRT, 5), false).isEmpty(), "New items still go in");
        helper.assertTrue(removedModEntry(inventory.backingStack()) != null, "The unreadable item is written back when the Null saves");
        helper.assertValueEqual(removedModEntry(inventory.backingStack()).getIntOr("Count", 0), 500, "Its count is kept");
        inventory = new DeepNullInventory(DeepNullTier.GOLD, inventory.backingStack(), registries, null);
        helper.assertValueEqual(inventory.getStackInSlot(0).getCount(), 10, "Readable items load as before");
        helper.assertValueEqual(inventory.getStackInSlot(1).getItem(), Items.DIRT, "The new item was saved");
        // Storing a new item in that slot replaces the unreadable entry.
        helper.assertTrue(inventory.insertItem(2, new ItemStack(Items.STONE, 3), false).isEmpty(), "The empty-looking slot takes items");
        helper.assertTrue(removedModEntry(inventory.backingStack()) == null, "The new item replaced the unreadable one");

        // DampNull tanks keep a fluid from a removed mod the same way.
        ItemStack damp = DeepNullGameTestSupport.dampNullStack(DeepNullTier.GOLD);
        DeepNullInventory tanks = new DeepNullInventory(DeepNullTier.GOLD, damp, registries, null);
        helper.assertTrue(tanks.getFluidSlotCount() >= 3, "A Gold DampNull has at least 3 tanks");
        tanks.fillFluid(0, new dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000), false);
        damp = tanks.backingStack();
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, damp, tag -> {
            var root = tag.getCompoundOrEmpty("DeepNull");
            var list = root.getListOrEmpty("Fluids");
            var entry = new net.minecraft.nbt.CompoundTag();
            entry.putInt("Slot", 1);
            var stack = new net.minecraft.nbt.CompoundTag();
            stack.putString("FluidName", "removedmod:goo");
            stack.putInt("Amount", 4000);
            entry.put("Stack", stack);
            list.add(entry);
            root.put("Fluids", list);
            tag.put("DeepNull", root);
        });
        tanks = new DeepNullInventory(DeepNullTier.GOLD, damp, registries, null);
        helper.assertTrue(tanks.getFluidInSlot(1).isEmpty(), "The unknown fluid shows as an empty tank");
        helper.assertValueEqual(tanks.fillFluid(0, new dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 500), false), 500, "Fluids still go in");
        helper.assertTrue(removedModFluid(tanks.backingStack()) != null, "The unknown fluid is written back when the DampNull saves");
        helper.assertValueEqual(removedModFluid(tanks.backingStack()).getCompoundOrEmpty("Stack").getIntOr("Amount", 0), 4000, "Its amount is kept");
        tanks = new DeepNullInventory(DeepNullTier.GOLD, tanks.backingStack(), registries, null);
        helper.assertValueEqual(tanks.getFluidInSlot(0).getAmount(), 1500, "Known fluids load as before");
        helper.assertValueEqual(tanks.fillFluid(1, new dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 500), false), 500, "The empty-looking tank takes a fluid");
        helper.assertTrue(removedModFluid(tanks.backingStack()) == null, "A new fluid in that tank replaces the unknown one");
        helper.succeed();
    }

    private static net.minecraft.nbt.CompoundTag removedModFluid(ItemStack dampStack) {
        var list = dampStack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY)
                .copyTag().getCompoundOrEmpty("DeepNull").getListOrEmpty("Fluids");
        for (int i = 0; i < list.size(); i++) {
            var entry = list.getCompoundOrEmpty(i);
            if (entry.getCompoundOrEmpty("Stack").getStringOr("FluidName", "").equals("removedmod:goo")) return entry;
        }
        return null;
    }

    private static net.minecraft.nbt.CompoundTag removedModEntry(ItemStack nullStack) {
        var list = nullStack.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY)
                .copyTag().getCompoundOrEmpty("DeepNull").getListOrEmpty("Inventory");
        for (int i = 0; i < list.size(); i++) {
            var entry = list.getCompoundOrEmpty(i);
            if (entry.getCompoundOrEmpty("Stack").getStringOr("id", "").equals("removedmod:widget")) return entry;
        }
        return null;
    }

    /** Enchantments are registry entries: storing an enchanted item must save and load them (it crashed on pickup). */
    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 400)
    public void enchanted_items_store_and_reload_in_a_null(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var sharpness = registries.lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(sharpness, 3);
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.set(DataComponents.STORED_ENCHANTMENTS, sword.get(DataComponents.ENCHANTMENTS));

        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.GOLD, nullStack, registries, null);
        helper.assertTrue(inventory.insertPickedUpIntoFirstAvailableSlot(sword.copy(), false).isEmpty(), "Pickup stores the enchanted sword");
        helper.assertTrue(inventory.insertPickedUpIntoFirstAvailableSlot(book.copy(), false).isEmpty(), "Pickup stores the enchanted book");

        DeepNullInventory reloaded = new DeepNullInventory(DeepNullTier.GOLD, inventory.backingStack(), registries, null);
        ItemStack swordBack = ItemStack.EMPTY;
        ItemStack bookBack = ItemStack.EMPTY;
        for (int slot = 0; slot < reloaded.getSlots(); slot++) {
            if (reloaded.getStackInSlot(slot).is(Items.DIAMOND_SWORD)) swordBack = reloaded.getStackInSlot(slot);
            if (reloaded.getStackInSlot(slot).is(Items.ENCHANTED_BOOK)) bookBack = reloaded.getStackInSlot(slot);
        }
        helper.assertTrue(ItemStack.isSameItemSameComponents(swordBack, sword), "The sword keeps Sharpness III after a reload: " + swordBack);
        helper.assertTrue(ItemStack.isSameItemSameComponents(bookBack, book), "The book keeps its stored enchantment after a reload: " + bookBack);

        // Docked: the same through the dock's item handler.
        helper.setBlock(new BlockPos(1, 1, 1), ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(1, 1, 1)));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD));
        dock.createInventory().insertItem(0, sword.copy(), false);
        helper.assertTrue(ItemStack.isSameItemSameComponents(dock.createInventory().getStackInSlot(0), sword), "A docked Null keeps the enchantment");
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 400)
    public void bastion_loot_at_high_multiplier_round_trips(GameTestHelper helper) {
        var level = helper.getLevel();
        var tables = level.getServer().reloadableRegistries();
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, helper.absoluteVec(net.minecraft.world.phys.Vec3.ZERO))
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        try {
            dev.deepdaddyttv.deepnullreforged.DeepNullConfig.setLootForTests(true, 20.0D);
            int nulls = 0;
            for (int roll = 0; roll < 60; roll++) {
                for (var key : java.util.List.of(net.minecraft.world.level.storage.loot.BuiltInLootTables.BASTION_TREASURE,
                        net.minecraft.world.level.storage.loot.BuiltInLootTables.ANCIENT_CITY, net.minecraft.world.level.storage.loot.BuiltInLootTables.END_CITY_TREASURE)) {
                    for (ItemStack stack : tables.getLootTable(key).getRandomItems(params)) {
                        if (!(stack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DeepNullItem)
                                && !(stack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DampNullItem)) continue;
                        nulls++;
                        var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), level.registryAccess());
                        ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, stack);
                        ItemStack back = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
                        helper.assertTrue(ItemStack.matches(stack, back), "Network round trip " + stack);
                        var tag = ItemStack.OPTIONAL_CODEC.encodeStart(level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), stack).getOrThrow();
                        ItemStack fromNbt = ItemStack.OPTIONAL_CODEC.parse(level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), tag).getOrThrow();
                        helper.assertTrue(ItemStack.matches(stack, fromNbt), "Save round trip " + stack);
                        stack.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(level), null, net.minecraft.world.item.TooltipFlag.ADVANCED);
                        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
                        player.getInventory().setItem(0, stack.copy());
                        stack.inventoryTick(level, player, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
                    }
                }
            }
            helper.assertTrue(nulls > 0, "Some Nulls were rolled");
        } finally {
            dev.deepdaddyttv.deepnullreforged.DeepNullConfig.setLootForTests(true, 1.0D);
        }
        helper.succeed();
    }

    @GameTest(structure = DeepNullGameTestSupport.EMPTY_TEMPLATE, maxTicks = CHUNK_WAIT_TICKS + 400)
    public void structure_chests_can_hold_panels_and_empty_nulls(GameTestHelper helper) {
        var level = helper.getLevel();
        var tables = level.getServer().reloadableRegistries();
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, helper.absoluteVec(net.minecraft.world.phys.Vec3.ZERO))
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        try {
            dev.deepdaddyttv.deepnullreforged.DeepNullConfig.setLootForTests(true, 100.0D);
            var dungeon = tables.getLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.SIMPLE_DUNGEON).getRandomItems(params);
            helper.assertTrue(dungeon.stream().anyMatch(s -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().matches("deep_null_panel_[012]")), "A dungeon chest gets an early panel at full chance: " + dungeon);
            helper.assertTrue(dungeon.stream().anyMatch(s -> s.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DeepNullItem nul
                    && nul.tier() == DeepNullTier.REDSTONE && !DeepNullInventory.hasCustomStyle(s)), "A dungeon chest gets an MK I Null at full chance: " + dungeon);
            var city = tables.getLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.ANCIENT_CITY).getRandomItems(params);
            helper.assertTrue(city.stream().anyMatch(s -> s.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DeepNullItem nul
                    && nul.tier() == DeepNullTier.IRON), "An ancient city chest gets an MK III Null at full chance: " + city);

            // The rare Nulls (0.5%): forced in at chance x 200 and checked for their design, name and contents.
            dev.deepdaddyttv.deepnullreforged.DeepNullConfig.setLootForTests(true, 200.0D);
            // CakeNull drops at 0.25%: twice the multiplier to force it in.
            dev.deepdaddyttv.deepnullreforged.DeepNullConfig.setLootForTests(true, 400.0D);
            assertRareNull(helper, tables.getLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.ANCIENT_CITY).getRandomItems(params),
                    dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant.CAKE, DeepNullTier.GOLD, "CakeNull", Items.CAKE);
            dev.deepdaddyttv.deepnullreforged.DeepNullConfig.setLootForTests(true, 200.0D);
            assertRareNull(helper, tables.getLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.SIMPLE_DUNGEON).getRandomItems(params),
                    dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant.TERRA, DeepNullTier.GOLD, "TerraNull",
                    Items.GRASS_BLOCK, Items.POPPY, Items.DANDELION, Items.OAK_SAPLING, Items.WHEAT_SEEDS);
            assertRareNull(helper, tables.getLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.END_CITY_TREASURE).getRandomItems(params),
                    dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant.ENDER, DeepNullTier.GOLD, "EnderNull", Items.ENDER_PEARL, Items.END_STONE, Items.SHULKER_SHELL);
            assertRareNull(helper, tables.getLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.BASTION_TREASURE).getRandomItems(params),
                    dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant.NETHER, DeepNullTier.GOLD, "NetherNull", Items.NETHERRACK, Items.BLAZE_ROD, Items.NETHER_WART);
            // Network Null: only when Refined Storage is installed (RS lane).
            if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("refinedstorage")) {
                assertRareNull(helper, tables.getLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.ANCIENT_CITY).getRandomItems(params),
                        dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant.RS, DeepNullTier.GOLD, "RSNull",
                        modItem("refinedstorage:cable"), modItem("refinedstorage:cable"), modItem("refinedstorage:cable"));
                assertNetworkSlots(helper, params, tables, dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant.RS, 36,
                        new Object[][]{{0, "refinedstorage:cable", 2048}, {4, "refinedstorage:cable", 2048}, {5, "refinedstorage:white_cable", 2048},
                                {29, "refinedstorage:black_cable", 2048}, {30, "refinedstorage:importer", 64},
                                {32, "refinedstorage:interface", 64}, {35, "refinedstorage:advanced_processor", 64}});
            }

            dev.deepdaddyttv.deepnullreforged.DeepNullConfig.setLootForTests(false, 20.0D);
            var off = tables.getLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.SIMPLE_DUNGEON).getRandomItems(params);
            helper.assertFalse(off.stream().anyMatch(s -> s.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DeepNullItem
                    || s.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DeepNullPanelItem), "lootInChests off adds nothing: " + off);
        } finally {
            dev.deepdaddyttv.deepnullreforged.DeepNullConfig.setLootForTests(true, 1.0D);
        }
        helper.succeed();
    }

    /** Network Null loads: which slots hold what, how many, and how many slots are used. */
    private static void assertNetworkSlots(GameTestHelper helper, net.minecraft.world.level.storage.loot.LootParams params,
                                           net.minecraft.server.ReloadableServerRegistries.Holder tables,
                                           dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant variant, int usedSlots, Object[][] checks) {
        ItemStack rare = tables.getLootTable(net.minecraft.world.level.storage.loot.BuiltInLootTables.ANCIENT_CITY).getRandomItems(params).stream()
                .filter(s -> DeepNullInventory.getStyleVariant(s) == variant).findFirst().orElse(ItemStack.EMPTY);
        helper.assertFalse(rare.isEmpty(), variant + " in the chest");
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.GOLD, rare, helper.getLevel().registryAccess(), null);
        int used = 0;
        for (int i = 0; i < inventory.getSlots(); i++) if (!inventory.getStackInSlot(i).isEmpty()) used++;
        helper.assertValueEqual(used, usedSlots, variant + " slots used");
        for (Object[] c : checks) {
            int slot = (Integer) c[0];
            helper.assertValueEqual(inventory.getStackInSlot(slot).getItem(), modItem((String) c[1]), variant + " slot " + slot);
            helper.assertValueEqual(inventory.getStackInSlot(slot).getCount(), (Integer) c[2], variant + " slot " + slot + " count");
        }
    }

    private static net.minecraft.world.item.Item modItem(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id));
    }

    private static void assertRareNull(GameTestHelper helper, java.util.List<ItemStack> loot,
                                       dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant variant, DeepNullTier tier, String name,
                                       net.minecraft.world.item.Item... contents) {
        ItemStack rare = loot.stream().filter(s -> DeepNullInventory.getStyleVariant(s) == variant).findFirst().orElse(ItemStack.EMPTY);
        helper.assertFalse(rare.isEmpty(), name + " is in the chest at full chance: " + loot);
        helper.assertValueEqual(((dev.deepdaddyttv.deepnullreforged.item.DeepNullItem) rare.getItem()).tier(), tier, name + " tier");
        helper.assertValueEqual(rare.getHoverName().getString(), name, name + " comes named");
        helper.assertValueEqual(rare.getRarity(), net.minecraft.world.item.Rarity.EPIC, name + " is Epic (legendary) loot");
        DeepNullInventory inventory = new DeepNullInventory(tier, rare, helper.getLevel().registryAccess(), null);
        for (int i = 0; i < contents.length; i++) {
            helper.assertValueEqual(inventory.getStackInSlot(i).getItem(), contents[i], name + " slot " + i);
            helper.assertTrue(!inventory.getStackInSlot(i).isEmpty(), name + " slot " + i + " holds items");
        }
    }
}
