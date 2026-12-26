package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterEntry;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterList;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterPreset;
import dev.deepdaddyttv.deepnullreforged.inventory.NullFilter;
import dev.deepdaddyttv.deepnullreforged.client.render.StoredFluidVisual;
import dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismClientCompat;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import dev.deepdaddyttv.deepnullreforged.client.theme.NullTheme;
import dev.deepdaddyttv.deepnullreforged.client.theme.ThemeSwitch;
import dev.deepdaddyttv.deepnullreforged.client.theme.ThemedParts;
import net.minecraft.client.renderer.Rect2i;

/**
 * The Filter Upgrade's screen, showing one of its three lists at a time, and the Auto-Smelting Upgrade's simpler
 * filter: one list with a whitelist/blacklist switch.
 */
public class DeepNullFilterScreen extends AbstractContainerScreen<DeepNullMenu> {
    private static final int FILTER_ROWS = 3;
    private static final int FILTER_COLUMNS = 9;
    private static final Identifier BACKGROUND_TEXTURE = DeepNullReforged.id("textures/gui/deepnull_filter.png");
    private static final Identifier ENERGY_BACKGROUND_TEXTURE = DeepNullReforged.id("textures/gui/deepnull_filter_energy.png");
    private static final Identifier ENERGY_FILL_TEXTURE = DeepNullReforged.id("textures/gui/deepnull_filter_energy_fill.png");
    private static final int ENERGY_LABEL_X = 57;
    private static final int ENERGY_TOOLTIP_WIDTH = 50;
    private static final Identifier PRESETS_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_presets_button.png");
    private static final Identifier PRESETS_PANEL_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_info_tab.png");
    private static final int PRESET_ROWS_Y = 36;
    private static final int PRESET_ROW_HEIGHT = 15;
    private static final int PRESET_MARGIN = 12;
    private static final int BUTTON_GAP = 2;

    /** The list opened last, so going back to the Upgrades screen or switching theme doesn't lose the place. */
    private static FilterList openList = FilterList.ALLOWED;

    private final Inventory playerInventory;
    private final boolean integratedEnergyGui;
    private final Identifier backgroundTexture;
    private final NullTheme theme;
    private Button modeButton;
    private Button othersButton;
    private boolean presetsOpen;
    private boolean draggingFromViewer;

    public DeepNullFilterScreen(DeepNullMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, imageWidthFor(menu), menu.getLayout().height(FILTER_ROWS));
        this.playerInventory = playerInventory;
        this.theme = ThemeSwitch.themeFor(menu);
        this.integratedEnergyGui = menu.hasEnergyUpgrade() && menu.getTier().supportsEnergyUpgrade();
        this.backgroundTexture = integratedEnergyGui ? ENERGY_BACKGROUND_TEXTURE : BACKGROUND_TEXTURE;
        if (menu.getLayout().isLegacy()) {
            this.inventoryLabelX = integratedEnergyGui ? ENERGY_LABEL_X : 7;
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

        if (!isAutoSmeltView()) {
            initListButtons();
            return;
        }

        addRenderableWidget(new ThemedButton(leftPos, topPos - 20, 50, 18, Component.translatable("dn.back.desc"), button ->
                        ClientPacketDistributor.sendToServer(new DeepNullPayloads.OpenMenuViewPayload(DeepNullMenu.ViewMode.UPGRADES.ordinal())), () -> theme));

        modeButton = addRenderableWidget(new ThemedButton(leftPos + 55, topPos - 20, headerButtonWidth(), 18, filterModeLabel(), button -> cycleFilterMode(), () -> theme));
    }

    private void initListButtons() {
        Component back = Component.translatable("dn.back.desc");
        FilterList[] lists = FilterList.values();
        // Every label gets the same margin, so the row fills the panel's width in any language.
        int labels = font.width(back);
        for (FilterList list : lists) {
            labels += font.width(list.displayName());
        }
        int spare = imageWidth - labels - lists.length * BUTTON_GAP;
        int margin = Math.floorDiv(spare, lists.length + 1);
        int x = leftPos;
        int width = font.width(back) + margin;
        addRenderableWidget(new ThemedButton(x, topPos - 20, width, 18, back, button ->
                ClientPacketDistributor.sendToServer(new DeepNullPayloads.OpenMenuViewPayload(DeepNullMenu.ViewMode.UPGRADES.ordinal())), () -> theme));
        for (FilterList list : lists) {
            x += width + BUTTON_GAP;
            width = list == lists[lists.length - 1] ? leftPos + imageWidth - x : font.width(list.displayName()) + margin;
            addRenderableWidget(new ListButton(list, x, topPos - 20, width)).setTooltip(Tooltip.create(list.effect(isFluidFilter())));
        }

        int othersWidth = Math.max(font.width(othersLabel(true)), font.width(othersLabel(false))) + 8;
        // Legacy's panel has a wider rim and a corner cut off.
        int inset = theme.isLegacy() ? 8 : 5;
        othersButton = addRenderableWidget(new ThemedButton(leftPos + imageWidth - othersWidth - inset, topPos + (theme.isLegacy() ? 4 : 2), othersWidth, 13,
                othersLabel(menu.getFilter().othersAllowed()), button -> toggleOthers(), () -> theme));
    }

    /** One of the three list buttons: its list's colour runs along the bottom, and the open list's button stays lit. */
    private final class ListButton extends ThemedButton {
        private final FilterList list;

        private ListButton(FilterList list, int x, int y, int width) {
            super(x, y, width, 18, list.displayName(), button -> openList = list, () -> theme);
            this.list = list;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics) {
            ThemedParts.button(graphics, theme, font, getX(), getY(), getWidth(), getHeight(), getMessage().getString(),
                    openList == list || isLit(), active);
            int inset = theme.isLegacy() ? 4 : 2;
            int bottom = getY() + getHeight() - inset;
            graphics.fill(getX() + inset, bottom - (openList == list ? 2 : 1), getX() + getWidth() - inset, bottom, list.lineColor());
        }
    }

    private Component othersLabel(boolean allowed) {
        return Component.translatable(allowed ? "dn.filter_others.allow" : "dn.filter_others.block");
    }

    private void toggleOthers() {
        boolean allowed = !menu.getFilter().othersAllowed();
        menu.setFilterOthersAllowed(allowed);
        ClientPacketDistributor.sendToServer(new DeepNullPayloads.MenuFilterOthersPayload(allowed));
    }

    /** A DampNull's filter holds fluids and chemicals. */
    private boolean isFluidFilter() {
        return menu.getDankInventory().isFluidOnly();
    }

    /** What a JEI ingredient, or an item in the inventory, would add to this screen's filter. */
    public FilterEntry entryFor(Object ingredient) {
        FilterEntry entry = ingredient instanceof ItemStack stack ? menu.filterEntryFor(stack)
                : ingredient instanceof FluidStack fluid ? FilterEntry.of(fluid) : FilterEntry.EMPTY;
        return menu.getFilter().accepts(entry) ? entry : FilterEntry.EMPTY;
    }

    /** Adds an entry to the open list; false when it has no space left. */
    public boolean addToOpenList(FilterEntry entry) {
        int slot = entry.isEmpty() ? -1 : menu.getFilter().spaceFor(openList, entry);
        if (slot < 0) {
            return false;
        }
        setEntry(slot, entry);
        return true;
    }

    public void setEntry(int slot, FilterEntry entry) {
        menu.setFilterEntry(openList, slot, entry);
        ClientPacketDistributor.sendToServer(new DeepNullPayloads.MenuFilterEntryPayload(openList.ordinal(), slot, entry));
    }

    /** Set while an ingredient is dragged in from JEI, which hides the hint on empty spaces as a carried item does. */
    public void setDraggingFromViewer(boolean dragging) {
        draggingFromViewer = dragging;
    }

    public boolean isFilterListView() {
        return !isAutoSmeltView();
    }

    /** Where a space of the open list is on the screen. */
    public Rect2i filterSlotArea(int slot) {
        return new Rect2i(leftPos + filterLeftPadding() + (slot % FILTER_COLUMNS) * pitch(),
                topPos + menu.getLayout().storageY() + (slot / FILTER_COLUMNS) * pitch(), 16, 16);
    }

    private Component screenTitle() {
        return Component.translatable(isAutoSmeltView() ? "dn.auto_smelt_filter_screen.desc"
                : isFluidFilter() ? "dn.filter_screen.fluid" : "dn.filter_screen.desc");
    }

    // ---- presets tab ----

    /** Presets are groups of items, so a DampNull has no tab for them. */
    private boolean hasPresets() {
        return !isAutoSmeltView() && !isFluidFilter();
    }

    /** The side tab, centred on the panel like every other Null screen's tabs; null when there is none. */
    public @Nullable Rect2i getSideTabArea() {
        return hasPresets() ? new Rect2i(theme.railX(leftPos, imageWidth), topPos + (imageHeight - theme.railHeight()) / 2,
                theme.railWidth(), theme.railHeight()) : null;
    }

    /** How far the side tab reaches past the panel's right edge. */
    private int railReach() {
        return theme.railX(leftPos, imageWidth) + theme.railWidth() + 1 - leftPos - imageWidth;
    }

    /** Makes room for an open side panel in a narrow window. */
    private void slideForSidePanel() {
        int target = SidePanelSlide.leftPos(width, imageWidth, presetsOpen && hasPresets(), railReach(), 0, 0);
        int distance = target - leftPos;
        if (distance != 0) {
            leftPos = target;
            updateScreenPositions(); // moves the slot widgets
            SidePanelSlide.moveButtons(children(), distance);
        }
    }

    public @Nullable Rect2i getPresetsPanelArea() {
        if (!presetsOpen || !hasPresets()) {
            return null;
        }
        int right = leftPos + imageWidth + railReach() + 4;
        int x = right + ThemedParts.SIDE_PANEL_WIDTH <= width - 4 ? right
                : Math.max(4, leftPos - ThemedParts.SIDE_PANEL_WIDTH - 4);
        return new Rect2i(x, topPos + 4, ThemedParts.SIDE_PANEL_WIDTH, ThemedParts.SIDE_PANEL_HEIGHT);
    }

    /** Drawn before the panel in the themes whose tabs tuck behind it, and after it in Legacy. */
    private void renderPresetsTab(GuiGraphicsExtractor graphics) {
        Rect2i tab = getSideTabArea();
        if (tab == null) {
            return;
        }
        if (theme.isLegacy()) {
            NullTheme.legacyTab(graphics, PRESETS_BUTTON_TEXTURE, tab.getX(), tab.getY(), 0.0F, 0.0F,
                    tab.getWidth(), tab.getHeight(), tab.getWidth(), tab.getHeight());
        } else {
            theme.railTab(graphics, tab.getX(), tab.getY(), NullTheme.RailGlyph.PRESETS);
        }
    }

    private void renderPresetsPanel(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Rect2i panel = getPresetsPanelArea();
        if (panel == null) {
            return;
        }
        graphics.nextStratum();
        int x = panel.getX();
        int y = panel.getY();
        ThemedParts.sidePanel(graphics, theme, PRESETS_PANEL_TEXTURE, x, y, panel.getWidth());
        graphics.text(font, Component.translatable("dn.filter_presets.title"), x + PRESET_MARGIN, y + 11, theme.titleColor(), false);
        InfoPanelScroll.fittedText(graphics, font, Component.translatable("dn.filter_presets.adds_to", openList.displayName()),
                x + PRESET_MARGIN, y + 23, panel.getWidth() - 2 * PRESET_MARGIN, theme.textColor());
        Rect2i close = presetsCloseBox(panel);
        ThemedParts.closeButton(graphics, theme, close.getX(), close.getY(), contains(close, mouseX, mouseY));

        for (FilterPreset preset : FilterPreset.values()) {
            Rect2i row = presetRow(panel, preset);
            List<FilterList> holding = listsHolding(preset);
            boolean hovered = contains(row, mouseX, mouseY);
            ThemedParts.button(graphics, theme, font, row.getX(), row.getY(), row.getWidth(), row.getHeight(), "", hovered, true);
            InfoPanelScroll.fittedText(graphics, font, preset.displayName(), row.getX() + 10, row.getY() + 3, row.getWidth() - 14, theme.buttonTextColor(true));
            // A preset can be on Discarded as well as on Allowed or Blocked, so there is room for two marks.
            for (int i = 0; i < holding.size(); i++) {
                graphics.fill(row.getX() + 3 + 2 * i, row.getY() + 3, row.getX() + 5 + 2 * i, row.getY() + row.getHeight() - 3, holding.get(i).lineColor());
            }
            if (hovered) {
                List<Component> lines = new ArrayList<>();
                lines.add(preset.displayName());
                lines.add(preset.description().copy().withStyle(ChatFormatting.GRAY));
                for (FilterList list : holding) {
                    lines.add(Component.translatable("dn.filter_presets.on_list", list.displayName()).withStyle(list.textColor()));
                }
                graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
            }
        }
    }

    private static Rect2i presetsCloseBox(Rect2i panel) {
        int size = 12;
        return new Rect2i(panel.getX() + panel.getWidth() - size - 8, panel.getY() + 9, size, size);
    }

    private static Rect2i presetRow(Rect2i panel, FilterPreset preset) {
        return new Rect2i(panel.getX() + PRESET_MARGIN, panel.getY() + PRESET_ROWS_Y + preset.ordinal() * PRESET_ROW_HEIGHT,
                panel.getWidth() - 2 * PRESET_MARGIN, PRESET_ROW_HEIGHT - 1);
    }

    private List<FilterList> listsHolding(FilterPreset preset) {
        FilterEntry entry = FilterEntry.of(preset);
        List<FilterList> holding = new ArrayList<>();
        for (FilterList list : FilterList.values()) {
            for (int slot = 0; slot < NullFilter.LIST_SIZE; slot++) {
                if (menu.getFilter().get(list, slot).sameTarget(entry)) {
                    holding.add(list);
                }
            }
        }
        return holding;
    }

    /** Clicks on the presets tab and its panel; the panel lies over the screen, so it takes every click on it. */
    private boolean clickPresets(MouseButtonEvent event) {
        Rect2i panel = getPresetsPanelArea();
        if (panel != null && contains(panel, event.x(), event.y())) {
            if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
                if (contains(presetsCloseBox(panel), event.x(), event.y())) {
                    presetsOpen = false;
                }
                for (FilterPreset preset : FilterPreset.values()) {
                    if (contains(presetRow(panel, preset), event.x(), event.y())) {
                        addToOpenList(FilterEntry.of(preset));
                    }
                }
            }
            return true;
        }
        Rect2i tab = getSideTabArea();
        if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && tab != null && contains(tab, event.x(), event.y())) {
            presetsOpen = !presetsOpen;
            return true;
        }
        return false;
    }

    private boolean isUnderPresetsPanel(double mouseX, double mouseY) {
        Rect2i panel = getPresetsPanelArea();
        return panel != null && contains(panel, mouseX, mouseY);
    }

    private static boolean contains(Rect2i area, double mouseX, double mouseY) {
        return isWithin(mouseX, mouseY, area.getX(), area.getY(), area.getWidth(), area.getHeight());
    }

    // ---- screen ----

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY) {
        Rect2i tab = getSideTabArea();
        return super.hasClickedOutside(mouseX, mouseY) && !isUnderPresetsPanel(mouseX, mouseY)
                && (tab == null || !contains(tab, mouseX, mouseY));
    }

    @Override
    protected void updateSlotWidgets() {
        List<SlotWidget> widgets = new ArrayList<>();
        for (Slot slot : menu.slots) {
            widgets.add(new SlotWidget(slot, minecraft, imageWidth, leftPos, topPos, SlotWidget.defaultTooltip(minecraft)) {
                @Override
                protected void extractTooltipForNextRenderPass(GuiGraphicsExtractor graphics) {
                    if (!isUnderPresetsPanel(graphics.mouseX(), graphics.mouseY())) {
                        super.extractTooltipForNextRenderPass(graphics);
                    }
                }
            });
        }
        setSlotWidgets(widgets);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        boolean shouldUseIntegrated = menu.hasEnergyUpgrade() && menu.getTier().supportsEnergyUpgrade();
        if (shouldUseIntegrated != integratedEnergyGui) {
            Minecraft.getInstance().gui.setScreen(new DeepNullFilterScreen(menu, playerInventory, title));
            return;
        }
        if (isAutoSmeltView() ? !menu.hasUpgrade(DeepNullUpgradeType.AUTO_SMELTING) : !menu.hasUpgrade(DeepNullUpgradeType.FILTER)) {
            ClientPacketDistributor.sendToServer(new DeepNullPayloads.OpenMenuViewPayload(DeepNullMenu.ViewMode.UPGRADES.ordinal()));
        }
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        if (theme.isLegacy()) {
            graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, backgroundTexture, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
            renderEnergyFill(graphics);
        } else {
            renderPresetsTab(graphics);
            theme.panel(graphics, leftPos, topPos, imageWidth, imageHeight);
            if (isAutoSmeltView()) {
                ThemedParts.circuitHeader(graphics, theme, leftPos, topPos, imageWidth, leftPos + titleLabelX + font.width(screenTitle()));
            } else {
                // The Others button sits where the circuit would go.
                ThemedParts.headerLine(graphics, theme, leftPos, topPos, imageWidth);
            }
            for (Slot slot : menu.slots) {
                theme.slot(graphics, leftPos + slot.x, topPos + slot.y);
            }
            for (int slot = 0; slot < FILTER_ROWS * FILTER_COLUMNS; slot++) {
                theme.blit(graphics, "slot", leftPos + filterLeftPadding() - 1 + (slot % FILTER_COLUMNS) * pitch(),
                        topPos + menu.getLayout().storageY() - 1 + (slot / FILTER_COLUMNS) * pitch(), 18, 18, 0xA0FFFFFF);
            }
            if (integratedEnergyGui) {
                ThemedParts.energyColumn(graphics, theme, menu, energyWellBounds());
            }
        }

        if (theme.isLegacy()) {
            renderPresetsTab(graphics);
        }

        int hovered = getFilterSlotAt(mouseX, mouseY);
        for (int slot = 0; slot < FILTER_ROWS * FILTER_COLUMNS; slot++) {
            Rect2i area = filterSlotArea(slot);
            int x = area.getX();
            int y = area.getY();
            if (isAutoSmeltView()) {
                ItemStack filterStack = menu.getAutoSmeltFilterStack(slot);
                if (!filterStack.isEmpty()) {
                    graphics.item(filterStack, x, y);
                    graphics.fill(x, y, x + 16, y + 16, 0x55000000);
                }
            } else {
                FilterEntry entry = menu.getFilter().get(openList, slot);
                if (!entry.isEmpty()) {
                    renderEntry(graphics, entry, x, y);
                    graphics.outline(x - 1, y - 1, 18, 18, openList.lineColor());
                }
            }
            if (slot == hovered) {
                graphics.outline(x - 1, y - 1, 18, 18, theme.isLegacy() ? 0xFFD8DCE5 : 0xFFFFFFFF);
            }
        }

        super.extractContents(graphics);
        renderPresetsPanel(graphics, mouseX, mouseY);
    }

    private void renderEntry(GuiGraphicsExtractor graphics, FilterEntry entry, int x, int y) {
        if (!entry.fluid().isEmpty()) {
            StoredFluidVisual visual = StoredFluidVisual.of(entry.fluid());
            graphics.blitSprite(GuiPipeline.TEXTURED, visual.sprite(), x, y, 16, 16, visual.tint());
        } else if (!entry.chemical().isEmpty()) {
            TextureAtlasSprite sprite = MekanismClientCompat.getChemicalSprite(entry.chemical());
            int tint = 0xFF000000 | entry.chemical().tint();
            if (sprite == null) {
                graphics.fill(x, y, x + 16, y + 16, tint);
            } else {
                graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, 16, 16, tint);
            }
        } else {
            graphics.item(entry.preset() == null ? entry.item() : entry.preset().icon(), x, y);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        if (modeButton != null) {
            modeButton.setMessage(filterModeLabel());
        }
        if (othersButton != null) {
            boolean allowed = menu.getFilter().othersAllowed();
            othersButton.setMessage(othersLabel(allowed));
            othersButton.setTooltip(Tooltip.create(Component.translatable(allowed ? "dn.filter_others.allow.tooltip" : "dn.filter_others.block.tooltip")));
        }
        int titleRoom = othersButton == null ? imageWidth - titleLabelX - 5 : othersButton.getX() - leftPos - titleLabelX - 3;
        InfoPanelScroll.fittedText(graphics, font, screenTitle(), titleLabelX, titleLabelY, titleRoom, theme.titleColor());
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, theme.titleColor(), false);
        if (isAutoSmeltView() && !theme.isLegacy()) {
            // Legacy's baked header traces run under this spot; the mode button above already names the mode.
            graphics.text(font, Component.translatable("dn.auto_smelt_mode_label.desc"), 118, 6, theme.text(0xFFE8EDF5), false);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        slideForSidePanel();
        super.extractRenderState(graphics);

        if (isUnderPresetsPanel(mouseX, mouseY)) {
            return;
        }
        int hovered = getFilterSlotAt(mouseX, mouseY);
        if (hovered >= 0 && !isAutoSmeltView()) {
            renderEntryTooltip(graphics, hovered, mouseX, mouseY);
        } else if (hovered >= 0) {
            ItemStack filterStack = menu.getAutoSmeltFilterStack(hovered);
            if (!filterStack.isEmpty() && minecraft != null) {
                graphics.setTooltipForNextFrame(font, getTooltipFromItem(minecraft, filterStack), filterStack.getTooltipImage(), filterStack, mouseX, mouseY);
            }
        }

        renderEnergyTooltip(graphics, mouseX, mouseY);
    }

    private void renderEntryTooltip(GuiGraphicsExtractor graphics, int slot, int mouseX, int mouseY) {
        FilterEntry entry = menu.getFilter().get(openList, slot);
        List<Component> lines = new ArrayList<>();
        if (entry.isEmpty()) {
            if (!menu.getCarried().isEmpty() || draggingFromViewer) {
                return;
            }
            lines.add(Component.translatable(isFluidFilter() ? "dn.filter_slot.add_fluid" : "dn.filter_slot.add").withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(entry.displayName());
            if (entry.preset() != null) {
                lines.add(entry.preset().description().copy().withStyle(ChatFormatting.GRAY));
            }
            lines.add(openList.effect(isFluidFilter()).copy().withStyle(openList.textColor()));
            if (openList == FilterList.DISCARDED && isKeptOut(entry)) {
                lines.add(Component.translatable("dn.filter_slot.kept_out").withStyle(ChatFormatting.GRAY));
            }
            lines.add(Component.translatable("dn.filter_slot.remove").withStyle(ChatFormatting.GRAY));
        }
        graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
    }

    /** Whether the rest of the filter already keeps the entry out, so discarding it does nothing. */
    private boolean isKeptOut(FilterEntry entry) {
        NullFilter filter = menu.getFilter();
        if (entry.preset() != null) {
            return false;
        }
        if (!entry.item().isEmpty()) {
            return !filter.letsIn(entry.item());
        }
        return entry.fluid().isEmpty() ? !filter.letsIn(entry.chemical()) : !filter.letsIn(entry.fluid());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (clickPresets(event)) {
            return true;
        }
        if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_MIDDLE && isWithin(event.x(), event.y(), leftPos, topPos, imageWidth, imageHeight)) {
            return true;
        }

        if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && event.hasShiftDown()) {
            Slot hoveredSlot = findMenuSlot(event.x(), event.y());
            int hoveredMenuIndex = hoveredSlot == null ? -1 : menu.slots.indexOf(hoveredSlot);
            if (hoveredMenuIndex >= menu.getPlayerInventorySlotStartIndex() && hoveredSlot.hasItem()) {
                if (!isAutoSmeltView()) {
                    addToOpenList(entryFor(hoveredSlot.getItem()));
                    return true;
                }
                int filterSlot = menu.addGhostAutoSmeltFilterStack(hoveredSlot.getItem());
                if (filterSlot >= 0) {
                    ClientPacketDistributor.sendToServer(new DeepNullPayloads.MenuFilterSlotPayload(filterSlot, hoveredSlot.getItem().copyWithCount(1)));
                    return true;
                }
            }
        }

        int filterSlot = getFilterSlotAt(event.x(), event.y());
        if (filterSlot >= 0 && !isAutoSmeltView()) {
            if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) {
                setEntry(filterSlot, FilterEntry.EMPTY);
            } else if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
                FilterEntry entry = entryFor(menu.getCarried());
                if (!entry.isEmpty()) {
                    setEntry(filterSlot, entry);
                }
            }
            return true;
        }
        if (filterSlot >= 0) {
            ItemStack carried = menu.getCarried();
            if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT || carried.isEmpty()) {
                menu.setAutoSmeltFilterStack(filterSlot, ItemStack.EMPTY);
                ClientPacketDistributor.sendToServer(new DeepNullPayloads.MenuFilterSlotPayload(filterSlot, ItemStack.EMPTY));
                return true;
            }
            if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
                ItemStack ghostStack = carried.copyWithCount(1);
                menu.setAutoSmeltFilterStack(filterSlot, ghostStack);
                ClientPacketDistributor.sendToServer(new DeepNullPayloads.MenuFilterSlotPayload(filterSlot, ghostStack));
                return true;
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    private static boolean isWithin(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private void cycleFilterMode() {
        DeepNullFilterMode next = menu.getAutoSmeltFilterMode() == DeepNullFilterMode.WHITELIST ? DeepNullFilterMode.BLACKLIST : DeepNullFilterMode.WHITELIST;
        menu.setAutoSmeltFilterMode(next);
        ClientPacketDistributor.sendToServer(new DeepNullPayloads.MenuFilterModePayload(next.ordinal()));
    }

    private Component filterModeLabel() {
        return Component.translatable("dn.filter_mode_cycle.desc", menu.getAutoSmeltFilterMode().displayName());
    }

    private int getFilterSlotAt(double mouseX, double mouseY) {
        int relativeX = (int) mouseX - leftPos;
        int relativeY = (int) mouseY - topPos;
        for (int slot = 0; slot < FILTER_ROWS * FILTER_COLUMNS; slot++) {
            int x = filterLeftPadding() + (slot % FILTER_COLUMNS) * pitch();
            int y = menu.getLayout().storageY() + (slot / FILTER_COLUMNS) * pitch();
            if (relativeX >= x - 1 && relativeX < x + 17 && relativeY >= y - 1 && relativeY < y + 17) {
                return slot;
            }
        }
        return -1;
    }

    private Slot findMenuSlot(double mouseX, double mouseY) {
        for (Slot slot : menu.slots) {
            if (slot.isActive() && isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY)) {
                return slot;
            }
        }
        return null;
    }

    private int filterLeftPadding() {
        return menu.getLayout().storageX(integratedEnergyGui);
    }

    private int pitch() {
        return menu.getLayout().pitch();
    }

    private Rect2i energyWellBounds() {
        int top = topPos + menu.getLayout().storageY() - 1;
        int bottom = topPos + menu.getLayout().hotbarY(FILTER_ROWS) + 17;
        if (menu.getLayout().isLegacy()) {
            return new Rect2i(leftPos + 6, top, 48, bottom - top);
        }
        return new Rect2i(leftPos + 8, top, 18, bottom - top);
    }

    private boolean isAutoSmeltView() {
        return menu.getViewMode() == DeepNullMenu.ViewMode.AUTO_SMELT_FILTER;
    }

    private void renderEnergyFill(GuiGraphicsExtractor graphics) {
        if (!integratedEnergyGui || menu.getDisplayedEnergyCapacity() <= 0 || menu.getDisplayedEnergyStored() <= 0) {
            return;
        }
        int fillHeight = Math.max(1, Math.round(imageHeight * Math.min(1.0F, menu.getDisplayedEnergyStored() / (float) menu.getDisplayedEnergyCapacity())));
        int drawY = topPos + (imageHeight - fillHeight);
        int sourceY = imageHeight - fillHeight;
        graphics.blit(GuiPipeline.TEXTURED, ENERGY_FILL_TEXTURE, leftPos, drawY, 0.0F, sourceY, imageWidth, fillHeight, 256, 256);
    }

    private void renderEnergyTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (!integratedEnergyGui) {
            return;
        }
        int x = leftPos;
        int y = topPos;
        if (!theme.isLegacy()) {
            Rect2i well = energyWellBounds();
            if (mouseX < well.getX() || mouseX >= well.getX() + well.getWidth() || mouseY < well.getY() || mouseY >= well.getY() + well.getHeight()) {
                return;
            }
        } else if (mouseX < x || mouseX >= x + ENERGY_TOOLTIP_WIDTH || mouseY < y || mouseY >= y + imageHeight) {
            return;
        }
        graphics.setComponentTooltipForNextFrame(
                font,
                List.of(
                        Component.translatable("dn.energy.desc").withStyle(ChatFormatting.AQUA),
                        Component.literal(menu.getDisplayedEnergyStored() + " / " + menu.getDisplayedEnergyCapacity() + " FE").withStyle(ChatFormatting.GRAY)
                ),
                mouseX,
                mouseY
        );
    }

    private static int imageWidthFor(DeepNullMenu menu) {
        return menu.getLayout().width(menu.hasEnergyUpgrade() && menu.getTier().supportsEnergyUpgrade());
    }

    /** Width of the buttons above the screen beside Back: the legacy width, or the panel's width in the vanilla themes. */
    private int headerButtonWidth() {
        return ThemeSwitch.themeFor(menu.getLayout()).isLegacy() ? 146 : imageWidth - 56;
    }
}
