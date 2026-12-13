package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** A Null that was never opened or used shows its first stored item as selected (HUD, held render, AE2 preview). */
public final class FreshNullSelectionGameTests {
    private static void assertSelected(GameTestHelper helper, ItemStack nullStack, String path) {
        var preview = DeepNullInventory.peekSelectedForRender(nullStack, false, helper.getLevel().registryAccess());
        helper.assertTrue(preview.itemStack().is(Items.COBBLESTONE), path + ": HUD preview shows the stored cobblestone, got " + preview.itemStack());
        var selected = new DeepNullInventory(DeepNullTier.EMERALD, nullStack, helper.getLevel().registryAccess(), null).getSelectedStack();
        helper.assertTrue(selected.is(Items.COBBLESTONE), path + ": selected stack is the stored cobblestone, got " + selected);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void fresh_null_selects_its_first_item_after_pickup(GameTestHelper helper) {
        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        new DeepNullInventory(DeepNullTier.EMERALD, nullStack, helper.getLevel().registryAccess(), null)
                .insertPickedUpIntoFirstAvailableSlot(new ItemStack(Items.COBBLESTONE, 5), false);
        assertSelected(helper, nullStack, "pickup");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void fresh_null_selects_its_first_item_after_set_slot(GameTestHelper helper) {
        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        new DeepNullInventory(DeepNullTier.EMERALD, nullStack, helper.getLevel().registryAccess(), null)
                .setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 5));
        assertSelected(helper, nullStack, "setStackInSlot");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void fresh_null_selects_its_first_item_after_a_dock_transfer_insert(GameTestHelper helper) {
        BlockPos dockPos = new BlockPos(1, 2, 1);
        helper.setBlock(dockPos, ModBlocks.DEEP_NULL_DOCK.get());
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(dockPos));
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = dock.getTransferStorages().items().insert(ItemVariant.of(Items.COBBLESTONE), 5, transaction);
            helper.assertTrue(inserted == 5, "dock took 5 cobblestone, took " + inserted);
            transaction.commit();
        }
        assertSelected(helper, dock.getStoredDeepNull(), "dock transfer");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void given_null_without_a_selected_tag_shows_its_first_item(GameTestHelper helper) {
        // /give and /item make Nulls with contents but no Selected tag; no insert ever runs on them.
        for (int slot : new int[] {0, 3}) {
            ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
            new DeepNullInventory(DeepNullTier.EMERALD, nullStack, helper.getLevel().registryAccess(), null)
                    .setStackInSlot(slot, new ItemStack(Items.COBBLESTONE, 5));
            stripSelectedTag(helper, nullStack);
            assertSelected(helper, nullStack, "no Selected tag, item in slot " + slot);
        }
        helper.succeed();
    }

    private static void stripSelectedTag(GameTestHelper helper, ItemStack nullStack) {
        boolean removed = removeKey(nullStack.getTag(), "Selected");
        helper.assertTrue(removed, "the Null's data had a Selected tag to strip: " + nullStack.getTag());
    }

    private static boolean removeKey(net.minecraft.nbt.CompoundTag tag, String key) {
        if (tag == null) {
            return false;
        }
        boolean removed = tag.contains(key);
        tag.remove(key);
        for (String child : tag.getAllKeys()) {
            if (tag.get(child) instanceof net.minecraft.nbt.CompoundTag nested) {
                removed |= removeKey(nested, key);
            }
        }
        return removed;
    }
}
