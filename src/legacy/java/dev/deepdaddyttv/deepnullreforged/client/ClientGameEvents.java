package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket;
import dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket.Action;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client hotkeys, Shift+scroll and pick-block selection, and the selection HUD. */
@Mod.EventBusSubscriber(modid = DeepNullReforged.MODID, value = Dist.CLIENT)
public final class ClientGameEvents {
    private ClientGameEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        PlayerEntity player = minecraft.player;
        if (player == null) {
            DeepNullHud.clear();
            return;
        }
        DeepNullHud.tick(ClientHeldNull.find(player));
        DeepNullUpdateChecker.tick(minecraft);

        if (ClientKeys.TOGGLE_HUD.consumeClick()) {
            boolean enabled = DeepNullConfig.toggleHudEnabled();
            player.displayClientMessage(new TranslationTextComponent(enabled ? "dn.hud_enabled.desc" : "dn.hud_disabled.desc"), false);
        }

        if (ClientKeys.OPEN_DEEP_NULL.consumeClick()) {
            if (minecraft.screen instanceof DeepNullScreen || minecraft.screen instanceof DampNullScreen) {
                player.closeContainer();
            } else if (minecraft.screen == null) {
                int slot = ClientHeldNull.findHotbarSlot(player.inventory);
                if (slot >= 0) send(slot, Action.OPEN, 0);
            }
        }

        if (minecraft.screen != null) return;

        if (ClientKeys.TOGGLE_GLOBAL_AUTO_PICKUP.consumeClick()) send(0, Action.GLOBAL_AUTO_PICKUP, 0);

        boolean transferLock = ClientKeys.TOGGLE_TRANSFER_LOCK.consumeClick();
        boolean transferDirection = ClientKeys.TOGGLE_TRANSFER_DIRECTION.consumeClick();
        int transferSlot = transferLock || transferDirection ? ClientTransferModes.heldSlot(player) : -1;
        if (transferSlot >= 0) {
            ItemStack transferNull = HeldNullActionPacket.stackAt(player.inventory, transferSlot);
            if (transferLock) player.displayClientMessage(ClientTransferModes.cycleOutput(transferNull, transferSlot), false);
            if (transferDirection) player.displayClientMessage(ClientTransferModes.cycleDirection(transferNull, transferSlot), false);
        }

        // consumeClick() resets each key's click count, so every binding is polled every tick.
        boolean autoPickup = ClientKeys.TOGGLE_AUTO_PICKUP.consumeClick();
        boolean autoFeeding = ClientKeys.TOGGLE_AUTO_FEEDING.consumeClick();
        boolean autoSmelting = ClientKeys.TOGGLE_AUTO_SMELTING.consumeClick();
        boolean next = ClientKeys.NEXT_ITEM.consumeClick();
        boolean previous = ClientKeys.PREVIOUS_ITEM.consumeClick();
        if (!autoPickup && !autoFeeding && !autoSmelting && !next && !previous) return;

        ClientHeldNull held = ClientHeldNull.find(player);
        if (held == null) return;
        if (autoPickup) {
            boolean enabled = !DeepNullData.isAutoPickupEnabled(held.stack);
            toggle(player, held, Action.AUTO_PICKUP, DeepNullData.AUTO_PICKUP, enabled,
                    enabled ? "dn.auto_pickup_enabled.desc" : "dn.auto_pickup_disabled.desc");
        }
        if (autoFeeding && DeepNullData.hasUpgrade(held.stack, "auto_feeding_upgrade")) {
            boolean enabled = !DeepNullData.isAutoFeedingEnabled(held.stack);
            toggle(player, held, Action.AUTO_FEEDING, DeepNullData.AUTO_FEEDING, enabled,
                    enabled ? "dn.auto_feeding_enabled.desc" : "dn.auto_feeding_disabled.desc");
        }
        if (autoSmelting && DeepNullData.hasUpgrade(held.stack, "auto_smelting_upgrade")) {
            boolean enabled = !DeepNullData.isAutoSmeltingEnabled(held.stack);
            toggle(player, held, Action.AUTO_SMELTING, DeepNullData.AUTO_SMELTING, enabled,
                    enabled ? "dn.auto_smelting_enabled.desc" : "dn.auto_smelting_disabled.desc");
        }
        if (next) select(held, held.handler.findNextOccupiedSlot(held.selectedSlot(), true));
        if (previous) select(held, held.handler.findNextOccupiedSlot(held.selectedSlot(), false));
    }

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null || !Screen.hasShiftDown()
                || !DeepNullConfig.isShiftScrollSelectionEnabled() || event.getScrollDelta() == 0.0D) return;
        ClientHeldNull held = ClientHeldNull.find(minecraft.player);
        if (held == null) return;
        select(held, held.handler.findNextOccupiedSlot(held.selectedSlot(), event.getScrollDelta() < 0.0D));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onClickInput(InputEvent.ClickInputEvent event) {
        if (!event.isPickBlock()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || minecraft.hitResult == null
                || minecraft.hitResult.getType() != RayTraceResult.Type.BLOCK) return;
        ClientHeldNull held = ClientHeldNull.find(minecraft.player);
        if (held == null) return;
        BlockRayTraceResult hit = (BlockRayTraceResult) minecraft.hitResult;
        BlockPos pos = hit.getBlockPos();
        BlockState state = minecraft.level.getBlockState(pos);
        ItemStack target = state.getPickBlock(hit, minecraft.level, pos, minecraft.player);
        int slot = held.handler.findMatchingSlot(target);
        if (slot < 0) return;
        select(held, slot);
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        DeepNullHud.render(event.getMatrixStack(), minecraft, ClientHeldNull.find(minecraft.player));
    }

    private static void select(ClientHeldNull held, int slot) {
        if (slot < 0) return;
        held.stack.getOrCreateTag().putInt(DeepNullItem.SELECTED_SLOT_TAG, slot);
        send(held.inventorySlot, Action.SELECT_SLOT, slot);
    }

    private static void toggle(PlayerEntity player, ClientHeldNull held, Action action, String key, boolean enabled, String message) {
        DeepNullData.setFlag(held.stack, key, enabled);
        send(held.inventorySlot, action, enabled ? 1 : 0);
        player.displayClientMessage(new TranslationTextComponent(message), false);
    }

    private static void send(int inventorySlot, Action action, int value) {
        DeepNullNetwork.CHANNEL.sendToServer(new HeldNullActionPacket(inventorySlot, action, value));
    }
}
