package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import dev.deepdaddyttv.deepnullreforged.client.render.DeepNullHudState;
import dev.deepdaddyttv.deepnullreforged.controller.ControllerUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import dev.deepdaddyttv.deepnullreforged.inventory.StoneGeneratorVariant;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferDirectionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.item.TooltipWrap;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import net.minecraft.ChatFormatting;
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
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.event.RenderHudEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = DeepNullReforged.MODID, value = Dist.CLIENT)
public final class ClientGameEvents {
    private ClientGameEvents() {
    }

    /** Runs before recipe viewers read their recipes from the same event. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRecipesReceived(RecipesReceivedEvent event) {
        NullWorkbenchRecipes.setClientRecipes(event.getRecipeMap());
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!DisabledItems.isDisabled(stack)) {
            return;
        }
        boolean stopsWorking = stack.getItem() instanceof DeepNullUpgradeItem && !EnderUpgradeItem.isLinked(stack)
                || stack.getItem() instanceof ControllerUpgradeItem;
        String text = Component.translatable(stopsWorking ? "dn.item_disabled.upgrade.desc" : "dn.item_disabled.desc").getString();
        for (String line : TooltipWrap.wrapWords(text, TooltipWrap.WIDTH)) {
            event.getToolTip().add(Component.literal(line).withStyle(ChatFormatting.RED));
        }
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
            player.sendSystemMessage(hudMessage(DeepNullConfig.toggleHudEnabled()));
        }

        if (ClientModEvents.OPEN_DEEP_NULL.consumeClick()) {
            if (isDeepNullScreen(minecraft.gui.screen())) {
                player.closeContainer();
            } else if (minecraft.gui.screen() == null) {
                int inventorySlot = ClientDeepNullAccess.findHotbarDeepNullSlot(player.getInventory());
                if (inventorySlot >= 0) {
                    ClientPacketDistributor.sendToServer(new DeepNullPayloads.OpenItemMenuPayload(inventorySlot));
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

        if (minecraft.gui.screen() instanceof AbstractContainerScreen<?> containerScreen) {
            ClientDeepNullJeiSession.captureCraftContents(containerScreen.getMenu());
        }

        if (minecraft.gui.screen() != null) {
            return;
        }

        if (ClientModEvents.TOGGLE_GLOBAL_AUTO_PICKUP.consumeClick()) {
            ClientPacketDistributor.sendToServer(DeepNullPayloads.ToggleGlobalAutoPickupPayload.INSTANCE);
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
            ClientPacketDistributor.sendToServer(new DeepNullPayloads.SetSelectedSlotPayload(held.inventorySlot(), held.inventory().getSelectedSlot()));
        }

        if (previousItemClicked) {
            held.inventory().cycleSelected(false);
            ClientPacketDistributor.sendToServer(new DeepNullPayloads.SetSelectedSlotPayload(held.inventorySlot(), held.inventory().getSelectedSlot()));
        }
    }

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null
                || minecraft.gui.screen() != null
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
        ClientPacketDistributor.sendToServer(new DeepNullPayloads.SetSelectedSlotPayload(held.inventorySlot(), selectedSlot));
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
        ItemStack targetStack = state.getCloneItemStack(pos, minecraft.level, true, player);
        int slot = ClientInteractionLogic.pickBlockSlot(held.inventory(), targetStack);
        if (slot >= 0) {
            held.inventory().setSelectedSlot(slot);
            ClientPacketDistributor.sendToServer(new DeepNullPayloads.SetSelectedSlotPayload(held.inventorySlot(), slot));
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
            fluid = flowing.getSource().getType();
        }
        int slot = held.inventory().findMatchingFluidSlot(new net.neoforged.neoforge.fluids.FluidStack(fluid, 1));
        if (slot < 0) {
            return false;
        }
        held.inventory().setSelectedSlot(slot);
        ClientPacketDistributor.sendToServer(new DeepNullPayloads.SetSelectedSlotPayload(held.inventorySlot(), slot));
        event.setSwingHand(false);
        event.setCanceled(true);
        return true;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderHudEvent.Post event) {
        DeepNullHudRenderer.render(event.getGuiGraphics(), Minecraft.getInstance().getDeltaTracker());
    }

    @SubscribeEvent
    public static void onScreenClosing(ScreenEvent.Closing event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> containerScreen)) {
            return;
        }

        if (!ClientDeepNullJeiSession.shouldReturn(containerScreen.getMenu())) {
            return;
        }

        ClientPacketDistributor.sendToServer(new DeepNullPayloads.CraftingReturnPayload(
                containerScreen.getMenu().containerId,
                ClientDeepNullJeiSession.craftingReturnContents(containerScreen.getMenu())
        ));
        ClientDeepNullJeiSession.clear();
    }

    // Inventory sorters can consume the raw press before NeoForge dispatches screen events.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onStorageMouseButton(InputEvent.MouseButton.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.overlay() != null || !(mc.gui.screen() instanceof DeepNullScreen screen)
                || !ClientModEvents.isTertiaryGuiButton(event.getButton())) return;
        double x = mc.mouseHandler.getScaledXPos(mc.getWindow());
        double y = mc.mouseHandler.getScaledYPos(mc.getWindow());
        if (event.getAction() == com.mojang.blaze3d.platform.InputConstants.PRESS
                ? screen.captureTertiaryClick(x, y) : screen.releaseTertiaryClick()) {
            event.setCanceled(true);
        }
    }

    private static boolean handleTransferLockHotkey(Minecraft minecraft, Player player) {
        if (minecraft.gui.screen() instanceof DeepNullScreen screen) {
            TransferOutputMode next = screen.toggleTransferOutputMode();
            player.sendSystemMessage(ClientUiText.transferOutputModeMessage(false, next));
            return true;
        }
        if (minecraft.gui.screen() instanceof DeepNullFluidScreen screen) {
            TransferOutputMode next = screen.toggleTransferOutputMode();
            player.sendSystemMessage(ClientUiText.transferOutputModeMessage(true, next));
            return true;
        }
        if (minecraft.gui.screen() != null) {
            return false;
        }

        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldDeepNull(player);
        if (held == null) {
            return false;
        }

        TransferOutputMode next = held.inventory().cycleTransferOutputMode();
        ClientPacketDistributor.sendToServer(new DeepNullPayloads.HeldTransferModePayload(held.inventorySlot(), next.ordinal()));
        player.sendSystemMessage(ClientUiText.transferOutputModeMessage(held.inventory().isFluidOnly(), next));
        return true;
    }

    private static boolean handleTransferDirectionHotkey(Minecraft minecraft, Player player) {
        if (minecraft.gui.screen() instanceof DeepNullScreen screen) {
            TransferDirectionMode next = screen.toggleTransferDirectionMode();
            player.sendSystemMessage(ClientUiText.transferDirectionModeMessage(false, next));
            return true;
        }
        if (minecraft.gui.screen() instanceof DeepNullFluidScreen screen) {
            TransferDirectionMode next = screen.toggleTransferDirectionMode();
            player.sendSystemMessage(ClientUiText.transferDirectionModeMessage(true, next));
            return true;
        }
        if (minecraft.gui.screen() != null) {
            return false;
        }

        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldDeepNull(player);
        if (held == null) {
            return false;
        }

        TransferDirectionMode next = held.inventory().cycleTransferDirectionMode();
        ClientPacketDistributor.sendToServer(new DeepNullPayloads.HeldTransferDirectionPayload(held.inventorySlot(), next.ordinal()));
        player.sendSystemMessage(ClientUiText.transferDirectionModeMessage(held.inventory().isFluidOnly(), next));
        return true;
    }

    private static boolean handleSpongeHotkey(Minecraft minecraft, Player player) {
        if (minecraft.gui.screen() != null && !(minecraft.gui.screen() instanceof DeepNullFluidScreen)) {
            return false;
        }

        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldDeepNull(player);
        if (held == null || !held.inventory().isFluidOnly() || !held.inventory().hasSpongeUpgrade()) {
            return false;
        }

        boolean next = !held.inventory().isSpongeEnabled();
        held.inventory().setSpongeEnabled(next);
        ClientPacketDistributor.sendToServer(new DeepNullPayloads.HeldSpongeTogglePayload(held.inventorySlot(), next));
        player.sendSystemMessage(Component.translatable(next ? "dn.sponge_enabled.desc" : "dn.sponge_disabled.desc"));
        return true;
    }

    private static void handleAutoPickupHotkey(Player player, ClientDeepNullAccess.HeldDeepNull held) {
        if (held.inventory().isFluidOnly()) {
            return;
        }
        boolean next = !held.inventory().isAutoPickupEnabled();
        held.inventory().setAutoPickupEnabled(next);
        ClientPacketDistributor.sendToServer(new DeepNullPayloads.HeldAutoPickupPayload(held.inventorySlot(), next));
        player.sendSystemMessage(Component.translatable(next ? "dn.auto_pickup_enabled.desc" : "dn.auto_pickup_disabled.desc"));
    }

    private static void handleAutoFeedingHotkey(Player player, ClientDeepNullAccess.HeldDeepNull held) {
        if (!held.inventory().hasAutoFeedingUpgrade()) {
            return;
        }
        boolean next = !held.inventory().isAutoFeedingEnabled();
        held.inventory().setAutoFeedingEnabled(next);
        ClientPacketDistributor.sendToServer(new DeepNullPayloads.HeldAutoFeedingPayload(held.inventorySlot(), next));
        player.sendSystemMessage(Component.translatable(next ? "dn.auto_feeding_enabled.desc" : "dn.auto_feeding_disabled.desc"));
    }

    private static void handleAutoSmeltingHotkey(Player player, ClientDeepNullAccess.HeldDeepNull held) {
        if (!held.inventory().hasAutoSmeltingUpgrade()) {
            return;
        }
        boolean next = !held.inventory().isAutoSmeltingEnabled();
        held.inventory().setAutoSmeltingEnabled(next);
        ClientPacketDistributor.sendToServer(new DeepNullPayloads.HeldAutoSmeltingPayload(held.inventorySlot(), next));
        player.sendSystemMessage(Component.translatable(next ? "dn.auto_smelting_enabled.desc" : "dn.auto_smelting_disabled.desc"));
    }

    private static void handleStoneGeneratorHotkey(Player player, ClientDeepNullAccess.HeldDeepNull held) {
        if (!held.inventory().isFluidOnly() || !held.inventory().hasStoneGeneratorUpgrade()) {
            return;
        }
        StoneGeneratorVariant next = held.inventory().getStoneGeneratorVariant().cycle(true);
        held.inventory().setStoneGeneratorVariant(next);
        ClientPacketDistributor.sendToServer(new DeepNullPayloads.HeldStoneVariantPayload(held.inventorySlot(), next.ordinal()));
        player.sendSystemMessage(Component.translatable("dn.stone_type.desc").append(": ").append(next.displayName()));
    }

    private static boolean handleInvertedDampNullUse(InputEvent.InteractionKeyMappingTriggered event, Minecraft minecraft, Player player) {
        if (!DeepNullConfig.isDampNullInteractionInverted() || player == null || minecraft.gui.screen() != null) {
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
            ClientPacketDistributor.sendToServer(new DeepNullPayloads.OpenItemMenuPayload(held.inventorySlot()));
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
