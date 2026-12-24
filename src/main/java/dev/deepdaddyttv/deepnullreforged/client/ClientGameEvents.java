package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.controller.ControllerUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.item.TooltipWrap;
import net.minecraft.ChatFormatting;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import java.util.List;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import dev.deepdaddyttv.deepnullreforged.client.render.DeepNullHudState;
import dev.deepdaddyttv.deepnullreforged.inventory.StoneGeneratorVariant;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferDirectionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPickBlockApplyCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ClientGameEvents {
    private static boolean initialized;

    private ClientGameEvents() {
    }

    public static void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;

        ClientTickEvents.END_CLIENT_TICK.register(ClientGameEvents::onClientTick);
        HudRenderCallback.EVENT.register(DeepNullHudRenderer::render);
        ClientPickBlockApplyCallback.EVENT.register(ClientGameEvents::onPickBlockApply);
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) ->
                ScreenEvents.remove(screen).register(ClientGameEvents::onScreenClosing));
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> addDisabledLine(stack, lines));
    }

    private static void addDisabledLine(ItemStack stack, List<Component> lines) {
        if (!DisabledItems.isDisabled(stack)) {
            return;
        }
        boolean stopsWorking = stack.getItem() instanceof DeepNullUpgradeItem && !EnderUpgradeItem.isLinked(stack)
                || stack.getItem() instanceof ControllerUpgradeItem;
        String text = Component.translatable(stopsWorking ? "dn.item_disabled.upgrade.desc" : "dn.item_disabled.desc").getString();
        for (String line : TooltipWrap.wrapWords(text, TooltipWrap.WIDTH)) {
            lines.add(Component.literal(line).withStyle(ChatFormatting.RED));
        }
    }

    private static void onClientTick(Minecraft minecraft) {
        Player player = minecraft.player;
        if (player == null) {
            DeepNullHudState.clear();
            return;
        }

        DeepNullUpdateChecker.tick(minecraft);
        DeepNullHudState.tick(player);

        if (ClientModEvents.TOGGLE_HUD.consumeClick()) {
            player.displayClientMessage(hudMessage(DeepNullConfig.toggleHudEnabled()), true);
        }

        if (ClientModEvents.OPEN_DEEP_NULL.consumeClick()) {
            if (isDeepNullScreen(minecraft.screen)) {
                ((LocalPlayer) player).closeContainer();
            } else if (minecraft.screen == null) {
                int inventorySlot = ClientDeepNullAccess.findHotbarDeepNullSlot(player.getInventory());
                if (inventorySlot < 0) {
                    inventorySlot = dev.deepdaddyttv.deepnullreforged.inventory.CarriedDeepNulls.firstEquippedSlot(player);
                }
                if (inventorySlot >= 0) {
                    PacketDistributor.sendToServer(new DeepNullPayloads.OpenItemMenuPayload(inventorySlot));
                }
            }
        }

        if (ClientModEvents.TOGGLE_TRANSFER_LOCK.consumeClick()) {
            if (handleTransferLockHotkey(minecraft, player)) {
                return;
            }
        }

        if (ClientModEvents.TOGGLE_TRANSFER_DIRECTION.consumeClick()) {
            if (handleTransferDirectionHotkey(minecraft, player)) {
                return;
            }
        }

        if (ClientModEvents.TOGGLE_SPONGE.consumeClick()) {
            if (handleSpongeHotkey(minecraft, player)) {
                return;
            }
        }

        if (minecraft.screen instanceof AbstractContainerScreen<?> containerScreen) {
            ClientDeepNullJeiSession.captureCraftContents(containerScreen.getMenu());
        }

        if (minecraft.screen != null) {
            return;
        }

        if (ClientModEvents.TOGGLE_GLOBAL_AUTO_PICKUP.consumeClick()) {
            PacketDistributor.sendToServer(DeepNullPayloads.ToggleGlobalAutoPickupPayload.INSTANCE);
        }

        // consumeClick() resets each key's click counter, so poll every key every tick, but only
        // decode the held DeepNull once at least one hotkey actually fired.
        boolean autoPickupClicked = ClientModEvents.TOGGLE_AUTO_PICKUP.consumeClick();
        boolean autoFeedingClicked = ClientModEvents.TOGGLE_AUTO_FEEDING.consumeClick();
        boolean autoSmeltingClicked = ClientModEvents.TOGGLE_AUTO_SMELTING.consumeClick();
        boolean stoneGeneratorClicked = ClientModEvents.CYCLE_STONE_GENERATOR.consumeClick();
        boolean nextItemClicked = ClientModEvents.NEXT_ITEM.consumeClick();
        boolean previousItemClicked = ClientModEvents.PREVIOUS_ITEM.consumeClick();

        if (!autoPickupClicked && !autoFeedingClicked && !autoSmeltingClicked
                && !stoneGeneratorClicked && !nextItemClicked && !previousItemClicked) {
            return;
        }

        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldOrWornDeepNull(player);
        if (held == null) {
            return;
        }

        if (autoPickupClicked) {
            handleAutoPickupHotkey(player, held);
        }

        if (autoFeedingClicked) {
            handleAutoFeedingHotkey(player, held);
        }

        if (autoSmeltingClicked) {
            handleAutoSmeltingHotkey(player, held);
        }

        if (stoneGeneratorClicked) {
            handleStoneGeneratorHotkey(player, held);
        }

        if (nextItemClicked) {
            int selectedSlot = ClientInteractionLogic.cycleSelected(held.inventory(), true);
            PacketDistributor.sendToServer(new DeepNullPayloads.SetSelectedSlotPayload(held.inventorySlot(), selectedSlot));
        }

        if (previousItemClicked) {
            int selectedSlot = ClientInteractionLogic.cycleSelected(held.inventory(), false);
            PacketDistributor.sendToServer(new DeepNullPayloads.SetSelectedSlotPayload(held.inventorySlot(), selectedSlot));
        }
    }

    public static boolean handleShiftScrollSelection(Player player, double scrollDeltaY) {
        Minecraft minecraft = Minecraft.getInstance();
        if (player == null
                || minecraft.screen != null
                || !DeepNullConfig.isShiftScrollSelectionEnabled()
                || !player.isShiftKeyDown()
                || scrollDeltaY == 0.0D) {
            return false;
        }

        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldDeepNull(player);
        if (held == null) {
            return false;
        }

        int selectedSlot = ClientInteractionLogic.cycleSelected(held.inventory(), scrollDeltaY < 0.0D);
        PacketDistributor.sendToServer(new DeepNullPayloads.SetSelectedSlotPayload(held.inventorySlot(), selectedSlot));
        return true;
    }

    /**
     * Middle-click with a DampNull in hand: when the crosshair is on a fluid (closer than any block), select the tank
     * holding that fluid. Vanilla picks nothing from a fluid, so this takes no existing action away. Called from the
     * Minecraft pickBlock mixin; returns true when it handled the click.
     */
    public static boolean pickFluidForHeldDampNull(Minecraft minecraft) {
        Player player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return false;
        }
        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldDeepNull(player);
        if (held == null || !held.inventory().isFluidOnly()) {
            return false;
        }
        var hit = player.pick(player.blockInteractionRange(), 1.0F, true);
        if (!(hit instanceof net.minecraft.world.phys.BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        var fluidState = minecraft.level.getFluidState(blockHit.getBlockPos());
        if (fluidState.isEmpty()) {
            return false;
        }
        var fluid = fluidState.getType();
        if (fluid instanceof net.minecraft.world.level.material.FlowingFluid flowing) {
            fluid = flowing.getSource();
        }
        int slot = held.inventory().findMatchingFluidSlot(new net.neoforged.neoforge.fluids.FluidStack(fluid, 1));
        if (slot < 0) {
            return false;
        }
        held.inventory().setSelectedSlot(slot);
        PacketDistributor.sendToServer(new DeepNullPayloads.SetSelectedSlotPayload(held.inventorySlot(), slot));
        return true;
    }

    private static ItemStack onPickBlockApply(Player player, HitResult hitResult, ItemStack pickedStack) {
        Minecraft minecraft = Minecraft.getInstance();
        if (player == null || minecraft.level == null || hitResult == null || pickedStack.isEmpty()) {
            return pickedStack;
        }

        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldDeepNull(player);
        if (held == null || held.inventory().isFluidMode()) {
            return pickedStack;
        }

        int slot = ClientInteractionLogic.pickBlockSlot(held.inventory(), pickedStack);
        if (slot < 0) {
            return pickedStack;
        }

        held.inventory().setSelectedSlot(slot);
        PacketDistributor.sendToServer(new DeepNullPayloads.SetSelectedSlotPayload(held.inventorySlot(), slot));
        return ItemStack.EMPTY;
    }

    private static void onScreenClosing(net.minecraft.client.gui.screens.Screen screen) {
        if (!(screen instanceof AbstractContainerScreen<?> containerScreen)) {
            return;
        }

        if (!ClientDeepNullJeiSession.shouldReturn(containerScreen.getMenu())) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.containerMenu == containerScreen.getMenu()) {
            // The menu is still open, so this screen is only being swapped. Recipe viewers set the same screen again
            // right after a fill; returning the grid then would undo the fill. Decide once the swap has settled.
            minecraft.tell(() -> {
                if (minecraft.screen != containerScreen) {
                    sendCraftingReturn(containerScreen);
                }
            });
            return;
        }
        sendCraftingReturn(containerScreen);
    }

    private static void sendCraftingReturn(AbstractContainerScreen<?> containerScreen) {
        if (!ClientDeepNullJeiSession.shouldReturn(containerScreen.getMenu())) {
            return;
        }
        PacketDistributor.sendToServer(new DeepNullPayloads.CraftingReturnPayload(
                containerScreen.getMenu().containerId,
                ClientDeepNullJeiSession.craftingReturnContents(containerScreen.getMenu())
        ));
        ClientDeepNullJeiSession.clear();
    }

    // Inventory sorters can consume the raw press before screens see it, so capture it first.
    public static boolean handleStorageMouseButton(int button, int action) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getOverlay() != null || !(mc.screen instanceof DeepNullScreen screen)
                || !ClientModEvents.isTertiaryGuiButton(button)) return false;
        double x = scaledMouseX(mc);
        double y = scaledMouseY(mc);
        return action == org.lwjgl.glfw.GLFW.GLFW_PRESS
                ? screen.captureTertiaryClick(x, y) : screen.releaseTertiaryClick();
    }

    private static boolean handleTransferLockHotkey(Minecraft minecraft, Player player) {
        if (minecraft.screen instanceof DeepNullScreen screen) {
            TransferOutputMode next = screen.toggleTransferOutputMode();
            player.displayClientMessage(ClientUiText.transferOutputModeMessage(false, next), true);
            return true;
        }
        if (minecraft.screen instanceof DeepNullFluidScreen screen) {
            TransferOutputMode next = screen.toggleTransferOutputMode();
            player.displayClientMessage(ClientUiText.transferOutputModeMessage(true, next), true);
            return true;
        }
        if (minecraft.screen != null) {
            return false;
        }

        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldOrWornDeepNull(player);
        if (held == null) {
            return false;
        }

        TransferOutputMode next = held.inventory().cycleTransferOutputMode();
        PacketDistributor.sendToServer(new DeepNullPayloads.HeldTransferModePayload(held.inventorySlot(), next.ordinal()));
        player.displayClientMessage(ClientUiText.transferOutputModeMessage(held.inventory().isFluidOnly(), next), true);
        return true;
    }

    private static boolean handleTransferDirectionHotkey(Minecraft minecraft, Player player) {
        if (minecraft.screen instanceof DeepNullScreen screen) {
            TransferDirectionMode next = screen.toggleTransferDirectionMode();
            player.displayClientMessage(ClientUiText.transferDirectionModeMessage(false, next), true);
            return true;
        }
        if (minecraft.screen instanceof DeepNullFluidScreen screen) {
            TransferDirectionMode next = screen.toggleTransferDirectionMode();
            player.displayClientMessage(ClientUiText.transferDirectionModeMessage(true, next), true);
            return true;
        }
        if (minecraft.screen != null) {
            return false;
        }

        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldOrWornDeepNull(player);
        if (held == null) {
            return false;
        }

        TransferDirectionMode next = held.inventory().cycleTransferDirectionMode();
        PacketDistributor.sendToServer(new DeepNullPayloads.HeldTransferDirectionPayload(held.inventorySlot(), next.ordinal()));
        player.displayClientMessage(ClientUiText.transferDirectionModeMessage(held.inventory().isFluidOnly(), next), true);
        return true;
    }

    private static boolean handleSpongeHotkey(Minecraft minecraft, Player player) {
        if (minecraft.screen != null && !(minecraft.screen instanceof DeepNullFluidScreen)) {
            return false;
        }

        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldOrWornDeepNull(player);
        if (held == null || !held.inventory().isFluidOnly() || !held.inventory().hasSpongeUpgrade()) {
            return false;
        }

        boolean next = !held.inventory().isSpongeEnabled();
        held.inventory().setSpongeEnabled(next);
        PacketDistributor.sendToServer(new DeepNullPayloads.HeldSpongeTogglePayload(held.inventorySlot(), next));
        player.displayClientMessage(Component.translatable(next ? "dn.sponge_enabled.desc" : "dn.sponge_disabled.desc"), true);
        return true;
    }

    public static boolean handleInvertedDampNullUse() {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (!DeepNullConfig.isDampNullInteractionInverted() || player == null || minecraft.screen != null) {
            return false;
        }

        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldDeepNull(player);
        if (held == null || !held.inventory().isFluidOnly()) {
            return false;
        }

        boolean targetingBlock = minecraft.hitResult != null && minecraft.hitResult.getType() == HitResult.Type.BLOCK;
        if (targetingBlock && minecraft.level != null && minecraft.hitResult instanceof BlockHitResult blockHitResult
                && minecraft.level.getBlockState(blockHitResult.getBlockPos()).getBlock() instanceof DeepNullDockBlock) {
            return false;
        }
        if (!player.isShiftKeyDown()) {
            PacketDistributor.sendToServer(new DeepNullPayloads.OpenItemMenuPayload(held.inventorySlot()));
            return true;
        }

        return !targetingBlock;
    }

    private static void handleAutoPickupHotkey(Player player, ClientDeepNullAccess.HeldDeepNull held) {
        if (held.inventory().isFluidOnly()) {
            return;
        }
        boolean next = !held.inventory().isAutoPickupEnabled();
        held.inventory().setAutoPickupEnabled(next);
        PacketDistributor.sendToServer(new DeepNullPayloads.HeldAutoPickupPayload(held.inventorySlot(), next));
        player.displayClientMessage(Component.translatable(next ? "dn.auto_pickup_enabled.desc" : "dn.auto_pickup_disabled.desc"), true);
    }

    private static void handleAutoFeedingHotkey(Player player, ClientDeepNullAccess.HeldDeepNull held) {
        if (!held.inventory().hasAutoFeedingUpgrade()) {
            return;
        }
        boolean next = !held.inventory().isAutoFeedingEnabled();
        held.inventory().setAutoFeedingEnabled(next);
        PacketDistributor.sendToServer(new DeepNullPayloads.HeldAutoFeedingPayload(held.inventorySlot(), next));
        player.displayClientMessage(Component.translatable(next ? "dn.auto_feeding_enabled.desc" : "dn.auto_feeding_disabled.desc"), true);
    }

    private static void handleAutoSmeltingHotkey(Player player, ClientDeepNullAccess.HeldDeepNull held) {
        if (!held.inventory().hasAutoSmeltingUpgrade()) {
            return;
        }
        boolean next = !held.inventory().isAutoSmeltingEnabled();
        held.inventory().setAutoSmeltingEnabled(next);
        PacketDistributor.sendToServer(new DeepNullPayloads.HeldAutoSmeltingPayload(held.inventorySlot(), next));
        player.displayClientMessage(Component.translatable(next ? "dn.auto_smelting_enabled.desc" : "dn.auto_smelting_disabled.desc"), true);
    }

    private static void handleStoneGeneratorHotkey(Player player, ClientDeepNullAccess.HeldDeepNull held) {
        if (!held.inventory().isFluidOnly() || !held.inventory().hasStoneGeneratorUpgrade()) {
            return;
        }
        StoneGeneratorVariant next = held.inventory().getStoneGeneratorVariant().cycle(true);
        held.inventory().setStoneGeneratorVariant(next);
        PacketDistributor.sendToServer(new DeepNullPayloads.HeldStoneVariantPayload(held.inventorySlot(), next.ordinal()));
        player.displayClientMessage(Component.translatable("dn.stone_type.desc").append(": ").append(next.displayName()), true);
    }

    private static boolean isDeepNullScreen(net.minecraft.client.gui.screens.Screen screen) {
        return screen instanceof DeepNullScreen
                || screen instanceof DeepNullFluidScreen
                || screen instanceof DeepNullUpgradeScreen
                || screen instanceof DeepNullFilterScreen;
    }

    private static Component hudMessage(boolean enabled) {
        return Component.translatable(enabled ? "dn.hud_enabled.desc" : "dn.hud_disabled.desc");
    }

    public static double scaledMouseX(Minecraft mc) {
        return mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
    }

    public static double scaledMouseY(Minecraft mc) {
        return mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
    }
}
