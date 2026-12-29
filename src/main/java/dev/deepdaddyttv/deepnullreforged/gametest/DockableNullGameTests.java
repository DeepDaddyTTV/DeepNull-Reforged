package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.api.DockableNull;
import dev.deepdaddyttv.deepnullreforged.api.StyleableNull;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity.LinkResult;
import dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity.MemberState;
import dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.NullTrimPattern;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenuOpener;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** An add-on's Null in a Docking Station. The add-on item exists only on the GameTest server. */
public final class DockableNullGameTests implements ChunkLoadedGameTest {
    private static final ResourceLocation ADD_ON = DeepNullReforged.id("test_add_on_null");
    private static final int ADD_ON_FRAME = 0x8A1D32;
    private static final ResourceLocation STYLEABLE = DeepNullReforged.id("test_styleable_null");
    private static final Map<BlockPos, Integer> TICKS = new ConcurrentHashMap<>();
    private static final Map<BlockPos, BlockPos> OPENED = new ConcurrentHashMap<>();

    public DockableNullGameTests() {
    }

    /** Called while mods load, and only on the GameTest server. */
    public static void registerItems() {
        Registry.register(BuiltInRegistries.ITEM, ADD_ON, new AddOnNull(new Item.Properties().stacksTo(16)));
        Registry.register(BuiltInRegistries.ITEM, STYLEABLE, new StyleableAddOnNull(new Item.Properties().stacksTo(16)));
    }

    private static final class StyleableAddOnNull extends Item implements StyleableNull {
        StyleableAddOnNull(Properties properties) {
            super(properties);
        }

        @Override
        public DeepNullTier styleTier(ItemStack stack) {
            return DeepNullTier.GOLD;
        }

        @Override
        public int styleFrameColor(ItemStack stack) {
            return ADD_ON_FRAME;
        }
    }

    private static final class AddOnNull extends Item implements DockableNull {
        AddOnNull(Properties properties) {
            super(properties);
        }

        @Override
        public void openDocked(ServerPlayer player, DeepNullDockBlockEntity dock, @Nullable BlockPos controllerPos) {
            OPENED.put(dock.getBlockPos().immutable(), controllerPos == null ? dock.getBlockPos() : controllerPos);
        }

        @Override
        public void dockedTick(ServerLevel level, BlockPos pos, DeepNullDockBlockEntity dock, ItemStack docked) {
            TICKS.merge(pos.immutable(), 1, Integer::sum);
        }

        @Override
        public InteractionResult useItemOnDocked(Player player, InteractionHand hand, ItemStack held, DeepNullDockBlockEntity dock) {
            if (held.is(ModItems.ENDER_UPGRADE.get())) {
                held.set(DataComponents.CUSTOM_NAME, Component.literal("Linked"));
                return InteractionResult.SUCCESS;
            }
            if (!held.is(Items.STICK)) {
                // An empty hand must never get here. Failing would keep the screen from opening.
                return held.isEmpty() ? InteractionResult.FAIL : InteractionResult.PASS;
            }
            held.shrink(1);
            return InteractionResult.SUCCESS;
        }
    }

    private static ItemStack addOn() {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ADD_ON));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal("Add-on"));
        return stack;
    }

    private static DeepNullDockBlockEntity dock(GameTestHelper helper, BlockPos pos, ItemStack docked) {
        helper.setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        if (!docked.isEmpty()) {
            dock.setStoredDeepNull(docked);
        }
        return dock;
    }

    private static void click(GameTestHelper helper, ServerPlayer player, BlockPos pos, boolean crouch) {
        BlockPos absolute = helper.absolutePos(pos);
        player.setShiftKeyDown(crouch);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(absolute.getCenter(), Direction.UP, absolute, false));
        player.setShiftKeyDown(false);
    }

    private static ItemStack styleable(int count) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(STYLEABLE), count);
        CompoundTag own = new CompoundTag();
        own.putString("Contents", "kept");
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(own));
        return stack;
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void ender_upgrade_crouch_click_reaches_an_add_on_null(GameTestHelper helper) {
        BlockPos addOnPos = new BlockPos(1, 1, 2);
        BlockPos nullPos = new BlockPos(3, 1, 2);
        dock(helper, addOnPos, addOn());
        dock(helper, nullPos, new ItemStack(ModItems.IRON_DEEP_NULL.get()));
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ENDER_UPGRADE.get()));
        click(helper, player, addOnPos, true);
        helper.assertTrue(player.getMainHandItem().has(DataComponents.CUSTOM_NAME) && !EnderUpgradeItem.isLinked(player.getMainHandItem()), "The add-on should get the click");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ENDER_UPGRADE.get()));
        click(helper, player, nullPos, true);
        helper.assertTrue(EnderUpgradeItem.isLinked(player.getMainHandItem()), "A docked DeepNull should still be linked");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void style_tab_colours_trims_and_resets_an_add_on_null(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, pos);
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        var handler = workbench.getItemHandler();
        int slot = NullWorkbenchBlockEntity.NULL_SLOT;
        ItemStack fresh = styleable(1);
        handler.setStackInSlot(slot, fresh.copy());
        helper.assertTrue(DeepNullInventory.readStyleRenderData(fresh).glassColor() == DeepNullInventory.readStyleRenderData(
                DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD)).glassColor(), "It starts with its tier's glass colour");

        handler.setStackInSlot(NullWorkbenchBlockEntity.STYLE_TEMPLATE_SLOT, new ItemStack(Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE, 2));
        helper.assertTrue(workbench.applyStyleColors(0x112233, 0x445566, 0xCB2B18, player), "Apply");
        ItemStack styled = workbench.getStackInSlot(slot);
        var style = DeepNullInventory.readStyleRenderData(styled);
        helper.assertTrue(style.frameColor() == 0x112233 && style.glassColor() == 0x445566 && style.trimColor() == 0xCB2B18, "All three colours are set");
        helper.assertValueEqual(style.trimPattern(), NullTrimPattern.SENTRY, "So is the trim");
        helper.assertValueEqual(handler.getStackInSlot(NullWorkbenchBlockEntity.STYLE_TEMPLATE_SLOT).getCount(), 1, "One template is used");
        CompoundTag data = styled.get(DataComponents.CUSTOM_DATA).copyTag();
        helper.assertValueEqual(data.getString("Contents"), "kept", "The add-on's own data stays");
        helper.assertValueEqual(data.getCompound("DeepNull").size(), 4, "Nothing but the style is added");

        handler.setStackInSlot(NullWorkbenchBlockEntity.STYLE_TEMPLATE_SLOT, ItemStack.EMPTY);
        handler.setStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT, new ItemStack(Items.CREEPER_HEAD));
        helper.assertFalse(workbench.applyStyleColors(1, 2, 3, player), "Glass designs are not for add-on Nulls");
        helper.assertValueEqual(handler.getStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT).getCount(), 1, "The head is not used up");
        handler.setStackInSlot(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT, ItemStack.EMPTY);

        helper.assertFalse(workbench.canBackup() || workbench.canRestore() || workbench.canCopy(), "The Sync tab has nothing to do with it");
        helper.assertTrue(workbench.resetStyleColors(player), "Reset");
        helper.assertTrue(ItemStack.matches(workbench.getStackInSlot(slot), fresh), "Reset gives back the plain item");
        helper.assertValueEqual(player.getInventory().countItem(Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE), 1, "And the template");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void opening_a_docked_null_does_not_use_the_held_item(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        // Like the player on the client, a mock player isn't a ServerPlayer.
        Player player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        BlockHitResult hit = new BlockHitResult(helper.absolutePos(pos).getCenter(), Direction.UP, helper.absolutePos(pos), false);
        for (ItemStack docked : new ItemStack[]{DeepNullGameTestSupport.deepNullStack(DeepNullTier.DIAMOND), addOn()}) {
            dock(helper, pos, docked);
            for (Item item : new Item[]{Items.ENDER_PEARL, Items.BREAD, Items.COBBLESTONE, Items.WATER_BUCKET}) {
                ItemStack held = new ItemStack(item);
                player.setItemInHand(InteractionHand.MAIN_HAND, held);
                // The game asks the block with the item first, then without it. The item is only used if both pass.
                boolean taken = helper.getBlockState(pos).useItemOn(held, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit).consumesAction()
                        || helper.getBlockState(pos).useWithoutItem(helper.getLevel(), player, hit).consumesAction();
                helper.assertTrue(taken, "The click ends at the dock with " + item + " and " + docked);
            }
            helper.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
        }
        helper.succeed();
    }


    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void add_on_null_keeps_its_own_frame_colour(GameTestHelper helper) {
        ItemStack fresh = styleable(1);
        int grey = DeepNullInventory.readStyleRenderData(DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD)).frameColor();
        StyleableNull undecided = stack -> DeepNullTier.GOLD;
        helper.assertValueEqual(undecided.styleFrameColor(fresh), grey, "Without a colour of its own it has a DeepNull's");
        helper.assertValueEqual(DeepNullInventory.readStyleRenderData(fresh).frameColor(), ADD_ON_FRAME, "It starts with the add-on's colour");

        ItemStack glassOnly = fresh.copy();
        DeepNullInventory.writeAddOnStyle(glassOnly, ADD_ON_FRAME, 0x445566, NullTrimPattern.NONE, NullTrimPattern.DEFAULT_COLOR);
        var style = DeepNullInventory.readStyleRenderData(glassOnly);
        helper.assertTrue(style.hasColorOverrides() && style.glassColor() == 0x445566 && style.frameColor() == ADD_ON_FRAME, "Colouring the glass leaves the frame alone");
        helper.assertFalse(glassOnly.get(DataComponents.CUSTOM_DATA).copyTag().getCompound("DeepNull").contains("FrameColor"), "And isn't saved as a picked colour");

        ItemStack greyFrame = fresh.copy();
        DeepNullInventory.writeAddOnStyle(greyFrame, grey, 0x445566, NullTrimPattern.NONE, NullTrimPattern.DEFAULT_COLOR);
        helper.assertValueEqual(DeepNullInventory.readStyleRenderData(greyFrame).frameColor(), grey, "A DeepNull's grey can be picked too");
        DeepNullInventory.resetAddOnStyle(greyFrame);
        helper.assertTrue(ItemStack.matches(greyFrame, fresh), "Reset gives back the add-on's colour");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void workbench_takes_one_styleable_null_and_loses_nothing(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, pos);
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        var handler = workbench.getItemHandler();
        int slot = NullWorkbenchBlockEntity.NULL_SLOT;
        helper.assertFalse(handler.isItemValid(slot, addOn()), "An add-on item that doesn't opt in is refused");
        helper.assertTrue(DeepNullInventory.styleTier(addOn()) == null && DeepNullInventory.readStyleRenderData(addOn()) == null, "And has no style");

        NullWorkbenchMenu menu = new NullWorkbenchMenu(1, player.getInventory(), workbench.getBlockPos());
        int first = NullWorkbenchBlockEntity.SLOT_COUNT;
        Item item = BuiltInRegistries.ITEM.get(STYLEABLE);
        menu.getSlot(first).set(styleable(3));
        menu.setActiveTab(NullWorkbenchMenu.TAB_SYNC);
        menu.quickMoveStack(player, first);
        helper.assertTrue(handler.getStackInSlot(slot).isEmpty() && player.getInventory().countItem(item) == 3, "Shift-click on the Sync tab leaves it alone");
        menu.setActiveTab(NullWorkbenchMenu.TAB_STYLE);
        menu.quickMoveStack(player, first);
        helper.assertTrue(handler.getStackInSlot(slot).getCount() == 1 && player.getInventory().countItem(item) == 2, "The Style tab takes one of a stack");
        ItemStack left = handler.insertItem(slot, styleable(2), false);
        helper.assertTrue(left.getCount() == 2 && handler.getStackInSlot(slot).getCount() == 1, "And no more");

        handler.setStackInSlot(NullWorkbenchBlockEntity.STYLE_TEMPLATE_SLOT, new ItemStack(Items.EYE_ARMOR_TRIM_SMITHING_TEMPLATE));
        helper.assertTrue(workbench.applyStyleColors(0x112233, 0x445566, 0xCB2B18, player), "Apply");
        ItemStack styled = handler.getStackInSlot(slot).copy();
        menu.quickMoveStack(player, slot);
        helper.assertTrue(handler.getStackInSlot(slot).isEmpty() && player.getInventory().contains(styled) && player.getInventory().countItem(item) == 3, "It comes out with its style");

        handler.setStackInSlot(slot, styled.copy());
        helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
        long dropped = helper.getEntities(EntityType.ITEM, pos, 4.0D).stream().filter(entity -> ItemStack.matches(entity.getItem(), styled)).count();
        helper.assertValueEqual(dropped, 1L, "Breaking the Workbench drops it with its style");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void players_dock_open_and_take_back_an_add_on_null(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        BlockPos absolute = helper.absolutePos(pos);
        var dock = dock(helper, pos, ItemStack.EMPTY);
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, addOn());

        click(helper, player, pos, false);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "The add-on Null leaves the hand");
        helper.assertTrue(dock.hasDockedNull() && ItemStack.matches(dock.getStoredDeepNull(), addOn()), "The dock holds it with its data");
        helper.assertFalse(dock.hasStoredDeepNull(), "It is not treated as a DeepNull");

        click(helper, player, pos, false);
        helper.assertValueEqual(OPENED.get(absolute), absolute, "Clicking the dock opens the add-on's screen");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 2));
        click(helper, player, pos, true);
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "The add-on handles an item used on it");
        helper.assertTrue(dock.hasDockedNull(), "An item the add-on handled doesn't take the Null out");

        player.setItemInHand(InteractionHand.MAIN_HAND, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        click(helper, player, pos, false);
        helper.assertTrue(ItemStack.matches(dock.getStoredDeepNull(), addOn()), "A DeepNull can't replace it");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        click(helper, player, pos, true);
        helper.assertFalse(dock.hasDockedNull(), "Crouch right-click takes it out");
        helper.assertTrue(player.getInventory().contains(stack -> ItemStack.matches(stack, addOn())), "The player gets it back with its data");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void docking_one_of_a_stack_keeps_the_rest_in_hand(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        var dock = dock(helper, pos, ItemStack.EMPTY);
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, addOn().copyWithCount(3));
        click(helper, player, pos, false);
        helper.assertValueEqual(dock.getStoredDeepNull().getCount(), 1, "The dock takes one");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 2, "The other two stay in hand");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void automation_leaves_a_docked_add_on_null_alone(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        var dock = dock(helper, pos, addOn());
        dock.setAutoExportEnabled(true);
        for (ItemStack stack : List.of(new ItemStack(Items.COBBLESTONE), DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON), addOn())) {
            try (var tx = Transaction.openOuter()) {
                helper.assertValueEqual(dock.getTransferItemHandler(null).insert(ItemVariant.of(stack), 1, tx), 0L, "Nothing goes in");
            }
        }
        helper.assertTrue(dock.getTransferFluidHandler(null) == null && dock.getTransferEnergyHandler(null) == null, "No fluid or energy storage");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(TICKS.getOrDefault(helper.absolutePos(pos), 0) > 2, "The add-on Null ticks in the dock"))
                .thenExecute(() -> {
                    helper.assertTrue(ItemStack.matches(dock.getStoredDeepNull(), addOn()), "It is unchanged");
                    helper.getLevel().destroyBlock(helper.absolutePos(pos), false);
                    helper.assertItemEntityPresent(addOn().getItem(), pos, 2.0D);
                })
                .thenSucceed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void an_add_on_null_works_with_touching_and_linked_docks(GameTestHelper helper) {
        BlockPos controllerPos = new BlockPos(1, 1, 5);
        helper.setBlock(controllerPos, ModBlocks.NULL_CONTROLLER.get());
        var controller = (NullControllerBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(controllerPos));
        BlockPos pos = new BlockPos(1, 1, 1);
        BlockPos farPos = new BlockPos(5, 1, 5);
        var dock = dock(helper, pos, addOn());
        var touching = dock(helper, new BlockPos(2, 2, 2), DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        var far = dock(helper, farPos, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
        helper.assertTrue(dock.connectedDocks().equals(List.of(touching)), "Unlinked: only the touching dock");

        helper.assertValueEqual(controller.link(helper.absolutePos(pos)), LinkResult.LINKED, "The add-on's dock links");
        helper.assertValueEqual(controller.link(helper.absolutePos(farPos)), LinkResult.LINKED, "The far dock links");
        helper.assertValueEqual(controller.stateOf(controller.member(helper.absolutePos(pos)).orElseThrow()), MemberState.ACTIVE, "It counts as active");
        helper.assertTrue(dock.connectedDocks().equals(List.of(touching, far)), "Linked: the touching dock, then the far one");

        try (var tx = Transaction.openOuter()) {
            long inserted = controller.getItemHandler().insert(ItemVariant.of(Items.COBBLESTONE), 32, tx);
            helper.assertValueEqual(inserted, 32L, "The controller stores items past the add-on's dock");
            tx.commit();
        }
        helper.assertValueEqual(far.createInventory().getStackInSlot(0).getCount(), 32, "They go into the DeepNull");

        DeepNullMenuOpener.openDockViaController(DeepNullGameTestSupport.fakePlayer(helper), dock, controller.getBlockPos());
        helper.assertValueEqual(OPENED.get(dock.getBlockPos()), controller.getBlockPos(), "The controller opens the add-on's screen");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void a_docked_add_on_null_is_saved_with_the_dock(GameTestHelper helper) {
        var dock = dock(helper, new BlockPos(1, 1, 1), addOn());
        var registries = helper.getLevel().registryAccess();
        var saved = dock.saveWithoutMetadata(registries);
        dock.setStoredDeepNull(ItemStack.EMPTY);
        dock.loadWithComponents(saved, registries);
        helper.assertTrue(ItemStack.matches(dock.getStoredDeepNull(), addOn()), "It is still docked after a reload, with its data");
        helper.succeed();
    }
}
