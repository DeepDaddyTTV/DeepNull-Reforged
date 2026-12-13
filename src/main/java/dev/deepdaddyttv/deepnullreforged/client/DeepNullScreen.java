package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.NullSlotDomain;
import dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction;
import dev.deepdaddyttv.deepnullreforged.inventory.StoneworksMaterial;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.SlotItemHandler;
import dev.deepdaddyttv.deepnullreforged.network.compat.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.HashMap;
import java.util.Map;

public class DeepNullScreen extends AbstractContainerScreen<DeepNullMenu> implements StorageActionResultListener, ExtractionEditResultListener {
    private static final List<NullShortcutController.Action> SHORTCUT_ACTIONS = List.of(
            NullShortcutController.Action.SWAP,
            NullShortcutController.Action.MERGE,
            NullShortcutController.Action.CLEAR,
            NullShortcutController.Action.SELECT,
            NullShortcutController.Action.CYCLE
    );
    private static final int BASE_IMAGE_WIDTH = 202;
    private static final int ENERGY_IMAGE_WIDTH = 252;
    private static final int INFO_PANEL_WIDTH = 146;
    private static final int INFO_PANEL_PADDING = 6;
    private static final int INFO_PANEL_LINE_HEIGHT = 10;
    private static final ResourceLocation INFO_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_info_button.png");
    private static final ResourceLocation LOCK_BUTTON_OFF_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_lock_button_off.png");
    private static final ResourceLocation LOCK_BUTTON_ON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_lock_button_on.png");
    private static final ResourceLocation UPGRADE_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_upgrade_button.png");
    private static final ResourceLocation CHARGING_BUTTON_OFF_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_charging_button_off.png");
    private static final ResourceLocation CHARGING_BUTTON_ON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_charging_button_on.png");
    private static final ResourceLocation STONEWORKS_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_stoneworks_button.png");
    private static final ResourceLocation DIALOGUE_ACTIVE_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_dialogue_active.png");
    private static final ResourceLocation DIALOGUE_INACTIVE_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_dialogue_inactive.png");
    private static final ResourceLocation PLUS_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_plus_button.png");
    private static final ResourceLocation MINUS_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_minus_button.png");
    private static final ResourceLocation INFO_TAB_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_info_tab.png");
    private static final int TAB_BUTTON_U = 98;
    private static final int INFO_BUTTON_V = 16;
    private static final int LOCK_BUTTON_V = 37;
    private static final int UPGRADE_BUTTON_V = 37;
    private static final int CHARGING_BUTTON_V = 58;
    private static final int STONEWORKS_BUTTON_V = 37;
    private static final int TAB_BUTTON_WIDTH = 13;
    private static final int TAB_BUTTON_HEIGHT = 19;
    private static final int INFO_TAB_U = 105;
    private static final int INFO_TAB_V = 6;
    private static final int INFO_TAB_WIDTH = 146;
    private static final int INFO_TAB_HEIGHT = 170;
    private static final int ENERGY_TOOLTIP_WIDTH = 50;
    private static final int INTEGRATED_LAYOUT_LABEL_X = 57;
    private static final int INFO_UPGRADE_ICON_SIZE = 16;
    private static final int INFO_UPGRADE_ICON_GAP = 2;
    private static final int STONEWORKS_GRID_COLUMNS = 3;
    private static final int STONEWORKS_GRID_SPACING = 22;
    private static final int STONEWORKS_GRID_START_Y = 86;
    private static final int DIALOGUE_TEXTURE_SIZE = 128;
    private static final int DIALOGUE_ACTIVE_U = 39;
    private static final int DIALOGUE_ACTIVE_V = 53;
    private static final int DIALOGUE_INACTIVE_U = 40;
    private static final int DIALOGUE_INACTIVE_V = 53;
    private static final int DIALOGUE_WIDTH = 49;
    private static final int DIALOGUE_HEIGHT = 19;
    private static final int DIALOGUE_TEXT_PADDING_X = 6;
    private static final int DIALOGUE_TEXT_PADDING_Y = 3;
    private static final int DIALOGUE_TEXTBOX_HEIGHT = 14;
    private static final int DIALOGUE_BUTTON_GAP = 2;
    private static final int STEP_BUTTON_TEXTURE_SIZE = 128;
    private static final int STEP_BUTTON_SIZE = 19;
    private static final int PLUS_BUTTON_U = 55;
    private static final int PLUS_BUTTON_V = 47;
    private static final int MINUS_BUTTON_U = 54;
    private static final int MINUS_BUTTON_V = 55;
    private static final int EXTRACT_DIALOG_WIDTH = 166;
    private static final int EXTRACT_DIALOG_HEIGHT = 76;
    private static final int EXTRACT_FIELD_WIDTH = 70;
    private static final int EXTRACT_FIELD_HEIGHT = 15;
    private static final int EXTRACT_FIELD_INSET = 4;
    private static final int EXTRACT_TRACK_COLOR = 0xFF465462;
    private static final int EXTRACT_SLIDER_PADDING = 12;
    private static final int EXTRACT_SLIDER_Y = 29;
    private static final int EXTRACT_SLIDER_HEIGHT = 9;
    private static final int EXTRACT_BUTTON_WIDTH = 38;
    private static final int EXTRACT_BUTTON_HEIGHT = 13;

    private final ResourceLocation backgroundTexture;
    private final int baseImageWidth;
    private final boolean integratedEnergyGui;
    private int latchedReorderSlot = -1;
    private final NullShortcutController shortcutController = new NullShortcutController(8);
    private final InfoPanelScroll infoScroll = new InfoPanelScroll();
    private final NullShortcutActionAnimations shortcutAnimations = new NullShortcutActionAnimations();
    private final Map<Long, PendingStorageAction> pendingStorageActions = new HashMap<>();
    private long nextStorageNonce = 1L;
    private int pendingSwapSlot = -1;
    private int pendingMergeSlot = -1;
    private int pendingClearSlot = -1;
    private ItemStack pendingClearIdentity = ItemStack.EMPTY;
    private final ClearConfirmPrompt clearConfirm = new ClearConfirmPrompt();
    private boolean shiftQuickMoveDragging;
    private int shiftQuickMoveButton = -1;
    private final Set<Integer> shiftQuickMovedSlots = new HashSet<>();
    private boolean infoPanelOpen;
    private boolean stoneworksPanelOpen;
    private Button lockButton;
    private EditBox stoneworksAmountBox;
    private EditBox customExtractionBox;
    private boolean tertiaryClickCaptured;
    private int customExtractionSlot = -1;
    private int customExtractionAnchorX;
    private int customExtractionAnchorY;
    private int customExtractionInitialValue;
    private ItemExtractionMode customExtractionInitialMode = ItemExtractionMode.KEEP_NONE;
    private ItemExtractionMode customExtractionMode = ItemExtractionMode.KEEP_NONE;
    private boolean customExtractionApplyAll;
    // A limit picked before Apply All was switched, set again once the reopened edit is ready.
    private @org.jetbrains.annotations.Nullable ExtractionCarry pendingExtractionCarry;

    private record ExtractionCarry(ItemExtractionMode mode, int amount) {
    }
    private float infoTextScale = 1F;
    private long nextExtractionEditId = 1L;
    private long activeExtractionEditId = Long.MIN_VALUE;
    private boolean extractionEditReady;
    private boolean extractionSliderDragging;
    private boolean suppressExtractionResponder;
    private final ExtractionBoxEdits extractionBoxEdits = new ExtractionBoxEdits();

    public DeepNullScreen(DeepNullMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.integratedEnergyGui = menu.hasEnergyUpgrade() && menu.getTier().supportsEnergyUpgrade();
        this.baseImageWidth = integratedEnergyGui ? ENERGY_IMAGE_WIDTH : BASE_IMAGE_WIDTH;
        this.imageWidth = baseImageWidth;
        this.imageHeight = 141 + Math.max(0, menu.getTier().rows() - 1) * 21;
        this.inventoryLabelX = integratedEnergyGui ? INTEGRATED_LAYOUT_LABEL_X : 7;
        this.inventoryLabelY = this.imageHeight - 103;
        this.titleLabelX = 7;
        this.titleLabelY = 6;
        this.backgroundTexture = integratedEnergyGui ? integratedEnergyTexture() : menu.getTier().guiTexture();
    }

    @Override
    protected void init() {
        super.init();
        latchedReorderSlot = -1;
        clearShiftQuickMoveState();
        stoneworksAmountBox = new EditBox(font, 0, 0, DIALOGUE_WIDTH - (DIALOGUE_TEXT_PADDING_X * 2), DIALOGUE_TEXTBOX_HEIGHT, Component.translatable("dn.stoneworks_amount.desc"));
        stoneworksAmountBox.setMaxLength(10);
        stoneworksAmountBox.setBordered(false);
        stoneworksAmountBox.setTextColor(0xFFFFFFFF);
        stoneworksAmountBox.setTextColorUneditable(0xFFFFFFFF);
        stoneworksAmountBox.setFilter(value -> value.chars().allMatch(Character::isDigit));
        stoneworksAmountBox.setResponder(this::onStoneworksAmountChanged);
        addWidget(stoneworksAmountBox);
        customExtractionBox = new EditBox(font, 0, 0, EXTRACT_FIELD_WIDTH - 2 * EXTRACT_FIELD_INSET, font.lineHeight, Component.translatable("dn.custom_extract_amount.desc"));
        customExtractionBox.setMaxLength(10);
        customExtractionBox.setBordered(false);
        customExtractionBox.setTextColor(0xFFFFFFFF);
        customExtractionBox.setTextColorUneditable(0xFFFFFFFF);
        customExtractionBox.setFilter(value -> value.chars().allMatch(Character::isDigit));
        customExtractionBox.setResponder(this::onCustomExtractionAmountChanged);
        customExtractionBox.visible = false;
        customExtractionBox.active = false;
        addWidget(customExtractionBox);
        if (menu.getDankInventory().supportsLocking()) {
            lockButton = Button.builder(lockLabel(), button -> {
                        boolean next = !menu.getDankInventory().isLocked();
                        menu.getDankInventory().setLocked(next);
                        button.setMessage(lockLabel());
                        PacketDistributor.sendToServer(new DeepNullPayloads.MenuLockPayload(next));
                    })
                    .bounds(leftPos + baseImageWidth - 54, topPos - 20, 50, 18)
                    .build();
            addRenderableWidget(lockButton);
        }
        updateStoneworksAmountBox();
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        guiGraphics.blit(backgroundTexture, leftPos, topPos, 0.0F, 0.0F, baseImageWidth, imageHeight, 256, 256);
        TitleBarDecoration.coverForTitle(guiGraphics, backgroundTexture, leftPos, topPos,
                integratedEnergyGui ? TitleBarDecoration.WIDE_X : TitleBarDecoration.STANDARD_X, titleLabelX, drawnTitleWidth());
        if (integratedEnergyGui) {
            renderIntegratedEnergyFill(guiGraphics);
        }

        int selectedSlot = menu.getDankInventory().getSelectedSlot();
        if (selectedSlot >= 0 && selectedSlot < menu.getStorageSlotCount()) {
            Slot slot = menu.slots.get(selectedSlot);
            int start = selectedPaletteColor(0x48);
            int end = selectedPaletteColor(0x18);
            guiGraphics.fillGradient(leftPos + slot.x - 1, topPos + slot.y - 1, leftPos + slot.x + 17, topPos + slot.y + 17, start, end);
            guiGraphics.renderOutline(leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18, selectedPaletteColor(0xFF));
        }

        for (int slotIndex = 0; slotIndex < menu.getStorageSlotCount(); slotIndex++) {
            Slot slot = menu.slots.get(slotIndex);
            if (isFluidView()) {
                renderFluidSlot(guiGraphics, slotIndex, leftPos + slot.x, topPos + slot.y);
            } else if (slot.hasItem()) {
                drawModeMarkers(guiGraphics, slotIndex, leftPos + slot.x, topPos + slot.y);
            }
        }
        renderIconButtons(guiGraphics);
    }

    private int titleRoom() {
        return shortcutController.titleWidthClearOfRail(leftPos, topPos, baseImageWidth, imageHeight, SHORTCUT_ACTIONS,
                getInfoPanelArea(), titleLabelX, titleLabelY, font.lineHeight);
    }

    private int drawnTitleWidth() {
        return Math.min(font.width(title), titleRoom());
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        InfoPanelScroll.fittedText(guiGraphics, font, title, titleLabelX, titleLabelY, titleRoom(), 0xFFFFFFFF);
        guiGraphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFFFFFFF, false);
        if (lockButton != null) {
            lockButton.setMessage(lockLabel());
        }
    }

    /**
     * 1.20.1 keeps slot rendering private, so storage slots render through a view: a single item while the vanilla
     * pass draws them, then the compact count overlay is drawn on top in {@link #renderStorageCountOverlays}.
     */
    private ItemStack storageSlotRenderView(Slot slot, ItemStack itemstack) {
        if (!menu.slots.contains(slot) || !isStorageItemSlot(slot) || itemstack.isEmpty()) {
            return itemstack;
        }
        if (shortcutAnimations.suppressesItemSlot(slot.index)) {
            return ItemStack.EMPTY;
        }
        Rect2i slotRect = new Rect2i(leftPos + slot.x, topPos + slot.y, 16, 16);
        if (customExtractionBox != null && customExtractionBox.visible && intersects(customExtractionPopupBounds(), slotRect)) {
            return ItemStack.EMPTY;
        }
        return itemstack.copyWithCount(1);
    }

    private void renderStorageCountOverlays(GuiGraphics guiGraphics) {
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(leftPos, topPos, 0.0F);
        for (Slot slot : menu.slots) {
            if (!slot.isActive() || !isStorageItemSlot(slot)) {
                continue;
            }
            ItemStack itemstack = slot.getItem();
            if (itemstack.isEmpty() || storageSlotRenderView(slot, itemstack).isEmpty()) {
                continue;
            }
            String overlay = compactSlotCountText(itemstack);
            if (overlay != null && !overlay.isEmpty()) {
                renderStorageCountOverlay(guiGraphics, slot, overlay);
            }
        }
        guiGraphics.pose().popPose();
    }

    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        List<Component> tooltip = new ArrayList<>(super.getTooltipFromContainerItem(stack));
        if (!isStorageItemSlot(hoveredSlot) || stack.isEmpty()) {
            return tooltip;
        }

        Component countLine = Component.literal("")
                .append(label("dn.count.desc", countText(stack)))
                .withStyle(ChatFormatting.GRAY);

        if (tooltip.isEmpty()) {
            tooltip.add(stack.getHoverName());
        }
        tooltip.add(Math.min(1, tooltip.size()), countLine);
        return tooltip;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics);
        DeepNullMenu.StorageSlot.renderView = this::storageSlotRenderView;
        try {
            super.render(guiGraphics, mouseX, mouseY, partialTick);
        } finally {
            DeepNullMenu.StorageSlot.renderView = null;
        }
        renderStorageCountOverlays(guiGraphics);
        if (infoPanelOpen) {
            renderInfoPanel(guiGraphics);
        } else if (stoneworksPanelOpen) {
            renderStoneworksPanel(guiGraphics, mouseX, mouseY, partialTick);
        }
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0.0F, 0.0F, 350.0F);
        shortcutAnimations.render(guiGraphics, font);
        shortcutController.render(
                guiGraphics,
                font,
                mouseX,
                mouseY,
                leftPos,
                topPos,
                baseImageWidth,
                imageHeight,
                SHORTCUT_ACTIONS,
                getInfoPanelArea(),
                this::hasPendingAction
        );
        guiGraphics.pose().popPose();
        if (customExtractionBox != null && customExtractionBox.visible && extractionEditReady) {
            renderCustomExtractionEditor(guiGraphics, mouseX, mouseY, partialTick);
        }
        if (clearConfirm.isOpen()) {
            // The prompt is modal: no slot, tank or button tooltips are drawn over it.
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(0.0F, 0.0F, 500.0F);
            clearConfirm.layout(font, leftPos, topPos, baseImageWidth, imageHeight);
            clearConfirm.render(guiGraphics, font, mouseX, mouseY);
            guiGraphics.pose().popPose();
            return;
        }
        if (customExtractionBox == null || !customExtractionBox.visible || !isWithin(customExtractionPopupBounds(), mouseX, mouseY)) {
            renderTooltip(guiGraphics, mouseX, mouseY);
        }
        renderOutputModeButtonTooltip(guiGraphics, mouseX, mouseY);
        renderStorageTooltip(guiGraphics, mouseX, mouseY);
        if (integratedEnergyGui) {
            renderIntegratedCreativeEnergyTooltip(guiGraphics, mouseX, mouseY);
        }
        if (stoneworksPanelOpen) {
            renderStoneworksTooltip(guiGraphics, mouseX, mouseY);
        }
        shortcutController.renderTooltip(guiGraphics, font, mouseX, mouseY, SHORTCUT_ACTIONS);
    }

    private void confirmPendingClear() {
        int slot = pendingClearSlot;
        clearConfirm.close();
        if (validStorageSlot(slot) && ItemStack.matches(menu.getDankInventory().getStackInSlot(slot), pendingClearIdentity)) {
            requestStorageAction(NullStorageAction.CLEAR, slot, slot);
        } else {
            clearPendingClear();
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (clearConfirm.isOpen()) {
            ClearConfirmPrompt.Click click = clearConfirm.click(mouseX, mouseY);
            if (click == ClearConfirmPrompt.Click.CONFIRM) {
                confirmPendingClear();
            } else if (click == ClearConfirmPrompt.Click.CANCEL) {
                clearPendingClear();
            }
            return true;
        }
        NullShortcutController.Action chip = shortcutController.handleClick(mouseX, mouseY, button, SHORTCUT_ACTIONS);
        if (chip != null) {
            if (shortcutController.isArmed(chip)) {
                cancelPendingExcept(chip);
            } else {
                cancelAllPendingActions();
            }
            return true;
        }
        if (shortcutController.consumedLastClick()) {
            return true;
        }
        if (customExtractionBox != null && customExtractionBox.visible && isWithin(customExtractionEditorBounds(), mouseX, mouseY)) {
            // The Extract Limit dialog sits over the slots: every click on it, with any button, stays with it.
            handleCustomExtractionEditorClick(mouseX, mouseY, button);
            return true;
        }
        if (!isFluidView() && ClientModEvents.isTertiaryGuiButton(button)) {
            if (captureTertiaryClick(mouseX, mouseY)) {
                return true;
            }
        }
        if (customExtractionBox != null && customExtractionBox.visible) {
            // A click outside only closes the dialog; it doesn't also pick up or move what it lands on.
            closeCustomExtractionEditor(true);
            return true;
        }
        Slot slot = getSlotUnderMouse();
        if (pendingClearSlot >= 0 && (slot == null || slot.index != pendingClearSlot)) {
            clearPendingClear();
        }
        if (handleIconButtonClick(mouseX, mouseY, button)) {
            return true;
        }
        if (stoneworksPanelOpen && handleStoneworksAmountClick(mouseX, mouseY, button)) {
            return true;
        }
        if (stoneworksPanelOpen && ClientModEvents.isPrimaryGuiButton(button)) {
            StoneworksMaterial material = stoneworksMaterialAt(mouseX, mouseY);
            if (material != null) {
                menu.toggleStoneworksMonitoring(material);
                PacketDistributor.sendToServer(new DeepNullPayloads.MenuStoneworksTogglePayload(material.ordinal()));
                return true;
            }
        }
        clearShiftQuickMoveState();
        boolean shouldBeginShiftQuickMoveDrag = canStartShiftQuickMoveDrag(slot, button);
        if (slot instanceof DeepNullMenu.StorageSlot && handleShortcutSlotClick(slot.index, button)) {
            return true;
        }
        boolean fluidStorageClick = isFluidView() && slot instanceof DeepNullMenu.FluidStorageSlot;
        if ((slot instanceof DeepNullMenu.StorageSlot && slot.hasItem()) || fluidStorageClick) {
            int storageSlot = slot.index;
            if (ScreenActions.handle(this, storageSlot, button)) {
                return true;
            }
        }
        if (shouldBeginShiftQuickMoveDrag) {
            shiftQuickMoveDragging = true;
            shiftQuickMoveButton = button;
            shiftQuickMovedSlots.add(slot.index);
        }
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (!handled) {
            clearShiftQuickMoveState();
        }
        return handled;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (extractionSliderDragging && customExtractionBox != null && customExtractionBox.visible) {
            setExtractionSliderFromMouse(mouseX);
            return true;
        }
        if (shiftQuickMoveDragging && button == shiftQuickMoveButton && Screen.hasShiftDown() && menu.getCarried().isEmpty()) {
            Slot hoveredSlot = findSlotAt(mouseX, mouseY);
            if (canShiftQuickMoveSlot(hoveredSlot) && shiftQuickMovedSlots.add(hoveredSlot.index)) {
                slotClicked(hoveredSlot, hoveredSlot.index, button, ClickType.QUICK_MOVE);
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (extractionSliderDragging) {
            extractionSliderDragging = false;
            return true;
        }
        clearShiftQuickMoveState();
        if (customExtractionBox != null && customExtractionBox.visible && isWithin(customExtractionEditorBounds(), mouseX, mouseY)) {
            return true;
        }
        if (!isFluidView() && ClientModEvents.isTertiaryGuiButton(button) && releaseTertiaryClick()) {
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        double scrollX = 0.0D;
        if (scrollY != 0.0D && customExtractionBox != null && customExtractionBox.visible
                && isWithin(customExtractionPopupBounds(), mouseX, mouseY)) {
            int current = NullExtractionPresets.indexOf(customExtractionMode, parseCustomExtractionAmount());
            setExtractionPreset(current + (scrollY > 0.0D ? 1 : -1));
            return true;
        }
        if (scrollY != 0 && infoPanelOpen && isWithin(getInfoPanelArea(), mouseX, mouseY)) {
            infoScroll.wheel(scrollY);
            return true;
        }
        Slot slot = findSlotAt(mouseX, mouseY);
        if (scrollY != 0.0D && shortcutController.activeAction(SHORTCUT_ACTIONS) == NullShortcutController.Action.CYCLE
                && slot instanceof DeepNullMenu.StorageSlot && slot.hasItem()) {
            requestStorageAction(scrollY > 0.0D ? NullStorageAction.CYCLE_FORWARD : NullStorageAction.CYCLE_BACKWARD, slot.index, slot.index);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollY);
    }

    /**
     * While an amount box has focus, only Escape reaches the screen. Digits used to also fire the hotbar swap on the
     * hovered slot, Q dropped it, and the inventory key (E) closed the screen mid-typing.
     */
    private boolean passTypingKeyToScreen(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (clearConfirm.isOpen()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                confirmPendingClear();
            } else if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                clearPendingClear();
            }
            return true;
        }
        if (customExtractionBox != null && customExtractionBox.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                closeCustomExtractionEditor(true);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                closeCustomExtractionEditor(true);
                cancelAllPendingActions();
                return true;
            }
            return customExtractionBox.keyPressed(keyCode, scanCode, modifiers) || passTypingKeyToScreen(keyCode, scanCode, modifiers);
        }
        if (stoneworksAmountBox != null && stoneworksAmountBox.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                // The amount is saved as it is typed; Enter just lets go of the box.
                stoneworksAmountBox.setFocused(false);
                return true;
            }
            if (stoneworksAmountBox.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
            return passTypingKeyToScreen(keyCode, scanCode, modifiers);
        }
        if (shortcutController.handleEscape(keyCode)) {
            cancelAllPendingActions();
            return true;
        }
        if (!isFluidView() && ClientModEvents.GUI_TERTIARY_ACTION.matches(keyCode, scanCode)
                && handleStorageTertiary(scaledMouseX(), scaledMouseY())) {
            return true;
        }
        NullShortcutController.Action pressedAction = shortcutController.handleKeyPressed(keyCode, scanCode, SHORTCUT_ACTIONS);
        if (!isFluidView() && shortcutController.isActive(NullShortcutController.Action.SWAP)) {
            int sourceSlot = getReorderSourceSlot();
            int targetSlot = getReorderTargetSlot(sourceSlot, keyCode);
            if (sourceSlot >= 0 && targetSlot >= 0) {
                latchedReorderSlot = targetSlot;
                requestStorageAction(NullStorageAction.SWAP, sourceSlot, targetSlot);
                return true;
            }
        }
        if (pressedAction != null) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        shortcutController.handleKeyReleased(keyCode, scanCode, SHORTCUT_ACTIONS);
        if (shortcutController.shouldCancelPendingOnRelease(NullShortcutController.Action.SWAP)) {
            latchedReorderSlot = -1;
            pendingSwapSlot = -1;
        }
        if (shortcutController.shouldCancelPendingOnRelease(NullShortcutController.Action.MERGE)) {
            pendingMergeSlot = -1;
        }
        if (shortcutController.shouldCancelPendingOnRelease(NullShortcutController.Action.CLEAR) && !clearConfirm.isOpen()) {
            clearPendingClear();
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (customExtractionBox != null && customExtractionBox.isFocused()) {
            return customExtractionBox.charTyped(codePoint, modifiers);
        }
        if (stoneworksAmountBox != null && stoneworksAmountBox.isFocused()) {
            return stoneworksAmountBox.charTyped(codePoint, modifiers);
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (pendingClearSlot >= 0
                && ((!clearConfirm.isOpen() && shortcutController.activeAction(SHORTCUT_ACTIONS) != NullShortcutController.Action.CLEAR)
                || !validStorageSlot(pendingClearSlot)
                || !ItemStack.matches(menu.getDankInventory().getStackInSlot(pendingClearSlot), pendingClearIdentity))) {
            clearPendingClear();
        }
        if (!shortcutController.isKeyHeld(NullShortcutController.Action.SWAP)
                && !shortcutController.isActive(NullShortcutController.Action.SWAP)) {
            latchedReorderSlot = -1;
        }
        if (!Screen.hasShiftDown()) {
            clearShiftQuickMoveState();
        }
        updateStoneworksAmountBox();
        updateCustomExtractionBox();
    }

    private boolean canStartShiftQuickMoveDrag(Slot slot, int button) {
        if ((button != 0 && button != 1) || !Screen.hasShiftDown() || !menu.getCarried().isEmpty()) {
            return false;
        }
        return canShiftQuickMoveSlot(slot);
    }

    private boolean canShiftQuickMoveSlot(Slot slot) {
        if (slot == null || !slot.hasItem()) {
            return false;
        }
        int index = slot.index;
        return index >= menu.getPlayerInventorySlotStartIndex()
                && index < menu.getPlayerInventorySlotStartIndex() + menu.getPlayerSlotCount()
                && slot.mayPickup(Minecraft.getInstance().player);
    }

    private Slot findSlotAt(double mouseX, double mouseY) {
        for (Slot slot : menu.slots) {
            if (slot != null && slot.isActive() && isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY)) {
                return slot;
            }
        }
        return null;
    }

    private void clearShiftQuickMoveState() {
        shiftQuickMoveDragging = false;
        shiftQuickMoveButton = -1;
        shiftQuickMovedSlots.clear();
    }

    private void renderIntegratedEnergyFill(GuiGraphics guiGraphics) {
        int capacity = menu.getDisplayedEnergyCapacity();
        int stored = menu.getDisplayedEnergyStored();
        if (capacity <= 0 || stored <= 0) {
            return;
        }

        int maxFillHeight = imageHeight;
        int fillHeight = Math.max(1, Math.round(maxFillHeight * Math.min(1.0F, stored / (float) capacity)));
        int drawY = topPos + (imageHeight - fillHeight);
        int sourceY = imageHeight - fillHeight;
        guiGraphics.blit(
                integratedEnergyFillTexture(),
                leftPos,
                drawY,
                0.0F,
                sourceY,
                baseImageWidth,
                fillHeight,
                256,
                256
        );
    }

    private void renderIntegratedCreativeEnergyTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (!menu.hasEnergyUpgrade()) {
            return;
        }
        int x = leftPos;
        int y = topPos;
        if (mouseX < x || mouseX >= x + ENERGY_TOOLTIP_WIDTH || mouseY < y || mouseY >= y + imageHeight) {
            return;
        }

        List<Component> tooltip = List.of(
                Component.translatable("dn.energy.desc"),
                Component.literal(menu.getDisplayedEnergyStored() + " / " + menu.getDisplayedEnergyCapacity() + " FE"),
                Component.translatable("dn.charging.desc").append(": ").append(Component.translatable(menu.isChargingEnabledDisplayed() ? "dn.enabled.desc" : "dn.disabled.desc"))
        );
        guiGraphics.renderTooltip(font, tooltip, Optional.empty(), mouseX, mouseY);
    }

    private void drawModeMarkers(GuiGraphics guiGraphics, int slotIndex, int x, int y) {
        guiGraphics.fill(x, y, x + 16, y + 2, extractionColor(slotIndex));
        guiGraphics.fill(x, y + 14, x + 16, y + 16, placementColor(slotIndex));
        if (menu.getDankInventory().isTagMatchingEnabled(slotIndex)) {
            guiGraphics.fill(x + 12, y + 2, x + 16, y + 6, 0xFF39C6DD);
        }
    }

    private boolean isFluidView() {
        return false;
    }

    private void renderFluidSlot(GuiGraphics guiGraphics, int slotIndex, int x, int y) {
        FluidStack fluidStack = menu.getDankInventory().getFluidInSlot(slotIndex);
        if (fluidStack.isEmpty()) {
            return;
        }

        IClientFluidTypeExtensions clientFluid = IClientFluidTypeExtensions.of(fluidStack.getFluid());
        ResourceLocation texture = clientFluid.getStillTexture(fluidStack);
        int tint = clientFluid.getTintColor(fluidStack);
        if (texture == null) {
            guiGraphics.fill(x, y, x + 16, y + 16, tint == 0 ? 0xFF3AA7FF : tint);
        } else {
            TextureAtlasSprite sprite = FluidSpriteCache.getSprite(texture);
            float alpha = ((tint >> 24) & 0xFF) / 255.0F;
            float red = ((tint >> 16) & 0xFF) / 255.0F;
            float green = ((tint >> 8) & 0xFF) / 255.0F;
            float blue = (tint & 0xFF) / 255.0F;
            guiGraphics.blit(x, y, 0, 16, 16, sprite, red, green, blue, alpha <= 0.0F ? 1.0F : alpha);
        }

        guiGraphics.fill(x, y, x + 16, y + 16, 0x33000000);
        String amount = fluidAmountText(fluidStack);
        guiGraphics.drawString(font, amount, x + 16 - font.width(amount), y + 9, 0xFFFFFFFF, true);
    }

    private String fluidAmountText(FluidStack fluidStack) {
        if (fluidStack.isEmpty()) {
            return "";
        }
        if (fluidStack.getAmount() == Integer.MAX_VALUE) {
            return "inf";
        }
        int buckets = fluidStack.getAmount() / 1000;
        return Integer.toString(Math.max(1, buckets));
    }

    private int extractionColor(int slotIndex) {
        return switch (menu.getDankInventory().getExtractionMode(slotIndex)) {
            case KEEP_ALL -> 0xFFB74040;
            case KEEP_1 -> 0xFFCC7A33;
            case KEEP_16 -> 0xFFD6AE3B;
            case KEEP_64 -> 0xFF6193C5;
            case KEEP_NONE -> 0xFF4FA96A;
            case CUSTOM -> 0xFFAF6FDB;
        };
    }

    private int placementColor(int slotIndex) {
        return switch (menu.getDankInventory().getPlacementMode(slotIndex)) {
            case KEEP_ALL -> 0xFF4C5B88;
            case KEEP_1 -> 0xFF4A8A73;
            case KEEP_16 -> 0xFF58A36C;
            case KEEP_64 -> 0xFF7AAE56;
            case KEEP_NONE -> 0xFF93B64E;
        };
    }

    private void renderInfoPanel(GuiGraphics guiGraphics) {
        Slot slot = getContextSlot();
        Rect2i area = getInfoPanelArea();
        int panelX = area.getX();
        int panelWidth = area.getWidth();
        int panelY = infoPanelY();
        guiGraphics.pose().pushPose();
        // Above slot items and their counts (1.20.1 draws slot items near z 258 and counts at z 300).
        guiGraphics.pose().translate(0.0F, 0.0F, GuiDepth.ABOVE_SLOT_ITEMS);
        guiGraphics.blit(INFO_TAB_TEXTURE, panelX, panelY, panelWidth, INFO_TAB_HEIGHT, (float) INFO_TAB_U, (float) INFO_TAB_V, INFO_TAB_WIDTH, INFO_TAB_HEIGHT, 256, 256);
        InfoPanelScroll.fittedText(guiGraphics, font, infoPanelTitle(), panelX + 14, panelY + 12, panelWidth - 22, 0xFFFFFFFF);
        infoTextScale = InfoPanelScroll.textScale(panelWidth, (int) minecraft.getWindow().getGuiScale());
        try {
            infoScroll.draw(guiGraphics, slot == null || !slot.hasItem() ? -1 : slot.index,
                    panelX + INFO_PANEL_PADDING, panelY + 30, panelX + panelWidth - INFO_PANEL_PADDING,
                    panelY + INFO_TAB_HEIGHT - INFO_PANEL_PADDING, y -> renderInfoBody(guiGraphics, slot, panelX, y, panelWidth));
        } finally {
            infoTextScale = 1F;
        }
        guiGraphics.pose().popPose();
    }

    private int renderInfoBody(GuiGraphics guiGraphics, Slot slot, int panelX, int startY, int panelWidth) {
        int textX = panelX + InfoPanelScroll.textInset(panelWidth);
        int lineY = startY;
        int textWidth = InfoPanelScroll.textWidth(panelWidth);

        if (isFluidView()) {
            return renderFluidInfoPanel(guiGraphics, slot, panelX, startY, panelWidth);
        }

        if (slot == null || !slot.hasItem() || !(slot instanceof SlotItemHandler)) {
            lineY = drawWrapped(guiGraphics, Component.translatable("dn.hover_for_details.desc"), textX, lineY, textWidth, 0xFFC9D0DB);
            lineY += 4;
            lineY = drawWrapped(guiGraphics, Component.translatable("dn.alt_click_set.desc"), textX, lineY, textWidth, 0xFF99A5B5);
            lineY = drawWrapped(guiGraphics, Component.translatable("dn.alt_arrow_move.desc"), textX, lineY, textWidth, 0xFF99A5B5);
            lineY = drawWrapped(guiGraphics, Component.translatable("dn.middle_click_custom_extract.desc"), textX, lineY, textWidth, 0xFF99A5B5);
            lineY = drawWrapped(guiGraphics, Component.translatable("dn.ctrl_click_change.desc"), textX, lineY, textWidth, 0xFF99A5B5);
            lineY = drawWrapped(guiGraphics, Component.translatable("dn.p_click_toggle.desc"), textX, lineY, textWidth, 0xFF99A5B5);
            lineY += 4;
            return drawWrapped(guiGraphics, Component.translatable("dn.upgrades_hint.desc"), textX, lineY, textWidth, 0xFF99A5B5);
        }

        int storageSlot = slot.index;
        ItemStack stack = slot.getItem();
        int itemX = textX;
        int itemY = lineY;
        textX += 20;
        int besideIconWidth = Math.max(1, textWidth - 16);
        guiGraphics.renderItem(stack.copyWithCount(1), itemX, lineY);
        lineY = drawWrapped(guiGraphics, Component.translatable("dn.slot.desc").append(" ").append(Integer.toString(storageSlot + 1)), textX, lineY, besideIconWidth, 0xFFE8EDF5);
        lineY = drawWrapped(guiGraphics, stack.getHoverName(), textX, lineY, besideIconWidth, 0xFFFFFFFF);
        lineY = Math.max(lineY, itemY + 16) + 4;
        lineY = drawWrapped(guiGraphics, label("dn.count.desc", countText(stack)), textX - 20, lineY, textWidth, 0xFFE8EDF5);
        lineY = drawWrapped(guiGraphics, label("dn.extract.desc", menu.getDankInventory().getExtractionTooltip(storageSlot)), textX - 20, lineY, textWidth, 0xFFE8EDF5);
        lineY = drawWrapped(guiGraphics, label("dn.place.desc", menu.getDankInventory().getPlacementMode(storageSlot).tooltip()), textX - 20, lineY, textWidth, 0xFFE8EDF5);
        lineY = drawWrapped(guiGraphics, label("dn.tag_matching.desc", tagText(storageSlot)), textX - 20, lineY, textWidth, 0xFFE8EDF5);
        return renderUpgradeSummary(guiGraphics, panelX, startY + INFO_TAB_HEIGHT - 30 - INFO_PANEL_PADDING, lineY, panelWidth);
    }

    private int renderFluidInfoPanel(GuiGraphics guiGraphics, Slot slot, int panelX, int startY, int panelWidth) {
        int slotIndex = slot == null ? menu.getDankInventory().getSelectedSlot() : slot.index;
        FluidStack fluidStack = slotIndex >= 0 && slotIndex < menu.getStorageSlotCount()
                ? menu.getDankInventory().getFluidInSlot(slotIndex)
                : FluidStack.EMPTY;

        int bodyWidth = Math.max(1, panelWidth - (INFO_PANEL_PADDING * 2));
        int lineY = startY;
        lineY = drawWrapped(guiGraphics, Component.translatable("dn.slot.desc").append(" ").append(Integer.toString(Math.max(1, slotIndex + 1))), panelX + INFO_PANEL_PADDING, lineY, bodyWidth, 0xFFE8EDF5);
        if (fluidStack.isEmpty()) {
            lineY = drawWrapped(guiGraphics, Component.translatable("dn.empty.desc"), panelX + INFO_PANEL_PADDING, lineY, bodyWidth, 0xFFFFFFFF);
            lineY += 4;
            return drawWrapped(guiGraphics, Component.translatable("dn.fluid_empty_hint.desc"), panelX + INFO_PANEL_PADDING, lineY, bodyWidth, 0xFF99A5B5);
        }

        lineY = drawWrapped(guiGraphics, fluidStack.getDisplayName(), panelX + INFO_PANEL_PADDING, lineY, bodyWidth, 0xFFFFFFFF);
        lineY += 4;
        lineY = drawWrapped(guiGraphics, label("dn.amount.desc", Component.literal(fluidStack.getAmount() + " mB")), panelX + INFO_PANEL_PADDING, lineY, bodyWidth, 0xFFE8EDF5);
        lineY = drawWrapped(guiGraphics, label("dn.capacity.desc", Component.literal(fluidCapacityText())), panelX + INFO_PANEL_PADDING, lineY, bodyWidth, 0xFFE8EDF5);
        return renderUpgradeSummary(guiGraphics, panelX, startY + INFO_TAB_HEIGHT - 30 - INFO_PANEL_PADDING, lineY, panelWidth);
    }

    private Slot getContextSlot() {
        Slot hovered = getSlotUnderMouse();
        if (hovered != null && hovered.index >= 0 && hovered.index < menu.getStorageSlotCount()) {
            return hovered;
        }

        int selectedSlot = menu.getDankInventory().getSelectedSlot();
        if (selectedSlot >= 0 && selectedSlot < menu.getStorageSlotCount()) {
            return menu.slots.get(selectedSlot);
        }
        return null;
    }

    private Component infoPanelTitle() {
        String key = menu.getDankInventory().isFluidOnly()
                ? "item.deepnullreforged.damp_null_"
                : "item.deepnullreforged.deep_null_";
        return Component.translatable(key + menu.getTier().ordinalId());
    }

    private Component label(String key, Component value) {
        return Component.translatable(key).append(": ").append(value);
    }

    private Component countText(ItemStack stack) {
        if (menu.getDankInventory().supportsLocking() && menu.getDankInventory().isLocked()) {
            return Component.translatable("dn.infinite.desc");
        }
        return Component.literal(DeepNullConfig.showFullDeepNullCounts()
                ? DeepNullCountFormatter.formatExact(stack.getCount())
                : DeepNullCountFormatter.formatCompact(stack.getCount()));
    }

    private Component tagText(int slotIndex) {
        if (!DeepNullConfig.isTagMatchingEnabled()) {
            return Component.translatable("dn.disabled_by_config.desc");
        }
        if (!menu.getDankInventory().supportsTagMatching(slotIndex)) {
            return Component.translatable("dn.not_oredicted.desc");
        }
        return Component.translatable(menu.getDankInventory().isTagMatchingEnabled(slotIndex) ? "dn.enabled.desc" : "dn.disabled.desc");
    }

    private boolean isStorageItemSlot(Slot slot) {
        return slot instanceof SlotItemHandler && slot.index >= 0 && slot.index < menu.getStorageSlotCount();
    }

    private String compactSlotCountText(ItemStack stack) {
        if (menu.getDankInventory().supportsLocking() && menu.getDankInventory().isLocked()) {
            return "inf";
        }
        return DeepNullConfig.showFullDeepNullCounts()
                ? DeepNullCountFormatter.formatExact(stack.getCount())
                : DeepNullCountFormatter.formatCompact(stack.getCount());
    }

    private void renderStorageCountOverlay(GuiGraphics guiGraphics, Slot slot, String overlay) {
        if (customExtractionBox != null && customExtractionBox.visible) {
            Rect2i popup = customExtractionPopupBounds();
            Rect2i slotRect = new Rect2i(leftPos + slot.x, topPos + slot.y, 16, 16);
            if (intersects(popup, slotRect)) {
                return;
            }
        }
        float scale = overlay.length() <= 3 ? 0.75F : 0.6F;
        int textWidth = font.width(overlay);
        int drawX = slot.x + 16 - Math.round(textWidth * scale) - 1;
        int drawY = slot.y + 16 - Math.round(font.lineHeight * scale);
        guiGraphics.pose().pushPose();
        // Same depth as vanilla 1.20.1 slot counts, so the count draws over the item model.
        guiGraphics.pose().translate(0.0F, 0.0F, GuiDepth.SLOT_ITEM_COUNT);
        guiGraphics.pose().translate(drawX, drawY, 0.0F);
        guiGraphics.pose().scale(scale, scale, 1.0F);
        guiGraphics.drawString(font, overlay, 0, 0, 0xFFFFFFFF, true);
        guiGraphics.pose().popPose();
    }

    private Component trim(Component component, int maxWidth) {
        return Component.literal(font.plainSubstrByWidth(component.getString(), maxWidth));
    }

    private Component lockLabel() {
        return Component.translatable(menu.getDankInventory().isLocked() ? "dn.unlock.desc" : "dn.lock.desc");
    }

    private Component chargingLabel() {
        return Component.translatable(menu.isChargingEnabledDisplayed() ? "dn.charging_on.desc" : "dn.charging_off.desc");
    }

    private Component transferLockLabel() {
        return Component.translatable("dn.item_output_mode.desc")
                .append(": ")
                .append(Component.translatable(menu.getDankInventory().getTransferOutputMode().translationKey()));
    }

    public dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode toggleTransferOutputMode() {
        var next = menu.getDankInventory().cycleTransferOutputMode();
        PacketDistributor.sendToServer(new DeepNullPayloads.MenuTransferModePayload(next.ordinal()));
        return next;
    }

    public dev.deepdaddyttv.deepnullreforged.inventory.TransferDirectionMode toggleTransferDirectionMode() {
        var next = menu.getDankInventory().cycleTransferDirectionMode();
        PacketDistributor.sendToServer(new DeepNullPayloads.MenuTransferDirectionPayload(next.ordinal()));
        return next;
    }

    private int drawWrapped(GuiGraphics guiGraphics, Component component, int x, int y, int maxWidth, int color) {
        return InfoPanelScroll.drawWrapped(guiGraphics, font, component, x, y, maxWidth, color, INFO_PANEL_LINE_HEIGHT, infoTextScale);
    }

    private void renderStorageTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (!isFluidView()) {
            return;
        }

        Slot hovered = getSlotUnderMouse();
        if (!(hovered instanceof DeepNullMenu.FluidStorageSlot) || hovered.index < 0 || hovered.index >= menu.getStorageSlotCount()) {
            return;
        }

        FluidStack fluidStack = menu.getDankInventory().getFluidInSlot(hovered.index);
        if (fluidStack.isEmpty()) {
            guiGraphics.renderTooltip(
                    font,
                    List.of(
                            Component.translatable("dn.slot.desc").append(" ").append(Integer.toString(hovered.index + 1)),
                            Component.translatable("dn.empty.desc"),
                            Component.translatable("dn.capacity.desc").append(": ").append(Component.literal(fluidCapacityText()))
                    ),
                    java.util.Optional.empty(),
                    mouseX,
                    mouseY
            );
            return;
        }

        guiGraphics.renderTooltip(
                font,
                List.of(
                        fluidStack.getDisplayName(),
                        Component.translatable("dn.slot.desc").append(" ").append(Integer.toString(hovered.index + 1)),
                        Component.translatable("dn.amount.desc").append(": ").append(Component.literal(fluidStack.getAmount() + " mB")),
                        Component.translatable("dn.capacity.desc").append(": ").append(Component.literal(fluidCapacityText()))
                ),
                java.util.Optional.empty(),
                mouseX,
                mouseY
        );
    }

    private void renderOutputModeButtonTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int x = leftPos + baseImageWidth - 1;
        if (!isWithin(mouseX, mouseY, x, topPos + 59, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT)) {
            return;
        }
        guiGraphics.renderTooltip(font, transferLockLabel(), mouseX, mouseY);
    }

    private int renderUpgradeSummary(GuiGraphics guiGraphics, int panelX, int footerBottom, int textBottom, int panelWidth) {
        List<DeepNullUpgradeType> installed = new ArrayList<>();
        for (DeepNullUpgradeType type : DeepNullUpgradeType.values()) {
            if (menu.hasUpgrade(type)) {
                installed.add(type);
            }
        }
        if (installed.isEmpty()) {
            return textBottom;
        }

        int innerLeft = panelX + INFO_PANEL_PADDING;
        int innerWidth = panelWidth - (INFO_PANEL_PADDING * 2);
        int perRow = Math.max(1, (innerWidth + INFO_UPGRADE_ICON_GAP) / (INFO_UPGRADE_ICON_SIZE + INFO_UPGRADE_ICON_GAP));
        int rows = (installed.size() + perRow - 1) / perRow;
        int height = rows * INFO_UPGRADE_ICON_SIZE + (rows - 1) * INFO_UPGRADE_ICON_GAP;
        int startY = Math.max(textBottom + 3, footerBottom - height);

        for (int index = 0; index < installed.size(); index++) {
            int row = index / perRow;
            int column = index % perRow;
            int x = innerLeft + column * (INFO_UPGRADE_ICON_SIZE + INFO_UPGRADE_ICON_GAP);
            int y = startY + row * (INFO_UPGRADE_ICON_SIZE + INFO_UPGRADE_ICON_GAP);
            guiGraphics.renderItem(upgradeIcon(installed.get(index)), x, y);
        }
        return startY + height;
    }

    private ItemStack upgradeIcon(DeepNullUpgradeType type) {
        return switch (type) {
            case FILTER -> new ItemStack(ModItems.FILTER_UPGRADE.get());
            case FLUID -> new ItemStack(ModItems.FLUID_UPGRADE.get());
            case ENERGY -> new ItemStack(ModItems.ENERGY_UPGRADE.get());
            case DEEP_ENERGY -> new ItemStack(ModItems.DEEP_ENERGY_UPGRADE.get());
            case AUTO_FEEDING -> new ItemStack(ModItems.AUTO_FEEDING_UPGRADE.get());
            case AUTO_SMELTING -> new ItemStack(ModItems.AUTO_SMELTING_UPGRADE.get());
            case BASIC_COMPRESSION -> new ItemStack(ModItems.BASIC_COMPRESSION_UPGRADE.get());
            case ADVANCED_COMPRESSION -> new ItemStack(ModItems.ADVANCED_COMPRESSION_UPGRADE.get());
            case STONEWORKS -> new ItemStack(ModItems.STONEWORKS_UPGRADE.get());
            case STONE_GENERATOR -> new ItemStack(ModItems.STONE_GENERATOR_UPGRADE.get());
            case OBSIDIAN_GENERATOR -> new ItemStack(ModItems.OBSIDIAN_GENERATOR_UPGRADE.get());
            case SPONGE -> new ItemStack(ModItems.SPONGE_UPGRADE.get());
            case GAS -> new ItemStack(ModItems.GAS_UPGRADE.get());
            case ENDER -> new ItemStack(ModItems.ENDER_UPGRADE.get());
        };
    }

    private ResourceLocation integratedEnergyTexture() {
        return switch (menu.getTier()) {
            case DIAMOND -> DeepNullReforged.id("textures/gui/deepnullscreen4_energy.png");
            case EMERALD -> DeepNullReforged.id("textures/gui/deepnullscreen5_energy.png");
            case CREATIVE -> DeepNullReforged.id("textures/gui/deepnullscreen6_energy.png");
            default -> menu.getTier().guiTexture();
        };
    }

    private ResourceLocation integratedEnergyFillTexture() {
        return switch (menu.getTier()) {
            case DIAMOND -> DeepNullReforged.id("textures/gui/deepnullscreen4_energy_fill.png");
            case EMERALD -> DeepNullReforged.id("textures/gui/deepnullscreen5_energy_fill.png");
            case CREATIVE -> DeepNullReforged.id("textures/gui/deepnullscreen6_energy_fill.png");
            default -> DeepNullReforged.id("textures/gui/deepnullscreen4_energy_fill.png");
        };
    }

    private void renderIconButtons(GuiGraphics guiGraphics) {
        int x = leftPos + baseImageWidth - 1;
        renderIconButton(guiGraphics, INFO_BUTTON_TEXTURE, x, topPos + 38, INFO_BUTTON_V);
        renderIconButton(guiGraphics, menu.getDankInventory().isTransferLocked() ? LOCK_BUTTON_ON_TEXTURE : LOCK_BUTTON_OFF_TEXTURE, x, topPos + 59, LOCK_BUTTON_V);
        renderIconButton(guiGraphics, UPGRADE_BUTTON_TEXTURE, x, topPos + 80, UPGRADE_BUTTON_V);
        if (menu.hasEnergyUpgrade()) {
            renderIconButton(
                    guiGraphics,
                    menu.isChargingEnabledDisplayed() ? CHARGING_BUTTON_ON_TEXTURE : CHARGING_BUTTON_OFF_TEXTURE,
                    x,
                    topPos + 101,
                    CHARGING_BUTTON_V
            );
        }
        if (menu.hasUpgrade(DeepNullUpgradeType.STONEWORKS)) {
            renderIconButton(guiGraphics, STONEWORKS_BUTTON_TEXTURE, x, stoneworksButtonY(), STONEWORKS_BUTTON_V);
        }
    }

    private void renderIconButton(GuiGraphics guiGraphics, ResourceLocation texture, int x, int y, int v) {
        guiGraphics.blit(texture, x, y, TAB_BUTTON_U, v, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT, 256, 256);
    }

    private boolean handleIconButtonClick(double mouseX, double mouseY, int button) {
        if (!ClientModEvents.isPrimaryGuiButton(button)) {
            return false;
        }
        int x = leftPos + baseImageWidth - 1;
        if (isWithin(mouseX, mouseY, x, topPos + 38, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT)) {
            infoPanelOpen = !infoPanelOpen;
            infoScroll.reset();
            if (infoPanelOpen) {
                stoneworksPanelOpen = false;
            }
            return true;
        }
        if (isWithin(mouseX, mouseY, x, topPos + 59, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT)) {
            toggleTransferOutputMode();
            return true;
        }
        if (isWithin(mouseX, mouseY, x, topPos + 80, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT)) {
            PacketDistributor.sendToServer(new DeepNullPayloads.OpenMenuViewPayload(DeepNullMenu.ViewMode.UPGRADES.ordinal()));
            return true;
        }
        if (menu.hasEnergyUpgrade() && isWithin(mouseX, mouseY, x, topPos + 101, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT)) {
            boolean next = !menu.isChargingEnabledDisplayed();
            menu.getDankInventory().setChargingEnabled(next);
            PacketDistributor.sendToServer(new DeepNullPayloads.MenuChargingPayload(next));
            return true;
        }
        if (menu.hasUpgrade(DeepNullUpgradeType.STONEWORKS) && isWithin(mouseX, mouseY, x, stoneworksButtonY(), TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT)) {
            stoneworksPanelOpen = !stoneworksPanelOpen;
            if (stoneworksPanelOpen) {
                infoPanelOpen = false;
                syncStoneworksAmountBox();
            } else if (stoneworksAmountBox != null) {
                stoneworksAmountBox.setFocused(false);
            }
            updateStoneworksAmountBox();
            return true;
        }
        return false;
    }

    private static boolean isWithin(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    public Rect2i getInfoPanelArea() {
        if (!infoPanelOpen && !stoneworksPanelOpen) {
            return null;
        }
        if (infoPanelOpen) return InfoPanelScroll.bounds(width, leftPos, baseImageWidth, infoPanelY(), INFO_TAB_WIDTH, INFO_TAB_HEIGHT, TAB_BUTTON_WIDTH);
        return new Rect2i(infoPanelX(), infoPanelY(), INFO_TAB_WIDTH, INFO_TAB_HEIGHT);
    }

    public Rect2i getShortcutRailArea() {
        return shortcutController.railArea(leftPos, topPos, baseImageWidth, imageHeight, SHORTCUT_ACTIONS, getInfoPanelArea());
    }

    private double scaledMouseX() {
        return minecraft.mouseHandler.xpos() * minecraft.getWindow().getGuiScaledWidth() / minecraft.getWindow().getScreenWidth();
    }

    private double scaledMouseY() {
        return minecraft.mouseHandler.ypos() * minecraft.getWindow().getGuiScaledHeight() / minecraft.getWindow().getScreenHeight();
    }

    private int infoPanelX() {
        int rightSide = leftPos + baseImageWidth + TAB_BUTTON_WIDTH + 4;
        if (rightSide + INFO_TAB_WIDTH <= width - 4) {
            return rightSide;
        }
        return Math.max(4, leftPos - INFO_TAB_WIDTH - TAB_BUTTON_WIDTH - 4);
    }

    private int infoPanelY() {
        return topPos + 4;
    }

    private int stoneworksButtonY() {
        return topPos + (menu.hasEnergyUpgrade() ? 122 : 101);
    }

    /** The column of side tabs (Info, Output mode, Upgrades, Charging, Stoneworks) on the screen's right edge. */
    public Rect2i getSideTabArea() {
        int bottom = topPos + 80 + TAB_BUTTON_HEIGHT;
        if (menu.hasEnergyUpgrade()) {
            bottom = topPos + 101 + TAB_BUTTON_HEIGHT;
        }
        if (menu.hasUpgrade(DeepNullUpgradeType.STONEWORKS)) {
            bottom = stoneworksButtonY() + TAB_BUTTON_HEIGHT;
        }
        return new Rect2i(leftPos + baseImageWidth - 1, topPos + 38, TAB_BUTTON_WIDTH, bottom - (topPos + 38));
    }

    private void renderStoneworksPanel(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        int panelX = infoPanelX();
        int panelY = infoPanelY();
        int textX = panelX + 14;

        guiGraphics.blit(INFO_TAB_TEXTURE, panelX, panelY, INFO_TAB_U, INFO_TAB_V, INFO_TAB_WIDTH, INFO_TAB_HEIGHT, 256, 256);
        InfoPanelScroll.fittedText(guiGraphics, font, Component.translatable("upgrade.stoneworks_upgrade.installed"), textX, panelY + 12, INFO_TAB_WIDTH - 24, 0xFFFFFFFF);
        guiGraphics.drawString(font, Component.translatable("dn.stoneworks_amount.desc"), textX, panelY + 30, 0xFFC9D0DB, false);
        renderStoneworksAmountEditor(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.drawString(font, Component.translatable("dn.stoneworks_outputs.desc"), textX, panelY + 64, 0xFFC9D0DB, false);
        List<StoneworksMaterial> materials = menu.getVisibleStoneworksMaterials();
        int startX = textX;
        int startY = panelY + STONEWORKS_GRID_START_Y;
        for (int index = 0; index < materials.size(); index++) {
            StoneworksMaterial material = materials.get(index);
            int x = startX + (index % STONEWORKS_GRID_COLUMNS) * STONEWORKS_GRID_SPACING;
            int y = startY + (index / STONEWORKS_GRID_COLUMNS) * STONEWORKS_GRID_SPACING;
            ItemStack displayStack = menu.getStoneworksDisplayStack(material);
            if (!displayStack.isEmpty()) {
                guiGraphics.renderItem(displayStack, x, y);
            }
            if (menu.isStoneworksMonitoring(material)) {
                guiGraphics.renderOutline(x - 1, y - 1, 18, 18, 0xFFE7F2FF);
            } else {
                guiGraphics.fill(x, y, x + 16, y + 16, 0xAA000000);
            }
        }
    }

    private void renderStoneworksTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        StoneworksMaterial material = stoneworksMaterialAt(mouseX, mouseY);
        if (material == null) {
            return;
        }

        ItemStack displayStack = menu.getStoneworksDisplayStack(material);
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(displayStack.isEmpty() ? Component.literal(material.name()) : displayStack.getHoverName());
        tooltip.add(Component.translatable(menu.isStoneworksMonitoring(material) ? "dn.monitoring_on.desc" : "dn.monitoring_off.desc"));
        guiGraphics.renderTooltip(font, tooltip, Optional.empty(), mouseX, mouseY);
    }

    private StoneworksMaterial stoneworksMaterialAt(double mouseX, double mouseY) {
        if (!stoneworksPanelOpen) {
            return null;
        }

        int panelX = infoPanelX();
        int panelY = infoPanelY();
        int startX = panelX + 14;
        int startY = panelY + STONEWORKS_GRID_START_Y;
        List<StoneworksMaterial> materials = menu.getVisibleStoneworksMaterials();
        for (int index = 0; index < materials.size(); index++) {
            int x = startX + (index % STONEWORKS_GRID_COLUMNS) * STONEWORKS_GRID_SPACING;
            int y = startY + (index / STONEWORKS_GRID_COLUMNS) * STONEWORKS_GRID_SPACING;
            if (isWithin(mouseX, mouseY, x, y, 16, 16)) {
                return materials.get(index);
            }
        }
        return null;
    }

    private void updateStoneworksAmountBox() {
        if (stoneworksAmountBox == null) {
            return;
        }
        stoneworksAmountBox.visible = stoneworksPanelOpen && menu.hasUpgrade(DeepNullUpgradeType.STONEWORKS);
        stoneworksAmountBox.active = stoneworksAmountBox.visible;
        Rect2i bounds = stoneworksDialogBounds();
        stoneworksAmountBox.setX(bounds.getX() + DIALOGUE_TEXT_PADDING_X);
        stoneworksAmountBox.setY(bounds.getY() + DIALOGUE_TEXT_PADDING_Y + 3);
        if (!stoneworksAmountBox.visible) {
            stoneworksAmountBox.setFocused(false);
            return;
        }
        if (!stoneworksAmountBox.isFocused() && stoneworksAmountBox.getValue().isEmpty()) {
            syncStoneworksAmountBox();
        }
    }

    private void syncStoneworksAmountBox() {
        if (stoneworksAmountBox == null) {
            return;
        }
        String value = Integer.toString(menu.getStoneworksTargetStacks());
        if (!value.equals(stoneworksAmountBox.getValue())) {
            stoneworksAmountBox.setValue(value);
        }
    }

    private void onStoneworksAmountChanged(String value) {
        if (stoneworksAmountBox == null || !stoneworksPanelOpen || value.isEmpty()) {
            return;
        }
        int parsed;
        try {
            parsed = Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return;
        }
        if (menu.setStoneworksTargetStacks(parsed)) {
            PacketDistributor.sendToServer(new DeepNullPayloads.MenuStoneworksAmountPayload(parsed));
        }
    }

    private void openCustomExtractionEditor(int slot, int mouseX, int mouseY, boolean applyAll) {
        if (customExtractionBox == null || slot < 0 || slot >= menu.getStorageSlotCount()) {
            return;
        }
        ItemStack stack = menu.getDankInventory().getStackInSlot(slot);
        if (stack.isEmpty()) {
            return;
        }
        closeCustomExtractionEditor(true);
        customExtractionSlot = slot;
        customExtractionAnchorX = mouseX;
        customExtractionAnchorY = mouseY;
        customExtractionApplyAll = applyAll;
        activeExtractionEditId = nextExtractionEditId++;
        extractionEditReady = false;
        extractionSliderDragging = false;
        updateCustomExtractionBox();
        customExtractionBox.visible = true;
        customExtractionBox.active = false;
        customExtractionBox.setFocused(true);
        if (stoneworksAmountBox != null) {
            stoneworksAmountBox.setFocused(false);
        }
        PacketDistributor.sendToServer(new DeepNullPayloads.ExtractionEditBeginPayload(
                menu.containerId,
                activeExtractionEditId,
                slot,
                applyAll
        ));
    }

    /**
     * Switches Apply All by reopening the edit with the other scope. A limit already picked is undone in the old
     * scope and set again in the new one, so switching never leaves other slots changed.
     */
    private void toggleCustomExtractionApplyAll() {
        int slot = customExtractionSlot;
        int anchorX = customExtractionAnchorX;
        int anchorY = customExtractionAnchorY;
        int amount = parseCustomExtractionAmount();
        ItemExtractionMode mode = customExtractionMode;
        boolean changed = mode != customExtractionInitialMode || amount != customExtractionInitialValue;
        if (changed) {
            PacketDistributor.sendToServer(new DeepNullPayloads.ExtractionEditUndoPayload(menu.containerId, activeExtractionEditId));
        }
        openCustomExtractionEditor(slot, anchorX, anchorY, !customExtractionApplyAll);
        if (changed && customExtractionSlot == slot) {
            pendingExtractionCarry = new ExtractionCarry(mode, amount);
        }
    }

    private void closeCustomExtractionEditor(boolean retainChanges) {
        if (customExtractionBox == null) {
            return;
        }
        if (activeExtractionEditId != Long.MIN_VALUE) {
            PacketDistributor.sendToServer(new DeepNullPayloads.ExtractionEditInvalidatePayload(
                    menu.containerId,
                    activeExtractionEditId
            ));
        }
        customExtractionSlot = -1;
        customExtractionAnchorX = 0;
        customExtractionAnchorY = 0;
        customExtractionInitialValue = 0;
        customExtractionInitialMode = ItemExtractionMode.KEEP_NONE;
        customExtractionMode = ItemExtractionMode.KEEP_NONE;
        customExtractionApplyAll = false;
        pendingExtractionCarry = null;
        activeExtractionEditId = Long.MIN_VALUE;
        extractionEditReady = false;
        extractionSliderDragging = false;
        customExtractionBox.setFocused(false);
        customExtractionBox.visible = false;
        customExtractionBox.active = false;
    }

    private void updateCustomExtractionBox() {
        if (customExtractionBox == null) {
            return;
        }
        if (customExtractionSlot < 0 || customExtractionSlot >= menu.getStorageSlotCount()) {
            customExtractionBox.visible = false;
            customExtractionBox.active = false;
            return;
        }
        ItemStack stack = menu.getDankInventory().getStackInSlot(customExtractionSlot);
        if (stack.isEmpty()) {
            closeCustomExtractionEditor(false);
            return;
        }
        Rect2i bounds = customExtractionDialogBounds();
        customExtractionBox.setX(bounds.getX() + EXTRACT_FIELD_INSET);
        customExtractionBox.setY(bounds.getY() + (bounds.getHeight() - font.lineHeight) / 2);
        customExtractionBox.visible = true;
        customExtractionBox.active = extractionEditReady;
    }

    private void renderStoneworksAmountEditor(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (stoneworksAmountBox == null || !stoneworksAmountBox.visible) {
            return;
        }
        Rect2i bounds = stoneworksDialogBounds();
        renderDialogue(guiGraphics, bounds, stoneworksAmountBox.isFocused());
        renderStepButton(guiGraphics, stoneworksMinusButtonBounds(), MINUS_BUTTON_TEXTURE, MINUS_BUTTON_U, MINUS_BUTTON_V);
        renderStepButton(guiGraphics, stoneworksPlusButtonBounds(), PLUS_BUTTON_TEXTURE, PLUS_BUTTON_U, PLUS_BUTTON_V);
        stoneworksAmountBox.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderCustomExtractionEditor(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (customExtractionBox == null || !customExtractionBox.visible) {
            return;
        }
        guiGraphics.pose().pushPose();
        // Above slot items and their counts (1.20.1 draws slot items near z 258 and counts at z 300).
        guiGraphics.pose().translate(0.0F, 0.0F, GuiDepth.ABOVE_SLOT_ITEMS);
        Rect2i popup = customExtractionPopupBounds();
        Rect2i dialog = customExtractionDialogBounds();
        guiGraphics.fill(popup.getX(), popup.getY(), popup.getX() + popup.getWidth(), popup.getY() + popup.getHeight(), 0xF0121820);
        guiGraphics.renderOutline(popup.getX(), popup.getY(), popup.getWidth(), popup.getHeight(), selectedPaletteColor(0xFF));
        Component heading = Component.translatable("dn.custom_extract_limit.desc");
        guiGraphics.drawString(font, heading, popup.getX() + 8, popup.getY() + 6, 0xFFFFFFFF, false);
        // Apply All sits on the heading row as a toggle, so it can be found without knowing Ctrl+Middle-click.
        Rect2i applyAllBounds = customExtractionApplyAllBounds();
        guiGraphics.fill(applyAllBounds.getX(), applyAllBounds.getY(), applyAllBounds.getX() + applyAllBounds.getWidth(),
                applyAllBounds.getY() + applyAllBounds.getHeight(), customExtractionApplyAll ? 0xFF2C4A6B : 0xFF1B222A);
        guiGraphics.renderOutline(applyAllBounds.getX(), applyAllBounds.getY(), applyAllBounds.getWidth(), applyAllBounds.getHeight(),
                customExtractionApplyAll ? 0xFF9EC7FF : EXTRACT_TRACK_COLOR);
        InfoPanelScroll.fittedText(guiGraphics, font, Component.translatable("dn.apply_all.desc"), applyAllBounds.getX() + 4,
                applyAllBounds.getY() + 2, applyAllBounds.getWidth() - 8, customExtractionApplyAll ? 0xFF9EC7FF : 0xFF8A97A5);
        Component modeLabel = customExtractionMode.tooltip(parseCustomExtractionAmount());
        InfoPanelScroll.fittedText(guiGraphics, font, modeLabel, popup.getX() + 8, popup.getY() + 17, popup.getWidth() - 32, 0xFFBAC6D4);

        Rect2i slider = customExtractionSliderBounds();
        int centerY = slider.getY() + slider.getHeight() / 2;
        guiGraphics.fill(slider.getX(), centerY - 1, slider.getX() + slider.getWidth(), centerY + 1, EXTRACT_TRACK_COLOR);
        for (int index = 0; index < NullExtractionPresets.stopCount(); index++) {
            int x = extractionStopX(slider, index);
            guiGraphics.fill(x - 2, centerY - 2, x + 3, centerY + 3, 0xFF718292);
        }
        int selectedIndex = NullExtractionPresets.indexOf(customExtractionMode, parseCustomExtractionAmount());
        int selectedX = extractionStopX(slider, selectedIndex);
        guiGraphics.fill(selectedX - 3, centerY - 3, selectedX + 4, centerY + 4, selectedPaletteColor(0xFF));
        guiGraphics.drawString(font, Component.literal("\uD83D\uDD12"), extractionStopX(slider, NullExtractionPresets.stopCount() - 1) - 3, slider.getY() - 10, 0xFFFFFFFF, false);

        guiGraphics.fill(dialog.getX(), dialog.getY(), dialog.getX() + dialog.getWidth(), dialog.getY() + dialog.getHeight(), 0xFF1B222A);
        guiGraphics.renderOutline(dialog.getX(), dialog.getY(), dialog.getWidth(), dialog.getHeight(),
                extractionEditReady && customExtractionBox.isFocused() ? selectedPaletteColor(0xFF) : EXTRACT_TRACK_COLOR);
        drawEditorButton(guiGraphics, customExtractionUndoButtonBounds(), Component.translatable("dn.undo.desc"), extractionEditReady);
        drawEditorButton(guiGraphics, customExtractionApplyButtonBounds(), Component.translatable("dn.apply.desc"), extractionEditReady);
        customExtractionBox.render(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.pose().popPose();
        if (isWithin(applyAllBounds, mouseX, mouseY)) {
            guiGraphics.renderTooltip(font, font.split(Component.translatable("dn.apply_all.tooltip"), 180), mouseX, mouseY);
        }
    }

    private void drawEditorButton(GuiGraphics guiGraphics, Rect2i bounds, Component label, boolean active) {
        int fill = active ? 0xFF283746 : 0xFF1B222A;
        int color = active ? 0xFFFFFFFF : 0xFF71808F;
        guiGraphics.fill(bounds.getX(), bounds.getY(), bounds.getX() + bounds.getWidth(), bounds.getY() + bounds.getHeight(), fill);
        guiGraphics.renderOutline(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight(), active ? 0xFF718BA3 : 0xFF3C4854);
        guiGraphics.drawString(font, label, bounds.getX() + (bounds.getWidth() - font.width(label)) / 2, bounds.getY() + 2, color, false);
    }

    private void renderDialogue(GuiGraphics guiGraphics, Rect2i bounds, boolean active) {
        ResourceLocation texture = active ? DIALOGUE_ACTIVE_TEXTURE : DIALOGUE_INACTIVE_TEXTURE;
        int u = active ? DIALOGUE_ACTIVE_U : DIALOGUE_INACTIVE_U;
        int v = active ? DIALOGUE_ACTIVE_V : DIALOGUE_INACTIVE_V;
        guiGraphics.blit(texture, bounds.getX(), bounds.getY(), u, v, DIALOGUE_WIDTH, DIALOGUE_HEIGHT, DIALOGUE_TEXTURE_SIZE, DIALOGUE_TEXTURE_SIZE);
    }

    private void renderStepButton(GuiGraphics guiGraphics, Rect2i bounds, ResourceLocation texture, int u, int v) {
        guiGraphics.blit(texture, bounds.getX(), bounds.getY(), u, v, STEP_BUTTON_SIZE, STEP_BUTTON_SIZE, STEP_BUTTON_TEXTURE_SIZE, STEP_BUTTON_TEXTURE_SIZE);
    }

    private boolean handleStoneworksAmountClick(double mouseX, double mouseY, int button) {
        if (!ClientModEvents.isPrimaryGuiButton(button) || stoneworksAmountBox == null || !stoneworksAmountBox.visible) {
            return false;
        }
        if (isWithin(stoneworksMinusButtonBounds(), mouseX, mouseY)) {
            adjustStoneworksAmount(-stoneworksDialogStep());
            stoneworksAmountBox.setFocused(true);
            return true;
        }
        if (isWithin(stoneworksPlusButtonBounds(), mouseX, mouseY)) {
            adjustStoneworksAmount(stoneworksDialogStep());
            stoneworksAmountBox.setFocused(true);
            return true;
        }
        if (isWithin(stoneworksDialogBounds(), mouseX, mouseY)) {
            stoneworksAmountBox.setFocused(true);
            if (isWithin(mouseX, mouseY, stoneworksAmountBox.getX(), stoneworksAmountBox.getY(), stoneworksAmountBox.getWidth(), stoneworksAmountBox.getHeight())) {
                stoneworksAmountBox.mouseClicked(mouseX, mouseY, button);
            }
            return true;
        }
        // A click anywhere else lets go of the box, so keys work on the screen again.
        stoneworksAmountBox.setFocused(false);
        return false;
    }

    private boolean handleCustomExtractionEditorClick(double mouseX, double mouseY, int button) {
        if (!ClientModEvents.isPrimaryGuiButton(button) || customExtractionBox == null || !customExtractionBox.visible) {
            return false;
        }
        if (isWithin(customExtractionApplyAllBounds(), mouseX, mouseY)) {
            if (extractionEditReady) {
                toggleCustomExtractionApplyAll();
            }
            return true;
        }
        if (isWithin(customExtractionApplyButtonBounds(), mouseX, mouseY)) {
            closeCustomExtractionEditor(true);
            return true;
        }
        if (isWithin(customExtractionUndoButtonBounds(), mouseX, mouseY)) {
            if (extractionEditReady) {
                PacketDistributor.sendToServer(new DeepNullPayloads.ExtractionEditUndoPayload(menu.containerId, activeExtractionEditId));
            }
            return true;
        }
        if (isWithin(customExtractionSliderBounds(), mouseX, mouseY)) {
            if (extractionEditReady) {
                extractionSliderDragging = true;
                customExtractionBox.setFocused(false);
                setExtractionSliderFromMouse(mouseX);
            }
            return true;
        }
        if (isWithin(customExtractionDialogBounds(), mouseX, mouseY)) {
            customExtractionBox.setFocused(true);
            if (isWithin(mouseX, mouseY, customExtractionBox.getX(), customExtractionBox.getY(), customExtractionBox.getWidth(), customExtractionBox.getHeight())) {
                customExtractionBox.mouseClicked(mouseX, mouseY, button);
            }
            return true;
        }
        return false;
    }

    private void adjustStoneworksAmount(int delta) {
        int current = parseNumericBox(stoneworksAmountBox, menu.getStoneworksTargetStacks());
        long unclamped = (long) current + delta;
        int next = (int) Math.max(0L, Math.min((long) Integer.MAX_VALUE, unclamped));
        if (next != current) {
            stoneworksAmountBox.setValue(Integer.toString(next));
        }
    }

    private int parseNumericBox(EditBox box, int fallback) {
        if (box == null || box.getValue().isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(box.getValue());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private int parseCustomExtractionAmount() {
        if (customExtractionSlot < 0 || customExtractionSlot >= menu.getStorageSlotCount()) {
            return 0;
        }
        return parseNumericBox(customExtractionBox, customExtractionInitialValue);
    }

    private void onCustomExtractionAmountChanged(String value) {
        if (suppressExtractionResponder || !extractionEditReady || value.isEmpty()
                || customExtractionSlot < 0 || customExtractionSlot >= menu.getStorageSlotCount()) {
            return;
        }
        // A click in the field fires the responder with unchanged text; only real edits count.
        if (!extractionBoxEdits.accept(value)) {
            return;
        }
        int parsed;
        try {
            parsed = Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return;
        }
        int capacity = menu.getDankInventory().getSlotLimit(customExtractionSlot);
        int amount = Math.max(0, Math.min(capacity, parsed));
        if (amount != parsed) {
            setCustomExtractionBoxValue(amount);
        }
        customExtractionMode = NullExtractionPresets.modeForTypedAmount(amount);
        sendExtractionSetting(customExtractionMode, amount);
    }

    private void setExtractionSliderFromMouse(double mouseX) {
        Rect2i bounds = customExtractionSliderBounds();
        double progress = bounds.getWidth() <= 1
                ? 0.0D
                : (mouseX - bounds.getX()) / (double) bounds.getWidth();
        int index = (int) Math.round(progress * (NullExtractionPresets.stopCount() - 1));
        setExtractionPreset(index);
    }

    private void setExtractionPreset(int index) {
        if (!extractionEditReady || customExtractionSlot < 0 || customExtractionSlot >= menu.getStorageSlotCount()) {
            return;
        }
        int clamped = Math.max(0, Math.min(NullExtractionPresets.stopCount() - 1, index));
        ItemExtractionMode mode = NullExtractionPresets.modeAt(clamped);
        int amount = NullExtractionPresets.amountFor(mode, menu.getDankInventory().getSlotLimit(customExtractionSlot));
        customExtractionMode = mode;
        setCustomExtractionBoxValue(amount);
        sendExtractionSetting(mode, amount);
    }

    private void sendExtractionSetting(ItemExtractionMode mode, int amount) {
        if (!extractionEditReady || activeExtractionEditId == Long.MIN_VALUE) {
            return;
        }
        PacketDistributor.sendToServer(new DeepNullPayloads.ExtractionEditSetPayload(
                menu.containerId,
                activeExtractionEditId,
                mode.protocolId(),
                amount
        ));
    }

    private void setCustomExtractionBoxValue(int amount) {
        if (customExtractionBox == null) {
            return;
        }
        String value = Integer.toString(Math.max(0, amount));
        extractionBoxEdits.shown(value);
        if (value.equals(customExtractionBox.getValue())) {
            return;
        }
        suppressExtractionResponder = true;
        customExtractionBox.setValue(value);
        suppressExtractionResponder = false;
    }

    private static int extractionStopX(Rect2i slider, int index) {
        return slider.getX() + Math.round((slider.getWidth() - 1) * (index / (float) (NullExtractionPresets.stopCount() - 1)));
    }

    private int selectedPaletteColor(int alpha) {
        int rgb = switch (menu.getTier()) {
            case REDSTONE -> 0xD44848;
            case LAPIS -> 0x4878D4;
            case IRON -> 0xD8DCE5;
            case GOLD -> 0xE7B623;
            case DIAMOND -> 0x42C8D8;
            case EMERALD -> 0x3ED47A;
            case CREATIVE -> 0xC767E8;
        };
        return (alpha << 24) | rgb;
    }

    boolean captureTertiaryClick(double mouseX, double mouseY) {
        tertiaryClickCaptured = !isFluidView() && handleStorageTertiary(mouseX, mouseY);
        return tertiaryClickCaptured;
    }

    private boolean handleStorageTertiary(double mouseX, double mouseY) {
        if (customExtractionBox != null && customExtractionBox.visible) {
            return isWithin(customExtractionPopupBounds(), mouseX, mouseY) || findSlotAt(mouseX, mouseY) instanceof DeepNullMenu.StorageSlot;
        }
        Slot slot = findSlotAt(mouseX, mouseY);
        if (!(slot instanceof DeepNullMenu.StorageSlot)) return false;
        if (slot.hasItem()) {
            openCustomExtractionEditor(slot.index, (int) Math.round(mouseX), (int) Math.round(mouseY), Screen.hasControlDown());
        } else {
            requestStorageAction(NullStorageAction.SORT, slot.index, slot.index);
        }
        return true;
    }

    boolean releaseTertiaryClick() {
        boolean captured = tertiaryClickCaptured;
        tertiaryClickCaptured = false;
        return captured;
    }

    private int stoneworksDialogStep() {
        return Screen.hasShiftDown() ? 10 : 1;
    }

    private Rect2i stoneworksDialogBounds() {
        int y = infoPanelY() + 39;
        int x = infoPanelX() + 14 + STEP_BUTTON_SIZE + DIALOGUE_BUTTON_GAP;
        return new Rect2i(x, y, DIALOGUE_WIDTH, DIALOGUE_HEIGHT);
    }

    private Rect2i stoneworksMinusButtonBounds() {
        Rect2i dialog = stoneworksDialogBounds();
        return new Rect2i(dialog.getX() - DIALOGUE_BUTTON_GAP - STEP_BUTTON_SIZE, dialog.getY(), STEP_BUTTON_SIZE, STEP_BUTTON_SIZE);
    }

    private Rect2i stoneworksPlusButtonBounds() {
        Rect2i dialog = stoneworksDialogBounds();
        return new Rect2i(dialog.getX() + dialog.getWidth() + DIALOGUE_BUTTON_GAP, dialog.getY(), STEP_BUTTON_SIZE, STEP_BUTTON_SIZE);
    }

    private Rect2i customExtractionDialogBounds() {
        Rect2i popup = customExtractionPopupBounds();
        return new Rect2i(
                popup.getX() + ((EXTRACT_DIALOG_WIDTH - EXTRACT_FIELD_WIDTH) / 2),
                popup.getY() + 44,
                EXTRACT_FIELD_WIDTH,
                EXTRACT_FIELD_HEIGHT
        );
    }

    private Rect2i customExtractionPopupBounds() {
        if (customExtractionSlot < 0 || customExtractionSlot >= menu.getStorageSlotCount()) {
            return new Rect2i(0, 0, 0, 0);
        }
        int targetX = customExtractionAnchorX - (EXTRACT_DIALOG_WIDTH / 2);
        int minX = leftPos + 4;
        int maxX = leftPos + baseImageWidth - EXTRACT_DIALOG_WIDTH - 4;
        int x = Math.max(minX, Math.min(maxX, targetX));
        int minY = topPos + 4;
        Rect2i rail = getShortcutRailArea();
        if (rail.getY() < minY + EXTRACT_DIALOG_HEIGHT && rail.getX() < x + EXTRACT_DIALOG_WIDTH && x < rail.getX() + rail.getWidth()) {
            // A Top rail sharing the title bar would otherwise sit on the editor's top edge and take its clicks.
            minY = Math.max(minY, rail.getY() + rail.getHeight() + 2);
        }
        int y = Math.max(minY, customExtractionAnchorY - EXTRACT_DIALOG_HEIGHT - 12);
        return new Rect2i(x, y, EXTRACT_DIALOG_WIDTH, EXTRACT_DIALOG_HEIGHT);
    }

    private Rect2i customExtractionSliderBounds() {
        Rect2i popup = customExtractionPopupBounds();
        return new Rect2i(
                popup.getX() + EXTRACT_SLIDER_PADDING,
                popup.getY() + EXTRACT_SLIDER_Y,
                popup.getWidth() - (EXTRACT_SLIDER_PADDING * 2),
                EXTRACT_SLIDER_HEIGHT
        );
    }

    private Rect2i customExtractionUndoButtonBounds() {
        Rect2i popup = customExtractionPopupBounds();
        return new Rect2i(popup.getX() + 8, popup.getY() + popup.getHeight() - EXTRACT_BUTTON_HEIGHT - 7, EXTRACT_BUTTON_WIDTH, EXTRACT_BUTTON_HEIGHT);
    }

    private Rect2i customExtractionApplyAllBounds() {
        Rect2i popup = customExtractionPopupBounds();
        int width = font.width(Component.translatable("dn.apply_all.desc")) + 8;
        return new Rect2i(popup.getX() + popup.getWidth() - width - 6, popup.getY() + 4, width, 12);
    }

    private Rect2i customExtractionApplyButtonBounds() {
        Rect2i popup = customExtractionPopupBounds();
        return new Rect2i(popup.getX() + popup.getWidth() - EXTRACT_BUTTON_WIDTH - 8, popup.getY() + popup.getHeight() - EXTRACT_BUTTON_HEIGHT - 7, EXTRACT_BUTTON_WIDTH, EXTRACT_BUTTON_HEIGHT);
    }

    private Rect2i customExtractionEditorBounds() {
        return customExtractionPopupBounds();
    }

    private static boolean isWithin(Rect2i bounds, double mouseX, double mouseY) {
        return bounds != null && isWithin(mouseX, mouseY, bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight());
    }

    private static boolean intersects(Rect2i a, Rect2i b) {
        return a.getX() < b.getX() + b.getWidth()
                && a.getX() + a.getWidth() > b.getX()
                && a.getY() < b.getY() + b.getHeight()
                && a.getY() + a.getHeight() > b.getY();
    }

    private int getReorderSourceSlot() {
        if (isFluidView()) {
            return -1;
        }
        if (latchedReorderSlot >= 0 && latchedReorderSlot < menu.getStorageSlotCount()) {
            return latchedReorderSlot;
        }
        Slot hovered = getSlotUnderMouse();
        if (hovered instanceof SlotItemHandler
                && hovered.index < menu.getStorageSlotCount()
                && !menu.getDankInventory().getStackInSlot(hovered.index).isEmpty()) {
            latchedReorderSlot = hovered.index;
            return hovered.index;
        }
        int selectedSlot = menu.getDankInventory().getSelectedSlot();
        if (selectedSlot >= 0
                && selectedSlot < menu.getStorageSlotCount()
                && !menu.getDankInventory().getStackInSlot(selectedSlot).isEmpty()) {
            latchedReorderSlot = selectedSlot;
            return selectedSlot;
        }
        return -1;
    }

    private boolean handleShortcutSlotClick(int slot, int button) {
        boolean primary = ClientModEvents.isPrimaryGuiButton(button);
        boolean secondary = ClientModEvents.isSecondaryGuiButton(button);
        if (!primary && !secondary) {
            return false;
        }
        ItemStack stack = menu.getDankInventory().getStackInSlot(slot);
        NullShortcutController.Action activeAction = shortcutController.activeAction(SHORTCUT_ACTIONS);
        if (activeAction == NullShortcutController.Action.CLEAR) {
            if (stack.isEmpty() || !primary) {
                clearPendingClear();
                return true;
            }
            pendingClearSlot = slot;
            pendingClearIdentity = stack.copy();
            clearConfirm.open(Component.translatable("dn.clear_confirm.title"), Component.translatable("dn.clear_confirm.items", stack.getCount(), stack.getHoverName()));
            return true;
        }
        if (activeAction == NullShortcutController.Action.SELECT) {
            if (!stack.isEmpty()) {
                requestStorageAction(NullStorageAction.SELECT, slot, slot);
            }
            return true;
        }
        if (activeAction == NullShortcutController.Action.CYCLE) {
            if (!stack.isEmpty()) {
                requestStorageAction(primary ? NullStorageAction.CYCLE_FORWARD : NullStorageAction.CYCLE_BACKWARD, slot, slot);
            }
            return true;
        }
        if (activeAction == NullShortcutController.Action.MERGE) {
            if (stack.isEmpty()) {
                pendingMergeSlot = -1;
                return true;
            }
            if (pendingMergeSlot < 0) {
                pendingMergeSlot = slot;
                return true;
            }
            int source = pendingMergeSlot;
            pendingMergeSlot = -1;
            if (source != slot) {
                requestStorageAction(NullStorageAction.MERGE, source, slot);
            }
            return true;
        }
        if (activeAction == NullShortcutController.Action.SWAP) {
            if (pendingSwapSlot < 0) {
                pendingSwapSlot = slot;
                latchedReorderSlot = slot;
                return true;
            }
            int source = pendingSwapSlot;
            pendingSwapSlot = -1;
            if (source != slot) {
                requestStorageAction(NullStorageAction.SWAP, source, slot);
            }
            return true;
        }
        if (pendingClearSlot >= 0 && pendingClearSlot != slot) {
            clearPendingClear();
        }
        return false;
    }

    private void requestStorageAction(NullStorageAction action, int sourceSlot, int targetSlot) {
        long nonce = nextStorageNonce++;
        ItemStack source = validStorageSlot(sourceSlot) ? menu.getDankInventory().getStackInSlot(sourceSlot).copy() : ItemStack.EMPTY;
        ItemStack target = validStorageSlot(targetSlot) ? menu.getDankInventory().getStackInSlot(targetSlot).copy() : ItemStack.EMPTY;
        PendingStorageAction pending = new PendingStorageAction(action, sourceSlot, targetSlot, source, target);
        pendingStorageActions.put(nonce, pending);
        PacketDistributor.sendToServer(new DeepNullPayloads.StorageActionRequestPayload(
                menu.containerId,
                nonce,
                action.id(),
                NullSlotDomain.ITEM_STORAGE.id(),
                sourceSlot,
                targetSlot
        ));
    }

    @Override
    public void deepNullReforged$handleStorageActionResult(DeepNullPayloads.StorageActionResultPayload payload) {
        PendingStorageAction pending = pendingStorageActions.remove(payload.nonce());
        if (pending == null
                || payload.domainId() != NullSlotDomain.ITEM_STORAGE.id()
                || payload.actionId() != pending.action().id()
                || payload.sourceSlot() != pending.sourceSlot()
                || payload.targetSlot() != pending.targetSlot()
                || !payload.success()) {
            if (pending != null) {
                cancelPendingFor(pending.action());
            }
            return;
        }
        Rect2i sourceBounds = storageSlotBounds(pending.sourceSlot());
        Rect2i targetBounds = storageSlotBounds(pending.targetSlot());
        switch (pending.action()) {
            case SWAP -> shortcutAnimations.startSwap(pending.sourceSlot(), pending.targetSlot(), pending.source(), pending.target(), sourceBounds, targetBounds);
            case MERGE -> shortcutAnimations.startMerge(pending.sourceSlot(), pending.targetSlot(), pending.source(), pending.target(), sourceBounds, targetBounds);
            case CLEAR -> shortcutAnimations.startDelete(pending.targetSlot(), pending.target(), targetBounds, pending.target().getItem().hashCode());
            case SELECT -> shortcutAnimations.startSelect(pending.targetSlot(), targetBounds);
            case CYCLE_FORWARD -> shortcutAnimations.startCycle(pending.targetSlot(), pending.target(), targetBounds, true);
            case CYCLE_BACKWARD -> shortcutAnimations.startCycle(pending.targetSlot(), pending.target(), targetBounds, false);
            case SORT -> { }
        }
        cancelPendingFor(pending.action());
        if (pending.action() != NullStorageAction.SORT) {
            shortcutController.clearArmed(actionFor(pending.action()));
        }
    }

    @Override
    public void deepNullReforged$handleExtractionEditResult(DeepNullPayloads.ExtractionEditResultPayload payload) {
        if (payload.editId() != activeExtractionEditId) {
            return;
        }
        DeepNullPayloads.ExtractionEditOperation operation = DeepNullPayloads.ExtractionEditOperation.byId(payload.operationId());
        if (operation == null) {
            closeCustomExtractionEditor(true);
            return;
        }
        if (!payload.success()) {
            if (operation != DeepNullPayloads.ExtractionEditOperation.INVALIDATE) {
                closeCustomExtractionEditor(true);
            }
            return;
        }
        switch (operation) {
            case BEGIN -> {
                customExtractionInitialMode = ItemExtractionMode.byProtocolId(payload.modeId());
                if (customExtractionInitialMode == null) {
                    closeCustomExtractionEditor(true);
                    return;
                }
                customExtractionMode = customExtractionInitialMode;
                customExtractionInitialValue = payload.minimum();
                setCustomExtractionBoxValue(customExtractionInitialValue);
                extractionEditReady = true;
                if (pendingExtractionCarry != null) {
                    ExtractionCarry carry = pendingExtractionCarry;
                    pendingExtractionCarry = null;
                    customExtractionMode = carry.mode();
                    setCustomExtractionBoxValue(carry.amount());
                    sendExtractionSetting(carry.mode(), carry.amount());
                }
                if (customExtractionBox != null) {
                    customExtractionBox.active = true;
                    suppressExtractionResponder = true;
                    customExtractionBox.setCursorPosition(0);
                    customExtractionBox.setHighlightPos(customExtractionBox.getValue().length());
                    suppressExtractionResponder = false;
                }
            }
            case UNDO -> {
                customExtractionMode = customExtractionInitialMode;
                setCustomExtractionBoxValue(customExtractionInitialValue);
            }
            case SET, INVALIDATE -> { }
        }
    }

    private Rect2i storageSlotBounds(int slot) {
        if (!validStorageSlot(slot)) {
            return new Rect2i(0, 0, 16, 16);
        }
        Slot menuSlot = menu.slots.get(slot);
        return new Rect2i(leftPos + menuSlot.x, topPos + menuSlot.y, 16, 16);
    }

    private boolean validStorageSlot(int slot) {
        return slot >= 0 && slot < menu.getStorageSlotCount();
    }

    private boolean hasPendingAction(NullShortcutController.Action action) {
        return switch (action) {
            case SWAP -> pendingSwapSlot >= 0;
            case MERGE -> pendingMergeSlot >= 0;
            case CLEAR -> pendingClearSlot >= 0;
            case SELECT, CYCLE -> false;
        };
    }

    private void cancelPendingExcept(NullShortcutController.Action action) {
        if (action != NullShortcutController.Action.SWAP) pendingSwapSlot = -1;
        if (action != NullShortcutController.Action.MERGE) pendingMergeSlot = -1;
        if (action != NullShortcutController.Action.CLEAR) clearPendingClear();
    }

    private void cancelPendingFor(NullStorageAction action) {
        switch (action) {
            case SWAP -> pendingSwapSlot = -1;
            case MERGE -> pendingMergeSlot = -1;
            case CLEAR -> clearPendingClear();
            default -> { }
        }
    }

    private void clearPendingClear() {
        clearConfirm.close();
        pendingClearSlot = -1;
        pendingClearIdentity = ItemStack.EMPTY;
    }

    private void cancelAllPendingActions() {
        pendingSwapSlot = -1;
        pendingMergeSlot = -1;
        clearPendingClear();
        latchedReorderSlot = -1;
    }

    private static NullShortcutController.Action actionFor(NullStorageAction action) {
        return switch (action) {
            case SWAP -> NullShortcutController.Action.SWAP;
            case MERGE -> NullShortcutController.Action.MERGE;
            case CLEAR -> NullShortcutController.Action.CLEAR;
            case SELECT -> NullShortcutController.Action.SELECT;
            case CYCLE_FORWARD, CYCLE_BACKWARD -> NullShortcutController.Action.CYCLE;
            case SORT -> NullShortcutController.Action.SWAP;
        };
    }

    @Override
    public void removed() {
        closeCustomExtractionEditor(true);
        shortcutAnimations.clear();
        pendingStorageActions.clear();
        cancelAllPendingActions();
        shortcutController.clearAll();
        super.removed();
    }

    private record PendingStorageAction(NullStorageAction action, int sourceSlot, int targetSlot, ItemStack source, ItemStack target) {
    }

    private void latchReorderSlot(int slot) {
        latchedReorderSlot = slot >= 0 && slot < menu.getStorageSlotCount() ? slot : -1;
    }

    private String fluidCapacityText() {
        int capacity = menu.getDankInventory().getFluidCapacity();
        return capacity == Integer.MAX_VALUE ? Component.translatable("dn.infinite.desc").getString() : capacity + " mB";
    }

    private int getReorderTargetSlot(int sourceSlot, int keyCode) {
        if (sourceSlot < 0) {
            return -1;
        }

        int row = sourceSlot / 9;
        int column = sourceSlot % 9;
        return switch (keyCode) {
            case GLFW.GLFW_KEY_LEFT -> column > 0 ? sourceSlot - 1 : -1;
            case GLFW.GLFW_KEY_RIGHT -> column < 8 ? sourceSlot + 1 : -1;
            case GLFW.GLFW_KEY_UP -> row > 0 ? sourceSlot - 9 : -1;
            case GLFW.GLFW_KEY_DOWN -> row < menu.getTier().rows() - 1 ? sourceSlot + 9 : -1;
            default -> -1;
        };
    }

    private static final class ScreenActions {
        private ScreenActions() {
        }

        private static boolean handle(DeepNullScreen screen, int storageSlot, int button) {
            boolean primary = ClientModEvents.isPrimaryGuiButton(button);
            boolean secondary = ClientModEvents.isSecondaryGuiButton(button);
            if (!primary && !secondary) {
                return false;
            }

            if (screen.isFluidView()) {
                if (hasAltDown()) {
                    screen.menu.getDankInventory().setSelectedSlot(storageSlot);
                    screen.latchReorderSlot(storageSlot);
                    PacketDistributor.sendToServer(new DeepNullPayloads.MenuSlotActionPayload(
                            storageSlot,
                            DeepNullPayloads.MenuSlotAction.SELECT.id()
                    ));
                    return true;
                }
                return false;
            }

            if (hasModeKey(GLFW.GLFW_KEY_O)) {
                if (!screen.menu.getDankInventory().supportsTagMatching(storageSlot)) {
                    return false;
                }
                screen.menu.getDankInventory().toggleTagMatching(storageSlot);
                PacketDistributor.sendToServer(new DeepNullPayloads.MenuSlotActionPayload(
                        storageSlot,
                        DeepNullPayloads.MenuSlotAction.TOGGLE_TAG_MATCHING.id()
                ));
                return true;
            }

            if (hasModeKey(GLFW.GLFW_KEY_P)) {
                screen.menu.getDankInventory().cyclePlacementMode(storageSlot, primary);
                PacketDistributor.sendToServer(new DeepNullPayloads.MenuSlotActionPayload(
                        storageSlot,
                        (primary ? DeepNullPayloads.MenuSlotAction.CYCLE_PLACEMENT_FORWARD : DeepNullPayloads.MenuSlotAction.CYCLE_PLACEMENT_BACKWARD).id()
                ));
                return true;
            }

            if (hasControlDown()) {
                screen.menu.getDankInventory().cycleExtractionMode(storageSlot, primary);
                PacketDistributor.sendToServer(new DeepNullPayloads.MenuSlotActionPayload(
                        storageSlot,
                        (primary ? DeepNullPayloads.MenuSlotAction.CYCLE_EXTRACTION_FORWARD : DeepNullPayloads.MenuSlotAction.CYCLE_EXTRACTION_BACKWARD).id()
                ));
                return true;
            }

            if (hasAltDown()) {
                screen.menu.getDankInventory().setSelectedSlot(storageSlot);
                screen.latchReorderSlot(storageSlot);
                PacketDistributor.sendToServer(new DeepNullPayloads.MenuSlotActionPayload(
                        storageSlot,
                        DeepNullPayloads.MenuSlotAction.SELECT.id()
                ));
                return true;
            }

            return false;
        }

        private static boolean hasModeKey(int keyCode) {
            long window = Minecraft.getInstance().getWindow().getWindow();
            return InputConstants.isKeyDown(window, keyCode);
        }

        private static boolean hasControlDown() {
            return Screen.hasControlDown();
        }

        private static boolean hasAltDown() {
            return Screen.hasAltDown();
        }
    }
}
