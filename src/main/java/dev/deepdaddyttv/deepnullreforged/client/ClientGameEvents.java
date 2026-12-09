package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket;
import dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket.Action;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.network.chat.TranslatableComponent;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.client.player.ClientPickBlockApplyCallback;

/** Client hotkeys, Shift+scroll and pick-block selection, and the selection HUD. */
@Environment(EnvType.CLIENT)
public final class ClientGameEvents {
    private ClientGameEvents() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(ClientGameEvents::onClientTick);
        HudRenderCallback.EVENT.register((poseStack, partialTicks) -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null) return;
            DeepNullHud.render(poseStack, minecraft, ClientHeldNull.find(minecraft.player));
        });
        ClientPickBlockApplyCallback.EVENT.register((player, result, stack) ->
                onPickBlock(result) ? ItemStack.EMPTY : stack);
    }

    private static void onClientTick(Minecraft minecraft) {
        Player player = minecraft.player;
        if (player == null) {
            DeepNullHud.clear();
            return;
        }
        DeepNullHud.tick(ClientHeldNull.find(player));
        DeepNullUpdateChecker.tick(minecraft);

        if (ClientKeys.TOGGLE_HUD.consumeClick()) {
            boolean enabled = DeepNullConfig.toggleHudEnabled();
            player.displayClientMessage(new TranslatableComponent(enabled ? "dn.hud_enabled.desc" : "dn.hud_disabled.desc"), false);
        }

        if (ClientKeys.OPEN_DEEP_NULL.consumeClick()) {
            if (minecraft.screen instanceof DeepNullScreen || minecraft.screen instanceof DampNullScreen) {
                minecraft.player.closeContainer();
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

    /** Shift+scroll moves the held Null's selection. Returns true when vanilla scrolling must not run. */
    public static boolean onMouseScroll(double scrollDelta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null || !Screen.hasShiftDown()
                || !DeepNullConfig.isShiftScrollSelectionEnabled() || scrollDelta == 0.0D) return false;
        ClientHeldNull held = ClientHeldNull.find(minecraft.player);
        if (held == null) return false;
        select(held, held.handler.findNextOccupiedSlot(held.selectedSlot(), scrollDelta < 0.0D));
        return true;
    }

    /** Middle-click on a block selects the matching stored item. Returns true when vanilla pick must not run. */
    private static boolean onPickBlock(HitResult result) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || result == null
                || result.getType() != HitResult.Type.BLOCK) return false;
        ClientHeldNull held = ClientHeldNull.find(minecraft.player);
        if (held == null) return false;
        BlockHitResult hit = (BlockHitResult) result;
        BlockPos pos = hit.getBlockPos();
        BlockState state = minecraft.level.getBlockState(pos);
        ItemStack target = state.getBlock().getCloneItemStack(minecraft.level, pos, state);
        int slot = held.handler.findMatchingSlot(target);
        if (slot < 0) return false;
        select(held, slot);
        return true;
    }

    private static void select(ClientHeldNull held, int slot) {
        if (slot < 0) return;
        held.stack.getOrCreateTag().putInt(DeepNullItem.SELECTED_SLOT_TAG, slot);
        send(held.inventorySlot, Action.SELECT_SLOT, slot);
    }

    private static void toggle(Player player, ClientHeldNull held, Action action, String key, boolean enabled, String message) {
        DeepNullData.setFlag(held.stack, key, enabled);
        send(held.inventorySlot, action, enabled ? 1 : 0);
        player.displayClientMessage(new TranslatableComponent(message), false);
    }

    private static void send(int inventorySlot, Action action, int value) {
        DeepNullNetwork.CHANNEL.sendToServer(new HeldNullActionPacket(inventorySlot, action, value));
    }
}
