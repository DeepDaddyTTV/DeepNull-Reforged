package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.event.CommonEvents;
import dev.deepdaddyttv.deepnullreforged.inventory.CarriedDeepNulls;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenuOpener;
import dev.emi.trinkets.api.TrinketInventory;
import dev.emi.trinkets.api.TrinketsApi;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;

/**
 * Nulls worn in Trinkets slots. Runs only when Trinkets is loaded (-PincludeTrinketsRuntime=true); otherwise each
 * test passes without checking anything.
 */
public final class TrinketsRegressionGameTests implements ChunkLoadedGameTest {
    public TrinketsRegressionGameTests() {
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void worn_null_auto_picks_up_items(GameTestHelper helper) {
        if (!ModList.get().isLoaded("trinkets")) {
            helper.succeed();
            return;
        }
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack worn = DeepNullGameTestSupport.deepNullStack(DeepNullTier.REDSTONE);
        DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.REDSTONE, worn, helper.getLevel().registryAccess(), null);
        inventory.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 8));
        inventory.setAutoPickupEnabled(true);
        Slots.belt(player).setItem(0, worn);
        helper.assertTrue(player.getInventory().isEmpty(), "The Null is worn, not carried in the inventory");

        ItemEntity dropped = DeepNullGameTestSupport.itemInTestArea(helper, 1.5D, 1.5D, 1.5D, new ItemStack(Items.COBBLESTONE, 4));
        helper.getLevel().addFreshEntity(dropped);
        CommonEvents.handleItemPickup(player, dropped);

        DeepNullInventory reread = new DeepNullInventory(DeepNullTier.REDSTONE, Slots.belt(player).getItem(0), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(reread.getStackInSlot(0).getCount(), 12, "A worn Null absorbs matching pickups");
        helper.assertTrue(dropped.isRemoved() || dropped.getItem().isEmpty(), "The picked-up stack is used up");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void worn_null_opens_from_its_virtual_slot(GameTestHelper helper) {
        if (!ModList.get().isLoaded("trinkets")) {
            helper.succeed();
            return;
        }
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack worn = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
        Slots.back(player).setItem(0, worn);

        int slot = CarriedDeepNulls.firstEquippedSlot(player);
        helper.assertValueEqual(slot, CarriedDeepNulls.EQUIPPED_SLOT_BASE, "The worn Null gets the first virtual slot");
        helper.assertTrue(CarriedDeepNulls.stackAt(player, slot) == worn, "The virtual slot points at the worn stack");
        helper.assertTrue(CarriedDeepNulls.stackAt(player, slot + 1).isEmpty(), "Past the worn Nulls there is nothing");

        DeepNullMenuOpener.openHeldItem(player, player.getInventory(), slot);
        helper.assertTrue(player.containerMenu instanceof DeepNullMenu, "The hotkey path opens the worn Null");
        DeepNullMenu menu = (DeepNullMenu) player.containerMenu;
        helper.assertTrue(menu.stillValid(player), "The menu stays open while the Null is worn");
        menu.getDankInventory().setStackInSlot(0, new ItemStack(Items.DIRT, 3));
        DeepNullInventory reread = new DeepNullInventory(DeepNullTier.IRON, Slots.back(player).getItem(0), helper.getLevel().registryAccess(), null);
        helper.assertValueEqual(reread.getStackInSlot(0).getCount(), 3, "Changes made in the menu land in the worn Null");

        Slots.back(player).setItem(0, ItemStack.EMPTY);
        helper.assertFalse(menu.stillValid(player), "Taking the Null off closes the menu");
        player.closeContainer();
        helper.succeed();
    }

    /** Kept apart so Trinkets classes load only when Trinkets is installed. */
    private static final class Slots {
        private static TrinketInventory belt(ServerPlayer player) {
            return TrinketsApi.getTrinketComponent(player).orElseThrow().getInventory().get("legs").get("belt");
        }

        private static TrinketInventory back(ServerPlayer player) {
            return TrinketsApi.getTrinketComponent(player).orElseThrow().getInventory().get("chest").get("back");
        }
    }
}
