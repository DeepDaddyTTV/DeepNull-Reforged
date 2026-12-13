package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks;
import dev.deepdaddyttv.deepnullreforged.inventory.StoneworksMaterial;
import dev.deepdaddyttv.deepnullreforged.network.StoneworksPacket;
import net.minecraft.network.chat.TextComponent;
import java.util.ArrayList;
import javax.annotation.Nullable;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullLayout;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket;
import dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket;
import dev.deepdaddyttv.deepnullreforged.network.ExtractionEditResultPacket;
import dev.deepdaddyttv.deepnullreforged.network.MenuSlotActionPacket;
import dev.deepdaddyttv.deepnullreforged.network.OpenMenuViewPacket;
import dev.deepdaddyttv.deepnullreforged.network.StorageActionPacket;
import dev.deepdaddyttv.deepnullreforged.network.StorageActionResultPacket;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.components.EditBox;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.TranslatableComponent;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DeepNullScreen extends AbstractContainerScreen<DeepNullMenu> {
    /** Slot count text for stored stacks: compact 1.5K / 2M, or the full number with showFullDeepNullCounts. */
    public static String countText(int count) {
        return dev.deepdaddyttv.deepnullreforged.DeepNullConfig.showFullDeepNullCounts()
                ? DeepNullCountFormatter.formatExact(count) : DeepNullCountFormatter.formatCompact(count);
    }

    private static final List<NullShortcutController.Action> SHORTCUT_ACTIONS = Arrays.asList(
            NullShortcutController.Action.SWAP,
            NullShortcutController.Action.MERGE,
            NullShortcutController.Action.CLEAR,
            NullShortcutController.Action.SELECT,
            NullShortcutController.Action.CYCLE
    );
    private static final ResourceLocation UPGRADE_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_upgrade_button.png");
    private static final int TAB_BUTTON_U = 98;
    private static final int UPGRADE_BUTTON_V = 37;
    private static final int UPGRADE_BUTTON_Y = 80;
    private static final int TAB_BUTTON_WIDTH = 13;
    private static final int TAB_BUTTON_HEIGHT = 19;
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
    private static final float POPUP_Z = 400.0F;
    private static final ResourceLocation INFO_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_info_button.png");
    private static final ResourceLocation INFO_TAB_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_info_tab.png");
    private static final int INFO_BUTTON_V = 16;
    private static final ResourceLocation LOCK_BUTTON_OFF_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_lock_button_off.png");
    private static final ResourceLocation LOCK_BUTTON_ON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_lock_button_on.png");
    private static final int LOCK_BUTTON_V = 37;
    private static final int LOCK_BUTTON_Y = 59;
    private static final int INFO_BUTTON_Y = 38;
    private static final ResourceLocation STONEWORKS_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_stoneworks_button.png");
    private static final int STONEWORKS_BUTTON_V = 37;
    private static final int STONEWORKS_BUTTON_Y = 101;
    private static final int STONEWORKS_GRID_COLUMNS = 3;
    private static final int STONEWORKS_GRID_SPACING = 22;
    private static final int STONEWORKS_GRID_START_Y = 86;
    private static final ResourceLocation DIALOGUE_ACTIVE_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_dialogue_active.png");
    private static final ResourceLocation DIALOGUE_INACTIVE_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_dialogue_inactive.png");
    private static final ResourceLocation PLUS_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_plus_button.png");
    private static final ResourceLocation MINUS_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_minus_button.png");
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
    private static final int INFO_TAB_U = 105;
    private static final int INFO_TAB_V = 6;
    private static final int INFO_TAB_WIDTH = 146;
    private static final int INFO_TAB_HEIGHT = 170;
    private static final int INFO_PANEL_PADDING = 6;
    private static final int INFO_PANEL_LINE_HEIGHT = 10;
    private static final int INFO_NARROW_WIDTH = 112;
    private static final int INFO_UPGRADE_ICON_SIZE = 16;
    private static final int INFO_UPGRADE_ICON_GAP = 2;

    private final ResourceLocation texture;
    private final NullShortcutController shortcutController = new NullShortcutController(TAB_BUTTON_WIDTH - 1);
    private final Map<Long, PendingStorageAction> pendingStorageActions = new HashMap<>();
    private final NullShortcutActionAnimations shortcutAnimations = new NullShortcutActionAnimations();
    private boolean infoPanelOpen;
    // Stoneworks panel (main line): target amount and which outputs are monitored.
    private boolean stoneworksPanelOpen;
    private EditBox stoneworksAmountBox;
    private String lastStoneworksBoxValue = "";
    private double infoScrollOffset;
    private int infoScrollMaximum;
    private int infoScrollContext = Integer.MIN_VALUE;
    private float infoTextScale = 1.0F;
    private long nextStorageNonce = 1L;
    private int pendingSwapSlot = -1;
    private int pendingMergeSlot = -1;
    private int pendingClearSlot = -1;
    private ItemStack pendingClearIdentity = ItemStack.EMPTY;
    private final ClearConfirmPrompt clearConfirm = new ClearConfirmPrompt();
    private int latchedReorderSlot = -1;
    private boolean tertiaryClickCaptured;

    // Custom extraction editor (middle-click an occupied slot).
    private EditBox customExtractionBox;
    private int customExtractionSlot = -1;
    private int customExtractionAnchorX;
    private int customExtractionAnchorY;
    private int customExtractionInitialValue;
    private ItemExtractionMode customExtractionInitialMode = ItemExtractionMode.KEEP_NONE;
    private ItemExtractionMode customExtractionMode = ItemExtractionMode.KEEP_NONE;
    private boolean customExtractionApplyAll;
    private ItemExtractionMode pendingCarryMode;
    private int pendingCarryAmount;
    private long nextExtractionEditId = 1L;
    private long activeExtractionEditId = Long.MIN_VALUE;
    private boolean extractionEditReady;
    private boolean extractionSliderDragging;
    private boolean suppressExtractionResponder;
    private String lastExtractionBoxValue = "";

    public DeepNullScreen(DeepNullMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        int textureIndex = menu.getTier().creative() ? 6 : menu.getTier().rows() - 1;
        this.texture = DeepNullReforged.id("textures/gui/deepnullscreen" + textureIndex + ".png");
        this.imageWidth = DeepNullLayout.WIDTH;
        this.imageHeight = DeepNullLayout.height(menu.getTier().rows());
        this.inventoryLabelX = 7;
        this.inventoryLabelY = this.imageHeight - 103;
        this.titleLabelX = 7;
        this.titleLabelY = 6;
    }

    @Override
    protected void init() {
        super.init();
        customExtractionBox = new EditBox(font, 0, 0, EXTRACT_FIELD_WIDTH - 2 * EXTRACT_FIELD_INSET, font.lineHeight,
                new TranslatableComponent("dn.custom_extract_amount.desc"));
        customExtractionBox.setMaxLength(10);
        customExtractionBox.setBordered(false);
        customExtractionBox.setTextColor(0xFFFFFF);
        customExtractionBox.setTextColorUneditable(0xFFFFFF);
        customExtractionBox.setFilter(value -> value.chars().allMatch(Character::isDigit));
        customExtractionBox.setResponder(this::onCustomExtractionAmountChanged);
        customExtractionBox.setVisible(false);
        customExtractionBox.active = false;

        stoneworksAmountBox = new EditBox(font, 0, 0, DIALOGUE_WIDTH - DIALOGUE_TEXT_PADDING_X * 2, DIALOGUE_TEXTBOX_HEIGHT,
                new TranslatableComponent("dn.stoneworks_amount.desc"));
        stoneworksAmountBox.setMaxLength(10);
        stoneworksAmountBox.setBordered(false);
        stoneworksAmountBox.setTextColor(0xFFFFFF);
        stoneworksAmountBox.setTextColorUneditable(0xFFFFFF);
        stoneworksAmountBox.setFilter(value -> value.chars().allMatch(Character::isDigit));
        stoneworksAmountBox.setResponder(this::onStoneworksAmountChanged);
        updateStoneworksAmountBox();
    }

    private DeepNullItemHandler handler() {
        return menu.getHandler();
    }

    private boolean editorVisible() {
        return customExtractionBox != null && customExtractionBox.isVisible();
    }

    // ---- Rendering ----

    @Override
    public void render(PoseStack matrix, int mouseX, int mouseY, float partialTicks) {
        renderBackground(matrix);
        if (stoneworksPanelOpen && !stoneworksInstalled()) closeStoneworksPanel();
        shortcutController.setAvoid(sidePanelOpen() ? infoPanelBounds() : null);
        // Stored counts draw compact (1.5K) or in full through AbstractContainerScreenCountMixin.
        super.render(matrix, mouseX, mouseY, partialTicks);
        renderAnimations(matrix);
        if (infoPanelOpen) renderInfoPanel(matrix);
        else if (stoneworksPanelOpen) renderStoneworksPanel(matrix, mouseX, mouseY, partialTicks);
        shortcutController.render(matrix, font, mouseX, mouseY, leftPos, topPos, imageWidth, imageHeight, SHORTCUT_ACTIONS, this::hasPendingAction);
        renderPendingMarkers(matrix);
        renderCustomExtractionEditor(matrix, mouseX, mouseY, partialTicks);
        if (clearConfirm.isOpen()) {
            clearConfirm.layout(font, leftPos, topPos, imageWidth, imageHeight);
            clearConfirm.render(matrix, font, mouseX, mouseY);
            return;
        }
        Component railTooltip = shortcutController.tooltipAt(mouseX, mouseY, SHORTCUT_ACTIONS);
        if (railTooltip != null) {
            renderComponentTooltip(matrix, java.util.Collections.singletonList(railTooltip), mouseX, mouseY);
        } else if (editorVisible() && isWithin(customExtractionApplyAllBounds(), mouseX, mouseY)) {
            renderComponentTooltip(matrix, java.util.Collections.<Component>singletonList(
                    new TranslatableComponent("dn.apply_all.tooltip")), mouseX, mouseY);
        } else if (minecraft.player.inventory.getCarried().isEmpty() && isOverInfoButton(mouseX, mouseY)) {
            renderTooltip(matrix, new TranslatableComponent("dn.info.desc"), mouseX, mouseY);
        } else if (minecraft.player.inventory.getCarried().isEmpty() && isOverStoneworksButton(mouseX, mouseY)) {
            renderTooltip(matrix, new TranslatableComponent("upgrade.stoneworks_upgrade.installed"), mouseX, mouseY);
        } else if (stoneworksMaterialAt(mouseX, mouseY) != null) {
            renderStoneworksTooltip(matrix, stoneworksMaterialAt(mouseX, mouseY), mouseX, mouseY);
        } else if (minecraft.player.inventory.getCarried().isEmpty() && isOverLockButton(mouseX, mouseY)) {
            renderTooltip(matrix, ClientTransferModes.outputMessage(handler().getOwner(),
                    dev.deepdaddyttv.deepnullreforged.inventory.NullTransfers.outputMode(handler().getOwner())), mouseX, mouseY);
        } else if (!(editorVisible() && isWithin(customExtractionPopupBounds(), mouseX, mouseY))
                && !(sidePanelOpen() && isWithin(infoPanelBounds(), mouseX, mouseY))) {
            renderTooltip(matrix, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(PoseStack matrix, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        minecraft.getTextureManager().bind(texture);
        blit(matrix, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        TitleBarDecoration.coverForTitle(matrix, texture, leftPos, topPos, TitleBarDecoration.STANDARD_X, titleLabelX,
                Math.min(font.width(title), titleRoom()));
        // The Upgrades tab on the right edge (main line).
        minecraft.getTextureManager().bind(UPGRADE_BUTTON_TEXTURE);
        blit(matrix, upgradeButtonX(), topPos + UPGRADE_BUTTON_Y, TAB_BUTTON_U, UPGRADE_BUTTON_V, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT);
        minecraft.getTextureManager().bind(INFO_BUTTON_TEXTURE);
        blit(matrix, upgradeButtonX(), topPos + INFO_BUTTON_Y, TAB_BUTTON_U, INFO_BUTTON_V, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT);
        minecraft.getTextureManager().bind(dev.deepdaddyttv.deepnullreforged.inventory.NullTransfers.outputMode(handler().getOwner()).isLocked()
                ? LOCK_BUTTON_ON_TEXTURE : LOCK_BUTTON_OFF_TEXTURE);
        blit(matrix, upgradeButtonX(), topPos + LOCK_BUTTON_Y, TAB_BUTTON_U, LOCK_BUTTON_V, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT);
        if (stoneworksInstalled()) {
            minecraft.getTextureManager().bind(STONEWORKS_BUTTON_TEXTURE);
            blit(matrix, upgradeButtonX(), topPos + STONEWORKS_BUTTON_Y, TAB_BUTTON_U, STONEWORKS_BUTTON_V, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT);
        }
        highlightSelectedSlot(matrix);
    }

    /** The held Null's selected slot gets a tier-coloured glow (main line). */
    private void highlightSelectedSlot(PoseStack matrix) {
        if (!(handler().getOwner().getItem() instanceof DeepNullItem)) return;
        int selected = handler().getSelectedSlot();
        if (selected < 0 || selected >= menu.getTier().slots() || handler().getStackInSlot(selected).isEmpty()) return;
        Slot slot = menu.slots.get(selected);
        int x = leftPos + slot.x - 1;
        int y = topPos + slot.y - 1;
        fillGradient(matrix, x, y, x + 18, y + 18, selectedPaletteColor(0x48), selectedPaletteColor(0x18));
        NullShortcutController.outline(matrix, x, y, 18, 18, selectedPaletteColor(0xFF));
    }

    private int selectedPaletteColor(int alpha) {
        int rgb;
        switch (menu.getTier()) {
            case REDSTONE: rgb = 0xD44848; break;
            case LAPIS: rgb = 0x4878D4; break;
            case IRON: rgb = 0xD8DCE5; break;
            case GOLD: rgb = 0xE7B623; break;
            case DIAMOND: rgb = 0x42C8D8; break;
            case EMERALD: rgb = 0x3ED47A; break;
            default: rgb = 0xC767E8; break;
        }
        return (alpha << 24) | rgb;
    }

    private int titleRoom() {
        return shortcutController.titleWidthClearOfRail(leftPos, topPos, imageWidth, imageHeight, SHORTCUT_ACTIONS.size(),
                titleLabelX, titleLabelY, font.lineHeight);
    }

    @Override
    protected void renderLabels(PoseStack matrix, int mouseX, int mouseY) {
        // Main-line screens draw both labels in white over the dark GUI texture; a long title shrinks to clear the rail.
        int room = titleRoom();
        int titleWidth = font.width(title);
        if (titleWidth > room) {
            float scale = Math.max(0.5F, room / (float) titleWidth);
            matrix.pushPose();
            matrix.translate(titleLabelX, titleLabelY + (font.lineHeight * (1.0F - scale)) / 2.0F, 0.0F);
            matrix.scale(scale, scale, 1.0F);
            font.draw(matrix, title, 0, 0, 0xFFFFFF);
            matrix.popPose();
        } else {
            font.draw(matrix, title, titleLabelX, titleLabelY, 0xFFFFFF);
        }
        font.draw(matrix, inventory.getDisplayName(), inventoryLabelX, inventoryLabelY, 0xFFFFFF);
        // Mode markers over each stored item: extraction along the top edge, placement along the bottom.
        matrix.pushPose();
        matrix.translate(0.0D, 0.0D, 300.0D);
        DeepNullItemHandler handler = handler();
        for (int index = 0; index < menu.getTier().slots(); index++) {
            Slot slot = menu.slots.get(index);
            if (!slot.hasItem()) continue;
            fill(matrix, slot.x, slot.y, slot.x + 16, slot.y + 2, extractionColor(handler, index));
            fill(matrix, slot.x, slot.y + 14, slot.x + 16, slot.y + 16, placementColor(handler, index));
        }
        matrix.popPose();
    }

    /** Outlines the first slot of a pending Swap, Merge or Clear in the action's colour. */
    private void renderPendingMarkers(PoseStack matrix) {
        matrix.pushPose();
        matrix.translate(0.0D, 0.0D, 310.0D);
        markPending(matrix, pendingSwapSlot, NullShortcutController.Action.SWAP.color());
        markPending(matrix, pendingMergeSlot, NullShortcutController.Action.MERGE.color());
        markPending(matrix, pendingClearSlot, NullShortcutController.Action.CLEAR.color());
        matrix.popPose();
    }

    private void markPending(PoseStack matrix, int slotIndex, int color) {
        if (!validStorageSlot(slotIndex)) return;
        Slot slot = menu.slots.get(slotIndex);
        NullShortcutController.outline(matrix, leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18, color);
    }

    private static int extractionColor(DeepNullItemHandler handler, int slot) {
        switch (handler.getExtractionMode(slot)) {
            case KEEP_ALL: return 0xFFB74040;
            case KEEP_1: return 0xFFCC7A33;
            case KEEP_16: return 0xFFD6AE3B;
            case KEEP_64: return 0xFF6193C5;
            case KEEP_NONE: return 0xFF4FA96A;
            default: return 0xFFAF6FDB;
        }
    }

    private static int placementColor(DeepNullItemHandler handler, int slot) {
        switch (handler.getPlacementMode(slot)) {
            case KEEP_ALL: return 0xFF4C5B88;
            case KEEP_1: return 0xFF4A8A73;
            case KEEP_16: return 0xFF58A36C;
            case KEEP_64: return 0xFF7AAE56;
            default: return 0xFF93B64E;
        }
    }

    @Override
    protected void renderTooltip(PoseStack matrix, int mouseX, int mouseY) {
        if (minecraft.player.inventory.getCarried().isEmpty() && isOverUpgradeButton(mouseX, mouseY)) {
            renderTooltip(matrix, new TranslatableComponent("dn.upgrades_screen.desc"), mouseX, mouseY);
            return;
        }
        if (minecraft.player.inventory.getCarried().isEmpty() && hoveredSlot != null && hoveredSlot.hasItem()) {
            int slot = menu.slots.indexOf(hoveredSlot);
            if (slot >= 0 && slot < menu.getTier().slots()) {
                DeepNullItemHandler handler = handler();
                List<Component> lines = getTooltipFromItem(hoveredSlot.getItem());
                lines.add(label("dn.extract.desc", handler.getExtractionTooltip(slot)));
                lines.add(label("dn.place.desc", handler.getPlacementMode(slot).tooltip()));
                renderComponentTooltip(matrix, lines, mouseX, mouseY);
                return;
            }
        }
        super.renderTooltip(matrix, mouseX, mouseY);
    }

    private static Component label(String key, Component value) {
        MutableComponent line = new TranslatableComponent(key).append(": ").append(value);
        return line.withStyle(ChatFormatting.GRAY);
    }

    // ---- Upgrades tab ----

    private int upgradeButtonX() {
        return leftPos + imageWidth - 1;
    }

    private boolean isOverUpgradeButton(double mouseX, double mouseY) {
        int x = upgradeButtonX();
        int y = topPos + UPGRADE_BUTTON_Y;
        return mouseX >= x && mouseX < x + TAB_BUTTON_WIDTH && mouseY >= y && mouseY < y + TAB_BUTTON_HEIGHT;
    }

    private boolean isOverLockButton(double mouseX, double mouseY) {
        return isWithin(mouseX, mouseY, upgradeButtonX(), topPos + LOCK_BUTTON_Y, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT);
    }

    private boolean isOverInfoButton(double mouseX, double mouseY) {
        return isWithin(mouseX, mouseY, upgradeButtonX(), topPos + INFO_BUTTON_Y, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT);
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        return super.hasClickedOutside(mouseX, mouseY, left, top, button)
                && !isOverUpgradeButton(mouseX, mouseY)
                && !isOverInfoButton(mouseX, mouseY)
                && !isOverLockButton(mouseX, mouseY)
                && !isOverStoneworksButton(mouseX, mouseY)
                && !(sidePanelOpen() && isWithin(infoPanelBounds(), mouseX, mouseY))
                && !shortcutController.isOverRail(mouseX, mouseY, SHORTCUT_ACTIONS);
    }

    // ---- Input ----

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (clearConfirm.isOpen()) {
            ClearConfirmPrompt.Click click = clearConfirm.click(mouseX, mouseY);
            if (click == ClearConfirmPrompt.Click.CONFIRM) confirmPendingClear();
            else if (click == ClearConfirmPrompt.Click.CANCEL) clearPendingClear();
            return true;
        }
        NullShortcutController.Action chip = shortcutController.handleClick(mouseX, mouseY, button, SHORTCUT_ACTIONS);
        if (chip != null) {
            if (shortcutController.isArmed(chip)) cancelPendingExcept(chip);
            else cancelAllPendingActions();
            return true;
        }
        if (shortcutController.consumedLastClick()) return true;
        if (isOverOpenExtractionEditor(mouseX, mouseY)) {
            // The editor sits on top of the slots: a click anywhere on it, even its empty body, stays with it and
            // never reaches the slot underneath (main line).
            handleCustomExtractionEditorClick(mouseX, mouseY, button);
            return true;
        }
        if (editorVisible()) {
            // A click outside only closes the editor; it doesn't also pick up or move what it lands on.
            closeCustomExtractionEditor();
            return true;
        }
        if (button == 2 && captureTertiaryClick(mouseX, mouseY)) return true;
        Slot slot = findStorageSlot(mouseX, mouseY);
        if (pendingClearSlot >= 0 && (slot == null || menu.slots.indexOf(slot) != pendingClearSlot)) clearPendingClear();
        if (button == 0 && isOverInfoButton(mouseX, mouseY)) {
            infoPanelOpen = !infoPanelOpen;
            resetInfoScroll();
            if (infoPanelOpen) closeStoneworksPanel();
            return true;
        }
        if (button == 0 && isOverStoneworksButton(mouseX, mouseY)) {
            if (stoneworksPanelOpen) {
                closeStoneworksPanel();
            } else {
                stoneworksPanelOpen = true;
                infoPanelOpen = false;
                syncStoneworksAmountBox();
                updateStoneworksAmountBox();
            }
            return true;
        }
        if (infoPanelOpen && isWithin(infoPanelBounds(), mouseX, mouseY)) return true;
        if (stoneworksPanelOpen) {
            if (handleStoneworksPanelClick(mouseX, mouseY, button)) return true;
            stoneworksAmountBox.setFocus(false);
        }
        if (button == 0 && isOverLockButton(mouseX, mouseY)) {
            ClientTransferModes.cycleOutput(handler().getOwner(), HeldNullActionPacket.OPEN_MENU_SLOT);
            return true;
        }
        if (button == 0 && isOverUpgradeButton(mouseX, mouseY)) {
            if (minecraft.player.inventory.getCarried().isEmpty()) {
                DeepNullNetwork.CHANNEL.sendToServer(new OpenMenuViewPacket(OpenMenuViewPacket.UPGRADES));
            }
            return true;
        }
        if (slot != null) {
            int index = menu.slots.indexOf(slot);
            if (handleShortcutSlotClick(index, button)) return true;
            if ((button == 0 || button == 1) && slot.hasItem() && handlePlacementClick(index, button == 0)) return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (extractionSliderDragging && editorVisible()) {
            setExtractionSliderFromMouse(mouseX);
            return true;
        }
        if (isOverOpenExtractionEditor(mouseX, mouseY)) return true;
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (extractionSliderDragging) {
            extractionSliderDragging = false;
            return true;
        }
        if (button == 2 && tertiaryClickCaptured) {
            tertiaryClickCaptured = false;
            return true;
        }
        if (isOverOpenExtractionEditor(mouseX, mouseY)) return true;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    /** True while the Extract Limit editor is open and the point is on it. */
    private boolean isOverOpenExtractionEditor(double mouseX, double mouseY) {
        return editorVisible() && isWithin(customExtractionPopupBounds(), mouseX, mouseY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (delta != 0.0D && editorVisible() && isWithin(customExtractionPopupBounds(), mouseX, mouseY)) {
            int current = NullExtractionPresets.indexOf(customExtractionMode, parseCustomExtractionAmount());
            setExtractionPreset(current + (delta > 0.0D ? 1 : -1));
            return true;
        }
        if (delta != 0.0D && infoPanelOpen && isWithin(infoPanelBounds(), mouseX, mouseY)) {
            infoScrollOffset = Math.max(0.0D, Math.min(infoScrollMaximum, infoScrollOffset - delta * 14.0D));
            return true;
        }
        Slot slot = findStorageSlot(mouseX, mouseY);
        if (delta != 0.0D && slot != null && slot.hasItem()
                && shortcutController.activeAction(SHORTCUT_ACTIONS) == NullShortcutController.Action.CYCLE) {
            int index = menu.slots.indexOf(slot);
            requestStorageAction(delta > 0.0D ? NullStorageAction.CYCLE_FORWARD : NullStorageAction.CYCLE_BACKWARD, index, index);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (clearConfirm.isOpen()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) confirmPendingClear();
            else if (keyCode == GLFW.GLFW_KEY_ESCAPE) clearPendingClear();
            return true;
        }
        if (stoneworksPanelOpen && stoneworksAmountBox.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER || keyCode == GLFW.GLFW_KEY_ESCAPE) {
                stoneworksAmountBox.setFocus(false);
                syncStoneworksAmountBox();
                // Enter lets go of the box; Escape also closes the screen (main line).
                return keyCode != GLFW.GLFW_KEY_ESCAPE || super.keyPressed(keyCode, scanCode, modifiers);
            }
            // The box keeps every other key, so typing never closes the screen or swaps hotbar items.
            stoneworksAmountBox.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        if (editorVisible() && customExtractionBox.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                closeCustomExtractionEditor();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                closeCustomExtractionEditor();
                cancelAllPendingActions();
                return true;
            }
            // The box keeps every other key, so typing never closes the screen or swaps hotbar items.
            customExtractionBox.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        if (shortcutController.handleEscape(keyCode)) {
            cancelAllPendingActions();
            return true;
        }
        NullShortcutController.Action pressed = shortcutController.handleKeyPressed(keyCode, scanCode, SHORTCUT_ACTIONS);
        if (shortcutController.isActive(NullShortcutController.Action.SWAP)) {
            int source = getReorderSourceSlot();
            int target = getReorderTargetSlot(source, keyCode);
            if (source >= 0 && target >= 0) {
                latchedReorderSlot = target;
                requestStorageAction(NullStorageAction.SWAP, source, target);
                return true;
            }
        }
        if (pressed != null) return true;
        // The transfer hotkeys work with the screen open too (main line); 1.16 key bindings only see presses here.
        if (ClientKeys.TOGGLE_TRANSFER_LOCK.matches(keyCode, scanCode)) {
            minecraft.player.displayClientMessage(ClientTransferModes.cycleOutput(handler().getOwner(), HeldNullActionPacket.OPEN_MENU_SLOT), false);
            return true;
        }
        if (ClientKeys.TOGGLE_TRANSFER_DIRECTION.matches(keyCode, scanCode)) {
            minecraft.player.displayClientMessage(ClientTransferModes.cycleDirection(handler().getOwner(), HeldNullActionPacket.OPEN_MENU_SLOT), false);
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
        if (shortcutController.shouldCancelPendingOnRelease(NullShortcutController.Action.MERGE)) pendingMergeSlot = -1;
        if (shortcutController.shouldCancelPendingOnRelease(NullShortcutController.Action.CLEAR) && !clearConfirm.isOpen()) clearPendingClear();
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (stoneworksPanelOpen && stoneworksAmountBox.isFocused()) return stoneworksAmountBox.charTyped(codePoint, modifiers);
        if (editorVisible() && customExtractionBox.isFocused()) return customExtractionBox.charTyped(codePoint, modifiers);
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void tick() {
        super.tick();
        if (pendingClearSlot >= 0
                && ((!clearConfirm.isOpen() && shortcutController.activeAction(SHORTCUT_ACTIONS) != NullShortcutController.Action.CLEAR)
                || !validStorageSlot(pendingClearSlot)
                || !ItemStack.matches(handler().getStackInSlot(pendingClearSlot), pendingClearIdentity))) {
            clearPendingClear();
        }
        if (!shortcutController.isActive(NullShortcutController.Action.SWAP)) latchedReorderSlot = -1;
        if (stoneworksAmountBox != null) stoneworksAmountBox.tick();
        if (customExtractionBox != null) {
            customExtractionBox.tick();
            if (editorVisible() && (!validStorageSlot(customExtractionSlot) || handler().getStackInSlot(customExtractionSlot).isEmpty())) {
                closeCustomExtractionEditor();
            }
        }
    }

    @Override
    public void removed() {
        closeCustomExtractionEditor();
        shortcutAnimations.clear();
        pendingStorageActions.clear();
        cancelAllPendingActions();
        shortcutController.clearAll();
        super.removed();
    }

    /** P+click cycles a slot's placement mode (main line); Ctrl and Alt clicks go through the shortcut rail. */
    private boolean handlePlacementClick(int slot, boolean primary) {
        if (!InputConstants.isKeyDown(minecraft.getWindow().getWindow(), GLFW.GLFW_KEY_P)) return false;
        int action = primary ? MenuSlotActionPacket.CYCLE_PLACEMENT_FORWARD : MenuSlotActionPacket.CYCLE_PLACEMENT_BACKWARD;
        if (MenuSlotActionPacket.apply(minecraft.player, slot, action)) {
            DeepNullNetwork.CHANNEL.sendToServer(new MenuSlotActionPacket(slot, action));
        }
        return true;
    }

    private boolean handleShortcutSlotClick(int slot, int button) {
        boolean primary = button == 0;
        boolean secondary = button == 1;
        if (!primary && !secondary) return false;
        ItemStack stack = handler().getStackInSlot(slot);
        NullShortcutController.Action active = shortcutController.activeAction(SHORTCUT_ACTIONS);
        if (active == null) {
            if (pendingClearSlot >= 0 && pendingClearSlot != slot) clearPendingClear();
            return false;
        }
        switch (active) {
            case CLEAR:
                if (stack.isEmpty() || !primary) {
                    clearPendingClear();
                } else {
                    pendingClearSlot = slot;
                    pendingClearIdentity = stack.copy();
                    clearConfirm.open(new TranslatableComponent("dn.clear_confirm.title"),
                            new TranslatableComponent("dn.clear_confirm.items", stack.getCount(), stack.getHoverName()));
                }
                return true;
            case SELECT:
                if (!stack.isEmpty()) requestStorageAction(NullStorageAction.SELECT, slot, slot);
                return true;
            case CYCLE:
                if (!stack.isEmpty()) {
                    requestStorageAction(primary ? NullStorageAction.CYCLE_FORWARD : NullStorageAction.CYCLE_BACKWARD, slot, slot);
                }
                return true;
            case MERGE:
                if (stack.isEmpty()) {
                    pendingMergeSlot = -1;
                } else if (pendingMergeSlot < 0) {
                    pendingMergeSlot = slot;
                } else {
                    int source = pendingMergeSlot;
                    pendingMergeSlot = -1;
                    if (source != slot) requestStorageAction(NullStorageAction.MERGE, source, slot);
                }
                return true;
            case SWAP:
            default:
                if (pendingSwapSlot < 0) {
                    pendingSwapSlot = slot;
                    latchedReorderSlot = slot;
                } else {
                    int source = pendingSwapSlot;
                    pendingSwapSlot = -1;
                    if (source != slot) requestStorageAction(NullStorageAction.SWAP, source, slot);
                }
                return true;
        }
    }

    private boolean captureTertiaryClick(double mouseX, double mouseY) {
        tertiaryClickCaptured = handleStorageTertiary(mouseX, mouseY);
        return tertiaryClickCaptured;
    }

    /** Middle-click: an occupied slot opens the custom extraction editor, an empty one runs DeepNull Sorting. */
    private boolean handleStorageTertiary(double mouseX, double mouseY) {
        if (editorVisible()) {
            return isWithin(customExtractionPopupBounds(), mouseX, mouseY) || findStorageSlot(mouseX, mouseY) != null;
        }
        Slot slot = findStorageSlot(mouseX, mouseY);
        if (slot == null) return false;
        int index = menu.slots.indexOf(slot);
        if (slot.hasItem()) {
            openCustomExtractionEditor(index, (int) Math.round(mouseX), (int) Math.round(mouseY), hasControlDown());
        } else {
            requestStorageAction(NullStorageAction.SORT, index, index);
        }
        return true;
    }

    private Slot findStorageSlot(double mouseX, double mouseY) {
        for (int index = 0; index < menu.getTier().slots(); index++) {
            Slot slot = menu.slots.get(index);
            if (isWithin(mouseX, mouseY, leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18)) return slot;
        }
        return null;
    }

    // ---- Storage actions ----

    private void requestStorageAction(NullStorageAction action, int sourceSlot, int targetSlot) {
        long nonce = nextStorageNonce++;
        ItemStack source = validStorageSlot(sourceSlot) ? handler().getStackInSlot(sourceSlot).copy() : ItemStack.EMPTY;
        ItemStack target = validStorageSlot(targetSlot) ? handler().getStackInSlot(targetSlot).copy() : ItemStack.EMPTY;
        pendingStorageActions.put(nonce, new PendingStorageAction(action, sourceSlot, targetSlot, source, target));
        DeepNullNetwork.CHANNEL.sendToServer(new StorageActionPacket(menu.containerId, nonce, action.id(), sourceSlot, targetSlot));
    }

    public void handleStorageActionResult(StorageActionResultPacket payload) {
        if (payload.containerId != menu.containerId) return;
        PendingStorageAction pending = pendingStorageActions.remove(payload.nonce);
        if (pending == null) return;
        cancelPendingFor(pending.action);
        if (!payload.success) return;
        startAnimation(pending);
        if (pending.action != NullStorageAction.SORT) shortcutController.clearArmed(actionFor(pending.action));
    }

    private void startAnimation(PendingStorageAction pending) {
        if (!validStorageSlot(pending.targetSlot)) return;
        Slot target = menu.slots.get(pending.targetSlot);
        int tx = leftPos + target.x;
        int ty = topPos + target.y;
        int sx = tx;
        int sy = ty;
        if (validStorageSlot(pending.sourceSlot)) {
            Slot source = menu.slots.get(pending.sourceSlot);
            sx = leftPos + source.x;
            sy = topPos + source.y;
        }
        switch (pending.action) {
            case SWAP:
                shortcutAnimations.startSwap(pending.sourceSlot, pending.targetSlot, pending.source, pending.target, sx, sy, tx, ty);
                break;
            case MERGE:
                shortcutAnimations.startMerge(pending.sourceSlot, pending.targetSlot, pending.source, pending.target, sx, sy, tx, ty);
                break;
            case CLEAR:
                shortcutAnimations.startDelete(pending.targetSlot, pending.target, tx, ty);
                break;
            case SELECT:
                shortcutAnimations.startSelect(pending.targetSlot, tx, ty);
                break;
            case CYCLE_FORWARD:
            case CYCLE_BACKWARD:
                shortcutAnimations.startCycle(pending.targetSlot, pending.target, tx, ty, pending.action == NullStorageAction.CYCLE_FORWARD);
                break;
            default:
                break;
        }
    }

    /** Covers each animating slot with its own background, then draws the moving copies on top. */
    private void renderAnimations(PoseStack matrix) {
        matrix.pushPose();
        matrix.translate(0.0D, 0.0D, NullShortcutActionAnimations.COVER_Z);
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        minecraft.getTextureManager().bind(texture);
        for (int index = 0; index < menu.getTier().slots(); index++) {
            if (!shortcutAnimations.suppressesItemSlot(index)) continue;
            Slot slot = menu.slots.get(index);
            blit(matrix, leftPos + slot.x, topPos + slot.y, slot.x, slot.y, 16, 16);
        }
        matrix.popPose();
        shortcutAnimations.render(matrix, font);
    }

    private int getReorderSourceSlot() {
        if (validStorageSlot(latchedReorderSlot)) return latchedReorderSlot;
        Slot hovered = hoveredSlot;
        int hoveredIndex = hovered == null ? -1 : menu.slots.indexOf(hovered);
        if (validStorageSlot(hoveredIndex) && !handler().getStackInSlot(hoveredIndex).isEmpty()) {
            latchedReorderSlot = hoveredIndex;
            return hoveredIndex;
        }
        int selected = handler().getOwner().getItem() instanceof DeepNullItem ? handler().getSelectedSlot() : -1;
        if (validStorageSlot(selected) && !handler().getStackInSlot(selected).isEmpty()) {
            latchedReorderSlot = selected;
            return selected;
        }
        return -1;
    }

    private int getReorderTargetSlot(int sourceSlot, int keyCode) {
        if (sourceSlot < 0) return -1;
        int row = sourceSlot / 9;
        int column = sourceSlot % 9;
        switch (keyCode) {
            case GLFW.GLFW_KEY_LEFT: return column > 0 ? sourceSlot - 1 : -1;
            case GLFW.GLFW_KEY_RIGHT: return column < 8 ? sourceSlot + 1 : -1;
            case GLFW.GLFW_KEY_UP: return row > 0 ? sourceSlot - 9 : -1;
            case GLFW.GLFW_KEY_DOWN: return row < menu.getTier().rows() - 1 ? sourceSlot + 9 : -1;
            default: return -1;
        }
    }

    private boolean validStorageSlot(int slot) {
        return slot >= 0 && slot < menu.getTier().slots();
    }

    private boolean hasPendingAction(NullShortcutController.Action action) {
        switch (action) {
            case SWAP: return pendingSwapSlot >= 0;
            case MERGE: return pendingMergeSlot >= 0;
            case CLEAR: return pendingClearSlot >= 0;
            default: return false;
        }
    }

    private void cancelPendingExcept(NullShortcutController.Action action) {
        if (action != NullShortcutController.Action.SWAP) pendingSwapSlot = -1;
        if (action != NullShortcutController.Action.MERGE) pendingMergeSlot = -1;
        if (action != NullShortcutController.Action.CLEAR) clearPendingClear();
    }

    private void cancelPendingFor(NullStorageAction action) {
        switch (action) {
            case SWAP: pendingSwapSlot = -1; break;
            case MERGE: pendingMergeSlot = -1; break;
            case CLEAR: clearPendingClear(); break;
            default: break;
        }
    }

    private void confirmPendingClear() {
        int slot = pendingClearSlot;
        clearConfirm.close();
        if (validStorageSlot(slot) && ItemStack.matches(handler().getStackInSlot(slot), pendingClearIdentity)) {
            requestStorageAction(NullStorageAction.CLEAR, slot, slot);
        } else {
            clearPendingClear();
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
        switch (action) {
            case MERGE: return NullShortcutController.Action.MERGE;
            case CLEAR: return NullShortcutController.Action.CLEAR;
            case SELECT: return NullShortcutController.Action.SELECT;
            case CYCLE_FORWARD:
            case CYCLE_BACKWARD: return NullShortcutController.Action.CYCLE;
            default: return NullShortcutController.Action.SWAP;
        }
    }

    private static final class PendingStorageAction {
        final NullStorageAction action;
        final int sourceSlot;
        final int targetSlot;
        final ItemStack source;
        final ItemStack target;

        PendingStorageAction(NullStorageAction action, int sourceSlot, int targetSlot, ItemStack source, ItemStack target) {
            this.action = action;
            this.sourceSlot = sourceSlot;
            this.targetSlot = targetSlot;
            this.source = source;
            this.target = target;
        }
    }

    // ---- JEI ----

    /** Areas JEI keeps its item list out of: the side tabs, the open side panel and the shortcut rail (main line). */
    public List<net.minecraft.client.renderer.Rect2i> getExclusionAreas() {
        List<net.minecraft.client.renderer.Rect2i> areas = new ArrayList<>();
        int tabBottom = stoneworksInstalled() ? STONEWORKS_BUTTON_Y + TAB_BUTTON_HEIGHT : UPGRADE_BUTTON_Y + TAB_BUTTON_HEIGHT;
        areas.add(new net.minecraft.client.renderer.Rect2i(upgradeButtonX(), topPos + INFO_BUTTON_Y, TAB_BUTTON_WIDTH, tabBottom - INFO_BUTTON_Y));
        if (sidePanelOpen()) {
            int[] panel = infoPanelBounds();
            areas.add(new net.minecraft.client.renderer.Rect2i(panel[0], panel[1], panel[2], panel[3]));
        }
        int[] rail = shortcutController.drawnRailArea(SHORTCUT_ACTIONS);
        if (rail != null) areas.add(new net.minecraft.client.renderer.Rect2i(rail[0], rail[1], rail[2], rail[3]));
        return areas;
    }

    // ---- Stoneworks panel ----

    private boolean stoneworksInstalled() {
        return Stoneworks.isInstalled(handler().getOwner());
    }

    private boolean sidePanelOpen() {
        return infoPanelOpen || stoneworksPanelOpen;
    }

    private boolean isOverStoneworksButton(double mouseX, double mouseY) {
        return stoneworksInstalled()
                && isWithin(mouseX, mouseY, upgradeButtonX(), topPos + STONEWORKS_BUTTON_Y, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT);
    }

    private void closeStoneworksPanel() {
        stoneworksPanelOpen = false;
        if (stoneworksAmountBox != null) stoneworksAmountBox.setFocus(false);
        updateStoneworksAmountBox();
    }

    private void renderStoneworksPanel(PoseStack matrix, int mouseX, int mouseY, float partialTicks) {
        int[] area = infoPanelBounds();
        int panelX = area[0];
        int panelY = area[1];
        int panelWidth = area[2];
        int textX = panelX + 14;
        matrix.pushPose();
        matrix.translate(0.0D, 0.0D, 350.0D);
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        minecraft.getTextureManager().bind(INFO_TAB_TEXTURE);
        blit(matrix, panelX, panelY, panelWidth, INFO_TAB_HEIGHT, INFO_TAB_U, INFO_TAB_V, INFO_TAB_WIDTH, INFO_TAB_HEIGHT, 256, 256);
        drawFitted(matrix, new TranslatableComponent("upgrade.stoneworks_upgrade.installed"), textX, panelY + 12, panelWidth - 24, 0xFFFFFF);
        drawFitted(matrix, new TranslatableComponent("dn.stoneworks_amount.desc"), textX, panelY + 30, panelWidth - 24, 0xC9D0DB);

        int[] dialog = stoneworksDialogBounds();
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        boolean active = stoneworksAmountBox.isFocused();
        minecraft.getTextureManager().bind(active ? DIALOGUE_ACTIVE_TEXTURE : DIALOGUE_INACTIVE_TEXTURE);
        blit(matrix, dialog[0], dialog[1], active ? DIALOGUE_ACTIVE_U : DIALOGUE_INACTIVE_U, active ? DIALOGUE_ACTIVE_V : DIALOGUE_INACTIVE_V,
                DIALOGUE_WIDTH, DIALOGUE_HEIGHT, DIALOGUE_TEXTURE_SIZE, DIALOGUE_TEXTURE_SIZE);
        int[] minus = stoneworksMinusButtonBounds();
        minecraft.getTextureManager().bind(MINUS_BUTTON_TEXTURE);
        blit(matrix, minus[0], minus[1], MINUS_BUTTON_U, MINUS_BUTTON_V, STEP_BUTTON_SIZE, STEP_BUTTON_SIZE, STEP_BUTTON_TEXTURE_SIZE, STEP_BUTTON_TEXTURE_SIZE);
        int[] plus = stoneworksPlusButtonBounds();
        minecraft.getTextureManager().bind(PLUS_BUTTON_TEXTURE);
        blit(matrix, plus[0], plus[1], PLUS_BUTTON_U, PLUS_BUTTON_V, STEP_BUTTON_SIZE, STEP_BUTTON_SIZE, STEP_BUTTON_TEXTURE_SIZE, STEP_BUTTON_TEXTURE_SIZE);
        updateStoneworksAmountBox();
        stoneworksAmountBox.render(matrix, mouseX, mouseY, partialTicks);

        drawFitted(matrix, new TranslatableComponent("dn.stoneworks_outputs.desc"), textX, panelY + 64, panelWidth - 24, 0xC9D0DB);
        List<StoneworksMaterial> materials = Stoneworks.visibleMaterials(handler());
        for (int index = 0; index < materials.size(); index++) {
            StoneworksMaterial material = materials.get(index);
            int[] cell = stoneworksCell(index);
            ItemStack display = Stoneworks.displayStack(handler(), material, minecraft.level);
            if (!display.isEmpty()) renderGuiItem(display, cell[0], cell[1], 360.0F);
            matrix.pushPose();
            matrix.translate(0.0D, 0.0D, 100.0D);
            if (Stoneworks.isMonitoring(handler().getOwner(), material)) {
                int x = cell[0] - 1;
                int y = cell[1] - 1;
                fill(matrix, x, y, x + 18, y + 1, 0xFFE7F2FF);
                fill(matrix, x, y + 17, x + 18, y + 18, 0xFFE7F2FF);
                fill(matrix, x, y + 1, x + 1, y + 17, 0xFFE7F2FF);
                fill(matrix, x + 17, y + 1, x + 18, y + 17, 0xFFE7F2FF);
            } else {
                fill(matrix, cell[0], cell[1], cell[0] + 16, cell[1] + 16, 0xAA000000);
            }
            matrix.popPose();
        }
        matrix.popPose();
    }

    private void renderStoneworksTooltip(PoseStack matrix, StoneworksMaterial material, int mouseX, int mouseY) {
        ItemStack display = Stoneworks.displayStack(handler(), material, minecraft.level);
        List<Component> lines = new ArrayList<>();
        lines.add(display.isEmpty() ? new TextComponent(material.name()) : display.getHoverName());
        lines.add(new TranslatableComponent(Stoneworks.isMonitoring(handler().getOwner(), material)
                ? "dn.monitoring_on.desc" : "dn.monitoring_off.desc"));
        renderComponentTooltip(matrix, lines, mouseX, mouseY);
    }

    private int[] stoneworksCell(int index) {
        int[] area = infoPanelBounds();
        int x = area[0] + 14 + (index % STONEWORKS_GRID_COLUMNS) * STONEWORKS_GRID_SPACING;
        int y = area[1] + STONEWORKS_GRID_START_Y + (index / STONEWORKS_GRID_COLUMNS) * STONEWORKS_GRID_SPACING;
        return new int[]{x, y, 16, 16};
    }

    @Nullable
    private StoneworksMaterial stoneworksMaterialAt(double mouseX, double mouseY) {
        if (!stoneworksPanelOpen) return null;
        List<StoneworksMaterial> materials = Stoneworks.visibleMaterials(handler());
        for (int index = 0; index < materials.size(); index++) {
            if (isWithin(stoneworksCell(index), mouseX, mouseY)) return materials.get(index);
        }
        return null;
    }

    private boolean handleStoneworksPanelClick(double mouseX, double mouseY, int button) {
        if (!isWithin(infoPanelBounds(), mouseX, mouseY)) return false;
        if (button != 0) {
            // Any click away from the box lets go of it, so keys work on the screen again.
            stoneworksAmountBox.setFocus(false);
            return true;
        }
        if (isWithin(stoneworksMinusButtonBounds(), mouseX, mouseY)) {
            adjustStoneworksAmount(-stoneworksStep());
            stoneworksAmountBox.setFocus(true);
            return true;
        }
        if (isWithin(stoneworksPlusButtonBounds(), mouseX, mouseY)) {
            adjustStoneworksAmount(stoneworksStep());
            stoneworksAmountBox.setFocus(true);
            return true;
        }
        if (isWithin(stoneworksDialogBounds(), mouseX, mouseY)) {
            stoneworksAmountBox.setFocus(true);
            stoneworksAmountBox.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        stoneworksAmountBox.setFocus(false);
        StoneworksMaterial material = stoneworksMaterialAt(mouseX, mouseY);
        if (material != null) {
            Stoneworks.toggleMonitoring(handler().getOwner(), material);
            DeepNullNetwork.CHANNEL.sendToServer(new StoneworksPacket(menu.containerId, StoneworksPacket.TOGGLE_MONITORING, material.ordinal()));
        }
        return true;
    }

    private int stoneworksStep() {
        return hasShiftDown() ? 10 : 1;
    }

    private void adjustStoneworksAmount(int delta) {
        int current = parseStoneworksBox();
        int next = (int) Math.max(0L, Math.min((long) Integer.MAX_VALUE, (long) current + delta));
        if (next != current) stoneworksAmountBox.setValue(Integer.toString(next));
    }

    private int parseStoneworksBox() {
        try {
            return stoneworksAmountBox.getValue().isEmpty() ? Stoneworks.targetAmount(handler().getOwner())
                    : Integer.parseInt(stoneworksAmountBox.getValue());
        } catch (NumberFormatException ignored) {
            return Stoneworks.targetAmount(handler().getOwner());
        }
    }

    private void updateStoneworksAmountBox() {
        if (stoneworksAmountBox == null) return;
        boolean visible = stoneworksPanelOpen && stoneworksInstalled();
        stoneworksAmountBox.setVisible(visible);
        stoneworksAmountBox.active = visible;
        int[] dialog = stoneworksDialogBounds();
        stoneworksAmountBox.x = dialog[0] + DIALOGUE_TEXT_PADDING_X;
        stoneworksAmountBox.y = dialog[1] + DIALOGUE_TEXT_PADDING_Y + 3;
        if (!visible) {
            stoneworksAmountBox.setFocus(false);
            return;
        }
        if (!stoneworksAmountBox.isFocused() && stoneworksAmountBox.getValue().isEmpty()) syncStoneworksAmountBox();
    }

    private void syncStoneworksAmountBox() {
        if (stoneworksAmountBox == null) return;
        String value = Integer.toString(Stoneworks.targetAmount(handler().getOwner()));
        lastStoneworksBoxValue = value;
        if (!value.equals(stoneworksAmountBox.getValue())) stoneworksAmountBox.setValue(value);
    }

    private void onStoneworksAmountChanged(String value) {
        // 1.16's text field also calls this for cursor moves: only a changed value counts.
        if (!stoneworksPanelOpen || value.isEmpty() || value.equals(lastStoneworksBoxValue)) return;
        lastStoneworksBoxValue = value;
        int parsed;
        try {
            parsed = Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return;
        }
        if (parsed == Stoneworks.targetAmount(handler().getOwner())) return;
        Stoneworks.setTargetAmount(handler().getOwner(), parsed);
        DeepNullNetwork.CHANNEL.sendToServer(new StoneworksPacket(menu.containerId, StoneworksPacket.SET_AMOUNT, parsed));
    }

    private int[] stoneworksDialogBounds() {
        int[] area = infoPanelBounds();
        return new int[]{area[0] + 14 + STEP_BUTTON_SIZE + DIALOGUE_BUTTON_GAP, area[1] + 39, DIALOGUE_WIDTH, DIALOGUE_HEIGHT};
    }

    private int[] stoneworksMinusButtonBounds() {
        int[] dialog = stoneworksDialogBounds();
        return new int[]{dialog[0] - DIALOGUE_BUTTON_GAP - STEP_BUTTON_SIZE, dialog[1], STEP_BUTTON_SIZE, STEP_BUTTON_SIZE};
    }

    private int[] stoneworksPlusButtonBounds() {
        int[] dialog = stoneworksDialogBounds();
        return new int[]{dialog[0] + dialog[2] + DIALOGUE_BUTTON_GAP, dialog[1], STEP_BUTTON_SIZE, STEP_BUTTON_SIZE};
    }

    // ---- Info panel ----

    /** The side panel beside the Info tab: right of the screen when it fits, else narrowed or moved to the left. */
    private int[] infoPanelBounds() {
        int rightX = leftPos + imageWidth + TAB_BUTTON_WIDTH + 4;
        int rightSpace = width - 4 - rightX;
        int leftEnd = leftPos - 4;
        int top = topPos + 4;
        if (rightSpace >= INFO_TAB_WIDTH) return new int[]{rightX, top, INFO_TAB_WIDTH, INFO_TAB_HEIGHT};
        if (leftEnd - 4 < rightSpace) return new int[]{rightX, top, Math.max(1, rightSpace), INFO_TAB_HEIGHT};
        int available = Math.max(1, Math.min(INFO_TAB_WIDTH, leftEnd - 4));
        return new int[]{Math.max(0, leftEnd - available), top, available, INFO_TAB_HEIGHT};
    }

    private void resetInfoScroll() {
        infoScrollOffset = 0.0D;
        infoScrollMaximum = 0;
        infoScrollContext = Integer.MIN_VALUE;
    }

    private void renderInfoPanel(PoseStack matrix) {
        int[] area = infoPanelBounds();
        int panelX = area[0];
        int panelY = area[1];
        int panelWidth = area[2];
        matrix.pushPose();
        matrix.translate(0.0D, 0.0D, 350.0D);
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        minecraft.getTextureManager().bind(INFO_TAB_TEXTURE);
        blit(matrix, panelX, panelY, panelWidth, INFO_TAB_HEIGHT, INFO_TAB_U, INFO_TAB_V, INFO_TAB_WIDTH, INFO_TAB_HEIGHT, 256, 256);
        drawFitted(matrix, new TranslatableComponent("item.deepnullreforged.deep_null_" + menu.getTier().id()),
                panelX + 14, panelY + 12, panelWidth - 22, 0xFFFFFF);
        boolean narrow = panelWidth < INFO_NARROW_WIDTH;
        double guiScale = minecraft.getWindow().getGuiScale();
        infoTextScale = narrow && guiScale > 1 ? (float) Math.max(0.5D, (guiScale - 1.0D) / guiScale) : 1.0F;
        Slot slot = infoContextSlot();
        int key = slot == null || !slot.hasItem() ? -1 : menu.slots.indexOf(slot);
        if (key != infoScrollContext) {
            resetInfoScroll();
            infoScrollContext = key;
        }
        int left = panelX + INFO_PANEL_PADDING;
        int top = panelY + 30;
        int right = panelX + panelWidth - INFO_PANEL_PADDING;
        int bottom = panelY + INFO_TAB_HEIGHT - INFO_PANEL_PADDING;
        int start = top - (int) infoScrollOffset;
        enableScissor(left, top, right, bottom);
        int end;
        try {
            end = renderInfoBody(matrix, slot, panelX, start, panelWidth);
        } finally {
            RenderSystem.disableScissor();
            infoTextScale = 1.0F;
        }
        infoScrollMaximum = Math.max(0, (end - start) - (bottom - top));
        infoScrollOffset = Math.min(infoScrollOffset, infoScrollMaximum);
        if (infoScrollMaximum > 0) {
            int height = bottom - top;
            int thumb = Math.max(6, height * height / (height + infoScrollMaximum));
            int y = top + (int) Math.round(infoScrollOffset / infoScrollMaximum * (height - thumb));
            fill(matrix, right - 2, top, right, bottom, 0x55343B41);
            fill(matrix, right - 2, y, right, y + thumb, 0xFF9DAAB7);
        }
        matrix.popPose();
    }

    private void enableScissor(int left, int top, int right, int bottom) {
        double scale = minecraft.getWindow().getGuiScale();
        int windowHeight = minecraft.getWindow().getHeight();
        RenderSystem.enableScissor((int) (left * scale), (int) (windowHeight - bottom * scale),
                (int) Math.max(0, (right - left) * scale), (int) Math.max(0, (bottom - top) * scale));
    }

    private Slot infoContextSlot() {
        int hovered = hoveredSlot == null ? -1 : menu.slots.indexOf(hoveredSlot);
        if (validStorageSlot(hovered)) return hoveredSlot;
        int selected = handler().getOwner().getItem() instanceof DeepNullItem ? handler().getSelectedSlot() : -1;
        return validStorageSlot(selected) ? menu.slots.get(selected) : null;
    }

    private int renderInfoBody(PoseStack matrix, Slot slot, int panelX, int startY, int panelWidth) {
        boolean narrow = panelWidth < INFO_NARROW_WIDTH;
        int textX = panelX + (narrow ? 8 : 14);
        int textWidth = Math.max(1, panelWidth - (narrow ? 8 : 14) - (narrow ? 8 : 10));
        int lineY = startY;
        if (slot == null || !slot.hasItem()) {
            lineY = drawWrapped(matrix, new TranslatableComponent("dn.hover_for_details.desc"), textX, lineY, textWidth, 0xC9D0DB);
            lineY += 4;
            for (String hint : new String[]{"dn.alt_click_set.desc", "dn.alt_arrow_move.desc", "dn.middle_click_custom_extract.desc",
                    "dn.ctrl_click_change.desc", "dn.p_click_toggle.desc"}) {
                lineY = drawWrapped(matrix, new TranslatableComponent(hint), textX, lineY, textWidth, 0x99A5B5);
            }
            lineY += 4;
            return drawWrapped(matrix, new TranslatableComponent("dn.upgrades_hint.desc"), textX, lineY, textWidth, 0x99A5B5);
        }
        int storageSlot = menu.slots.indexOf(slot);
        ItemStack stack = slot.getItem();
        int itemY = lineY;
        int besideIconWidth = Math.max(1, textWidth - 16);
        renderGuiItem(stack, textX, lineY, 360.0F);
        lineY = drawWrapped(matrix, new TranslatableComponent("dn.slot.desc").append(" " + (storageSlot + 1)), textX + 20, lineY, besideIconWidth, 0xE8EDF5);
        lineY = drawWrapped(matrix, stack.getHoverName(), textX + 20, lineY, besideIconWidth, 0xFFFFFF);
        lineY = Math.max(lineY, itemY + 16) + 4;
        lineY = drawWrapped(matrix, infoLabel("dn.count.desc", new net.minecraft.network.chat.TextComponent(
                DeepNullCountFormatter.formatExact(stack.getCount()))), textX, lineY, textWidth, 0xE8EDF5);
        lineY = drawWrapped(matrix, infoLabel("dn.extract.desc", handler().getExtractionTooltip(storageSlot)), textX, lineY, textWidth, 0xE8EDF5);
        lineY = drawWrapped(matrix, infoLabel("dn.place.desc", handler().getPlacementMode(storageSlot).tooltip()), textX, lineY, textWidth, 0xE8EDF5);
        return renderUpgradeSummary(panelX, startY + INFO_TAB_HEIGHT - 30 - INFO_PANEL_PADDING, lineY, panelWidth);
    }

    private static Component infoLabel(String key, Component value) {
        return new TranslatableComponent(key).append(": ").append(value);
    }

    /** Installed upgrades as icons along the panel's foot (main line). */
    private int renderUpgradeSummary(int panelX, int footerBottom, int textBottom, int panelWidth) {
        List<ItemStack> icons = new java.util.ArrayList<>();
        for (dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType type : dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType.values()) {
            if (dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.has(handler().getOwner(), type)) {
                ItemStack icon = dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.itemFor(type);
                if (!icon.isEmpty()) icons.add(icon);
            }
        }
        if (icons.isEmpty()) return textBottom;
        int innerLeft = panelX + INFO_PANEL_PADDING;
        int innerWidth = panelWidth - INFO_PANEL_PADDING * 2;
        int perRow = Math.max(1, (innerWidth + INFO_UPGRADE_ICON_GAP) / (INFO_UPGRADE_ICON_SIZE + INFO_UPGRADE_ICON_GAP));
        int rows = (icons.size() + perRow - 1) / perRow;
        int height = rows * INFO_UPGRADE_ICON_SIZE + (rows - 1) * INFO_UPGRADE_ICON_GAP;
        int startY = Math.max(textBottom + 3, footerBottom - height);
        for (int index = 0; index < icons.size(); index++) {
            int x = innerLeft + (index % perRow) * (INFO_UPGRADE_ICON_SIZE + INFO_UPGRADE_ICON_GAP);
            int y = startY + (index / perRow) * (INFO_UPGRADE_ICON_SIZE + INFO_UPGRADE_ICON_GAP);
            renderGuiItem(icons.get(index), x, y, 360.0F);
        }
        return startY + height;
    }

    private void renderGuiItem(ItemStack stack, int x, int y, float z) {
        ItemStack single = stack.copy();
        single.setCount(1);
        RenderSystem.pushMatrix();
        RenderSystem.translatef(0.0F, 0.0F, z);
        float previous = itemRenderer.blitOffset;
        itemRenderer.blitOffset = 0.0F;
        itemRenderer.renderGuiItem(single, x, y);
        itemRenderer.blitOffset = previous;
        RenderSystem.popMatrix();
    }

    /** Wraps at spaces only: a word too long for the panel shrinks the text instead of breaking (main line). */
    private int drawWrapped(PoseStack matrix, Component text, int x, int y, int maxWidth, int color) {
        float scale = infoTextScale;
        int longest = 0;
        for (String word : text.getString().split("\\s+")) longest = Math.max(longest, font.width(word));
        if (longest > 0 && longest * (double) scale > maxWidth) scale = Math.max(0.25F, (float) (Math.max(1, maxWidth) / (double) longest) - 1.0E-4F);
        int wrapWidth = Math.max(1, (int) Math.floor(maxWidth / (double) scale + 1.0E-4));
        List<net.minecraft.util.FormattedCharSequence> lines = font.split(text, wrapWidth);
        matrix.pushPose();
        matrix.translate(x, y, 0.0F);
        matrix.scale(scale, scale, 1.0F);
        for (int index = 0; index < lines.size(); index++) {
            font.draw(matrix, lines.get(index), 0, index * INFO_PANEL_LINE_HEIGHT, color);
        }
        matrix.popPose();
        return y + (int) Math.ceil(lines.size() * INFO_PANEL_LINE_HEIGHT * (double) scale - 1.0E-4);
    }

    // ---- Custom extraction editor ----

    private void openCustomExtractionEditor(int slot, int mouseX, int mouseY, boolean applyAll) {
        if (customExtractionBox == null || !validStorageSlot(slot) || handler().getStackInSlot(slot).isEmpty()) return;
        closeCustomExtractionEditor();
        customExtractionSlot = slot;
        customExtractionAnchorX = mouseX;
        customExtractionAnchorY = mouseY;
        customExtractionApplyAll = applyAll;
        activeExtractionEditId = nextExtractionEditId++;
        extractionEditReady = false;
        extractionSliderDragging = false;
        layoutCustomExtractionBox();
        customExtractionBox.setVisible(true);
        customExtractionBox.active = false;
        customExtractionBox.setFocus(true);
        DeepNullNetwork.CHANNEL.sendToServer(ExtractionEditPacket.begin(menu.containerId, activeExtractionEditId, slot, applyAll));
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
            DeepNullNetwork.CHANNEL.sendToServer(ExtractionEditPacket.simple(menu.containerId, activeExtractionEditId, ExtractionEditPacket.UNDO));
        }
        openCustomExtractionEditor(slot, anchorX, anchorY, !customExtractionApplyAll);
        if (changed && customExtractionSlot == slot) {
            pendingCarryMode = mode;
            pendingCarryAmount = amount;
        }
    }

    /** Apply, Enter, Escape and clicking away all keep the limit already sent; Undo is the way back. */
    private void closeCustomExtractionEditor() {
        if (customExtractionBox == null) return;
        if (activeExtractionEditId != Long.MIN_VALUE) {
            DeepNullNetwork.CHANNEL.sendToServer(ExtractionEditPacket.simple(menu.containerId, activeExtractionEditId, ExtractionEditPacket.INVALIDATE));
        }
        customExtractionSlot = -1;
        customExtractionInitialValue = 0;
        customExtractionInitialMode = ItemExtractionMode.KEEP_NONE;
        customExtractionMode = ItemExtractionMode.KEEP_NONE;
        customExtractionApplyAll = false;
        pendingCarryMode = null;
        activeExtractionEditId = Long.MIN_VALUE;
        extractionEditReady = false;
        extractionSliderDragging = false;
        customExtractionBox.setFocus(false);
        customExtractionBox.setVisible(false);
        customExtractionBox.active = false;
    }

    public void handleExtractionEditResult(ExtractionEditResultPacket payload) {
        if (payload.containerId != menu.containerId || payload.editId != activeExtractionEditId) return;
        if (!payload.success) {
            if (payload.operation != ExtractionEditPacket.INVALIDATE) closeCustomExtractionEditor();
            return;
        }
        if (payload.operation == ExtractionEditPacket.BEGIN) {
            ItemExtractionMode mode = ItemExtractionMode.byProtocolId(payload.modeId);
            if (mode == null) {
                closeCustomExtractionEditor();
                return;
            }
            customExtractionInitialMode = mode;
            customExtractionMode = mode;
            customExtractionInitialValue = payload.minimum;
            setCustomExtractionBoxValue(payload.minimum);
            extractionEditReady = true;
            if (pendingCarryMode != null) {
                ItemExtractionMode carryMode = pendingCarryMode;
                pendingCarryMode = null;
                customExtractionMode = carryMode;
                setCustomExtractionBoxValue(pendingCarryAmount);
                sendExtractionSetting(carryMode, pendingCarryAmount);
            }
            customExtractionBox.active = true;
            // On 1.16 every cursor move fires the responder, which would resend the box value as a typed amount.
            suppressExtractionResponder = true;
            customExtractionBox.moveCursorToStart();
            customExtractionBox.setHighlightPos(customExtractionBox.getValue().length());
            suppressExtractionResponder = false;
        } else if (payload.operation == ExtractionEditPacket.UNDO) {
            customExtractionMode = customExtractionInitialMode;
            setCustomExtractionBoxValue(customExtractionInitialValue);
        }
    }

    private void layoutCustomExtractionBox() {
        int[] dialog = customExtractionDialogBounds();
        customExtractionBox.x = dialog[0] + EXTRACT_FIELD_INSET;
        customExtractionBox.y = dialog[1] + (dialog[3] - font.lineHeight) / 2 + 1;
    }

    private void renderCustomExtractionEditor(PoseStack matrix, int mouseX, int mouseY, float partialTicks) {
        if (!editorVisible()) return;
        layoutCustomExtractionBox();
        int[] popup = customExtractionPopupBounds();
        int[] dialog = customExtractionDialogBounds();
        matrix.pushPose();
        matrix.translate(0.0D, 0.0D, POPUP_Z);
        fill(matrix, popup[0], popup[1], popup[0] + popup[2], popup[1] + popup[3], 0xF0121820);
        NullShortcutController.outline(matrix, popup[0], popup[1], popup[2], popup[3], selectedPaletteColor(0xFF));
        font.draw(matrix, new TranslatableComponent("dn.custom_extract_limit.desc"), popup[0] + 8, popup[1] + 6, 0xFFFFFF);
        // Apply All sits on the heading row as a toggle, so it can be found without knowing Ctrl+Middle-click.
        int[] applyAll = customExtractionApplyAllBounds();
        fill(matrix, applyAll[0], applyAll[1], applyAll[0] + applyAll[2], applyAll[1] + applyAll[3],
                customExtractionApplyAll ? 0xFF2C4A6B : 0xFF1B222A);
        NullShortcutController.outline(matrix, applyAll[0], applyAll[1], applyAll[2], applyAll[3],
                customExtractionApplyAll ? 0xFF9EC7FF : EXTRACT_TRACK_COLOR);
        font.draw(matrix, new TranslatableComponent("dn.apply_all.desc"), applyAll[0] + 4, applyAll[1] + 2,
                customExtractionApplyAll ? 0x9EC7FF : 0x8A97A5);
        drawFitted(matrix, customExtractionMode.tooltip(parseCustomExtractionAmount()), popup[0] + 8, popup[1] + 17, popup[2] - 32, 0xBAC6D4);

        int[] slider = customExtractionSliderBounds();
        int centerY = slider[1] + slider[3] / 2;
        fill(matrix, slider[0], centerY - 1, slider[0] + slider[2], centerY + 1, EXTRACT_TRACK_COLOR);
        for (int index = 0; index < NullExtractionPresets.stopCount(); index++) {
            int x = extractionStopX(slider, index);
            fill(matrix, x - 2, centerY - 2, x + 3, centerY + 3, 0xFF718292);
        }
        int selectedX = extractionStopX(slider, NullExtractionPresets.indexOf(customExtractionMode, parseCustomExtractionAmount()));
        fill(matrix, selectedX - 3, centerY - 3, selectedX + 4, centerY + 4, selectedPaletteColor(0xFF));
        drawLock(matrix, extractionStopX(slider, NullExtractionPresets.stopCount() - 1) - 3, slider[1] - 9);

        fill(matrix, dialog[0], dialog[1], dialog[0] + dialog[2], dialog[1] + dialog[3], 0xFF1B222A);
        NullShortcutController.outline(matrix, dialog[0], dialog[1], dialog[2], dialog[3],
                extractionEditReady && customExtractionBox.isFocused() ? selectedPaletteColor(0xFF) : EXTRACT_TRACK_COLOR);
        drawEditorButton(matrix, customExtractionUndoButtonBounds(), new TranslatableComponent("dn.undo.desc"), extractionEditReady);
        drawEditorButton(matrix, customExtractionApplyButtonBounds(), new TranslatableComponent("dn.apply.desc"), extractionEditReady);
        customExtractionBox.render(matrix, mouseX, mouseY, partialTicks);
        matrix.popPose();
    }

    /** A small padlock over the Keep All stop (the main line draws the lock glyph, which 1.16 fonts lack). */
    private void drawLock(PoseStack matrix, int x, int y) {
        int color = 0xFFFFFFFF;
        fill(matrix, x + 1, y, x + 6, y + 1, color);
        fill(matrix, x + 1, y + 1, x + 2, y + 3, color);
        fill(matrix, x + 5, y + 1, x + 6, y + 3, color);
        fill(matrix, x, y + 3, x + 7, y + 8, color);
    }

    private void drawFitted(PoseStack matrix, Component text, int x, int y, int maxWidth, int color) {
        int width = font.width(text);
        if (width <= maxWidth) {
            font.draw(matrix, text, x, y, color);
            return;
        }
        float scale = Math.max(0.5F, maxWidth / (float) width);
        matrix.pushPose();
        matrix.translate(x, y, 0.0F);
        matrix.scale(scale, scale, 1.0F);
        font.draw(matrix, text, 0, 0, color);
        matrix.popPose();
    }

    private void drawEditorButton(PoseStack matrix, int[] bounds, Component label, boolean active) {
        fill(matrix, bounds[0], bounds[1], bounds[0] + bounds[2], bounds[1] + bounds[3], active ? 0xFF283746 : 0xFF1B222A);
        NullShortcutController.outline(matrix, bounds[0], bounds[1], bounds[2], bounds[3], active ? 0xFF718BA3 : 0xFF3C4854);
        font.draw(matrix, label, bounds[0] + (bounds[2] - font.width(label)) / 2.0F, bounds[1] + 3, active ? 0xFFFFFF : 0x71808F);
    }

    private boolean handleCustomExtractionEditorClick(double mouseX, double mouseY, int button) {
        if (button != 0 || !editorVisible()) return false;
        if (isWithin(customExtractionApplyAllBounds(), mouseX, mouseY)) {
            if (extractionEditReady) toggleCustomExtractionApplyAll();
            return true;
        }
        if (isWithin(customExtractionApplyButtonBounds(), mouseX, mouseY)) {
            closeCustomExtractionEditor();
            return true;
        }
        if (isWithin(customExtractionUndoButtonBounds(), mouseX, mouseY)) {
            if (extractionEditReady) {
                DeepNullNetwork.CHANNEL.sendToServer(ExtractionEditPacket.simple(menu.containerId, activeExtractionEditId, ExtractionEditPacket.UNDO));
            }
            return true;
        }
        if (isWithin(customExtractionSliderBounds(), mouseX, mouseY)) {
            if (extractionEditReady) {
                extractionSliderDragging = true;
                customExtractionBox.setFocus(false);
                setExtractionSliderFromMouse(mouseX);
            }
            return true;
        }
        if (isWithin(customExtractionDialogBounds(), mouseX, mouseY)) {
            customExtractionBox.setFocus(true);
            customExtractionBox.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        // Inside the popup but on no control: swallow the click so it never reaches the slots underneath.
        return isWithin(customExtractionPopupBounds(), mouseX, mouseY);
    }

    private int parseCustomExtractionAmount() {
        if (!validStorageSlot(customExtractionSlot) || customExtractionBox == null || customExtractionBox.getValue().isEmpty()) {
            return customExtractionInitialValue;
        }
        try {
            return Integer.parseInt(customExtractionBox.getValue());
        } catch (NumberFormatException ignored) {
            return customExtractionInitialValue;
        }
    }

    private void onCustomExtractionAmountChanged(String value) {
        if (suppressExtractionResponder || !extractionEditReady || value.isEmpty() || !validStorageSlot(customExtractionSlot)) return;
        // Cursor moves and clicks fire the responder with the same text on 1.16; only a real edit is a typed amount.
        if (value.equals(lastExtractionBoxValue)) return;
        lastExtractionBoxValue = value;
        long parsed;
        try {
            parsed = Long.parseLong(value);
        } catch (NumberFormatException ignored) {
            return;
        }
        int capacity = handler().getSlotLimit(customExtractionSlot);
        int amount = (int) Math.max(0L, Math.min(capacity, parsed));
        if (amount != parsed) setCustomExtractionBoxValue(amount);
        customExtractionMode = NullExtractionPresets.modeForTypedAmount(amount);
        sendExtractionSetting(customExtractionMode, amount);
    }

    private void setExtractionSliderFromMouse(double mouseX) {
        int[] bounds = customExtractionSliderBounds();
        double progress = bounds[2] <= 1 ? 0.0D : (mouseX - bounds[0]) / (double) bounds[2];
        setExtractionPreset((int) Math.round(progress * (NullExtractionPresets.stopCount() - 1)));
    }

    private void setExtractionPreset(int index) {
        if (!extractionEditReady || !validStorageSlot(customExtractionSlot)) return;
        ItemExtractionMode mode = NullExtractionPresets.modeAt(Math.max(0, Math.min(NullExtractionPresets.stopCount() - 1, index)));
        int amount = NullExtractionPresets.amountFor(mode, handler().getSlotLimit(customExtractionSlot));
        customExtractionMode = mode;
        setCustomExtractionBoxValue(amount);
        sendExtractionSetting(mode, amount);
    }

    private void sendExtractionSetting(ItemExtractionMode mode, int amount) {
        if (!extractionEditReady || activeExtractionEditId == Long.MIN_VALUE) return;
        DeepNullNetwork.CHANNEL.sendToServer(ExtractionEditPacket.set(menu.containerId, activeExtractionEditId, mode, amount));
    }

    private void setCustomExtractionBoxValue(int amount) {
        if (customExtractionBox == null) return;
        String value = Integer.toString(Math.max(0, amount));
        if (value.equals(customExtractionBox.getValue())) return;
        lastExtractionBoxValue = value;
        suppressExtractionResponder = true;
        customExtractionBox.setValue(value);
        suppressExtractionResponder = false;
    }

    private static int extractionStopX(int[] slider, int index) {
        return slider[0] + Math.round((slider[2] - 1) * (index / (float) (NullExtractionPresets.stopCount() - 1)));
    }

    /** Bounds arrays are {x, y, width, height}. */
    private int[] customExtractionPopupBounds() {
        if (!validStorageSlot(customExtractionSlot)) return new int[]{0, 0, 0, 0};
        int targetX = customExtractionAnchorX - EXTRACT_DIALOG_WIDTH / 2;
        int x = Math.max(leftPos + 4, Math.min(leftPos + imageWidth - EXTRACT_DIALOG_WIDTH - 4, targetX));
        int minY = topPos + 4;
        if (NullShortcutController.usesHeaderRail(topPos)) {
            // A Top rail sharing the title bar would otherwise sit on the editor's top edge and take its clicks.
            minY = Math.max(minY, topPos + 1 + NullShortcutController.CHIP_HEIGHT + 2);
        }
        int y = Math.max(minY, customExtractionAnchorY - EXTRACT_DIALOG_HEIGHT - 12);
        return new int[]{x, y, EXTRACT_DIALOG_WIDTH, EXTRACT_DIALOG_HEIGHT};
    }

    private int[] customExtractionDialogBounds() {
        int[] popup = customExtractionPopupBounds();
        return new int[]{popup[0] + (EXTRACT_DIALOG_WIDTH - EXTRACT_FIELD_WIDTH) / 2, popup[1] + 44, EXTRACT_FIELD_WIDTH, EXTRACT_FIELD_HEIGHT};
    }

    private int[] customExtractionSliderBounds() {
        int[] popup = customExtractionPopupBounds();
        return new int[]{popup[0] + EXTRACT_SLIDER_PADDING, popup[1] + EXTRACT_SLIDER_Y, popup[2] - EXTRACT_SLIDER_PADDING * 2, EXTRACT_SLIDER_HEIGHT};
    }

    private int[] customExtractionUndoButtonBounds() {
        int[] popup = customExtractionPopupBounds();
        return new int[]{popup[0] + 8, popup[1] + popup[3] - EXTRACT_BUTTON_HEIGHT - 7, EXTRACT_BUTTON_WIDTH, EXTRACT_BUTTON_HEIGHT};
    }

    private int[] customExtractionApplyAllBounds() {
        int[] popup = customExtractionPopupBounds();
        int width = font.width(new TranslatableComponent("dn.apply_all.desc")) + 8;
        return new int[]{popup[0] + popup[2] - width - 6, popup[1] + 4, width, 12};
    }

    private int[] customExtractionApplyButtonBounds() {
        int[] popup = customExtractionPopupBounds();
        return new int[]{popup[0] + popup[2] - EXTRACT_BUTTON_WIDTH - 8, popup[1] + popup[3] - EXTRACT_BUTTON_HEIGHT - 7,
                EXTRACT_BUTTON_WIDTH, EXTRACT_BUTTON_HEIGHT};
    }

    private static boolean isWithin(int[] bounds, double mouseX, double mouseY) {
        return isWithin(mouseX, mouseY, bounds[0], bounds[1], bounds[2], bounds[3]);
    }

    private static boolean isWithin(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
