package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.matrix.MatrixStack;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullStyle;
import dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.network.NullWorkbenchStylePacket;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.ClickType;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** Craft, Sync and Style tabs of the Null Workbench, laid out like the main line's screen. */
public class NullWorkbenchScreen extends ContainerScreen<NullWorkbenchMenu> {
    private static final ResourceLocation CRAFT_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_gui.png");
    private static final ResourceLocation SYNC_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_sync_gui.png");
    private static final ResourceLocation STYLE_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_style_gui.png");
    private static final ResourceLocation CRAFT_TAB_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_tab.png");
    private static final ResourceLocation CRAFT_TAB_ACTIVE_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_tab_active.png");
    private static final ResourceLocation SYNC_TAB_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_sync_tab.png");
    private static final ResourceLocation SYNC_TAB_ACTIVE_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_sync_tab_active.png");
    private static final ResourceLocation STYLE_TAB_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_style_tab.png");
    private static final ResourceLocation STYLE_TAB_ACTIVE_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_style_tab_active.png");
    private static final ResourceLocation CRAFT_PROGRESS_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_gui_bar_progress.png");
    private static final ResourceLocation SYNC_PROGRESS_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_sync_gui_progress.png");

    private static final int GUI_WIDTH = 252;
    private static final int GUI_HEIGHT = 246;
    private static final int TAB_U = 40;
    private static final int TAB_V = 53;
    private static final int TAB_WIDTH = 49;
    private static final int TAB_HEIGHT = 15;
    private static final int TAB_START_X = 16;
    private static final int TAB_GAP = 2;
    private static final int TAB_Y_OFFSET = 13;
    private static final int SLOT_SIZE = 32;
    private static final int LARGE_SLOT_HITBOX_X_OFFSET = 2;
    private static final int NULL_SLOT_X = 16;
    private static final int NULL_SLOT_Y = 56;
    private static final int SYNC_SLOT_X = 56;
    private static final int SYNC_SLOT_Y = 56;
    private static final int PREVIEW_LEFT_X = 159;
    private static final int PREVIEW_LEFT_Y = 56;
    private static final int PREVIEW_RIGHT_X = 199;
    private static final int PREVIEW_RIGHT_Y = 56;
    private static final int STYLE_NULL_SLOT_X = 36;
    private static final int STYLE_NULL_SLOT_Y = 25;
    private static final int STYLE_MODIFIER_SLOT_X = 76;
    private static final int STYLE_MODIFIER_SLOT_Y = 25;
    private static final int STYLE_OUTPUT_PREVIEW_X = 179;
    private static final int STYLE_OUTPUT_PREVIEW_Y = 25;
    private static final int CRAFT_PROGRESS_X = 61;
    private static final int CRAFT_PROGRESS_Y = 93;
    private static final int CRAFT_PROGRESS_WIDTH = 133;
    private static final int CRAFT_PROGRESS_HEIGHT = 26;
    private static final int SYNC_PROGRESS_X = 103;
    private static final int SYNC_PROGRESS_Y = 60;
    private static final int SYNC_PROGRESS_WIDTH = 46;
    private static final int SYNC_PROGRESS_HEIGHT = 23;
    private static final int STYLE_PICKER_X = 46;
    private static final int STYLE_PICKER_Y = 73;
    private static final int STYLE_PICKER_SIZE = 68;
    private static final int STYLE_HUE_X = 119;
    private static final int STYLE_HUE_Y = 73;
    private static final int STYLE_HUE_WIDTH = 10;
    private static final int STYLE_HUE_HEIGHT = 68;
    private static final int STYLE_FRAME_BOX_X = 141;
    private static final int STYLE_FRAME_BOX_Y = 76;
    private static final int STYLE_GLASS_BOX_X = 141;
    private static final int STYLE_GLASS_BOX_Y = 104;
    private static final int STYLE_BOX_WIDTH = 42;
    private static final int STYLE_BOX_HEIGHT = 12;
    private static final int STYLE_APPLY_BUTTON_X = 142;
    private static final int STYLE_APPLY_BUTTON_Y = 128;
    private static final int STYLE_APPLY_BUTTON_WIDTH = 26;
    private static final int STYLE_APPLY_BUTTON_HEIGHT = 15;
    private static final int STYLE_RESET_BUTTON_X = 177;
    private static final int STYLE_RESET_BUTTON_Y = 128;
    private static final int STYLE_RESET_BUTTON_WIDTH = 35;
    private static final int STYLE_RESET_BUTTON_HEIGHT = 15;
    private static final int STYLE_CLICK_PADDING = 2;
    private static final int SYNC_BACKUP_BUTTON_X = 34;
    private static final int SYNC_RESTORE_BUTTON_X = 108;
    private static final int SYNC_BUTTON_Y = 105;
    private static final int SYNC_BUTTON_WIDTH = 64;
    private static final int SYNC_BUTTON_HEIGHT = 20;

    private WorkbenchTab activeTab = WorkbenchTab.CRAFT;
    private StyleTarget selectedStyleTarget = StyleTarget.FRAME;
    private Button backupButton;
    private Button restoreButton;
    private TextFieldWidget frameColorBox;
    private TextFieldWidget glassColorBox;
    private boolean draggingStylePicker;
    private boolean draggingHueStrip;
    private ItemStack styleSourceSnapshot = ItemStack.EMPTY;

    public NullWorkbenchScreen(NullWorkbenchMenu menu, PlayerInventory inventory, ITextComponent title) {
        super(menu, inventory, title);
        this.imageWidth = GUI_WIDTH;
        this.imageHeight = GUI_HEIGHT;
        this.inventoryLabelX = 32;
        this.inventoryLabelY = 140;
        this.titleLabelX = 16;
        this.titleLabelY = 6;
    }

    @Override
    protected void init() {
        super.init();
        // The tabs sit above the panel. On short windows the centred panel leaves no room for them,
        // so move it down as far as the window allows.
        topPos = Math.max(topPos, Math.min(TAB_Y_OFFSET, height - imageHeight));

        frameColorBox = addButton(createColorBox(STYLE_FRAME_BOX_X, STYLE_FRAME_BOX_Y, "container.deepnullreforged.null_workbench.frame_color"));
        glassColorBox = addButton(createColorBox(STYLE_GLASS_BOX_X, STYLE_GLASS_BOX_Y, "container.deepnullreforged.null_workbench.glass_color"));
        backupButton = addButton(new Button(leftPos + SYNC_BACKUP_BUTTON_X, topPos + SYNC_BUTTON_Y, SYNC_BUTTON_WIDTH, SYNC_BUTTON_HEIGHT,
                new TranslationTextComponent("container.deepnullreforged.null_workbench.backup"), button -> clickMenuButton(NullWorkbenchMenu.BUTTON_BACKUP)));
        restoreButton = addButton(new Button(leftPos + SYNC_RESTORE_BUTTON_X, topPos + SYNC_BUTTON_Y, SYNC_BUTTON_WIDTH, SYNC_BUTTON_HEIGHT,
                new TranslationTextComponent("container.deepnullreforged.null_workbench.restore"), button -> clickMenuButton(NullWorkbenchMenu.BUTTON_RESTORE)));

        refreshStyleFields();
        updateWidgetVisibility();
        updateMachineSlotState();
    }

    private TextFieldWidget createColorBox(int x, int y, String key) {
        TextFieldWidget box = new TextFieldWidget(font, leftPos + x + 1, topPos + y + 1, STYLE_BOX_WIDTH, STYLE_BOX_HEIGHT, new TranslationTextComponent(key));
        box.setMaxLength(7);
        box.setFilter(value -> value.isEmpty() || value.matches("#?[0-9a-fA-F]{0,6}"));
        box.setBordered(false);
        box.setTextColor(0xFFFFFF);
        box.setTextColorUneditable(0xFFFFFF);
        return box;
    }

    private void clickMenuButton(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    public void tick() {
        super.tick();
        frameColorBox.tick();
        glassColorBox.tick();
        updateWidgetVisibility();
        updateMachineSlotState();
        if (activeTab == WorkbenchTab.STYLE) {
            ItemStack current = menu.getNullStack();
            if (!ItemStack.matches(current, styleSourceSnapshot)) refreshStyleFields();
        }
    }

    @Override
    public void render(MatrixStack pose, int mouseX, int mouseY, float partialTick) {
        renderBackground(pose);
        super.render(pose, mouseX, mouseY, partialTick);
        renderTooltip(pose, mouseX, mouseY);
        renderCustomTooltips(pose, mouseX, mouseY);
    }

    @Override
    protected void renderBg(MatrixStack pose, float partialTick, int mouseX, int mouseY) {
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        renderTabs(pose);
        ResourceLocation background = activeTab == WorkbenchTab.CRAFT ? CRAFT_TEXTURE : activeTab == WorkbenchTab.SYNC ? SYNC_TEXTURE : STYLE_TEXTURE;
        minecraft.getTextureManager().bind(background);
        blit(pose, leftPos, topPos, 0, 0, imageWidth, imageHeight);

        if (activeTab == WorkbenchTab.CRAFT) {
            renderProgress(pose, CRAFT_PROGRESS_TEXTURE, CRAFT_PROGRESS_X, CRAFT_PROGRESS_Y, CRAFT_PROGRESS_WIDTH, CRAFT_PROGRESS_HEIGHT,
                    menu.getCraftProgress() / (float) menu.getCraftDuration());
        } else if (activeTab == WorkbenchTab.SYNC) {
            renderProgress(pose, SYNC_PROGRESS_TEXTURE, SYNC_PROGRESS_X, SYNC_PROGRESS_Y, SYNC_PROGRESS_WIDTH, SYNC_PROGRESS_HEIGHT,
                    menu.getSyncProgress() / (float) menu.getSyncDuration());
            renderLargeSlotFrame(pose, leftPos + PREVIEW_LEFT_X, topPos + PREVIEW_LEFT_Y);
            renderLargeSlotFrame(pose, leftPos + PREVIEW_RIGHT_X, topPos + PREVIEW_RIGHT_Y);
            renderLargeSlotItem(menu.getNullStack(), leftPos + NULL_SLOT_X, topPos + NULL_SLOT_Y);
            renderLargeSlotItem(menu.getSynchronizerStack(), leftPos + SYNC_SLOT_X, topPos + SYNC_SLOT_Y);
            renderLargeSlotItem(menu.getSyncNullOutputStack(), leftPos + PREVIEW_LEFT_X, topPos + PREVIEW_LEFT_Y);
            renderLargeSlotItem(menu.getSyncSynchronizerOutputStack(), leftPos + PREVIEW_RIGHT_X, topPos + PREVIEW_RIGHT_Y);
            renderLargeSlotHover(pose, mouseX, mouseY, leftPos + NULL_SLOT_X, topPos + NULL_SLOT_Y);
            renderLargeSlotHover(pose, mouseX, mouseY, leftPos + SYNC_SLOT_X, topPos + SYNC_SLOT_Y);
            renderLargeSlotHover(pose, mouseX, mouseY, leftPos + PREVIEW_LEFT_X, topPos + PREVIEW_LEFT_Y);
            renderLargeSlotHover(pose, mouseX, mouseY, leftPos + PREVIEW_RIGHT_X, topPos + PREVIEW_RIGHT_Y);
        } else {
            renderLargeSlotItem(menu.getNullStack(), leftPos + STYLE_NULL_SLOT_X, topPos + STYLE_NULL_SLOT_Y);
            renderLargeSlotItem(menu.getStyleModifierStack(), leftPos + STYLE_MODIFIER_SLOT_X, topPos + STYLE_MODIFIER_SLOT_Y);
            if (hasStyledNull()) {
                renderStyleGradient(pose);
                renderStyleSelection(pose);
                renderLargeSlotItem(previewStack(), leftPos + STYLE_OUTPUT_PREVIEW_X, topPos + STYLE_OUTPUT_PREVIEW_Y);
            }
            renderLargeSlotHover(pose, mouseX, mouseY, leftPos + STYLE_NULL_SLOT_X, topPos + STYLE_NULL_SLOT_Y);
            renderLargeSlotHover(pose, mouseX, mouseY, leftPos + STYLE_MODIFIER_SLOT_X, topPos + STYLE_MODIFIER_SLOT_Y);
            renderLargeSlotHover(pose, mouseX, mouseY, leftPos + STYLE_OUTPUT_PREVIEW_X, topPos + STYLE_OUTPUT_PREVIEW_Y);
        }
    }

    @Override
    protected void renderLabels(MatrixStack pose, int mouseX, int mouseY) {
        font.draw(pose, title, titleLabelX, titleLabelY, 0xFFFFFF);
        if (activeTab != WorkbenchTab.STYLE) {
            font.draw(pose, inventory.getDisplayName(), inventoryLabelX, inventoryLabelY, 0xFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && (clickTab(mouseX, mouseY, 0, WorkbenchTab.CRAFT)
                || clickTab(mouseX, mouseY, 1, WorkbenchTab.SYNC)
                || clickTab(mouseX, mouseY, 2, WorkbenchTab.STYLE))) {
            return true;
        }

        if (activeTab != WorkbenchTab.CRAFT) {
            int nullSlotX = activeTab == WorkbenchTab.STYLE ? STYLE_NULL_SLOT_X : NULL_SLOT_X;
            int nullSlotY = activeTab == WorkbenchTab.STYLE ? STYLE_NULL_SLOT_Y : NULL_SLOT_Y;
            if (clickLargeSlot(mouseX, mouseY, button, leftPos + nullSlotX, topPos + nullSlotY, NullWorkbenchBlockEntity.NULL_SLOT)) return true;
            if (activeTab == WorkbenchTab.SYNC) {
                if (clickLargeSlot(mouseX, mouseY, button, leftPos + SYNC_SLOT_X, topPos + SYNC_SLOT_Y, NullWorkbenchBlockEntity.SYNCHRONIZER_SLOT)
                        || clickLargeSlot(mouseX, mouseY, button, leftPos + PREVIEW_LEFT_X, topPos + PREVIEW_LEFT_Y, NullWorkbenchBlockEntity.SYNC_NULL_OUTPUT_SLOT)
                        || clickLargeSlot(mouseX, mouseY, button, leftPos + PREVIEW_RIGHT_X, topPos + PREVIEW_RIGHT_Y, NullWorkbenchBlockEntity.SYNC_SYNCHRONIZER_OUTPUT_SLOT)) {
                    return true;
                }
            } else {
                // Taking the Null from the output preview applies the chosen style first, the same as pressing Apply.
                // Taking it from the input slot returns it as it is.
                if (hasStyledNull() && minecraft.player.inventory.getCarried().isEmpty()
                        && insideAbsolute(mouseX, mouseY, leftPos + STYLE_OUTPUT_PREVIEW_X + LARGE_SLOT_HITBOX_X_OFFSET, topPos + STYLE_OUTPUT_PREVIEW_Y, SLOT_SIZE, SLOT_SIZE)) {
                    if (!ItemStack.matches(previewStack(), menu.getNullStack())) applyStyle(false);
                    clickLargeSlot(mouseX, mouseY, button, leftPos + STYLE_OUTPUT_PREVIEW_X, topPos + STYLE_OUTPUT_PREVIEW_Y, NullWorkbenchBlockEntity.NULL_SLOT);
                    return true;
                }
                if (clickLargeSlot(mouseX, mouseY, button, leftPos + STYLE_MODIFIER_SLOT_X, topPos + STYLE_MODIFIER_SLOT_Y, NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT)) return true;
                if (handleStylePickerClick(mouseX, mouseY, button)) return true;
                if (hasStyledNull() && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                    if (insideAbsolute(mouseX, mouseY, leftPos + STYLE_APPLY_BUTTON_X - STYLE_CLICK_PADDING, topPos + STYLE_APPLY_BUTTON_Y - STYLE_CLICK_PADDING,
                            STYLE_APPLY_BUTTON_WIDTH + STYLE_CLICK_PADDING * 2, STYLE_APPLY_BUTTON_HEIGHT + STYLE_CLICK_PADDING * 2)) {
                        applyStyle(false);
                        return true;
                    }
                    if (insideAbsolute(mouseX, mouseY, leftPos + STYLE_RESET_BUTTON_X - STYLE_CLICK_PADDING, topPos + STYLE_RESET_BUTTON_Y - STYLE_CLICK_PADDING,
                            STYLE_RESET_BUTTON_WIDTH + STYLE_CLICK_PADDING * 2, STYLE_RESET_BUTTON_HEIGHT + STYLE_CLICK_PADDING * 2)) {
                        applyStyle(true);
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (activeTab == WorkbenchTab.STYLE && hasStyledNull() && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            int localX = (int) mouseX - leftPos;
            int localY = (int) mouseY - topPos;
            if (draggingStylePicker) {
                updateColorFromPicker(localX, localY);
                return true;
            }
            if (draggingHueStrip) {
                updateColorFromHue(localY);
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingStylePicker = false;
        draggingHueStrip = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Typing a colour must not close the screen or trigger inventory keys.
        if (keyCode != GLFW.GLFW_KEY_ESCAPE) {
            for (TextFieldWidget box : new TextFieldWidget[]{frameColorBox, glassColorBox}) {
                if (box.isVisible() && box.isFocused()) {
                    box.keyPressed(keyCode, scanCode, modifiers);
                    return true;
                }
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void renderTabs(MatrixStack pose) {
        drawTab(pose, activeTab == WorkbenchTab.CRAFT ? CRAFT_TAB_ACTIVE_TEXTURE : CRAFT_TAB_TEXTURE, tabX(0));
        drawTab(pose, activeTab == WorkbenchTab.SYNC ? SYNC_TAB_ACTIVE_TEXTURE : SYNC_TAB_TEXTURE, tabX(1));
        drawTab(pose, activeTab == WorkbenchTab.STYLE ? STYLE_TAB_ACTIVE_TEXTURE : STYLE_TAB_TEXTURE, tabX(2));
    }

    private void drawTab(MatrixStack pose, ResourceLocation texture, int x) {
        minecraft.getTextureManager().bind(texture);
        blit(pose, x, tabY(), TAB_U, TAB_V, TAB_WIDTH, TAB_HEIGHT);
    }

    private void renderProgress(MatrixStack pose, ResourceLocation texture, int x, int y, int width, int height, float fraction) {
        int filled = Math.round(width * Math.max(0.0F, Math.min(1.0F, fraction)));
        if (filled <= 0) return;
        minecraft.getTextureManager().bind(texture);
        blit(pose, leftPos + x, topPos + y, x, y, filled, height);
    }

    private void renderLargeSlotItem(ItemStack stack, int x, int y) {
        if (stack.isEmpty()) return;
        RenderSystem.pushMatrix();
        RenderSystem.translatef(x + 1.0F, y + 1.0F, 0.0F);
        RenderSystem.scalef(2.0F, 2.0F, 1.0F);
        itemRenderer.renderAndDecorateItem(stack, 0, 0);
        RenderSystem.popMatrix();
    }

    private void renderLargeSlotFrame(MatrixStack pose, int x, int y) {
        outline(pose, x + LARGE_SLOT_HITBOX_X_OFFSET, y, SLOT_SIZE, SLOT_SIZE, 0xFF8C8C8C);
    }

    private void renderLargeSlotHover(MatrixStack pose, int mouseX, int mouseY, int x, int y) {
        int hoverX = x + LARGE_SLOT_HITBOX_X_OFFSET;
        if (insideAbsolute(mouseX, mouseY, hoverX, y, SLOT_SIZE, SLOT_SIZE)) {
            pose.pushPose();
            pose.translate(0.0D, 0.0D, 300.0D);
            fill(pose, hoverX + 1, y + 1, hoverX + SLOT_SIZE - 1, y + SLOT_SIZE - 1, 0x22FFFFFF);
            outline(pose, hoverX, y, SLOT_SIZE, SLOT_SIZE, 0xFFFFFFFF);
            pose.popPose();
        }
    }

    private static void outline(MatrixStack pose, int x, int y, int width, int height, int color) {
        fill(pose, x, y, x + width, y + 1, color);
        fill(pose, x, y + height - 1, x + width, y + height, color);
        fill(pose, x, y + 1, x + 1, y + height - 1, color);
        fill(pose, x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    private void renderStyleGradient(MatrixStack pose) {
        float[] hsv = getActiveHsv();
        int hueColor = hsvToRgb(hsv[0], 1.0F, 1.0F);
        int left = leftPos + STYLE_PICKER_X;
        int top = topPos + STYLE_PICKER_Y;
        for (int dx = 0; dx < STYLE_PICKER_SIZE; dx++) {
            float saturation = dx / (float) (STYLE_PICKER_SIZE - 1);
            fill(pose, left + dx, top, left + dx + 1, top + STYLE_PICKER_SIZE, blendRgb(0xFFFFFF, hueColor, saturation) | 0xFF000000);
        }
        for (int dy = 0; dy < STYLE_PICKER_SIZE; dy++) {
            float darkness = dy / (float) (STYLE_PICKER_SIZE - 1);
            fill(pose, left, top + dy, left + STYLE_PICKER_SIZE, top + dy + 1, Math.round(darkness * 255.0F) << 24);
        }
    }

    private void renderStyleSelection(MatrixStack pose) {
        float[] hsv = getActiveHsv();
        int pickerX = leftPos + STYLE_PICKER_X + Math.round(hsv[1] * (STYLE_PICKER_SIZE - 1));
        int pickerY = topPos + STYLE_PICKER_Y + Math.round((1.0F - hsv[2]) * (STYLE_PICKER_SIZE - 1));
        outline(pose, pickerX - 2, pickerY - 2, 5, 5, 0xFFFFFFFF);
        int hueY = topPos + STYLE_HUE_Y + Math.round((hsv[0] / 360.0F) * (STYLE_HUE_HEIGHT - 1));
        fill(pose, leftPos + STYLE_HUE_X - 1, hueY, leftPos + STYLE_HUE_X + STYLE_HUE_WIDTH + 1, hueY + 2, 0xFFFFFFFF);
    }

    private void renderCustomTooltips(MatrixStack pose, int mouseX, int mouseY) {
        if (activeTab == WorkbenchTab.SYNC) {
            renderItemTooltip(pose, mouseX, mouseY, leftPos + NULL_SLOT_X, topPos + NULL_SLOT_Y, menu.getNullStack());
            renderItemTooltip(pose, mouseX, mouseY, leftPos + SYNC_SLOT_X, topPos + SYNC_SLOT_Y, menu.getSynchronizerStack());
            renderItemTooltip(pose, mouseX, mouseY, leftPos + PREVIEW_LEFT_X, topPos + PREVIEW_LEFT_Y, menu.getSyncNullOutputStack());
            renderItemTooltip(pose, mouseX, mouseY, leftPos + PREVIEW_RIGHT_X, topPos + PREVIEW_RIGHT_Y, menu.getSyncSynchronizerOutputStack());
        } else if (activeTab == WorkbenchTab.STYLE) {
            renderItemTooltip(pose, mouseX, mouseY, leftPos + STYLE_NULL_SLOT_X, topPos + STYLE_NULL_SLOT_Y, menu.getNullStack());
            renderItemTooltip(pose, mouseX, mouseY, leftPos + STYLE_MODIFIER_SLOT_X, topPos + STYLE_MODIFIER_SLOT_Y, menu.getStyleModifierStack());
            renderItemTooltip(pose, mouseX, mouseY, leftPos + STYLE_OUTPUT_PREVIEW_X, topPos + STYLE_OUTPUT_PREVIEW_Y, previewStack());
        }
    }

    private void renderItemTooltip(MatrixStack pose, int mouseX, int mouseY, int x, int y, ItemStack stack) {
        if (!stack.isEmpty() && inventory.getCarried().isEmpty() && insideAbsolute(mouseX, mouseY, x + LARGE_SLOT_HITBOX_X_OFFSET, y, SLOT_SIZE, SLOT_SIZE)) {
            renderTooltip(pose, stack, mouseX, mouseY);
        }
    }

    private boolean clickTab(double mouseX, double mouseY, int index, WorkbenchTab target) {
        if (!insideAbsolute(mouseX, mouseY, tabX(index), tabY(), TAB_WIDTH, TAB_HEIGHT)) return false;
        if (activeTab != target) {
            activeTab = target;
            menu.setActiveTab(target.ordinal());
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, NullWorkbenchMenu.BUTTON_TAB_BASE + target.ordinal());
            refreshStyleFields();
            updateWidgetVisibility();
            updateMachineSlotState();
        }
        return true;
    }

    private boolean clickLargeSlot(double mouseX, double mouseY, int button, int x, int y, int slotIndex) {
        if (!insideAbsolute(mouseX, mouseY, x + LARGE_SLOT_HITBOX_X_OFFSET, y, SLOT_SIZE, SLOT_SIZE)) return false;
        if (slotIndex < 0 || slotIndex >= menu.slots.size()) return false;
        Slot slot = menu.slots.get(slotIndex);
        ClickType type = hasShiftDown() && button == 0 ? ClickType.QUICK_MOVE : ClickType.PICKUP;
        slotClicked(slot, slot.index, button, type);
        if (activeTab == WorkbenchTab.STYLE) refreshStyleFields();
        return true;
    }

    private boolean handleStylePickerClick(double mouseX, double mouseY, int button) {
        if (!hasStyledNull()) return false;
        int localX = (int) mouseX - leftPos;
        int localY = (int) mouseY - topPos;
        if (inside(localX, localY, STYLE_FRAME_BOX_X - STYLE_CLICK_PADDING, STYLE_FRAME_BOX_Y - STYLE_CLICK_PADDING,
                STYLE_BOX_WIDTH + STYLE_CLICK_PADDING * 2, STYLE_BOX_HEIGHT + STYLE_CLICK_PADDING * 2)) {
            selectedStyleTarget = StyleTarget.FRAME;
            glassColorBox.setFocus(false);
            return false;
        }
        if (inside(localX, localY, STYLE_GLASS_BOX_X - STYLE_CLICK_PADDING, STYLE_GLASS_BOX_Y - STYLE_CLICK_PADDING,
                STYLE_BOX_WIDTH + STYLE_CLICK_PADDING * 2, STYLE_BOX_HEIGHT + STYLE_CLICK_PADDING * 2)) {
            selectedStyleTarget = StyleTarget.GLASS;
            frameColorBox.setFocus(false);
            return false;
        }
        if (button != 0) return false;
        if (inside(localX, localY, STYLE_PICKER_X, STYLE_PICKER_Y, STYLE_PICKER_SIZE, STYLE_PICKER_SIZE)) {
            draggingStylePicker = true;
            updateColorFromPicker(localX, localY);
            return true;
        }
        if (inside(localX, localY, STYLE_HUE_X, STYLE_HUE_Y, STYLE_HUE_WIDTH, STYLE_HUE_HEIGHT)) {
            draggingHueStrip = true;
            updateColorFromHue(localY);
            return true;
        }
        return false;
    }

    private void updateWidgetVisibility() {
        boolean sync = activeTab == WorkbenchTab.SYNC;
        boolean style = activeTab == WorkbenchTab.STYLE && hasStyledNull();
        backupButton.visible = sync;
        backupButton.active = sync && menu.canBackup() && !menu.isSyncing();
        restoreButton.visible = sync;
        restoreButton.active = sync && menu.canRestore() && !menu.isSyncing();
        frameColorBox.setVisible(style);
        frameColorBox.setEditable(style);
        glassColorBox.setVisible(style);
        glassColorBox.setEditable(style);
        if (!style) {
            frameColorBox.setFocus(false);
            glassColorBox.setFocus(false);
        }
    }

    private void updateMachineSlotState() {
        menu.setCraftSlotsActive(activeTab == WorkbenchTab.CRAFT);
        menu.setOutputSlotActive(activeTab == WorkbenchTab.CRAFT);
    }

    private void refreshStyleFields() {
        ItemStack stack = menu.getNullStack();
        styleSourceSnapshot = stack.copy();
        if (!DeepNullStyle.isNull(stack)) {
            frameColorBox.setValue("#FFFFFF");
            glassColorBox.setValue("#FFFFFF");
            return;
        }
        frameColorBox.setValue(formatHex(DeepNullStyle.frameColor(stack)));
        glassColorBox.setValue(formatHex(DeepNullStyle.glassColor(stack)));
    }

    private void applyStyle(boolean reset) {
        if (!menu.hasWorkbench()) return;
        DeepNullNetwork.CHANNEL.sendToServer(new NullWorkbenchStylePacket(menu.getBlockPos(),
                parseHex(frameColorBox.getValue(), 0xFFFFFF), parseHex(glassColorBox.getValue(), 0xFFFFFF), reset));
    }

    private ItemStack previewStack() {
        ItemStack stack = menu.getNullStack();
        if (!DeepNullStyle.isNull(stack)) return stack;
        ItemStack preview = stack.copy();
        ItemStack modifier = menu.getStyleModifierStack();
        StyleGlassVariant variant = modifier.isEmpty() ? DeepNullStyle.variant(preview) : StyleGlassVariant.fromModifier(preview, modifier);
        DeepNullStyle.setStyle(preview,
                parseHex(frameColorBox.getValue(), DeepNullStyle.frameColor(stack)),
                parseHex(glassColorBox.getValue(), DeepNullStyle.glassColor(stack)),
                variant);
        return preview;
    }

    private float[] getActiveHsv() {
        int color = selectedStyleTarget == StyleTarget.FRAME
                ? parseHex(frameColorBox.getValue(), 0xFFFFFF)
                : parseHex(glassColorBox.getValue(), 0xFFFFFF);
        return rgbToHsv(color);
    }

    private void updateColorFromPicker(int localX, int localY) {
        float[] hsv = getActiveHsv();
        hsv[1] = clamp01((localX - STYLE_PICKER_X) / (float) (STYLE_PICKER_SIZE - 1));
        hsv[2] = clamp01(1.0F - ((localY - STYLE_PICKER_Y) / (float) (STYLE_PICKER_SIZE - 1)));
        setActiveHexValue(formatHex(hsvToRgb(hsv[0], hsv[1], hsv[2])));
    }

    private void updateColorFromHue(int localY) {
        float[] hsv = getActiveHsv();
        hsv[0] = clamp01((localY - STYLE_HUE_Y) / (float) (STYLE_HUE_HEIGHT - 1)) * 360.0F;
        setActiveHexValue(formatHex(hsvToRgb(hsv[0], hsv[1], hsv[2])));
    }

    private void setActiveHexValue(String value) {
        (selectedStyleTarget == StyleTarget.FRAME ? frameColorBox : glassColorBox).setValue(value);
    }

    private int tabX(int index) {
        return leftPos + TAB_START_X + index * (TAB_WIDTH + TAB_GAP);
    }

    private int tabY() {
        return topPos - TAB_Y_OFFSET;
    }

    private boolean hasStyledNull() {
        return !menu.getNullStack().isEmpty();
    }

    private static int parseHex(String value, int fallback) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.startsWith("#")) normalized = normalized.substring(1);
        if (normalized.length() != 6) return fallback;
        try {
            return Integer.parseInt(normalized, 16) & 0xFFFFFF;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static String formatHex(int color) {
        return String.format("#%06X", color & 0xFFFFFF);
    }

    private static int blendRgb(int from, int to, float t) {
        t = clamp01(t);
        int r = Math.round(((from >> 16) & 0xFF) + ((((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * t));
        int g = Math.round(((from >> 8) & 0xFF) + ((((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * t));
        int b = Math.round((from & 0xFF) + (((to & 0xFF) - (from & 0xFF)) * t));
        return (r << 16) | (g << 8) | b;
    }

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    static float[] rgbToHsv(int color) {
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        float hue;
        if (delta == 0.0F) {
            hue = 0.0F;
        } else if (max == r) {
            hue = 60.0F * (((g - b) / delta) % 6.0F);
        } else if (max == g) {
            hue = 60.0F * (((b - r) / delta) + 2.0F);
        } else {
            hue = 60.0F * (((r - g) / delta) + 4.0F);
        }
        if (hue < 0.0F) hue += 360.0F;
        return new float[]{hue, max == 0.0F ? 0.0F : delta / max, max};
    }

    static int hsvToRgb(float hue, float saturation, float value) {
        float c = value * saturation;
        float x = c * (1.0F - Math.abs(((hue / 60.0F) % 2.0F) - 1.0F));
        float m = value - c;
        float r;
        float g;
        float b;
        if (hue < 60.0F) { r = c; g = x; b = 0.0F; }
        else if (hue < 120.0F) { r = x; g = c; b = 0.0F; }
        else if (hue < 180.0F) { r = 0.0F; g = c; b = x; }
        else if (hue < 240.0F) { r = 0.0F; g = x; b = c; }
        else if (hue < 300.0F) { r = x; g = 0.0F; b = c; }
        else { r = c; g = 0.0F; b = x; }
        return ((Math.round((r + m) * 255.0F) & 0xFF) << 16) | ((Math.round((g + m) * 255.0F) & 0xFF) << 8) | (Math.round((b + m) * 255.0F) & 0xFF);
    }

    private static boolean inside(int x, int y, int areaX, int areaY, int areaWidth, int areaHeight) {
        return x >= areaX && x < areaX + areaWidth && y >= areaY && y < areaY + areaHeight;
    }

    private static boolean insideAbsolute(double mouseX, double mouseY, int areaX, int areaY, int areaWidth, int areaHeight) {
        return mouseX >= areaX && mouseX < areaX + areaWidth && mouseY >= areaY && mouseY < areaY + areaHeight;
    }

    private enum WorkbenchTab {
        CRAFT,
        SYNC,
        STYLE
    }

    private enum StyleTarget {
        FRAME,
        GLASS
    }
}
