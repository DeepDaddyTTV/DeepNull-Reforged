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
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import dev.deepdaddyttv.deepnullreforged.registry.ModRecipeSerializers;
import net.minecraft.ChatFormatting;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.recipe.v1.sync.ClientRecipeSynchronizedEvent;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import dev.deepdaddyttv.deepnullreforged.compat.network.PacketDistributor;

import java.util.List;

public final class ClientGameEvents {
    private static final Identifier BEFORE_RECIPE_VIEWERS = DeepNullReforged.id("before_recipe_viewers");
    private static boolean initialized;

    private ClientGameEvents() {
    }

    public static void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;

        ClientTickEvents.END_CLIENT_TICK.register(ClientGameEvents::onClientTick);
        // JEI builds its recipes from the same event, so it has to run after this.
        ClientRecipeSynchronizedEvent.EVENT.addPhaseOrdering(BEFORE_RECIPE_VIEWERS, Event.DEFAULT_PHASE);
        ClientRecipeSynchronizedEvent.EVENT.register(BEFORE_RECIPE_VIEWERS, (client, recipes) ->
                NullWorkbenchRecipes.setClientRecipes(recipes.getAllOfType(ModRecipeSerializers.NULL_WORKBENCH_TYPE.get())));
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> client.execute(() -> {
            NullWorkbenchRecipes.setClientRecipes(List.of());
            DeepNullConfig.useOwnDisabledItems();
        }));
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> addDisabledItemTooltip(stack, lines));
        HudElementRegistry.addLast(DeepNullReforged.id("deepnull_hud"),
                graphics -> DeepNullHudRenderer.render(graphics, Minecraft.getInstance().getDeltaTracker()));
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) ->
                ScreenEvents.remove(screen).register(ClientGameEvents::onScreenClosing));
    }

    private static void addDisabledItemTooltip(ItemStack stack, List<Component> lines) {
        if (!DisabledItems.isDisabled(stack)) {
            return;
        }
        boolean stopsWorking = stack.getItem() instanceof DeepNullUpgradeItem && !EnderUpgradeItem.isLinked(stack)
                || stack.getItem() instanceof ControllerUpgradeItem;
        String text = Component.translatable(stopsWorking ? "dn.item_disabled.upgrade.desc" : "dn.item_disabled.desc").getString();
        for (String line : DeepNullUpgradeItem.wrapWords(text, DeepNullUpgradeItem.TOOLTIP_WRAP)) {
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
            player.sendOverlayMessage(hudMessage(DeepNullConfig.toggleHudEnabled()));
        }

        if (ClientModEvents.OPEN_DEEP_NULL.consumeClick()) {
            if (isDeepNullScreen(minecraft.gui.screen())) {
                ((LocalPlayer) player).closeContainer();
            } else if (minecraft.gui.screen() == null) {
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

        if (minecraft.gui.screen() instanceof AbstractContainerScreen<?> containerScreen) {
            ClientDeepNullJeiSession.captureCraftContents(containerScreen.getMenu());
        }

        if (minecraft.gui.screen() != null) {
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
                || minecraft.gui.screen() != null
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
     * Middle-click with a held Null selects the Null slot holding the looked-at block.
     * Returns true when the vanilla pick should be skipped.
     */
    public static boolean tryPickBlockFromHeldNull(Minecraft minecraft) {
        Player player = minecraft.player;
        if (player != null && minecraft.level != null && pickFluidForHeldDampNull(minecraft, player)) {
            return true;
        }
        if (player == null || minecraft.level == null || minecraft.hitResult == null
                || minecraft.hitResult.getType() != HitResult.Type.BLOCK) {
            return false;
        }

        ClientDeepNullAccess.HeldDeepNull held = ClientDeepNullAccess.findHeldDeepNull(player);
        if (held == null || held.inventory().isFluidMode()) {
            return false;
        }

        net.minecraft.core.BlockPos pos = ((net.minecraft.world.phys.BlockHitResult) minecraft.hitResult).getBlockPos();
        net.minecraft.world.level.block.state.BlockState state = minecraft.level.getBlockState(pos);
        ItemStack targetStack = state.getCloneItemStack(minecraft.level, pos, true);
        if (targetStack.isEmpty()) {
            return false;
        }

        int slot = ClientInteractionLogic.pickBlockSlot(held.inventory(), targetStack);
        if (slot < 0) {
            return false;
        }

        held.inventory().setSelectedSlot(slot);
        PacketDistributor.sendToServer(new DeepNullPayloads.SetSelectedSlotPayload(held.inventorySlot(), slot));
        return true;
    }

    /**
     * Middle-click with a DampNull in hand: when the crosshair is on a fluid (closer than any block), select the tank
     * holding that fluid. Vanilla picks nothing from a fluid, so this takes no existing action away.
     */
    private static boolean pickFluidForHeldDampNull(Minecraft minecraft, Player player) {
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
            fluid = flowing.getSource().getType();
        }
        int slot = held.inventory().findMatchingFluidSlot(new dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidStack(fluid, 1));
        if (slot < 0) {
            return false;
        }
        held.inventory().setSelectedSlot(slot);
        PacketDistributor.sendToServer(new DeepNullPayloads.SetSelectedSlotPayload(held.inventorySlot(), slot));
        return true;
    }

    private static void onScreenClosing(net.minecraft.client.gui.screens.Screen screen) {
        if (!(screen instanceof AbstractContainerScreen<?> containerScreen)) {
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

    // Inventory sorters can consume the raw press before screens see it, so capture it first.
    public static boolean handleStorageMouseButton(int button, int action) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.overlay() != null || !(mc.gui.screen() instanceof DeepNullScreen screen)
                || !ClientModEvents.isTertiaryGuiButton(button)) return false;
        double x = mc.mouseHandler.getScaledXPos(mc.getWindow());
        double y = mc.mouseHandler.getScaledYPos(mc.getWindow());
        return action == com.mojang.blaze3d.platform.InputConstants.PRESS
                ? screen.captureTertiaryClick(x, y) : screen.releaseTertiaryClick();
    }

    private static boolean handleTransferLockHotkey(Minecraft minecraft, Player player) {
        if (minecraft.gui.screen() instanceof DeepNullScreen screen) {
            TransferOutputMode next = screen.toggleTransferOutputMode();
            player.sendOverlayMessage(ClientUiText.transferOutputModeMessage(false, next));
            return true;
        }
        if (minecraft.gui.screen() instanceof DeepNullFluidScreen screen) {
            TransferOutputMode next = screen.toggleTransferOutputMode();
            player.sendOverlayMessage(ClientUiText.transferOutputModeMessage(true, next));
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
        PacketDistributor.sendToServer(new DeepNullPayloads.HeldTransferModePayload(held.inventorySlot(), next.ordinal()));
        player.sendOverlayMessage(ClientUiText.transferOutputModeMessage(held.inventory().isFluidOnly(), next));
        return true;
    }

    private static boolean handleTransferDirectionHotkey(Minecraft minecraft, Player player) {
        if (minecraft.gui.screen() instanceof DeepNullScreen screen) {
            TransferDirectionMode next = screen.toggleTransferDirectionMode();
            player.sendOverlayMessage(ClientUiText.transferDirectionModeMessage(false, next));
            return true;
        }
        if (minecraft.gui.screen() instanceof DeepNullFluidScreen screen) {
            TransferDirectionMode next = screen.toggleTransferDirectionMode();
            player.sendOverlayMessage(ClientUiText.transferDirectionModeMessage(true, next));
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
        PacketDistributor.sendToServer(new DeepNullPayloads.HeldTransferDirectionPayload(held.inventorySlot(), next.ordinal()));
        player.sendOverlayMessage(ClientUiText.transferDirectionModeMessage(held.inventory().isFluidOnly(), next));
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
        PacketDistributor.sendToServer(new DeepNullPayloads.HeldSpongeTogglePayload(held.inventorySlot(), next));
        player.sendOverlayMessage(Component.translatable(next ? "dn.sponge_enabled.desc" : "dn.sponge_disabled.desc"));
        return true;
    }

    public static boolean handleInvertedDampNullUse() {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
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
        player.sendOverlayMessage(Component.translatable(next ? "dn.auto_pickup_enabled.desc" : "dn.auto_pickup_disabled.desc"));
    }

    private static void handleAutoFeedingHotkey(Player player, ClientDeepNullAccess.HeldDeepNull held) {
        if (!held.inventory().hasAutoFeedingUpgrade()) {
            return;
        }
        boolean next = !held.inventory().isAutoFeedingEnabled();
        held.inventory().setAutoFeedingEnabled(next);
        PacketDistributor.sendToServer(new DeepNullPayloads.HeldAutoFeedingPayload(held.inventorySlot(), next));
        player.sendOverlayMessage(Component.translatable(next ? "dn.auto_feeding_enabled.desc" : "dn.auto_feeding_disabled.desc"));
    }

    private static void handleAutoSmeltingHotkey(Player player, ClientDeepNullAccess.HeldDeepNull held) {
        if (!held.inventory().hasAutoSmeltingUpgrade()) {
            return;
        }
        boolean next = !held.inventory().isAutoSmeltingEnabled();
        held.inventory().setAutoSmeltingEnabled(next);
        PacketDistributor.sendToServer(new DeepNullPayloads.HeldAutoSmeltingPayload(held.inventorySlot(), next));
        player.sendOverlayMessage(Component.translatable(next ? "dn.auto_smelting_enabled.desc" : "dn.auto_smelting_disabled.desc"));
    }

    private static void handleStoneGeneratorHotkey(Player player, ClientDeepNullAccess.HeldDeepNull held) {
        if (!held.inventory().isFluidOnly() || !held.inventory().hasStoneGeneratorUpgrade()) {
            return;
        }
        StoneGeneratorVariant next = held.inventory().getStoneGeneratorVariant().cycle(true);
        held.inventory().setStoneGeneratorVariant(next);
        PacketDistributor.sendToServer(new DeepNullPayloads.HeldStoneVariantPayload(held.inventorySlot(), next.ordinal()));
        player.sendOverlayMessage(Component.translatable("dn.stone_type.desc").append(": ").append(next.displayName()));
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
