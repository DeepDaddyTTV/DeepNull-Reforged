package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.gametest.framework.GameTest;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import dev.deepdaddyttv.deepnullreforged.UiTheme;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.menu.NullLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** UI themes move slots on the client only; the server's menus keep the legacy positions. */
@GameTestHolder(DeepNullReforged.MODID)
@PrefixGameTestTemplate(false)
public final class ThemeLayoutGameTests {
    private ThemeLayoutGameTests() {
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void server_menus_keep_legacy_slot_positions_whatever_the_client_theme(GameTestHelper helper) {
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().setItem(0, DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD));
        NullLayout.setClientThemeSource(() -> UiTheme.VANILLA);
        try {
            DeepNullMenu server = DeepNullMenu.forItem(1, player.getInventory(), 0, DeepNullTier.GOLD);
            helper.assertTrue(server.getLayout() == NullLayout.LEGACY, "Server menu uses the legacy layout");
            assertGrid(helper, server, NullLayout.LEGACY, DeepNullTier.GOLD.rows());

            DeepNullMenu client = decode(helper, player, DeepNullTier.GOLD);
            helper.assertTrue(client.getLayout() == NullLayout.VANILLA, "Menu built from the network uses the client's theme");
            assertGrid(helper, client, NullLayout.VANILLA, DeepNullTier.GOLD.rows());
            helper.assertValueEqual(client.slots.size(), server.slots.size(), "Same slots, so slot ids match the server");
            for (int index = 0; index < server.slots.size(); index++) {
                helper.assertValueEqual(client.slots.get(index).getContainerSlot(), server.slots.get(index).getContainerSlot(),
                        "Slot " + index + " points at the same container slot");
            }
        } finally {
            NullLayout.setClientThemeSource(() -> UiTheme.LEGACY);
        }
        helper.succeed();
    }

    /** Modern and Legacy Reimagined tint their accents with the Null's glass colour, sent when the menu opens. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void menu_open_carries_the_null_glass_colour_for_theme_accents(GameTestHelper helper) {
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        ItemStack styled = DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD);
        var inventory = new dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory(DeepNullTier.GOLD, styled,
                helper.getLevel().registryAccess(), null);
        inventory.setStyleColors(inventory.getFrameColor(), 0x3FD46A);
        helper.assertValueEqual(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory.getGlassOverride(styled), 0x3FD46A,
                "Styled glass is read back");
        helper.assertValueEqual(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory.getGlassOverride(
                DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD)), -1, "Default glass reads as -1");

        // The client's copy of the held Null may still be unstyled when the menu opens; the open data wins.
        player.getInventory().setItem(0, DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD));
        helper.assertValueEqual(decode(helper, player, DeepNullTier.GOLD, 0x3FD46A + 1).getGlassOverride(), 0x3FD46A,
                "Glass colour from the open data");
        helper.assertValueEqual(decode(helper, player, DeepNullTier.GOLD, 0).getGlassOverride(), -1, "Default glass from the open data");
        helper.assertValueEqual(decode(helper, player, DeepNullTier.GOLD, -1).getGlassOverride(), -1, "Older open data falls back to the stack");
        helper.succeed();
    }

    /** A held Null is sent the player's position in the dock slot; it must not show the dock-only tabs. */
    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = 400)
    public static void held_null_menu_has_no_dock(GameTestHelper helper) {
        var player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().setItem(0, DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD));
        DeepNullMenu client = decode(helper, player, DeepNullTier.GOLD);
        helper.assertTrue(client.getDockPos() == null, "Held Null menu reports no dock");
        helper.assertTrue(client.getDock(player) == null, "Held Null menu finds no dock");
        DeepNullMenu server = DeepNullMenu.forItem(1, player.getInventory(), 0, DeepNullTier.GOLD);
        helper.assertTrue(server.getDockPos() == null, "Server held Null menu reports no dock");
        helper.succeed();
    }

    private static void assertGrid(GameTestHelper helper, DeepNullMenu menu, NullLayout layout, int rows) {
        Slot first = menu.slots.get(0);
        Slot ninth = menu.slots.get(9);
        helper.assertValueEqual(first.x, layout.storageX(false), "First storage slot x");
        helper.assertValueEqual(first.y, layout.storageY(), "First storage slot y");
        helper.assertValueEqual(ninth.y - first.y, layout.pitch(), "Row pitch");
        Slot inventory = menu.slots.get(menu.getPlayerInventorySlotStartIndex());
        helper.assertValueEqual(inventory.y, layout.inventoryY(rows), "Player inventory y");
        Slot hotbar = menu.slots.get(menu.getPlayerInventorySlotStartIndex() + 27);
        helper.assertValueEqual(hotbar.y, layout.hotbarY(rows), "Hotbar y");
    }

    private static DeepNullMenu decode(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player, DeepNullTier tier) {
        return decode(helper, player, tier, -1);
    }

    /** {@code glassPlusOne < 0} leaves the trailing controller and glass data out, as older open data did. */
    private static DeepNullMenu decode(GameTestHelper helper, net.minecraft.server.level.ServerPlayer player, DeepNullTier tier,
            int glassPlusOne) {
        var buf = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), helper.getLevel().registryAccess());
        try {
            buf.writeVarInt(DeepNullMenu.SourceType.ITEM.ordinal());
            buf.writeVarInt(DeepNullMenu.ViewMode.MAIN.ordinal());
            buf.writeVarInt(tier.ordinalId());
            buf.writeVarInt(0);
            buf.writeBlockPos(player.blockPosition());
            buf.writeVarInt(0);
            buf.writeVarInt(0);
            buf.writeBoolean(false);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, player.getInventory().getItem(0));
            if (glassPlusOne >= 0) {
                buf.writeBoolean(false);
                buf.writeVarInt(glassPlusOne);
            }
            return new DeepNullMenu(2, player.getInventory(), buf);
        } finally {
            buf.release();
        }
    }
}
