package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.compat.GameTestAsserts;

import dev.deepdaddyttv.deepnullreforged.compat.Stacks;

import dev.deepdaddyttv.deepnullreforged.compat.ByteBufCodecs;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.capability.DeepNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.event.CommonEvents;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode;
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
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import dev.deepdaddyttv.deepnullreforged.compat.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import dev.deepdaddyttv.deepnullreforged.compat.Capabilities;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;

import dev.deepdaddyttv.deepnullreforged.registry.ModCapabilities;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

@GameTestHolder(DeepNullReforged.MODID)
@PrefixGameTestTemplate(false)
public final class DeepNullRegressionGameTests {
    private DeepNullRegressionGameTests() {
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void menu_open_before_held_item_sync_uses_announced_layout(GameTestHelper helper) {
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        for (boolean openingFluid : new boolean[]{false, true}) {
            var deep = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
            var damp = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
            var expected = openingFluid ? damp : deep;
            var tier = openingFluid ? DeepNullTier.REDSTONE : DeepNullTier.EMERALD;
            player.getInventory().setItem(0, openingFluid ? deep : damp);
            var buf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            try {
                buf.writeVarInt(DeepNullMenu.SourceType.ITEM.ordinal());
                buf.writeVarInt((openingFluid ? DeepNullMenu.ViewMode.FLUID : DeepNullMenu.ViewMode.MAIN).ordinal());
                buf.writeVarInt(tier.ordinalId());
                buf.writeVarInt(0);
                buf.writeBlockPos(BlockPos.ZERO);
                buf.writeVarInt(0);
                buf.writeVarInt(0);
                buf.writeBoolean(false);
                ByteBufCodecs.ITEM_STACK.encode(buf, expected);
                var menu = new DeepNullMenu(15, player.getInventory(), buf);
                GameTestAsserts.assertTrue(helper, menu.getDankInventory().isFluidOnly() == openingFluid, "Use server family before mirror arrives");
                GameTestAsserts.assertValueEqual(helper, menu.getStorageSlotCount(), openingFluid ? tier.dampNullTankCount() : tier.slotCount(), "Server layout");
                for (var slot : menu.slots) slot.hasItem();
            } finally {
                buf.release();
            }
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void tier_support_matrix_and_defaults_stay_stable(GameTestHelper helper) {
        DeepNullInventory deepRedstone = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        DeepNullInventory deepIron = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.IRON);
        DeepNullInventory deepDiamond = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.DIAMOND);
        DeepNullInventory deepEmerald = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.EMERALD);
        DeepNullInventory dampRedstone = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);

        GameTestAsserts.assertFalse(helper, deepRedstone.supportsUpgrade(DeepNullUpgradeType.FILTER), "Redstone DeepNull should not support Filter Upgrade");
        GameTestAsserts.assertTrue(helper, deepRedstone.supportsUpgrade(DeepNullUpgradeType.FLUID), "Redstone DeepNull should support Fluid Upgrade");
        GameTestAsserts.assertFalse(helper, deepRedstone.supportsUpgrade(DeepNullUpgradeType.ENERGY), "Redstone DeepNull should not support Energy Upgrade");
        GameTestAsserts.assertTrue(helper, deepIron.supportsUpgrade(DeepNullUpgradeType.FILTER), "Iron DeepNull should support Filter Upgrade");
        GameTestAsserts.assertTrue(helper, deepDiamond.supportsUpgrade(DeepNullUpgradeType.ENERGY), "Diamond DeepNull should support Energy Upgrade");
        GameTestAsserts.assertTrue(helper, deepEmerald.supportsUpgrade(DeepNullUpgradeType.DEEP_ENERGY), "Emerald DeepNull should support Deep Energy Upgrade");
        GameTestAsserts.assertTrue(helper, dampRedstone.supportsUpgrade(DeepNullUpgradeType.SPONGE), "Redstone DampNull should support Sponge Upgrade");
        GameTestAsserts.assertTrue(helper, dampRedstone.supportsUpgrade(DeepNullUpgradeType.GAS), "Redstone DampNull should support Gas Upgrade");
        GameTestAsserts.assertFalse(helper, dampRedstone.supportsUpgrade(DeepNullUpgradeType.FILTER), "DampNull should not expose DeepNull-only upgrades");

        GameTestAsserts.assertTrue(helper, Boolean.TRUE.equals(DeepNullConfig.SERVER_SPEC.getSpec().<net.minecraftforge.common.ForgeConfigSpec.ValueSpec>get("features.voidFullItemsOnPickup").getDefault()), "voidFullItemsOnPickup should default to true");
        GameTestAsserts.assertTrue(helper, Boolean.TRUE.equals(DeepNullConfig.SERVER_SPEC.getSpec().<net.minecraftforge.common.ForgeConfigSpec.ValueSpec>get("features.voidFullFluidsOnSponge").getDefault()), "voidFullFluidsOnSponge should default to true");
        GameTestAsserts.assertValueEqual(helper, DeepNullTier.EMERALD.spongeRangeWidth(), 16, "Emerald sponge width");
        GameTestAsserts.assertValueEqual(helper, DeepNullTier.EMERALD.spongeRangeHeight(), 12, "Emerald sponge height");
        GameTestAsserts.assertValueEqual(helper, DeepNullTier.EMERALD.fluidCapacity(), 512_000, "Emerald DampNull tank capacity");
        GameTestAsserts.assertValueEqual(helper, DeepNullTier.GOLD.dampNullTankCount(), 18, "Gold DampNull tank count");
        GameTestAsserts.assertValueEqual(helper, DeepNullConfig.defaultStoneworksAmount(), 1, "Default Stoneworks amount");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void one_charging_tick_conserves_energy_between_two_finite_nulls(GameTestHelper helper) {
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
        source.getItem().inventoryTick(source, level, player, sourceSlot, player.getInventory().selected == sourceSlot);
        GameTestAsserts.assertValueEqual(helper, new DeepNullInventory(DeepNullTier.EMERALD, player.getInventory().getItem(sourceSlot), level.registryAccess(), null).getEnergyStored(), 0, "Source debited once");
        GameTestAsserts.assertValueEqual(helper, new DeepNullInventory(DeepNullTier.EMERALD, player.getInventory().getItem(9), level.registryAccess(), null).getEnergyStored(), 1000, "Destination credited once");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void extraction_zero_apply_all_and_empty_reset_stay_stable(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        inventory.insertItem(0, new ItemStack(Items.COBBLESTONE, 8), false);
        inventory.insertItem(1, new ItemStack(Items.DIRT, 5), false);

        inventory.setCustomExtractionMinimum(0, 0);
        GameTestAsserts.assertValueEqual(helper, inventory.getExtractionMode(0), ItemExtractionMode.KEEP_NONE, "Slot 0 extraction mode after setting zero");
        GameTestAsserts.assertValueEqual(helper, inventory.getExtractionMinimum(0), 0, "Slot 0 extraction minimum after setting zero");

        GameTestAsserts.assertTrue(helper, inventory.setCustomExtractionMinimumAllOccupied(16), "Apply-all extraction should report a change");
        GameTestAsserts.assertValueEqual(helper, inventory.getExtractionMinimum(0), 16, "Occupied slot 0 extraction minimum");
        GameTestAsserts.assertValueEqual(helper, inventory.getExtractionMinimum(1), 16, "Occupied slot 1 extraction minimum");
        GameTestAsserts.assertValueEqual(helper, inventory.getExtractionMinimum(2), 1, "Empty slots should remain at Keep 1");

        inventory.setStackInSlot(0, ItemStack.EMPTY);
        GameTestAsserts.assertValueEqual(helper, inventory.getExtractionMode(0), ItemExtractionMode.KEEP_16, "A cleared slot keeps its extraction mode");
        GameTestAsserts.assertValueEqual(helper, inventory.getExtractionMinimum(0), 16, "A cleared slot keeps its custom amount");
        DeepNullInventory reopened = new DeepNullInventory(DeepNullTier.REDSTONE, inventory.backingStack(), helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, reopened.getExtractionMinimum(0), 16, "The kept setting survives a save and reload");
        reopened.insertItem(0, new ItemStack(Items.COBBLESTONE, 20), false);
        GameTestAsserts.assertValueEqual(helper, reopened.getExtractionMinimum(0), 16, "Refilling the slot uses the remembered setting");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void style_defaults_variants_and_reset_round_trip(GameTestHelper helper) {
        DeepNullInventory deepInventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.EMERALD);
        int deepDefaultFrame = deepInventory.getFrameColor();
        int deepDefaultGlass = deepInventory.getGlassColor();

        GameTestAsserts.assertFalse(helper, DeepNullInventory.hasCustomStyle(deepInventory.backingStack()), "Fresh DeepNull should not be marked as custom styled");
        deepInventory.setStyle(deepDefaultFrame, deepDefaultGlass, StyleGlassVariant.CREEPER);

        DeepNullInventory deepReload = new DeepNullInventory(DeepNullTier.EMERALD, deepInventory.backingStack(), helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, deepReload.getStyleVariant(), StyleGlassVariant.CREEPER, "DeepNull secret variant should persist");

        deepReload.setStyleColors(0x123456, 0x654321);
        DeepNullInventory recoloredDeep = new DeepNullInventory(DeepNullTier.EMERALD, deepInventory.backingStack(), helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, recoloredDeep.getStyleVariant(), StyleGlassVariant.CREEPER, "Recoloring should keep the DeepNull variant");
        GameTestAsserts.assertValueEqual(helper, recoloredDeep.getFrameColor(), 0x123456, "DeepNull custom frame color");
        GameTestAsserts.assertValueEqual(helper, recoloredDeep.getGlassColor(), 0x654321, "DeepNull custom glass color");

        recoloredDeep.resetStyleColors();
        DeepNullInventory resetDeep = new DeepNullInventory(DeepNullTier.EMERALD, deepInventory.backingStack(), helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertFalse(helper, DeepNullInventory.hasCustomStyle(resetDeep.backingStack()), "Reset DeepNull should no longer be marked as custom styled");
        GameTestAsserts.assertValueEqual(helper, resetDeep.getStyleVariant(), StyleGlassVariant.DEFAULT, "Reset DeepNull variant");
        GameTestAsserts.assertValueEqual(helper, resetDeep.getFrameColor(), deepDefaultFrame, "Reset DeepNull frame color");
        GameTestAsserts.assertValueEqual(helper, resetDeep.getGlassColor(), deepDefaultGlass, "Reset DeepNull glass color");

        DeepNullInventory dampInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.LAPIS);
        int dampDefaultFrame = dampInventory.getFrameColor();
        int dampDefaultGlass = dampInventory.getGlassColor();
        dampInventory.setStyle(dampDefaultFrame, dampDefaultGlass, StyleGlassVariant.FISH);

        DeepNullInventory dampReload = new DeepNullInventory(DeepNullTier.LAPIS, dampInventory.backingStack(), helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, dampReload.getStyleVariant(), StyleGlassVariant.FISH, "DampNull secret variant should persist");
        dampReload.resetStyleColors();
        DeepNullInventory resetDamp = new DeepNullInventory(DeepNullTier.LAPIS, dampInventory.backingStack(), helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, resetDamp.getStyleVariant(), StyleGlassVariant.DEFAULT, "Reset DampNull variant");
        GameTestAsserts.assertValueEqual(helper, resetDamp.getFrameColor(), dampDefaultFrame, "Reset DampNull frame color");
        GameTestAsserts.assertValueEqual(helper, resetDamp.getGlassColor(), dampDefaultGlass, "Reset DampNull glass color");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void pickup_overflow_void_logic_only_matches_existing_full_slots(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);

        ItemStack fullCobble = new ItemStack(Items.COBBLESTONE);
        fullCobble.setCount(inventory.getSlotLimit(0));
        inventory.setStackInSlot(0, fullCobble);

        GameTestAsserts.assertTrue(helper, inventory.shouldVoidOverflowingPickup(new ItemStack(Items.COBBLESTONE)), "Matching full slot should void pickup overflow");
        GameTestAsserts.assertFalse(helper, inventory.shouldVoidOverflowingPickup(new ItemStack(Items.DIRT)), "Unstored item should not void on pickup");

        ItemStack notFullCobble = new ItemStack(Items.COBBLESTONE);
        notFullCobble.setCount(inventory.getSlotLimit(0) - 1);
        inventory.setStackInSlot(0, notFullCobble);
        GameTestAsserts.assertFalse(helper, inventory.shouldVoidOverflowingPickup(new ItemStack(Items.COBBLESTONE)), "Non-full matching slot should still accept pickup");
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

        ItemEntity matchingOverflow = itemInTestArea(helper, 1.5D, 1.5D, 1.5D, new ItemStack(Items.COBBLESTONE, 5));
        helper.getLevel().addFreshEntity(matchingOverflow);
        EntityItemPickupEvent matchingEvent = new EntityItemPickupEvent(player, matchingOverflow);
        new CommonEvents().onItemPickup(matchingEvent);

        GameTestAsserts.assertTrue(helper, matchingEvent.isCanceled(), "Matching overflow pickup should be blocked after DeepNull handles it");
        GameTestAsserts.assertTrue(helper, matchingOverflow.isRemoved(), "Matching overflow item should be discarded after being voided");
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getCount(), inventory.getSlotLimit(0), "Voiding overflow must not change the stored full stack");

        ItemEntity unrelatedPickup = itemInTestArea(helper, 2.5D, 1.5D, 1.5D, new ItemStack(Items.DIRT, 3));
        helper.getLevel().addFreshEntity(unrelatedPickup);
        EntityItemPickupEvent unrelatedEvent = new EntityItemPickupEvent(player, unrelatedPickup);
        new CommonEvents().onItemPickup(unrelatedEvent);

        GameTestAsserts.assertFalse(helper, unrelatedEvent.isCanceled(), "Unrelated pickups should remain untouched by overflow void logic");
        GameTestAsserts.assertFalse(helper, unrelatedPickup.isRemoved(), "Unrelated pickups should not be discarded");
        GameTestAsserts.assertValueEqual(helper, unrelatedPickup.getItem().getCount(), 3, "Unrelated pickup stack should remain unchanged");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void pickup_into_a_nearly_full_null_without_void_adds_only_the_rest_to_the_inventory(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, deepNullStack);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        int limit = inventory.getSlotLimit(0);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, limit - 12));

        ItemEntity pickup = itemInTestArea(helper, 1.5D, 1.5D, 1.5D, new ItemStack(Items.COBBLESTONE, 20));
        pickup.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(pickup);
        boolean voidBefore = DeepNullConfig.voidFullItemsOnPickup();
        DeepNullConfig.setVoidFullItemsOnPickupForTests(false);
        try {
            pickup.playerTouch(player);
        } finally {
            DeepNullConfig.setVoidFullItemsOnPickupForTests(voidBefore);
        }

        var after = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, after.getStackInSlot(0).getCount(), limit, "The Null fills to its limit");
        int carried = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(Items.COBBLESTONE)) carried += stack.getCount();
        }
        GameTestAsserts.assertValueEqual(helper, carried, 8, "Only the 8 that didn't fit go into the inventory");
        GameTestAsserts.assertTrue(helper, pickup.isRemoved() || pickup.getItem().isEmpty(), "Nothing is left on the ground");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void pickup_overflow_with_a_filter_and_void_off_goes_to_the_inventory(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        player.getInventory().setItem(0, deepNullStack);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.EMERALD, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.FILTER.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER));
        inventory = new DeepNullInventory(DeepNullTier.EMERALD, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.setFilterMode(DeepNullFilterMode.BLACKLIST);
        int limit = inventory.getSlotLimit(0);
        inventory.setStackInSlot(0, new ItemStack(Items.EMERALD_BLOCK, limit - 2));

        boolean voidBefore = DeepNullConfig.voidFullItemsOnPickup();
        DeepNullConfig.setVoidFullItemsOnPickupForTests(false);
        int carried;
        try {
            ItemEntity first = itemInTestArea(helper, 1.5D, 1.5D, 1.5D, new ItemStack(Items.EMERALD_BLOCK, 5));
            first.setNoPickUpDelay();
            helper.getLevel().addFreshEntity(first);
            first.playerTouch(player);
            ItemEntity second = itemInTestArea(helper, 1.5D, 1.5D, 1.5D, new ItemStack(Items.EMERALD_BLOCK, 3));
            second.setNoPickUpDelay();
            helper.getLevel().addFreshEntity(second);
            second.playerTouch(player);
        } finally {
            DeepNullConfig.setVoidFullItemsOnPickupForTests(voidBefore);
        }
        var after = new DeepNullInventory(DeepNullTier.EMERALD, deepNullStack, helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, after.getStackInSlot(0).getCount(), limit, "The slot fills to its limit");
        carried = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(Items.EMERALD_BLOCK)) carried += stack.getCount();
        }
        int elsewhere = 0;
        for (int slot = 1; slot < after.getSlots(); slot++) {
            if (after.getStackInSlot(slot).is(Items.EMERALD_BLOCK)) elsewhere += after.getStackInSlot(slot).getCount();
        }
        GameTestAsserts.assertValueEqual(helper, elsewhere, 0, "The overflow never starts a second Null slot");
        GameTestAsserts.assertValueEqual(helper, carried, 6, "The 3 + 3 that didn't fit go to the inventory, nothing is voided");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void pickup_overflow_with_a_filter_and_void_on_is_voided(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        player.getInventory().setItem(0, deepNullStack);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.EMERALD, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.FILTER.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER));
        inventory = new DeepNullInventory(DeepNullTier.EMERALD, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.setFilterMode(DeepNullFilterMode.BLACKLIST);
        int limit = inventory.getSlotLimit(0);
        inventory.setStackInSlot(0, new ItemStack(Items.EMERALD_BLOCK, limit - 2));

        boolean voidBefore = DeepNullConfig.voidFullItemsOnPickup();
        DeepNullConfig.setVoidFullItemsOnPickupForTests(true);
        ItemEntity pickup = itemInTestArea(helper, 1.5D, 1.5D, 1.5D, new ItemStack(Items.EMERALD_BLOCK, 5));
        try {
            pickup.setNoPickUpDelay();
            helper.getLevel().addFreshEntity(pickup);
            pickup.playerTouch(player);
        } finally {
            DeepNullConfig.setVoidFullItemsOnPickupForTests(voidBefore);
        }
        var after = new DeepNullInventory(DeepNullTier.EMERALD, deepNullStack, helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, after.getStackInSlot(0).getCount(), limit, "The slot fills to its limit");
        for (int slot = 1; slot < after.getSlots(); slot++) {
            GameTestAsserts.assertTrue(helper, after.getStackInSlot(slot).isEmpty(), "The overflow never starts a second Null slot (slot " + slot + ")");
        }
        int carried = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(Items.EMERALD_BLOCK)) carried += player.getInventory().getItem(slot).getCount();
        }
        GameTestAsserts.assertValueEqual(helper, carried, 0, "The 3 that didn't fit are voided, not carried");
        GameTestAsserts.assertTrue(helper, pickup.isRemoved(), "Nothing is left on the ground");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void player_tossed_items_get_a_five_second_pickup_delay(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, deepNullStack);

        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 8));

        ItemEntity tossed = itemInTestArea(helper, 1.5D, 1.5D, 1.5D, new ItemStack(Items.COBBLESTONE, 2));
        helper.getLevel().addFreshEntity(tossed);

        new CommonEvents().onItemToss(new ItemTossEvent(tossed, player));
        EntityItemPickupEvent pickupEvent = new EntityItemPickupEvent(player, tossed);
        new CommonEvents().onItemPickup(pickupEvent);

        CompoundTag saved = tossed.saveWithoutId(new CompoundTag());
        GameTestAsserts.assertValueEqual(helper, (int) saved.getShort("PickupDelay"), 100, "Eligible player-tossed items should wait five seconds before pickup");
        GameTestAsserts.assertTrue(helper, saved.hasUUID("Thrower"), "Player-tossed items should keep the throwing player recorded");
        GameTestAsserts.assertTrue(helper, player.getUUID().equals(saved.getUUID("Thrower")), "Player-tossed items should record the tossing player's UUID");
        GameTestAsserts.assertFalse(helper, pickupEvent.isCanceled(), "Thrown items should not be absorbed by DeepNull while pickup delay is active");
        GameTestAsserts.assertFalse(helper, tossed.isRemoved(), "Thrown item entity should remain while pickup delay is active");
        GameTestAsserts.assertValueEqual(helper, tossed.getItem().getCount(), 2, "Thrown stack should remain unchanged while pickup delay is active");
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getCount(), 8, "Stored DeepNull contents should not change during thrown-item pickup delay");
        tossed.setNoGravity(true);
        tossed.setDeltaMovement(Vec3.ZERO);
        for (int tick = 0; tick < 99; tick++) tossed.tick();
        new CommonEvents().onItemPickup(new EntityItemPickupEvent(player, tossed));
        GameTestAsserts.assertFalse(helper, tossed.isRemoved(), "Pickup must still be blocked at tick 99");
        tossed.tick();
        new CommonEvents().onItemPickup(new EntityItemPickupEvent(player, tossed));
        GameTestAsserts.assertTrue(helper, tossed.isRemoved(), "The DeepNull must accept the tossed stack at tick 100");
        var afterPickup = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, afterPickup.getStackInSlot(0).getCount(), 10, "Pickup must add exactly the two tossed items");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void incompatible_player_tossed_items_keep_vanilla_pickup_delay(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, deepNullStack);

        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 8));

        ItemEntity tossed = itemInTestArea(helper, 1.5D, 1.5D, 1.5D, new ItemStack(Items.DIRT, 2));
        helper.getLevel().addFreshEntity(tossed);

        new CommonEvents().onItemToss(new ItemTossEvent(tossed, player));

        CompoundTag saved = tossed.saveWithoutId(new CompoundTag());
        GameTestAsserts.assertTrue(helper, !saved.hasUUID("Thrower"), "Incompatible tossed items should not be claimed by DeepNull");
        GameTestAsserts.assertTrue(helper, saved.getShort("PickupDelay") < 200, "Incompatible tossed items should keep the vanilla pickup delay");
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getCount(), 8, "Stored DeepNull contents should not change when tossed item is incompatible");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void visible_item_capability_round_trip_preserves_large_stored_counts(GameTestHelper helper) throws ReflectiveOperationException {
        ItemStack deepNullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 250));

        Method createItemHandler = ModCapabilities.class.getDeclaredMethod("createItemHandler", ItemStack.class);
        createItemHandler.setAccessible(true);
        IItemHandler visibleHandler = (IItemHandler) createItemHandler.invoke(null, deepNullStack);

        GameTestAsserts.assertTrue(helper, visibleHandler instanceof IItemHandlerModifiable, "Visible item capability should be mutable");
        GameTestAsserts.assertValueEqual(helper, visibleHandler.getStackInSlot(0).getCount(), 250, "Visible item capability should expose the full stored stack count");

        ItemStack roundTripped = visibleHandler.getStackInSlot(0).copy();
        ((IItemHandlerModifiable) visibleHandler).setStackInSlot(0, roundTripped);

        DeepNullInventory reloaded = new DeepNullInventory(DeepNullTier.REDSTONE, deepNullStack, helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, reloaded.getStackInSlot(0).getCount(), 250, "Round-tripping a visible stored stack should not collapse it to one vanilla stack");
        GameTestAsserts.assertValueEqual(helper, visibleHandler.getSlotLimit(0), inventory.getSlotLimit(0), "Visible item capability should report the full DeepNull slot capacity");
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

        ItemEntity dropped = itemInTestArea(helper, 1.5D, 1.5D, 1.5D, new ItemStack(Items.COBBLESTONE, 4));
        helper.getLevel().addFreshEntity(dropped);
        EntityItemPickupEvent pickupEvent = new EntityItemPickupEvent(player, dropped);
        new CommonEvents().onItemPickup(pickupEvent);

        GameTestAsserts.assertFalse(helper, pickupEvent.isCanceled(), "Global auto-pickup disable should leave pickup handling untouched");
        GameTestAsserts.assertFalse(helper, dropped.isRemoved(), "Global auto-pickup disable should not consume the dropped entity");
        GameTestAsserts.assertValueEqual(helper, dropped.getItem().getCount(), 4, "Dropped stack should remain unchanged while global auto-pickup is disabled");
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getCount(), 8, "Stored stack should not change when global auto-pickup is disabled");

        DeepNullPlayerState.setGlobalAutoPickupEnabled(player, true);
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void construction_stick_accounts_for_survival_placements(GameTestHelper helper) {
        if (!net.minecraftforge.fml.ModList.get().isLoaded("constructionstick")) {
            helper.succeed();
            return;
        }
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        BlockPos face = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(face.getX() + 0.5, face.getY() - 1, face.getZ() + 3.5);
        player.setYRot(180);
        player.setXRot(0);
        Item stick = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("constructionstick:diamond_stick"));
        ItemStack tool = new ItemStack(stick);
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        var hit = new BlockHitResult(Vec3.atCenterOf(face).add(0, 0, 0.5), Direction.SOUTH, face, false);
        var nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        var inv = new DeepNullInventory(DeepNullTier.EMERALD, nullStack, helper.getLevel().registryAccess(), null);
        inv.setStackInSlot(0, new ItemStack(Items.QUARTZ_BLOCK, 317));
        for (boolean withNull : new boolean[]{false, true}) {
            player.getInventory().setItem(10, withNull ? ItemStack.EMPTY : new ItemStack(Items.QUARTZ_BLOCK, 16));
            player.setItemInHand(InteractionHand.OFF_HAND, withNull ? nullStack : ItemStack.EMPTY);
            for (int dx = -1; dx <= 1; dx++) {
                helper.getLevel().setBlockAndUpdate(face.offset(dx, 0, 0), Blocks.QUARTZ_BLOCK.defaultBlockState());
                helper.getLevel().setBlockAndUpdate(face.offset(dx, 0, 1), Blocks.AIR.defaultBlockState());
            }
            tool.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            for (int dx = -1; dx <= 1; dx++) GameTestAsserts.assertTrue(helper, helper.getLevel().getBlockState(face.offset(dx, 0, 1)).is(Blocks.QUARTZ_BLOCK), "Stick should place three blocks");
            if (withNull) {
                var actual = new DeepNullInventory(DeepNullTier.EMERALD, player.getOffhandItem(), helper.getLevel().registryAccess(), null);
                GameTestAsserts.assertValueEqual(helper, actual.getStackInSlot(0).getCount(), 314, "Three stored quartz consumed");
            } else {
                GameTestAsserts.assertValueEqual(helper, player.getInventory().countItem(Items.QUARTZ_BLOCK), 13, "Control: three loose quartz consumed");
            }
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void held_item_handler_debits_the_actual_offhand_null(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack stack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        player.setItemInHand(InteractionHand.OFF_HAND, stack);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.EMERALD, stack, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.QUARTZ_BLOCK, 317));
        var handler = Capabilities.item(player.getOffhandItem(), Capabilities.ItemHandler.ITEM);
        GameTestAsserts.assertTrue(helper, handler != null, "Held Null exposes an item handler");
        GameTestAsserts.assertValueEqual(helper, handler.extractItem(0, 3, true).getCount(), 3, "Simulated extraction offered");
        GameTestAsserts.assertValueEqual(helper, new DeepNullInventory(DeepNullTier.EMERALD, player.getOffhandItem(), helper.getLevel().registryAccess(), null)
                .getStackInSlot(0).getCount(), 317, "Simulation leaves stock alone");
        GameTestAsserts.assertValueEqual(helper, handler.extractItem(0, 3, false).getCount(), 3, "Construction Sticks extraction");
        GameTestAsserts.assertValueEqual(helper, new DeepNullInventory(DeepNullTier.EMERALD, player.getOffhandItem(), helper.getLevel().registryAccess(), null)
                .getStackInSlot(0).getCount(), 314, "Three placements must debit the actual offhand Null");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dampnull_menu_stacked_bucket_click_conserves_contents(GameTestHelper helper) {
        verifyMenuBucketAccounting(helper, Items.WATER_BUCKET);
        if (net.minecraftforge.fml.ModList.get().isLoaded("allthemodium")) {
            Item soulBucket = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("allthemodium:soul_lava_bucket"));
            GameTestAsserts.assertTrue(helper, soulBucket != Items.AIR, "Allthemodium must register its Soul Lava bucket");
            verifyMenuBucketAccounting(helper, soulBucket);
        }
        helper.succeed();
    }

    private static void verifyMenuBucketAccounting(GameTestHelper helper, Item bucket) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().setItem(0, DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD));
        var menu = DeepNullMenu.forItem(41, player.getInventory(), 0, DeepNullTier.EMERALD, DeepNullMenu.ViewMode.FLUID);
        ItemStack filled = new ItemStack(bucket, 8);
        menu.setCarried(filled);
        menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        GameTestAsserts.assertValueEqual(helper, menu.getCarried().getCount(), 7, "Leave seven filled buckets on cursor");
        GameTestAsserts.assertTrue(helper, menu.getCarried().is(bucket), "Cursor retains the filled bucket type");
        GameTestAsserts.assertValueEqual(helper, player.getInventory().countItem(Items.BUCKET), 1, "Return one empty bucket");
        GameTestAsserts.assertValueEqual(helper, menu.getDankInventory().getFluidInSlot(0).getAmount(), 1000, "Deposit one bucket");
        var deposited = menu.getDankInventory().getFluidInSlot(0);
        menu.getDankInventory().fillFluid(0, Stacks.copyWithAmount(deposited, menu.getDankInventory().getFluidCapacity() - 1001), false);
        int before = menu.getDankInventory().getFluidInSlot(0).getAmount();
        menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        GameTestAsserts.assertValueEqual(helper, menu.getDankInventory().getFluidInSlot(0).getAmount(), before, "A bucket cannot be partially emptied");
        GameTestAsserts.assertValueEqual(helper, menu.getCarried().getCount(), 7, "Rejected transfer retains filled buckets");
        menu.getDankInventory().drainFluid(Stacks.copyWithAmount(deposited, before), false);
        player.getInventory().setItem(9, menu.getCarried());
        menu.setCarried(ItemStack.EMPTY);
        menu.quickMoveStack(player, menu.getPlayerInventorySlotStartIndex());
        GameTestAsserts.assertValueEqual(helper, player.getInventory().getItem(9).getCount(), 6, "Shift-click consumes one filled bucket");
        GameTestAsserts.assertValueEqual(helper, player.getInventory().countItem(Items.BUCKET), 2, "Shift-click returns one empty bucket");
        GameTestAsserts.assertValueEqual(helper, menu.getDankInventory().getFluidInSlot(0).getAmount(), 1000, "Shift-click deposits one bucket");
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dampnull_right_click_picks_up_a_water_source(GameTestHelper helper) {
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

        GameTestAsserts.assertFalse(helper, helper.getLevel().getFluidState(helper.absolutePos(sourcePos)).isSource(), "The water source is taken");
        var tanks = new DeepNullInventory(DeepNullTier.REDSTONE, player.getItemInHand(InteractionHand.MAIN_HAND), helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, tanks.getFluidInSlot(0).getAmount(), 1000, "The DampNull holds the 1000 mB it picked up");
        GameTestAsserts.assertTrue(helper, tanks.getFluidInSlot(0).getFluid() == Fluids.WATER, "It holds water");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dampnull_places_fluid_next_to_a_replaceable_block_like_a_bucket(GameTestHelper helper) {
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
        net.minecraft.world.level.block.Block[] blocks = {Blocks.GRASS, Blocks.SNOW};
        for (int i = 0; i < spots.length; i++) {
            helper.setBlock(spots[i].below(), Blocks.DIRT);
            helper.setBlock(spots[i], blocks[i]);
            BlockPos absolute = helper.absolutePos(spots[i]);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
            ((DeepNullItem) player.getItemInHand(InteractionHand.MAIN_HAND).getItem()).useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            GameTestAsserts.assertTrue(helper, helper.getLevel().getBlockState(absolute).is(blocks[i]), "The clicked " + blocks[i] + " is kept");
            GameTestAsserts.assertTrue(helper, helper.getLevel().getFluidState(absolute.above()).is(Fluids.WATER), "The water is placed on the clicked face of " + blocks[i]);
        }

        // A waterloggable block takes the water in place.
        BlockPos slabPos = new BlockPos(3, 2, 1);
        helper.setBlock(slabPos.below(), Blocks.STONE);
        helper.setBlock(slabPos, Blocks.STONE_SLAB);
        BlockPos absoluteSlab = helper.absolutePos(slabPos);
        BlockHitResult slabHit = new BlockHitResult(Vec3.atCenterOf(absoluteSlab), Direction.UP, absoluteSlab, false);
        ((DeepNullItem) player.getItemInHand(InteractionHand.MAIN_HAND).getItem()).useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, slabHit));
        GameTestAsserts.assertTrue(helper, helper.getLevel().getBlockState(absoluteSlab).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED), "The slab is waterlogged");
        var after = new DeepNullInventory(DeepNullTier.REDSTONE, player.getItemInHand(InteractionHand.MAIN_HAND), helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, after.getFluidInSlot(0).getAmount(), 1000, "Three buckets were used");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_source_the_dampnull_cannot_store_is_put_back(GameTestHelper helper) {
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
        GameTestAsserts.assertFalse(helper, stored, "Full lava tanks can't take water");
        GameTestAsserts.assertTrue(helper, helper.getLevel().getFluidState(absolute).isSource(), "The water source is put back");

        // The block handed back an item that holds no fluid (not a bucket the DampNull understands).
        helper.getLevel().setBlock(absolute, Blocks.AIR.defaultBlockState(), 3);
        FluidStack fromItem = DeepNullItem.fluidInPickedUpItem(new ItemStack(Items.POWDER_SNOW_BUCKET));
        GameTestAsserts.assertTrue(helper, fromItem.isEmpty(), "Powder snow has no fluid");
        GameTestAsserts.assertFalse(helper, DeepNullItem.storeOrRestorePickedUpSource(helper.getLevel(), absolute, original, fromItem, tanks, dampNull, plan), "Nothing to store");
        GameTestAsserts.assertTrue(helper, helper.getLevel().getFluidState(absolute).isSource(), "The water source is put back again");
        for (int tank = 0; tank < tanks.getFluidSlotCount(); tank++) {
            GameTestAsserts.assertValueEqual(helper, tanks.getFluidInSlot(tank).getAmount(), tanks.getFluidCapacity(), "Tank " + tank + " is unchanged");
        }

        // A different fluid than planned goes to a tank that fits it.
        ItemStack emptyDamp = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory empty = new DeepNullInventory(DeepNullTier.REDSTONE, emptyDamp, helper.getLevel().registryAccess(), null);
        empty.fillFluid(0, new FluidStack(Fluids.WATER, 1000), false);
        helper.getLevel().setBlock(absolute, Blocks.AIR.defaultBlockState(), 3);
        FluidStack lava = DeepNullItem.fluidInPickedUpItem(new ItemStack(Items.LAVA_BUCKET));
        GameTestAsserts.assertTrue(helper, DeepNullItem.storeOrRestorePickedUpSource(helper.getLevel(), absolute, original, lava, empty, emptyDamp, plan), "Lava fits in an empty tank");
        GameTestAsserts.assertValueEqual(helper, empty.getFluidInSlot(1).getAmount(), 1000, "The lava went into the next tank");
        GameTestAsserts.assertTrue(helper, helper.getLevel().getBlockState(absolute).isAir(), "A stored pickup isn't put back");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dampnull_fluid_storage_round_trip(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.IRON);
        GameTestAsserts.assertTrue(helper, inventory.supportsFluidStorage(), "DampNull should support fluid storage");
        GameTestAsserts.assertValueEqual(helper, inventory.getFluidSlotCount(), DeepNullTier.IRON.dampNullTankCount(), "DampNull tank count");

        int filled = inventory.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME * 2), false);
        GameTestAsserts.assertValueEqual(helper, filled, FluidType.BUCKET_VOLUME * 2, "Filled water amount");
        GameTestAsserts.assertValueEqual(helper, inventory.getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME * 2, "Stored water amount");

        FluidStack drained = inventory.drainFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);
        GameTestAsserts.assertValueEqual(helper, drained.getAmount(), FluidType.BUCKET_VOLUME, "Drained water amount");
        GameTestAsserts.assertValueEqual(helper, inventory.getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME, "Remaining water amount");

        GameTestAsserts.assertValueEqual(helper, inventory.getChemicalInSlot(0), StoredChemical.EMPTY, "Filling fluid should not populate chemical storage");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dampnull_item_fluid_capability_fills_only_selected_tank(GameTestHelper helper) {
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, dampNull, helper.getLevel().registryAccess(), null);
        inventory.setSelectedSlot(2);

        DeepNullFluidHandler handler = new DeepNullFluidHandler(inventory, dampNull, true);
        int filled = handler.fill(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME * 3), net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);

        GameTestAsserts.assertValueEqual(helper, filled, FluidType.BUCKET_VOLUME * 3, "Held DampNull capability should accept the fluid");
        GameTestAsserts.assertTrue(helper, inventory.getFluidInSlot(0).isEmpty(), "Held DampNull capability should not spread the fill into tank 0");
        GameTestAsserts.assertTrue(helper, inventory.getFluidInSlot(1).isEmpty(), "Held DampNull capability should not spread the fill into tank 1");
        GameTestAsserts.assertValueEqual(helper, inventory.getFluidInSlot(2).getAmount(), FluidType.BUCKET_VOLUME * 3, "Held DampNull capability should fill only the selected tank");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void empty_whitelist_rejects_items_while_empty_blacklist_allows_them(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.IRON);
        inventory.getUpgradeHandler().setStackInSlot(
                DeepNullUpgradeType.FILTER.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER)
        );

        GameTestAsserts.assertValueEqual(helper, inventory.getFilterMode(), DeepNullFilterMode.BLACKLIST, "A new filter starts as an empty blacklist");
        GameTestAsserts.assertTrue(helper, inventory.isItemValid(0, new ItemStack(Items.COBBLESTONE)), "A new filter lets items in");
        inventory.setFilterMode(DeepNullFilterMode.WHITELIST);
        GameTestAsserts.assertFalse(helper, inventory.isItemValid(0, new ItemStack(Items.COBBLESTONE)), "An empty whitelist should reject incoming items");
        inventory.setFilterMode(DeepNullFilterMode.BLACKLIST);
        GameTestAsserts.assertTrue(helper, inventory.isItemValid(0, new ItemStack(Items.COBBLESTONE)), "An empty blacklist should allow incoming items");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void ender_linked_dampnull_render_preview_uses_mirrored_fluid(GameTestHelper helper) {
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
        DeepNullInventory.SelectedRenderPreview preview = DeepNullInventory.peekSelectedForRender(heldDampNull, true, helper.getLevel().registryAccess());
        GameTestAsserts.assertTrue(helper, preview.fluidStack().getFluid() == Fluids.LAVA, "Linked DampNull preview should use the dock's mirrored fluid");
        GameTestAsserts.assertValueEqual(helper, preview.fluidStack().getAmount(), FluidType.BUCKET_VOLUME, "Linked DampNull preview should preserve the mirrored fluid amount");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void ender_only_inventory_tick_refreshes_linked_mirror(GameTestHelper helper) {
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

        DeepNullInventory.SelectedRenderPreview stalePreview = DeepNullInventory.peekSelectedForRender(heldDeepNull, false, helper.getLevel().registryAccess());
        GameTestAsserts.assertTrue(helper, stalePreview.itemStack().is(Items.COBBLESTONE), "Held mirror should remain stale until its scheduled inventory tick");

        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        int tickSlot = Math.floorMod((int) helper.getLevel().getGameTime(), 5);
        player.getInventory().setItem(tickSlot, heldDeepNull);
        ItemStack tickingStack = player.getInventory().getItem(tickSlot);
        ((DeepNullItem) tickingStack.getItem()).inventoryTick(tickingStack, helper.getLevel(), player, tickSlot, true);

        DeepNullInventory.SelectedRenderPreview refreshedPreview = DeepNullInventory.peekSelectedForRender(tickingStack, false, helper.getLevel().registryAccess());
        GameTestAsserts.assertTrue(helper, refreshedPreview.itemStack().is(Items.DIRT), "An Ender-only DeepNull should refresh its linked dock mirror during inventory tick");
        GameTestAsserts.assertValueEqual(helper, refreshedPreview.itemStack().getCount(), 7, "The refreshed mirror should preserve the docked stack count");
        helper.succeed();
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
        GameTestAsserts.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 6, "Installing Ender Upgrade should merge the handheld items into the dock");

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
        GameTestAsserts.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 5, "Placing from a linked handheld DeepNull must decrement the docked inventory");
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
        GameTestAsserts.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(mergedDock, Items.COBBLESTONE), 12, "Ender install should combine matching item counts");
        GameTestAsserts.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(mergedDock, Items.DIRT), 3, "Ender install should preserve distinct handheld items");
        DeepNullInventory mirroredHeld = new DeepNullInventory(DeepNullTier.REDSTONE, heldDeepNull, helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(mirroredHeld, Items.COBBLESTONE), 12, "Handheld mirror should immediately reflect the merged dock");
        GameTestAsserts.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(mirroredHeld, Items.DIRT), 3, "Handheld mirror should include all merged item types");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void malformed_render_storage_returns_an_empty_preview(GameTestHelper helper) {
        ItemStack dampNull = DeepNullGameTestSupport.dampNullStack(DeepNullTier.REDSTONE);
        CustomData.update(dampNull, tag -> {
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

        DeepNullInventory.SelectedRenderPreview preview = DeepNullInventory.peekSelectedForRender(dampNull, true, helper.getLevel().registryAccess());
        GameTestAsserts.assertTrue(helper, preview.fluidStack().isEmpty(), "Malformed fluid render data should produce an empty preview");
        GameTestAsserts.assertTrue(helper, preview.chemicalStack().isEmpty(), "Malformed chemical render data should produce an empty preview");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dampnull_gas_upgrade_rejects_normal_fluid_insertion(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.GAS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS));

        GameTestAsserts.assertFalse(helper, inventory.acceptsNormalFluids(), "Gas-upgraded DampNulls should reject normal fluid insertion");
        GameTestAsserts.assertValueEqual(helper, inventory.findFluidInsertSlot(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME)), -1, "Gas-upgraded DampNulls should not expose a fluid insert slot");
        GameTestAsserts.assertValueEqual(helper, inventory.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false), 0, "Gas-upgraded DampNulls should not accept water fills");

        DeepNullFluidHandler handler = new DeepNullFluidHandler(inventory, inventory.backingStack(), true);
        GameTestAsserts.assertFalse(helper, handler.isFluidValid(0, new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME)), "Held DampNull fluid capability should reject normal fluid insertion when Gas Upgrade is installed");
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

        DeepNullDockBlock.FluidContainerTransfer emptiedBucket = DeepNullDockBlock.transferFluidContainerWithDockedDampNull(
                dock,
                new ItemStack(Items.WATER_BUCKET),
                false
        );
        GameTestAsserts.assertTrue(helper, emptiedBucket != null && emptiedBucket.heldStack().is(Items.BUCKET), "Docked DampNull should accept a water bucket and return an empty bucket");
        GameTestAsserts.assertTrue(helper, emptiedBucket.returnedContainer().isEmpty(), "A single transferred bucket should stay in the hand");

        DeepNullInventory filledInventory = dock.createInventory();
        GameTestAsserts.assertValueEqual(helper, filledInventory.getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME, "Docked DampNull should receive bucket fluid into the selected tank");

        DeepNullDockBlock.FluidContainerTransfer refilledBucket = DeepNullDockBlock.transferFluidContainerWithDockedDampNull(
                dock,
                new ItemStack(Items.BUCKET),
                false
        );
        GameTestAsserts.assertTrue(helper, refilledBucket != null && refilledBucket.heldStack().is(Items.WATER_BUCKET), "Docked DampNull should fill an empty bucket from the selected tank");
        GameTestAsserts.assertTrue(helper, refilledBucket.returnedContainer().isEmpty(), "A single filled bucket should stay in the hand");

        DeepNullInventory drainedInventory = dock.createInventory();
        GameTestAsserts.assertTrue(helper, drainedInventory.getFluidInSlot(0).isEmpty(), "Docked DampNull should drain the transferred fluid back out");
        helper.succeed();
    }

    // The hopper needs about 8 ticks per item, and the check waits 120 ticks, past the 100-tick default.
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void hopper_pulls_from_a_dock_with_auto_export_off_and_respects_extraction_settings(GameTestHelper helper) {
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
        GameTestAsserts.assertFalse(helper, dock.isAutoExportEnabled(), "Auto-Export is off");

        helper.runAfterDelay(120, () -> {
            DeepNullInventory after = dock.createInventory();
            GameTestAsserts.assertValueEqual(helper, after.getStackInSlot(0).getCount(), 1, "Keep 1 leaves one cobblestone in the docked Null");
            GameTestAsserts.assertValueEqual(helper, after.getStackInSlot(1).getCount(), 1, "Keep 1 leaves one dirt in the docked Null");
            GameTestAsserts.assertValueEqual(helper, after.getStackInSlot(2).getCount(), 2, "Keep All gives the hopper nothing");
            // 1.20.1's assertContainerContains only passes when the container holds exactly one of the item.
            var hopper = (net.minecraft.world.level.block.entity.HopperBlockEntity) helper.getBlockEntity(hopperPos);
            GameTestAsserts.assertValueEqual(helper, hopper.countItem(Items.COBBLESTONE), 3, "The hopper takes all but one cobblestone");
            GameTestAsserts.assertValueEqual(helper, hopper.countItem(Items.DIRT), 2, "The hopper takes all but one dirt");
            GameTestAsserts.assertValueEqual(helper, hopper.countItem(Items.SAND), 0, "The hopper takes no sand from a Keep All slot");
            helper.succeed();
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void auto_export_pushes_stored_items_into_a_chest_within_keep_rules(GameTestHelper helper) {
        BlockPos dockPos = new BlockPos(1, 1, 1);
        BlockPos chestPos = new BlockPos(2, 1, 1);
        BlockPos otherDockPos = new BlockPos(0, 1, 1);
        helper.setBlock(dockPos.below(), Blocks.STONE);
        helper.setBlock(chestPos, Blocks.CHEST);
        helper.setBlock(otherDockPos, ModBlocks.DEEP_NULL_DOCK.get());
        helper.setBlock(dockPos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(dockPos));
        var otherDock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(otherDockPos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        otherDock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 100));
        GameTestAsserts.assertFalse(helper, dock.isAutoExportEnabled(), "Auto-Export starts off");

        // With Auto-Export off the dock pushes nothing.
        helper.runAfterDelay(20, () -> {
            var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getBlockEntity(chestPos);
            GameTestAsserts.assertValueEqual(helper, chest.countItem(Items.COBBLESTONE), 0, "Nothing is pushed with Auto-Export off");
            dock.setAutoExportEnabled(true);
        });
        // With it on, everything but the Keep 1 item goes into the chest, and the other dock gets nothing.
        helper.runAfterDelay(80, () -> {
            var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getBlockEntity(chestPos);
            GameTestAsserts.assertValueEqual(helper, chest.countItem(Items.COBBLESTONE), 99, "Auto-Export pushes 99 into the chest");
            GameTestAsserts.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 1, "Keep 1 leaves one in the dock");
            GameTestAsserts.assertTrue(helper, otherDock.createInventory().getStackInSlot(0).isEmpty(), "Auto-Export never pushes into another dock");
            helper.succeed();
        });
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void partly_blocked_compression_stores_the_leftover_raw_items(GameTestHelper helper) {
        java.util.Map<String, java.util.function.BiFunction<DeepNullInventory, Boolean, ItemStack>> inserts = java.util.Map.of(
                "manual", (inventory, simulate) -> inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), simulate),
                "matching", (inventory, simulate) -> inventory.insertIntoMatchingSlots(new ItemStack(Items.IRON_INGOT, 64), simulate),
                "pickup", (inventory, simulate) -> inventory.insertPickedUpIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), simulate),
                "matching pickup", (inventory, simulate) -> inventory.insertPickedUpIntoMatchingSlots(new ItemStack(Items.IRON_INGOT, 64), simulate));
        inserts.forEach((name, insert) -> {
            DeepNullInventory inventory = nearlyFullCompressionNull(helper);
            GameTestAsserts.assertTrue(helper, insert.apply(inventory, true).isEmpty(), name + ": the simulation accepts the whole stack");
            GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getCount(), 64, name + ": the simulation changes nothing");
            GameTestAsserts.assertTrue(helper, insert.apply(inventory, false).isEmpty(), name + ": the whole stack is accepted");
            GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(1).getCount(), inventory.getSlotLimit(1), name + ": nine ingots fill the last block space");
            GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getCount(), 64 + 55, name + ": the other 55 ingots are stored raw");
        });

        // Raw items short of room too: only what fits is taken, and the simulation agrees with the insert.
        DeepNullInventory tight = nearlyFullCompressionNull(helper);
        tight.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, tight.getSlotLimit(0) - 10));
        ItemStack simulated = tight.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), true);
        ItemStack inserted = tight.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), false);
        GameTestAsserts.assertValueEqual(helper, simulated.getCount(), 45, "Nine ingots compress, ten fit raw, 45 are left over (simulated)");
        GameTestAsserts.assertValueEqual(helper, inserted.getCount(), 45, "Nine ingots compress, ten fit raw, 45 are left over");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void blocked_auto_smelting_stores_the_raw_items(GameTestHelper helper) {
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
                    GameTestAsserts.assertTrue(helper, pickup.apply(inventory, true).isEmpty(), label + "the simulation accepts the whole stack");
                    GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getCount(), 64, label + "the simulation stores nothing raw");
                    GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(1).getCount(), ingots, label + "the simulation smelts nothing");
                    GameTestAsserts.assertTrue(helper, pickup.apply(inventory, false).isEmpty(), label + "the whole stack is accepted");
                    GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(1).getCount() - ingots, room, label + "ingots smelted");
                    GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getCount() - 64, 64 - room, label + "raw iron stored");
                }
            }

            // Raw items short of room too: only what fits is taken, and the simulation agrees with the insert.
            DeepNullInventory tight = nullWithRoomFor(helper, DeepNullUpgradeType.AUTO_SMELTING, Items.RAW_IRON, Items.IRON_INGOT, 5);
            tight.setStackInSlot(0, new ItemStack(Items.RAW_IRON, tight.getSlotLimit(0) - 10));
            GameTestAsserts.assertValueEqual(helper, pickup.apply(tight, true).getCount(), 49, name + ": five smelt, ten fit raw, 49 are left over (simulated)");
            GameTestAsserts.assertValueEqual(helper, pickup.apply(tight, false).getCount(), 49, name + ": five smelt, ten fit raw, 49 are left over");
        });

        // No slot holds or can take raw iron: what doesn't smelt is handed back.
        DeepNullInventory lastSlot = nullWithRoomFor(helper, DeepNullUpgradeType.AUTO_SMELTING, Items.IRON_INGOT, Items.DIRT, 0);
        lastSlot.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, lastSlot.getSlotLimit(0)));
        lastSlot.setStackInSlot(1, new ItemStack(Items.IRON_INGOT, lastSlot.getSlotLimit(1) - 3));
        GameTestAsserts.assertValueEqual(helper, lastSlot.insertPickedUpIntoFirstAvailableSlot(new ItemStack(Items.RAW_IRON, 8), true).getCount(), 5, "No raw slot: five are left over (simulated)");
        GameTestAsserts.assertValueEqual(helper, lastSlot.insertPickedUpIntoFirstAvailableSlot(new ItemStack(Items.RAW_IRON, 8), false).getCount(), 5, "No raw slot: five are left over");
        helper.succeed();
    }

    /** A Gold DeepNull with 64 raw items in slot 0 and every other slot full of the output, except {@code room} spaces in slot 1. */
    private static DeepNullInventory nullWithRoomFor(GameTestHelper helper, DeepNullUpgradeType upgrade, net.minecraft.world.item.Item raw, net.minecraft.world.item.Item output, int room) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.GOLD);
        inventory.getUpgradeHandler().setStackInSlot(upgrade.slot(), DeepNullGameTestSupport.upgradeStack(upgrade));
        inventory.setAutoSmeltingEnabled(true);
        for (int slot = 1; slot < inventory.getSlots(); slot++) {
            inventory.setStackInSlot(slot, new ItemStack(output, inventory.getSlotLimit(slot) - (slot == 1 ? room : 0)));
        }
        inventory.setStackInSlot(0, new ItemStack(raw, 64));
        return inventory;
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void ingots_short_of_a_block_stay_in_the_null(GameTestHelper helper) {
        java.util.Map<String, java.util.function.BiFunction<DeepNullInventory, Boolean, ItemStack>> inserts = java.util.Map.of(
                "manual", (inventory, simulate) -> inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), simulate),
                "matching", (inventory, simulate) -> inventory.insertIntoMatchingSlots(new ItemStack(Items.IRON_INGOT, 64), simulate),
                "pickup", (inventory, simulate) -> inventory.insertPickedUpIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 64), simulate),
                "matching pickup", (inventory, simulate) -> inventory.insertPickedUpIntoMatchingSlots(new ItemStack(Items.IRON_INGOT, 64), simulate));
        inserts.forEach((name, insert) -> {
            // 64 ingots make seven blocks and leave one ingot, which joins the ingots already stored.
            DeepNullInventory stored = compressionNull(helper, 64);
            GameTestAsserts.assertTrue(helper, insert.apply(stored, true).isEmpty(), name + ": the simulation accepts the whole stack");
            GameTestAsserts.assertValueEqual(helper, stored.getStackInSlot(0).getCount(), 64, name + ": the simulation stores no ingots");
            GameTestAsserts.assertValueEqual(helper, stored.getStackInSlot(1).getCount(), 1, name + ": the simulation makes no blocks");
            GameTestAsserts.assertTrue(helper, insert.apply(stored, false).isEmpty(), name + ": the whole stack is accepted");
            GameTestAsserts.assertValueEqual(helper, stored.getStackInSlot(1).getCount(), 8, name + ": seven blocks are made");
            GameTestAsserts.assertValueEqual(helper, stored.getStackInSlot(0).getCount(), 65, name + ": the odd ingot is stored");

            // No room for the odd ingot: it is handed back, and the simulation says so too.
            DeepNullInventory full = compressionNull(helper, 0);
            for (int slot = 0; slot < full.getSlots(); slot++) {
                if (slot != 1) {
                    full.setStackInSlot(slot, new ItemStack(slot == 0 ? Items.IRON_INGOT : Items.DIRT, full.getSlotLimit(slot)));
                }
            }
            GameTestAsserts.assertValueEqual(helper, insert.apply(full, true).getCount(), 1, name + ": a full Null hands the odd ingot back (simulated)");
            ItemStack back = insert.apply(full, false);
            GameTestAsserts.assertTrue(helper, back.is(Items.IRON_INGOT) && back.getCount() == 1, name + ": a full Null hands the odd ingot back");
            GameTestAsserts.assertValueEqual(helper, full.getStackInSlot(1).getCount(), 8, name + ": the blocks are still made");
        });

        // With no ingots stored, an insert that may start a new slot does so; one that only fills matching slots doesn't.
        DeepNullInventory fresh = compressionNull(helper, 0);
        GameTestAsserts.assertTrue(helper, fresh.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_INGOT, 10), false).isEmpty(), "The odd ingot takes an empty slot");
        GameTestAsserts.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(fresh, Items.IRON_INGOT), 1, "One ingot is stored");
        DeepNullInventory matching = compressionNull(helper, 0);
        GameTestAsserts.assertValueEqual(helper, matching.insertPickedUpIntoMatchingSlots(new ItemStack(Items.IRON_INGOT, 10), false).getCount(), 1, "A matching-only insert starts no new slot");
        GameTestAsserts.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(matching, Items.IRON_INGOT), 0, "No ingot is stored");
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void simulated_compression_into_an_ender_linked_null_creates_nothing(GameTestHelper helper) {
        checkLinkedTrialInsert(helper, DeepNullUpgradeType.ADVANCED_COMPRESSION, new ItemStack(Items.IRON_BLOCK), new ItemStack(Items.IRON_INGOT, 9), 0);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void simulated_compression_with_leftovers_into_an_ender_linked_null_creates_nothing(GameTestHelper helper) {
        // Eleven ingots: nine make a block and the other two are stored raw.
        checkLinkedTrialInsert(helper, DeepNullUpgradeType.ADVANCED_COMPRESSION, new ItemStack(Items.IRON_BLOCK), new ItemStack(Items.IRON_INGOT, 11), 2);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void simulated_smelting_into_an_ender_linked_null_creates_nothing(GameTestHelper helper) {
        checkLinkedTrialInsert(helper, DeepNullUpgradeType.AUTO_SMELTING, new ItemStack(Items.IRON_INGOT), new ItemStack(Items.RAW_IRON), 0);
    }

    /** A trial pickup into a linked Null must leave the shared storage alone; the real one adds one output item and {@code storedRaw} raw ones. */
    private static void checkLinkedTrialInsert(GameTestHelper helper, DeepNullUpgradeType upgrade, ItemStack output, ItemStack input, int storedRaw) {
        BlockPos dockPos = new BlockPos(1, 1, 1);
        helper.setBlock(dockPos, ModBlocks.DEEP_NULL_DOCK.get());
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(dockPos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        dock.createInventory().setStackInSlot(0, output.copy());
        ItemStack card = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        EnderUpgradeItem.setLink(card, helper.getLevel().dimension(), helper.absolutePos(dockPos), false, DeepNullTier.EMERALD);
        ItemStack held = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        DeepNullInventory linked = new DeepNullInventory(DeepNullTier.EMERALD, held, helper.getLevel().registryAccess(), null);
        linked.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENDER.slot(), card);
        linked.getUpgradeHandler().setStackInSlot(upgrade.slot(), DeepNullGameTestSupport.upgradeStack(upgrade));
        linked.setAutoSmeltingEnabled(true);

        linked = new DeepNullInventory(DeepNullTier.EMERALD, held, helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, linked.getStackInSlot(0).getCount(), 1, "The held Null's view of the linked storage");
        GameTestAsserts.assertTrue(helper, linked.insertPickedUpIntoFirstAvailableSlot(input.copy(), true).isEmpty(), "The simulation accepts the items");
        GameTestAsserts.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 1, "Linked storage after a simulated insert");
        GameTestAsserts.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(dock.createInventory(), input.getItem()), 0, "Raw items in the linked storage after a simulated insert");
        linked = new DeepNullInventory(DeepNullTier.EMERALD, held, helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertTrue(helper, linked.insertPickedUpIntoFirstAvailableSlot(input.copy(), false).isEmpty(), "The items are taken");
        GameTestAsserts.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 2, "Linked storage after one real insert");
        GameTestAsserts.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(dock.createInventory(), input.getItem()), storedRaw, "Raw items in the linked storage after one real insert");
        helper.succeed();
    }

    /** A never-used Null must report a selected item to the HUD and placement previews as soon as it holds one. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void fresh_null_reports_its_selected_item_for_the_hud(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        // Picked up into a brand-new Null.
        ItemStack picked = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        new DeepNullInventory(DeepNullTier.REDSTONE, picked, registries, null).insertPickedUpIntoFirstAvailableSlot(new ItemStack(Items.COBBLESTONE, 5), false);
        GameTestAsserts.assertTrue(helper, DeepNullInventory.peekSelectedForRender(picked, false, registries).itemStack().is(Items.COBBLESTONE),
                "A fresh Null shows what it picked up");
        // Put in by automation (hopper into a docked Null).
        ItemStack inserted = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        new DeepNullInventory(DeepNullTier.REDSTONE, inserted, registries, null).insertItem(3, new ItemStack(Items.DIRT, 5), false);
        GameTestAsserts.assertTrue(helper, DeepNullInventory.peekSelectedForRender(inserted, false, registries).itemStack().is(Items.DIRT),
                "A fresh Null shows what automation put in");
        // A Null whose data has items but no selection yet (an old save or a /give with contents).
        ItemStack given = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        new DeepNullInventory(DeepNullTier.REDSTONE, given, registries, null).setStackInSlot(2, new ItemStack(Items.STONE, 5));
        for (String key : given.getTag().getAllKeys()) {
            if (given.getTag().get(key) instanceof net.minecraft.nbt.CompoundTag root) {
                root.remove("Selected");
            }
        }
        GameTestAsserts.assertTrue(helper, DeepNullInventory.peekSelectedForRender(given, false, registries).itemStack().is(Items.STONE),
                "A Null with no saved selection shows its first item, like its screen does");
        helper.succeed();
    }

    // 4.3.1 bug check (Fabric 26.1 lost items): 19 cobblestone on Keep 1 end as 18 in the chest and 1 in the dock.
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void hopper_from_a_dock_into_a_chest_loses_nothing(GameTestHelper helper) {
        BlockPos dockPos = new BlockPos(1, 3, 1);
        BlockPos hopperPos = new BlockPos(1, 2, 1);
        BlockPos chestPos = new BlockPos(1, 1, 1);
        helper.setBlock(chestPos, Blocks.CHEST);
        helper.setBlock(hopperPos, Blocks.HOPPER);
        helper.setBlock(dockPos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(dockPos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 19));
        helper.succeedWhen(() -> {
            var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) helper.getBlockEntity(chestPos);
            var hopper = (net.minecraft.world.level.block.entity.HopperBlockEntity) helper.getBlockEntity(hopperPos);
            GameTestAsserts.assertValueEqual(helper, chest.countItem(Items.COBBLESTONE), 18, "18 cobblestone reach the chest");
            GameTestAsserts.assertValueEqual(helper, hopper.countItem(Items.COBBLESTONE), 0, "Nothing is left in the hopper");
            GameTestAsserts.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 1, "Keep 1 leaves one in the dock");
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_fluid_capability_side_queries_share_live_state(GameTestHelper helper) {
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
        inventory.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);
        dock.setAutoExportEnabled(true);

        IFluidHandler northHandler = Capabilities.block(helper.getLevel(), Capabilities.FluidHandler.BLOCK, absoluteDockPos, Direction.NORTH);
        IFluidHandler southHandler = Capabilities.block(helper.getLevel(), Capabilities.FluidHandler.BLOCK, absoluteDockPos, Direction.SOUTH);
        GameTestAsserts.assertTrue(helper, northHandler != null, "Dock should expose a fluid capability for the stored DampNull");
        GameTestAsserts.assertTrue(helper, southHandler != null, "Dock should expose a fluid capability on multiple sides");

        FluidStack extracted = northHandler.drain(FluidType.BUCKET_VOLUME, IFluidHandler.FluidAction.EXECUTE);
        GameTestAsserts.assertValueEqual(helper, extracted.getAmount(), FluidType.BUCKET_VOLUME, "Dock fluid capability should allow extracting the stored fluid");
        GameTestAsserts.assertTrue(helper, southHandler.getFluidInTank(0).isEmpty(), "Fluid capability queried from another side should reflect the committed drain");
        GameTestAsserts.assertTrue(helper, southHandler.drain(FluidType.BUCKET_VOLUME, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "A stale side handler must not duplicate already-drained fluid");
        GameTestAsserts.assertTrue(helper, dock.createInventory().getFluidInSlot(0).isEmpty(), "Docked DampNull state should persist the drained fluid amount");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_extraction_requires_auto_export(GameTestHelper helper) {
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
        inventory.fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);

        IFluidHandler handler = Capabilities.block(helper.getLevel(), Capabilities.FluidHandler.BLOCK, absoluteDockPos, Direction.NORTH);
        GameTestAsserts.assertTrue(helper, handler != null, "Dock should expose a fluid capability for the stored DampNull");
        GameTestAsserts.assertFalse(helper, dock.isAutoExportEnabled(), "Auto-Export must start off");
        GameTestAsserts.assertValueEqual(helper, handler.fill(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), IFluidHandler.FluidAction.SIMULATE), FluidType.BUCKET_VOLUME, "Dock should accept fluid while Auto-Export is off");
        // Pipes may drain a docked DampNull whatever Auto-Export says.
        GameTestAsserts.assertValueEqual(helper, handler.drain(FluidType.BUCKET_VOLUME, IFluidHandler.FluidAction.EXECUTE).getAmount(), FluidType.BUCKET_VOLUME, "Dock gives fluid to pipes with Auto-Export off");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_item_capability_extracts_generator_buffer_through_block_capability(GameTestHelper helper) {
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
        if (!setGeneratorBuffer(dock, new ItemStack(Items.COBBLESTONE, 20))) {
            helper.fail("Unable to seed dock generator buffer");
            return;
        }
        dock.setAutoExportEnabled(true);

        IItemHandler northHandler = Capabilities.block(helper.getLevel(), Capabilities.ItemHandler.BLOCK, absoluteDockPos, Direction.NORTH);
        IItemHandler southHandler = Capabilities.block(helper.getLevel(), Capabilities.ItemHandler.BLOCK, absoluteDockPos, Direction.SOUTH);
        GameTestAsserts.assertTrue(helper, northHandler != null, "Dock should expose an item capability while the generator buffer is visible");
        GameTestAsserts.assertTrue(helper, southHandler != null, "Dock should expose the generator buffer item capability on multiple sides");

        ItemStack extracted = northHandler.extractItem(0, 64, false);
        GameTestAsserts.assertValueEqual(helper, extracted.getCount(), 20, "Block item capability should extract the full generator buffer contents");
        GameTestAsserts.assertTrue(helper, dock.getGeneratorBuffer().isEmpty(), "Generator buffer should be empty after block capability extraction");
        GameTestAsserts.assertTrue(helper, southHandler.extractItem(0, 64, false).isEmpty(), "A second side should not extract stale generator buffer contents");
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

        GameTestAsserts.assertTrue(helper, inventory.runStoneworksCycle(DeepNullInventory.StoneworksWater.NONE), "Stoneworks should produce dirt while below the configured target");
        GameTestAsserts.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(inventory, Items.DIRT), 4, "Stoneworks should stop exactly at the configured item target");
        GameTestAsserts.assertFalse(helper, inventory.runStoneworksCycle(DeepNullInventory.StoneworksWater.NONE), "Stoneworks should stop once the target item count is reached");
        helper.succeed();
    }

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
        GameTestAsserts.assertFalse(helper, DeepNullDockBlockEntity.hasNearbyWaterDampNull(helper.getLevel(), absoluteDeep), "A DampNull two blocks away does not count");

        dampDock.setStoredDeepNull(DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD));
        GameTestAsserts.assertFalse(helper, DeepNullDockBlockEntity.hasNearbyWaterDampNull(helper.getLevel(), absoluteDeep), "An empty DampNull does not count");
        dampDock.createInventory().fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);
        GameTestAsserts.assertTrue(helper, DeepNullDockBlockEntity.hasNearbyWaterDampNull(helper.getLevel(), absoluteDeep), "A touching dock with water counts, corners included");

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
        GameTestAsserts.assertTrue(helper, clay > 0, "Clay is produced next to the water DampNull");
        GameTestAsserts.assertTrue(helper, DeepNullGameTestSupport.storedItemCount(deepDock.createInventory(), Items.DIRT) > 0, "Other Stoneworks outputs still run");
        GameTestAsserts.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(controlDock.createInventory(), Items.CLAY), 0, "No clay without a water DampNull");
        GameTestAsserts.assertTrue(helper, DeepNullGameTestSupport.storedItemCount(controlDock.createInventory(), Items.DIRT) > 0, "The control still makes dirt");
        int water = dampDock.createInventory().getFluidInSlot(0).getAmount();
        GameTestAsserts.assertValueEqual(helper, water, FluidType.BUCKET_VOLUME - clay * DeepNullInventory.STONEWORKS_CLAY_WATER, "Each clay uses water from the DampNull");
        GameTestAsserts.assertValueEqual(helper, farDock.createInventory().getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME, "A DampNull that is not touching is not used");
        helper.succeed();
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void docked_stoneworks_ignores_a_nearby_players_dampnull(GameTestHelper helper) {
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
                    stack.getItem().inventoryTick(stack, helper.getLevel(), player, slot, false);
                }
            });
        }
        helper.runAfterDelay(46, () -> {
            GameTestAsserts.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(dock.createInventory(), Items.CLAY), 0,
                    "A docked Stoneworks Null never draws water from a nearby player");
            GameTestAsserts.assertTrue(helper, DeepNullGameTestSupport.storedItemCount(dock.createInventory(), Items.DIRT) > 0, "The dock still makes dirt");
            ItemStack carriedNow = player.getInventory().getItem(1);
            int carriedClay = DeepNullGameTestSupport.storedItemCount(
                    new DeepNullInventory(DeepNullTier.EMERALD, carriedNow, helper.getLevel().registryAccess(), null), Items.CLAY);
            GameTestAsserts.assertTrue(helper, carriedClay > 0, "A carried Stoneworks Null uses its own player's DampNull");
            int water = new DeepNullInventory(DeepNullTier.EMERALD, player.getInventory().getItem(0), helper.getLevel().registryAccess(), null)
                    .getFluidInSlot(0).getAmount();
            GameTestAsserts.assertValueEqual(helper, water, FluidType.BUCKET_VOLUME - carriedClay * DeepNullInventory.STONEWORKS_CLAY_WATER,
                    "Only the carried Null's clay used the player's water");
            helper.succeed();
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void stoneworks_target_allows_full_integer_range(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.EMERALD);
        inventory.setStoneworksTargetStacks(Integer.MAX_VALUE);

        GameTestAsserts.assertValueEqual(helper, inventory.getStoneworksTargetStacks(), Integer.MAX_VALUE, "Stoneworks target should allow the full integer range");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void returned_crafting_items_prefer_matching_slots(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        inventory.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 10));

        ItemStack leftoverIron = new ItemStack(Items.IRON_INGOT, 5);
        ItemStack ironRemainder = inventory.insertReturnedCraftingStack(leftoverIron, false);
        GameTestAsserts.assertTrue(helper, ironRemainder.isEmpty(), "Matching crafting leftovers should fit back into the DeepNull");
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getCount(), 15, "Matching leftovers should merge into the existing stored slot");

        ItemStack leftoverGold = new ItemStack(Items.GOLD_INGOT, 3);
        ItemStack goldRemainder = inventory.insertReturnedCraftingStack(leftoverGold, false);
        GameTestAsserts.assertTrue(helper, goldRemainder.isEmpty(), "New crafting leftovers should use an empty slot when available");
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(1).getCount(), 3, "New leftovers should land in the first empty slot");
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

        GameTestAsserts.assertTrue(helper, pushInventory.transferItemsToTarget(target), "Matching output mode should move matching stored items");
        GameTestAsserts.assertValueEqual(helper, target.getStackInSlot(0).getCount(), 64, "Matching target stack should be filled first");
        GameTestAsserts.assertValueEqual(helper, target.getStackInSlot(1).getCount(), 64, "Matching output mode should use empty target slots once the target already contains a matching item");
        GameTestAsserts.assertValueEqual(helper, pushInventory.getStackInSlot(1).getCount(), 6, "Non-matching stored items should remain in the DeepNull");

        DeepNullInventory reloaded = new DeepNullInventory(DeepNullTier.REDSTONE, pushInventory.backingStack(), helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, reloaded.getTransferOutputMode(), TransferOutputMode.MATCHING, "Transfer output mode should persist");
        reloaded.setTransferDirectionMode(TransferDirectionMode.INSERT);
        DeepNullInventory directionReload = new DeepNullInventory(DeepNullTier.REDSTONE, pushInventory.backingStack(), helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, directionReload.getTransferDirectionMode(), TransferDirectionMode.INSERT, "Transfer direction mode should persist");

        DeepNullInventory pullInventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        pullInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 1));

        ItemStackHandler pullSource = new ItemStackHandler(2);
        pullSource.setStackInSlot(0, new ItemStack(Items.DIRT, 3));
        pullSource.setStackInSlot(1, new ItemStack(Items.COBBLESTONE, 2));

        GameTestAsserts.assertTrue(helper, pullInventory.transferItemsFromTargetMatching(pullSource), "Pull should still work for matching items");
        GameTestAsserts.assertValueEqual(helper, DeepNullGameTestSupport.storedItemCount(pullInventory, Items.COBBLESTONE), 3, "Matching pulled items should be added");
        GameTestAsserts.assertValueEqual(helper, pullSource.getStackInSlot(0).getCount(), 3, "Non-matching pull source contents should remain untouched");
        GameTestAsserts.assertTrue(helper, pullSource.getStackInSlot(1).isEmpty(), "Matching pull source contents should be removed");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void stoneworks_dust_excludes_redstone_and_only_accepts_block_dust(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.IRON);
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.STONEWORKS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.STONEWORKS));
        inventory.setStackInSlot(0, new ItemStack(Items.REDSTONE, 16));

        GameTestAsserts.assertTrue(helper, inventory.getStoneworksDisplayStack(StoneworksMaterial.DUST).isEmpty(), "Redstone dust must not be treated as the Stoneworks dust output");
        GameTestAsserts.assertFalse(helper, inventory.getVisibleStoneworksMaterials().contains(StoneworksMaterial.DUST), "Stoneworks dust output should stay hidden when only redstone dust is stored");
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
    public static void dock_empty_hand_crouch_click_toggles_empty_dock(GameTestHelper helper) {
        assertDockEmptyHandToggle(helper, false);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void extraction_edit_syncs_the_applied_setting_to_the_client_copy(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        ItemStack heldNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        player.getInventory().setItem(0, heldNull);
        new DeepNullInventory(DeepNullTier.EMERALD, heldNull, helper.getLevel().registryAccess(), null)
                .setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
        DeepNullMenu serverMenu = DeepNullMenu.forItem(1, player.getInventory(), 0, DeepNullTier.EMERALD);
        // Stands in for the client's copy, loaded when the screen opened.
        DeepNullMenu clientMenu = DeepNullMenu.forItem(1, player.getInventory(), 0, DeepNullTier.EMERALD);

        GameTestAsserts.assertTrue(helper, serverMenu.beginExtractionEdit(1L, 0, false), "Begin the edit");
        GameTestAsserts.assertTrue(helper, serverMenu.setExtractionEdit(1L, ItemExtractionMode.KEEP_16, 0), "Apply Keep 16");
        GameTestAsserts.assertValueEqual(helper, clientMenu.getDankInventory().getExtractionMode(0), ItemExtractionMode.KEEP_1, "Before the sync the client copy is stale");

        List<Integer> slots = serverMenu.extractionEditSlots();
        List<Integer> modes = slots.stream().map(slot -> serverMenu.getDankInventory().getExtractionMode(slot).protocolId()).toList();
        List<Integer> amounts = slots.stream().map(slot -> serverMenu.getDankInventory().getCustomExtractionAmount(slot)).toList();
        clientMenu.acceptExtractionSettings(slots, modes, amounts);
        GameTestAsserts.assertValueEqual(helper, clientMenu.getDankInventory().getExtractionMode(0), ItemExtractionMode.KEEP_16, "The Info tab reads the applied setting");

        GameTestAsserts.assertTrue(helper, serverMenu.undoExtractionEdit(1L), "Undo");
        modes = slots.stream().map(slot -> serverMenu.getDankInventory().getExtractionMode(slot).protocolId()).toList();
        amounts = slots.stream().map(slot -> serverMenu.getDankInventory().getCustomExtractionAmount(slot)).toList();
        clientMenu.acceptExtractionSettings(slots, modes, amounts);
        GameTestAsserts.assertValueEqual(helper, clientMenu.getDankInventory().getExtractionMode(0), ItemExtractionMode.KEEP_1, "Undo is synced too");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void docked_null_contents_hold_still_when_dock_animation_is_off(GameTestHelper helper) {
        long millis = 5_000L;
        GameTestAsserts.assertValueEqual(helper, dev.deepdaddyttv.deepnullreforged.client.render.ContainedSpin.degrees(
                true, millis, false), 0.0F, "Docked contents don't spin with animation off");
        GameTestAsserts.assertTrue(helper, dev.deepdaddyttv.deepnullreforged.client.render.ContainedSpin.degrees(
                true, millis, true) > 0.0F, "Docked contents spin with animation on");
        GameTestAsserts.assertTrue(helper, dev.deepdaddyttv.deepnullreforged.client.render.ContainedSpin.degrees(
                false, millis, false) > 0.0F, "A held Null keeps spinning");
        float first = dev.deepdaddyttv.deepnullreforged.client.render.ContainedSpin.dockedNullDegrees(1_000L, true);
        float later = dev.deepdaddyttv.deepnullreforged.client.render.ContainedSpin.dockedNullDegrees(2_000L, true);
        GameTestAsserts.assertTrue(helper, later > first, "A docked Null turns steadily with animation on");
        GameTestAsserts.assertValueEqual(helper, dev.deepdaddyttv.deepnullreforged.client.render.ContainedSpin.dockedNullDegrees(2_000L, false),
                dev.deepdaddyttv.deepnullreforged.client.render.ContainedSpin.dockedNullDegrees(9_000L, false), "and holds still with it off");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_outline_follows_the_model(GameTestHelper helper) {
        BlockPos relativePos = new BlockPos(1, 1, 1);
        helper.setBlock(relativePos, ModBlocks.DEEP_NULL_DOCK.get());
        BlockPos pos = helper.absolutePos(relativePos);
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(pos);
        var state = helper.getLevel().getBlockState(pos);
        var empty = state.getShape(helper.getLevel(), pos);
        GameTestAsserts.assertValueEqual(helper, empty.max(Direction.Axis.Y), 3.0D / 16.0D, "An empty dock is 3 px tall");
        GameTestAsserts.assertFalse(helper, containsPixel(empty, 1, 2, 1), "No outline over the empty corner of the base plate");
        GameTestAsserts.assertTrue(helper, containsPixel(empty, 8, 2, 8), "The cradle is inside the outline");

        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        var filled = state.getShape(helper.getLevel(), pos);
        GameTestAsserts.assertValueEqual(helper, filled.max(Direction.Axis.Y), 12.0D / 16.0D, "The docked Null tops out at 12 px");
        GameTestAsserts.assertTrue(helper, containsPixel(filled, 8, 8, 8), "The docked Null is inside the outline");
        GameTestAsserts.assertFalse(helper, containsPixel(filled, 1, 10, 1), "No overhanging outline past the Null");
        GameTestAsserts.assertFalse(helper, containsPixel(filled, 2, 8, 2), "The corners around the spinning Null stay open for clicks");
        GameTestAsserts.assertFalse(helper, containsPixel(filled, 13, 8, 13), "The corners around the spinning Null stay open for clicks");
        GameTestAsserts.assertTrue(helper, containsPixel(filled, 2, 8, 8), "The Null's reach mid-spin is covered");
        GameTestAsserts.assertFalse(helper, state.getCollisionShape(helper.getLevel(), pos).isEmpty(), "The dock still has collision");

        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        player.setShiftKeyDown(true);
        ItemStack head = new ItemStack(Items.CREEPER_HEAD);
        player.setItemInHand(InteractionHand.MAIN_HAND, head);
        try {
            player.gameMode.useItemOn(player, helper.getLevel(), head, InteractionHand.MAIN_HAND, hit);
            GameTestAsserts.assertFalse(helper, dock.hasStoredDeepNull(), "Crouch-click still takes the Null out");
        } finally {
            player.setShiftKeyDown(false);
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_goes_on_walls_and_ceilings_and_its_outline_turns_with_it(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();

        // A wall: click the north face of a stone block, like hanging a button.
        BlockPos wallRel = new BlockPos(2, 2, 2);
        helper.setBlock(wallRel, Blocks.STONE);
        helper.setBlock(wallRel.north(), Blocks.AIR);
        BlockPos wall = helper.absolutePos(wallRel);
        ItemStack dockItem = new ItemStack(ModBlocks.DEEP_NULL_DOCK.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, dockItem);
        player.gameMode.useItemOn(player, helper.getLevel(), dockItem, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(wall).relative(Direction.NORTH, 0.5D), Direction.NORTH, wall, false));
        BlockPos wallDock = wall.north();
        var wallState = helper.getLevel().getBlockState(wallDock);
        GameTestAsserts.assertTrue(helper, wallState.is(ModBlocks.DEEP_NULL_DOCK.get()), "The dock hangs on the wall");
        GameTestAsserts.assertValueEqual(helper, wallState.getValue(DeepNullDockBlock.FACING), Direction.NORTH, "A wall dock points out of the wall");
        var wallEmpty = wallState.getShape(helper.getLevel(), wallDock);
        GameTestAsserts.assertTrue(helper, containsPixel(wallEmpty, 8, 8, 15), "The base plate sits against the wall");
        GameTestAsserts.assertFalse(helper, containsPixel(wallEmpty, 8, 8, 8), "An empty wall dock is only 3 px deep");

        // Dock a Null on it through a real click on the cradle.
        ItemStack deepNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        player.setItemInHand(InteractionHand.MAIN_HAND, deepNull);
        BlockHitResult wallHit = new BlockHitResult(Vec3.atCenterOf(wallDock), Direction.NORTH, wallDock, false);
        player.gameMode.useItemOn(player, helper.getLevel(), deepNull, InteractionHand.MAIN_HAND, wallHit);
        DeepNullDockBlockEntity wallDockEntity = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(wallDock);
        GameTestAsserts.assertTrue(helper, wallDockEntity.hasStoredDeepNull(), "A Null docks on a wall dock");
        var wallFilled = wallState.getShape(helper.getLevel(), wallDock);
        GameTestAsserts.assertTrue(helper, containsPixel(wallFilled, 8, 8, 5), "The docked Null sticks out of the wall");
        GameTestAsserts.assertFalse(helper, containsPixel(wallFilled, 8, 8, 3), "The outline stops where the Null does");
        GameTestAsserts.assertFalse(helper, containsPixel(wallFilled, 2, 2, 8), "The corners stay open on a wall too");

        // A ceiling: click the underside of a stone block.
        BlockPos roofRel = new BlockPos(5, 4, 5);
        helper.setBlock(roofRel, Blocks.STONE);
        helper.setBlock(roofRel.below(), Blocks.AIR);
        BlockPos roof = helper.absolutePos(roofRel);
        dockItem = new ItemStack(ModBlocks.DEEP_NULL_DOCK.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, dockItem);
        player.gameMode.useItemOn(player, helper.getLevel(), dockItem, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(roof).relative(Direction.DOWN, 0.5D), Direction.DOWN, roof, false));
        BlockPos roofDock = roof.below();
        var roofState = helper.getLevel().getBlockState(roofDock);
        GameTestAsserts.assertTrue(helper, roofState.is(ModBlocks.DEEP_NULL_DOCK.get()), "The dock hangs upside down");
        GameTestAsserts.assertValueEqual(helper, roofState.getValue(DeepNullDockBlock.FACING), Direction.DOWN, "A ceiling dock points down");
        DeepNullDockBlockEntity roofDockEntity = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(roofDock);
        roofDockEntity.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        var roofFilled = roofState.getShape(helper.getLevel(), roofDock);
        GameTestAsserts.assertValueEqual(helper, roofFilled.max(Direction.Axis.Y), 1.0D, "The base plate is on the ceiling");
        GameTestAsserts.assertValueEqual(helper, roofFilled.min(Direction.Axis.Y), 4.0D / 16.0D, "The Null hangs 12 px down");

        // Crouch-click with an item still takes the Null off the wall dock.
        player.setShiftKeyDown(true);
        ItemStack head = new ItemStack(Items.CREEPER_HEAD);
        player.setItemInHand(InteractionHand.MAIN_HAND, head);
        try {
            player.gameMode.useItemOn(player, helper.getLevel(), head, InteractionHand.MAIN_HAND, wallHit);
            GameTestAsserts.assertFalse(helper, wallDockEntity.hasStoredDeepNull(), "Crouch-click takes the Null off a wall dock");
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_crouch_click_with_an_ender_upgrade_still_links_the_channel(GameTestHelper helper) {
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
            GameTestAsserts.assertTrue(helper, dock.hasStoredDeepNull(), "The Null stays docked");
            GameTestAsserts.assertTrue(helper, EnderUpgradeItem.getChannel(player.getMainHandItem()) != null, "The card is linked to a channel");
        } finally {
            player.setShiftKeyDown(false);
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_screen_shift_click_and_hotbar_swap_leave_the_keep_amount(GameTestHelper helper) {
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
        GameTestAsserts.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 16, "Shift-click from the dock screen leaves Keep 16");
        GameTestAsserts.assertValueEqual(helper, player.getInventory().countItem(Items.COBBLESTONE), 24, "The player gets only the extra 24");

        player.getInventory().setItem(0, new ItemStack(Items.DIRT, 5));
        dockMenu.clicked(0, 0, ClickType.SWAP, player);
        GameTestAsserts.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 16, "A hotbar swap can't take the kept items");
        GameTestAsserts.assertValueEqual(helper, player.getInventory().getItem(0).getCount(), 5, "The hotbar item stays put");

        dockMenu.clicked(0, 0, ClickType.PICKUP, player);
        GameTestAsserts.assertTrue(helper, dockMenu.getCarried().isEmpty(), "Picking up from a slot at its keep amount takes nothing");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void number_key_swap_on_a_docked_null_keeps_the_keep_amount(GameTestHelper helper) {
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
        dockMenu.clicked(0, 0, ClickType.SWAP, player);
        GameTestAsserts.assertValueEqual(helper, player.getInventory().getItem(0).getCount(), 24, "Key 1 gives the cobblestone past Keep 16");
        GameTestAsserts.assertTrue(helper, player.getInventory().getItem(0).is(Items.COBBLESTONE), "The hotbar now holds the cobblestone");
        DeepNullInventory after = dock.createInventory();
        GameTestAsserts.assertValueEqual(helper, after.getStackInSlot(0).getCount(), 16, "The slot keeps 16");
        GameTestAsserts.assertTrue(helper, after.containsMatchingStack(new ItemStack(Items.DIRT)), "The dirt went into the Null");

        dockMenu.clicked(0, 1, ClickType.SWAP, player);
        GameTestAsserts.assertTrue(helper, player.getInventory().getItem(1).isEmpty(), "Nothing past the keep amount is left to take");

        // DeepPC case: Keep 1, a full stack, number key 3 over an empty hotbar slot.
        DeepNullInventory keepOne = dock.createInventory();
        keepOne.setStackInSlot(8, new ItemStack(Items.COBBLESTONE, 64));
        keepOne.setExtractionMode(8, ItemExtractionMode.KEEP_1);
        DeepNullMenu keepOneMenu = DeepNullMenu.forDock(2, player.getInventory(), dock);
        keepOneMenu.clicked(8, 2, ClickType.SWAP, player);
        GameTestAsserts.assertValueEqual(helper, player.getInventory().getItem(2).getCount(), 63, "Key 3 takes all but the kept one");
        GameTestAsserts.assertValueEqual(helper, dock.createInventory().getStackInSlot(8).getCount(), 1, "The slot keeps 1");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void offhand_upgrade_installs_into_the_held_null(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        ItemStack heldNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        player.setItemInHand(InteractionHand.MAIN_HAND, heldNull);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.FILTER_UPGRADE.get(), 2));
        player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        DeepNullInventory installed = new DeepNullInventory(DeepNullTier.EMERALD, player.getMainHandItem(), helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertTrue(helper, installed.hasUpgrade(DeepNullUpgradeType.FILTER), "Right-click installs the off-hand upgrade");
        GameTestAsserts.assertValueEqual(helper, player.getOffhandItem().getCount(), 1, "One upgrade is used");

        player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        GameTestAsserts.assertValueEqual(helper, player.getOffhandItem().getCount(), 1, "A slot that already has one takes no second upgrade");

        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.SPONGE_UPGRADE.get()));
        GameTestAsserts.assertTrue(helper, player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND).consumesAction(),
                "An invalid upgrade uses up the click, so the Null screen doesn't open");
        GameTestAsserts.assertValueEqual(helper, player.getOffhandItem().getCount(), 1, "An upgrade the Upgrades screen would refuse is not installed");
        GameTestAsserts.assertTrue(helper, player.containerMenu == player.inventoryMenu, "No screen opens");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_crouch_click_with_an_upgrade_installs_it(GameTestHelper helper) {
        BlockPos relativePos = new BlockPos(1, 1, 1);
        helper.setBlock(relativePos, ModBlocks.DEEP_NULL_DOCK.get());
        BlockPos pos = helper.absolutePos(relativePos);
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(pos);
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        ItemStack upgrade = new ItemStack(ModItems.FILTER_UPGRADE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, upgrade);
        player.setShiftKeyDown(true);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        try {
            player.gameMode.useItemOn(player, helper.getLevel(), upgrade, InteractionHand.MAIN_HAND, hit);
            GameTestAsserts.assertTrue(helper, dock.hasStoredDeepNull(), "An upgrade does not take the Null out");
            GameTestAsserts.assertTrue(helper, new DeepNullInventory(DeepNullTier.EMERALD, dock.getStoredDeepNull(), helper.getLevel().registryAccess(), null)
                    .hasUpgrade(DeepNullUpgradeType.FILTER), "The docked Null gets the upgrade");
            GameTestAsserts.assertTrue(helper, player.getMainHandItem().isEmpty(), "The upgrade is used");

            ItemStack head = new ItemStack(Items.CREEPER_HEAD);
            player.setItemInHand(InteractionHand.MAIN_HAND, head);
            player.gameMode.useItemOn(player, helper.getLevel(), head, InteractionHand.MAIN_HAND, hit);
            GameTestAsserts.assertFalse(helper, dock.hasStoredDeepNull(), "Any other item still takes the Null out");
        } finally {
            player.setShiftKeyDown(false);
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_crouch_click_with_item_in_hand_takes_the_docked_null(GameTestHelper helper) {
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
            GameTestAsserts.assertTrue(helper, player.gameMode.useItemOn(player, helper.getLevel(), head,
                    InteractionHand.MAIN_HAND, hit).consumesAction(), "Crouch click with an item must reach the dock");
            GameTestAsserts.assertFalse(helper, dock.hasStoredDeepNull(), "The docked Null comes out");
            GameTestAsserts.assertTrue(helper, helper.getLevel().getBlockState(pos.above()).isAir(), "The held creeper head is not placed");
            GameTestAsserts.assertTrue(helper, player.getMainHandItem().is(Items.CREEPER_HEAD), "The creeper head stays in hand");
            boolean gotNull = false;
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                gotNull |= player.getInventory().getItem(slot).getItem() instanceof DeepNullItem;
            }
            GameTestAsserts.assertTrue(helper, gotNull, "The player gets the Null");
        } finally {
            player.setShiftKeyDown(false);
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dock_empty_hand_crouch_click_preserves_docked_null(GameTestHelper helper) {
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
            GameTestAsserts.assertFalse(helper, dock.isAutoExportEnabled(), "Auto-Export must start off");
            GameTestAsserts.assertTrue(helper, player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY,
                    InteractionHand.MAIN_HAND, hit).consumesAction(), "Empty-hand toggle must consume the actual block interaction");
            GameTestAsserts.assertTrue(helper, dock.isAutoExportEnabled(), "First crouch click must enable Auto-Export");
            player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            GameTestAsserts.assertFalse(helper, dock.isAutoExportEnabled(), "Second crouch click must disable Auto-Export");
            GameTestAsserts.assertValueEqual(helper, dock.hasStoredDeepNull(), filled, "Toggle must not eject the docked Null");
            GameTestAsserts.assertTrue(helper, player.getInventory().isEmpty(), "Toggle must not move the docked Null to the player");
        } finally {
            player.setShiftKeyDown(false);
        }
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

        IItemHandler dockHandler = dock.getAutomationHandler(null);
        GameTestAsserts.assertFalse(helper, dock.isAutoExportEnabled(), "Auto-Export is off by default");
        // Auto-Export is the dock pushing out on its own; pulling works either way.
        ItemStack keepOneExtracted = dockHandler.extractItem(0, 64, false);
        GameTestAsserts.assertValueEqual(helper, keepOneExtracted.getCount(), 19, "Dock automation respects a default Keep 1 slot");
        GameTestAsserts.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 1, "Keep 1 leaves one item behind");
        GameTestAsserts.assertTrue(helper, dockHandler.extractItem(0, 64, false).isEmpty(), "Nothing more comes out of a Keep 1 slot holding one");

        DeepNullInventory limitedInventory = dock.createInventory();
        if (limitedInventory == null) {
            helper.fail("Docked DeepNull inventory was not recreated");
            return;
        }
        limitedInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 20));
        limitedInventory.setExtractionMode(0, ItemExtractionMode.KEEP_16);

        ItemStack partiallyExtracted = dockHandler.extractItem(0, 64, false);
        GameTestAsserts.assertValueEqual(helper, partiallyExtracted.getCount(), 4, "Dock automation should still respect explicit Keep 16 extraction settings");
        GameTestAsserts.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 16, "Explicit Keep 16 extraction should leave the configured amount behind");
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

        GameTestAsserts.assertTrue(helper, dampInventory.isSpongeEnabled(), "Sponge should default to enabled when the upgrade is installed");
        dampInventory.setSpongeEnabled(false);

        DeepNullInventory disabledReload = new DeepNullInventory(DeepNullTier.EMERALD, dampInventory.backingStack(), helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertFalse(helper, disabledReload.isSpongeEnabled(), "Disabled sponge state should persist");

        disabledReload.setSpongeEnabled(true);
        DeepNullInventory enabledReload = new DeepNullInventory(DeepNullTier.EMERALD, dampInventory.backingStack(), helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertTrue(helper, enabledReload.isSpongeEnabled(), "Re-enabled sponge state should persist");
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
        GameTestAsserts.assertTrue(helper, SynchronizerItem.hasConfiguration(synchronizer), "Synchronizer should store a copied configuration");
        GameTestAsserts.assertTrue(helper, SynchronizerItem.matchesNullType(synchronizer, false), "Stored synchronizer should match DeepNull type");
        GameTestAsserts.assertFalse(helper, SynchronizerItem.matchesNullType(synchronizer, true), "DeepNull synchronizer data should not match DampNull type");
        GameTestAsserts.assertTrue(helper, SynchronizerItem.getConfiguration(synchronizer) != null, "Stored configuration should be readable");

        SynchronizerItem.clearConfiguration(synchronizer);
        GameTestAsserts.assertFalse(helper, SynchronizerItem.hasConfiguration(synchronizer), "Synchronizer should clear stored configuration");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void direct_cursor_storage_uses_tier_capacity_and_conserves_the_cursor(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, nullStack);
        DeepNullMenu menu = DeepNullMenu.forItem(31, player.getInventory(), 0, DeepNullTier.REDSTONE, DeepNullMenu.ViewMode.MAIN);
        int capacity = menu.getDankInventory().getSlotLimit(0);

        menu.getDankInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, capacity - 2));
        menu.setCarried(new ItemStack(Items.COBBLESTONE, 10));
        menu.clicked(0, 0, ClickType.PICKUP, player);
        GameTestAsserts.assertValueEqual(helper, menu.getDankInventory().getStackInSlot(0).getCount(), capacity, "Left-click should fill to the actual tier capacity");
        GameTestAsserts.assertValueEqual(helper, menu.getCarried().getCount(), 8, "Left-click should conserve cursor overflow");

        menu.setCarried(new ItemStack(Items.DIRT, 10));
        menu.clicked(1, 1, ClickType.PICKUP, player);
        GameTestAsserts.assertValueEqual(helper, menu.getDankInventory().getStackInSlot(1).getCount(), 1, "Right-click should insert one item");
        GameTestAsserts.assertValueEqual(helper, menu.getCarried().getCount(), 9, "Right-click should remove exactly one cursor item");

        ItemStack unsupported = new ItemStack(Items.DIAMOND, 3);
        DeepNullMenu upgradeMenu = DeepNullMenu.forItem(33, player.getInventory(), 0, DeepNullTier.REDSTONE, DeepNullMenu.ViewMode.UPGRADES);
        upgradeMenu.setCarried(unsupported.copy());
        upgradeMenu.clicked(0, 0, ClickType.PICKUP, player);
        GameTestAsserts.assertTrue(helper, ItemStack.matches(upgradeMenu.getCarried(), unsupported), "Upgrade interactions must not use direct storage insertion");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void item_merge_sort_selection_metadata_and_extraction_undo_are_stable(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.deepNullInventory(helper, DeepNullTier.REDSTONE);
        int capacity = inventory.getSlotLimit(0);
        ItemStack namedCobble = new ItemStack(Items.COBBLESTONE, 20);
        namedCobble.setHoverName(Component.literal("Stable source"));
        ItemStack matchingCobble = Stacks.copyWithCount(namedCobble, capacity - 5);
        inventory.setStackInSlot(2, namedCobble);
        inventory.setStackInSlot(5, matchingCobble);
        inventory.setSelectedSlot(2);
        inventory.setExtractionSetting(2, ItemExtractionMode.CUSTOM, 7);

        GameTestAsserts.assertTrue(helper, inventory.mergeSlot(2, 5), "Matching item and component stacks should merge partially");
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(2).getCount(), 15, "Partial merge source remainder");
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(5).getCount(), capacity, "Partial merge destination capacity");
        GameTestAsserts.assertValueEqual(helper, inventory.getSelectedSlot(), 5, "Source selection should follow a merge to its destination");

        ItemStack mismatched = new ItemStack(Items.COBBLESTONE, 1);
        mismatched.setHoverName(Component.literal("Different components"));
        inventory.setStackInSlot(8, mismatched);
        GameTestAsserts.assertFalse(helper, inventory.mergeSlot(8, 5), "Different components must not merge");

        inventory.setSelectedSlot(2);
        GameTestAsserts.assertTrue(helper, inventory.compactItemSlots(), "DeepNull Sorting should pack occupied entries into gaps");
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getHoverName().getString(), "Stable source", "Sorting should preserve the first entry and its metadata");
        GameTestAsserts.assertValueEqual(helper, inventory.getExtractionMode(0), ItemExtractionMode.CUSTOM, "Sorting should move extraction metadata with its entry");
        GameTestAsserts.assertValueEqual(helper, inventory.getExtractionMinimum(0), 7, "Sorting should preserve custom extraction amounts");
        GameTestAsserts.assertValueEqual(helper, inventory.getSelectedSlot(), 0, "Selection should follow its sorted entry");

        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack menuStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        player.getInventory().setItem(0, menuStack);
        DeepNullMenu menu = DeepNullMenu.forItem(32, player.getInventory(), 0, DeepNullTier.REDSTONE, DeepNullMenu.ViewMode.MAIN);
        menu.getDankInventory().setStackInSlot(0, new ItemStack(Items.STONE, 8));
        menu.getDankInventory().setStackInSlot(1, new ItemStack(Items.DIRT, 8));
        menu.getDankInventory().setExtractionSetting(0, ItemExtractionMode.KEEP_1, 1);
        menu.getDankInventory().setExtractionSetting(1, ItemExtractionMode.KEEP_16, 16);
        GameTestAsserts.assertTrue(helper, menu.beginExtractionEdit(40L, 0, true), "Apply All should begin with a complete occupied-entry snapshot");
        GameTestAsserts.assertTrue(helper, menu.setExtractionEdit(40L, ItemExtractionMode.CUSTOM, 37), "Apply All should update all snapshotted entries");
        GameTestAsserts.assertValueEqual(helper, menu.getDankInventory().getExtractionMinimum(1), 37, "Apply All custom amount");
        GameTestAsserts.assertTrue(helper, menu.undoExtractionEdit(40L), "Undo should restore the complete snapshot");
        GameTestAsserts.assertValueEqual(helper, menu.getDankInventory().getExtractionMode(0), ItemExtractionMode.KEEP_1, "Undo slot 0 mode");
        GameTestAsserts.assertValueEqual(helper, menu.getDankInventory().getExtractionMode(1), ItemExtractionMode.KEEP_16, "Undo slot 1 mode");
        GameTestAsserts.assertTrue(helper, menu.beginExtractionEdit(41L, 0, true), "A newer extraction edit should replace the completed session");
        GameTestAsserts.assertFalse(helper, menu.setExtractionEdit(40L, ItemExtractionMode.KEEP_ALL, 0), "A stale update must be rejected");
        GameTestAsserts.assertTrue(helper, menu.setExtractionEdit(41L, ItemExtractionMode.KEEP_ALL, 0), "A stale update must not cancel the active session");
        GameTestAsserts.assertFalse(helper, menu.undoExtractionEdit(40L), "A stale undo must be rejected");
        GameTestAsserts.assertTrue(helper, menu.undoExtractionEdit(41L), "A stale undo must not erase the active rollback snapshot");
        GameTestAsserts.assertTrue(helper, menu.invalidateExtractionEdit(41L), "Closing should invalidate the active extraction edit");
        GameTestAsserts.assertFalse(helper, menu.setExtractionEdit(41L, ItemExtractionMode.KEEP_ALL, 0), "Invalidated edits must reject stale updates");
        GameTestAsserts.assertTrue(helper, menu.beginExtractionEdit(42L, 0, true), "An edit should begin against the current handheld Null instance");
        player.getInventory().setItem(0, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        GameTestAsserts.assertFalse(helper, menu.setExtractionEdit(42L, ItemExtractionMode.KEEP_NONE, 0), "Replacing the source Null must invalidate its edit session");
        GameTestAsserts.assertFalse(helper, menu.undoExtractionEdit(42L), "An invalidated source must not retain a stale undo path");
        GameTestAsserts.assertTrue(helper, menu.acceptStorageActionNonce(1L), "First action nonce should be accepted");
        GameTestAsserts.assertFalse(helper, menu.acceptStorageActionNonce(1L), "Replayed action nonce should be rejected");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dampnull_swap_merge_clear_and_type_boundaries_persist(GameTestHelper helper) {
        DeepNullInventory fluidInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        fluidInventory.fillFluid(0, new FluidStack(Fluids.WATER, 4_000), false);
        fluidInventory.fillFluid(1, new FluidStack(Fluids.WATER, 2_000), false);
        fluidInventory.setSelectedSlot(0);
        GameTestAsserts.assertTrue(helper, fluidInventory.mergeTankSlot(0, 1), "Matching fluids should merge");
        GameTestAsserts.assertValueEqual(helper, fluidInventory.getFluidInSlot(1).getAmount(), 6_000, "Merged fluid amount");
        GameTestAsserts.assertValueEqual(helper, fluidInventory.getSelectedSlot(), 1, "Fluid source selection should follow the merge");
        GameTestAsserts.assertTrue(helper, fluidInventory.moveTankSlot(1, 2), "Fluid tanks should swap with empty tanks");
        GameTestAsserts.assertTrue(helper, fluidInventory.getFluidInSlot(1).isEmpty(), "Swap should empty the old tank");
        GameTestAsserts.assertValueEqual(helper, fluidInventory.getFluidInSlot(2).getAmount(), 6_000, "Swap should preserve the fluid amount");

        DeepNullInventory fluidReload = new DeepNullInventory(DeepNullTier.REDSTONE, fluidInventory.backingStack(), helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, fluidReload.getFluidInSlot(2).getAmount(), 6_000, "Fluid swap should survive save and reload");
        GameTestAsserts.assertTrue(helper, fluidReload.clearFluidSlot(2), "Destructive fluid clear should accept occupied tanks");
        GameTestAsserts.assertTrue(helper, fluidReload.getFluidInSlot(2).isEmpty(), "Destructive fluid clear should void contents");

        DeepNullInventory chemicalInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        chemicalInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.GAS.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.GAS));
        StoredChemical steam = new StoredChemical("mekanism:steam", 3_000L, "mekanism:chemical/steam", 0xFFBBDDEE, "chemical.mekanism.steam", true);
        StoredChemical oxygen = new StoredChemical("mekanism:oxygen", 1_000L, "mekanism:chemical/oxygen", 0xFF88AACC, "chemical.mekanism.oxygen", true);
        GameTestAsserts.assertTrue(helper, steam.isSameChemical(Stacks.copyWithAmount(steam, 1L)), "Chemical identity comparisons must ignore amount");
        GameTestAsserts.assertFalse(helper, steam.isSameChemical(oxygen), "Chemical identity comparisons must reject cross-type conversion");
        GameTestAsserts.assertValueEqual(helper, Stacks.copyWithAmount(steam, 9L).tint(), 0xFFBBDDEE, "Chemical copies should preserve tint");
        if (!net.minecraftforge.fml.ModList.get().isLoaded("mekanism")) {
            helper.succeed();
            return;
        }
        GameTestAsserts.assertTrue(helper, chemicalInventory.setChemicalInSlot(0, steam), "Chemical storage should retain its identity and tint");
        GameTestAsserts.assertTrue(helper, chemicalInventory.setChemicalInSlot(1, Stacks.copyWithAmount(steam, 2_000L)), "Matching chemical target");
        GameTestAsserts.assertTrue(helper, chemicalInventory.mergeTankSlot(0, 1), "Matching chemicals should merge without conversion");
        GameTestAsserts.assertValueEqual(helper, chemicalInventory.getChemicalInSlot(1).amount(), 5_000L, "Merged chemical amount");
        GameTestAsserts.assertValueEqual(helper, chemicalInventory.getChemicalInSlot(1).tint(), 0xFFBBDDEE, "Chemical tint should survive merging");
        GameTestAsserts.assertTrue(helper, chemicalInventory.setChemicalInSlot(2, oxygen), "Different chemical target");
        GameTestAsserts.assertFalse(helper, chemicalInventory.mergeTankSlot(1, 2), "Different chemicals must not merge");

        DeepNullInventory chemicalReload = new DeepNullInventory(DeepNullTier.REDSTONE, chemicalInventory.backingStack(), helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, chemicalReload.getChemicalInSlot(1).chemicalId(), "mekanism:steam", "Chemical identity should survive save and reload");
        GameTestAsserts.assertValueEqual(helper, chemicalReload.getChemicalInSlot(1).tint(), 0xFFBBDDEE, "Chemical tint should survive save and reload");
        helper.succeed();
    }

    private static void assertPickaxeBlockBehavior(GameTestHelper helper, ServerPlayer player, BlockPos pos, BlockState state, ItemStack expectedDrop) {
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        float handProgress = state.getDestroyProgress(player, helper.getLevel(), pos);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        float pickaxeProgress = state.getDestroyProgress(player, helper.getLevel(), pos);

        GameTestAsserts.assertTrue(helper, state.is(BlockTags.MINEABLE_WITH_PICKAXE), expectedDrop.getHoverName().getString() + " should be tagged as pickaxe-mineable");
        GameTestAsserts.assertTrue(helper, state.requiresCorrectToolForDrops(), expectedDrop.getHoverName().getString() + " should advertise a pickaxe as the proper tool");
        GameTestAsserts.assertTrue(helper, pickaxeProgress > handProgress * 2.0F, expectedDrop.getHoverName().getString() + " should break at least twice as fast with a pickaxe");

        BlockEntity blockEntity = helper.getLevel().getBlockEntity(pos);
        GameTestAsserts.assertTrue(helper, 
                Block.getDrops(state, helper.getLevel(), pos, blockEntity).stream().anyMatch(stack -> Stacks.isSameItemSameComponents(stack, expectedDrop)),
                expectedDrop.getHoverName().getString() + " should drop itself when broken"
        );
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void docked_dampnull_stacked_containers_conserve_fluid_and_items(GameTestHelper helper) {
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
        GameTestAsserts.assertTrue(helper, emptied != null, "A stacked water container should transfer one container into the DampNull");
        GameTestAsserts.assertTrue(helper, emptied.heldStack().is(Items.WATER_BUCKET), "The unconsumed filled container should remain in hand");
        GameTestAsserts.assertValueEqual(helper, emptied.heldStack().getCount(), 1, "Exactly one filled container should remain in hand");
        GameTestAsserts.assertTrue(helper, emptied.returnedContainer().is(Items.BUCKET), "The transformed empty container should be returned separately");
        GameTestAsserts.assertValueEqual(helper, emptied.returnedContainer().getCount(), 1, "Exactly one empty container should be returned");
        GameTestAsserts.assertValueEqual(helper, dock.createInventory().getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME, "The DampNull should gain exactly one bucket of fluid");

        DeepNullDockBlock.FluidContainerTransfer filled = DeepNullDockBlock.transferFluidContainerWithDockedDampNull(
                dock,
                new ItemStack(Items.BUCKET, 2),
                false
        );
        GameTestAsserts.assertTrue(helper, filled != null, "A stacked empty container should receive one container of fluid from the DampNull");
        GameTestAsserts.assertTrue(helper, filled.heldStack().is(Items.BUCKET), "The unconsumed empty container should remain in hand");
        GameTestAsserts.assertValueEqual(helper, filled.heldStack().getCount(), 1, "Exactly one empty container should remain in hand");
        GameTestAsserts.assertTrue(helper, filled.returnedContainer().is(Items.WATER_BUCKET), "The transformed filled container should be returned separately");
        GameTestAsserts.assertValueEqual(helper, filled.returnedContainer().getCount(), 1, "Exactly one filled container should be returned");
        GameTestAsserts.assertTrue(helper, dock.createInventory().getFluidInSlot(0).isEmpty(), "The DampNull should lose exactly the returned bucket of fluid");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void mining_filled_dock_preserves_null_contents_and_generator_buffer(GameTestHelper helper) {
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
        namedDiamonds.setHoverName(Component.literal("Dock-preserved diamonds"));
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
        dock.restoreState(new DeepNullDockBlockEntity.DockState(storedNull, new ItemStack(Items.COBBLESTONE, 20), false));
        ItemStack expectedNull = dock.getStoredDeepNull().copy();

        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        GameTestAsserts.assertTrue(helper, helper.getLevel().destroyBlock(absoluteDockPos, true, player, 512), "Survival mining should remove the filled dock");

        List<ItemEntity> drops = helper.getEntities(EntityType.ITEM, relativeDockPos, 3.0D);
        List<ItemEntity> nullDrops = drops.stream().filter(entity -> entity.getItem().getItem() instanceof DeepNullItem).toList();
        GameTestAsserts.assertValueEqual(helper, nullDrops.size(), 1, "A mined filled dock must drop exactly one stored Null");
        GameTestAsserts.assertTrue(helper, Stacks.isSameItemSameComponents(nullDrops.get(0).getItem(), expectedNull), "The dropped Null must preserve all stored data and components");
        GameTestAsserts.assertValueEqual(helper, droppedItemCount(drops, ModBlocks.DEEP_NULL_DOCK.get().asItem()), 1, "The dock block must drop exactly once");
        GameTestAsserts.assertValueEqual(helper, droppedItemCount(drops, Items.COBBLESTONE), 20, "The generator buffer must be preserved without duplication");

        DeepNullInventory droppedInventory = new DeepNullInventory(DeepNullTier.EMERALD, nullDrops.get(0).getItem(), helper.getLevel().registryAccess(), null);
        GameTestAsserts.assertValueEqual(helper, droppedInventory.getStackInSlot(0).getCount(), 1_307, "The dropped Null must preserve its large stored count");
        GameTestAsserts.assertValueEqual(helper, droppedInventory.getStackInSlot(0).getHoverName().getString(), "Dock-preserved diamonds", "The dropped Null must preserve stored item components");
        GameTestAsserts.assertValueEqual(helper, droppedInventory.getSelectedSlot(), 0, "The dropped Null must preserve its selected slot");
        java.util.UUID preservedChannel = EnderUpgradeItem.getChannel(droppedInventory.getUpgradeHandler().getStackInSlot(DeepNullUpgradeType.ENDER.slot()));
        GameTestAsserts.assertTrue(helper, preservedChannel != null && preservedChannel.equals(linkedDock.createInventory().getEnderChannelId()), "The dropped Null must preserve its Ender channel");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void combined_compression_upgrades_accept_inputs_and_reinsert_withdrawn_stacks(GameTestHelper helper) {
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
        GameTestAsserts.assertTrue(helper, clayRemainder.isEmpty(), "Basic compression should consume matching 2x2 inputs when both upgrades are installed");
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getCount(), 3, "Eight clay balls should add two clay blocks to the stored seed");

        ItemStack nuggetRemainder = inventory.insertIntoMatchingSlots(new ItemStack(Items.IRON_NUGGET, 18), false);
        GameTestAsserts.assertTrue(helper, nuggetRemainder.isEmpty(), "Advanced compression should consume matching 3x3 inputs when both upgrades are installed");
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(1).getCount(), 3, "Eighteen iron nuggets should add two iron ingots to the stored seed");

        ItemStack withdrawn = inventory.extractItem(1, 1, false);
        GameTestAsserts.assertTrue(helper, withdrawn.is(Items.IRON_INGOT), "The compressed result should remain withdrawable");
        GameTestAsserts.assertTrue(helper, inventory.insertIntoMatchingSlots(withdrawn, false).isEmpty(), "A withdrawn compressed stack should be insertable again");
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(1).getCount(), 3, "Withdrawing and reinserting should conserve the compressed stack");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void storage_throw_is_bounded_and_respects_extraction_modes(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack deepNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        player.getInventory().setItem(0, deepNull);
        DeepNullMenu menu = DeepNullMenu.forItem(1, player.getInventory(), 0, DeepNullTier.EMERALD);
        DeepNullInventory inventory = menu.getDankInventory();
        inventory.setStackInSlot(0, new ItemStack(Items.CLAY, 500_000));

        inventory.setExtractionMode(0, ItemExtractionMode.KEEP_ALL);
        menu.clicked(0, 1, ClickType.THROW, player);
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getCount(), 500_000, "KEEP_ALL must prevent Ctrl+Q extraction");
        GameTestAsserts.assertValueEqual(helper, droppedItemCount(helper.getEntities(EntityType.ITEM, new BlockPos(1, 1, 1), 3.0D), Items.CLAY), 0, "KEEP_ALL must not create dropped items");

        inventory.setExtractionMode(0, ItemExtractionMode.KEEP_1);
        menu.clicked(0, 1, ClickType.THROW, player);
        List<ItemEntity> drops = helper.getEntities(EntityType.ITEM, new BlockPos(1, 1, 1), 3.0D);
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getCount(), 499_936, "Ctrl+Q must remove at most one normal stack");
        GameTestAsserts.assertValueEqual(helper, droppedItemCount(drops, Items.CLAY), 64, "Ctrl+Q must drop exactly one normal stack");
        GameTestAsserts.assertValueEqual(helper, drops.stream().filter(entity -> entity.getItem().is(Items.CLAY)).count(), 1L, "Ctrl+Q must create at most one clay item entity");

        menu.clicked(0, 0, ClickType.THROW, player);
        GameTestAsserts.assertValueEqual(helper, inventory.getStackInSlot(0).getCount(), 499_935, "Q must remove exactly one stored item");
        GameTestAsserts.assertValueEqual(helper, droppedItemCount(helper.getEntities(EntityType.ITEM, new BlockPos(1, 1, 1), 3.0D), Items.CLAY), 65, "Q must add exactly one dropped item");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void docked_and_ender_linked_storage_throw_is_bounded(GameTestHelper helper) {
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

        DeepNullMenu dockMenu = DeepNullMenu.forDock(1, player.getInventory(), dock);
        dockMenu.clicked(0, 1, ClickType.THROW, player);
        GameTestAsserts.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 499_936, "Docked Ctrl+Q must be bounded");
        GameTestAsserts.assertValueEqual(helper, droppedItemCount(helper.getEntities(EntityType.ITEM, relativeDockPos, 3.0D), Items.CLAY), 64, "Docked Ctrl+Q must drop one normal stack");
        helper.getEntities(EntityType.ITEM, relativeDockPos, 3.0D).forEach(ItemEntity::discard);

        ItemStack heldNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        player.getInventory().setItem(0, heldNull);
        DeepNullInventory heldInventory = new DeepNullInventory(DeepNullTier.EMERALD, heldNull, helper.getLevel().registryAccess(), null);
        ItemStack enderUpgrade = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        EnderUpgradeItem.setLink(enderUpgrade, helper.getLevel().dimension(), absoluteDockPos, false, DeepNullTier.EMERALD);
        heldInventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENDER.slot(), enderUpgrade);

        DeepNullMenu linkedMenu = DeepNullMenu.forItem(2, player.getInventory(), 0, DeepNullTier.EMERALD);
        linkedMenu.clicked(0, 1, ClickType.THROW, player);
        GameTestAsserts.assertValueEqual(helper, dock.createInventory().getStackInSlot(0).getCount(), 499_872, "Ender-linked Ctrl+Q must remove only one normal stack from the dock");
        GameTestAsserts.assertValueEqual(helper, droppedItemCount(helper.getEntities(EntityType.ITEM, relativeDockPos, 3.0D), Items.CLAY), 64, "Ender-linked Ctrl+Q must create one bounded drop");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void dampnull_fluid_transfers_preserve_rejected_and_partial_contents(GameTestHelper helper) {
        DeepNullInventory inventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        inventory.fillFluid(0, new FluidStack(Fluids.WATER, 4_000), false);

        FluidTank partialTarget = new FluidTank(1_000);
        GameTestAsserts.assertTrue(helper, inventory.transferFluidsToTarget(partialTarget), "A partial target should accept available fluid");
        GameTestAsserts.assertValueEqual(helper, partialTarget.getFluidAmount(), 1_000, "The target should receive exactly its capacity");
        GameTestAsserts.assertValueEqual(helper, inventory.getFluidInSlot(0).getAmount(), 3_000, "Partial transfer must preserve the unaccepted DampNull fluid");

        FluidTank rejectingTarget = new FluidTank(1_000);
        rejectingTarget.setFluid(new FluidStack(Fluids.LAVA, 1_000));
        GameTestAsserts.assertFalse(helper, inventory.transferFluidsToTarget(rejectingTarget), "A full mismatched tank should reject the transfer");
        GameTestAsserts.assertValueEqual(helper, inventory.getFluidInSlot(0).getAmount(), 3_000, "Rejected transfer must not consume DampNull fluid");
        GameTestAsserts.assertValueEqual(helper, rejectingTarget.getFluid().getAmount(), 1_000, "Rejected transfer must not alter the target tank");

        DeepNullInventory receivingInventory = DeepNullGameTestSupport.dampNullInventory(helper, DeepNullTier.REDSTONE);
        receivingInventory.fillFluid(0, new FluidStack(Fluids.WATER, 1_000), false);
        FluidTank source = new FluidTank(4_000);
        source.setFluid(new FluidStack(Fluids.WATER, 3_000));
        GameTestAsserts.assertTrue(helper, receivingInventory.transferFluidsFromTargetMatching(source), "Matching pull should transfer fluid into the DampNull");
        GameTestAsserts.assertValueEqual(helper, receivingInventory.getFluidInSlot(0).getAmount(), 4_000, "Pulled fluid must be conserved in the DampNull");
        GameTestAsserts.assertTrue(helper, source.isEmpty(), "Successful pull must remove only the transferred source fluid");
        helper.succeed();
    }

    private static int droppedItemCount(List<ItemEntity> drops, Item item) {
        return drops.stream()
                .filter(entity -> entity.getItem().is(item))
                .mapToInt(entity -> entity.getItem().getCount())
                .sum();
    }

    private static void assertUpgradeSlotMapping(GameTestHelper helper, DeepNullMenu menu, String label) {
        for (int index = 0; index < menu.getUpgradeSlotCount(); index++) {
            GameTestAsserts.assertTrue(helper, menu.slots.get(menu.getUpgradeSlotStartIndex() + index) instanceof DeepNullMenu.UpgradeSlot,
                    label + " upgrade slot " + index + " should be an upgrade slot");
            DeepNullMenu.UpgradeSlot slot = (DeepNullMenu.UpgradeSlot) menu.slots.get(menu.getUpgradeSlotStartIndex() + index);
            GameTestAsserts.assertValueEqual(helper, slot.getUpgradeType(), menu.getUpgradeTypeAt(index),
                    label + " upgrade slot " + index + " should map to the same upgrade type as the visible placeholder order");
        }
    }

    private static boolean setGeneratorBuffer(DeepNullDockBlockEntity dock, ItemStack stack) {
        try {
            Field field = DeepNullDockBlockEntity.class.getDeclaredField("generatorBuffer");
            field.setAccessible(true);
            field.set(dock, stack.copy());
            dock.markStoredDeepNullChanged();
            return true;
        } catch (ReflectiveOperationException exception) {
            return false;
        }
    }

    // Item entities spawn inside the test's own area: tests run side by side, so a shared fixed world spot
    // lets one test's items merge with or be picked up by another's.
    private static ItemEntity itemInTestArea(GameTestHelper helper, double x, double y, double z, ItemStack stack) {
        Vec3 pos = helper.absoluteVec(new Vec3(x, y, z));
        return new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack);
    }
}
