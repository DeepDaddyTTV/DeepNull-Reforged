package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.block.DockAccess;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

import java.util.UUID;

/** Ender Upgrade channels: cards share server-side storage, items exist exactly once. */
@PrefixGameTestTemplate(false)
public final class EnderChannelGameTests {
    private static final BlockPos DOCK = new BlockPos(1, 1, 1);

    private EnderChannelGameTests() {
    }

    private static DeepNullDockBlockEntity dock(GameTestHelper helper, ItemStack nullStack) {
        helper.setBlock(DOCK, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK));
        dock.setStoredDeepNull(nullStack);
        return dock;
    }

    private static DeepNullInventory open(GameTestHelper helper, ItemStack nullStack, DeepNullTier tier) {
        return new DeepNullInventory(tier, nullStack, helper.getLevel().registryAccess(), null);
    }

    private static ItemStack linkedCard(GameTestHelper helper, DeepNullDockBlockEntity dock) {
        ItemStack card = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        UUID id = DeepNullInventory.linkDockedNull(dock, card, null);
        helper.assertTrue(id != null, "Linking a docked Null should start a channel");
        return card;
    }

    private static void install(DeepNullInventory inventory, ItemStack card) {
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENDER.slot(), card);
    }

    private static ItemStack uninstall(DeepNullInventory inventory) {
        ItemStack card = inventory.getUpgradeHandler().getStackInSlot(DeepNullUpgradeType.ENDER.slot()).copy();
        inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.ENDER.slot(), ItemStack.EMPTY);
        return card;
    }

    private static int cobble(DeepNullInventory inventory) {
        return DeepNullGameTestSupport.storedItemCount(inventory, Items.COBBLESTONE);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void linking_moves_the_docked_items_onto_a_hidden_channel(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 10));
        ItemStack card = linkedCard(helper, dock);
        UUID id = EnderUpgradeItem.getChannel(card);
        helper.assertTrue(id != null, "The card should carry a channel ID");
        helper.assertTrue(card.hasFoil(), "A card holding a channel glows");
        helper.assertFalse(DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER).hasFoil(), "A blank card does not glow");
        helper.assertValueEqual(EnderUpgradeItem.linkedTier(card), DeepNullTier.IRON, "The card remembers the tier");
        helper.assertFalse(EnderUpgradeItem.linkedFluidOnly(card), "The card remembers the type");
        DeepNullInventory docked = dock.createInventory();
        helper.assertTrue(docked.isOnEnderChannel(), "The docked Null becomes the channel's original Null");
        helper.assertValueEqual(docked.getEnderChannelId(), id, "The docked Null shares the card's channel");
        helper.assertValueEqual(cobble(docked), 10, "The docked Null still shows its items through the channel");
        helper.assertValueEqual(EnderUpgradeItem.shortChannelCode(id).length(), 9, "Channel code is ABCD-1234 shaped");
        helper.assertValueEqual(DeepNullInventory.linkDockedNull(dock, DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER), null), id,
                "Linking a second card to the same docked Null joins the same channel");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void removing_the_card_keeps_items_on_the_channel_exactly_once(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 10));
        ItemStack card = linkedCard(helper, dock);

        ItemStack first = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        DeepNullInventory firstInv = open(helper, first, DeepNullTier.IRON);
        firstInv.setStackInSlot(1, new ItemStack(Items.COBBLESTONE, 5));
        install(firstInv, card);
        helper.assertValueEqual(cobble(open(helper, first, DeepNullTier.IRON)), 15, "Installing merges the Null's items into the channel");
        helper.assertValueEqual(cobble(dock.createInventory()), 15, "The original Null sees the merged channel");

        ItemStack removed = uninstall(open(helper, first, DeepNullTier.IRON));
        helper.assertValueEqual(cobble(open(helper, first, DeepNullTier.IRON)), 0, "Removing the card leaves that Null empty");
        helper.assertValueEqual(cobble(dock.createInventory()), 15, "The channel keeps every item");

        ItemStack second = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        install(open(helper, second, DeepNullTier.IRON), removed);
        DeepNullInventory secondInv = open(helper, second, DeepNullTier.IRON);
        helper.assertValueEqual(cobble(secondInv), 15, "A new Null with the card sees the channel");
        secondInv.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 4));
        helper.assertValueEqual(cobble(dock.createInventory()), 4, "Changes through one Null show in the other");
        helper.assertValueEqual(cobble(open(helper, first, DeepNullTier.IRON)), 0, "The first Null did not keep a copy");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void install_leftovers_stay_in_the_null(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        DeepNullInventory docked = dock.createInventory();
        int capacity = DeepNullTier.IRON.perSlotCapacity();
        docked.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, capacity));
        for (int slot = 1; slot < docked.getSlots(); slot++) {
            docked.setStackInSlot(slot, new ItemStack(slot % 2 == 0 ? Items.DIRT : Items.SAND, 1));
        }
        ItemStack card = linkedCard(helper, dock);
        ItemStack held = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        open(helper, held, DeepNullTier.IRON).setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 20));
        install(open(helper, held, DeepNullTier.IRON), card);
        helper.assertValueEqual(cobble(dock.createInventory()), capacity, "A full channel is not overfilled");
        uninstall(open(helper, held, DeepNullTier.IRON));
        helper.assertValueEqual(cobble(open(helper, held, DeepNullTier.IRON)), 20, "Items that did not fit stay in the Null");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void workbench_copy_joins_the_same_channel(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 9));
        ItemStack card = linkedCard(helper, dock);
        ItemStack blank = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        helper.assertTrue(EnderUpgradeItem.sameChannel(card, EnderUpgradeItem.channelCopy(card, blank)), "A copy is on the same channel");
        helper.assertTrue(EnderUpgradeItem.channelCopy(blank, blank.copy()).isEmpty(), "Two blank cards make nothing");
        helper.assertTrue(EnderUpgradeItem.channelCopy(card, card.copy()).isEmpty(), "A second linked card is not a blank");
        helper.assertTrue(EnderUpgradeItem.channelCopy(card, DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FILTER)).isEmpty(),
                "Only a blank Ender card can be copied onto");

        BlockPos benchPos = new BlockPos(4, 1, 1);
        NullWorkbenchBlockEntity bench = DeepNullGameTestSupport.placeWorkbench(helper, benchPos);
        var benchItems = bench.getItemHandler();
        // The copy is made on the Sync tab: the card in the Null slot, blank cards in the Synchronizer slot.
        benchItems.setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, card.copy());
        benchItems.setStackInSlot(NullWorkbenchBlockEntity.SYNCHRONIZER_SLOT, blank.copyWithCount(2));
        helper.assertTrue(bench.holdsCardToCopy() && bench.canCopy(), "A card and a blank card are ready to copy");
        helper.assertFalse(bench.canBackup() || bench.canRestore(), "A card is not backed up or restored like a Null");
        helper.assertTrue(bench.startCopy(), "Copy starts");
        DeepNullGameTestSupport.tickWorkbench(helper, benchPos, bench.getSyncDuration() + 1);
        ItemStack copy = benchItems.getStackInSlot(NullWorkbenchBlockEntity.SYNC_SYNCHRONIZER_OUTPUT_SLOT);
        helper.assertTrue(EnderUpgradeItem.sameChannel(card, copy), "The Workbench makes a card on the same channel");
        helper.assertTrue(EnderUpgradeItem.sameChannel(card, benchItems.getStackInSlot(NullWorkbenchBlockEntity.SYNC_NULL_OUTPUT_SLOT)),
                "The original card comes back in the other output");
        helper.assertTrue(benchItems.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT).isEmpty(), "The card slot is empty again");
        helper.assertValueEqual(benchItems.getStackInSlot(NullWorkbenchBlockEntity.SYNCHRONIZER_SLOT).getCount(), 1, "One blank card is used up");

        BlockPos otherBench = new BlockPos(4, 1, 4);
        NullWorkbenchBlockEntity extra = DeepNullGameTestSupport.placeWorkbench(helper, otherBench);
        extra.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START, card.copy());
        extra.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.INPUT_SLOT_START + 1, blank.copy());
        DeepNullGameTestSupport.tickWorkbench(helper, otherBench, extra.getCraftDuration() + 1);
        helper.assertTrue(extra.getItemHandler().getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT).isEmpty(), "The Craft grid no longer copies cards");
        helper.assertFalse(extra.getItemHandler().isItemValid(NullWorkbenchBlockEntity.NULL_SLOT, blank),
                "A blank card can't go in the card slot");
        helper.assertFalse(extra.getItemHandler().isItemValid(NullWorkbenchBlockEntity.SYNCHRONIZER_SLOT, card),
                "A linked card can't go where the copy is made");

        ItemStack a = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        ItemStack b = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        install(open(helper, a, DeepNullTier.IRON), card);
        install(open(helper, b, DeepNullTier.IRON), copy.copy());
        open(helper, a, DeepNullTier.IRON).setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 2));
        helper.assertValueEqual(cobble(open(helper, b, DeepNullTier.IRON)), 2, "Both Nulls see one shared channel");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void unlink_returns_items_to_the_original_null(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 12));
        ItemStack card = linkedCard(helper, dock);
        UUID id = EnderUpgradeItem.getChannel(card);
        ItemStack held = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        install(open(helper, held, DeepNullTier.IRON), card);
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);

        DeepNullInventory heldInv = open(helper, held, DeepNullTier.IRON);
        helper.assertValueEqual(heldInv.unlinkChannel(player), DeepNullInventory.UnlinkResult.UNLINKED_TO_ORIGINAL, "Unlink targets the original Null");
        helper.assertTrue(EnderChannels.get().channel(id) == null, "Unlink deletes the channel");
        DeepNullInventory docked = dock.createInventory();
        helper.assertFalse(docked.isOnEnderChannel(), "The original Null leaves the channel");
        helper.assertValueEqual(cobble(docked), 12, "The original Null gets the items back");
        DeepNullInventory reopened = open(helper, held, DeepNullTier.IRON);
        helper.assertFalse(reopened.isOnEnderChannel(), "The held Null leaves the channel");
        helper.assertValueEqual(cobble(reopened), 0, "The held Null keeps no copy");
        helper.assertFalse(EnderUpgradeItem.isLinked(reopened.getUpgradeHandler().getStackInSlot(DeepNullUpgradeType.ENDER.slot())),
                "The card is cleared");
        helper.assertValueEqual(player.getInventory().countItem(Items.COBBLESTONE), 0, "Nothing spilled to the player");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void unlink_without_the_original_null_fills_the_current_null(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 12));
        ItemStack card = linkedCard(helper, dock);
        ItemStack original = dock.removeStoredDeepNull();
        ItemStack held = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        install(open(helper, held, DeepNullTier.IRON), card);

        DeepNullInventory heldInv = open(helper, held, DeepNullTier.IRON);
        helper.assertValueEqual(heldInv.unlinkChannel(DeepNullGameTestSupport.fakePlayer(helper)),
                DeepNullInventory.UnlinkResult.UNLINKED_HERE, "Unlink falls back to the current Null");
        helper.assertValueEqual(cobble(open(helper, held, DeepNullTier.IRON)), 12, "The current Null gets the items");
        DeepNullInventory originalInv = open(helper, original, DeepNullTier.IRON);
        helper.assertFalse(originalInv.isOnEnderChannel(), "The undocked original Null drops its dead channel");
        helper.assertValueEqual(cobble(originalInv), 0, "The undocked original Null keeps no copy");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void unlink_from_the_original_null_with_a_card_elsewhere(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 6));
        ItemStack card = linkedCard(helper, dock);
        ItemStack held = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        install(open(helper, held, DeepNullTier.IRON), card);

        helper.assertValueEqual(dock.createInventory().unlinkChannel(null), DeepNullInventory.UnlinkResult.UNLINKED_TO_ORIGINAL,
                "The original Null can unlink from its own screen");
        helper.assertValueEqual(cobble(dock.createInventory()), 6, "The original Null keeps the items");
        DeepNullInventory heldInv = open(helper, held, DeepNullTier.IRON);
        helper.assertFalse(heldInv.isOnEnderChannel(), "Cards elsewhere fall off the deleted channel");
        helper.assertValueEqual(cobble(heldInv), 0, "The other Null keeps no copy");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void unlink_is_refused_when_the_target_tanks_are_taken(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);
        ItemStack card = linkedCard(helper, dock);
        dock.removeStoredDeepNull();
        ItemStack held = DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON);
        open(helper, held, DeepNullTier.IRON).fillFluid(new FluidStack(Fluids.LAVA, FluidType.BUCKET_VOLUME), false);
        install(open(helper, held, DeepNullTier.IRON), card);
        UUID id = EnderUpgradeItem.getChannel(card);

        DeepNullInventory heldInv = open(helper, held, DeepNullTier.IRON);
        helper.assertValueEqual(heldInv.unlinkChannel(null), DeepNullInventory.UnlinkResult.TANKS_IN_THE_WAY, "Occupied tanks block Unlink");
        helper.assertTrue(EnderChannels.get().channel(id) != null, "A refused Unlink keeps the channel");
        helper.assertTrue(open(helper, held, DeepNullTier.IRON).isOnEnderChannel(), "A refused Unlink keeps the Null on the channel");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void mismatched_tier_or_type_does_not_join_a_channel(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 3));
        ItemStack card = linkedCard(helper, dock);
        helper.assertFalse(EnderUpgradeItem.matchesNull(card, DeepNullTier.GOLD, false), "Another tier does not match");
        helper.assertFalse(EnderUpgradeItem.matchesNull(card, DeepNullTier.IRON, true), "A DampNull does not match a DeepNull channel");
        ItemStack gold = DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD);
        install(open(helper, gold, DeepNullTier.GOLD), card);
        DeepNullInventory goldInv = open(helper, gold, DeepNullTier.GOLD);
        helper.assertFalse(goldInv.isOnEnderChannel(), "A mismatched Null stays off the channel");
        helper.assertValueEqual(cobble(goldInv), 0, "A mismatched Null sees nothing");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void old_dock_links_convert_to_one_shared_channel(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 8));
        BlockPos absolute = helper.absolutePos(DOCK);
        ItemStack oldA = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        ItemStack oldB = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        EnderUpgradeItem.setLink(oldA, helper.getLevel().dimension(), absolute, false, DeepNullTier.IRON);
        EnderUpgradeItem.setLink(oldB, helper.getLevel().dimension(), absolute, false, DeepNullTier.IRON);
        ItemStack a = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        ItemStack b = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        install(open(helper, a, DeepNullTier.IRON), oldA);
        install(open(helper, b, DeepNullTier.IRON), oldB);
        DeepNullInventory aInv = open(helper, a, DeepNullTier.IRON);
        DeepNullInventory bInv = open(helper, b, DeepNullTier.IRON);
        helper.assertTrue(aInv.isOnEnderChannel() && bInv.isOnEnderChannel(), "Old cards convert to channels");
        helper.assertValueEqual(aInv.getEnderChannelId(), bInv.getEnderChannelId(), "Old cards for one dock share one channel");
        helper.assertValueEqual(dock.createInventory().getEnderChannelId(), aInv.getEnderChannelId(), "The docked Null is the original");
        helper.assertValueEqual(cobble(bInv), 8, "The converted channel holds the dock's items once");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void removing_the_card_after_a_merge_does_not_restore_handheld_items(GameTestHelper helper) {
        DeepNullDockBlockEntity dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        ItemStack card = linkedCard(helper, dock);
        ItemStack held = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory heldInventory = open(helper, held, DeepNullTier.REDSTONE);
        heldInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 100));
        heldInventory.setStackInSlot(1, new ItemStack(Items.DIRT, 1));
        install(heldInventory, card);
        uninstall(heldInventory);

        DeepNullInventory reopened = open(helper, held, DeepNullTier.REDSTONE);
        helper.assertValueEqual(cobble(reopened), 0, "Merged items must not come back to the handheld Null when its card is removed");
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(reopened, Items.DIRT), 0, "Merged items must not come back to the handheld Null when its card is removed");
        DeepNullInventory docked = dock.createInventory();
        helper.assertValueEqual(cobble(docked), 100, "The channel keeps the merged items");
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(docked, Items.DIRT), 1, "The channel keeps the merged items");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void saving_after_the_dock_null_leaves_does_not_copy_channel_items(GameTestHelper helper) {
        DeepNullDockBlockEntity dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        ItemStack card = linkedCard(helper, dock);
        ItemStack held = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory heldInventory = open(helper, held, DeepNullTier.REDSTONE);
        heldInventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 100));
        install(heldInventory, card);

        ItemStack dockNull = dock.removeStoredDeepNull();
        heldInventory.setStackInSlot(1, new ItemStack(Items.DIRT, 1));
        uninstall(heldInventory);

        DeepNullInventory reopened = open(helper, held, DeepNullTier.REDSTONE);
        helper.assertValueEqual(cobble(reopened), 0, "Channel items must never be saved as the handheld Null's own");
        DeepNullInventory original = open(helper, dockNull, DeepNullTier.REDSTONE);
        helper.assertValueEqual(cobble(original), 100, "The original Null still shows the channel's items");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void relinking_a_card_deletes_its_old_channel_only_when_empty(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        ItemStack card = linkedCard(helper, dock);
        UUID empty = EnderUpgradeItem.getChannel(card);
        BlockPos second = new BlockPos(3, 1, 1);
        helper.setBlock(second, ModBlocks.DEEP_NULL_DOCK.get());
        var otherDock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(second));
        otherDock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        otherDock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 5));

        UUID full = DeepNullInventory.linkDockedNull(otherDock, card, null);
        helper.assertTrue(EnderChannels.get().channel(empty) == null, "An empty old channel is deleted on relink");
        helper.assertFalse(dock.createInventory().isOnEnderChannel(), "Its original Null drops back to its own storage");

        DeepNullInventory.linkDockedNull(dock, card, null);
        helper.assertTrue(EnderChannels.get().channel(full) != null, "A channel that holds items is kept on relink");
        helper.assertValueEqual(cobble(otherDock.createInventory()), 5, "Its original Null still reaches the items");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void client_view_keeps_the_first_channel_slot_when_synced(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        DeepNullInventory docked = dock.createInventory();
        docked.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 100));
        docked.setStackInSlot(1, new ItemStack(Items.DIRT, 1));
        linkedCard(helper, dock);
        DeepNullInventory server = dock.createInventory();
        ItemStack[] synced = new ItemStack[server.getSlots()];
        for (int slot = 0; slot < synced.length; slot++) {
            synced[slot] = server.getStackInSlot(slot).copy();
        }

        // The client has no channel data: it reads the mirror and receives every slot from the server in order.
        ItemStack clientStack = dock.getStoredDeepNull().copy();
        int[] seen = new int[2];
        Thread client = new Thread(() -> {
            DeepNullInventory view = open(helper, clientStack, DeepNullTier.IRON);
            for (int slot = 0; slot < synced.length; slot++) {
                view.setStackInSlot(slot, synced[slot].copy());
            }
            DeepNullInventory reopened = open(helper, clientStack, DeepNullTier.IRON);
            seen[0] = reopened.getStackInSlot(0).is(Items.COBBLESTONE) ? reopened.getStackInSlot(0).getCount() : 0;
            seen[1] = reopened.getStackInSlot(1).is(Items.DIRT) ? reopened.getStackInSlot(1).getCount() : 0;
        }, "deepnull-client-view-test");
        client.start();
        try {
            client.join();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            helper.fail("Interrupted");
        }
        helper.assertValueEqual(seen[0], 100, "The client view keeps slot 0 after the initial sync");
        helper.assertValueEqual(seen[1], 1, "The client view keeps the other slots");
        helper.assertValueEqual(cobble(dock.createInventory()), 100, "The channel itself is untouched by the client view");
        helper.succeed();
    }


    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void simulated_fluid_transfers_leave_a_linked_docked_dampnull_unchanged(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(DeepNullTier.IRON));
        dock.createInventory().fillFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);
        linkedCard(helper, dock);
        helper.assertTrue(dock.createInventory().isOnEnderChannel(), "The docked DampNull is on a channel");
        dock.setAutoExportEnabled(true);
        var handler = helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                helper.absolutePos(DOCK), net.minecraft.core.Direction.UP);
        helper.assertTrue(handler != null, "The dock exposes a fluid handler");
        var simulate = net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;
        helper.assertValueEqual(handler.fill(new FluidStack(Fluids.WATER, 500), simulate), 500, "A simulated fill reports 500 mB");
        helper.assertValueEqual(handler.drain(300, simulate).getAmount(), 300, "A simulated drain reports 300 mB");
        helper.assertValueEqual(handler.drain(new FluidStack(Fluids.WATER, 200), simulate).getAmount(), 200, "A simulated drain by fluid reports 200 mB");
        helper.assertValueEqual(dock.createInventory().getFluidInSlot(0).getAmount(), FluidType.BUCKET_VOLUME,
                "Simulated transfers create or delete no fluid on the channel");
        helper.assertValueEqual(handler.drain(300, net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE).getAmount(), 300,
                "A real drain takes 300 mB");
        helper.assertValueEqual(dock.createInventory().getFluidInSlot(0).getAmount(), 700, "The real drain comes off the channel");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void workbench_copy_shift_click_fills_the_sync_tab_and_keeps_the_original_card(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        ItemStack card = linkedCard(helper, dock);
        BlockPos benchPos = new BlockPos(4, 1, 1);
        NullWorkbenchBlockEntity bench = DeepNullGameTestSupport.placeWorkbench(helper, benchPos);
        var benchItems = bench.getItemHandler();

        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        player.getInventory().setItem(9, card.copy());
        player.getInventory().setItem(10, DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER));
        NullWorkbenchMenu menu = new NullWorkbenchMenu(0, player.getInventory(), bench);
        menu.clickMenuButton(player, NullWorkbenchMenu.BUTTON_TAB_BASE + NullWorkbenchMenu.TAB_SYNC);
        int playerStart = NullWorkbenchBlockEntity.SLOT_COUNT; // the Workbench slots come first
        menu.quickMoveStack(player, playerStart);
        menu.quickMoveStack(player, playerStart + 1);
        helper.assertTrue(EnderUpgradeItem.sameChannel(card, benchItems.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT)),
                "Shift-click puts the linked card in the card slot");
        helper.assertFalse(benchItems.getStackInSlot(NullWorkbenchBlockEntity.SYNCHRONIZER_SLOT).isEmpty(),
                "Shift-click puts the blank card where the copy is made");

        helper.assertTrue(menu.clickMenuButton(player, NullWorkbenchMenu.BUTTON_COPY_CARD), "The Copy Card button starts the copy");
        DeepNullGameTestSupport.tickWorkbench(helper, benchPos, bench.getSyncDuration() + 1);
        menu.quickMoveStack(player, NullWorkbenchBlockEntity.SYNC_NULL_OUTPUT_SLOT);
        menu.quickMoveStack(player, NullWorkbenchBlockEntity.SYNC_SYNCHRONIZER_OUTPUT_SLOT);

        int linkedCards = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (EnderUpgradeItem.sameChannel(card, stack)) {
                linkedCards += stack.getCount();
            }
        }
        helper.assertValueEqual(linkedCards, 2, "The player ends with the original and the copy");
        helper.succeed();
    }

    private static final UUID OWNER = new UUID(5, 1);
    private static final UUID GUEST = new UUID(5, 2);
    private static final UUID THIRD = new UUID(5, 3);

    private static DeepNullDockBlockEntity ownedDock(GameTestHelper helper, BlockPos pos, UUID owner, DockAccess access, ItemStack nullStack) {
        helper.setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        dock.setOwner(owner);
        dock.setAccess(access);
        dock.setStoredDeepNull(nullStack);
        return dock;
    }

    private static ItemStack cardLinkedBy(DeepNullDockBlockEntity dock, UUID player) {
        ItemStack card = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        DeepNullInventory.linkDockedNull(dock, card, player);
        return card;
    }

    private static ItemStack nullWith(GameTestHelper helper, ItemStack card) {
        ItemStack stack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        install(open(helper, stack, DeepNullTier.IRON), card.copy());
        return stack;
    }

    private static int cobble(GameTestHelper helper, ItemStack nullStack) {
        return cobble(open(helper, nullStack, DeepNullTier.IRON));
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_card_stops_working_while_the_dock_is_not_shared_with_who_linked_it(GameTestHelper helper) {
        var dock = ownedDock(helper, DOCK, OWNER, DockAccess.EVERYONE, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 100));
        ItemStack guestCard = cardLinkedBy(dock, GUEST);
        ItemStack ownersCard = cardLinkedBy(dock, OWNER);
        ItemStack guestNull = nullWith(helper, guestCard);
        ItemStack copyNull = nullWith(helper, EnderUpgradeItem.channelCopy(guestCard, DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER)));
        // The owner may hand out a card of their own on purpose: it isn't tied to the dock.
        ItemStack giftNull = nullWith(helper, ownersCard);
        helper.assertValueEqual(cobble(helper, guestNull), 100, "A guest's card works while the dock is shared");

        for (DockAccess closed : new DockAccess[]{DockAccess.OWNER, DockAccess.TEAM}) {
            dock.setAccess(closed);
            DeepNullInventory cut = open(helper, guestNull, DeepNullTier.IRON);
            helper.assertTrue(cut.isEnderCutOff() && !cut.isOnEnderChannel(), closed + " cuts the guest's card off");
            helper.assertValueEqual(cobble(cut), 0, closed + " hides the owner's items");
            helper.assertTrue(cut.getEnderChannelId() == null, "The guest's Null can't reach the channel");
            helper.assertValueEqual(cut.unlinkChannel(null), DeepNullInventory.UnlinkResult.NOT_LINKED, "Nor delete it");
            helper.assertFalse(DeepNullInventory.isEnderLinked(guestNull, helper.getLevel().registryAccess()), "The Null shows its own contents again");
            helper.assertValueEqual(cobble(helper, copyNull), 0, "A copy of the guest's card is cut off too");
            helper.assertValueEqual(cobble(helper, giftNull), 100, "A card the owner linked keeps working");
            helper.assertValueEqual(cobble(dock.createInventory()), 100, "The stored items stay");

            cut.setStackInSlot(3, new ItemStack(Items.DIRT, 7));
            helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(open(helper, guestNull, DeepNullTier.IRON), Items.DIRT), 7,
                    "The Null stores its own items while the card is off");
            helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(dock.createInventory(), Items.DIRT), 0, "Not in the owner's storage");

            dock.setAccess(DockAccess.EVERYONE);
            DeepNullInventory back = open(helper, guestNull, DeepNullTier.IRON);
            helper.assertFalse(back.isEnderCutOff(), "Sharing again turns the card back on");
            helper.assertValueEqual(cobble(back), 100, "With the owner's items");
            ItemStack removed = uninstall(back);
            helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(open(helper, guestNull, DeepNullTier.IRON), Items.DIRT), 7,
                    "The Null's own items come back with the card out");
            open(helper, guestNull, DeepNullTier.IRON).setStackInSlot(3, ItemStack.EMPTY);
            install(open(helper, guestNull, DeepNullTier.IRON), removed);
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void cutting_a_card_off_in_an_open_null_copies_nothing(GameTestHelper helper) {
        var dock = ownedDock(helper, DOCK, OWNER, DockAccess.EVERYONE, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 100));
        ItemStack guestNull = nullWith(helper, cardLinkedBy(dock, GUEST));
        DeepNullInventory openScreen = open(helper, guestNull, DeepNullTier.IRON);
        dock.setAccess(DockAccess.OWNER);
        ItemStack taken = openScreen.extractItem(0, 10, false);
        helper.assertValueEqual(cobble(dock.createInventory()) + taken.getCount(), 100, "What a screen already open hands out leaves the channel");
        openScreen.reloadFromBacking();
        helper.assertValueEqual(cobble(openScreen), 0, "The screen is cut off on its next refresh");
        helper.assertTrue(openScreen.extractItem(0, 10, false).isEmpty(), "And hands out nothing more");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_cut_off_card_installed_later_takes_nothing(GameTestHelper helper) {
        var dock = ownedDock(helper, DOCK, OWNER, DockAccess.EVERYONE, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        ItemStack card = cardLinkedBy(dock, GUEST);
        dock.setAccess(DockAccess.OWNER);
        ItemStack held = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        open(helper, held, DeepNullTier.IRON).setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 20));
        install(open(helper, held, DeepNullTier.IRON), card.copy());
        helper.assertValueEqual(cobble(helper, held), 20, "The Null keeps its own items");
        helper.assertValueEqual(cobble(dock.createInventory()), 0, "None move into the owner's storage");

        // Moving the card to another Null must not delete the owner's empty storage.
        var second = ownedDock(helper, new BlockPos(3, 1, 1), GUEST, DockAccess.OWNER, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        UUID owners = EnderUpgradeItem.getChannel(card);
        DeepNullInventory.linkDockedNull(second, card, GUEST);
        helper.assertTrue(EnderChannels.get().channel(owners) != null, "Relinking a cut-off card leaves its old channel alone");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_guest_cannot_pass_on_a_channel_through_a_dock_of_their_own(GameTestHelper helper) {
        var dock = ownedDock(helper, DOCK, OWNER, DockAccess.EVERYONE, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 50));
        ItemStack guestNull = nullWith(helper, cardLinkedBy(dock, GUEST));
        var guestDock = ownedDock(helper, new BlockPos(3, 1, 1), GUEST, DockAccess.EVERYONE, guestNull);
        ItemStack second = nullWith(helper, cardLinkedBy(guestDock, GUEST));
        ItemStack third = nullWith(helper, cardLinkedBy(guestDock, THIRD));
        helper.assertValueEqual(cobble(helper, second), 50, "A second card works while the owner shares");
        helper.assertValueEqual(cobble(helper, third), 50, "Also for a third player");
        dock.setAccess(DockAccess.OWNER);
        helper.assertValueEqual(cobble(helper, second), 0, "A second card linked at the guest's own dock is cut off too");
        helper.assertValueEqual(cobble(helper, third), 0, "And so is the third player's");
        helper.assertValueEqual(cobble(guestDock.createInventory()), 0, "The guest's docked Null shows nothing of it");
        dock.setAccess(DockAccess.EVERYONE);
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(guestDock.createInventory(), Items.COBBLESTONE), 50, "Sharing again brings it back");
        int throughHopper = 0;
        var handler = guestDock.getAutomationHandler(net.minecraft.core.Direction.DOWN);
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            throughHopper += handler.getStackInSlot(slot).getCount();
        }
        helper.assertTrue(throughHopper > 0, "For hoppers at the guest's dock as well");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_card_follows_every_dock_the_channel_is_shared_at(GameTestHelper helper) {
        var dock = ownedDock(helper, DOCK, OWNER, DockAccess.EVERYONE, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 30));
        ItemStack guestNull = nullWith(helper, cardLinkedBy(dock, GUEST));
        BlockPos secondPos = new BlockPos(3, 1, 1);
        var second = ownedDock(helper, secondPos, OWNER, DockAccess.EVERYONE, nullWith(helper, cardLinkedBy(dock, OWNER)));
        dock.setAccess(DockAccess.OWNER);
        helper.assertValueEqual(cobble(helper, guestNull), 30, "Another dock still shares the same storage");
        second.setAccess(DockAccess.OWNER);
        helper.assertValueEqual(cobble(helper, guestNull), 0, "Closing the last one cuts the card off");

        // Taking the Null out of a shared dock changes nothing; docking it again goes by the new dock.
        dock.setAccess(DockAccess.EVERYONE);
        ItemStack original = dock.removeStoredDeepNull();
        helper.assertValueEqual(cobble(helper, guestNull), 30, "The card works while the owner carries the original Null");
        helper.setBlock(DOCK, net.minecraft.world.level.block.Blocks.AIR);
        var next = ownedDock(helper, DOCK, THIRD, DockAccess.OWNER, ItemStack.EMPTY);
        helper.assertValueEqual(cobble(helper, guestNull), 30, "Someone else's new dock in the same place has no say");
        next.setOwner(OWNER);
        next.setStoredDeepNull(original);
        helper.assertValueEqual(cobble(helper, guestNull), 0, "Docked again on Only me, the card is cut off");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void crouch_clicking_a_dock_records_who_linked_the_card(GameTestHelper helper) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        var dock = ownedDock(helper, DOCK, OWNER, DockAccess.EVERYONE, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        ItemStack card = DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, card);
        player.setShiftKeyDown(true);
        var hit = new net.minecraft.world.phys.BlockHitResult(helper.absolutePos(DOCK).getCenter(), net.minecraft.core.Direction.UP, helper.absolutePos(DOCK), false);
        card.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
        helper.assertValueEqual(EnderUpgradeItem.linkedBy(player.getMainHandItem()), player.getUUID(), "The card remembers who linked it");
        dock.setAccess(DockAccess.OWNER);
        helper.assertTrue(open(helper, nullWith(helper, player.getMainHandItem()), DeepNullTier.IRON).isEnderCutOff(), "And stops with the sharing");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void an_open_screen_keeps_what_the_server_sends_after_a_card_is_cut_off(GameTestHelper helper) {
        var dock = ownedDock(helper, DOCK, OWNER, DockAccess.EVERYONE, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
        ItemStack clientStack = nullWith(helper, cardLinkedBy(dock, GUEST)).copy();
        int[] seen = new int[4];
        Thread client = new Thread(() -> {
            DeepNullInventory view = open(helper, clientStack, DeepNullTier.IRON);
            seen[0] = cobble(view);
            view.setStackInSlot(0, ItemStack.EMPTY);
            view.setSyncedEnderCutOff(true);
            view.setStackInSlot(4, new ItemStack(Items.DIRT, 6));
            view.setStackInSlot(5, new ItemStack(Items.SAND, 2));
            seen[1] = DeepNullGameTestSupport.storedItemCount(view, Items.DIRT);
            seen[2] = view.isEnderCutOff() ? cobble(view) : -1;
            view.setSyncedEnderCutOff(false);
            view.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
            seen[3] = view.isEnderCutOff() ? -1 : cobble(view);
        }, "deepnull-client-view-test");
        client.start();
        try {
            client.join();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            helper.fail("Interrupted");
        }
        helper.assertValueEqual(seen[0], 40, "The client shows the shared storage at first");
        helper.assertValueEqual(seen[1], 6, "An item stored after the card is cut off shows");
        helper.assertValueEqual(seen[2], 0, "And the shared storage doesn't");
        helper.assertValueEqual(seen[3], 40, "Until it is shared again");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void cards_from_before_dock_access_keep_working(GameTestHelper helper) {
        var dock = ownedDock(helper, DOCK, OWNER, DockAccess.OWNER, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        dock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 12));
        ItemStack old = linkedCard(helper, dock);
        helper.assertTrue(EnderUpgradeItem.linkedBy(old) == null, "Cards from older versions don't say who linked them");
        helper.assertValueEqual(cobble(helper, nullWith(helper, old)), 12, "So they keep working");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void who_a_channel_is_shared_with_is_saved(GameTestHelper helper) {
        var dock = ownedDock(helper, DOCK, OWNER, DockAccess.EVERYONE, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        UUID id = EnderUpgradeItem.getChannel(cardLinkedBy(dock, GUEST));
        for (DockAccess access : DockAccess.values()) {
            dock.setAccess(access);
            var registries = helper.getLevel().registryAccess();
            var saved = EnderChannels.get().save(new net.minecraft.nbt.CompoundTag(), registries);
            var channel = EnderChannels.FACTORY.deserializer().apply(saved, registries).channel(id);
            helper.assertTrue(channel.allows(OWNER), "The owner is saved");
            helper.assertValueEqual(channel.allows(GUEST), access == DockAccess.EVERYONE, "And so is " + access);
        }
        helper.succeed();
    }
}
