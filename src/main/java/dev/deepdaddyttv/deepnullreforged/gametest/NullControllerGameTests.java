package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.gametest.framework.GameTest;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.controller.ControllerPayloads;
import dev.deepdaddyttv.deepnullreforged.controller.ControllerPayloads.Action;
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
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.items.IItemHandler;

/** The Null Controller's linking, range and combined storage. */
@PrefixGameTestTemplate(false)
public final class NullControllerGameTests {
    private static final BlockPos CONTROLLER = new BlockPos(1, 1, 1);
    /** Out of a controller's base range, straight up: other tests stand every few blocks to the side, so a far dock there would land in one. */
    private static final BlockPos FAR_DOCK = CONTROLLER.above(11);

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

    /** A DeepNull's Stoneworks can use a DampNull's water when both docks are on one controller, apart or not. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void stoneworks_uses_a_dampnull_on_the_same_controller(GameTestHelper helper) {
        var controller = controller(helper);
        BlockPos deepPos = new BlockPos(4, 1, 1);
        BlockPos dampPos = new BlockPos(1, 1, 5);
        var deepDock = dock(helper, deepPos, false);
        var dampDock = dock(helper, dampPos, false);
        deepDock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
        DeepNullInventory deep = deepDock.createInventory();
        deep.getUpgradeHandler().setStackInSlot(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType.STONEWORKS.slot(),
                DeepNullGameTestSupport.upgradeStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType.STONEWORKS));
        deep.setStoneworksTargetStacks(4);
        deep.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
        deep.setStoneworksMonitoring(dev.deepdaddyttv.deepnullreforged.inventory.StoneworksMaterial.CLAY, true);
        dampDock.setStoredDeepNull(DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD));
        dampDock.createInventory().fillFluid(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 4000), false);

        BlockPos absoluteDeep = helper.absolutePos(deepPos);
        helper.assertFalse(DeepNullDockBlockEntity.hasNearbyWaterDampNull(helper.getLevel(), absoluteDeep), "Apart and unlinked: no water");
        helper.assertValueEqual(controller.link(absoluteDeep), LinkResult.LINKED, "DeepNull dock links");
        helper.assertFalse(DeepNullDockBlockEntity.hasNearbyWaterDampNull(helper.getLevel(), absoluteDeep), "Only the DeepNull linked: no water");
        helper.assertValueEqual(controller.link(helper.absolutePos(dampPos)), LinkResult.LINKED, "DampNull dock links");
        helper.assertTrue(DeepNullDockBlockEntity.hasNearbyWaterDampNull(helper.getLevel(), absoluteDeep), "Both on the controller: the DampNull's water counts");

        helper.startSequence()
                .thenWaitUntil(() -> {
                    DeepNullInventory now = deepDock.createInventory();
                    int clay = 0;
                    for (int slot = 0; slot < now.getSlots(); slot++) {
                        if (now.getStackInSlot(slot).is(Items.CLAY)) clay += now.getStackInSlot(slot).getCount();
                    }
                    helper.assertTrue(clay > 0, "Stoneworks made clay with the controller's DampNull water");
                })
                .thenExecute(() -> {
                    controller.unlink(controller.here(helper.absolutePos(dampPos)));
                    helper.assertFalse(DeepNullDockBlockEntity.hasNearbyWaterDampNull(helper.getLevel(), absoluteDeep), "Unlinked again: no water");
                })
                .thenSucceed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void mined_controller_drops_itself(GameTestHelper helper) {
        controller(helper);
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        var pos = helper.absolutePos(CONTROLLER);
        helper.assertTrue(player.gameMode.destroyBlock(pos), "The controller breaks");
        // The drop can land a tick later, so wait for it rather than checking once.
        helper.succeedWhen(() -> {
            var drops = helper.getLevel().getEntities(net.minecraft.world.entity.EntityType.ITEM, new net.minecraft.world.phys.AABB(pos).inflate(2.0D),
                    entity -> entity.getItem().is(ModBlocks.NULL_CONTROLLER.get().asItem()));
            helper.assertValueEqual(drops.size(), 1, "Mining it with a diamond pickaxe drops the controller");
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void rescan_lists_docks_placed_after_the_controller_with_a_range_upgrade(GameTestHelper helper) {
        // Manual pass: docks placed near a controller, then a Range upgrade, and Rescan still listed nothing.
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        var stand = helper.absolutePos(new BlockPos(3, 1, 6));
        player.setPos(stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D);
        placeAsPlayer(helper, player, CONTROLLER, ModBlocks.NULL_CONTROLLER.get().asItem());
        var controller = (NullControllerBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(CONTROLLER));
        helper.assertTrue(controller != null && player.getUUID().equals(controller.getOwner()), "The placer owns the controller");
        BlockPos near = new BlockPos(3, 1, 3);
        BlockPos far = FAR_DOCK;
        placeAsPlayer(helper, player, near, ModBlocks.DEEP_NULL_DOCK.get().asItem());
        placeAsPlayer(helper, player, far, ModBlocks.DEEP_NULL_DOCK.get().asItem());
        var menu = new dev.deepdaddyttv.deepnullreforged.controller.ControllerMenu(1, player.getInventory(), controller.getBlockPos(), controller);
        player.containerMenu = menu;
        menu.setCarried(new ItemStack(ModItems.CONTROLLER_RANGE_UPGRADES.get(0).get()));
        menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        helper.assertValueEqual(controller.getRange(), 16, "The Range upgrade went in through the screen");
        var none = net.minecraft.core.GlobalPos.of(net.minecraft.world.level.Level.OVERWORLD, BlockPos.ZERO);
        helper.assertTrue(dev.deepdaddyttv.deepnullreforged.controller.ControllerPayloads.handleAction(
                new dev.deepdaddyttv.deepnullreforged.controller.ControllerPayloads.ControllerActionPayload(menu.containerId,
                        dev.deepdaddyttv.deepnullreforged.controller.ControllerPayloads.Action.RESCAN.ordinal(), none, 0, ""), player),
                "Rescan is accepted");
        var listed = dev.deepdaddyttv.deepnullreforged.controller.ControllerMenu.views(controller).stream()
                .map(dev.deepdaddyttv.deepnullreforged.controller.ControllerMemberView::dock).toList();
        helper.assertTrue(listed.contains(controller.here(helper.absolutePos(near))), "Rescan lists the near dock, found " + listed);
        helper.assertTrue(listed.contains(controller.here(helper.absolutePos(far))), "Rescan lists the dock the Range upgrade reaches, found " + listed);
        player.containerMenu = player.inventoryMenu;
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void an_ownerless_controller_is_adopted_by_its_first_user_and_lists_their_docks(GameTestHelper helper) {
        // A controller set by command has no owner, and docks default to Only me, so its list stayed empty.
        var controller = controller(helper);
        helper.assertTrue(controller.getOwner() == null, "A controller placed without a player has no owner");
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        var stand = helper.absolutePos(new BlockPos(3, 1, 6));
        player.setPos(stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D);
        BlockPos dockPos = new BlockPos(3, 1, 3);
        placeAsPlayer(helper, player, dockPos, ModBlocks.DEEP_NULL_DOCK.get().asItem());
        helper.assertFalse(controller.scan().contains(controller.here(helper.absolutePos(dockPos))), "Ownerless, it can't see an Only me dock");
        var at = helper.absolutePos(CONTROLLER);
        helper.getLevel().getBlockState(at).useWithoutItem(helper.getLevel(), player,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false));
        helper.assertValueEqual(controller.getOwner(), player.getUUID(), "The first player to open it owns it");
        helper.assertTrue(controller.getLastScan().contains(controller.here(helper.absolutePos(dockPos))), "And it lists their dock right away");
        player.containerMenu = player.inventoryMenu;
        helper.succeed();
    }

    private static void placeAsPlayer(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player, BlockPos pos, net.minecraft.world.item.Item item) {
        helper.setBlock(pos.below(), net.minecraft.world.level.block.Blocks.STONE);
        helper.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
        var floor = helper.absolutePos(pos.below());
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(floor).add(0, 0.5D, 0),
                        net.minecraft.core.Direction.UP, floor, false));
        helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(pos)).is(((net.minecraft.world.item.BlockItem) item).getBlock()),
                "Placed " + item + " at " + pos + ", found " + helper.getLevel().getBlockState(helper.absolutePos(pos)));
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void dampnull_generators_fill_deepnulls_on_the_same_controller_by_priority(GameTestHelper helper) {
        var controller = controller(helper);
        BlockPos lowPos = new BlockPos(4, 1, 1);
        BlockPos highPos = new BlockPos(1, 1, 5);
        BlockPos dampPos = new BlockPos(5, 1, 5);
        var low = dock(helper, lowPos, false);
        var high = dock(helper, highPos, false);
        var damp = dock(helper, dampPos, false);
        for (var deepDock : java.util.List.of(low, high)) {
            deepDock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD));
            deepDock.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 1));
        }
        damp.setStoredDeepNull(DeepNullGameTestSupport.dampNullStack(DeepNullTier.EMERALD));
        DeepNullInventory dampInventory = damp.createInventory();
        dampInventory.getUpgradeHandler().setStackInSlot(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType.STONE_GENERATOR.slot(),
                DeepNullGameTestSupport.upgradeStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType.STONE_GENERATOR));
        damp.createInventory().fillFluid(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.WATER, 4000), false);
        damp.createInventory().fillFluid(new net.neoforged.neoforge.fluids.FluidStack(net.minecraft.world.level.material.Fluids.LAVA, 4000), false);
        damp.setAutoExportEnabled(false);

        for (BlockPos pos : java.util.List.of(lowPos, highPos, dampPos)) {
            helper.assertValueEqual(controller.link(helper.absolutePos(pos)), LinkResult.LINKED, "Dock at " + pos + " links");
        }
        controller.setPriority(helper.absolutePos(highPos), 5);

        int[] before = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(count(high, Items.COBBLESTONE) > 1,
                        "The generator's cobblestone reached the highest-priority DeepNull on the controller"))
                .thenExecute(() -> helper.assertValueEqual(count(low, Items.COBBLESTONE), 1,
                        "The lower-priority DeepNull gets nothing while the higher one has room"))
                .thenExecute(() -> {
                    controller.unlink(controller.here(helper.absolutePos(dampPos)));
                    before[0] = count(high, Items.COBBLESTONE);
                })
                .thenIdle(45)
                .thenExecute(() -> helper.assertValueEqual(count(high, Items.COBBLESTONE), before[0], "Unlinked: no more deposits"))
                .thenSucceed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void scan_finds_docks_in_range_and_nothing_joins_until_linked(GameTestHelper helper) {
        var controller = controller(helper);
        dock(helper, new BlockPos(3, 1, 1), true);
        dock(helper, new BlockPos(1, 1, 4), false);
        var scan = controller.scan();
        helper.assertTrue(scan.contains(controller.here(helper.absolutePos(new BlockPos(3, 1, 1))))
                        && scan.contains(controller.here(helper.absolutePos(new BlockPos(1, 1, 4)))),
                "Both docks are found");
        helper.assertTrue(controller.getMembers().isEmpty(), "Scanning links nothing");
        helper.assertValueEqual(controller.link(helper.absolutePos(new BlockPos(3, 1, 1))), LinkResult.LINKED, "A found dock links");
        helper.assertValueEqual(controller.link(helper.absolutePos(new BlockPos(3, 1, 1))), LinkResult.ALREADY_LINKED, "Linking twice is refused");
        helper.assertValueEqual(controller.link(helper.absolutePos(new BlockPos(2, 1, 2))), LinkResult.NOT_A_DOCK, "Only docks link");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void a_dock_belongs_to_one_controller_and_range_upgrades_reach_further(GameTestHelper helper) {
        var controller = controller(helper);
        BlockPos farPos = FAR_DOCK;
        var far = dock(helper, farPos, true);
        helper.assertValueEqual(controller.getRange(), 8, "Base range is 8");
        helper.assertValueEqual(controller.link(helper.absolutePos(farPos)), LinkResult.OUT_OF_RANGE, "11 blocks away is out of base range");
        controller.getUpgrades().setStackInSlot(NullControllerBlockEntity.RANGE_SLOT, new ItemStack(ModItems.CONTROLLER_RANGE_UPGRADES.get(0).get()));
        helper.assertValueEqual(controller.getRange(), 16, "The Redstone Range upgrade reaches 16");
        helper.assertValueEqual(controller.link(helper.absolutePos(farPos)), LinkResult.LINKED, "Now it links");
        helper.assertValueEqual(far.getControllerPos(), helper.absolutePos(CONTROLLER), "The dock remembers its controller");

        BlockPos otherPos = FAR_DOCK.east(2);
        helper.setBlock(otherPos, ModBlocks.NULL_CONTROLLER.get());
        var other = (NullControllerBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(otherPos));
        helper.assertValueEqual(other.link(helper.absolutePos(farPos)), LinkResult.LINKED_ELSEWHERE, "A second controller can't take a linked dock");
        controller.unlink(helper.absolutePos(farPos));
        helper.assertTrue(far.getControllerPos() == null, "Unlinking frees the dock");
        helper.assertValueEqual(other.link(helper.absolutePos(farPos)), LinkResult.LINKED, "Then another controller may link it");

        controller.getUpgrades().setStackInSlot(NullControllerBlockEntity.RANGE_SLOT, ItemStack.EMPTY);
        helper.assertTrue(controller.getUpgrades().isItemValid(NullControllerBlockEntity.RANGE_SLOT, new ItemStack(ModItems.CONTROLLER_ENDER_UPGRADE.get())),
                "The Controller Ender upgrade goes in the range slot");
        helper.assertFalse(controller.getUpgrades().isItemValid(NullControllerBlockEntity.CARD_SLOT, new ItemStack(ModItems.CONTROLLER_ENDER_UPGRADE.get())),
                "The card slot only takes Ender cards");
        helper.assertFalse(controller.getUpgrades().isItemValid(NullControllerBlockEntity.CARD_SLOT, new ItemStack(ModItems.ENDER_UPGRADE.get())),
                "A blank Ender card has nothing to recover");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void controller_storage_inserts_to_matching_members_first_and_respects_keep_and_extract_switch(GameTestHelper helper) {
        var controller = controller(helper);
        var a = dock(helper, new BlockPos(3, 1, 1), true);
        var b = dock(helper, new BlockPos(1, 1, 3), true);
        b.createInventory().setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 10));
        controller.link(a.getBlockPos());
        controller.link(b.getBlockPos());
        controller.setPriority(a.getBlockPos(), 5);

        IItemHandler items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CONTROLLER), null);
        helper.assertTrue(items != null, "The controller exposes item storage");
        helper.assertTrue(items.insertItem(0, new ItemStack(Items.COBBLESTONE, 20), false).isEmpty(), "Cobblestone goes in");
        helper.assertTrue(items.insertItem(0, new ItemStack(Items.DIRT, 7), false).isEmpty(), "Dirt goes in");
        helper.assertValueEqual(count(b, Items.COBBLESTONE), 30, "Cobblestone joins the member that already holds it, despite lower priority");
        helper.assertValueEqual(count(a, Items.COBBLESTONE), 0, "The higher-priority member gets no second cobblestone stack");
        helper.assertValueEqual(count(a, Items.DIRT), 7, "New items go to the highest-priority member");

        helper.assertValueEqual(extract(items, Items.COBBLESTONE, 100, true), 29, "Extraction leaves the Keep 1 item");
        helper.assertValueEqual(count(b, Items.COBBLESTONE), 30, "An aborted extraction takes nothing");

        controller.setMayExtract(b.getBlockPos(), false);
        helper.assertValueEqual(extract(items, Items.COBBLESTONE, 100, true), 0, "With its switch off, the member gives nothing");
        b.createInventory().setExtractionMode(0, ItemExtractionMode.KEEP_ALL);
        controller.setMayExtract(b.getBlockPos(), true);
        helper.assertValueEqual(extract(items, Items.COBBLESTONE, 100, true), 0, "Keep All holds through the controller");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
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

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void screen_actions_link_rename_prioritise_and_respect_access(GameTestHelper helper) {
        var controller = controller(helper);
        var dockA = dock(helper, new BlockPos(3, 1, 1), true);
        var dockB = dock(helper, new BlockPos(1, 1, 3), true);
        controller.scan();
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 2.5)));
        controller.setOwner(player.getUUID());
        var menu = new dev.deepdaddyttv.deepnullreforged.controller.ControllerMenu(7, player.getInventory(), controller.getBlockPos(), controller);
        player.containerMenu = menu;

        var views = dev.deepdaddyttv.deepnullreforged.controller.ControllerMenu.views(controller);
        helper.assertTrue(views.stream().anyMatch(v -> v.pos().equals(dockA.getBlockPos()) && !v.linked()), "A found dock is listed as not linked");

        act(helper, player, Action.LINK, dockA.getBlockPos(), 0, "");
        act(helper, player, Action.LINK, dockB.getBlockPos(), 0, "");
        act(helper, player, Action.PRIORITY, dockB.getBlockPos(), 5000, "");
        act(helper, player, Action.RENAME, dockA.getBlockPos(), "  Ores  ", "");
        act(helper, player, Action.EXTRACT, dockA.getBlockPos(), 0, "");
        helper.assertValueEqual(controller.getMembers().size(), 2, "Both docks linked from the screen");
        helper.assertValueEqual(controller.member(dockB.getBlockPos()).orElseThrow().priority(), ControllerPayloads.MAX_PRIORITY, "Priority is capped");
        helper.assertValueEqual(dockA.getStoredDeepNull().getHoverName().getString(), "Ores", "Rename names the docked Null itself, trimmed");
        act(helper, player, Action.RENAME, dockA.getBlockPos(), "", "");
        helper.assertFalse(dockA.getStoredDeepNull().has(net.minecraft.core.component.DataComponents.CUSTOM_NAME), "A blank name clears it");
        act(helper, player, Action.OUTLINE, BlockPos.ZERO, 0, "");
        helper.assertTrue(controller.showsOutline(), "The box button turns the range outline on");
        helper.assertFalse(controller.member(dockA.getBlockPos()).orElseThrow().mayExtract(), "The extract switch turns off");
        views = dev.deepdaddyttv.deepnullreforged.controller.ControllerMenu.views(controller);
        helper.assertValueEqual(views.get(0).pos(), dockB.getBlockPos(), "Rows list the highest priority first");

        act(helper, player, Action.ACCESS, BlockPos.ZERO, 0, "");
        helper.assertValueEqual(controller.getAccessMode(), NullControllerBlockEntity.AccessMode.MEMBERS, "The owner cycles access");
        controller.setOwner(java.util.UUID.randomUUID());
        helper.assertFalse(menu.stillValid(player), "Someone else's Members controller closes for a player not on the list");
        helper.assertFalse(ControllerPayloads.handleAction(new ControllerPayloads.ControllerActionPayload(7, Action.UNLINK, net.minecraft.core.GlobalPos.of(helper.getLevel().dimension(), dockA.getBlockPos()), 0, ""), player),
                "Actions are refused without access");
        helper.assertValueEqual(controller.getMembers().size(), 2, "Nothing was unlinked");
        controller.setAccessMode(NullControllerBlockEntity.AccessMode.PUBLIC);
        act(helper, player, Action.ACCESS, BlockPos.ZERO, 0, "");
        helper.assertValueEqual(controller.getAccessMode(), NullControllerBlockEntity.AccessMode.PUBLIC, "Only the owner changes access");
        act(helper, player, Action.UNLINK, dockA.getBlockPos(), 0, "");
        helper.assertValueEqual(controller.getMembers().size(), 1, "A public controller lets anyone unlink");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void a_null_opened_through_the_controller_stays_open_away_from_the_dock(GameTestHelper helper) {
        var controller = controller(helper);
        controller.getUpgrades().setStackInSlot(NullControllerBlockEntity.RANGE_SLOT, new ItemStack(ModItems.CONTROLLER_RANGE_UPGRADES.get(0).get()));
        BlockPos farPos = FAR_DOCK.above(2);
        var far = dock(helper, farPos, true);
        controller.link(far.getBlockPos());
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 2.5)));
        controller.setOwner(player.getUUID());

        var direct = dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu.forDock(3, player.getInventory(), far);
        helper.assertFalse(direct.stillValid(player), "Opened directly, a dock 12 blocks away is out of reach");
        var remote = dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu.forDock(4, player.getInventory(), far).viaController(controller.getBlockPos());
        helper.assertTrue(remote.stillValid(player), "Through the controller it stays open");

        controller.getUpgrades().setStackInSlot(NullControllerBlockEntity.RANGE_SLOT, ItemStack.EMPTY);
        helper.assertFalse(remote.stillValid(player), "It closes when the dock drops out of range");
        controller.getUpgrades().setStackInSlot(NullControllerBlockEntity.RANGE_SLOT, new ItemStack(ModItems.CONTROLLER_RANGE_UPGRADES.get(0).get()));
        controller.unlink(far.getBlockPos());
        helper.assertFalse(remote.stillValid(player), "It closes when the dock is unlinked");
        controller.link(far.getBlockPos());
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 1, 30.5)));
        helper.assertFalse(remote.stillValid(player), "It closes when the player walks away from the controller");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void an_ender_card_in_the_card_slot_gives_its_items_back(GameTestHelper helper) {
        var controller = controller(helper);
        var target = dock(helper, new BlockPos(3, 1, 1), true);
        controller.link(target.getBlockPos());
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 2.5)));
        controller.setOwner(player.getUUID());
        var menu = new dev.deepdaddyttv.deepnullreforged.controller.ControllerMenu(7, player.getInventory(), controller.getBlockPos(), controller);
        player.containerMenu = menu;

        var channels = dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels.get();
        var channel = channels.create(false, DeepNullTier.GOLD, null, null);
        var stacks = net.minecraft.core.NonNullList.withSize(DeepNullTier.GOLD.slotCount(), ItemStack.EMPTY);
        stacks.set(0, new ItemStack(Items.COBBLESTONE, 200));
        stacks.set(1, new ItemStack(Items.DIRT, 30));
        DeepNullInventory.setChannelItems(helper.getLevel().registryAccess(), channel, stacks);
        ItemStack card = new ItemStack(ModItems.ENDER_UPGRADE.get());
        dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem.setChannel(card, channel.id(), false, DeepNullTier.GOLD, null);
        helper.assertTrue(controller.getUpgrades().isItemValid(NullControllerBlockEntity.CARD_SLOT, card), "A linked card goes in the Card slot");
        controller.getUpgrades().setStackInSlot(NullControllerBlockEntity.CARD_SLOT, card);

        var contents = dev.deepdaddyttv.deepnullreforged.controller.ControllerCards.contents(controller);
        helper.assertValueEqual(contents.size(), 2, "The Card view lists both stored stacks");
        act(helper, player, Action.CARD_TAKE, BlockPos.ZERO, 0, "");
        helper.assertValueEqual(player.getInventory().countItem(Items.COBBLESTONE), 64, "Click takes one stack");
        act(helper, player, Action.CARD_TAKE, BlockPos.ZERO, 0, "fill");
        helper.assertValueEqual(player.getInventory().countItem(Items.COBBLESTONE), 200, "Shift-click takes the rest while it fits");
        act(helper, player, Action.CARD_MOVE, target.getBlockPos(), 0, "");
        helper.assertValueEqual(count(target, Items.DIRT), 30, "Move puts the card's items into the chosen Null");
        helper.assertTrue(dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem.getChannel(
                controller.getUpgrades().getStackInSlot(NullControllerBlockEntity.CARD_SLOT)) == null, "An emptied card turns blank");
        channels.remove(channel.id());
        helper.succeed();
    }

    private static void act(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player, Action action, BlockPos pos, int value, String text) {
        helper.assertTrue(ControllerPayloads.handleAction(new ControllerPayloads.ControllerActionPayload(7, action, net.minecraft.core.GlobalPos.of(helper.getLevel().dimension(), pos), value, text), player),
                "The controller screen accepts " + action);
    }

    private static void act(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player, Action action, BlockPos pos, String text, String ignored) {
        act(helper, player, action, pos, 0, text);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void a_broken_controller_keeps_its_upgrades(GameTestHelper helper) {
        var controller = controller(helper);
        var range = new ItemStack(ModItems.CONTROLLER_RANGE_UPGRADES.get(3).get());
        controller.getUpgrades().setStackInSlot(NullControllerBlockEntity.RANGE_SLOT, range.copy());
        ItemStack card = new ItemStack(ModItems.ENDER_UPGRADE.get());
        dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem.setChannel(card, java.util.UUID.randomUUID(), false,
                dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.GOLD, null);
        controller.getUpgrades().setStackInSlot(NullControllerBlockEntity.CARD_SLOT, card.copy());
        var level = helper.getLevel();
        var pos = helper.absolutePos(CONTROLLER);
        var drops = net.minecraft.world.level.block.Block.getDrops(level.getBlockState(pos), level, pos, controller, null, new ItemStack(Items.DIAMOND_PICKAXE));
        helper.assertValueEqual(drops.size(), 1, "Only the controller drops");
        ItemStack dropped = drops.get(0);
        helper.assertTrue(dropped.is(ModItems.NULL_CONTROLLER.get()), "It drops itself");

        BlockPos second = new BlockPos(3, 1, 3);
        helper.setBlock(second, ModBlocks.NULL_CONTROLLER.get());
        var placed = (NullControllerBlockEntity) level.getBlockEntity(helper.absolutePos(second));
        placed.applyComponentsFromItemStack(dropped);
        helper.assertTrue(ItemStack.isSameItem(placed.getUpgrades().getStackInSlot(NullControllerBlockEntity.RANGE_SLOT), range), "The range upgrade comes back");
        helper.assertTrue(ItemStack.isSameItemSameComponents(placed.getUpgrades().getStackInSlot(NullControllerBlockEntity.CARD_SLOT), card), "The Ender card comes back");
        helper.assertValueEqual(placed.getRange(), 48, "The placed controller has the Gold range");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void controller_energy_sums_members_and_only_drains_where_allowed(GameTestHelper helper) {
        var controller = controller(helper);
        var a = dock(helper, new BlockPos(3, 1, 1), false);
        var b = dock(helper, new BlockPos(1, 1, 3), false);
        dock(helper, new BlockPos(3, 1, 3), true); // no Energy upgrade: not part of energy
        for (var dock : new DeepNullDockBlockEntity[]{a, b}) {
            dock.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.DIAMOND));
            dock.createInventory().getUpgradeHandler().setStackInSlot(
                    dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType.ENERGY.slot(),
                    DeepNullGameTestSupport.upgradeStack(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType.ENERGY));
        }
        a.createInventory().receiveEnergy(1000, false);
        b.createInventory().receiveEnergy(300, false);
        controller.link(a.getBlockPos());
        controller.link(b.getBlockPos());
        controller.link(helper.absolutePos(new BlockPos(3, 1, 3)));
        controller.setMayExtract(a.getBlockPos(), false);

        var energy = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(CONTROLLER), null);
        helper.assertTrue(energy != null, "The controller exposes energy");
        helper.assertValueEqual(energy.getEnergyStored(), 1300, "Stored energy is the sum of the members");
        int taken = energy.extractEnergy(5000, false);
        helper.assertTrue(taken > 0 && taken <= 300, "Only the member that allows it gives energy, got " + taken);
        helper.assertValueEqual(a.createInventory().getEnergyStored(), 1000, "The locked member keeps its energy");
        int given = energy.receiveEnergy(200, false);
        helper.assertTrue(given > 0, "Energy can be pushed in");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void the_dock_access_tab_sets_access_and_unlinks(GameTestHelper helper) {
        var controller = controller(helper);
        var dock = dock(helper, new BlockPos(3, 1, 1), true);
        net.minecraft.world.entity.player.Player owner = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        dock.setOwner(null);
        controller.setOwner(owner.getUUID());
        var pos = controller.here(dock.getBlockPos());
        int set = dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads.MenuDockAccessPayload.SET_ACCESS;
        int unlink = dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads.MenuDockAccessPayload.UNLINK;
        helper.assertTrue(dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads.applyDockAccess(dock, owner, set,
                dev.deepdaddyttv.deepnullreforged.block.DockAccess.TEAM.ordinal()), "Anyone may set access on a dock with no owner");
        helper.assertValueEqual(dock.getOwner(), owner.getUUID(), "Which makes them its owner");
        helper.assertValueEqual(dock.getAccess(), dev.deepdaddyttv.deepnullreforged.block.DockAccess.TEAM, "Access is My team");
        net.minecraft.world.entity.player.Player stranger = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        if (!stranger.getUUID().equals(owner.getUUID())) {
            helper.assertFalse(dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads.applyDockAccess(dock, stranger, set,
                    dev.deepdaddyttv.deepnullreforged.block.DockAccess.EVERYONE.ordinal()), "Another player can't change it");
            helper.assertValueEqual(dock.getAccess(), dev.deepdaddyttv.deepnullreforged.block.DockAccess.TEAM, "Access is unchanged");
        }
        helper.assertFalse(dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads.applyDockAccess(dock, owner, set, 9), "Bad values are refused");
        helper.assertValueEqual(controller.link(pos), LinkResult.LINKED, "The owner's controller links it");
        helper.assertTrue(dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads.applyDockAccess(dock, owner, unlink, 0), "Unlink from the dock");
        helper.assertTrue(dock.getControllerLink() == null, "The dock forgets its controller");
        helper.assertTrue(controller.member(pos).isEmpty(), "And the controller drops the dock");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void a_dock_only_shows_in_controllers_its_access_allows(GameTestHelper helper) {
        var controller = controller(helper);
        var dock = dock(helper, new BlockPos(3, 1, 1), true);
        java.util.UUID mine = java.util.UUID.randomUUID();
        java.util.UUID theirs = java.util.UUID.randomUUID();
        dock.setOwner(mine);
        controller.setOwner(theirs);
        var pos = controller.here(dock.getBlockPos());
        helper.assertFalse(controller.scan().contains(pos), "Another player's controller doesn't list an Only me dock");
        helper.assertValueEqual(controller.link(pos), LinkResult.NO_ACCESS, "Nor can it link it");
        dock.setAccess(dev.deepdaddyttv.deepnullreforged.block.DockAccess.TEAM);
        helper.assertValueEqual(controller.link(pos), LinkResult.NO_ACCESS, "My team without a shared team still refuses");
        dock.setAccess(dev.deepdaddyttv.deepnullreforged.block.DockAccess.EVERYONE);
        helper.assertTrue(controller.scan().contains(pos), "Everyone lists it");
        helper.assertValueEqual(controller.link(pos), LinkResult.LINKED, "And links it");
        dock.setAccess(dev.deepdaddyttv.deepnullreforged.block.DockAccess.OWNER);
        helper.assertTrue(controller.member(pos).isEmpty(), "Taking access back unlinks it");
        helper.assertTrue(controller.activeDocks().isEmpty(), "And the dock drops out of the network");
        controller.setOwner(mine);
        helper.assertValueEqual(controller.link(pos), LinkResult.LINKED, "The owner's own controller can link it");
        helper.assertValueEqual(controller.stateOf(controller.member(pos).orElseThrow()), NullControllerBlockEntity.MemberState.ACTIVE,
                "The owner's own controller always sees it");
        helper.succeed();
    }

    /** Gives the dock an owner who isn't {@code player}. */
    private static DeepNullDockBlockEntity someoneElsesDock(GameTestHelper helper) {
        var dock = dock(helper, new BlockPos(3, 1, 1), true);
        dock.setOwner(java.util.UUID.randomUUID());
        return dock;
    }

    private static void click(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player, BlockPos at, boolean crouch, ItemStack held) {
        player.setShiftKeyDown(crouch);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held);
        var hit = new net.minecraft.world.phys.BlockHitResult(at.getCenter(), net.minecraft.core.Direction.UP, at, false);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        player.setShiftKeyDown(false);
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void only_me_keeps_other_players_off_the_docked_null(GameTestHelper helper) {
        var dock = someoneElsesDock(helper);
        BlockPos at = dock.getBlockPos();
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(at.getCenter().add(0, 1, 0));
        try {
            for (var access : java.util.List.of(dev.deepdaddyttv.deepnullreforged.block.DockAccess.OWNER, dev.deepdaddyttv.deepnullreforged.block.DockAccess.TEAM)) {
                dock.setAccess(access);
                click(helper, player, at, false, ItemStack.EMPTY);
                helper.assertTrue(player.containerMenu == player.inventoryMenu, access + ": the screen stays shut");
                click(helper, player, at, false, new ItemStack(Items.STICK));
                helper.assertTrue(player.containerMenu == player.inventoryMenu, access + ": also with an item in hand");
                click(helper, player, at, true, ItemStack.EMPTY);
                helper.assertTrue(dock.hasStoredDeepNull(), access + ": crouching doesn't take the Null");
                click(helper, player, at, true, new ItemStack(Items.STICK));
                helper.assertTrue(dock.hasStoredDeepNull(), access + ": nor with an item in hand");
                click(helper, player, at, true, new ItemStack(ModItems.ENDER_UPGRADE.get()));
                helper.assertTrue(dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem.getChannel(player.getMainHandItem()) == null,
                        access + ": an Ender Upgrade doesn't link it");
                ItemStack fuzzy = new ItemStack(ModItems.FUZZY_UPGRADE.get());
                click(helper, player, at, true, fuzzy);
                helper.assertValueEqual(player.getMainHandItem().getCount(), 1, access + ": an upgrade isn't installed");
                ItemStack sync = new ItemStack(ModItems.SYNCHRONIZER.get());
                dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem.storeDockSides(sync, dock.packSideModes(), 7, 70);
                click(helper, player, at, false, sync);
                helper.assertTrue(dock.getTransferLimit() != 7, access + ": a Synchronizer doesn't paste");
            }
            dock.setAccess(dev.deepdaddyttv.deepnullreforged.block.DockAccess.EVERYONE);
            click(helper, player, at, true, new ItemStack(ModItems.FUZZY_UPGRADE.get()));
            helper.assertTrue(player.getMainHandItem().isEmpty(), "Everyone can install an upgrade");
            ItemStack paste = new ItemStack(ModItems.SYNCHRONIZER.get());
            dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem.storeDockSides(paste, dock.packSideModes(), 7, 70);
            click(helper, player, at, false, paste);
            helper.assertValueEqual(dock.getTransferLimit(), 7, "And paste with a Synchronizer");
            var menu = dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu.forDock(1, player.getInventory(), dock);
            helper.assertTrue(menu.stillValid(player), "Everyone may keep the screen open");
            dock.setAccess(dev.deepdaddyttv.deepnullreforged.block.DockAccess.OWNER);
            helper.assertFalse(menu.stillValid(player), "It closes when the owner takes the access back");
            dock.setOwner(player.getUUID());
            click(helper, player, at, true, ItemStack.EMPTY);
            helper.assertFalse(dock.hasStoredDeepNull(), "The owner takes the Null out");
            dock.setOwner(java.util.UUID.randomUUID());
            click(helper, player, at, false, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
            helper.assertFalse(dock.hasStoredDeepNull(), "Another player can't dock a Null here, where they couldn't get it back");
            dock.setOwner(null);
            click(helper, player, at, false, player.getMainHandItem());
            helper.assertTrue(dock.hasStoredDeepNull(), "A dock with no owner takes anyone's");
            click(helper, player, at, true, ItemStack.EMPTY);
            helper.assertFalse(dock.hasStoredDeepNull(), "And gives it to anyone");
        } finally {
            DeepNullGameTestSupport.leave(helper, player);
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void only_the_players_a_dock_allows_can_break_it(GameTestHelper helper) {
        var dock = someoneElsesDock(helper);
        BlockPos at = dock.getBlockPos();
        var player = helper.makeMockServerPlayerInLevel();
        player.setPos(at.getCenter().add(0, 1, 0));
        try {
            for (var mode : java.util.List.of(net.minecraft.world.level.GameType.SURVIVAL, net.minecraft.world.level.GameType.CREATIVE)) {
                player.setGameMode(mode);
                boolean operator = player.canUseGameMasterBlocks();
                if (operator) {
                    continue; // an operator in Creative may clear any dock
                }
                helper.assertValueEqual(helper.getLevel().getBlockState(at).getDestroyProgress(player, helper.getLevel(), at), 0.0F, mode + ": no progress");
                helper.assertFalse(player.gameMode.destroyBlock(at), mode + ": the dock stays");
                helper.assertTrue(helper.getLevel().getBlockEntity(at) == dock && dock.hasStoredDeepNull(), mode + ": with its Null");
            }
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            dock.setAccess(dev.deepdaddyttv.deepnullreforged.block.DockAccess.EVERYONE);
            helper.assertTrue(helper.getLevel().getBlockState(at).getDestroyProgress(player, helper.getLevel(), at) > 0.0F, "Everyone can mine it");
            helper.assertTrue(player.gameMode.destroyBlock(at), "And break it");
        } finally {
            DeepNullGameTestSupport.leave(helper, player);
        }
        helper.succeed();
    }

    /** Minecraft keeps checking a dig that ended too early, so a refused one must not finish later, from anywhere. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void a_refused_dig_does_not_finish_once_the_dock_is_shared(GameTestHelper helper) {
        var dock = someoneElsesDock(helper);
        dock.setAccess(dev.deepdaddyttv.deepnullreforged.block.DockAccess.TEAM);
        BlockPos at = dock.getBlockPos();
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(at.getCenter().add(0, 1, 0));
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        try {
            for (var action : java.util.List.of(net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK,
                    net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK)) {
                player.gameMode.handleBlockBreakAction(at, action, net.minecraft.core.Direction.UP, helper.getLevel().getMaxBuildHeight(), 0);
            }
            dock.setAccess(dev.deepdaddyttv.deepnullreforged.block.DockAccess.EVERYONE);
            for (int tick = 0; tick < 400; tick++) {
                player.gameMode.tick();
            }
            helper.assertTrue(helper.getLevel().getBlockEntity(at) == dock && dock.hasStoredDeepNull(), "The dock is still there with its Null");
        } finally {
            DeepNullGameTestSupport.leave(helper, player);
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void hoppers_ignore_dock_access(GameTestHelper helper) {
        var dock = someoneElsesDock(helper);
        var handler = helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, dock.getBlockPos(), net.minecraft.core.Direction.UP);
        helper.assertTrue(handler != null, "The dock still offers its storage");
        helper.assertTrue(net.neoforged.neoforge.items.ItemHandlerHelper.insertItem(handler, new ItemStack(Items.COBBLESTONE, 5), false).isEmpty(),
                "An Only me dock still takes items from pipes");
        helper.assertValueEqual(count(dock, Items.COBBLESTONE), 5, "And stores them");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void taking_access_back_frees_the_dock_for_its_owners_controller(GameTestHelper helper) {
        var theirs = controller(helper);
        var dock = dock(helper, new BlockPos(3, 1, 1), true);
        BlockPos minePos = new BlockPos(1, 1, 4);
        helper.setBlock(minePos, ModBlocks.NULL_CONTROLLER.get().defaultBlockState());
        var mine = (NullControllerBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(minePos));
        java.util.UUID owner = java.util.UUID.randomUUID();
        dock.setOwner(owner);
        mine.setOwner(owner);
        theirs.setOwner(java.util.UUID.randomUUID());
        dock.setAccess(dev.deepdaddyttv.deepnullreforged.block.DockAccess.EVERYONE);
        var pos = mine.here(dock.getBlockPos());
        helper.assertValueEqual(theirs.link(pos), LinkResult.LINKED, "A shared dock joins another player's controller");
        helper.assertValueEqual(mine.link(pos), LinkResult.LINKED_ELSEWHERE, "Which holds it");
        dock.setAccess(dev.deepdaddyttv.deepnullreforged.block.DockAccess.OWNER);
        helper.assertTrue(theirs.member(pos).isEmpty(), "Taking access back unlinks it there");
        helper.assertTrue(dock.getControllerLink() == null, "And the dock forgets that controller");
        mine.scan();
        helper.assertTrue(dev.deepdaddyttv.deepnullreforged.controller.ControllerMenu.views(mine).stream().anyMatch(row -> row.dock().equals(pos)),
                "The owner's controller lists it again");
        helper.assertValueEqual(mine.link(pos), LinkResult.LINKED, "And links it");
        dock.setAccess(dev.deepdaddyttv.deepnullreforged.block.DockAccess.EVERYONE);
        dock.setAccess(dev.deepdaddyttv.deepnullreforged.block.DockAccess.OWNER);
        helper.assertTrue(mine.member(pos).isPresent(), "The owner's own controller keeps it through every change");
        // The same when the other controller loses access without the setting changing, as when its owner leaves the team.
        mine.unlink(pos);
        theirs.setOwner(owner);
        helper.assertValueEqual(theirs.link(pos), LinkResult.LINKED, "Linked while it has access");
        theirs.setOwner(java.util.UUID.randomUUID());
        helper.assertValueEqual(theirs.stateOf(theirs.member(pos).orElseThrow()), NullControllerBlockEntity.MemberState.NO_ACCESS, "That shows No access");
        helper.assertValueEqual(mine.link(pos), LinkResult.LINKED, "And the owner's controller can take it over");
        helper.assertTrue(theirs.member(pos).isEmpty(), "Out of the other one");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void the_controller_ender_upgrade_reaches_every_dimension(GameTestHelper helper) {
        var controller = controller(helper);
        var nether = helper.getLevel().getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        helper.assertTrue(nether != null, "The Nether exists");
        BlockPos netherPos = new BlockPos(4096 + helper.absolutePos(BlockPos.ZERO).getX() % 1024, 100, 4096 + helper.absolutePos(BlockPos.ZERO).getZ() % 1024);
        nether.setBlockAndUpdate(netherPos, ModBlocks.DEEP_NULL_DOCK.get().defaultBlockState());
        var far = (DeepNullDockBlockEntity) nether.getBlockEntity(netherPos);
        far.setStoredDeepNull(DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE));
        var global = net.minecraft.core.GlobalPos.of(net.minecraft.world.level.Level.NETHER, netherPos);
        try {
            helper.assertFalse(controller.scan().contains(global), "A ranged controller doesn't see the Nether");
            helper.assertValueEqual(controller.link(global), LinkResult.OUT_OF_RANGE, "Nor link it");
            controller.getUpgrades().setStackInSlot(NullControllerBlockEntity.RANGE_SLOT, new ItemStack(ModItems.CONTROLLER_ENDER_UPGRADE.get()));
            helper.assertTrue(controller.isUnlimited(), "The Controller Ender upgrade removes the range limit");
            helper.assertTrue(controller.scan().contains(global), "Rescan finds the Nether dock");
            helper.assertValueEqual(controller.link(global), LinkResult.LINKED, "And links it");
            helper.assertTrue(far.isLinkedTo(controller.globalPos()), "The Nether dock remembers an Overworld controller");
            helper.assertValueEqual(controller.stateOf(controller.member(global).orElseThrow()), NullControllerBlockEntity.MemberState.ACTIVE, "It is active");
            IItemHandler handler = controller.getItemHandler();
            helper.assertTrue(handler.insertItem(0, new ItemStack(Items.COBBLESTONE, 10), false).isEmpty(), "Items go to the Nether Null");
            helper.assertValueEqual(count(far, Items.COBBLESTONE), 10, "The Nether Null holds them");
            controller.getUpgrades().setStackInSlot(NullControllerBlockEntity.RANGE_SLOT, ItemStack.EMPTY);
            helper.assertValueEqual(controller.stateOf(controller.member(global).orElseThrow()), NullControllerBlockEntity.MemberState.OUT_OF_RANGE,
                    "Taking the upgrade out puts it out of range");
            controller.unlink(global);
            helper.assertTrue(far.getControllerLink() == null, "Unlinking frees the Nether dock");
        } finally {
            far.setStoredDeepNull(ItemStack.EMPTY);
            nether.removeBlock(netherPos, false);
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void a_reloaded_controller_lists_its_docks_without_a_rescan(GameTestHelper helper) {
        // DeepPC ccf7529: after a reload the list read "No docks found" until Rescan, because scans aren't saved.
        var controller = controller(helper);
        dock(helper, new BlockPos(3, 1, 1), true);
        var found = controller.here(helper.absolutePos(new BlockPos(3, 1, 1)));
        helper.assertTrue(controller.getLastScan().isEmpty(), "A freshly loaded controller has no scan yet");
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        controller.setOwner(player.getUUID());
        dev.deepdaddyttv.deepnullreforged.controller.ControllerMenu.open(player, controller);
        helper.assertTrue(controller.getLastScan().contains(found), "Opening the screen scans once, so the dock is listed");
        player.closeContainer();
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void an_unloading_dock_stays_listed_and_a_broken_one_leaves(GameTestHelper helper) {
        // DeepPC e9cdaa7: the dock's setRemoved read the block state while its chunk unloaded, which froze the server
        // at shutdown. Unloading (setRemoved alone) must keep the dock listed and touch nothing; breaking removes it.
        BlockPos pos = new BlockPos(3, 1, 1);
        var dock = dock(helper, pos, false);
        var listed = net.minecraft.core.GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(pos));
        var registry = dev.deepdaddyttv.deepnullreforged.controller.DockRegistry.get(helper.getLevel());
        helper.assertTrue(registry.all().contains(listed), "A placed dock is listed");
        dock.setRemoved();
        helper.assertTrue(registry.all().contains(listed), "An unloading dock stays listed");
        dock.clearRemoved();
        helper.destroyBlock(pos);
        helper.assertFalse(registry.all().contains(listed), "A broken dock leaves the list");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void controller_rename_packet_carries_a_full_length_name(GameTestHelper helper) {
        // DeepPC ccf7529: a 42-character rename kicked the player because the packet stopped at 32 characters.
        String name = "x".repeat(dev.deepdaddyttv.deepnullreforged.controller.ControllerPayloads.ControllerActionPayload.MAX_TEXT);
        var payload = new dev.deepdaddyttv.deepnullreforged.controller.ControllerPayloads.ControllerActionPayload(3, 4,
                net.minecraft.core.GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(net.minecraft.core.BlockPos.ZERO)), 0, name);
        var buffer = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), helper.getLevel().registryAccess());
        try {
            dev.deepdaddyttv.deepnullreforged.controller.ControllerPayloads.ControllerActionPayload.STREAM_CODEC.encode(buffer, payload);
            var decoded = dev.deepdaddyttv.deepnullreforged.controller.ControllerPayloads.ControllerActionPayload.STREAM_CODEC.decode(buffer);
            helper.assertValueEqual(decoded, payload, "A full-length rename survives the trip");
        } finally {
            buffer.release();
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void controller_recipe_hands_the_deepnull_back(GameTestHelper helper) {
        ItemStack deepNull = DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD);
        new DeepNullInventory(DeepNullTier.GOLD, deepNull, helper.getLevel().registryAccess(), null)
                .setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
        ItemStack obsidian = new ItemStack(Items.OBSIDIAN);
        net.minecraft.world.item.crafting.CraftingInput input = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, java.util.List.of(
                obsidian, deepNull, obsidian,
                new ItemStack(Items.COMPARATOR), new ItemStack(Items.DIAMOND), new ItemStack(Items.COMPARATOR),
                obsidian, new ItemStack(Items.HOPPER), obsidian));
        var recipe = CraftingTransferRegressionGameTests.recipe(helper.getLevel(), "deepnullreforged:null_controller").value();
        helper.assertTrue(recipe.matches(input, helper.getLevel()), "Controller recipe should accept a filled DeepNull");
        helper.assertValueEqual(recipe.assemble(input, helper.getLevel().registryAccess()).getItem(), ModBlocks.NULL_CONTROLLER.get().asItem(), "Controller recipe output");
        var remaining = recipe.getRemainingItems(input);
        ItemStack returned = remaining.get(1);
        helper.assertTrue(ItemStack.isSameItemSameComponents(returned, deepNull) && returned.getCount() == 1, "The DeepNull should come back in the grid unchanged");
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(
                new DeepNullInventory(DeepNullTier.GOLD, returned, helper.getLevel().registryAccess(), null), Items.COBBLESTONE), 40, "Returned DeepNull keeps its contents");
        helper.assertTrue(remaining.get(0).isEmpty(), "Obsidian is used up");
        helper.succeed();
    }

    private static int extract(IItemHandler handler, Item item, int max, boolean simulate) {
        int taken = 0;
        for (int slot = 0; slot < handler.getSlots() && taken < max; slot++) {
            if (handler.getStackInSlot(slot).is(item)) {
                taken += handler.extractItem(slot, max - taken, simulate).getCount();
            }
        }
        return taken;
    }
}
