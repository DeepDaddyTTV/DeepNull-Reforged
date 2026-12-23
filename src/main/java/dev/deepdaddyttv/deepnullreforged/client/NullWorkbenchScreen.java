package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.api.StyleableNull;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.NullTrimPattern;
import dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.network.NullWorkbenchPayloads;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import dev.deepdaddyttv.deepnullreforged.compat.network.PacketDistributor;

import dev.deepdaddyttv.deepnullreforged.client.theme.NullTheme;
import dev.deepdaddyttv.deepnullreforged.client.theme.ThemedParts;
import net.minecraft.world.inventory.Slot;

import java.util.Optional;

public class NullWorkbenchScreen extends AbstractContainerScreen<NullWorkbenchMenu> {
    private static final Identifier CRAFT_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_gui.png");
    private static final Identifier SYNC_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_sync_gui.png");
    private static final Identifier STYLE_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_style_gui.png");
    private static final Identifier CRAFT_TAB_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_tab.png");
    private static final Identifier CRAFT_TAB_ACTIVE_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_tab_active.png");
    private static final Identifier SYNC_TAB_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_sync_tab.png");
    private static final Identifier SYNC_TAB_ACTIVE_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_sync_tab_active.png");
    private static final Identifier STYLE_TAB_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_style_tab.png");
    private static final Identifier STYLE_TAB_ACTIVE_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_style_tab_active.png");
    private static final Identifier CRAFT_PROGRESS_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_crafting_gui_bar_progress.png");
    private static final Identifier SYNC_PROGRESS_TEXTURE = DeepNullReforged.id("textures/gui/null_workbench_sync_gui_progress.png");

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
    private static final int LARGE_SLOT_HITBOX_Y_OFFSET = 0;
    private static final int NULL_SLOT_X = 16;
    private static final int NULL_SLOT_Y = 56;
    private static final int SYNC_SLOT_X = 56;
    private static final int SYNC_SLOT_Y = 56;
    private static final int PREVIEW_LEFT_X = 159;
    private static final int PREVIEW_LEFT_Y = 56;
    private static final int PREVIEW_RIGHT_X = 199;
    private static final int PREVIEW_RIGHT_Y = 56;
    private static final int STYLE_NULL_SLOT_X = 31;
    private static final int STYLE_NULL_SLOT_Y = 25;
    private static final int STYLE_MODIFIER_SLOT_X = 67;
    private static final int STYLE_MODIFIER_SLOT_Y = 25;
    private static final int STYLE_TEMPLATE_SLOT_X = 103;
    private static final int STYLE_TEMPLATE_SLOT_Y = 25;
    private static final int STYLE_OUTPUT_PREVIEW_X = 185;
    private static final int STYLE_OUTPUT_PREVIEW_Y = 25;
    private static final int CRAFT_PROGRESS_X = 61;
    private static final int CRAFT_PROGRESS_Y = 93;
    private static final int CRAFT_PROGRESS_WIDTH = 133;
    private static final int CRAFT_PROGRESS_HEIGHT = 26;
    private static final int SYNC_PROGRESS_X = 103;
    private static final int SYNC_PROGRESS_Y = 60;
    private static final int SYNC_PROGRESS_WIDTH = 46;
    private static final int SYNC_PROGRESS_HEIGHT = 23;
    private static final int STYLE_PICKER_X = 34;
    private static final int STYLE_PICKER_Y = 73;
    private static final int STYLE_PICKER_SIZE = 68;
    private static final int STYLE_HUE_X = 107;
    private static final int STYLE_HUE_Y = 73;
    private static final int STYLE_HUE_WIDTH = 10;
    private static final int STYLE_HUE_HEIGHT = 68;
    private static final int STYLE_FRAME_BOX_X = 129;
    private static final int STYLE_FRAME_BOX_Y = 75;
    private static final int STYLE_GLASS_BOX_X = 129;
    private static final int STYLE_GLASS_BOX_Y = 104;
    private static final int STYLE_TRIM_BOX_X = 183;
    private static final int STYLE_TRIM_BOX_Y = 75;
    private static final int STYLE_PRESET_X = 183;
    private static final int STYLE_PRESET_Y = 102;
    private static final int STYLE_PRESET_PITCH = 9;
    private static final int STYLE_PRESET_SIZE = 8;
    /** Trim colour presets, after the vanilla trim materials. */
    private static final int[] TRIM_PRESETS = {
            0xE3BC3F, 0xD0D3D6, 0xBD7559, 0xCB2B18, 0x3C68C7,
            0x2BCC5B, 0x7DEFD8, 0xA66DCE, 0xE7DACC, 0x534B4D};
    private static final String[] TRIM_PRESET_KEYS = {
            "gold", "iron", "copper", "redstone", "lapis", "emerald", "diamond", "amethyst", "quartz", "netherite"};
    /** The Legacy labels' pixel font, for drawing the selected colour's label over the baked one. */
    private static final java.util.Map<Character, String[]> LEGACY_GLYPHS = java.util.Map.ofEntries(
            java.util.Map.entry('F', new String[]{"#####", "#    ", "###  ", "#    ", "#    "}),
            java.util.Map.entry('R', new String[]{"#### ", "#   #", "#   #", "#### ", "#   #"}),
            java.util.Map.entry('A', new String[]{" ### ", "#   #", "#   #", "#####", "#   #"}),
            java.util.Map.entry('M', new String[]{"#   #", "## ##", "# # #", "#   #", "#   #"}),
            java.util.Map.entry('E', new String[]{"#####", "#    ", "###  ", "#    ", "#####"}),
            java.util.Map.entry('G', new String[]{"#####", "#    ", "# ###", "#   #", "#####"}),
            java.util.Map.entry('L', new String[]{"#    ", "#    ", "#    ", "#    ", "#####"}),
            java.util.Map.entry('S', new String[]{"#####", "#    ", "#####", "    #", "#####"}),
            java.util.Map.entry('T', new String[]{"#####", "  #  ", "  #  ", "  #  ", "  #  "}),
            java.util.Map.entry('I', new String[]{"###", " # ", " # ", " # ", "###"}));
    private static final int LEGACY_LABEL_COLOR = 0xFFFFFFFF;
    private static final int STYLE_BOX_WIDTH = 42;
    private static final int STYLE_BOX_HEIGHT = 12;
    private static final int STYLE_APPLY_BUTTON_X = 130;
    private static final int STYLE_APPLY_BUTTON_Y = 128;
    private static final int STYLE_APPLY_BUTTON_WIDTH = 26;
    private static final int STYLE_APPLY_BUTTON_HEIGHT = 15;
    private static final int STYLE_RESET_BUTTON_X = 165;
    private static final int STYLE_RESET_BUTTON_Y = 128;
    private static final int STYLE_RESET_BUTTON_WIDTH = 35;
    private static final int STYLE_RESET_BUTTON_HEIGHT = 15;
    private static final int STYLE_CLICK_PADDING = 2;
    private static final int STYLE_THEMED_BUTTON_WIDTH = 40;
    private static final int STYLE_THEMED_BUTTON_HEIGHT = 18;
    private static final int SYNC_BACKUP_BUTTON_X = 34;
    private static final int SYNC_BACKUP_BUTTON_Y = 105;
    private static final int SYNC_BACKUP_BUTTON_WIDTH = 64;
    private static final int SYNC_BACKUP_BUTTON_HEIGHT = 20;
    private static final int SYNC_RESTORE_BUTTON_X = 108;
    private static final int SYNC_RESTORE_BUTTON_Y = 105;
    private static final int SYNC_RESTORE_BUTTON_WIDTH = 64;
    private static final int SYNC_RESTORE_BUTTON_HEIGHT = 20;

    /** The craft tab's branch lines, as {x, y, width, height} in screen space, matching the legacy art. */
    private static final int[][] CRAFT_LINES = {
            {61, 94, 4, 21}, {82, 94, 4, 21}, {103, 94, 4, 21}, {124, 94, 4, 21},
            {61, 115, 130, 4}, {187, 100, 4, 15}, {185, 96, 8, 4}, {187, 93, 4, 3}};
    private static final int SYNC_ARROW_X = 103;
    private static final int SYNC_ARROW_Y = 60;
    private static final int STYLE_ARROW_X = 139;
    private static final int STYLE_ARROW_Y = 29;
    private static final int ARROW_BOX_WIDTH = 46;
    private static final int ARROW_BOX_HEIGHT = 23;

    private final NullTheme baseTheme = NullTheme.current().forTier(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.CREATIVE);
    /** {@link #baseTheme}, with Modern and Legacy Reimagined accents in the glass colour of the Null in the Null slot. */
    private NullTheme theme = baseTheme;
    private int themeGlass = -1;
    private WorkbenchTab activeTab = WorkbenchTab.CRAFT;
    private StyleTarget selectedStyleTarget = StyleTarget.FRAME;
    private Button backupButton;
    private Button restoreButton;
    private EditBox frameColorBox;
    private EditBox glassColorBox;
    private EditBox trimColorBox;
    private boolean draggingStylePicker;
    private boolean draggingHueStrip;
    private ItemStack styleSourceSnapshot = ItemStack.EMPTY;

    public NullWorkbenchScreen(NullWorkbenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GUI_WIDTH, GUI_HEIGHT);
        this.inventoryLabelX = 32;
        this.inventoryLabelY = 140;
        this.titleLabelX = 16;
        this.titleLabelY = 6;
    }

    @Override
    protected void init() {
        super.init();
        // The tabs sit above the panel. On short windows (GUI scale 3) the centred panel leaves no room for them,
        // so move it down as far as the window allows.
        topPos = Math.max(topPos, Math.min(TAB_Y_OFFSET, height - imageHeight));
        updateSlotWidgets(); // slot widgets were placed at the centred position

        frameColorBox = addRenderableWidget(new EditBox(font, leftPos + STYLE_FRAME_BOX_X + 1, topPos + STYLE_FRAME_BOX_Y + 1, STYLE_BOX_WIDTH, STYLE_BOX_HEIGHT, Component.translatable("container.deepnullreforged.null_workbench.frame_color")));
        frameColorBox.setMaxLength(7);
        frameColorBox.setResponder(value -> sanitizeHexBox(frameColorBox, value));
        frameColorBox.setBordered(false);
        frameColorBox.setTextColor(theme.textColor());
        frameColorBox.setTextColorUneditable(theme.textColor());
        frameColorBox.setTextShadow(theme.isDark());

        glassColorBox = addRenderableWidget(new EditBox(font, leftPos + STYLE_GLASS_BOX_X + 1, topPos + STYLE_GLASS_BOX_Y + 1, STYLE_BOX_WIDTH, STYLE_BOX_HEIGHT, Component.translatable("container.deepnullreforged.null_workbench.glass_color")));
        glassColorBox.setMaxLength(7);
        glassColorBox.setResponder(value -> sanitizeHexBox(glassColorBox, value));
        glassColorBox.setBordered(false);
        glassColorBox.setTextColor(theme.textColor());
        glassColorBox.setTextColorUneditable(theme.textColor());
        glassColorBox.setTextShadow(theme.isDark());

        trimColorBox = addRenderableWidget(new EditBox(font, leftPos + STYLE_TRIM_BOX_X + 1, topPos + STYLE_TRIM_BOX_Y + 1, STYLE_BOX_WIDTH, STYLE_BOX_HEIGHT, Component.translatable("container.deepnullreforged.null_workbench.trim_color")));
        trimColorBox.setMaxLength(7);
        trimColorBox.setResponder(value -> sanitizeHexBox(trimColorBox, value));
        trimColorBox.setBordered(false);
        trimColorBox.setTextColor(theme.textColor());
        trimColorBox.setTextColorUneditable(theme.textColor());
        trimColorBox.setTextShadow(theme.isDark());

        backupButton = addRenderableWidget(new ThemedButton(leftPos + SYNC_BACKUP_BUTTON_X, topPos + SYNC_BACKUP_BUTTON_Y, SYNC_BACKUP_BUTTON_WIDTH, SYNC_BACKUP_BUTTON_HEIGHT, Component.translatable("container.deepnullreforged.null_workbench.backup"), button -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                        menu.holdsCardToCopy() ? NullWorkbenchMenu.BUTTON_COPY_CARD : NullWorkbenchMenu.BUTTON_BACKUP);
            }
        }, () -> theme));

        restoreButton = addRenderableWidget(new ThemedButton(leftPos + SYNC_RESTORE_BUTTON_X, topPos + SYNC_RESTORE_BUTTON_Y, SYNC_RESTORE_BUTTON_WIDTH, SYNC_RESTORE_BUTTON_HEIGHT, Component.translatable("container.deepnullreforged.null_workbench.restore"), button -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, NullWorkbenchMenu.BUTTON_RESTORE);
            }
        }, () -> theme));

        refreshStyleFields();
        updateStyleControlPositions();
        updateWidgetVisibility();
        updateMachineSlotState();
    }

    @Override
    public void containerTick() {
        super.containerTick();
        updateStyleControlPositions();
        updateWidgetVisibility();
        updateMachineSlotState();
        if (activeTab == WorkbenchTab.STYLE) {
            ItemStack current = menu.getNullStack();
            if (!ItemStack.isSameItemSameComponents(current, styleSourceSnapshot) || current.getCount() != styleSourceSnapshot.getCount()) {
                refreshStyleFields();
            }
        }
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        if (theme.isLegacy()) {
            renderTabs(graphics);
            Identifier background = switch (activeTab) {
                case CRAFT -> CRAFT_TEXTURE;
                case SYNC -> SYNC_TEXTURE;
                case STYLE -> STYLE_TEXTURE;
            };
            graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, background, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
            if (activeTab == WorkbenchTab.STYLE) {
                renderLegacySelectedLabel(graphics);
            }
        } else {
            renderThemedBackground(graphics);
        }

        if (activeTab == WorkbenchTab.CRAFT) {
            if (theme.isLegacy()) {
                renderCraftProgress(graphics);
            } else {
                renderThemedCraftLines(graphics);
            }
        } else if (activeTab == WorkbenchTab.SYNC) {
            if (theme.isLegacy()) {
                renderSyncProgress(graphics);
            } else {
                renderThemedArrow(graphics, SYNC_ARROW_X, SYNC_ARROW_Y, menu.getSyncProgress() / (float) Math.max(1, menu.getSyncDuration()));
            }
            renderLargeSlotItem(graphics, menu.getNullStack(), leftPos + NULL_SLOT_X, topPos + NULL_SLOT_Y);
            renderLargeSlotItem(graphics, menu.getSynchronizerStack(), leftPos + SYNC_SLOT_X, topPos + SYNC_SLOT_Y);
            renderLargeSlotFrame(graphics, leftPos + PREVIEW_LEFT_X, topPos + PREVIEW_LEFT_Y);
            renderLargeSlotFrame(graphics, leftPos + PREVIEW_RIGHT_X, topPos + PREVIEW_RIGHT_Y);
            renderLargeSlotItem(graphics, menu.getSyncNullOutputStack(), leftPos + PREVIEW_LEFT_X, topPos + PREVIEW_LEFT_Y);
            renderLargeSlotItem(graphics, menu.getSyncSynchronizerOutputStack(), leftPos + PREVIEW_RIGHT_X, topPos + PREVIEW_RIGHT_Y);
            renderLargeSlotHover(graphics, mouseX, mouseY, leftPos + NULL_SLOT_X, topPos + NULL_SLOT_Y);
            renderLargeSlotHover(graphics, mouseX, mouseY, leftPos + SYNC_SLOT_X, topPos + SYNC_SLOT_Y);
            renderLargeSlotHover(graphics, mouseX, mouseY, leftPos + PREVIEW_LEFT_X, topPos + PREVIEW_LEFT_Y);
            renderLargeSlotHover(graphics, mouseX, mouseY, leftPos + PREVIEW_RIGHT_X, topPos + PREVIEW_RIGHT_Y);
        } else {
            renderLargeSlotItem(graphics, menu.getNullStack(), leftPos + STYLE_NULL_SLOT_X, topPos + STYLE_NULL_SLOT_Y);
            renderLargeSlotItem(graphics, menu.getStyleModifierStack(), leftPos + STYLE_MODIFIER_SLOT_X, topPos + STYLE_MODIFIER_SLOT_Y);
            renderLargeSlotItem(graphics, menu.getStyleTemplateStack(), leftPos + STYLE_TEMPLATE_SLOT_X, topPos + STYLE_TEMPLATE_SLOT_Y);
            if (!theme.isLegacy()) {
                // The square and the hue strip sit in the same frame as the slots.
                int px = leftPos + STYLE_PICKER_X;
                int py = topPos + STYLE_PICKER_Y;
                theme.blit(graphics, "slot_large", px - 1, py - 1, STYLE_PICKER_SIZE + 2, STYLE_PICKER_SIZE + 2);
                graphics.fill(px, py, px + STYLE_PICKER_SIZE, py + STYLE_PICKER_SIZE, 0xFF000000);
                theme.blit(graphics, "slot_large", leftPos + STYLE_HUE_X - 1, topPos + STYLE_HUE_Y - 1, STYLE_HUE_WIDTH + 2, STYLE_HUE_HEIGHT + 2);
            }
            renderHueStrip(graphics);
            if (hasStyledNull()) {
                renderStyleGradient(graphics);
                renderStyleSelection(graphics);
                renderTrimPresets(graphics);
            }
            if (hasStyledNull()) {
                renderLargeSlotItem(graphics, previewStack(), leftPos + STYLE_OUTPUT_PREVIEW_X, topPos + STYLE_OUTPUT_PREVIEW_Y);
            }
            renderLargeSlotHover(graphics, mouseX, mouseY, leftPos + STYLE_NULL_SLOT_X, topPos + STYLE_NULL_SLOT_Y);
            renderLargeSlotHover(graphics, mouseX, mouseY, leftPos + STYLE_MODIFIER_SLOT_X, topPos + STYLE_MODIFIER_SLOT_Y);
            renderLargeSlotHover(graphics, mouseX, mouseY, leftPos + STYLE_TEMPLATE_SLOT_X, topPos + STYLE_TEMPLATE_SLOT_Y);
            renderLargeSlotHover(graphics, mouseX, mouseY, leftPos + STYLE_OUTPUT_PREVIEW_X, topPos + STYLE_OUTPUT_PREVIEW_Y);
        }

        super.extractContents(graphics);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        graphics.text(font, title, titleLabelX, titleLabelY, theme.titleColor(), false);
        if (activeTab != WorkbenchTab.STYLE) {
            graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, theme.titleColor(), false);
        }
        if (!theme.isLegacy()) {
            renderThemedTabLabels(graphics);
            if (activeTab == WorkbenchTab.STYLE) {
                graphics.text(font, "Style", STYLE_PICKER_X, STYLE_PICKER_Y - 10, theme.mutedColor(), false);
                graphics.text(font, "S/V", STYLE_HUE_X + STYLE_HUE_WIDTH - font.width("S/V"), STYLE_PICKER_Y - 10, theme.mutedColor(), false);
                targetLabel(graphics, "Frame", STYLE_FRAME_BOX_X - 1, STYLE_FRAME_BOX_Y - 12, StyleTarget.FRAME);
                targetLabel(graphics, "Glass", STYLE_GLASS_BOX_X - 1, STYLE_GLASS_BOX_Y - 12, StyleTarget.GLASS);
                targetLabel(graphics, "Trim", STYLE_TRIM_BOX_X - 1, STYLE_TRIM_BOX_Y - 12, StyleTarget.TRIM);
                graphics.text(font, "Presets", STYLE_PRESET_X - 1, STYLE_GLASS_BOX_Y - 12, theme.mutedColor(), false);
                drawCentered(graphics, "Apply", styleButtonBounds(true));
                drawCentered(graphics, "Reset", styleButtonBounds(false));
            }
        }
    }

    /** A colour label in the theme's text colour; the colour being edited is underlined. */
    private void targetLabel(GuiGraphicsExtractor graphics, String label, int x, int y, StyleTarget target) {
        graphics.text(font, label, x, y, theme.textColor(), false);
        if (hasStyledNull() && selectedStyleTarget == target) {
            graphics.fill(x, y + 9, x + font.width(label) - 1, y + 10, theme.textColor());
        }
    }

    /** Legacy bakes its labels into the texture, so the selected one is drawn over and underlined. */
    private void renderLegacySelectedLabel(GuiGraphicsExtractor graphics) {
        if (!hasStyledNull()) {
            return;
        }
        String text;
        int x;
        int y;
        switch (selectedStyleTarget) {
            case FRAME -> { text = "FRAME"; x = STYLE_FRAME_BOX_X - 1; y = STYLE_FRAME_BOX_Y - 11; }
            case GLASS -> { text = "GLASS"; x = STYLE_GLASS_BOX_X - 1; y = STYLE_GLASS_BOX_Y - 12; }
            default -> { text = "TRIM"; x = STYLE_TRIM_BOX_X - 1; y = STYLE_TRIM_BOX_Y - 11; }
        }
        x += leftPos;
        y += topPos;
        int startX = x;
        for (char ch : text.toCharArray()) {
            String[] rows = LEGACY_GLYPHS.get(ch);
            for (int row = 0; row < rows.length; row++) {
                for (int column = 0; column < rows[row].length(); column++) {
                    if (rows[row].charAt(column) == '#') {
                        graphics.fill(x + column, y + row, x + column + 1, y + row + 1, LEGACY_LABEL_COLOR);
                    }
                }
            }
            x += rows[0].length() + 1;
        }
        // Underline the selected label; the text stays white like the others.
        graphics.fill(startX, y + 6, x - 1, y + 7, LEGACY_LABEL_COLOR);
    }

    private void renderTrimPresets(GuiGraphicsExtractor graphics) {
        for (int index = 0; index < TRIM_PRESETS.length; index++) {
            int x = leftPos + STYLE_PRESET_X + (index % 5) * STYLE_PRESET_PITCH;
            int y = topPos + STYLE_PRESET_Y + (index / 5) * STYLE_PRESET_PITCH;
            graphics.fill(x, y, x + STYLE_PRESET_SIZE, y + STYLE_PRESET_SIZE, 0xFF0A0A0C);
            graphics.fill(x + 1, y + 1, x + STYLE_PRESET_SIZE - 1, y + STYLE_PRESET_SIZE - 1, 0xFF000000 | TRIM_PRESETS[index]);
        }
    }

    private int hoveredPreset(double mouseX, double mouseY) {
        for (int index = 0; index < TRIM_PRESETS.length; index++) {
            int x = leftPos + STYLE_PRESET_X + (index % 5) * STYLE_PRESET_PITCH;
            int y = topPos + STYLE_PRESET_Y + (index / 5) * STYLE_PRESET_PITCH;
            if (insideAbsolute(mouseX, mouseY, x, y, STYLE_PRESET_SIZE, STYLE_PRESET_SIZE)) {
                return index;
            }
        }
        return -1;
    }

    private void refreshTheme() {
        ItemStack nullStack = menu.getNullStack();
        int glass = DeepNullInventory.styleTier(nullStack) != null
                ? DeepNullInventory.getGlassOverride(nullStack) : -1;
        if (glass != themeGlass) {
            themeGlass = glass;
            theme = baseTheme.withAccent(glass);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        refreshTheme();
        super.extractRenderState(graphics);
        renderCustomTooltips(graphics, mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        // While a colour box has focus, keys type into it: "e" no longer closes the screen, digits no longer
        // swap the hovered slot with the hotbar, and Q no longer drops it. Escape still closes.
        EditBox focused = focusedColorBox();
        if (focused != null && !event.isEscape()) {
            focused.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }

    private EditBox focusedColorBox() {
        for (EditBox box : new EditBox[]{frameColorBox, glassColorBox, trimColorBox}) {
            if (box != null && box.isVisible() && box.isFocused()) {
                return box;
            }
        }
        return null;
    }

    /** The Craft tab's progress bar, relative to the screen's corner; JEI shows recipes when it is clicked. */
    public static Rect2i craftProgressArea() {
        return new Rect2i(CRAFT_PROGRESS_X, CRAFT_PROGRESS_Y, CRAFT_PROGRESS_WIDTH, CRAFT_PROGRESS_HEIGHT);
    }

    public boolean isCraftTabOpen() {
        return activeTab == WorkbenchTab.CRAFT;
    }

    /** The colour boxes come before the slots: a slot group takes clicks anywhere in the rectangle around all its slots. */
    @Override
    public Optional<GuiEventListener> getChildAt(double x, double y) {
        for (EditBox box : new EditBox[]{frameColorBox, glassColorBox, trimColorBox}) {
            if (box != null && box.isMouseOver(x, y)) {
                return Optional.of(box);
            }
        }
        return super.getChildAt(x, y);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (ClientModEvents.isPrimaryGuiButton(event.button()) && (clickTab(event.x(), event.y(), tabX(0), tabY(), WorkbenchTab.CRAFT)
                || clickTab(event.x(), event.y(), tabX(1), tabY(), WorkbenchTab.SYNC)
                || clickTab(event.x(), event.y(), tabX(2), tabY(), WorkbenchTab.STYLE))) {
            return true;
        }

        if (activeTab != WorkbenchTab.CRAFT) {
            int nullSlotX = activeTab == WorkbenchTab.STYLE ? STYLE_NULL_SLOT_X : NULL_SLOT_X;
            int nullSlotY = activeTab == WorkbenchTab.STYLE ? STYLE_NULL_SLOT_Y : NULL_SLOT_Y;
            if (clickLargeSlot(event, leftPos + nullSlotX, topPos + nullSlotY, NullWorkbenchBlockEntity.NULL_SLOT)) {
                return true;
            }
            if (activeTab == WorkbenchTab.SYNC && clickLargeSlot(event, leftPos + SYNC_SLOT_X, topPos + SYNC_SLOT_Y, NullWorkbenchBlockEntity.SYNCHRONIZER_SLOT)) {
                return true;
            }
            if (activeTab == WorkbenchTab.SYNC && clickLargeSlot(event, leftPos + PREVIEW_LEFT_X, topPos + PREVIEW_LEFT_Y, NullWorkbenchBlockEntity.SYNC_NULL_OUTPUT_SLOT)) {
                return true;
            }
            if (activeTab == WorkbenchTab.SYNC && clickLargeSlot(event, leftPos + PREVIEW_RIGHT_X, topPos + PREVIEW_RIGHT_Y, NullWorkbenchBlockEntity.SYNC_SYNCHRONIZER_OUTPUT_SLOT)) {
                return true;
            }
            // Taking the Null from the output preview applies the chosen style first, the same as pressing Apply.
            // Taking it from the input slot returns it as it is.
            if (activeTab == WorkbenchTab.STYLE && hasStyledNull() && menu.getCarried().isEmpty()
                    && insideAbsolute(event.x(), event.y(), leftPos + STYLE_OUTPUT_PREVIEW_X + LARGE_SLOT_HITBOX_X_OFFSET,
                    topPos + STYLE_OUTPUT_PREVIEW_Y + LARGE_SLOT_HITBOX_Y_OFFSET, SLOT_SIZE, SLOT_SIZE)) {
                if (!ItemStack.isSameItemSameComponents(previewStack(), menu.getNullStack())) {
                    applyStyle(false);
                }
                clickLargeSlot(event, leftPos + STYLE_OUTPUT_PREVIEW_X, topPos + STYLE_OUTPUT_PREVIEW_Y, NullWorkbenchBlockEntity.NULL_SLOT);
                return true;
            }
            if (activeTab == WorkbenchTab.STYLE && clickLargeSlot(event, leftPos + STYLE_MODIFIER_SLOT_X, topPos + STYLE_MODIFIER_SLOT_Y, NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT)) {
                return true;
            }
            if (activeTab == WorkbenchTab.STYLE && clickLargeSlot(event, leftPos + STYLE_TEMPLATE_SLOT_X, topPos + STYLE_TEMPLATE_SLOT_Y, NullWorkbenchBlockEntity.STYLE_TEMPLATE_SLOT)) {
                return true;
            }
            if (activeTab == WorkbenchTab.STYLE && hasStyledNull() && ClientModEvents.isPrimaryGuiButton(event.button())) {
                int preset = hoveredPreset(event.x(), event.y());
                if (preset >= 0) {
                    // A preset always sets the trim colour, whichever box was being edited.
                    selectTarget(StyleTarget.TRIM);
                    trimColorBox.setValue(formatHex(TRIM_PRESETS[preset]));
                    return true;
                }
            }
            if (activeTab == WorkbenchTab.STYLE && handleStylePickerClick(event)) {
                return true;
            }
            if (activeTab == WorkbenchTab.STYLE && hasStyledNull() && ClientModEvents.isPrimaryGuiButton(event.button())) {
                int[] applyBounds = styleButtonBounds(true);
                int[] resetBounds = styleButtonBounds(false);
                if (insideAbsolute(event.x(), event.y(), leftPos + applyBounds[0], topPos + applyBounds[1], applyBounds[2], applyBounds[3])) {
                    applyStyle(false);
                    return true;
                }
                if (insideAbsolute(event.x(), event.y(), leftPos + resetBounds[0], topPos + resetBounds[1], resetBounds[2], resetBounds[3])) {
                    applyStyle(true);
                    return true;
                }
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (activeTab == WorkbenchTab.STYLE && hasStyledNull() && event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
            int localX = (int) event.x() - leftPos;
            int localY = (int) event.y() - topPos;
            if (draggingStylePicker) {
                updateColorFromPicker(localX, localY);
                return true;
            }
            if (draggingHueStrip) {
                updateColorFromHue(localY);
                return true;
            }
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        draggingStylePicker = false;
        draggingHueStrip = false;
        return super.mouseReleased(event);
    }

    // ---- vanilla themes: the same layout drawn from theme sprites ----

    private void renderThemedBackground(GuiGraphicsExtractor graphics) {
        for (int index = 0; index < 3; index++) {
            if (index != activeTab.ordinal()) {
                theme.blit(graphics, "panel", tabX(index), tabY(), TAB_WIDTH, TAB_HEIGHT + 4, 0xFFB8B8B8);
            }
        }
        theme.panel(graphics, leftPos, topPos, imageWidth, imageHeight);
        // The active tab is drawn over the panel's top edge so the two read as one piece.
        // Drawn taller and cut off inside the panel, so the tab has no bottom edge or shadow of its own.
        graphics.enableScissor(tabX(activeTab.ordinal()), tabY(), tabX(activeTab.ordinal()) + TAB_WIDTH, topPos + 4);
        theme.panel(graphics, tabX(activeTab.ordinal()), tabY(), TAB_WIDTH, TAB_HEIGHT + 24);
        graphics.disableScissor();
        graphics.fill(tabX(activeTab.ordinal()) + 3, topPos, tabX(activeTab.ordinal()) + TAB_WIDTH - 3, topPos + 4, panelFillColor());
        ThemedParts.circuitHeader(graphics, theme, leftPos, topPos, imageWidth, leftPos + titleLabelX + font.width(title));
        for (Slot slot : menu.slots) {
            if (slot.isActive() && slot.x > -100) {
                theme.slot(graphics, leftPos + slot.x, topPos + slot.y);
            }
        }
        switch (activeTab) {
            case CRAFT -> {
            }
            case SYNC -> {
                largeSlotWell(graphics, NULL_SLOT_X, NULL_SLOT_Y);
                largeSlotWell(graphics, SYNC_SLOT_X, SYNC_SLOT_Y);
                largeSlotWell(graphics, PREVIEW_LEFT_X, PREVIEW_LEFT_Y);
                largeSlotWell(graphics, PREVIEW_RIGHT_X, PREVIEW_RIGHT_Y);
            }
            case STYLE -> {
                largeSlotWell(graphics, STYLE_NULL_SLOT_X, STYLE_NULL_SLOT_Y);
                largeSlotWell(graphics, STYLE_MODIFIER_SLOT_X, STYLE_MODIFIER_SLOT_Y);
                largeSlotWell(graphics, STYLE_OUTPUT_PREVIEW_X, STYLE_OUTPUT_PREVIEW_Y);
                largeSlotWell(graphics, STYLE_TEMPLATE_SLOT_X, STYLE_TEMPLATE_SLOT_Y);
                renderThemedArrow(graphics, STYLE_ARROW_X, STYLE_ARROW_Y, 0.0F);
                theme.well(graphics, leftPos + STYLE_FRAME_BOX_X - 2, topPos + STYLE_FRAME_BOX_Y - 2, STYLE_BOX_WIDTH + 4, STYLE_BOX_HEIGHT + 3);
                theme.well(graphics, leftPos + STYLE_TRIM_BOX_X - 2, topPos + STYLE_TRIM_BOX_Y - 2, STYLE_BOX_WIDTH + 4, STYLE_BOX_HEIGHT + 3);
                theme.well(graphics, leftPos + STYLE_GLASS_BOX_X - 2, topPos + STYLE_GLASS_BOX_Y - 2, STYLE_BOX_WIDTH + 4, STYLE_BOX_HEIGHT + 3);
                boolean enabled = hasStyledNull();
                for (boolean apply : new boolean[]{true, false}) {
                    int[] b = styleButtonBounds(apply);
                    theme.button(graphics, leftPos + b[0], topPos + b[1], b[2], b[3], false, enabled);
                }
            }
        }
    }

    private int panelFillColor() {
        return theme.panelFillColor();
    }

    /** Apply / Reset as {x, y, width, height} relative to the panel, the same area that takes the click. */
    private int[] styleButtonBounds(boolean apply) {
        if (!theme.isLegacy()) {
            // Two equal buttons, the left one under the Frame and Glass boxes, text centred in each.
            return apply
                    ? new int[]{STYLE_GLASS_BOX_X - 2, STYLE_APPLY_BUTTON_Y - 2, STYLE_THEMED_BUTTON_WIDTH, STYLE_THEMED_BUTTON_HEIGHT}
                    : new int[]{STYLE_GLASS_BOX_X - 2 + STYLE_THEMED_BUTTON_WIDTH + 4, STYLE_APPLY_BUTTON_Y - 2,
                    STYLE_THEMED_BUTTON_WIDTH, STYLE_THEMED_BUTTON_HEIGHT};
        }
        return apply
                ? new int[]{STYLE_APPLY_BUTTON_X - STYLE_CLICK_PADDING, STYLE_APPLY_BUTTON_Y - STYLE_CLICK_PADDING,
                STYLE_APPLY_BUTTON_WIDTH + STYLE_CLICK_PADDING * 2, STYLE_APPLY_BUTTON_HEIGHT + STYLE_CLICK_PADDING * 2}
                : new int[]{STYLE_RESET_BUTTON_X - STYLE_CLICK_PADDING, STYLE_RESET_BUTTON_Y - STYLE_CLICK_PADDING,
                STYLE_RESET_BUTTON_WIDTH + STYLE_CLICK_PADDING * 2, STYLE_RESET_BUTTON_HEIGHT + STYLE_CLICK_PADDING * 2};
    }

    private void drawCentered(GuiGraphicsExtractor graphics, String text, int[] bounds) {
        int color = hasStyledNull() ? 0xFFFFFFFF : 0xFFA0A0A0;
        // font.width counts the trailing one-pixel gap after the last letter, so leave it out when centring.
        int textWidth = font.width(text) - 1;
        graphics.text(font, text, bounds[0] + (bounds[2] - textWidth + 1) / 2, bounds[1] + (bounds[3] - 7) / 2, color, true);
    }

    private void renderThemedTabLabels(GuiGraphicsExtractor graphics) {
        String[] keys = {"craft", "sync", "style"};
        for (int index = 0; index < 3; index++) {
            Component label = Component.translatable("container.deepnullreforged.null_workbench." + keys[index]);
            int x = tabX(index) - leftPos + (TAB_WIDTH - font.width(label)) / 2;
            int y = tabY() - topPos + 4;
            graphics.text(font, label, x, y, index == activeTab.ordinal() ? theme.titleColor() : theme.mutedColor(), false);
        }
    }

    private void largeSlotWell(GuiGraphicsExtractor graphics, int x, int y) {
        theme.blit(graphics, "slot_large", leftPos + x + LARGE_SLOT_HITBOX_X_OFFSET, topPos + y + LARGE_SLOT_HITBOX_Y_OFFSET, SLOT_SIZE, SLOT_SIZE);
    }

    private void renderThemedCraftLines(GuiGraphicsExtractor graphics) {
        int base = theme.isReimagined() ? 0xFF45484F : theme.isDark() ? 0xFF6E6E6E : 0xFF555555;
        int done = theme.isReimagined() ? theme.accentColor() : theme.theme() == dev.deepdaddyttv.deepnullreforged.UiTheme.MODERN ? 0xFF38B6C6 : theme.isDark() ? 0xFFE6E6E6 : 0xFFFFFFFF;
        int filled = Math.round(CRAFT_PROGRESS_WIDTH * (menu.getCraftProgress() / (float) Math.max(1, menu.getCraftDuration())));
        int doneRight = CRAFT_PROGRESS_X + filled;
        for (int[] line : CRAFT_LINES) {
            int x = leftPos + line[0];
            int y = topPos + line[1];
            graphics.fill(x, y, x + line[2], y + line[3], base);
            int right = Math.min(line[0] + line[2], doneRight);
            if (filled > 0 && right > line[0]) {
                graphics.fill(x, y, leftPos + right, y + line[3], done);
            }
        }
    }

    private void renderThemedArrow(GuiGraphicsExtractor graphics, int boxX, int boxY, float progress) {
        int x = leftPos + boxX + (ARROW_BOX_WIDTH - 22) / 2;
        int y = topPos + boxY + (ARROW_BOX_HEIGHT - 15) / 2;
        // The arrow fills from the left as the job runs: the waiting part is drawn dimmed, the done part at full strength.
        int filled = Math.round(22 * Math.min(1.0F, Math.max(0.0F, progress)));
        theme.blit(graphics, "arrow", x, y, 22, 15, filled > 0 ? 0xFF8C8C8C : 0xFFFFFFFF);
        if (filled > 0) {
            graphics.enableScissor(x, y, x + filled, y + 15);
            theme.blit(graphics, "arrow", x, y, 22, 15);
            graphics.disableScissor();
        }
    }

    private void renderHueStrip(GuiGraphicsExtractor graphics) {
        int x = leftPos + STYLE_HUE_X;
        int y = topPos + STYLE_HUE_Y;
        int[] stops = {0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000};
        for (int segment = 0; segment < 6; segment++) {
            int top = y + segment * STYLE_HUE_HEIGHT / 6;
            int bottom = y + (segment + 1) * STYLE_HUE_HEIGHT / 6;
            graphics.fillGradient(x, top, x + STYLE_HUE_WIDTH, bottom, stops[segment], stops[segment + 1]);
        }
    }

    private void renderTabs(GuiGraphicsExtractor graphics) {
        drawTab(graphics, CRAFT_TAB_TEXTURE, CRAFT_TAB_ACTIVE_TEXTURE, tabX(0), tabY(), activeTab == WorkbenchTab.CRAFT);
        drawTab(graphics, SYNC_TAB_TEXTURE, SYNC_TAB_ACTIVE_TEXTURE, tabX(1), tabY(), activeTab == WorkbenchTab.SYNC);
        drawTab(graphics, STYLE_TAB_TEXTURE, STYLE_TAB_ACTIVE_TEXTURE, tabX(2), tabY(), activeTab == WorkbenchTab.STYLE);
    }

    private void drawTab(GuiGraphicsExtractor graphics, Identifier inactiveTexture, Identifier activeTexture, int x, int y, boolean active) {
        graphics.blit(GuiPipeline.TEXTURED, active ? activeTexture : inactiveTexture, x, y, TAB_U, TAB_V, TAB_WIDTH, TAB_HEIGHT, 256, 256);
    }

    private void renderCraftProgress(GuiGraphicsExtractor graphics) {
        int filled = Math.round(CRAFT_PROGRESS_WIDTH * (menu.getCraftProgress() / (float) menu.getCraftDuration()));
        if (filled > 0) {
            graphics.blit(GuiPipeline.TEXTURED, CRAFT_PROGRESS_TEXTURE, leftPos + CRAFT_PROGRESS_X, topPos + CRAFT_PROGRESS_Y, CRAFT_PROGRESS_X, CRAFT_PROGRESS_Y, filled, CRAFT_PROGRESS_HEIGHT, 256, 256);
        }
    }

    private void renderSyncProgress(GuiGraphicsExtractor graphics) {
        int filled = Math.round(SYNC_PROGRESS_WIDTH * (menu.getSyncProgress() / (float) menu.getSyncDuration()));
        if (filled > 0) {
            graphics.blit(GuiPipeline.TEXTURED, SYNC_PROGRESS_TEXTURE, leftPos + SYNC_PROGRESS_X, topPos + SYNC_PROGRESS_Y, SYNC_PROGRESS_X, SYNC_PROGRESS_Y, filled, SYNC_PROGRESS_HEIGHT, 256, 256);
        }
    }

    private void renderLargeSlotItem(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y) {
        if (stack.isEmpty()) {
            return;
        }
        // The Legacy art has its big boxes one pixel in from the slot origin; the themed wells are drawn at the
        // hitbox, so the doubled item sits squarely in them there.
        int itemX = theme.isLegacy() ? x + 1 : x + LARGE_SLOT_HITBOX_X_OFFSET;
        int itemY = theme.isLegacy() ? y + 1 : y + LARGE_SLOT_HITBOX_Y_OFFSET;
        graphics.pose().pushMatrix();
        graphics.pose().translate(itemX, itemY);
        graphics.pose().scale(2.0F, 2.0F);
        graphics.item(stack, 0, 0);
        graphics.pose().popMatrix();
        // Count (and durability) at normal size in the big slot's bottom-right corner, like any slot.
        graphics.itemDecorations(font, stack, itemX + 16, itemY + 16);
    }

    private void renderLargeSlotFrame(GuiGraphicsExtractor graphics, int x, int y) {
        int frameX = x + LARGE_SLOT_HITBOX_X_OFFSET;
        int frameY = y + LARGE_SLOT_HITBOX_Y_OFFSET;
        graphics.outline(frameX, frameY, SLOT_SIZE, SLOT_SIZE, 0xFF8C8C8C);
    }

    private void renderLargeSlotHover(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int x, int y) {
        int hoverX = x + LARGE_SLOT_HITBOX_X_OFFSET;
        int hoverY = y + LARGE_SLOT_HITBOX_Y_OFFSET;
        if (insideAbsolute(mouseX, mouseY, hoverX, hoverY, SLOT_SIZE, SLOT_SIZE)) {
            graphics.fill(hoverX + 1, hoverY + 1, hoverX + SLOT_SIZE - 1, hoverY + SLOT_SIZE - 1, 0x22FFFFFF);
            graphics.outline(hoverX, hoverY, SLOT_SIZE, SLOT_SIZE, 0xFFFFFFFF);
        }
    }

    private void renderStyleGradient(GuiGraphicsExtractor graphics) {
        float[] hsv = getActiveHsv();
        int hueColor = hsvToRgb(hsv[0], 1.0F, 1.0F) | 0xFF000000;
        int left = leftPos + STYLE_PICKER_X;
        int top = topPos + STYLE_PICKER_Y;
        int right = left + STYLE_PICKER_SIZE;
        int bottom = top + STYLE_PICKER_SIZE;

        for (int dx = 0; dx < STYLE_PICKER_SIZE; dx++) {
            float saturation = dx / (float) (STYLE_PICKER_SIZE - 1);
            int baseColor = blendRgb(0xFFFFFF, hueColor & 0xFFFFFF, saturation) | 0xFF000000;
            graphics.fill(left + dx, top, left + dx + 1, bottom, baseColor);
        }
        for (int dy = 0; dy < STYLE_PICKER_SIZE; dy++) {
            float darkness = dy / (float) (STYLE_PICKER_SIZE - 1);
            graphics.fill(left, top + dy, right, top + dy + 1, Math.round(darkness * 255.0F) << 24);
        }
    }

    private void renderStyleSelection(GuiGraphicsExtractor graphics) {
        float[] hsv = getActiveHsv();
        int pickerX = leftPos + STYLE_PICKER_X + Math.round(hsv[1] * (STYLE_PICKER_SIZE - 1));
        int pickerY = topPos + STYLE_PICKER_Y + Math.round((1.0F - hsv[2]) * (STYLE_PICKER_SIZE - 1));
        graphics.outline(pickerX - 2, pickerY - 2, 5, 5, 0xFFFFFFFF);

        int hueY = topPos + STYLE_HUE_Y + Math.round((hsv[0] / 360.0F) * (STYLE_HUE_HEIGHT - 1));
        graphics.fill(leftPos + STYLE_HUE_X - 1, hueY, leftPos + STYLE_HUE_X + STYLE_HUE_WIDTH + 1, hueY + 2, 0xFFFFFFFF);
    }

    private void renderCustomTooltips(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (minecraft == null) {
            return;
        }
        if (activeTab == WorkbenchTab.SYNC) {
            renderItemTooltip(graphics, mouseX, mouseY, leftPos + NULL_SLOT_X, topPos + NULL_SLOT_Y, menu.getNullStack());
            renderItemTooltip(graphics, mouseX, mouseY, leftPos + SYNC_SLOT_X, topPos + SYNC_SLOT_Y, menu.getSynchronizerStack());
            renderItemTooltip(graphics, mouseX, mouseY, leftPos + PREVIEW_LEFT_X, topPos + PREVIEW_LEFT_Y, menu.getSyncNullOutputStack());
            renderItemTooltip(graphics, mouseX, mouseY, leftPos + PREVIEW_RIGHT_X, topPos + PREVIEW_RIGHT_Y, menu.getSyncSynchronizerOutputStack());
        } else if (activeTab == WorkbenchTab.STYLE) {
            renderItemTooltip(graphics, mouseX, mouseY, leftPos + STYLE_NULL_SLOT_X, topPos + STYLE_NULL_SLOT_Y, menu.getNullStack());
            renderItemTooltip(graphics, mouseX, mouseY, leftPos + STYLE_MODIFIER_SLOT_X, topPos + STYLE_MODIFIER_SLOT_Y, menu.getStyleModifierStack());
            renderItemTooltip(graphics, mouseX, mouseY, leftPos + STYLE_TEMPLATE_SLOT_X, topPos + STYLE_TEMPLATE_SLOT_Y, menu.getStyleTemplateStack());
            if (hasStyledNull() && menu.getStyleTemplateStack().isEmpty()
                    && isHoveringLargeSlot(mouseX, mouseY, leftPos + STYLE_TEMPLATE_SLOT_X, topPos + STYLE_TEMPLATE_SLOT_Y)) {
                graphics.setTooltipForNextFrame(font, Component.translatable("container.deepnullreforged.null_workbench.template_hint"), mouseX, mouseY);
            }
            int preset = hasStyledNull() ? hoveredPreset(mouseX, mouseY) : -1;
            if (preset >= 0) {
                graphics.setTooltipForNextFrame(font, Component.translatable("container.deepnullreforged.null_workbench.trim_preset." + TRIM_PRESET_KEYS[preset]), mouseX, mouseY);
            }
            renderItemTooltip(graphics, mouseX, mouseY, leftPos + STYLE_OUTPUT_PREVIEW_X, topPos + STYLE_OUTPUT_PREVIEW_Y, previewStack());
        }
    }

    private void renderItemTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int x, int y, ItemStack stack) {
        if (!stack.isEmpty() && isHoveringLargeSlot(mouseX, mouseY, x, y)) {
            graphics.setComponentTooltipForNextFrame(font, getTooltipFromItem(minecraft, stack), mouseX, mouseY);
        }
    }

    private boolean clickTab(double mouseX, double mouseY, int x, int y, WorkbenchTab target) {
        if (!insideAbsolute(mouseX, mouseY, x, y, TAB_WIDTH, TAB_HEIGHT)) {
            return false;
        }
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

    private boolean clickLargeSlot(MouseButtonEvent event, int x, int y, int slotIndex) {
        int hitboxX = x + LARGE_SLOT_HITBOX_X_OFFSET;
        int hitboxY = y + LARGE_SLOT_HITBOX_Y_OFFSET;
        if (!insideAbsolute(event.x(), event.y(), hitboxX, hitboxY, SLOT_SIZE, SLOT_SIZE)) {
            return false;
        }
        if (slotIndex < 0 || slotIndex >= menu.slots.size()) {
            return false;
        }
        Slot slot = menu.slots.get(slotIndex);
        ContainerInput input = event.hasShiftDown() && event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP;
        slotClicked(SlotWidgets.find(children(), slot), slot.index, ClientModEvents.containerClickButton(event.button()), input);
        if (activeTab == WorkbenchTab.STYLE) {
            refreshStyleFields();
        }
        return true;
    }

    private boolean handleStylePickerClick(MouseButtonEvent event) {
        if (!hasStyledNull()) {
            return false;
        }
        int localX = (int) event.x() - leftPos;
        int localY = (int) event.y() - topPos;

        if (inside(localX, localY, STYLE_FRAME_BOX_X - STYLE_CLICK_PADDING, STYLE_FRAME_BOX_Y - STYLE_CLICK_PADDING, STYLE_BOX_WIDTH + (STYLE_CLICK_PADDING * 2), STYLE_BOX_HEIGHT + (STYLE_CLICK_PADDING * 2))) {
            selectTarget(StyleTarget.FRAME);
            return false;
        }
        if (inside(localX, localY, STYLE_GLASS_BOX_X - STYLE_CLICK_PADDING, STYLE_GLASS_BOX_Y - STYLE_CLICK_PADDING, STYLE_BOX_WIDTH + (STYLE_CLICK_PADDING * 2), STYLE_BOX_HEIGHT + (STYLE_CLICK_PADDING * 2))) {
            selectTarget(StyleTarget.GLASS);
            return false;
        }
        if (inside(localX, localY, STYLE_TRIM_BOX_X - STYLE_CLICK_PADDING, STYLE_TRIM_BOX_Y - STYLE_CLICK_PADDING, STYLE_BOX_WIDTH + (STYLE_CLICK_PADDING * 2), STYLE_BOX_HEIGHT + (STYLE_CLICK_PADDING * 2))) {
            selectTarget(StyleTarget.TRIM);
            return false;
        }
        if (event.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }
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

    private void selectTarget(StyleTarget target) {
        selectedStyleTarget = target;
        frameColorBox.setFocused(target == StyleTarget.FRAME);
        glassColorBox.setFocused(target == StyleTarget.GLASS);
        trimColorBox.setFocused(target == StyleTarget.TRIM);
    }

    private void updateWidgetVisibility() {
        boolean sync = activeTab == WorkbenchTab.SYNC;
        boolean style = activeTab == WorkbenchTab.STYLE && hasStyledNull();
        // With an Ender card in the Null slot, the Back Up button copies the card and Restore is hidden.
        boolean copyCard = sync && menu.holdsCardToCopy();
        backupButton.setVisible(sync);
        backupButton.setMessage(Component.translatable(copyCard
                ? "container.deepnullreforged.null_workbench.copy_card"
                : "container.deepnullreforged.null_workbench.backup"));
        backupButton.active = copyCard ? menu.canCopyCard() : sync && menu.canBackup();
        restoreButton.setVisible(sync && !copyCard);
        restoreButton.active = sync && menu.canRestore();
        frameColorBox.setVisible(style);
        frameColorBox.setEditable(style);
        glassColorBox.setVisible(style);
        glassColorBox.setEditable(style);
        trimColorBox.setVisible(style);
        trimColorBox.setEditable(style);
    }

    private void updateMachineSlotState() {
        menu.setCraftSlotsActive(activeTab == WorkbenchTab.CRAFT);
        menu.setOutputSlotActive(activeTab == WorkbenchTab.CRAFT);
    }

    private void refreshStyleFields() {
        ItemStack stack = menu.getNullStack();
        styleSourceSnapshot = stack.copy();
        DeepNullInventory.StyleRenderData style = DeepNullInventory.readStyleRenderData(stack);
        if (style == null) {
            frameColorBox.setValue("#FFFFFF");
            glassColorBox.setValue("#FFFFFF");
            trimColorBox.setValue(formatHex(NullTrimPattern.DEFAULT_COLOR));
            return;
        }
        frameColorBox.setValue(formatHex(style.frameColor()));
        glassColorBox.setValue(formatHex(style.glassColor()));
        trimColorBox.setValue(formatHex(style.trimColor()));
    }

    private void applyStyle(boolean reset) {
        if (!menu.hasWorkbench()) {
            return;
        }
        PacketDistributor.sendToServer(new NullWorkbenchPayloads.ApplyStylePayload(
                menu.getBlockPos(),
                parseHex(frameColorBox.getValue(), 0xFFFFFF),
                parseHex(glassColorBox.getValue(), 0xFFFFFF),
                parseHex(trimColorBox.getValue(), NullTrimPattern.DEFAULT_COLOR),
                reset
        ));
    }

    private ItemStack previewStack() {
        ItemStack stack = menu.getNullStack();
        if (stack.getItem() instanceof StyleableNull) {
            ItemStack preview = stack.copy();
            DeepNullInventory.StyleRenderData style = DeepNullInventory.readStyleRenderData(stack);
            DeepNullInventory.writeAddOnStyle(preview,
                    parseHex(frameColorBox.getValue(), style.frameColor()),
                    parseHex(glassColorBox.getValue(), style.glassColor()),
                    menu.getStyleTemplateStack().isEmpty() ? style.trimPattern() : NullTrimPattern.fromTemplate(menu.getStyleTemplateStack()),
                    parseHex(trimColorBox.getValue(), style.trimColor()));
            return preview;
        }
        if (!(stack.getItem() instanceof DeepNullItem deepNullItem) || minecraft == null || minecraft.level == null) {
            return stack;
        }
        // A locked rare Null shows only what Apply would do: nothing with a design item, otherwise just the trim.
        boolean rareLocked = dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity.isRareNull(stack);
        if (rareLocked && !menu.getStyleModifierStack().isEmpty()) {
            return stack;
        }
        ItemStack preview = stack.copy();
        DeepNullInventory inventory = new DeepNullInventory(deepNullItem.tier(), preview, minecraft.level.registryAccess(), null);
        if (rareLocked) {
            NullTrimPattern lockedTrim = menu.getStyleTemplateStack().isEmpty()
                    ? inventory.getTrimPattern()
                    : NullTrimPattern.fromTemplate(menu.getStyleTemplateStack());
            inventory.setTrim(lockedTrim, parseHex(trimColorBox.getValue(), inventory.getTrimColor()));
            return preview;
        }
        StyleGlassVariant variant = menu.getStyleModifierStack().isEmpty()
                ? DeepNullInventory.getStyleVariant(preview)
                : StyleGlassVariant.fromModifier(preview, menu.getStyleModifierStack());
        inventory.setStyle(
                parseHex(frameColorBox.getValue(), inventory.getFrameColor()),
                parseHex(glassColorBox.getValue(), inventory.getGlassColor()),
                variant
        );
        NullTrimPattern trim = menu.getStyleTemplateStack().isEmpty()
                ? inventory.getTrimPattern()
                : NullTrimPattern.fromTemplate(menu.getStyleTemplateStack());
        inventory.setTrim(trim, parseHex(trimColorBox.getValue(), inventory.getTrimColor()));
        return preview;
    }

    private float[] getActiveHsv() {
        int color = parseHex(activeColorBox().getValue(), 0xFFFFFF);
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
        activeColorBox().setValue(value);
    }

    private EditBox activeColorBox() {
        return switch (selectedStyleTarget) {
            case FRAME -> frameColorBox;
            case GLASS -> glassColorBox;
            case TRIM -> trimColorBox;
        };
    }

    private void updateStyleControlPositions() {
        frameColorBox.setX(leftPos + STYLE_FRAME_BOX_X + 1);
        frameColorBox.setY(topPos + STYLE_FRAME_BOX_Y + 1);
        glassColorBox.setX(leftPos + STYLE_GLASS_BOX_X + 1);
        glassColorBox.setY(topPos + STYLE_GLASS_BOX_Y + 1);
        trimColorBox.setX(leftPos + STYLE_TRIM_BOX_X + 1);
        trimColorBox.setY(topPos + STYLE_TRIM_BOX_Y + 1);
    }

    private int tabX(int index) {
        return leftPos + TAB_START_X + (index * (TAB_WIDTH + TAB_GAP));
    }

    private int tabY() {
        return topPos - TAB_Y_OFFSET;
    }





    private boolean hasStyledNull() {
        return !menu.getNullStack().isEmpty();
    }

    private boolean isHoveringLargeSlot(double mouseX, double mouseY, int x, int y) {
        return insideAbsolute(mouseX, mouseY, x + LARGE_SLOT_HITBOX_X_OFFSET, y + LARGE_SLOT_HITBOX_Y_OFFSET, SLOT_SIZE, SLOT_SIZE);
    }

    private static int parseHex(String value, int fallback) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.startsWith("#")) {
            normalized = normalized.substring(1);
        }
        if (normalized.length() != 6) {
            return fallback;
        }
        try {
            return Integer.parseInt(normalized, 16) & 0xFFFFFF;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static String formatHex(int color) {
        return String.format("#%06X", color & 0xFFFFFF);
    }

    static void sanitizeHexBox(EditBox box, String value) {
        String normalized = normalizeHexValue(value);
        if (!normalized.equals(value)) {
            // setValue moves the cursor to the end. Keep it after the same characters.
            int cursor = normalizeHexValue(value.substring(0, Math.min(box.getCursorPosition(), value.length()))).length();
            box.setValue(normalized);
            box.setCursorPosition(cursor);
            box.setHighlightPos(cursor);
        }
    }

    private static String normalizeHexValue(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }

        StringBuilder normalized = new StringBuilder(7);
        int index = 0;
        if (value.charAt(0) == '#') {
            normalized.append('#');
            index = 1;
        }
        for (; index < value.length() && normalized.length() < 7; index++) {
            char character = value.charAt(index);
            if (Character.digit(character, 16) >= 0) {
                normalized.append(Character.toUpperCase(character));
            }
        }
        return normalized.toString();
    }

    private static int blendRgb(int from, int to, float t) {
        t = clamp01(t);
        int fr = (from >> 16) & 0xFF;
        int fg = (from >> 8) & 0xFF;
        int fb = from & 0xFF;
        int tr = (to >> 16) & 0xFF;
        int tg = (to >> 8) & 0xFF;
        int tb = to & 0xFF;
        int r = Math.round(fr + ((tr - fr) * t));
        int g = Math.round(fg + ((tg - fg) * t));
        int b = Math.round(fb + ((tb - fb) * t));
        return (r << 16) | (g << 8) | b;
    }

    private static float clamp01(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    private static float[] rgbToHsv(int color) {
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
        if (hue < 0.0F) {
            hue += 360.0F;
        }
        float saturation = max == 0.0F ? 0.0F : delta / max;
        return new float[]{hue, saturation, max};
    }

    private static int hsvToRgb(float hue, float saturation, float value) {
        float c = value * saturation;
        float x = c * (1.0F - Math.abs(((hue / 60.0F) % 2.0F) - 1.0F));
        float m = value - c;

        float rPrime;
        float gPrime;
        float bPrime;
        if (hue < 60.0F) {
            rPrime = c;
            gPrime = x;
            bPrime = 0.0F;
        } else if (hue < 120.0F) {
            rPrime = x;
            gPrime = c;
            bPrime = 0.0F;
        } else if (hue < 180.0F) {
            rPrime = 0.0F;
            gPrime = c;
            bPrime = x;
        } else if (hue < 240.0F) {
            rPrime = 0.0F;
            gPrime = x;
            bPrime = c;
        } else if (hue < 300.0F) {
            rPrime = x;
            gPrime = 0.0F;
            bPrime = c;
        } else {
            rPrime = c;
            gPrime = 0.0F;
            bPrime = x;
        }

        int r = Math.round((rPrime + m) * 255.0F);
        int g = Math.round((gPrime + m) * 255.0F);
        int b = Math.round((bPrime + m) * 255.0F);
        return ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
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
        GLASS,
        TRIM
    }
}
