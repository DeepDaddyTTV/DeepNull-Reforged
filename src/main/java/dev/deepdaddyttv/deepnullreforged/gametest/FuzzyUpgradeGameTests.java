package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.gametest.framework.GameTest;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The Fuzzy upgrade: per-slot "ignore components" and "match a tag", which void what they claim. */
@GameTestHolder(DeepNullReforged.MODID)
@PrefixGameTestTemplate(false)
public final class FuzzyUpgradeGameTests {
    private static final String STONE_TOOLS = "minecraft:stone_tool_materials";

    private FuzzyUpgradeGameTests() {
    }

    private static DeepNullInventory inventory(GameTestHelper helper, ItemStack nullStack, boolean fuzzy) {
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.GOLD, nullStack, helper.getLevel().registryAccess(), null);
        if (fuzzy) {
            inventory.getUpgradeHandler().setStackInSlot(DeepNullUpgradeType.FUZZY.slot(), DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.FUZZY));
        }
        return inventory;
    }

    private static int count(DeepNullInventory inventory, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (inventory.getStackInSlot(slot).is(item)) {
                total += inventory.getStackInSlot(slot).getCount();
            }
        }
        return total;
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void ignoring_components_voids_worn_copies_of_the_slot_item(GameTestHelper helper) {
        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD);
        DeepNullInventory inventory = inventory(helper, nullStack, true);
        inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.IRON_AXE), false);
        ItemStack worn = new ItemStack(Items.IRON_AXE);
        worn.set(DataComponents.DAMAGE, 40);
        ItemStack named = new ItemStack(Items.IRON_AXE);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Bob"));

        inventory.insertIntoFirstAvailableSlot(worn.copy(), false);
        helper.assertTrue(inventory.getStackInSlot(1).is(Items.IRON_AXE), "Without Fuzzy settings a worn axe gets its own slot");
        inventory.setStackInSlot(1, ItemStack.EMPTY);

        inventory.setFuzzySettings(0, true, "");
        helper.assertTrue(inventory.insertIntoFirstAvailableSlot(worn.copy(), false).isEmpty(), "A worn axe is taken");
        helper.assertTrue(inventory.insertPickedUpIntoMatchingSlots(named.copy(), false).isEmpty(), "A renamed axe is picked up too");
        helper.assertValueEqual(count(inventory, Items.IRON_AXE), 1, "Both were voided, not stored as new axes");
        helper.assertTrue(inventory.getStackInSlot(1).isEmpty(), "No second slot was used");
        helper.assertTrue(inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.GOLDEN_AXE), false).isEmpty()
                && inventory.getStackInSlot(1).is(Items.GOLDEN_AXE), "Another item still gets its own slot");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void a_tag_voids_other_items_but_items_with_their_own_slot_still_store(GameTestHelper helper) {
        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD);
        DeepNullInventory inventory = inventory(helper, nullStack, true);
        inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.COBBLESTONE, 10), false);
        inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.BLACKSTONE, 5), false);
        helper.assertTrue(inventory.fuzzyTagChoices(0).contains(STONE_TOOLS), "Cobblestone offers its stone tool tag");
        inventory.setFuzzySettings(0, false, STONE_TOOLS);

        helper.assertTrue(inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.COBBLED_DEEPSLATE, 32), false).isEmpty(),
                "Cobbled Deepslate is in the tag, so the Cobblestone slot takes it");
        helper.assertValueEqual(count(inventory, Items.COBBLED_DEEPSLATE), 0, "and voids it");
        helper.assertValueEqual(count(inventory, Items.COBBLESTONE), 10, "Cobblestone isn't created from it");
        inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.BLACKSTONE, 3), false);
        helper.assertValueEqual(count(inventory, Items.BLACKSTONE), 8, "Blackstone has its own slot, so it is stored");
        inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.COBBLESTONE, 2), false);
        helper.assertValueEqual(count(inventory, Items.COBBLESTONE), 12, "Cobblestone itself is still stored");
        inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.DIRT), false);
        helper.assertValueEqual(count(inventory, Items.DIRT), 1, "Dirt gets a slot");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void fuzzy_settings_need_the_upgrade_and_are_saved_with_the_slot(GameTestHelper helper) {
        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD);
        DeepNullInventory inventory = inventory(helper, nullStack, false);
        inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.COBBLESTONE, 10), false);
        inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.DIRT, 10), false);
        inventory.setFuzzySettings(0, true, STONE_TOOLS);
        inventory.insertIntoFirstAvailableSlot(new ItemStack(Items.COBBLED_DEEPSLATE, 4), false);
        helper.assertValueEqual(count(inventory, Items.COBBLED_DEEPSLATE), 4, "Cobbled Deepslate was stored");
        inventory.setStackInSlot(2, ItemStack.EMPTY);

        inventory.moveSlot(0, 1);
        DeepNullInventory reopened = inventory(helper, nullStack, false);
        helper.assertTrue(reopened.isFuzzyIgnoringComponents(1), "Settings follow a moved slot and are saved");
        helper.assertValueEqual(reopened.getFuzzyTag(1), STONE_TOOLS, "The tag is saved");
        helper.assertFalse(reopened.isFuzzyIgnoringComponents(0), "The other slot has none");
        reopened.setFuzzySettings(1, false, "not a valid tag!");
        helper.assertValueEqual(reopened.getFuzzyTag(1), "", "A bad tag is dropped");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void the_upgrade_screen_wraps_to_a_second_row(GameTestHelper helper) {
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
        player.getInventory().setItem(0, nullStack);
        DeepNullMenu menu = DeepNullMenu.forItem(5, player.getInventory(), 0, DeepNullTier.EMERALD, DeepNullMenu.ViewMode.UPGRADES);
        helper.assertValueEqual(menu.getUpgradeSlotCount(), 10, "An Emerald DeepNull shows ten upgrade slots");
        helper.assertValueEqual(menu.getUpgradeRows(), 2, "They take two rows");
        var first = menu.slots.get(menu.getUpgradeSlotStartIndex());
        var tenth = menu.slots.get(menu.getUpgradeSlotStartIndex() + 9);
        helper.assertValueEqual(tenth.x, first.x, "The tenth starts the second row");
        helper.assertValueEqual(tenth.y, first.y + menu.getLayout().pitch(), "one row down");
        helper.assertTrue(menu.slots.get(menu.getUpgradeSlotStartIndex() + 10).y > tenth.y, "The player inventory sits below both rows");
        helper.succeed();
    }
}
