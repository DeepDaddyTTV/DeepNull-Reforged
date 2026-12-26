package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.client.theme.NullTheme;
import dev.deepdaddyttv.deepnullreforged.client.theme.ThemeSwitch;
import dev.deepdaddyttv.deepnullreforged.client.theme.ThemedParts;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.NullSlotDomain;
import dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction;
import dev.deepdaddyttv.deepnullreforged.inventory.StoneworksMaterial;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferDirectionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import org.jetbrains.annotations.Nullable;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import dev.deepdaddyttv.deepnullreforged.compat.network.PacketDistributor;
import dev.deepdaddyttv.deepnullreforged.compat.items.SlotItemHandler;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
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
    private static final int INFO_PANEL_WIDTH = 146;
    private static final int INFO_PANEL_PADDING = 6;
    private static final int INFO_PANEL_LINE_HEIGHT = 10;
    private static final Identifier INFO_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_info_button.png");
    private static final Identifier LOCK_BUTTON_OFF_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_lock_button_off.png");
    private static final Identifier LOCK_BUTTON_ON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_lock_button_on.png");
    private static final Identifier UPGRADE_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_upgrade_button.png");
    private static final Identifier CHARGING_BUTTON_OFF_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_charging_button_off.png");
    private static final Identifier CHARGING_BUTTON_ON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_charging_button_on.png");
    private static final Identifier STONEWORKS_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_stoneworks_button.png");
    private static final Identifier DIALOGUE_ACTIVE_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_dialogue_active.png");
    private static final Identifier DIALOGUE_INACTIVE_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_dialogue_inactive.png");
    private static final Identifier PLUS_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_plus_button.png");
    private static final Identifier MINUS_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_minus_button.png");
    private static final Identifier INFO_TAB_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_info_tab.png");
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
    private static final int EXTRACT_DIALOG_HEIGHT = 116;
    private static final int VOID_LABEL_Y = 64;
    private static final int VOID_FIELD_Y = 75;
    private static final int EXTRACT_FIELD_WIDTH = 70;
    private static final int EXTRACT_FIELD_HEIGHT = 15;
    private static final int EXTRACT_FIELD_INSET = 4;
    private static final int EXTRACT_TRACK_COLOR = 0xFF465462;
    private static final int EXTRACT_SLIDER_PADDING = 12;
    private static final int EXTRACT_SLIDER_Y = 29;
    private static final int EXTRACT_SLIDER_HEIGHT = 9;
    private static final int EXTRACT_BUTTON_WIDTH = 38;
    private static final int EXTRACT_BUTTON_HEIGHT = 13;

    private final Identifier backgroundTexture;
    private final NullTheme theme;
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
    private boolean fuzzyPanelOpen;
    private boolean dockSidesOpen;
    private final DockSidesPanel dockSidesPanel = new DockSidesPanel();
    private boolean dockAccessOpen;
    private final DockAccessPanel dockAccessPanel = new DockAccessPanel();
    private static final Identifier DOCK_ACCESS_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_dock_access_button.png");
    private static final Identifier DOCK_SIDES_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_dock_sides_button.png");
    private int fuzzySlot = -1;
    private int fuzzyTagBoxSlot = -2;
    private FuzzyTagBox fuzzyTagBox;
    private static final Identifier FUZZY_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_fuzzy_button.png");
    private EditBox stoneworksAmountBox;
    private EditBox customExtractionBox;
    private EditBox voidLimitBox;
    /** Set once the void limit is typed in, and sent only when the dialog closes. */
    private boolean voidLimitTouched;
    private boolean suppressVoidLimitResponder;
    private @org.jetbrains.annotations.Nullable String pendingVoidLimitCarry;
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

    public DeepNullScreen(DeepNullMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, imageWidthFor(menu), imageHeightFor(menu));
        this.theme = ThemeSwitch.themeFor(menu);
        this.shortcutController.setTheme(theme, menu.getTier());
        this.integratedEnergyGui = menu.hasEnergyUpgrade() && menu.getTier().supportsEnergyUpgrade();
        this.baseImageWidth = menu.getLayout().width(integratedEnergyGui);
        this.backgroundTexture = integratedEnergyGui ? integratedEnergyTexture(menu) : menu.getTier().guiTexture();
        if (menu.getLayout().isLegacy()) {
            this.inventoryLabelX = integratedEnergyGui ? INTEGRATED_LAYOUT_LABEL_X : 7;
            this.inventoryLabelY = this.imageHeight - 103;
        } else {
            this.inventoryLabelX = menu.getLayout().storageX(integratedEnergyGui) - 1;
            this.inventoryLabelY = this.imageHeight - 94;
        }
        this.titleLabelX = 7;
        this.titleLabelY = 6;
    }

    @Override
    protected void init() {
        super.init();
        shortcutController.setLeftTabClearance(leftTabReach());
        latchedReorderSlot = -1;
        clearShiftQuickMoveState();
        if (menu.getControllerPos() != null) {
            // Opened through a Null Controller: a Back button under the panel returns to its list.
            int backWidth = 60;
            addRenderableWidget(new ThemedButton(leftPos + (imageWidth - backWidth) / 2, Math.min(height - 16, topPos + imageHeight + 2), backWidth, 14, Component.translatable("screen.deepnullreforged.controller.back"), button -> dev.deepdaddyttv.deepnullreforged.compat.network.PacketDistributor.sendToServer(
                            new dev.deepdaddyttv.deepnullreforged.controller.ControllerPayloads.ControllerBackPayload()), () -> theme));
        }

        fuzzyTagBox = new FuzzyTagBox(font, FUZZY_TEXT_WIDTH, tag -> {
            if (fuzzySlotValid()) {
                sendFuzzy(menu.getDankInventory().isFuzzyIgnoringComponents(fuzzySlot), tag);
            }
        });
        fuzzyTagBoxSlot = -2;

        stoneworksAmountBox = addWidget(new EditBox(
                font,
                0,
                0,
                DIALOGUE_WIDTH - (DIALOGUE_TEXT_PADDING_X * 2),
                DIALOGUE_TEXTBOX_HEIGHT,
                Component.translatable("dn.stoneworks_amount.desc")
        ));
        stoneworksAmountBox.setMaxLength(10);
        stoneworksAmountBox.setBordered(false);
        stoneworksAmountBox.setTextColor(theme.text(0xFFFFFFFF));
        stoneworksAmountBox.setTextColorUneditable(theme.text(0xFFFFFFFF));
        stoneworksAmountBox.setTextShadow(theme.isDark());
        stoneworksAmountBox.setResponder(value -> {
            String sanitized = sanitizeDigits(stoneworksAmountBox, value);
            if (sanitized.equals(value)) {
                onStoneworksAmountChanged(sanitized);
            }
        });

        customExtractionBox = addWidget(new EditBox(
                font,
                0,
                0,
                EXTRACT_FIELD_WIDTH - 2 * EXTRACT_FIELD_INSET,
                font.lineHeight,
                Component.translatable("dn.custom_extract_amount.desc")
        ));
        customExtractionBox.setMaxLength(10);
        customExtractionBox.setBordered(false);
        customExtractionBox.setTextColor(theme.text(0xFFFFFFFF));
        customExtractionBox.setTextColorUneditable(theme.text(0xFFFFFFFF));
        customExtractionBox.setTextShadow(theme.isDark());
        customExtractionBox.setResponder(value -> {
            String sanitized = sanitizeDigits(customExtractionBox, value);
            if (sanitized.equals(value)) {
                onCustomExtractionAmountChanged(sanitized);
            }
        });
        customExtractionBox.setVisible(false);
        customExtractionBox.active = false;

        voidLimitBox = addWidget(new EditBox(
                font,
                0,
                0,
                EXTRACT_FIELD_WIDTH - 2 * EXTRACT_FIELD_INSET,
                font.lineHeight,
                Component.translatable("dn.void_above.desc")
        ));
        voidLimitBox.setMaxLength(10);
        voidLimitBox.setBordered(false);
        voidLimitBox.setTextColor(theme.text(0xFFFFFFFF));
        voidLimitBox.setTextColorUneditable(theme.text(0xFFFFFFFF));
        voidLimitBox.setTextShadow(theme.isDark());
        // The box draws its hint with a shadow whatever setTextShadow says, which smudges black text on light Vanilla.
        voidLimitBox.setHint(Component.translatable("dn.void_above.off").withStyle(style -> {
            var coloured = style.withColor(theme.text(0xFF8A97A5) & 0xFFFFFF);
            return theme.isDark() ? coloured : coloured.withoutShadow();
        }));
        voidLimitBox.setResponder(value -> {
            String sanitized = sanitizeDigits(voidLimitBox, value);
            if (sanitized.equals(value)) {
                onVoidLimitChanged(sanitized);
            }
        });
        voidLimitBox.setVisible(false);
        voidLimitBox.active = false;

        updateStoneworksAmountBox();
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        if (theme.isLegacy()) {
            graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, backgroundTexture, leftPos, topPos, 0.0F, 0.0F, baseImageWidth, imageHeight, 256, 256);
            TitleBarDecoration.coverForTitle(graphics, backgroundTexture, leftPos, topPos,
                    integratedEnergyGui ? TitleBarDecoration.WIDE_X : TitleBarDecoration.STANDARD_X, titleLabelX, drawnTitleWidth());
            if (integratedEnergyGui) {
                renderIntegratedEnergyFill(graphics);
            }
        } else {
            renderIconButtons(graphics);
            theme.panel(graphics, leftPos, topPos, baseImageWidth, imageHeight);
            ThemedParts.circuitHeader(graphics, theme, leftPos, topPos, baseImageWidth, leftPos + titleLabelX + drawnTitleWidth());
            for (Slot slot : menu.slots) {
                theme.slot(graphics, leftPos + slot.x, topPos + slot.y);
            }
            if (integratedEnergyGui) {
                ThemedParts.energyColumn(graphics, theme, menu, energyWellBounds());
            }
        }

        highlightSelectedSlot(graphics);
        for (int slotIndex = 0; slotIndex < menu.getStorageSlotCount(); slotIndex++) {
            Slot slot = menu.slots.get(slotIndex);
            if (slot.hasItem()) {
                drawModeMarkers(graphics, slotIndex, leftPos + slot.x, topPos + slot.y);
            }
        }
        if (theme.isLegacy()) {
            renderIconButtons(graphics);
        }

        super.extractContents(graphics);

        // The rail goes under the side popups: a Legacy rail on the left can sit beneath an open popup.
        graphics.nextStratum();
        shortcutAnimations.render(graphics, font);
        shortcutController.render(
                graphics,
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
        if (infoPanelOpen) {
            graphics.nextStratum();
            renderInfoPanel(graphics);
        } else if (dockSidesOpen && isDocked()) {
            graphics.nextStratum();
            ThemedParts.sidePanel(graphics, theme, INFO_TAB_TEXTURE, infoPanelX(), infoPanelY(), INFO_TAB_WIDTH);
            graphics.text(font, Component.translatable("dn.dock_side.title"), infoPanelX() + 14, infoPanelY() + 12, theme.titleColor(), false);
            renderPopupClose(graphics, mouseX, mouseY);
            dockSidesPanel.render(graphics, theme, font, menu.getDockPos(), infoPanelX(), infoPanelY(), INFO_TAB_WIDTH, mouseX, mouseY);
        } else if (dockAccessOpen && isDocked()) {
            graphics.nextStratum();
            ThemedParts.sidePanel(graphics, theme, INFO_TAB_TEXTURE, infoPanelX(), infoPanelY(), INFO_TAB_WIDTH);
            graphics.text(font, Component.translatable("dn.dock_access.title"), infoPanelX() + 14, infoPanelY() + 12, theme.titleColor(), false);
            renderPopupClose(graphics, mouseX, mouseY);
            dockAccessPanel.render(graphics, theme, font, menu.getDockPos(), infoPanelX(), infoPanelY(), INFO_TAB_WIDTH, mouseX, mouseY);
            Component accessTip = dockAccessPanel.tooltip(menu.getDockPos(), infoPanelX(), infoPanelY(), INFO_TAB_WIDTH, mouseX, mouseY);
            if (accessTip != null) {
                graphics.setTooltipForNextFrame(font, font.split(accessTip, 180), mouseX, mouseY);
            }
        } else if (fuzzyPanelOpen && menu.hasUpgrade(DeepNullUpgradeType.FUZZY)) {
            graphics.nextStratum();
            renderFuzzyPanel(graphics, mouseX, mouseY);
        } else if (stoneworksPanelOpen) {
            graphics.nextStratum();
            renderStoneworksPanel(graphics, mouseX, mouseY);
            // Drawn by hand after the panel; as a normal widget the panel was drawn over its text.
            if (stoneworksAmountBox != null && stoneworksAmountBox.isVisible()) {
                graphics.nextStratum();
                stoneworksAmountBox.extractRenderState(graphics);
            }
        }
        if (customExtractionBox != null && customExtractionBox.isVisible() && extractionEditReady) {
            graphics.nextStratum();
            renderCustomExtractionEditor(graphics);
            graphics.nextStratum();
            customExtractionBox.extractRenderState(graphics);
            voidLimitBox.extractRenderState(graphics);
            if (isWithin(voidLimitRowBounds(), mouseX, mouseY)) {
                graphics.setTooltipForNextFrame(font, font.split(Component.translatable("dn.void_above.tooltip"), 180), mouseX, mouseY);
            }
            if (isWithin(customExtractionApplyAllBounds(), mouseX, mouseY)) {
                graphics.setTooltipForNextFrame(font, font.split(Component.translatable("dn.apply_all.tooltip"), 180), mouseX, mouseY);
            }
        }
        if (clearConfirm.isOpen()) {
            graphics.nextStratum();
            clearConfirm.layout(font, leftPos, topPos, baseImageWidth, imageHeight);
            clearConfirm.render(graphics, font, mouseX, mouseY);
        }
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

    private int titleRoom() {
        return shortcutController.titleWidthClearOfRail(leftPos, topPos, baseImageWidth, imageHeight, SHORTCUT_ACTIONS,
                getInfoPanelArea(), titleLabelX, titleLabelY, font.lineHeight);
    }

    private int drawnTitleWidth() {
        return Math.min(font.width(title), titleRoom());
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        InfoPanelScroll.fittedText(graphics, font, title, titleLabelX, titleLabelY, titleRoom(), theme.titleColor());
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, theme.titleColor(), false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        slideForSidePanel();
        super.extractRenderState(graphics);
        if (clearConfirm.isOpen()) {
            return;
        }
        if (integratedEnergyGui) {
            renderIntegratedCreativeEnergyTooltip(graphics, mouseX, mouseY);
        }
        renderIconButtonTooltip(graphics, mouseX, mouseY);
        if (stoneworksPanelOpen) {
            renderStoneworksTooltip(graphics, mouseX, mouseY);
        }
        shortcutController.renderTooltip(graphics, font, mouseX, mouseY, SHORTCUT_ACTIONS);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (clearConfirm.isOpen()) {
            ClearConfirmPrompt.Click click = clearConfirm.click(event.x(), event.y());
            if (click == ClearConfirmPrompt.Click.CONFIRM) {
                confirmPendingClear();
            } else if (click == ClearConfirmPrompt.Click.CANCEL) {
                clearPendingClear();
            }
            return true;
        }
        if (customExtractionBox != null && customExtractionBox.isVisible() && isWithin(customExtractionEditorBounds(), event.x(), event.y())) {
            // The Extract Limit dialog sits over the slots: every click on it, with any button, stays with it.
            handleCustomExtractionEditorClick(event);
            return true;
        }
        Rect2i popup = getInfoPanelArea();
        NullShortcutController.Action chip = popup != null && isWithin(popup, event.x(), event.y())
                ? null : shortcutController.handleClick(event.x(), event.y(), event.button(), SHORTCUT_ACTIONS);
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
        if (ClientModEvents.isTertiaryGuiButton(event.button()) && captureTertiaryClick(event.x(), event.y())) {
            return true;
        }
        if (customExtractionBox != null && customExtractionBox.isVisible()) {
            // A click outside only closes the dialog; it doesn't also pick up or move what it lands on.
            closeCustomExtractionEditor(true);
            return true;
        }

        Slot slot = findSlotAt(event.x(), event.y());
        if (pendingClearSlot >= 0 && (slot == null || slot.index != pendingClearSlot)) {
            clearPendingClear();
        }
        if (handleIconButtonClick(event)) {
            return true;
        }
        if ((fuzzyPanelOpen || stoneworksPanelOpen || dockSidesOpen || dockAccessOpen) && ClientModEvents.isPrimaryGuiButton(event.button())
                && isWithin(event.x(), event.y(), popupCloseX(), popupCloseY(), ThemedParts.closeSize(theme), ThemedParts.closeSize(theme))) {
            fuzzyPanelOpen = false;
            dockSidesOpen = false;
            dockAccessOpen = false;
            if (stoneworksPanelOpen) {
                stoneworksPanelOpen = false;
                if (stoneworksAmountBox != null) {
                    stoneworksAmountBox.setFocused(false);
                }
                updateStoneworksAmountBox();
            }
            return true;
        }
        if (fuzzyPanelOpen && handleFuzzyPanelClick(event)) {
            return true;
        }
        if (dockSidesOpen && isDocked()) {
            if (dockSidesPanel.click(menu.getDockPos(), infoPanelX(), infoPanelY(), INFO_TAB_WIDTH, event.x(), event.y(), ClientModEvents.containerClickButton(event.button()))) {
                return true;
            }
            if (isWithin(event.x(), event.y(), infoPanelX(), infoPanelY(), INFO_TAB_WIDTH, INFO_TAB_HEIGHT)) {
                return true;
            }
        }
        if (dockAccessOpen && isDocked()) {
            if (dockAccessPanel.click(menu.getDockPos(), infoPanelX(), infoPanelY(), INFO_TAB_WIDTH, event.x(), event.y())) {
                return true;
            }
            if (isWithin(event.x(), event.y(), infoPanelX(), infoPanelY(), INFO_TAB_WIDTH, INFO_TAB_HEIGHT)) {
                return true;
            }
        }
        if (stoneworksPanelOpen && handleStoneworksAmountClick(event)) {
            return true;
        }
        if (stoneworksPanelOpen && ClientModEvents.isPrimaryGuiButton(event.button())) {
            StoneworksMaterial material = stoneworksMaterialAt(event.x(), event.y());
            if (material != null) {
                menu.toggleStoneworksMonitoring(material);
                PacketDistributor.sendToServer(new DeepNullPayloads.MenuStoneworksTogglePayload(material.ordinal()));
                return true;
            }
        }

        clearShiftQuickMoveState();
        boolean shouldBeginShiftQuickMoveDrag = canStartShiftQuickMoveDrag(slot, event.button());
        if (slot instanceof DeepNullMenu.StorageSlot && handleShortcutSlotClick(slot.index, event.button())) {
            return true;
        }
        if (slot instanceof DeepNullMenu.StorageSlot && slot.hasItem()) {
            if (ScreenActions.handle(this, slot.index, event.button())) {
                return true;
            }
        }
        if (shouldBeginShiftQuickMoveDrag) {
            shiftQuickMoveDragging = true;
            shiftQuickMoveButton = event.button();
            shiftQuickMovedSlots.add(slot.index);
        }

        boolean handled = super.mouseClicked(event, doubleClick);
        if (!handled) {
            clearShiftQuickMoveState();
        }
        return handled;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (extractionSliderDragging && customExtractionBox != null && customExtractionBox.isVisible()) {
            setExtractionSliderFromMouse(event.x());
            return true;
        }
        if (shiftQuickMoveDragging && event.button() == shiftQuickMoveButton && isShiftDown() && menu.getCarried().isEmpty()) {
            Slot hovered = findSlotAt(event.x(), event.y());
            if (canShiftQuickMoveSlot(hovered) && shiftQuickMovedSlots.add(hovered.index)) {
                slotClicked(SlotWidgets.find(children(), hovered), hovered.index, ClientModEvents.containerClickButton(event.button()), ContainerInput.QUICK_MOVE);
                return true;
            }
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (extractionSliderDragging) {
            extractionSliderDragging = false;
            return true;
        }
        clearShiftQuickMoveState();
        if (customExtractionBox != null && customExtractionBox.isVisible() && isWithin(customExtractionEditorBounds(), event.x(), event.y())) {
            return true;
        }
        if (ClientModEvents.isTertiaryGuiButton(event.button()) && releaseTertiaryClick()) {
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0.0D && customExtractionBox != null && customExtractionBox.isVisible()
                && isWithin(customExtractionPopupBounds(), mouseX, mouseY)) {
            if (isWithin(voidLimitRowBounds(), mouseX, mouseY)) {
                return true;
            }
            int current = NullExtractionPresets.indexOf(customExtractionMode, parseCustomExtractionAmount());
            setExtractionPreset(current + (scrollY > 0.0D ? 1 : -1));
            return true;
        }
        if (scrollY != 0 && fuzzyPanelOpen && fuzzyTagBox != null && fuzzySlotValid()
                && fuzzyTagBox.scroll(infoPanelX() + 14, infoPanelY() + FUZZY_TAG_Y, FUZZY_TEXT_WIDTH, mouseX, mouseY, scrollY)) {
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
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (fuzzyPanelOpen && fuzzyTagBox != null && fuzzyTagBox.isFocused()) {
            return fuzzyTagBox.keyPressed(event);
        }
        if (dockSidesOpen && dockSidesPanel.keyPressed(menu.getDockPos(), event)) {
            return true;
        }
        if (clearConfirm.isOpen()) {
            if (event.isConfirmation()) {
                confirmPendingClear();
            } else if (event.isEscape()) {
                clearPendingClear();
            }
            return true;
        }
        if (extractionEditorFocused()) {
            if (event.isConfirmation()) {
                closeCustomExtractionEditor(true);
                return true;
            }
            if (event.isEscape()) {
                closeCustomExtractionEditor(true);
                cancelAllPendingActions();
                return true;
            }
            return (voidLimitBox.isFocused() ? voidLimitBox : customExtractionBox).keyPressed(event) || passTypingKeyToScreen(event);
        }
        if (stoneworksAmountBox != null && stoneworksAmountBox.isFocused()) {
            if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER) {
                // The amount is saved as it is typed; Enter just lets go of the box.
                stoneworksAmountBox.setFocused(false);
                return true;
            }
            if (stoneworksAmountBox.keyPressed(event)) {
                return true;
            }
            return passTypingKeyToScreen(event);
        }
        if (shortcutController.handleEscape(event.key())) {
            cancelAllPendingActions();
            return true;
        }
        NullShortcutController.Action pressedAction = shortcutController.handleKeyPressed(event, SHORTCUT_ACTIONS);
        if (shortcutController.isActive(NullShortcutController.Action.SWAP)) {
            int sourceSlot = getReorderSourceSlot();
            int targetSlot = getReorderTargetSlot(sourceSlot, event.key());
            if (sourceSlot >= 0 && targetSlot >= 0) {
                latchedReorderSlot = targetSlot;
                requestStorageAction(NullStorageAction.SWAP, sourceSlot, targetSlot);
                return true;
            }
        }
        if (pressedAction != null) {
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        shortcutController.handleKeyReleased(event, SHORTCUT_ACTIONS);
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
        return super.keyReleased(event);
    }

    /**
     * While an amount box has focus, only Escape reaches the screen. Digits used to also fire the hotbar swap on the
     * hovered slot, Q dropped it, and the inventory key (E) closed the screen mid-typing.
     */
    private boolean passTypingKeyToScreen(KeyEvent event) {
        if (event.isEscape()) {
            return super.keyPressed(event);
        }
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (fuzzyPanelOpen && fuzzyTagBox != null && fuzzyTagBox.isFocused()) {
            return fuzzyTagBox.charTyped(event);
        }
        if (dockSidesOpen && dockSidesPanel.charTyped(event)) {
            return true;
        }
        if (extractionEditorFocused()) {
            return (voidLimitBox.isFocused() ? voidLimitBox : customExtractionBox).charTyped(event);
        }
        if (stoneworksAmountBox != null && stoneworksAmountBox.isFocused()) {
            return stoneworksAmountBox.charTyped(event);
        }
        return super.charTyped(event);
    }

    @Override
    public void containerTick() {
        shortcutController.setLeftTabClearance(leftTabReach());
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
        if (!isShiftDown()) {
            clearShiftQuickMoveState();
        }
        updateStoneworksAmountBox();
        updateCustomExtractionBox();
    }

    @Override
    protected void updateSlotWidgets() {
        List<SlotWidget> widgets = new ArrayList<>();
        for (Slot slot : menu.slots) {
            widgets.add(new StorageAwareSlotWidget(slot));
        }
        setSlotWidgets(widgets);
    }

    private @Nullable Slot hoveredSlot() {
        return SlotWidgets.slot(getHoveredSlot());
    }

    private List<Component> storageSlotTooltip(int slotIndex, ItemStack stack) {
        List<Component> tooltip = new ArrayList<>(Screen.getTooltipFromItem(minecraft, stack));
        Component countLine = Component.literal("")
                .append(label("dn.count.desc", countText(stack)))
                .withStyle(ChatFormatting.GRAY);
        if (tooltip.isEmpty()) {
            tooltip.add(stack.getHoverName());
        }
        tooltip.add(Math.min(1, tooltip.size()), countLine);
        int voidLimit = menu.getDankInventory().getVoidLimit(slotIndex);
        if (voidLimit > 0) {
            tooltip.add(Math.min(2, tooltip.size()), Component.translatable("dn.void_above.line", String.format(java.util.Locale.ROOT, "%,d", voidLimit))
                    .withStyle(ChatFormatting.RED));
        }
        return tooltip;
    }

    private boolean slotHiddenByExtractionPopup(Slot slot) {
        if (customExtractionBox == null || !customExtractionBox.isVisible()) {
            return false;
        }
        return intersects(customExtractionPopupBounds(), new Rect2i(leftPos + slot.x, topPos + slot.y, 16, 16));
    }

    /** Draws Null storage slots with one item and a compact count, and adds the exact count to their tooltip. */
    private final class StorageAwareSlotWidget extends SlotWidget {
        private @Nullable ItemStack quickCraftStack;

        private StorageAwareSlotWidget(Slot slot) {
            super(slot, DeepNullScreen.this.minecraft, imageWidth, leftPos, topPos, new SlotWidget.TooltipProvider() {
                @Override
                public Tooltip forFilledSlot(Slot tooltipSlot, ItemStack contents) {
                    if (isStorageItemSlot(tooltipSlot)) {
                        return Tooltip.createForItem(storageSlotTooltip(tooltipSlot.index, contents), contents);
                    }
                    return Tooltip.createForItem(Screen.getTooltipFromItem(DeepNullScreen.this.minecraft, contents), contents);
                }
            });
        }

        @Override
        public void overrideItemToRender(@Nullable ItemStack overrideItemStack, @Nullable String overrideItemCount) {
            super.overrideItemToRender(overrideItemStack, overrideItemCount);
            quickCraftStack = overrideItemStack;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            Slot slot = slot();
            ItemStack itemStack = quickCraftStack != null ? quickCraftStack : slot.getItem();
            if (!slot.isActive() || !isStorageItemSlot(slot) || itemStack.isEmpty()) {
                super.extractWidgetRenderState(graphics);
                return;
            }
            int itemX = getX() + 1;
            int itemY = getY() + 1;
            extractSlotHighlight(graphics, SLOT_HIGHLIGHT_BACK_SPRITE);
            if (!shortcutAnimations.suppressesItemSlot(slot.index) && !slotHiddenByExtractionPopup(slot)) {
                if (quickCraftStack != null) {
                    graphics.fill(itemX, itemY, itemX + 16, itemY + 16, -2130706433);
                }
                ItemStack single = itemStack.copyWithCount(1);
                graphics.item(single, itemX, itemY, slot.x + slot.y * imageWidth);
                graphics.itemDecorations(font, single, itemX, itemY, "");
                String overlay = compactSlotCountText(itemStack);
                if (overlay != null && !overlay.isEmpty()) {
                    graphics.pose().pushMatrix();
                    graphics.pose().translate(leftPos, topPos);
                    renderStorageCountOverlay(graphics, slot, overlay);
                    graphics.pose().popMatrix();
                }
            }
            extractSlotHighlight(graphics, SLOT_HIGHLIGHT_FRONT_SPRITE);
        }

        @Override
        protected void extractTooltipForNextRenderPass(GuiGraphicsExtractor graphics) {
            if (clearConfirm.isOpen()) {
                // The Clear prompt is modal: no slot tooltip is drawn over it.
                return;
            }
            if (customExtractionBox != null && customExtractionBox.isVisible()
                    && isWithin(customExtractionPopupBounds(), graphics.mouseX(), graphics.mouseY())) {
                return;
            }
            super.extractTooltipForNextRenderPass(graphics);
        }
    }

    private void highlightSelectedSlot(GuiGraphicsExtractor graphics) {
        int selectedSlot = menu.getDankInventory().getSelectedSlot();
        if (selectedSlot >= 0 && selectedSlot < menu.getStorageSlotCount()) {
            Slot slot = menu.slots.get(selectedSlot);
            int start = selectedPaletteColor(0x48);
            int end = selectedPaletteColor(0x18);
            graphics.fillGradient(leftPos + slot.x - 1, topPos + slot.y - 1, leftPos + slot.x + 17, topPos + slot.y + 17, start, end);
            graphics.outline(leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18, selectedPaletteColor(0xFF));
        }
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

    private boolean canStartShiftQuickMoveDrag(Slot slot, int button) {
        if ((button != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && button != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) || !isShiftDown() || !menu.getCarried().isEmpty()) {
            return false;
        }
        return canShiftQuickMoveSlot(slot);
    }

    private boolean canShiftQuickMoveSlot(Slot slot) {
        if (slot == null || !slot.hasItem() || minecraft == null || minecraft.player == null) {
            return false;
        }
        int index = slot.index;
        return index >= menu.getPlayerInventorySlotStartIndex()
                && index < menu.getPlayerInventorySlotStartIndex() + menu.getPlayerSlotCount()
                && slot.mayPickup(minecraft.player);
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

    private void renderIntegratedEnergyFill(GuiGraphicsExtractor graphics) {
        int capacity = menu.getDisplayedEnergyCapacity();
        int stored = menu.getDisplayedEnergyStored();
        if (capacity <= 0 || stored <= 0) {
            return;
        }

        int fillHeight = Math.max(1, Math.round(imageHeight * Math.min(1.0F, stored / (float) capacity)));
        int drawY = topPos + (imageHeight - fillHeight);
        int sourceY = imageHeight - fillHeight;
        graphics.blit(GuiPipeline.TEXTURED, integratedEnergyFillTexture(), leftPos, drawY, 0.0F, sourceY, baseImageWidth, fillHeight, 256, 256);
    }

    private void renderIntegratedCreativeEnergyTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (!menu.hasEnergyUpgrade()) {
            return;
        }
        if (theme.isLegacy()) {
            if (mouseX < leftPos || mouseX >= leftPos + ENERGY_TOOLTIP_WIDTH || mouseY < topPos || mouseY >= topPos + imageHeight) {
                return;
            }
        } else if (!isWithin(energyWellBounds(), mouseX, mouseY)) {
            return;
        }

        graphics.setComponentTooltipForNextFrame(
                font,
                List.of(
                        Component.translatable("dn.energy.desc"),
                        Component.literal(menu.getDisplayedEnergyStored() + " / " + menu.getDisplayedEnergyCapacity() + " FE"),
                        Component.translatable("dn.charging.desc").append(": ").append(Component.translatable(menu.isChargingEnabledDisplayed() ? "dn.enabled.desc" : "dn.disabled.desc"))
                ),
                mouseX,
                mouseY
        );
    }

    private boolean extractionEditorFocused() {
        return customExtractionBox != null && customExtractionBox.isFocused() || voidLimitBox != null && voidLimitBox.isFocused();
    }

    private void drawModeMarkers(GuiGraphicsExtractor graphics, int slotIndex, int x, int y) {
        graphics.fill(x, y, x + 16, y + 2, extractionColor(slotIndex));
        graphics.fill(x, y + 14, x + 16, y + 16, placementColor(slotIndex));
        if (menu.getDankInventory().isTagMatchingEnabled(slotIndex)) {
            graphics.fill(x + 12, y + 2, x + 16, y + 6, 0xFF39C6DD);
        }
        if (menu.getDankInventory().getVoidLimit(slotIndex) > 0) {
            graphics.fill(x, y + 2, x + 4, y + 6, 0xFFE0433C);
        }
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

    private void renderInfoPanel(GuiGraphicsExtractor graphics) {
        Slot slot = getContextSlot();
        Rect2i area = getInfoPanelArea();
        int panelX = area.getX();
        int panelWidth = area.getWidth();
        int panelY = infoPanelY();
        ThemedParts.sidePanel(graphics, theme, INFO_TAB_TEXTURE, panelX, panelY, panelWidth);
        InfoPanelScroll.fittedText(graphics, font, infoPanelTitle(), panelX + 14, panelY + 12, panelWidth - 22, theme.titleColor());
        infoTextScale = InfoPanelScroll.textScale(panelWidth, minecraft.getWindow().getGuiScale());
        try {
            infoScroll.draw(graphics, slot == null || !slot.hasItem() ? -1 : slot.index,
                    panelX + INFO_PANEL_PADDING, panelY + 30, panelX + panelWidth - INFO_PANEL_PADDING,
                    panelY + INFO_TAB_HEIGHT - INFO_PANEL_PADDING, y -> renderInfoBody(graphics, slot, panelX, y, panelWidth));
        } finally {
            infoTextScale = 1F;
        }
    }

    private int renderInfoBody(GuiGraphicsExtractor graphics, Slot slot, int panelX, int startY, int panelWidth) {
        int textX = panelX + InfoPanelScroll.textInset(panelWidth);
        int lineY = startY;
        int textWidth = InfoPanelScroll.textWidth(panelWidth);

        if (slot == null || !slot.hasItem() || !(slot instanceof SlotItemHandler)) {
            lineY = drawWrapped(graphics, Component.translatable("dn.hover_for_details.desc"), textX, lineY, textWidth, theme.text(0xFFC9D0DB));
            lineY += 4;
            lineY = drawWrapped(graphics, Component.translatable("dn.alt_click_set.desc"), textX, lineY, textWidth, theme.text(0xFF99A5B5));
            lineY = drawWrapped(graphics, Component.translatable("dn.alt_arrow_move.desc"), textX, lineY, textWidth, theme.text(0xFF99A5B5));
            lineY = drawWrapped(graphics, Component.translatable("dn.middle_click_custom_extract.desc"), textX, lineY, textWidth, theme.text(0xFF99A5B5));
            lineY = drawWrapped(graphics, Component.translatable("dn.ctrl_click_change.desc"), textX, lineY, textWidth, theme.text(0xFF99A5B5));
            lineY = drawWrapped(graphics, Component.translatable("dn.p_click_toggle.desc"), textX, lineY, textWidth, theme.text(0xFF99A5B5));
            lineY += 4;
            return drawWrapped(graphics, Component.translatable("dn.upgrades_hint.desc"), textX, lineY, textWidth, theme.text(0xFF99A5B5));
        }

        int storageSlot = slot.index;
        ItemStack stack = slot.getItem();
        int itemX = textX;
        int itemY = lineY;
        textX += 20;
        int besideIconWidth = Math.max(1, textWidth - 16);
        graphics.item(stack.copyWithCount(1), itemX, lineY);
        lineY = drawWrapped(graphics, Component.translatable("dn.slot.desc").append(" ").append(Integer.toString(storageSlot + 1)), textX, lineY, besideIconWidth, theme.text(0xFFE8EDF5));
        lineY = drawWrapped(graphics, stack.getHoverName(), textX, lineY, besideIconWidth, theme.text(0xFFFFFFFF));
        lineY = Math.max(lineY, itemY + 16) + 4;
        lineY = drawWrapped(graphics, label("dn.count.desc", countText(stack)), textX - 20, lineY, textWidth, theme.text(0xFFE8EDF5));
        lineY = drawWrapped(graphics, label("dn.extract.desc", menu.getDankInventory().getExtractionTooltip(storageSlot)), textX - 20, lineY, textWidth, theme.text(0xFFE8EDF5));
        int voidLimit = menu.getDankInventory().getVoidLimit(storageSlot);
        if (voidLimit > 0) {
            lineY = drawWrapped(graphics, Component.translatable("dn.void_above.line", String.format(java.util.Locale.ROOT, "%,d", voidLimit)), textX - 20, lineY, textWidth, theme.text(0xFFE8EDF5));
        }
        lineY = drawWrapped(graphics, label("dn.place.desc", menu.getDankInventory().getPlacementMode(storageSlot).tooltip()), textX - 20, lineY, textWidth, theme.text(0xFFE8EDF5));
        lineY = drawWrapped(graphics, label("dn.tag_matching.desc", tagText(storageSlot)), textX - 20, lineY, textWidth, theme.text(0xFFE8EDF5));
        return renderUpgradeSummary(graphics, panelX, startY + INFO_TAB_HEIGHT - 30 - INFO_PANEL_PADDING, lineY, panelWidth);
    }

    private Slot getContextSlot() {
        Slot hovered = hoveredSlot();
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
        // The Info panel always gives the exact count; slot icons are the compact ones.
        return Component.literal(DeepNullCountFormatter.formatExact(stack.getCount()));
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

    public boolean isStorageItemSlot(Slot slot) {
        return slot instanceof SlotItemHandler && slot.index >= 0 && slot.index < menu.getStorageSlotCount();
    }

    public String compactSlotCountText(ItemStack stack) {
        if (menu.getDankInventory().supportsLocking() && menu.getDankInventory().isLocked()) {
            return "inf";
        }
        // Holding Shift shows exact counts on the slots too.
        return DeepNullConfig.showFullDeepNullCounts() || isShiftDown()
                ? DeepNullCountFormatter.formatExact(stack.getCount())
                : DeepNullCountFormatter.formatCompact(stack.getCount());
    }

    private void renderStorageCountOverlay(GuiGraphicsExtractor graphics, Slot slot, String overlay) {
        if (customExtractionBox != null && customExtractionBox.isVisible()) {
            Rect2i popup = customExtractionPopupBounds();
            Rect2i slotRect = new Rect2i(leftPos + slot.x, topPos + slot.y, 16, 16);
            if (intersects(popup, slotRect)) {
                return;
            }
        }
        int textWidth = font.width(overlay);
        // Long exact counts (128,000) shrink further so they stay inside the slot.
        float scale = Math.min(overlay.length() <= 3 ? 0.75F : 0.6F, 16.0F / Math.max(1, textWidth));
        int drawX = slot.x + 16 - Math.round(textWidth * scale) - 1;
        int drawY = slot.y + 16 - Math.round(font.lineHeight * scale);
        graphics.pose().pushMatrix();
        graphics.pose().translate(drawX, drawY);
        graphics.pose().scale(scale, scale);
        graphics.text(font, overlay, 0, 0, 0xFFFFFFFF, true);
        graphics.pose().popMatrix();
    }

    private Component chargingLabel() {
        return Component.translatable(menu.isChargingEnabledDisplayed() ? "dn.charging_on.desc" : "dn.charging_off.desc");
    }

    private Component transferLockLabel() {
        return ClientUiText.transferOutputModeMessage(false, menu.getDankInventory().getTransferOutputMode());
    }

    public TransferOutputMode toggleTransferOutputMode() {
        TransferOutputMode next = menu.getDankInventory().cycleTransferOutputMode();
        PacketDistributor.sendToServer(new DeepNullPayloads.MenuTransferModePayload(next.ordinal()));
        return next;
    }

    public TransferDirectionMode toggleTransferDirectionMode() {
        TransferDirectionMode next = menu.getDankInventory().cycleTransferDirectionMode();
        PacketDistributor.sendToServer(new DeepNullPayloads.MenuTransferDirectionPayload(next.ordinal()));
        return next;
    }

    private int drawWrapped(GuiGraphicsExtractor graphics, Component component, int x, int y, int maxWidth, int color) {
        return InfoPanelScroll.drawWrapped(graphics, font, component, x, y, maxWidth, color, INFO_PANEL_LINE_HEIGHT, infoTextScale);
    }

    private int renderUpgradeSummary(GuiGraphicsExtractor graphics, int panelX, int footerBottom, int textBottom, int panelWidth) {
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
            graphics.item(upgradeIcon(installed.get(index)), x, y);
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
            case FUZZY -> new ItemStack(ModItems.FUZZY_UPGRADE.get());
            case UNLIMITED_WATER -> new ItemStack(ModItems.UNLIMITED_WATER_UPGRADE.get());
            case UNLIMITED_LAVA -> new ItemStack(ModItems.UNLIMITED_LAVA_UPGRADE.get());
            case BALLOON -> new ItemStack(ModItems.BALLOON_UPGRADE.get());
        };
    }

    private void renderIconButtons(GuiGraphicsExtractor graphics) {
        boolean locked = menu.getDankInventory().getTransferOutputMode().isLocked();
        drawTab(graphics, railTop(), (x, y) -> renderIconButton(graphics, INFO_BUTTON_TEXTURE, x, y, INFO_BUTTON_V, NullTheme.RailGlyph.INFO));
        drawTab(graphics, railTop() + 21, (x, y) -> renderIconButton(graphics, locked ? LOCK_BUTTON_ON_TEXTURE : LOCK_BUTTON_OFF_TEXTURE, x, y, LOCK_BUTTON_V,
                locked ? NullTheme.RailGlyph.LOCK_ON : NullTheme.RailGlyph.LOCK_OFF));
        drawTab(graphics, railTop() + 42, (x, y) -> renderIconButton(graphics, UPGRADE_BUTTON_TEXTURE, x, y, UPGRADE_BUTTON_V, NullTheme.RailGlyph.UPGRADE));
        if (menu.hasEnergyUpgrade()) {
            boolean charging = menu.isChargingEnabledDisplayed();
            drawTab(graphics, railTop() + 63, (x, y) -> renderIconButton(
                    graphics,
                    charging ? CHARGING_BUTTON_ON_TEXTURE : CHARGING_BUTTON_OFF_TEXTURE,
                    x,
                    y,
                    CHARGING_BUTTON_V,
                    charging ? NullTheme.RailGlyph.CHARGING_ON : NullTheme.RailGlyph.CHARGING_OFF
            ));
        }
        if (menu.hasUpgrade(DeepNullUpgradeType.STONEWORKS)) {
            drawTab(graphics, stoneworksButtonY(), (x, y) -> renderIconButton(graphics, STONEWORKS_BUTTON_TEXTURE, x, y, STONEWORKS_BUTTON_V, NullTheme.RailGlyph.STONEWORKS));
        }
        if (menu.hasUpgrade(DeepNullUpgradeType.FUZZY)) {
            drawTab(graphics, fuzzyButtonY(), (x, y) -> renderPlainTab(graphics, FUZZY_BUTTON_TEXTURE, x, y, NullTheme.RailGlyph.FUZZY));
        }
        if (isDocked()) {
            drawTab(graphics, dockSidesButtonY(), (x, y) -> renderPlainTab(graphics, DOCK_SIDES_BUTTON_TEXTURE, x, y, NullTheme.RailGlyph.DOCK_SIDES));
            drawTab(graphics, dockAccessButtonY(), (x, y) -> renderPlainTab(graphics, DOCK_ACCESS_BUTTON_TEXTURE, x, y, NullTheme.RailGlyph.DOCK_ACCESS));
        }
        drawTab(graphics, themeButtonY(), (x, y) -> ThemeSwitch.renderButton(graphics, theme, x, y));
    }

    private void renderPlainTab(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, NullTheme.RailGlyph glyph) {
        if (theme.isLegacy()) {
            NullTheme.legacyTab(graphics, texture, x, y, 0.0F, 0.0F,
                    NullTheme.LEGACY_RAIL_WIDTH, NullTheme.LEGACY_RAIL_HEIGHT, NullTheme.LEGACY_RAIL_WIDTH, NullTheme.LEGACY_RAIL_HEIGHT);
        } else {
            theme.railTab(graphics, x, y, glyph);
        }
    }

    /**
     * Draws one side tab at its place on the rail. A tab in the left column (tabs that would run past the bottom of
     * a short screen) is drawn mirrored about the panel's centre, so it tucks under the panel's left edge.
     */
    private void drawTab(GuiGraphicsExtractor graphics, int logicalY, TabDraw draw) {
        boolean left = isLeftTab(logicalY);
        NullTheme.setLeftTab(left);
        try {
            draw.draw(tabX(logicalY), tabY(logicalY));
        } finally {
            NullTheme.setLeftTab(false);
        }
    }

    @FunctionalInterface
    private interface TabDraw {
        void draw(int x, int y);
    }

    private boolean isDocked() {
        return menu.getDockPos() != null;
    }

    /** The Dock Sides tab sits under Fuzzy (or where it would be), on docked Nulls only. */
    private int dockSidesButtonY() {
        return menu.hasUpgrade(DeepNullUpgradeType.FUZZY) ? fuzzyButtonY() + 21 : fuzzyButtonY();
    }

    /** The Dock Access tab sits under Dock Sides. */
    private int dockAccessButtonY() {
        return dockSidesButtonY() + 21;
    }

    private void renderIconButton(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int v, NullTheme.RailGlyph glyph) {
        if (theme.isLegacy()) {
            NullTheme.legacyTab(graphics, texture, x, y, TAB_BUTTON_U, v, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT, 256, 256);
        } else {
            theme.railTab(graphics, x, y, glyph);
        }
    }

    private int railX() {
        return theme.railX(leftPos, baseImageWidth);
    }

    /** How far the rail reaches past the panel's right edge. */
    private int railReach() {
        return theme.isLegacy() ? TAB_BUTTON_WIDTH : railX() + railW() + 1 - leftPos - baseImageWidth;
    }

    private int railW() {
        return theme.railWidth();
    }

    private int railH() {
        return theme.railHeight();
    }

    private int tabCount() {
        return 3 + (menu.hasEnergyUpgrade() ? 1 : 0) + (menu.hasUpgrade(DeepNullUpgradeType.STONEWORKS) ? 1 : 0) + (menu.hasUpgrade(DeepNullUpgradeType.FUZZY) ? 1 : 0)
                + (isDocked() ? 2 : 0) + 1;
    }

    /** How many tabs fit along the panel's right edge; the rest go to a column on the left. */
    private int rightTabCount() {
        int fit = Math.max(1, (imageHeight - railH()) / 21 + 1);
        return Math.min(tabCount(), fit);
    }

    private int leftTabCount() {
        return tabCount() - rightTabCount();
    }

    private int columnTop(int tabs) {
        int column = (tabs - 1) * 21 + railH();
        // Always centred on the screen's height, in every theme and GUI scale.
        return topPos + (imageHeight - column) / 2;
    }

    /**
     * Logical top of the tab list: every tab's logical y is railTop() + index * 21. tabX/tabY place it in the right
     * column, or in the left column when it would run past the bottom of the panel.
     */
    private int railTop() {
        return columnTop(tabCount());
    }

    private int tabIndex(int logicalY) {
        return Math.floorDiv(logicalY - railTop(), 21);
    }

    private boolean isLeftTab(int logicalY) {
        return tabIndex(logicalY) >= rightTabCount();
    }

    private int tabX(int logicalY) {
        return isLeftTab(logicalY) ? 2 * leftPos + baseImageWidth - railX() - railW() : railX();
    }

    private int tabY(int logicalY) {
        int index = tabIndex(logicalY);
        int right = rightTabCount();
        return index < right ? columnTop(right) + index * 21 : columnTop(tabCount() - right) + (index - right) * 21;
    }

    private boolean isWithinTab(double mouseX, double mouseY, int logicalY) {
        // An open side popup draws over any tab under it, so it takes those clicks and hovers too.
        Rect2i popup = getInfoPanelArea();
        if (popup != null && isWithin(mouseX, mouseY, popup.getX(), popup.getY(), popup.getWidth(), popup.getHeight())) {
            return false;
        }
        return isWithin(mouseX, mouseY, tabX(logicalY), tabY(logicalY), railW(), railH());
    }

    /** How far left tabs reach past the panel's left edge (0 when every tab fits on the right). */
    private int leftTabReach() {
        return leftTabCount() > 0 ? railReach() : 0;
    }

    private int themeButtonY() {
        return isDocked() ? dockAccessButtonY() + 21 : dockSidesButtonY();
    }

    /** The Fuzzy tab follows Stoneworks, or takes its place. */
    private int fuzzyButtonY() {
        if (menu.hasUpgrade(DeepNullUpgradeType.STONEWORKS)) {
            return stoneworksButtonY() + 21;
        }
        return railTop() + (menu.hasEnergyUpgrade() ? 84 : 63);
    }

    /** The energy well of the vanilla themes, beside the storage grid from its top row to the hotbar. */
    private Rect2i energyWellBounds() {
        var layout = menu.getLayout();
        int top = topPos + layout.storageY() - 1;
        int bottom = topPos + layout.hotbarY(menu.getTier().rows()) + 17;
        if (layout.isLegacy()) {
            // Legacy Reimagined keeps the legacy screen's wide energy column.
            return new Rect2i(leftPos + 6, top, 48, bottom - top);
        }
        return new Rect2i(leftPos + 8, top, 18, bottom - top);
    }

    private void renderIconButtonTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x = railX();
        if (isWithinTab(mouseX, mouseY, themeButtonY())) {
            graphics.setTooltipForNextFrame(font, ThemeSwitch.tooltip(theme), mouseX, mouseY);
        } else if (isWithinTab(mouseX, mouseY, railTop())) {
            graphics.setTooltipForNextFrame(font, Component.translatable("dn.info.desc"), mouseX, mouseY);
        } else if (isWithinTab(mouseX, mouseY, railTop() + 21)) {
            graphics.setTooltipForNextFrame(font, transferLockLabel(), mouseX, mouseY);
        } else if (isWithinTab(mouseX, mouseY, railTop() + 42)) {
            graphics.setTooltipForNextFrame(font, Component.translatable("dn.upgrades_screen.desc"), mouseX, mouseY);
        } else if (menu.hasEnergyUpgrade() && isWithinTab(mouseX, mouseY, railTop() + 63)) {
            graphics.setTooltipForNextFrame(font, chargingLabel(), mouseX, mouseY);
        } else if (menu.hasUpgrade(DeepNullUpgradeType.STONEWORKS) && isWithinTab(mouseX, mouseY, stoneworksButtonY())) {
            graphics.setTooltipForNextFrame(font, Component.translatable("upgrade.stoneworks_upgrade.installed"), mouseX, mouseY);
        } else if (menu.hasUpgrade(DeepNullUpgradeType.FUZZY) && isWithinTab(mouseX, mouseY, fuzzyButtonY())) {
            graphics.setTooltipForNextFrame(font, Component.translatable("upgrade.fuzzy_upgrade.installed"), mouseX, mouseY);
        } else if (isDocked() && isWithinTab(mouseX, mouseY, dockSidesButtonY())) {
            graphics.setTooltipForNextFrame(font, Component.translatable("dn.dock_side.tab"), mouseX, mouseY);
        } else if (isDocked() && isWithinTab(mouseX, mouseY, dockAccessButtonY())) {
            graphics.setTooltipForNextFrame(font, Component.translatable("dn.dock_access.tab"), mouseX, mouseY);
        }
    }

    private boolean handleIconButtonClick(MouseButtonEvent event) {
        if (!ClientModEvents.isPrimaryGuiButton(event.button())) {
            return false;
        }
        int x = railX();
        if (isWithinTab(event.x(), event.y(), themeButtonY())) {
            ThemeSwitch.cycle(menu);
            return true;
        }
        if (isWithinTab(event.x(), event.y(), railTop())) {
            infoPanelOpen = !infoPanelOpen;
            infoScroll.reset();
            if (infoPanelOpen) {
                stoneworksPanelOpen = false;
                fuzzyPanelOpen = false;
                dockSidesOpen = false;
                dockAccessOpen = false;
            }
            return true;
        }
        if (isWithinTab(event.x(), event.y(), railTop() + 21)) {
            toggleTransferOutputMode();
            return true;
        }
        if (isWithinTab(event.x(), event.y(), railTop() + 42)) {
            PacketDistributor.sendToServer(new DeepNullPayloads.OpenMenuViewPayload(DeepNullMenu.ViewMode.UPGRADES.ordinal()));
            return true;
        }
        if (menu.hasEnergyUpgrade() && isWithinTab(event.x(), event.y(), railTop() + 63)) {
            boolean next = !menu.isChargingEnabledDisplayed();
            menu.getDankInventory().setChargingEnabled(next);
            PacketDistributor.sendToServer(new DeepNullPayloads.MenuChargingPayload(next));
            return true;
        }
        if (menu.hasUpgrade(DeepNullUpgradeType.FUZZY) && isWithinTab(event.x(), event.y(), fuzzyButtonY())) {
            fuzzyPanelOpen = !fuzzyPanelOpen;
            fuzzyTagBox.setFocused(false);
            fuzzyTagBoxSlot = -2;
            if (fuzzyPanelOpen) {
                infoPanelOpen = false;
                dockSidesOpen = false;
                dockAccessOpen = false;
                stoneworksPanelOpen = false;
                if (stoneworksAmountBox != null) {
                    stoneworksAmountBox.setFocused(false);
                }
                updateStoneworksAmountBox();
                fuzzySlot = firstFuzzySlot();
            }
            return true;
        }
        if (isDocked() && isWithinTab(event.x(), event.y(), dockSidesButtonY())) {
            dockSidesOpen = !dockSidesOpen;
            dockSidesPanel.stopEditing();
            if (dockSidesOpen) {
                dockAccessOpen = false;
                infoPanelOpen = false;
                fuzzyPanelOpen = false;
                stoneworksPanelOpen = false;
                if (stoneworksAmountBox != null) {
                    stoneworksAmountBox.setFocused(false);
                }
                updateStoneworksAmountBox();
            }
            return true;
        }
        if (isDocked() && isWithinTab(event.x(), event.y(), dockAccessButtonY())) {
            dockAccessOpen = !dockAccessOpen;
            if (dockAccessOpen) {
                dockSidesOpen = false;
                dockSidesPanel.stopEditing();
                infoPanelOpen = false;
                fuzzyPanelOpen = false;
                stoneworksPanelOpen = false;
                if (stoneworksAmountBox != null) {
                    stoneworksAmountBox.setFocused(false);
                }
                updateStoneworksAmountBox();
            }
            return true;
        }
        if (menu.hasUpgrade(DeepNullUpgradeType.STONEWORKS) && isWithinTab(event.x(), event.y(), stoneworksButtonY())) {
            stoneworksPanelOpen = !stoneworksPanelOpen;
            if (stoneworksPanelOpen) {
                infoPanelOpen = false;
                fuzzyPanelOpen = false;
                dockSidesOpen = false;
                dockAccessOpen = false;
                syncStoneworksAmountBox();
            } else if (stoneworksAmountBox != null) {
                stoneworksAmountBox.setFocused(false);
            }
            updateStoneworksAmountBox();
            return true;
        }
        return false;
    }

    /** Makes room for an open side panel in a narrow window. */
    private void slideForSidePanel() {
        int target = SidePanelSlide.leftPos(width, baseImageWidth, getInfoPanelArea() != null, railReach(), leftTabReach(), NullShortcutController.LEFT_RAIL_WIDTH);
        int distance = target - leftPos;
        if (distance != 0) {
            leftPos = target;
            updateScreenPositions(); // moves the slot widgets
            SidePanelSlide.moveButtons(children(), distance);
            customExtractionAnchorX += distance;
            updateStoneworksAmountBox();
            updateCustomExtractionBox();
        }
    }

    private int infoPanelX() {
        int rightSide = leftPos + baseImageWidth + railReach() + 4;
        if (rightSide + INFO_TAB_WIDTH <= width - 4) {
            return rightSide;
        }
        return Math.max(4, leftPos - INFO_TAB_WIDTH - railReach() - 4);
    }

    private int infoPanelY() {
        return topPos + 4;
    }

    private int stoneworksButtonY() {
        return railTop() + (menu.hasEnergyUpgrade() ? 84 : 63);
    }

    /** The column of side tabs (Info, Output mode, Upgrades, Charging, Stoneworks) on the screen's right edge. */
    public Rect2i getSideTabArea() {
        int right = rightTabCount();
        return new Rect2i(railX(), columnTop(right), railW(), (right - 1) * 21 + railH());
    }

    /** The column of tabs that didn't fit on the right, beside the panel's left edge; null when there is none. */
    public @org.jetbrains.annotations.Nullable Rect2i getLeftSideTabArea() {
        int left = leftTabCount();
        if (left <= 0) {
            return null;
        }
        return new Rect2i(2 * leftPos + baseImageWidth - railX() - railW(), columnTop(left), railW(), (left - 1) * 21 + railH());
    }

    public Rect2i getInfoPanelArea() {
        if (!infoPanelOpen && !stoneworksPanelOpen && !(fuzzyPanelOpen && menu.hasUpgrade(DeepNullUpgradeType.FUZZY)) && !(dockSidesOpen && isDocked()) && !(dockAccessOpen && isDocked())) {
            return null;
        }
        if (infoPanelOpen) return InfoPanelScroll.bounds(width, leftPos, baseImageWidth, infoPanelY(), INFO_TAB_WIDTH, INFO_TAB_HEIGHT, railReach());
        return new Rect2i(infoPanelX(), infoPanelY(), INFO_TAB_WIDTH, INFO_TAB_HEIGHT);
    }

    public Rect2i getShortcutRailArea() {
        return shortcutController.railArea(leftPos, topPos, baseImageWidth, imageHeight, SHORTCUT_ACTIONS, getInfoPanelArea());
    }

    // ---- Fuzzy panel ----

    private static final int FUZZY_TEXT_WIDTH = INFO_TAB_WIDTH - 28;
    private static final int FUZZY_SELECT_Y = 28;
    private static final int FUZZY_COMPONENTS_Y = 50;
    private static final int FUZZY_TAG_Y = 98;
    private static final int FUZZY_BUTTON_HEIGHT = 14;

    private int firstFuzzySlot() {
        DeepNullInventory inventory = menu.getDankInventory();
        int selected = inventory.getSelectedSlot();
        if (selected >= 0 && selected < inventory.getSlots() && !inventory.getStackInSlot(selected).isEmpty()) {
            return selected;
        }
        return nextFuzzySlot(-1, true);
    }

    private int nextFuzzySlot(int from, boolean forward) {
        DeepNullInventory inventory = menu.getDankInventory();
        int slots = inventory.getSlots();
        for (int step = 1; step <= slots; step++) {
            int slot = Math.floorMod(from + (forward ? step : -step), slots);
            if (!inventory.getStackInSlot(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    private boolean fuzzySlotValid() {
        DeepNullInventory inventory = menu.getDankInventory();
        return fuzzySlot >= 0 && fuzzySlot < inventory.getSlots() && !inventory.getStackInSlot(fuzzySlot).isEmpty();
    }

    private void renderFuzzyPanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int panelX = infoPanelX();
        int panelY = infoPanelY();
        int textX = panelX + 14;
        ThemedParts.sidePanel(graphics, theme, INFO_TAB_TEXTURE, panelX, panelY, INFO_TAB_WIDTH);
        graphics.text(font, Component.translatable("dn.fuzzy.title"), textX, panelY + 12, theme.titleColor(), false);
        renderPopupClose(graphics, mouseX, mouseY);
        if (!fuzzySlotValid()) {
            fuzzySlot = firstFuzzySlot();
        }
        if (!fuzzySlotValid()) {
            drawWrapped(graphics, Component.translatable("dn.fuzzy.no_slot"), textX, panelY + 30, theme.text(0xFFC9D0DB));
            return;
        }
        DeepNullInventory inventory = menu.getDankInventory();
        int selectY = panelY + FUZZY_SELECT_Y;
        fuzzyButton(graphics, mouseX, mouseY, textX, selectY + 2, 12, "<");
        graphics.item(inventory.getStackInSlot(fuzzySlot), textX + 16, selectY);
        graphics.text(font, Component.translatable("dn.fuzzy.slot", fuzzySlot + 1), textX + 36, selectY + 5, theme.bodyColor(), false);
        fuzzyButton(graphics, mouseX, mouseY, textX + FUZZY_TEXT_WIDTH - 12, selectY + 2, 12, ">");

        boolean ignore = inventory.isFuzzyIgnoringComponents(fuzzySlot);
        Component componentsLabel = Component.translatable("dn.fuzzy.components",
                Component.translatable(ignore ? "dn.fuzzy.components.ignore" : "dn.fuzzy.components.exact"));
        fuzzyButton(graphics, mouseX, mouseY, textX, panelY + FUZZY_COMPONENTS_Y, FUZZY_TEXT_WIDTH, componentsLabel.getString());
        boolean tagged = !inventory.getFuzzyTag(fuzzySlot).isEmpty();
        drawWrapped(graphics, Component.translatable((ignore ? "dn.fuzzy.components.help.ignore" : "dn.fuzzy.components.help.exact") + (tagged ? "_tag" : "")),
                textX, panelY + FUZZY_COMPONENTS_Y + 17, theme.text(0xFFC9D0DB));

        String tag = inventory.getFuzzyTag(fuzzySlot);
        fuzzyTagBox.sync(inventory.fuzzyTagChoices(fuzzySlot), tag, fuzzyTagBoxSlot != fuzzySlot);
        fuzzyTagBoxSlot = fuzzySlot;
        fuzzyTagBox.render(graphics, theme, textX, panelY + FUZZY_TAG_Y, FUZZY_TEXT_WIDTH, mouseX, mouseY, 0.0F);
        int hintY = panelY + FUZZY_TAG_Y + FuzzyTagBox.BOX_HEIGHT + 1 + FuzzyTagBox.LIST_HEIGHT + 3;
        InfoPanelScroll.fittedText(graphics, font, Component.translatable(fuzzyTagBox.isFocused() ? "dn.fuzzy.tag.keys" : "dn.fuzzy.tag.help"),
                textX, hintY, FUZZY_TEXT_WIDTH, theme.mutedColor());
        String hoveredTag = fuzzyTagBox.hoveredTag(textX, panelY + FUZZY_TAG_Y, FUZZY_TEXT_WIDTH, mouseX, mouseY);
        if (hoveredTag != null) {
            graphics.setTooltipForNextFrame(font, font.split(Component.literal("#" + hoveredTag), 220), mouseX, mouseY);
        } else if (isWithin(mouseX, mouseY, textX, panelY + FUZZY_TAG_Y, FUZZY_TEXT_WIDTH, FuzzyTagBox.BOX_HEIGHT)) {
            graphics.setTooltipForNextFrame(font, font.split(Component.translatable(tag.isEmpty() ? "dn.fuzzy.tag.help.none" : "dn.fuzzy.tag.help.set"), 180), mouseX, mouseY);
        } else if (isWithin(mouseX, mouseY, textX, panelY + FUZZY_COMPONENTS_Y, FUZZY_TEXT_WIDTH, FUZZY_BUTTON_HEIGHT)) {
            graphics.setTooltipForNextFrame(font, font.split(Component.translatable("dn.fuzzy.components.tooltip"), 180), mouseX, mouseY);
        }
    }

    private void fuzzyButton(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int x, int y, int width, String label) {
        boolean hovered = isWithin(mouseX, mouseY, x, y, width, FUZZY_BUTTON_HEIGHT);
        ThemedParts.button(graphics, theme, font, x, y, width, FUZZY_BUTTON_HEIGHT, label, hovered, true);
    }

    /** Close box in the top-right corner of the Fuzzy and Stoneworks popups. */
    private int popupCloseX() {
        return infoPanelX() + INFO_TAB_WIDTH - ThemedParts.closeSize(theme) - 8;
    }

    private int popupCloseY() {
        return infoPanelY() + 11;
    }

    private void renderPopupClose(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        ThemedParts.closeButton(graphics, theme, popupCloseX(), popupCloseY(),
                isWithin(mouseX, mouseY, popupCloseX(), popupCloseY(), ThemedParts.closeSize(theme), ThemedParts.closeSize(theme)));
    }

    private void drawWrapped(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
        int lineY = y;
        for (net.minecraft.util.FormattedCharSequence line : font.split(text, FUZZY_TEXT_WIDTH)) {
            graphics.text(font, line, x, lineY, color, false);
            lineY += font.lineHeight;
        }
    }

    private boolean handleFuzzyPanelClick(MouseButtonEvent event) {
        if (!menu.hasUpgrade(DeepNullUpgradeType.FUZZY) || !isWithin(event.x(), event.y(), infoPanelX(), infoPanelY(), INFO_TAB_WIDTH, INFO_TAB_HEIGHT)) {
            fuzzyTagBox.setFocused(false);
            return false;
        }
        if (!fuzzySlotValid()) {
            return true;
        }
        DeepNullInventory inventory = menu.getDankInventory();
        int textX = infoPanelX() + 14;
        int panelY = infoPanelY();
        int selectY = panelY + FUZZY_SELECT_Y + 2;
        boolean right = ClientModEvents.containerClickButton(event.button()) == 1;
        if (isWithin(event.x(), event.y(), textX, selectY, 12, FUZZY_BUTTON_HEIGHT)) {
            fuzzySlot = nextFuzzySlot(fuzzySlot, false);
            return true;
        }
        if (isWithin(event.x(), event.y(), textX + FUZZY_TEXT_WIDTH - 12, selectY, 12, FUZZY_BUTTON_HEIGHT)) {
            fuzzySlot = nextFuzzySlot(fuzzySlot, true);
            return true;
        }
        boolean ignore = inventory.isFuzzyIgnoringComponents(fuzzySlot);
        String tag = inventory.getFuzzyTag(fuzzySlot);
        if (isWithin(event.x(), event.y(), textX, panelY + FUZZY_COMPONENTS_Y, FUZZY_TEXT_WIDTH, FUZZY_BUTTON_HEIGHT)) {
            sendFuzzy(!ignore, tag);
            return true;
        }
        if (fuzzyTagBox.click(textX, panelY + FUZZY_TAG_Y, FUZZY_TEXT_WIDTH, event.x(), event.y())) {
            return true;
        }
        return true;
    }

    private void sendFuzzy(boolean ignoreComponents, String tag) {
        menu.getDankInventory().setFuzzySettings(fuzzySlot, ignoreComponents, tag);
        PacketDistributor.sendToServer(new DeepNullPayloads.MenuFuzzyPayload(fuzzySlot, ignoreComponents, tag));
    }

    private void renderStoneworksPanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int panelX = infoPanelX();
        int panelY = infoPanelY();
        int textX = panelX + 14;

        ThemedParts.sidePanel(graphics, theme, INFO_TAB_TEXTURE, panelX, panelY, INFO_TAB_WIDTH);
        graphics.text(font, Component.translatable("dn.stoneworks.title"), textX, panelY + 12, theme.titleColor(), false);
        renderPopupClose(graphics, mouseX, mouseY);
        graphics.text(font, Component.translatable("dn.stoneworks_amount.desc"), textX, panelY + 30, theme.text(0xFFC9D0DB), false);
        renderStoneworksAmountEditor(graphics);
        graphics.text(font, Component.translatable("dn.stoneworks_outputs.desc"), textX, panelY + 64, theme.text(0xFFC9D0DB), false);

        List<StoneworksMaterial> materials = menu.getVisibleStoneworksMaterials();
        int startX = textX;
        int startY = panelY + STONEWORKS_GRID_START_Y;
        for (int index = 0; index < materials.size(); index++) {
            StoneworksMaterial material = materials.get(index);
            int x = startX + (index % STONEWORKS_GRID_COLUMNS) * STONEWORKS_GRID_SPACING;
            int y = startY + (index / STONEWORKS_GRID_COLUMNS) * STONEWORKS_GRID_SPACING;
            ItemStack displayStack = menu.getStoneworksDisplayStack(material);
            if (!displayStack.isEmpty()) {
                graphics.item(displayStack, x, y);
            }
            if (menu.isStoneworksMonitoring(material)) {
                graphics.outline(x - 1, y - 1, 18, 18, 0xFFE7F2FF);
            } else {
                graphics.fill(x, y, x + 16, y + 16, 0xAA000000);
            }
        }
    }

    private void renderStoneworksTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        StoneworksMaterial material = stoneworksMaterialAt(mouseX, mouseY);
        if (material == null) {
            return;
        }

        ItemStack displayStack = menu.getStoneworksDisplayStack(material);
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(displayStack.isEmpty() ? Component.literal(material.name()) : displayStack.getHoverName());
        tooltip.add(Component.translatable(menu.isStoneworksMonitoring(material) ? "dn.monitoring_on.desc" : "dn.monitoring_off.desc"));
        if (material == StoneworksMaterial.GLASS && !menu.hasUpgrade(DeepNullUpgradeType.AUTO_SMELTING)) {
            tooltip.add(Component.translatable("dn.stoneworks_glass_needs_smelting.desc").withStyle(ChatFormatting.GRAY));
        }
        graphics.setComponentTooltipForNextFrame(font, tooltip, mouseX, mouseY);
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
        stoneworksAmountBox.setVisible(stoneworksPanelOpen && menu.hasUpgrade(DeepNullUpgradeType.STONEWORKS));
        stoneworksAmountBox.active = stoneworksAmountBox.isVisible();
        Rect2i bounds = stoneworksDialogBounds();
        stoneworksAmountBox.setX(bounds.getX() + DIALOGUE_TEXT_PADDING_X);
        stoneworksAmountBox.setY(bounds.getY() + DIALOGUE_TEXT_PADDING_Y + 3);
        if (!stoneworksAmountBox.isVisible()) {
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
        customExtractionBox.setVisible(true);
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
        String voidLimit = voidLimitTouched ? voidLimitBox.getValue() : null;
        voidLimitTouched = false;
        if (changed) {
            PacketDistributor.sendToServer(new DeepNullPayloads.ExtractionEditUndoPayload(menu.containerId, activeExtractionEditId));
        }
        openCustomExtractionEditor(slot, anchorX, anchorY, !customExtractionApplyAll);
        if (changed && customExtractionSlot == slot) {
            pendingExtractionCarry = new ExtractionCarry(mode, amount);
        }
        if (customExtractionSlot == slot) {
            pendingVoidLimitCarry = voidLimit;
        }
    }

    private void closeCustomExtractionEditor(boolean retainChanges) {
        if (customExtractionBox == null) {
            return;
        }
        if (retainChanges) {
            sendVoidLimit();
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
        customExtractionBox.setVisible(false);
        customExtractionBox.active = false;
        voidLimitTouched = false;
        pendingVoidLimitCarry = null;
        voidLimitBox.setFocused(false);
        voidLimitBox.setVisible(false);
        voidLimitBox.active = false;
    }

    private void onVoidLimitChanged(String value) {
        if (suppressVoidLimitResponder || !extractionEditReady || customExtractionSlot < 0 || customExtractionSlot >= menu.getStorageSlotCount()) {
            return;
        }
        voidLimitTouched = true;
        int capacity = menu.getDankInventory().getSlotLimit(customExtractionSlot);
        if (!value.isEmpty() && Long.parseLong(value) > capacity) {
            setVoidLimitBoxValue(capacity);
        }
    }

    /** Empty and 0 both mean off. */
    private void setVoidLimitBoxValue(int limit) {
        suppressVoidLimitResponder = true;
        voidLimitBox.setValue(limit <= 0 ? "" : Integer.toString(limit));
        suppressVoidLimitResponder = false;
    }

    private void resetVoidLimitBox() {
        setVoidLimitBoxValue(menu.getDankInventory().getVoidLimit(customExtractionSlot));
    }

    private void sendVoidLimit() {
        if (!voidLimitTouched || !extractionEditReady || activeExtractionEditId == Long.MIN_VALUE) {
            return;
        }
        PacketDistributor.sendToServer(new DeepNullPayloads.ExtractionEditVoidLimitPayload(
                menu.containerId, activeExtractionEditId, parseNumericBox(voidLimitBox, 0)));
    }

    private void updateCustomExtractionBox() {
        if (customExtractionBox == null) {
            return;
        }
        if (customExtractionSlot < 0 || customExtractionSlot >= menu.getStorageSlotCount()) {
            customExtractionBox.setVisible(false);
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
        customExtractionBox.setVisible(true);
        customExtractionBox.active = extractionEditReady;
        Rect2i voidField = voidLimitFieldBounds();
        voidLimitBox.setX(voidField.getX() + EXTRACT_FIELD_INSET);
        voidLimitBox.setY(voidField.getY() + (voidField.getHeight() - font.lineHeight) / 2);
        voidLimitBox.setVisible(true);
        voidLimitBox.active = extractionEditReady;
    }


    private void renderStoneworksAmountEditor(GuiGraphicsExtractor graphics) {
        if (stoneworksAmountBox == null || !stoneworksAmountBox.isVisible()) {
            return;
        }
        Rect2i bounds = stoneworksDialogBounds();
        renderDialogue(graphics, bounds, stoneworksAmountBox.isFocused());
        if (theme.isLegacy()) {
            renderStepButton(graphics, stoneworksMinusButtonBounds(), MINUS_BUTTON_TEXTURE, MINUS_BUTTON_U, MINUS_BUTTON_V);
            renderStepButton(graphics, stoneworksPlusButtonBounds(), PLUS_BUTTON_TEXTURE, PLUS_BUTTON_U, PLUS_BUTTON_V);
        } else {
            for (boolean plus : new boolean[]{false, true}) {
                Rect2i b = plus ? stoneworksPlusButtonBounds() : stoneworksMinusButtonBounds();
                NullTheme.RailGlyph glyph = plus ? NullTheme.RailGlyph.PLUS : NullTheme.RailGlyph.MINUS;
                theme.button(graphics, b.getX(), b.getY(), b.getWidth(), b.getHeight(), false, true);
                theme.glyph(graphics, glyph.sprite(), glyph.width(), glyph.height(), b.getX(), b.getY(), b.getWidth(), b.getHeight());
            }
        }
    }

    private void renderCustomExtractionEditor(GuiGraphicsExtractor graphics) {
        if (customExtractionBox == null || !customExtractionBox.isVisible()) {
            return;
        }
        Rect2i popup = customExtractionPopupBounds();
        Rect2i dialog = customExtractionDialogBounds();
        if (theme.isLegacy()) {
            graphics.fill(popup.getX(), popup.getY(), popup.getX() + popup.getWidth(), popup.getY() + popup.getHeight(), 0xF0121820);
            graphics.outline(popup.getX(), popup.getY(), popup.getWidth(), popup.getHeight(), selectedPaletteColor(0xFF));
        } else {
            theme.panel(graphics, popup.getX(), popup.getY(), popup.getWidth(), popup.getHeight());
        }
        Component heading = Component.translatable("dn.custom_extract_limit.desc");
        graphics.text(font, heading, popup.getX() + 8, popup.getY() + 6, theme.titleColor(), false);
        // Apply All sits on the heading row as a toggle, so it can be found without knowing Ctrl+Middle-click.
        Rect2i applyAllBounds = customExtractionApplyAllBounds();
        graphics.fill(applyAllBounds.getX(), applyAllBounds.getY(), applyAllBounds.getX() + applyAllBounds.getWidth(),
                applyAllBounds.getY() + applyAllBounds.getHeight(), customExtractionApplyAll ? 0xFF2C4A6B : 0xFF1B222A);
        graphics.outline(applyAllBounds.getX(), applyAllBounds.getY(), applyAllBounds.getWidth(), applyAllBounds.getHeight(),
                customExtractionApplyAll ? 0xFF9EC7FF : EXTRACT_TRACK_COLOR);
        InfoPanelScroll.fittedText(graphics, font, Component.translatable("dn.apply_all.desc"), applyAllBounds.getX() + 4,
                applyAllBounds.getY() + 2, applyAllBounds.getWidth() - 8, customExtractionApplyAll ? 0xFF9EC7FF : 0xFFFFFFFF);
        Component modeLabel = customExtractionMode.tooltip(parseCustomExtractionAmount());
        InfoPanelScroll.fittedText(graphics, font, modeLabel, popup.getX() + 8, popup.getY() + 17, popup.getWidth() - 32, theme.text(0xFFBAC6D4));

        Rect2i slider = customExtractionSliderBounds();
        int centerY = slider.getY() + slider.getHeight() / 2;
        graphics.fill(slider.getX(), centerY - 1, slider.getX() + slider.getWidth(), centerY + 1, EXTRACT_TRACK_COLOR);
        for (int index = 0; index < NullExtractionPresets.stopCount(); index++) {
            int x = extractionStopX(slider, index);
            graphics.fill(x - 2, centerY - 2, x + 3, centerY + 3, 0xFF718292);
        }
        int selectedIndex = NullExtractionPresets.indexOf(customExtractionMode, parseCustomExtractionAmount());
        int selectedX = extractionStopX(slider, selectedIndex);
        graphics.fill(selectedX - 3, centerY - 3, selectedX + 4, centerY + 4, selectedPaletteColor(0xFF));
        graphics.text(font, Component.literal("\uD83D\uDD12"), extractionStopX(slider, NullExtractionPresets.stopCount() - 1) - 3, slider.getY() - 10, theme.text(0xFFFFFFFF), false);

        renderEditorField(graphics, dialog, customExtractionBox);
        Rect2i voidField = voidLimitFieldBounds();
        Component voidLabel = Component.translatable("dn.void_above.desc");
        int voidLabelWidth = Math.min(font.width(voidLabel), popup.getWidth() - 16);
        InfoPanelScroll.fittedText(graphics, font, voidLabel, popup.getX() + (popup.getWidth() - voidLabelWidth) / 2,
                popup.getY() + VOID_LABEL_Y, voidLabelWidth, theme.titleColor());
        renderEditorField(graphics, voidField, voidLimitBox);
        drawEditorButton(graphics, customExtractionUndoButtonBounds(), Component.translatable("dn.undo.desc"), extractionEditReady);
        drawEditorButton(graphics, customExtractionApplyButtonBounds(), Component.translatable("dn.apply.desc"), extractionEditReady);
    }

    private void renderEditorField(GuiGraphicsExtractor graphics, Rect2i field, EditBox box) {
        boolean focused = extractionEditReady && box.isFocused();
        if (theme.isLegacy()) {
            graphics.fill(field.getX(), field.getY(), field.getX() + field.getWidth(), field.getY() + field.getHeight(), 0xFF1B222A);
            graphics.outline(field.getX(), field.getY(), field.getWidth(), field.getHeight(), focused ? selectedPaletteColor(0xFF) : EXTRACT_TRACK_COLOR);
            return;
        }
        theme.well(graphics, field.getX(), field.getY(), field.getWidth(), field.getHeight());
        // The vanilla themes keep the plain sunken box, as vanilla does; the cursor shows which one is typed in.
        if (focused && !theme.isVanillaStyle()) {
            graphics.outline(field.getX(), field.getY(), field.getWidth(), field.getHeight(), selectedPaletteColor(0xFF));
        }
    }

    private void drawEditorButton(GuiGraphicsExtractor graphics, Rect2i bounds, Component label, boolean active) {
        if (!theme.isLegacy()) {
            theme.button(graphics, bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight(), false, active);
            graphics.text(font, label, bounds.getX() + (bounds.getWidth() - font.width(label)) / 2, bounds.getY() + 3,
                    active ? 0xFFFFFFFF : 0xFFA0A0A0, true);
            return;
        }
        int fill = active ? 0xFF283746 : 0xFF1B222A;
        int color = active ? 0xFFFFFFFF : 0xFF71808F;
        graphics.fill(bounds.getX(), bounds.getY(), bounds.getX() + bounds.getWidth(), bounds.getY() + bounds.getHeight(), fill);
        graphics.outline(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight(), active ? 0xFF718BA3 : 0xFF3C4854);
        graphics.text(font, label, bounds.getX() + (bounds.getWidth() - font.width(label)) / 2, bounds.getY() + 2, color, false);
    }

    private void renderDialogue(GuiGraphicsExtractor graphics, Rect2i bounds, boolean active) {
        if (!theme.isLegacy()) {
            theme.well(graphics, bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight());
            if (active) {
                graphics.outline(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight(), 0xFFFFFFFF);
            }
            return;
        }
        Identifier texture = active ? DIALOGUE_ACTIVE_TEXTURE : DIALOGUE_INACTIVE_TEXTURE;
        int u = active ? DIALOGUE_ACTIVE_U : DIALOGUE_INACTIVE_U;
        int v = active ? DIALOGUE_ACTIVE_V : DIALOGUE_INACTIVE_V;
        graphics.blit(GuiPipeline.TEXTURED, texture, bounds.getX(), bounds.getY(), u, v, DIALOGUE_WIDTH, DIALOGUE_HEIGHT, DIALOGUE_TEXTURE_SIZE, DIALOGUE_TEXTURE_SIZE);
    }

    private void renderStepButton(GuiGraphicsExtractor graphics, Rect2i bounds, Identifier texture, int u, int v) {
        graphics.blit(GuiPipeline.TEXTURED, texture, bounds.getX(), bounds.getY(), u, v, STEP_BUTTON_SIZE, STEP_BUTTON_SIZE, STEP_BUTTON_TEXTURE_SIZE, STEP_BUTTON_TEXTURE_SIZE);
    }

    private boolean handleStoneworksAmountClick(MouseButtonEvent event) {
        if (!ClientModEvents.isPrimaryGuiButton(event.button()) || stoneworksAmountBox == null || !stoneworksAmountBox.isVisible()) {
            return false;
        }
        if (isWithin(stoneworksMinusButtonBounds(), event.x(), event.y())) {
            adjustStoneworksAmount(-stoneworksDialogStep());
            stoneworksAmountBox.setFocused(true);
            return true;
        }
        if (isWithin(stoneworksPlusButtonBounds(), event.x(), event.y())) {
            adjustStoneworksAmount(stoneworksDialogStep());
            stoneworksAmountBox.setFocused(true);
            return true;
        }
        if (isWithin(stoneworksDialogBounds(), event.x(), event.y())) {
            stoneworksAmountBox.setFocused(true);
            return stoneworksAmountBox.mouseClicked(event, false);
        }
        // A click anywhere else lets go of the box, so keys work on the screen again.
        stoneworksAmountBox.setFocused(false);
        return false;
    }

    private boolean handleCustomExtractionEditorClick(MouseButtonEvent event) {
        if (!ClientModEvents.isPrimaryGuiButton(event.button()) || customExtractionBox == null || !customExtractionBox.isVisible()) {
            return false;
        }
        if (isWithin(customExtractionApplyAllBounds(), event.x(), event.y())) {
            if (extractionEditReady) {
                toggleCustomExtractionApplyAll();
            }
            return true;
        }
        if (isWithin(customExtractionApplyButtonBounds(), event.x(), event.y())) {
            closeCustomExtractionEditor(true);
            return true;
        }
        if (isWithin(customExtractionUndoButtonBounds(), event.x(), event.y())) {
            if (extractionEditReady) {
                PacketDistributor.sendToServer(new DeepNullPayloads.ExtractionEditUndoPayload(menu.containerId, activeExtractionEditId));
            }
            return true;
        }
        if (isWithin(customExtractionSliderBounds(), event.x(), event.y())) {
            if (extractionEditReady) {
                extractionSliderDragging = true;
                customExtractionBox.setFocused(false);
                voidLimitBox.setFocused(false);
                setExtractionSliderFromMouse(event.x());
            }
            return true;
        }
        if (isWithin(customExtractionDialogBounds(), event.x(), event.y())) {
            voidLimitBox.setFocused(false);
            voidLimitBox.setHighlightPos(voidLimitBox.getCursorPosition());
            customExtractionBox.setFocused(true);
            return customExtractionBox.mouseClicked(event, false);
        }
        if (isWithin(voidLimitFieldBounds(), event.x(), event.y())) {
            customExtractionBox.setFocused(false);
            customExtractionBox.setHighlightPos(customExtractionBox.getCursorPosition());
            voidLimitBox.setFocused(true);
            return voidLimitBox.mouseClicked(event, false);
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

    public boolean captureTertiaryClick(double mouseX, double mouseY) {
        tertiaryClickCaptured = handleStorageTertiary(mouseX, mouseY);
        return tertiaryClickCaptured;
    }

    private boolean handleStorageTertiary(double mouseX, double mouseY) {
        if (customExtractionBox != null && customExtractionBox.isVisible()) {
            return isWithin(customExtractionPopupBounds(), mouseX, mouseY) || findSlotAt(mouseX, mouseY) instanceof DeepNullMenu.StorageSlot;
        }
        Slot slot = findSlotAt(mouseX, mouseY);
        if (!(slot instanceof DeepNullMenu.StorageSlot)) return false;
        if (slot.hasItem()) {
            openCustomExtractionEditor(slot.index, (int) Math.round(mouseX), (int) Math.round(mouseY), ScreenActions.hasControlDown());
        } else {
            requestStorageAction(NullStorageAction.SORT, slot.index, slot.index);
        }
        return true;
    }

    public boolean releaseTertiaryClick() {
        boolean captured = tertiaryClickCaptured;
        tertiaryClickCaptured = false;
        return captured;
    }

    private int stoneworksDialogStep() {
        return isShiftDown() ? 10 : 1;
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

    private Rect2i voidLimitFieldBounds() {
        Rect2i popup = customExtractionPopupBounds();
        return new Rect2i(popup.getX() + (EXTRACT_DIALOG_WIDTH - EXTRACT_FIELD_WIDTH) / 2, popup.getY() + VOID_FIELD_Y, EXTRACT_FIELD_WIDTH, EXTRACT_FIELD_HEIGHT);
    }

    private Rect2i voidLimitRowBounds() {
        Rect2i popup = customExtractionPopupBounds();
        return new Rect2i(popup.getX() + 4, popup.getY() + VOID_LABEL_Y - 1, popup.getWidth() - 8, VOID_FIELD_Y + EXTRACT_FIELD_HEIGHT - VOID_LABEL_Y + 1);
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

    private static String sanitizeDigits(EditBox box, String value) {
        StringBuilder sanitized = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (Character.isDigit(character)) {
                sanitized.append(character);
            }
        }
        String normalized = sanitized.toString();
        if (!normalized.equals(value)) {
            box.setValue(normalized);
        }
        return normalized;
    }

    private int getReorderSourceSlot() {
        if (latchedReorderSlot >= 0 && latchedReorderSlot < menu.getStorageSlotCount()) {
            return latchedReorderSlot;
        }
        Slot hovered = hoveredSlot();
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
                voidLimitTouched = false;
                resetVoidLimitBox();
                if (pendingVoidLimitCarry != null) {
                    setVoidLimitBoxValue(pendingVoidLimitCarry.isEmpty() ? 0 : Integer.parseInt(pendingVoidLimitCarry));
                    voidLimitTouched = true;
                    pendingVoidLimitCarry = null;
                }
                voidLimitBox.active = true;
                if (customExtractionBox != null) {
                    customExtractionBox.active = true;
                    customExtractionBox.setCursorPosition(0);
                    customExtractionBox.setHighlightPos(customExtractionBox.getValue().length());
                }
            }
            case UNDO -> {
                customExtractionMode = customExtractionInitialMode;
                setCustomExtractionBoxValue(customExtractionInitialValue);
                resetVoidLimitBox();
                voidLimitTouched = false;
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

    private int getReorderTargetSlot(int sourceSlot, int keyCode) {
        if (sourceSlot < 0) {
            return -1;
        }

        int row = sourceSlot / 9;
        int column = sourceSlot % 9;
        return switch (keyCode) {
            case InputConstants.KEY_LEFT -> column > 0 ? sourceSlot - 1 : -1;
            case InputConstants.KEY_RIGHT -> column < 8 ? sourceSlot + 1 : -1;
            case InputConstants.KEY_UP -> row > 0 ? sourceSlot - 9 : -1;
            case InputConstants.KEY_DOWN -> row < menu.getTier().rows() - 1 ? sourceSlot + 9 : -1;
            default -> -1;
        };
    }

    private static boolean isWithin(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private static int imageWidthFor(DeepNullMenu menu) {
        return menu.getLayout().width(menu.hasEnergyUpgrade() && menu.getTier().supportsEnergyUpgrade());
    }

    private static int imageHeightFor(DeepNullMenu menu) {
        return menu.getLayout().height(menu.getTier().rows());
    }

    private static Identifier integratedEnergyTexture(DeepNullMenu menu) {
        return switch (menu.getTier()) {
            case DIAMOND -> DeepNullReforged.id("textures/gui/deepnullscreen4_energy.png");
            case EMERALD -> DeepNullReforged.id("textures/gui/deepnullscreen5_energy.png");
            case CREATIVE -> DeepNullReforged.id("textures/gui/deepnullscreen6_energy.png");
            default -> menu.getTier().guiTexture();
        };
    }

    private Identifier integratedEnergyFillTexture() {
        return switch (menu.getTier()) {
            case DIAMOND -> DeepNullReforged.id("textures/gui/deepnullscreen4_energy_fill.png");
            case EMERALD -> DeepNullReforged.id("textures/gui/deepnullscreen5_energy_fill.png");
            case CREATIVE -> DeepNullReforged.id("textures/gui/deepnullscreen6_energy_fill.png");
            default -> DeepNullReforged.id("textures/gui/deepnullscreen4_energy_fill.png");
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

            if (hasModeKey(InputConstants.KEY_O)) {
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

            if (hasModeKey(InputConstants.KEY_P)) {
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
            return InputConstants.isKeyDown(keyCode);
        }

        private static boolean hasControlDown() {
            return Minecraft.getInstance().hasControlDown();
        }

        private static boolean hasAltDown() {
            return Minecraft.getInstance().hasAltDown();
        }
    }

    private boolean isShiftDown() {
        return minecraft != null && minecraft.hasShiftDown();
    }

    private boolean isAltDown() {
        return minecraft != null && minecraft.hasAltDown();
    }
}
