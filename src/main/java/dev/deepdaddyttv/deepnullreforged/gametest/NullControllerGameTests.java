package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity;
import dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity.LinkResult;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** The Null Controller's linking, range and combined storage. */
public final class NullControllerGameTests {
    private static final BlockPos CONTROLLER = new BlockPos(1, 1, 1);

    private NullControllerGameTests() {
    }

    private static NullControllerBlockEntity controller(GameTestHelper helper) {
        helper.setBlock(CONTROLLER, ModBlocks.NULL_CONTROLLER.get());
        return (NullControllerBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(CONTROLLER));
    }

    private static DeepNullDockBlockEntity dock(GameTestHelper helper, BlockPos pos, boolean withNull) {
        helper.setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        if (withNull) {
            dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        }
        return dock;
    }

    private static int count(DeepNullDockBlockEntity dock, net.minecraft.world.item.Item item) {
        DeepNullInventory inventory = dock.createInventory();
        int total = 0;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (inventory.getStackInSlot(slot).is(item)) total += inventory.getStackInSlot(slot).getCount();
        }
        return total;
    }

    public static void scan_finds_docks_in_range_and_nothing_joins_until_linked(GameTestHelper helper) {
        var controller = controller(helper);
        dock(helper, new BlockPos(3, 1, 1), true);
        dock(helper, new BlockPos(1, 1, 4), false);
        var scan = controller.scan();
        helper.assertTrue(scan.contains(helper.absolutePos(new BlockPos(3, 1, 1))) && scan.contains(helper.absolutePos(new BlockPos(1, 1, 4))),
                "Both docks are found");
        helper.assertTrue(controller.getMembers().isEmpty(), "Scanning links nothing");
        helper.assertValueEqual(controller.link(helper.absolutePos(new BlockPos(3, 1, 1))), LinkResult.LINKED, "A found dock links");
        helper.assertValueEqual(controller.link(helper.absolutePos(new BlockPos(3, 1, 1))), LinkResult.ALREADY_LINKED, "Linking twice is refused");
        helper.assertValueEqual(controller.link(helper.absolutePos(new BlockPos(2, 1, 2))), LinkResult.NOT_A_DOCK, "Only docks link");
        helper.succeed();
    }

    public static void a_dock_belongs_to_one_controller_and_range_upgrades_reach_further(GameTestHelper helper) {
        var controller = controller(helper);
        BlockPos farPos = new BlockPos(1, 1, 12);
        var far = dock(helper, farPos, true);
        helper.assertValueEqual(controller.getRange(), 8, "Base range is 8");
        helper.assertValueEqual(controller.link(helper.absolutePos(farPos)), LinkResult.OUT_OF_RANGE, "11 blocks away is out of base range");
        controller.getUpgrades().setStackInSlot(NullControllerBlockEntity.RANGE_SLOT, new ItemStack(ModItems.CONTROLLER_RANGE_UPGRADES.get(0).get()));
        helper.assertValueEqual(controller.getRange(), 16, "The Redstone Range upgrade reaches 16");
        helper.assertValueEqual(controller.link(helper.absolutePos(farPos)), LinkResult.LINKED, "Now it links");
        helper.assertValueEqual(far.getControllerPos(), helper.absolutePos(CONTROLLER), "The dock remembers its controller");

        BlockPos otherPos = new BlockPos(3, 1, 12);
        helper.setBlock(otherPos, ModBlocks.NULL_CONTROLLER.get());
        var other = (NullControllerBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(otherPos));
        helper.assertValueEqual(other.link(helper.absolutePos(farPos)), LinkResult.LINKED_ELSEWHERE, "A second controller can't take a linked dock");
        controller.unlink(helper.absolutePos(farPos));
        helper.assertTrue(far.getControllerPos() == null, "Unlinking frees the dock");
        helper.assertValueEqual(other.link(helper.absolutePos(farPos)), LinkResult.LINKED, "Then another controller may link it");

        controller.getUpgrades().setStackInSlot(NullControllerBlockEntity.RANGE_SLOT, ItemStack.EMPTY);
        helper.assertFalse(controller.getUpgrades().isItemValid(NullControllerBlockEntity.RANGE_SLOT, new ItemStack(ModItems.CONTROLLER_ENDER_UPGRADE.get())),
                "The Ender upgrade doesn't go in the range slot");
        helper.succeed();
    }

    public static void controller_storage_inserts_to_matching_members_first_and_respects_keep_and_extract_switch(GameTestHelper helper) {
        var controller = controller(helper);
        var a = dock(helper, new BlockPos(3, 1, 1), true);
        var b = dock(helper, new BlockPos(1, 1, 3), true);
        b.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 10));
        controller.link(a.getBlockPos());
        controller.link(b.getBlockPos());
        controller.setPriority(a.getBlockPos(), 5);

        ResourceHandler<ItemResource> items = helper.getLevel().getCapability(Capabilities.Item.BLOCK, helper.absolutePos(CONTROLLER), null);
        helper.assertTrue(items != null, "The controller exposes item storage");
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(items.insert(ItemResource.of(Items.COBBLESTONE), 20, tx), 20, "Cobblestone goes in");
            helper.assertValueEqual(items.insert(ItemResource.of(Items.DIRT), 7, tx), 7, "Dirt goes in");
            tx.commit();
        }
        helper.assertValueEqual(count(b, Items.COBBLESTONE), 30, "Cobblestone joins the member that already holds it, despite lower priority");
        helper.assertValueEqual(count(a, Items.COBBLESTONE), 0, "The higher-priority member gets no second cobblestone stack");
        helper.assertValueEqual(count(a, Items.DIRT), 7, "New items go to the highest-priority member");

        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(items.extract(ItemResource.of(Items.COBBLESTONE), 100, tx), 29, "Extraction leaves the Keep 1 item");
        }
        helper.assertValueEqual(count(b, Items.COBBLESTONE), 30, "An aborted extraction takes nothing");

        controller.setMayExtract(b.getBlockPos(), false);
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(items.extract(ItemResource.of(Items.COBBLESTONE), 100, tx), 0, "With its switch off, the member gives nothing");
        }
        b.createInventory().setExtractionMode(0, ItemExtractionMode.KEEP_ALL);
        controller.setMayExtract(b.getBlockPos(), true);
        try (var tx = Transaction.openRoot()) {
            helper.assertValueEqual(items.extract(ItemResource.of(Items.COBBLESTONE), 100, tx), 0, "Keep All holds through the controller");
        }
        helper.succeed();
    }

    public static void undocked_and_broken_members_drop_out_of_io(GameTestHelper helper) {
        var controller = controller(helper);
        BlockPos pos = new BlockPos(3, 1, 1);
        var dock = dock(helper, pos, true);
        controller.link(dock.getBlockPos());
        helper.assertValueEqual(controller.activeDocks().size(), 1, "A docked Null takes part");
        dock.setStoredDeepNull(ItemStack.EMPTY);
        helper.assertTrue(controller.activeDocks().isEmpty(), "An empty dock doesn't");
        dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        helper.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
        helper.assertTrue(controller.activeDocks().isEmpty(), "A broken dock doesn't");
        helper.assertValueEqual(controller.stateOf(controller.getMembers().get(0)), NullControllerBlockEntity.MemberState.LINK_LOST, "It shows as lost");
        helper.succeed();
    }
}
