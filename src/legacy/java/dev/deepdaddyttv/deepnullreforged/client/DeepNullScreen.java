package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullLayout;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket;
import dev.deepdaddyttv.deepnullreforged.network.ExtractionEditResultPacket;
import dev.deepdaddyttv.deepnullreforged.network.MenuSlotActionPacket;
import dev.deepdaddyttv.deepnullreforged.network.OpenMenuViewPacket;
import dev.deepdaddyttv.deepnullreforged.network.StorageActionPacket;
import dev.deepdaddyttv.deepnullreforged.network.StorageActionResultPacket;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.InputMappings;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.IFormattableTextComponent;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.TranslationTextComponent;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DeepNullScreen extends ContainerScreen<DeepNullMenu> {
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

    private final ResourceLocation texture;
    private final NullShortcutController shortcutController = new NullShortcutController(TAB_BUTTON_WIDTH - 1);
    private final Map<Long, PendingStorageAction> pendingStorageActions = new HashMap<>();
    private long nextStorageNonce = 1L;
    private int pendingSwapSlot = -1;
    private int pendingMergeSlot = -1;
    private int pendingClearSlot = -1;
    private ItemStack pendingClearIdentity = ItemStack.EMPTY;
    private int latchedReorderSlot = -1;
    private boolean tertiaryClickCaptured;

    // Custom extraction editor (middle-click an occupied slot).
    private TextFieldWidget customExtractionBox;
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

    public DeepNullScreen(DeepNullMenu menu, PlayerInventory inventory, ITextComponent title) {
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
        customExtractionBox = new TextFieldWidget(font, 0, 0, EXTRACT_FIELD_WIDTH - 2 * EXTRACT_FIELD_INSET, font.lineHeight,
                new TranslationTextComponent("dn.custom_extract_amount.desc"));
        customExtractionBox.setMaxLength(10);
        customExtractionBox.setBordered(false);
        customExtractionBox.setTextColor(0xFFFFFF);
        customExtractionBox.setTextColorUneditable(0xFFFFFF);
        customExtractionBox.setFilter(value -> value.chars().allMatch(Character::isDigit));
        customExtractionBox.setResponder(this::onCustomExtractionAmountChanged);
        customExtractionBox.setVisible(false);
        customExtractionBox.active = false;
    }

    private DeepNullItemHandler handler() {
        return menu.getHandler();
    }

    private boolean editorVisible() {
        return customExtractionBox != null && customExtractionBox.isVisible();
    }

    // ---- Rendering ----

    @Override
    public void render(MatrixStack matrix, int mouseX, int mouseY, float partialTicks) {
        renderBackground(matrix);
        super.render(matrix, mouseX, mouseY, partialTicks);
        shortcutController.render(matrix, font, mouseX, mouseY, leftPos, topPos, imageWidth, imageHeight, SHORTCUT_ACTIONS, this::hasPendingAction);
        renderPendingMarkers(matrix);
        renderCustomExtractionEditor(matrix, mouseX, mouseY, partialTicks);
        ITextComponent railTooltip = shortcutController.tooltipAt(mouseX, mouseY, SHORTCUT_ACTIONS);
        if (railTooltip != null) {
            renderComponentTooltip(matrix, TooltipWrap.wrap(java.util.Collections.singletonList(railTooltip)), mouseX, mouseY);
        } else if (editorVisible() && isWithin(customExtractionApplyAllBounds(), mouseX, mouseY)) {
            renderComponentTooltip(matrix, TooltipWrap.wrap(java.util.Collections.singletonList(
                    new TranslationTextComponent("dn.apply_all.tooltip"))), mouseX, mouseY);
        } else if (!(editorVisible() && isWithin(customExtractionPopupBounds(), mouseX, mouseY))) {
            renderTooltip(matrix, mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(MatrixStack matrix, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        minecraft.getTextureManager().bind(texture);
        blit(matrix, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        TitleBarDecoration.coverForTitle(matrix, texture, leftPos, topPos, TitleBarDecoration.STANDARD_X, titleLabelX,
                Math.min(font.width(title), titleRoom()));
        // The Upgrades tab on the right edge (main line).
        minecraft.getTextureManager().bind(UPGRADE_BUTTON_TEXTURE);
        blit(matrix, upgradeButtonX(), topPos + UPGRADE_BUTTON_Y, TAB_BUTTON_U, UPGRADE_BUTTON_V, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT);
        highlightSelectedSlot(matrix);
    }

    /** The held Null's selected slot gets a tier-coloured glow (main line). */
    private void highlightSelectedSlot(MatrixStack matrix) {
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
    protected void renderLabels(MatrixStack matrix, int mouseX, int mouseY) {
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
    private void renderPendingMarkers(MatrixStack matrix) {
        matrix.pushPose();
        matrix.translate(0.0D, 0.0D, 310.0D);
        markPending(matrix, pendingSwapSlot, NullShortcutController.Action.SWAP.color());
        markPending(matrix, pendingMergeSlot, NullShortcutController.Action.MERGE.color());
        markPending(matrix, pendingClearSlot, NullShortcutController.Action.CLEAR.color());
        matrix.popPose();
    }

    private void markPending(MatrixStack matrix, int slotIndex, int color) {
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
    protected void renderTooltip(MatrixStack matrix, int mouseX, int mouseY) {
        if (minecraft.player.inventory.getCarried().isEmpty() && isOverUpgradeButton(mouseX, mouseY)) {
            renderTooltip(matrix, new TranslationTextComponent("dn.upgrades_screen.desc"), mouseX, mouseY);
            return;
        }
        if (minecraft.player.inventory.getCarried().isEmpty() && hoveredSlot != null && hoveredSlot.hasItem()) {
            int slot = menu.slots.indexOf(hoveredSlot);
            if (slot >= 0 && slot < menu.getTier().slots()) {
                DeepNullItemHandler handler = handler();
                List<ITextComponent> lines = getTooltipFromItem(hoveredSlot.getItem());
                lines.add(label("dn.extract.desc", handler.getExtractionTooltip(slot)));
                lines.add(label("dn.place.desc", handler.getPlacementMode(slot).tooltip()));
                renderComponentTooltip(matrix, TooltipWrap.wrap(lines), mouseX, mouseY);
                return;
            }
        }
        super.renderTooltip(matrix, mouseX, mouseY);
    }

    private static ITextComponent label(String key, ITextComponent value) {
        IFormattableTextComponent line = new TranslationTextComponent(key).append(": ").append(value);
        return line.withStyle(TextFormatting.GRAY);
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

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        return super.hasClickedOutside(mouseX, mouseY, left, top, button)
                && !isOverUpgradeButton(mouseX, mouseY)
                && !shortcutController.isOverRail(mouseX, mouseY, SHORTCUT_ACTIONS);
    }

    // ---- Input ----

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        NullShortcutController.Action chip = shortcutController.handleClick(mouseX, mouseY, button, SHORTCUT_ACTIONS);
        if (chip != null) {
            if (shortcutController.isArmed(chip)) cancelPendingExcept(chip);
            else cancelAllPendingActions();
            return true;
        }
        if (shortcutController.consumedLastClick()) return true;
        if (button == 2 && captureTertiaryClick(mouseX, mouseY)) return true;
        if (editorVisible()) {
            if (handleCustomExtractionEditorClick(mouseX, mouseY, button)) return true;
            if (!isWithin(customExtractionPopupBounds(), mouseX, mouseY)) closeCustomExtractionEditor();
        }
        Slot slot = findStorageSlot(mouseX, mouseY);
        if (pendingClearSlot >= 0 && (slot == null || slot.getSlotIndex() != pendingClearSlot)) clearPendingClear();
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
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (delta != 0.0D && editorVisible() && isWithin(customExtractionPopupBounds(), mouseX, mouseY)) {
            int current = NullExtractionPresets.indexOf(customExtractionMode, parseCustomExtractionAmount());
            setExtractionPreset(current + (delta > 0.0D ? 1 : -1));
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
        if (shortcutController.shouldCancelPendingOnRelease(NullShortcutController.Action.CLEAR)) clearPendingClear();
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (editorVisible() && customExtractionBox.isFocused()) return customExtractionBox.charTyped(codePoint, modifiers);
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void tick() {
        super.tick();
        if (pendingClearSlot >= 0
                && (shortcutController.activeAction(SHORTCUT_ACTIONS) != NullShortcutController.Action.CLEAR
                || !validStorageSlot(pendingClearSlot)
                || !ItemStack.matches(handler().getStackInSlot(pendingClearSlot), pendingClearIdentity))) {
            clearPendingClear();
        }
        if (!shortcutController.isActive(NullShortcutController.Action.SWAP)) latchedReorderSlot = -1;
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
        pendingStorageActions.clear();
        cancelAllPendingActions();
        shortcutController.clearAll();
        super.removed();
    }

    /** P+click cycles a slot's placement mode (main line); Ctrl and Alt clicks go through the shortcut rail. */
    private boolean handlePlacementClick(int slot, boolean primary) {
        if (!InputMappings.isKeyDown(minecraft.getWindow().getWindow(), GLFW.GLFW_KEY_P)) return false;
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
                } else if (pendingClearSlot < 0) {
                    pendingClearSlot = slot;
                    pendingClearIdentity = stack.copy();
                } else if (pendingClearSlot != slot || !ItemStack.matches(stack, pendingClearIdentity)) {
                    clearPendingClear();
                } else {
                    requestStorageAction(NullStorageAction.CLEAR, slot, slot);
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
        pendingStorageActions.put(nonce, new PendingStorageAction(action, sourceSlot, targetSlot));
        DeepNullNetwork.CHANNEL.sendToServer(new StorageActionPacket(menu.containerId, nonce, action.id(), sourceSlot, targetSlot));
    }

    public void handleStorageActionResult(StorageActionResultPacket payload) {
        if (payload.containerId != menu.containerId) return;
        PendingStorageAction pending = pendingStorageActions.remove(payload.nonce);
        if (pending == null) return;
        cancelPendingFor(pending.action);
        if (payload.success && pending.action != NullStorageAction.SORT) shortcutController.clearArmed(actionFor(pending.action));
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

    private void clearPendingClear() {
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

        PendingStorageAction(NullStorageAction action, int sourceSlot, int targetSlot) {
            this.action = action;
            this.sourceSlot = sourceSlot;
            this.targetSlot = targetSlot;
        }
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
            customExtractionBox.moveCursorToStart();
            customExtractionBox.setHighlightPos(customExtractionBox.getValue().length());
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

    private void renderCustomExtractionEditor(MatrixStack matrix, int mouseX, int mouseY, float partialTicks) {
        if (!editorVisible()) return;
        layoutCustomExtractionBox();
        int[] popup = customExtractionPopupBounds();
        int[] dialog = customExtractionDialogBounds();
        matrix.pushPose();
        matrix.translate(0.0D, 0.0D, POPUP_Z);
        fill(matrix, popup[0], popup[1], popup[0] + popup[2], popup[1] + popup[3], 0xF0121820);
        NullShortcutController.outline(matrix, popup[0], popup[1], popup[2], popup[3], selectedPaletteColor(0xFF));
        font.draw(matrix, new TranslationTextComponent("dn.custom_extract_limit.desc"), popup[0] + 8, popup[1] + 6, 0xFFFFFF);
        // Apply All sits on the heading row as a toggle, so it can be found without knowing Ctrl+Middle-click.
        int[] applyAll = customExtractionApplyAllBounds();
        fill(matrix, applyAll[0], applyAll[1], applyAll[0] + applyAll[2], applyAll[1] + applyAll[3],
                customExtractionApplyAll ? 0xFF2C4A6B : 0xFF1B222A);
        NullShortcutController.outline(matrix, applyAll[0], applyAll[1], applyAll[2], applyAll[3],
                customExtractionApplyAll ? 0xFF9EC7FF : EXTRACT_TRACK_COLOR);
        font.draw(matrix, new TranslationTextComponent("dn.apply_all.desc"), applyAll[0] + 4, applyAll[1] + 2,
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
        drawEditorButton(matrix, customExtractionUndoButtonBounds(), new TranslationTextComponent("dn.undo.desc"), extractionEditReady);
        drawEditorButton(matrix, customExtractionApplyButtonBounds(), new TranslationTextComponent("dn.apply.desc"), extractionEditReady);
        customExtractionBox.render(matrix, mouseX, mouseY, partialTicks);
        matrix.popPose();
    }

    /** A small padlock over the Keep All stop (the main line draws the lock glyph, which 1.16 fonts lack). */
    private void drawLock(MatrixStack matrix, int x, int y) {
        int color = 0xFFFFFFFF;
        fill(matrix, x + 1, y, x + 6, y + 1, color);
        fill(matrix, x + 1, y + 1, x + 2, y + 3, color);
        fill(matrix, x + 5, y + 1, x + 6, y + 3, color);
        fill(matrix, x, y + 3, x + 7, y + 8, color);
    }

    private void drawFitted(MatrixStack matrix, ITextComponent text, int x, int y, int maxWidth, int color) {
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

    private void drawEditorButton(MatrixStack matrix, int[] bounds, ITextComponent label, boolean active) {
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
        int width = font.width(new TranslationTextComponent("dn.apply_all.desc")) + 8;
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
