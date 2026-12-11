package dev.deepdaddyttv.deepnullreforged.gametest;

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
public final class ThemeLayoutGameTests {
    private ThemeLayoutGameTests() {
    }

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
        var buf = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), helper.getLevel().registryAccess());
        try {
            buf.writeVarInt(DeepNullMenu.SourceType.ITEM.ordinal());
            buf.writeVarInt(DeepNullMenu.ViewMode.MAIN.ordinal());
            buf.writeVarInt(tier.ordinalId());
            buf.writeVarInt(0);
            buf.writeBlockPos(BlockPos.ZERO);
            buf.writeVarInt(0);
            buf.writeVarInt(0);
            buf.writeBoolean(false);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, player.getInventory().getItem(0));
            return new DeepNullMenu(2, player.getInventory(), buf);
        } finally {
            buf.release();
        }
    }
}
