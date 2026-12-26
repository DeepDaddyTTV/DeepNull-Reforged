package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.block.DockSideMode;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.controller.ControllerCards;
import dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterEntry;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterList;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterPreset;
import dev.deepdaddyttv.deepnullreforged.inventory.NullFilter;
import dev.deepdaddyttv.deepnullreforged.inventory.StoredChemical;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.function.Consumer;

/** The Filter Upgrade's Allowed, Blocked and Discarded lists, and filters saved before 5.0.0. */
@PrefixGameTestTemplate(false)
public final class NullFilterGameTests {
    private static final DeepNullTier TIER = DeepNullTier.EMERALD;
    private static final BlockPos DOCK = new BlockPos(1, 1, 1);
    private static final int BUCKET = 1000;

    private NullFilterGameTests() {
    }

    // ---- helpers ----

    private static ItemStack filtered(GameTestHelper helper, boolean fluids, Consumer<DeepNullInventory> setup) {
        ItemStack stack = fluids ? DeepNullGameTestSupport.dampNullStack(TIER) : DeepNullGameTestSupport.deepNullStack(TIER);
        install(helper, stack, DeepNullUpgradeType.FILTER);
        setup.accept(open(helper, stack));
        return stack;
    }

    private static void install(GameTestHelper helper, ItemStack stack, DeepNullUpgradeType type) {
        helper.assertTrue(open(helper, stack).getUpgradeHandler().insertItem(type.slot(), DeepNullGameTestSupport.upgradeStack(type), false).isEmpty(),
                "The Null takes the " + type + " upgrade");
    }

    private static DeepNullInventory open(GameTestHelper helper, ItemStack stack) {
        return new DeepNullInventory(TIER, stack, helper.getLevel().registryAccess(), null);
    }

    private static void add(DeepNullInventory inventory, FilterList list, FilterEntry entry) {
        inventory.setFilterEntry(list, inventory.getFilter().spaceFor(list, entry), entry);
    }

    private static void add(DeepNullInventory inventory, FilterList list, Item item) {
        add(inventory, list, FilterEntry.of(new ItemStack(item)));
    }

    private static FilterEntry water() {
        return FilterEntry.of(new FluidStack(Fluids.WATER, 1));
    }

    private static StoredChemical chemical(String name, long amount) {
        return new StoredChemical("mekanism:" + name, amount, "", 0x88CCFF, "chemical.mekanism." + name, true);
    }

    private static boolean lets(DeepNullInventory inventory, Item item) {
        return inventory.isItemValid(0, new ItemStack(item));
    }

    private static ServerPlayer player(GameTestHelper helper, ItemStack... carried) {
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().clearContent();
        player.setGameMode(GameType.SURVIVAL);
        for (int slot = 0; slot < carried.length; slot++) {
            player.getInventory().setItem(slot, carried[slot]);
        }
        return player;
    }

    private static ItemEntity pickUp(GameTestHelper helper, ServerPlayer player, ItemStack stack) {
        Vec3 pos = helper.absoluteVec(new Vec3(1.5D, 1.5D, 1.5D));
        ItemEntity entity = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack);
        entity.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(entity);
        entity.playerTouch(player);
        return entity;
    }

    private static boolean gone(ItemEntity entity) {
        return entity.isRemoved() || entity.getItem().isEmpty();
    }

    private static int carried(ServerPlayer player, Item item) {
        int total = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            total += stack.is(item) ? stack.getCount() : 0;
        }
        return total;
    }

    private static int stored(GameTestHelper helper, ItemStack stack, Item item) {
        return DeepNullGameTestSupport.storedItemCount(open(helper, stack), item);
    }

    private static DeepNullDockBlockEntity dock(GameTestHelper helper, ItemStack stack) {
        helper.setBlock(DOCK, ModBlocks.DEEP_NULL_DOCK.get());
        var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK));
        dock.setStoredDeepNull(stack);
        return dock;
    }

    /** A filter as 4.3.x saved it: one item list and a mode number. */
    private static CompoundTag oldFilter(HolderLookup.Provider registries, int mode, Item... items) {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (int slot = 0; slot < items.length; slot++) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("Slot", slot);
            entry.put("Stack", new ItemStack(items[slot]).save(registries));
            list.add(entry);
        }
        tag.put("FilterItems", list);
        tag.putInt("FilterMode", mode);
        return tag;
    }

    private static DeepNullInventory withOldFilter(GameTestHelper helper, int mode, Item... items) {
        DeepNullInventory inventory = open(helper, filtered(helper, false, unused -> { }));
        CompoundTag configuration = inventory.exportConfiguration();
        configuration.remove("Filter");
        configuration.merge(oldFilter(helper.getLevel().registryAccess(), mode, items));
        helper.assertTrue(inventory.importConfiguration(configuration), "The old settings are read");
        return inventory;
    }

    // ---- lists ----

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void lists_and_others_decide_what_goes_in(GameTestHelper helper) {
        DeepNullInventory inventory = open(helper, filtered(helper, false, filter -> {
            add(filter, FilterList.ALLOWED, Items.DIRT);
            add(filter, FilterList.BLOCKED, Items.SAND);
            add(filter, FilterList.DISCARDED, Items.GRAVEL);
        }));
        helper.assertTrue(lets(inventory, Items.DIRT), "Allowed goes in");
        helper.assertFalse(lets(inventory, Items.SAND), "Blocked stays out");
        helper.assertFalse(lets(inventory, Items.GRAVEL), "Discarded is never stored");
        helper.assertTrue(lets(inventory, Items.STICK), "Others are allowed at first");
        inventory.setFilterOthersAllowed(false);
        helper.assertTrue(lets(inventory, Items.DIRT), "Allowed still goes in");
        helper.assertFalse(lets(inventory, Items.STICK), "Others are now blocked");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_named_item_beats_a_preset(GameTestHelper helper) {
        DeepNullInventory inventory = open(helper, filtered(helper, false, filter -> {
            add(filter, FilterList.DISCARDED, FilterEntry.of(FilterPreset.PLAIN_STONES));
            add(filter, FilterList.ALLOWED, Items.COBBLESTONE);
            add(filter, FilterList.ALLOWED, FilterEntry.of(FilterPreset.BUILDER));
        }));
        helper.assertTrue(lets(inventory, Items.COBBLESTONE), "Cobblestone is named in Allowed");
        helper.assertTrue(inventory.discardsItem(new ItemStack(Items.GRANITE)), "Builder lets granite in, and Plain Stones destroys it");
        helper.assertTrue(lets(inventory, Items.OAK_PLANKS), "Builder allows other blocks");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void an_entry_is_on_allowed_or_blocked_and_may_also_be_on_discarded(GameTestHelper helper) {
        DeepNullInventory inventory = open(helper, filtered(helper, false, filter -> {
            add(filter, FilterList.ALLOWED, Items.DIRT);
            add(filter, FilterList.ALLOWED, FilterEntry.of(FilterPreset.MINER));
            add(filter, FilterList.DISCARDED, Items.DIRT);
            filter.setFilterEntry(FilterList.DISCARDED, 9, FilterEntry.of(new ItemStack(Items.DIRT)));
            add(filter, FilterList.BLOCKED, FilterEntry.of(FilterPreset.MINER));
        }));
        helper.assertValueEqual(inventory.getFilter().count(FilterList.ALLOWED), 1, "The preset left Allowed, dirt stayed");
        helper.assertValueEqual(inventory.getFilter().count(FilterList.BLOCKED), 1, "The preset moved to Blocked");
        helper.assertValueEqual(inventory.getFilter().count(FilterList.DISCARDED), 1, "Dirt is on Discarded once");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void discarded_only_destroys_what_the_filter_lets_in(GameTestHelper helper) {
        DeepNullInventory inventory = open(helper, filtered(helper, false, filter -> {
            add(filter, FilterList.ALLOWED, Items.DIRT);
            add(filter, FilterList.ALLOWED, Items.COBBLESTONE);
            add(filter, FilterList.BLOCKED, Items.SAND);
            add(filter, FilterList.DISCARDED, Items.DIRT);
            add(filter, FilterList.DISCARDED, Items.SAND);
            add(filter, FilterList.DISCARDED, Items.GRAVEL);
            add(filter, FilterList.DISCARDED, FilterEntry.of(FilterPreset.PLAIN_STONES));
        }));
        helper.assertTrue(inventory.discardsItem(new ItemStack(Items.GRAVEL)), "Unlisted items go in, so gravel is destroyed");
        helper.assertFalse(inventory.discardsItem(new ItemStack(Items.SAND)), "Blocked sand is left alone");
        inventory.setFilterOthersAllowed(false);
        helper.assertTrue(inventory.discardsItem(new ItemStack(Items.DIRT)), "Dirt is allowed, then destroyed");
        helper.assertFalse(lets(inventory, Items.DIRT), "and never stored");
        helper.assertTrue(lets(inventory, Items.COBBLESTONE), "Cobblestone is allowed by name, which beats the discarded preset");
        helper.assertFalse(inventory.discardsItem(new ItemStack(Items.GRANITE)), "Granite no longer goes in, so it is left alone");
        helper.assertFalse(inventory.discardsItem(new ItemStack(Items.GRAVEL)), "and so is gravel");
        helper.assertFalse(lets(inventory, Items.GRAVEL), "which isn't stored either");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void an_entry_of_a_preset_that_no_longer_exists_is_dropped(GameTestHelper helper) {
        ItemStack stack = filtered(helper, false, filter -> {
            add(filter, FilterList.DISCARDED, FilterEntry.of(FilterPreset.PLAIN_STONES));
            add(filter, FilterList.DISCARDED, Items.GRAVEL);
        });
        CompoundTag data = stack.get(DataComponents.CUSTOM_DATA).copyTag();
        CompoundTag root = data.getCompound(data.getAllKeys().iterator().next());
        root.getCompound("Filter").getList("Discarded", Tag.TAG_COMPOUND).getCompound(0).putString("Preset", "worn_gear");
        stack.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(data));
        NullFilter filter = open(helper, stack).getFilter();
        helper.assertValueEqual(filter.count(FilterList.DISCARDED), 1, "Only the preset is gone");
        helper.assertTrue(filter.get(FilterList.DISCARDED, 1).item().is(Items.GRAVEL), "Gravel kept its space");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void lists_survive_saving_and_go_with_the_upgrade(GameTestHelper helper) {
        ItemStack stack = filtered(helper, false, filter -> {
            filter.setFilterEntry(FilterList.BLOCKED, 26, FilterEntry.of(new ItemStack(Items.SAND)));
            filter.setFilterEntry(FilterList.DISCARDED, 3, FilterEntry.of(FilterPreset.HUNTER));
            filter.setFilterOthersAllowed(false);
        });
        NullFilter filter = open(helper, stack).getFilter();
        helper.assertTrue(filter.get(FilterList.BLOCKED, 26).item().is(Items.SAND), "The item kept its space");
        helper.assertTrue(filter.get(FilterList.DISCARDED, 3).preset() == FilterPreset.HUNTER, "The preset kept its space");
        helper.assertFalse(filter.othersAllowed(), "Others stayed blocked");

        ItemStack damp = filtered(helper, true, tanks -> add(tanks, FilterList.BLOCKED, water()));
        helper.assertTrue(open(helper, damp).getFilter().get(FilterList.BLOCKED, 0).fluid().is(Fluids.WATER), "The fluid was saved");

        open(helper, stack).getUpgradeHandler().extractItem(DeepNullUpgradeType.FILTER.slot(), 1, false);
        helper.assertTrue(lets(open(helper, stack), Items.SAND), "Without the upgrade nothing is filtered");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void entries_survive_the_network(GameTestHelper helper) {
        for (FilterEntry entry : new FilterEntry[] {FilterEntry.EMPTY, FilterEntry.of(new ItemStack(Items.DIRT)), FilterEntry.of(FilterPreset.HUNTER), water(),
                FilterEntry.of(chemical("oxygen", 5L))}) {
            var buffer = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), helper.getLevel().registryAccess());
            try {
                FilterEntry.STREAM_CODEC.encode(buffer, entry);
                FilterEntry read = FilterEntry.STREAM_CODEC.decode(buffer);
                helper.assertTrue(entry.isEmpty() ? read.isEmpty() : read.sameTarget(entry), "Sent and read back: " + entry.displayName().getString());
                helper.assertFalse(buffer.isReadable(), "Nothing is left over");
            } finally {
                buffer.release();
            }
        }
        helper.succeed();
    }

    // ---- filters from before 5.0.0 ----

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void old_whitelists_blacklists_and_presets_keep_their_meaning(GameTestHelper helper) {
        DeepNullInventory whitelist = withOldFilter(helper, 0, Items.DIRT);
        helper.assertTrue(lets(whitelist, Items.DIRT), "Whitelisted goes in");
        helper.assertFalse(lets(whitelist, Items.SAND), "Everything else stays out");
        helper.assertFalse(lets(withOldFilter(helper, 0), Items.DIRT), "An empty whitelist still blocks everything");

        DeepNullInventory blacklist = withOldFilter(helper, 1, Items.DIRT);
        helper.assertFalse(lets(blacklist, Items.DIRT), "Blacklisted stays out");
        helper.assertFalse(blacklist.discardsItem(new ItemStack(Items.DIRT)), "Blacklisted is never destroyed");
        helper.assertTrue(lets(blacklist, Items.SAND), "Everything else goes in");
        helper.assertTrue(lets(withOldFilter(helper, 1), Items.DIRT), "An empty blacklist still allows everything");

        FilterPreset[] presets = {FilterPreset.MINER, FilterPreset.HERBALIST, FilterPreset.HUNTER, FilterPreset.NETWORK_ENGINEER, FilterPreset.CONNECTIONS, FilterPreset.BUILDER};
        for (int index = 0; index < presets.length; index++) {
            NullFilter filter = withOldFilter(helper, index + 2, Items.STICK).getFilter();
            helper.assertTrue(filter.get(FilterList.ALLOWED, 0).preset() == presets[index], "Mode " + (index + 2) + " is " + presets[index]);
            helper.assertValueEqual(filter.count(FilterList.ALLOWED), 1, "The unused item list isn't added");
            helper.assertFalse(filter.othersAllowed(), "A preset lets nothing else in");
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_null_saved_with_an_old_filter_loads_and_saves_in_the_new_form(GameTestHelper helper) {
        ItemStack stack = filtered(helper, false, filter -> filter.setStackInSlot(0, new ItemStack(Items.STICK, 7)));
        CompoundTag data = stack.get(DataComponents.CUSTOM_DATA).copyTag();
        String rootKey = data.getAllKeys().iterator().next();
        CompoundTag root = data.getCompound(rootKey);
        helper.assertTrue(root.contains("Filter"), "The new form is where this test expects it");
        root.remove("Filter");
        root.merge(oldFilter(helper.getLevel().registryAccess(), 1, Items.SAND));
        stack.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(data));

        DeepNullInventory loaded = open(helper, stack);
        helper.assertFalse(lets(loaded, Items.SAND), "The old blacklist still blocks sand");
        loaded.setFilterOthersAllowed(false);
        CompoundTag saved = stack.get(DataComponents.CUSTOM_DATA).copyTag().getCompound(rootKey);
        helper.assertFalse(saved.contains("FilterItems") || saved.contains("FilterMode"), "The old form is gone once saved");
        helper.assertTrue(open(helper, stack).getFilter().get(FilterList.BLOCKED, 0).item().is(Items.SAND), "Sand is on Blocked");
        helper.assertValueEqual(stored(helper, stack, Items.STICK), 7, "The Null's items are untouched");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void copied_settings_never_carry_an_item_filter_to_a_dampnull(GameTestHelper helper) {
        CompoundTag items = open(helper, filtered(helper, false, filter -> filter.setFilterOthersAllowed(false))).exportConfiguration();
        DeepNullInventory damp = open(helper, filtered(helper, true, filter -> add(filter, FilterList.BLOCKED, water())));
        damp.importConfiguration(items);
        helper.assertTrue(damp.getFilter().othersAllowed(), "The DampNull keeps its own Others setting");
        helper.assertValueEqual(damp.getFilter().count(FilterList.BLOCKED), 1, "and its own list");
        helper.assertValueEqual(damp.fillFluid(new FluidStack(Fluids.LAVA, BUCKET), false), BUCKET, "Lava still goes in");
        helper.succeed();
    }

    // ---- pickup ----

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void discarded_pickups_are_destroyed_and_blocked_ones_are_left_to_the_player(GameTestHelper helper) {
        ItemStack stack = filtered(helper, false, filter -> {
            add(filter, FilterList.DISCARDED, Items.GRAVEL);
            add(filter, FilterList.BLOCKED, Items.SAND);
        });
        ServerPlayer player = player(helper, stack);
        helper.assertTrue(gone(pickUp(helper, player, new ItemStack(Items.GRAVEL, 5))), "Gravel is picked up");
        helper.assertValueEqual(carried(player, Items.GRAVEL) + stored(helper, stack, Items.GRAVEL), 0, "and destroyed");
        pickUp(helper, player, new ItemStack(Items.SAND, 5));
        helper.assertValueEqual(carried(player, Items.SAND), 5, "Sand goes to the player's inventory");
        open(helper, stack).setFilterOthersAllowed(false);
        pickUp(helper, player, new ItemStack(Items.GRAVEL, 5));
        helper.assertValueEqual(carried(player, Items.GRAVEL), 5, "Gravel the filter doesn't let in goes to the player too");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void locked_and_paused_nulls_discard_nothing(GameTestHelper helper) {
        for (Consumer<DeepNullInventory> pause : java.util.List.<Consumer<DeepNullInventory>>of(
                inventory -> inventory.setTransferLocked(true), inventory -> inventory.setAutoPickupEnabled(false))) {
            ItemStack stack = filtered(helper, false, filter -> {
                add(filter, FilterList.DISCARDED, Items.GRAVEL);
                pause.accept(filter);
            });
            ServerPlayer player = player(helper, stack);
            pickUp(helper, player, new ItemStack(Items.GRAVEL, 5));
            helper.assertValueEqual(carried(player, Items.GRAVEL), 5, "The gravel survives");
        }
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_null_that_stores_an_item_goes_before_one_that_discards_it(GameTestHelper helper) {
        ItemStack discards = filtered(helper, false, filter -> add(filter, FilterList.DISCARDED, Items.GRAVEL));
        ItemStack stores = DeepNullGameTestSupport.deepNullStack(TIER);
        open(helper, stores).setStackInSlot(0, new ItemStack(Items.GRAVEL, 1));
        ServerPlayer player = player(helper, discards, stores);
        pickUp(helper, player, new ItemStack(Items.GRAVEL, 5));
        helper.assertValueEqual(stored(helper, stores, Items.GRAVEL), 6, "The other Null stores all of it");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_null_is_never_discarded(GameTestHelper helper) {
        ItemStack stack = filtered(helper, false, filter -> {
            add(filter, FilterList.DISCARDED, FilterEntry.of(new ItemStack(Items.DIRT)));
            helper.assertFalse(filter.setFilterEntry(FilterList.DISCARDED, 5, FilterEntry.of(DeepNullGameTestSupport.deepNullStack(TIER))), "A Null can't be on a list");
        });
        helper.assertFalse(open(helper, stack).discardsItem(DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON)), "Nulls are safe");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void blocked_items_are_not_voided_by_a_full_or_fuzzy_slot(GameTestHelper helper) {
        ItemStack stack = filtered(helper, false, filter -> {
            filter.setStackInSlot(0, new ItemStack(Items.SAND, filter.getSlotLimit(0)));
            add(filter, FilterList.BLOCKED, Items.SAND);
        });
        ServerPlayer player = player(helper, stack);
        boolean before = DeepNullConfig.voidFullItemsOnPickup();
        DeepNullConfig.setVoidFullItemsOnPickupForTests(true);
        try {
            pickUp(helper, player, new ItemStack(Items.SAND, 5));
        } finally {
            DeepNullConfig.setVoidFullItemsOnPickupForTests(before);
        }
        helper.assertValueEqual(carried(player, Items.SAND), 5, "Blocked sand goes to the player though its slot is full");
        helper.succeed();
    }

    // ---- automation ----

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void docked_deepnull_refuses_blocked_items_and_destroys_discarded_ones(GameTestHelper helper) {
        var dock = dock(helper, filtered(helper, false, filter -> {
            add(filter, FilterList.BLOCKED, Items.SAND);
            add(filter, FilterList.DISCARDED, Items.GRAVEL);
        }));
        IItemHandler items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(DOCK), null);
        helper.assertValueEqual(taken(items, Items.SAND), 0, "Blocked is refused");
        helper.assertTrue(items.insertItem(0, new ItemStack(Items.GRAVEL, 3), true).isEmpty(), "A simulated insert takes the discarded gravel");
        helper.assertValueEqual(taken(items, Items.GRAVEL), 3, "and so does a real one");
        helper.assertTrue(items.insertItem(0, new ItemStack(Items.GRAVEL, 3), false).isEmpty(), "also when aimed at a slot");
        helper.assertTrue(items.isItemValid(0, new ItemStack(Items.GRAVEL)), "Pipes are told it fits");
        helper.assertValueEqual(taken(items, Items.DIRT), 3, "Others go in");
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(dock.createInventory(), Items.DIRT), 3, "Dirt is stored");
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(dock.createInventory(), Items.GRAVEL), 0, "Gravel is gone");

        dock.createInventory().setFilterOthersAllowed(false);
        helper.assertValueEqual(taken(items, Items.GRAVEL), 0, "Gravel the filter doesn't let in is refused");
        dock.createInventory().setFilterOthersAllowed(true);
        dock.createInventory().setTransferLocked(true);
        helper.assertValueEqual(taken(items, Items.GRAVEL), 0, "A locked Null destroys nothing");
        helper.succeed();
    }

    /** How many of three items the handler takes. */
    private static int taken(IItemHandler items, Item item) {
        return 3 - ItemHandlerHelper.insertItem(items, new ItemStack(item, 3), false).getCount();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void a_hopper_feeds_a_docked_deepnull_its_discarded_items(GameTestHelper helper) {
        dock(helper, filtered(helper, false, filter -> {
            add(filter, FilterList.BLOCKED, Items.SAND);
            add(filter, FilterList.DISCARDED, Items.GRAVEL);
        }));
        helper.setBlock(DOCK.above(), Blocks.HOPPER);
        var hopper = (HopperBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK.above()));
        hopper.setItem(0, new ItemStack(Items.SAND, 2));
        hopper.setItem(1, new ItemStack(Items.GRAVEL, 2));
        helper.runAfterDelay(40, () -> {
            helper.assertValueEqual(hopper.getItem(0).getCount(), 2, "Blocked sand stays in the hopper");
            helper.assertTrue(hopper.getItem(1).isEmpty(), "Discarded gravel leaves it");
            helper.succeed();
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void recovering_an_ender_card_leaves_discarded_items_on_it(GameTestHelper helper) {
        helper.setBlock(DOCK.north(), ModBlocks.NULL_CONTROLLER.get());
        var controller = (NullControllerBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK.north()));
        var dock = dock(helper, filtered(helper, false, filter -> add(filter, FilterList.DISCARDED, Items.GRAVEL)));
        controller.link(dock.getBlockPos());
        var registries = helper.getLevel().registryAccess();
        var channel = EnderChannels.get().create(false, TIER, null, null);
        var stacks = NonNullList.withSize(TIER.slotCount(), ItemStack.EMPTY);
        stacks.set(0, new ItemStack(Items.GRAVEL, 5));
        stacks.set(1, new ItemStack(Items.DIRT, 5));
        DeepNullInventory.setChannelItems(registries, channel, stacks);
        ItemStack card = new ItemStack(ModItems.ENDER_UPGRADE.get());
        EnderUpgradeItem.setChannel(card, channel.id(), false, TIER, null);
        controller.getUpgrades().setStackInSlot(NullControllerBlockEntity.CARD_SLOT, card);

        int moved = ControllerCards.moveInto(controller, GlobalPos.of(helper.getLevel().dimension(), dock.getBlockPos()));
        var left = DeepNullInventory.channelItems(registries, channel);
        EnderChannels.get().remove(channel.id());
        helper.assertValueEqual(moved, 5, "Only the dirt moves");
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(dock.createInventory(), Items.DIRT), 5, "and is stored");
        helper.assertTrue(left.get(0).is(Items.GRAVEL) && left.get(0).getCount() == 5, "The gravel stays on the card");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void pull_sides_and_controllers_destroy_discarded_items(GameTestHelper helper) {
        helper.setBlock(DOCK.north(), ModBlocks.NULL_CONTROLLER.get());
        BlockPos controllerPos = helper.absolutePos(DOCK.north());
        var controller = (NullControllerBlockEntity) helper.getLevel().getBlockEntity(controllerPos);
        var dock = dock(helper, filtered(helper, false, filter -> add(filter, FilterList.DISCARDED, Items.GRAVEL)));
        controller.link(dock.getBlockPos());
        helper.setBlock(DOCK.west(), Blocks.CHEST);
        var chest = (ChestBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK.west()));
        chest.setItem(0, new ItemStack(Items.GRAVEL, 5));
        chest.setItem(1, new ItemStack(Items.DIRT, 5));
        chest.setItem(2, new ItemStack(Items.SAND, 5));
        dock.createInventory().setFilterEntry(FilterList.BLOCKED, 0, FilterEntry.of(new ItemStack(Items.SAND)));
        dock.setSideMode(Direction.WEST, DockSideMode.PULL);
        IItemHandler items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, controllerPos, null);
        helper.assertValueEqual(taken(items, Items.GRAVEL), 3, "The controller takes gravel");
        helper.assertTrue(items.insertItem(0, new ItemStack(Items.GRAVEL, 3), false).isEmpty(), "also when aimed at a slot");
        helper.assertTrue(items.isItemValid(0, new ItemStack(Items.GRAVEL)), "and says it fits");
        helper.assertValueEqual(taken(items, Items.SAND), 0, "It refuses blocked sand");
        helper.assertValueEqual(items.insertItem(0, new ItemStack(Items.SAND, 3), false).getCount(), 3, "also when aimed at a slot");
        helper.assertFalse(items.isItemValid(0, new ItemStack(Items.SAND)), "and says it doesn't fit");
        helper.runAfterDelay(DeepNullDockBlockEntity.ITEM_PUSH_INTERVAL * 3, () -> {
            helper.assertTrue(chest.getItem(0).isEmpty(), "The Pull face takes the gravel");
            helper.assertTrue(chest.getItem(1).isEmpty(), "and the dirt");
            helper.assertValueEqual(chest.getItem(2).getCount(), 5, "Blocked sand stays in the chest");
            DeepNullInventory inventory = dock.createInventory();
            helper.assertTrue(inventory.getStackInSlot(0).is(Items.DIRT) && inventory.getStackInSlot(0).getCount() == 5, "The dirt is stored");
            helper.assertTrue(inventory.getStackInSlot(1).isEmpty(), "The gravel is gone");
            helper.succeed();
        });
    }

    /** Chests that give less, more or something else than they promised, with one that takes nothing back. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_pull_from_a_chest_that_breaks_its_promise_loses_nothing(GameTestHelper helper) {
        var dock = dock(helper, filtered(helper, false, filter -> {
            add(filter, FilterList.DISCARDED, Items.GRAVEL);
            add(filter, FilterList.BLOCKED, Items.SAND);
        }));
        BlockPos at = dock.getBlockPos();
        dock.setSideMode(Direction.WEST, DockSideMode.PULL);

        var less = TestChest.promising(helper, DOCK.west(), new ItemStack(Items.DIRT, 10), new ItemStack(Items.DIRT, 4), true);
        dock.pullItems(helper.getLevel(), at);
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(dock.createInventory(), Items.DIRT), 4, "Only what came out is stored");

        var other = TestChest.promising(helper, DOCK.west(), new ItemStack(Items.GRAVEL, 10), new ItemStack(Items.DIRT, 10), true);
        dock.pullItems(helper.getLevel(), at);
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(dock.createInventory(), Items.DIRT), 14, "Dirt promised as gravel isn't destroyed");

        var blocked = TestChest.promising(helper, DOCK.west(), new ItemStack(Items.GRAVEL, 10), new ItemStack(Items.SAND, 10), true);
        dock.pullItems(helper.getLevel(), at);
        helper.assertValueEqual(blocked.getStackInSlot(0).getCount(), 10, "Blocked sand promised as gravel goes back");

        TestChest.promising(helper, DOCK.west(), new ItemStack(Items.GRAVEL, 10), new ItemStack(Items.SAND, 10), false);
        dock.pullItems(helper.getLevel(), at);
        helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(dock.createInventory(), Items.SAND), 10, "or stays in the Null when the chest won't have it");
        helper.assertTrue(less.getStackInSlot(0).isEmpty() && other.getStackInSlot(0).isEmpty(), "Both chests are empty");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void pull_sides_stop_at_a_void_limit_also_with_a_filter(GameTestHelper helper) {
        var dock = dock(helper, filtered(helper, false, filter -> add(filter, FilterList.DISCARDED, Items.GRAVEL)));
        DeepNullInventory inventory = dock.createInventory();
        inventory.insertItem(0, new ItemStack(Items.DIRT, 60), false);
        inventory.setVoidLimit(0, 64);
        helper.setBlock(DOCK.west(), Blocks.CHEST);
        var chest = (ChestBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK.west()));
        chest.setItem(0, new ItemStack(Items.DIRT, 20));
        chest.setItem(1, new ItemStack(Items.GRAVEL, 20));
        dock.setSideMode(Direction.WEST, DockSideMode.PULL);
        helper.runAfterDelay(DeepNullDockBlockEntity.ITEM_PUSH_INTERVAL * 5, () -> {
            helper.assertValueEqual(chest.getItem(0).getCount(), 16, "The dirt above the number stays in the chest");
            helper.assertTrue(chest.getItem(1).isEmpty(), "The gravel is destroyed");
            helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(dock.createInventory(), Items.DIRT), 64, "The slot holds its number");
            helper.succeed();
        });
    }

    /** A chest that says yes and then takes only part: the rest has to go back in, though it is now on Discarded. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_push_the_target_cuts_short_loses_nothing_that_is_now_discarded(GameTestHelper helper) {
        var dock = dock(helper, filtered(helper, false, unused -> { }));
        dock.createInventory().insertItem(0, new ItemStack(Items.GRAVEL, 40), false);
        dock.createInventory().setFilterEntry(FilterList.DISCARDED, 0, FilterEntry.of(new ItemStack(Items.GRAVEL)));
        var chest = TestChest.place(helper, DOCK.west(), 5);
        dock.setTransferLimit(16);
        dock.setSideMode(Direction.WEST, DockSideMode.PUSH);
        helper.runAfterDelay(DeepNullDockBlockEntity.ITEM_PUSH_INTERVAL * 3, () -> {
            helper.assertValueEqual(chest.getStackInSlot(0).getCount(), 5, "The chest took five");
            helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(dock.createInventory(), Items.GRAVEL), 35, "The Null keeps the rest");
            helper.succeed();
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void docked_dampnull_blocks_and_swallows_fluids(GameTestHelper helper) {
        var dock = dock(helper, filtered(helper, true, filter -> {
            add(filter, FilterList.BLOCKED, FilterEntry.of(new FluidStack(Fluids.LAVA, 1)));
            add(filter, FilterList.DISCARDED, water());
        }));
        IFluidHandler fluids = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(DOCK), null);
        helper.assertValueEqual(fluids.fill(new FluidStack(Fluids.LAVA, BUCKET), IFluidHandler.FluidAction.EXECUTE), 0, "Blocked lava is refused");
        helper.assertValueEqual(fluids.fill(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.EXECUTE), BUCKET, "Discarded water flows in");
        helper.assertTrue(fluids.isFluidValid(0, new FluidStack(Fluids.WATER, BUCKET)), "Pipes are told it takes water");
        helper.assertFalse(fluids.isFluidValid(0, new FluidStack(Fluids.LAVA, BUCKET)), "but not lava");
        helper.assertTrue(dock.createInventory().getFluidInSlot(0).isEmpty(), "and is gone");
        dock.createInventory().setFilterOthersAllowed(false);
        helper.assertValueEqual(fluids.fill(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.EXECUTE), 0, "Water the filter doesn't let in is refused");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void pull_sides_destroy_discarded_fluids(GameTestHelper helper) {
        var dock = dock(helper, filtered(helper, true, filter -> add(filter, FilterList.DISCARDED, water())));
        BlockPos cauldron = DOCK.west();
        BlockPos lavaCauldron = DOCK.east();
        helper.setBlock(cauldron, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        helper.setBlock(lavaCauldron, Blocks.LAVA_CAULDRON);
        dock.setSideMode(Direction.WEST, DockSideMode.PULL);
        dock.setSideMode(Direction.EAST, DockSideMode.PULL);
        var tank = TestTank.place(helper, DOCK.north(), Fluids.WATER, 5 * BUCKET);
        dock.setSideMode(Direction.NORTH, DockSideMode.PULL);
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(tank.getFluidAmount(), 0, "A tank of discarded water is emptied");
            helper.assertBlockPresent(Blocks.CAULDRON, cauldron);
            helper.assertBlockPresent(Blocks.CAULDRON, lavaCauldron);
            helper.assertValueEqual(dock.createInventory().getFluidInSlot(0).getAmount(), BUCKET, "The lava it does want is pulled in");
            helper.assertTrue(dock.createInventory().getFluidInSlot(0).is(Fluids.LAVA) && dock.createInventory().getFluidInSlot(1).isEmpty(), "and the water is gone");
            helper.succeed();
        });
    }

    /** Blocked fluid, and fluid the DampNull has no room for, stay in their tanks. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void pull_sides_leave_blocked_fluids_and_full_dampnulls_alone(GameTestHelper helper) {
        var dock = dock(helper, filtered(helper, true, filter -> {
            add(filter, FilterList.DISCARDED, water());
            add(filter, FilterList.BLOCKED, FilterEntry.of(new FluidStack(Fluids.LAVA, 1)));
        }));
        var lava = TestTank.place(helper, DOCK.west(), Fluids.LAVA, 5 * BUCKET);
        dock.setSideMode(Direction.WEST, DockSideMode.PULL);
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(lava.getFluidAmount(), 5 * BUCKET, "Blocked lava stays in its tank");
            DeepNullInventory inventory = dock.createInventory();
            inventory.setFilterEntry(FilterList.BLOCKED, 0, FilterEntry.EMPTY);
            for (int slot = 0; slot < inventory.getFluidSlotCount(); slot++) {
                inventory.fillFluid(slot, new FluidStack(Fluids.LAVA, inventory.getFluidCapacity()), false);
            }
            helper.runAfterDelay(20, () -> {
                helper.assertValueEqual(lava.getFluidAmount(), 5 * BUCKET, "A full DampNull drains nothing");
                helper.succeed();
            });
        });
    }

    /** Cauldrons change their block when drained. This is a block with a real tank behind it, as most mods have. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void docks_pull_from_a_tank_block(GameTestHelper helper) {
        var dock = dock(helper, DeepNullGameTestSupport.dampNullStack(TIER));
        var tank = TestTank.place(helper, DOCK.west(), Fluids.WATER, 5 * BUCKET);
        var neutral = TestTank.place(helper, DOCK.east(), Fluids.WATER, 5 * BUCKET);
        dock.setSideMode(Direction.WEST, DockSideMode.PULL);
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(tank.getFluidAmount(), 0, "The Pull face drains the tank");
            helper.assertValueEqual(neutral.getFluidAmount(), 5 * BUCKET, "A Neutral face leaves its tank alone");
            helper.assertValueEqual(dock.createInventory().getFluidInSlot(0).getAmount(), 5 * BUCKET, "The DampNull holds all of it");
            helper.succeed();
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_controller_gives_fluid_to_the_dampnull_that_stores_it(GameTestHelper helper) {
        helper.setBlock(DOCK.west(), ModBlocks.NULL_CONTROLLER.get());
        BlockPos controllerPos = helper.absolutePos(DOCK.west());
        var controller = (NullControllerBlockEntity) helper.getLevel().getBlockEntity(controllerPos);
        var discarding = dock(helper, filtered(helper, true, filter -> add(filter, FilterList.DISCARDED, water())));
        BlockPos storingPos = DOCK.south(2);
        helper.setBlock(storingPos, ModBlocks.DEEP_NULL_DOCK.get());
        var storing = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(storingPos));
        storing.setStoredDeepNull(DeepNullGameTestSupport.dampNullStack(TIER));
        controller.link(discarding.getBlockPos());
        controller.link(storing.getBlockPos());
        controller.setPriority(discarding.getBlockPos(), 5);

        IFluidHandler fluids = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, controllerPos, null);
        helper.assertValueEqual(fluids.fill(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.EXECUTE), BUCKET, "Water flows in");
        helper.assertValueEqual(storing.createInventory().getFluidInSlot(0).getAmount(), BUCKET, "The water is stored, not destroyed");
        controller.unlink(storing.getBlockPos());
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(fluids.isFluidValid(0, new FluidStack(Fluids.WATER, BUCKET)), "Pipes are told water fits");
            helper.assertValueEqual(fluids.fill(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.SIMULATE), BUCKET, "Nothing else stores water now, so a simulated fill takes it");
            helper.assertValueEqual(fluids.fill(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.EXECUTE), BUCKET, "and so does a real one");
            helper.assertTrue(discarding.createInventory().getFluidInSlot(0).isEmpty(), "and it is destroyed");
            helper.succeed();
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 200)
    public static void a_controller_destroys_an_item_only_when_no_null_stores_it(GameTestHelper helper) {
        helper.setBlock(DOCK.west(), ModBlocks.NULL_CONTROLLER.get());
        BlockPos controllerPos = helper.absolutePos(DOCK.west());
        var controller = (NullControllerBlockEntity) helper.getLevel().getBlockEntity(controllerPos);
        var discarding = dock(helper, filtered(helper, false, filter -> add(filter, FilterList.DISCARDED, Items.GRAVEL)));
        BlockPos storingPos = DOCK.south(2);
        helper.setBlock(storingPos, ModBlocks.DEEP_NULL_DOCK.get());
        var storing = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(storingPos));
        storing.setStoredDeepNull(filtered(helper, false, filter -> {
            add(filter, FilterList.ALLOWED, Items.GRAVEL);
            filter.setFilterOthersAllowed(false);
        }));
        controller.link(discarding.getBlockPos());
        controller.link(storing.getBlockPos());
        controller.setPriority(discarding.getBlockPos(), 5);
        helper.setBlock(DOCK.west().above(), Blocks.HOPPER);
        var hopper = (HopperBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(DOCK.west().above()));
        hopper.setItem(0, new ItemStack(Items.GRAVEL, 2));

        IItemHandler items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, controllerPos, null);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(hopper.isEmpty(), "The hopper is emptied");
            helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(storing.createInventory(), Items.GRAVEL), 2, "into the Null that stores gravel");
            int more = storing.createInventory().getSlotLimit(0) * storing.createInventory().getSlots();
            helper.assertTrue(items.insertItem(0, new ItemStack(Items.GRAVEL, more), true).isEmpty(), "Gravel it has no room for is taken too");
            helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(storing.createInventory(), Items.GRAVEL), 2, "A simulated insert changes nothing");
            controller.unlink(storing.getBlockPos());
            hopper.setItem(0, new ItemStack(Items.GRAVEL, 2));
        });
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(hopper.isEmpty(), "With only the discarding Null left, the hopper still empties");
            helper.assertTrue(discarding.createInventory().getStackInSlot(0).isEmpty(), "and the gravel is gone");
            helper.assertValueEqual(DeepNullGameTestSupport.storedItemCount(storing.createInventory(), Items.GRAVEL), 2, "The unlinked Null got nothing");
            helper.succeed();
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void a_simulated_controller_insert_answers_as_a_real_one_at_a_void_limit(GameTestHelper helper) {
        helper.setBlock(DOCK.north(), ModBlocks.NULL_CONTROLLER.get());
        BlockPos controllerPos = helper.absolutePos(DOCK.north());
        var controller = (NullControllerBlockEntity) helper.getLevel().getBlockEntity(controllerPos);
        var dock = dock(helper, DeepNullGameTestSupport.deepNullStack(TIER));
        DeepNullInventory inventory = dock.createInventory();
        inventory.insertItem(0, new ItemStack(Items.DIRT, 60), false);
        inventory.setVoidLimit(0, 64);
        controller.link(dock.getBlockPos());
        IItemHandler items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, controllerPos, null);
        helper.assertValueEqual(items.insertItem(0, new ItemStack(Items.DIRT, 20), true).getCount(), 16, "A simulated insert leaves what is above the number");
        helper.assertValueEqual(items.insertItem(0, new ItemStack(Items.DIRT, 20), false).getCount(), 16, "and so does a real one");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void held_dampnull_refuses_discarded_fluid(GameTestHelper helper) {
        ItemStack stack = filtered(helper, true, filter -> add(filter, FilterList.DISCARDED, water()));
        ServerPlayer player = player(helper, stack);
        var fluids = player.getInventory().getItem(0).getCapability(Capabilities.FluidHandler.ITEM);
        helper.assertTrue(fluids != null, "A held DampNull has a fluid handler");
        helper.assertValueEqual(fluids.fill(new FluidStack(Fluids.WATER, BUCKET), IFluidHandler.FluidAction.EXECUTE), 0, "A tank emptying into it keeps its water");
        helper.succeed();
    }

    /** Only the decision, which needs no Mekanism. Real tanks are in {@link ChemicalFilterGameTests}. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void chemicals_follow_the_lists(GameTestHelper helper) {
        NullFilter filter = open(helper, filtered(helper, true, tanks -> add(tanks, FilterList.BLOCKED, FilterEntry.of(chemical("oxygen", 5L))))).getFilter();
        helper.assertFalse(filter.letsIn(chemical("oxygen", 100L)), "Oxygen is blocked in any amount");
        helper.assertTrue(filter.stores(chemical("hydrogen", 100L)), "Hydrogen is on no list");
        helper.succeed();
    }

    // ---- picking fluids up ----

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void discarded_source_is_removed_and_blocked_source_is_left(GameTestHelper helper) {
        ItemStack stack = filtered(helper, true, filter -> {
            add(filter, FilterList.DISCARDED, water());
            add(filter, FilterList.BLOCKED, FilterEntry.of(new FluidStack(Fluids.LAVA, 1)));
        });
        ServerPlayer player = player(helper, stack);
        BlockPos waterAt = new BlockPos(1, 2, 1);
        BlockPos lavaAt = new BlockPos(3, 2, 3);
        for (BlockPos pos : new BlockPos[] {waterAt, lavaAt}) {
            for (BlockPos wall : new BlockPos[] {pos.below(), pos.north(), pos.south(), pos.east(), pos.west()}) {
                helper.setBlock(wall, Blocks.STONE);
            }
        }
        helper.setBlock(waterAt, Blocks.WATER);
        helper.setBlock(lavaAt, Blocks.LAVA);
        lookDownAt(helper, player, waterAt);
        player.gameMode.useItem(player, helper.getLevel(), stack, net.minecraft.world.InteractionHand.MAIN_HAND);
        helper.assertBlockPresent(Blocks.AIR, waterAt);
        lookDownAt(helper, player, lavaAt);
        player.gameMode.useItem(player, helper.getLevel(), stack, net.minecraft.world.InteractionHand.MAIN_HAND);
        helper.assertBlockPresent(Blocks.LAVA, lavaAt);
        helper.assertTrue(open(helper, stack).getFluidInSlot(0).isEmpty(), "Nothing was stored");
        helper.succeed();
    }

    private static void lookDownAt(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        BlockPos at = helper.absolutePos(pos);
        player.moveTo(at.getX() + 0.5D, at.getY() + 1.0D, at.getZ() + 0.5D, 0.0F, 90.0F);
    }

    // ---- screen ----

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void menu_turns_a_bucket_into_its_fluid_and_leaves_shift_clicks_to_the_screen(GameTestHelper helper) {
        ItemStack damp = filtered(helper, true, unused -> { });
        ServerPlayer player = player(helper, damp, new ItemStack(Items.WATER_BUCKET), new ItemStack(Items.DIRT, 9));
        DeepNullMenu menu = DeepNullMenu.forItem(1, player.getInventory(), 0, TIER);
        helper.assertTrue(menu.filterEntryFor(new ItemStack(Items.WATER_BUCKET)).fluid().is(Fluids.WATER), "A water bucket stands for water");
        helper.assertTrue(menu.filterEntryFor(new ItemStack(Items.DIRT)).isEmpty(), "Dirt means nothing to a DampNull");
        helper.assertTrue(menu.setFilterEntry(FilterList.BLOCKED, 0, water()), "Water can be listed");
        helper.assertFalse(menu.setFilterEntry(FilterList.BLOCKED, 1, FilterEntry.of(new ItemStack(Items.DIRT))), "An item can't");
        helper.assertFalse(menu.setFilterEntry(FilterList.BLOCKED, 27, water()), "Nor can a space outside the list");
        helper.assertValueEqual(open(helper, player.getInventory().getItem(0)).getFilter().count(FilterList.BLOCKED), 1, "The DampNull itself was changed");
        helper.succeed();
    }
}
