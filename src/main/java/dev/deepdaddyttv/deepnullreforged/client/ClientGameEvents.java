package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import dev.deepdaddyttv.deepnullreforged.client.render.DeepNullHudState;
import dev.deepdaddyttv.deepnullreforged.inventory.StoneGeneratorVariant;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferDirectionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = DeepNullReforged.MODID, value = Dist.CLIENT)
public final class ClientGameEvents {
    private ClientGameEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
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
                player.closeContainer();
            } else if (minecraft.screen == null) {
                int inventorySlot = ClientDeepNullAccess.findHotbarDeepNullSlot(player.getInventory());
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

        // consumeClick() has a side effect (it resets the key's click counter), so every one of
        // these must be polled every tick regardless of outcome. But building `held` is a full
        // DeepNullInventory decode, so defer it until we know at least one hotkey actually fired.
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

        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldDeepNull(player);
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
            held.inventory().cycleSelected(true);
            PacketDistributor.sendToServer(new DeepNullPayloads.SetSelectedSlotPayload(held.inventorySlot(), held.inventory().getSelectedSlot()));
        }

        if (previousItemClicked) {
            held.inventory().cycleSelected(false);
            PacketDistributor.sendToServer(new DeepNullPayloads.SetSelectedSlotPayload(held.inventorySlot(), held.inventory().getSelectedSlot()));
        }
    }

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null
                || minecraft.screen != null
                || !DeepNullConfig.isShiftScrollSelectionEnabled()
                || !player.isShiftKeyDown()
                || event.getScrollDeltaY() == 0.0D) {
            return;
        }

        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldDeepNull(player);
        if (held == null) {
            return;
        }

        int selectedSlot = ClientInteractionLogic.cycleSelected(held.inventory(), event.getScrollDeltaY() < 0.0D);
        PacketDistributor.sendToServer(new DeepNullPayloads.SetSelectedSlotPayload(held.inventorySlot(), selectedSlot));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (event.isUseItem() && handleInvertedDampNullUse(event, minecraft, player)) {
            return;
        }

        if (!event.isPickBlock()) {
            return;
        }

        if (player == null || minecraft.level == null) {
            return;
        }
        if (pickFluidForHeldDampNull(event, minecraft, player)) {
            return;
        }
        if (minecraft.hitResult == null || minecraft.hitResult.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
            return;
        }

        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldDeepNull(player);
        if (held == null) {
            return;
        }

        if (held.inventory().isFluidMode()) {
            return;
        }

        net.minecraft.world.phys.BlockHitResult hitResult = (net.minecraft.world.phys.BlockHitResult) minecraft.hitResult;
        net.minecraft.core.BlockPos pos = hitResult.getBlockPos();
        net.minecraft.world.level.block.state.BlockState state = minecraft.level.getBlockState(pos);
        ItemStack targetStack = state.getCloneItemStack(minecraft.hitResult, minecraft.level, pos, player);
        int slot = ClientInteractionLogic.pickBlockSlot(held.inventory(), targetStack);
        if (slot >= 0) {
            held.inventory().setSelectedSlot(slot);
            PacketDistributor.sendToServer(new DeepNullPayloads.SetSelectedSlotPayload(held.inventorySlot(), slot));
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    /**
     * Middle-click with a DampNull in hand: when the crosshair is on a fluid (closer than any block), select the tank
     * holding that fluid. Vanilla picks nothing from a fluid, so this takes no existing action away.
     */
    private static boolean pickFluidForHeldDampNull(InputEvent.InteractionKeyMappingTriggered event, Minecraft minecraft, Player player) {
        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldDeepNull(player);
        if (held == null || !held.inventory().isFluidOnly()) {
            return false;
        }
        var hit = player.pick(player.blockInteractionRange(), 1.0F, true);
        if (!(hit instanceof net.minecraft.world.phys.BlockHitResult blockHit) || hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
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
        event.setSwingHand(false);
        event.setCanceled(true);
        return true;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        DeepNullHudRenderer.render(event.getGuiGraphics(), event.getPartialTick());
    }

    /**
     * Shift+scroll over a Null in any inventory or crafting grid cycles its selected slot or tank, the same as
     * Shift+scroll with it in hand. The Null's own screens are left alone, since they use the scroll wheel themselves.
     */
    @SubscribeEvent
    public static void onScreenScroll(ScreenEvent.MouseScrolled.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)
                || screen.getMenu() instanceof dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu
                || !DeepNullConfig.isShiftScrollSelectionEnabled()
                || !net.minecraft.client.gui.screens.Screen.hasShiftDown()
                || event.getScrollDeltaY() == 0.0D) {
            return;
        }
        net.minecraft.world.inventory.Slot slot = screen.getSlotUnderMouse();
        if (slot == null || !(slot.getItem().getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DeepNullItem) || slot.getItem().getCount() != 1) {
            return;
        }
        PacketDistributor.sendToServer(new DeepNullPayloads.CycleNullInSlotPayload(screen.getMenu().containerId,
                screen.getMenu().slots.indexOf(slot), event.getScrollDeltaY() < 0.0D));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onScreenClosing(ScreenEvent.Closing event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> containerScreen)) {
            return;
        }

        if (!ClientDeepNullJeiSession.shouldReturn(containerScreen.getMenu())) {
            return;
        }

        PacketDistributor.sendToServer(new DeepNullPayloads.CraftingReturnPayload(
                containerScreen.getMenu().containerId,
                ClientDeepNullJeiSession.craftingReturnContents(containerScreen.getMenu())
        ));
        ClientDeepNullJeiSession.clear();
    }

    // Inventory sorters can consume the raw press before NeoForge dispatches screen events.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onStorageMouseButton(InputEvent.MouseButton.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getOverlay() != null || !(mc.screen instanceof DeepNullScreen screen)
                || !ClientModEvents.isTertiaryGuiButton(event.getButton())) return;
        double x = mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
        double y = mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
        if (event.getAction() == org.lwjgl.glfw.GLFW.GLFW_PRESS
                ? screen.captureTertiaryClick(x, y) : screen.releaseTertiaryClick()) {
            event.setCanceled(true);
        }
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

        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldDeepNull(player);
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

        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldDeepNull(player);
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

        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldDeepNull(player);
        if (held == null || !held.inventory().isFluidOnly() || !held.inventory().hasSpongeUpgrade()) {
            return false;
        }

        boolean next = !held.inventory().isSpongeEnabled();
        held.inventory().setSpongeEnabled(next);
        PacketDistributor.sendToServer(new DeepNullPayloads.HeldSpongeTogglePayload(held.inventorySlot(), next));
        player.displayClientMessage(Component.translatable(next ? "dn.sponge_enabled.desc" : "dn.sponge_disabled.desc"), true);
        return true;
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

    private static boolean handleInvertedDampNullUse(InputEvent.InteractionKeyMappingTriggered event, Minecraft minecraft, Player player) {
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
            event.setCanceled(true);
            event.setSwingHand(false);
            PacketDistributor.sendToServer(new DeepNullPayloads.OpenItemMenuPayload(held.inventorySlot()));
            return true;
        }

        if (!targetingBlock) {
            event.setCanceled(true);
            event.setSwingHand(false);
            return true;
        }
        return false;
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
}
