package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

import dev.deepdaddyttv.deepnullreforged.client.theme.NullTheme;
import dev.deepdaddyttv.deepnullreforged.client.theme.ThemeSwitch;
import dev.deepdaddyttv.deepnullreforged.client.theme.ThemedParts;
import net.minecraft.client.renderer.Rect2i;

public class DeepNullFilterScreen extends AbstractContainerScreen<DeepNullMenu> {
    private static final int FILTER_ROWS = 3;
    private static final int FILTER_COLUMNS = 9;
    private static final Identifier BACKGROUND_TEXTURE = DeepNullReforged.id("textures/gui/deepnull_filter.png");
    private static final Identifier ENERGY_BACKGROUND_TEXTURE = DeepNullReforged.id("textures/gui/deepnull_filter_energy.png");
    private static final Identifier ENERGY_FILL_TEXTURE = DeepNullReforged.id("textures/gui/deepnull_filter_energy_fill.png");
    private static final int ENERGY_LABEL_X = 57;
    private static final int ENERGY_TOOLTIP_WIDTH = 50;

    private final Inventory playerInventory;
    private final boolean integratedEnergyGui;
    private final Identifier backgroundTexture;
    private final NullTheme theme;
    private Button modeButton;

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

        addRenderableWidget(new ThemedButton(leftPos, topPos - 20, 50, 18, Component.translatable("dn.back.desc"), button ->
                        ClientPacketDistributor.sendToServer(new DeepNullPayloads.OpenMenuViewPayload(DeepNullMenu.ViewMode.UPGRADES.ordinal())), () -> theme));

        modeButton = addRenderableWidget(new ThemedButton(leftPos + 55, topPos - 20, headerButtonWidth(), 18, filterModeLabel(), button -> cycleFilterMode(), () -> theme));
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
            theme.panel(graphics, leftPos, topPos, imageWidth, imageHeight);
            ThemedParts.circuitHeader(graphics, theme, leftPos, topPos, imageWidth, leftPos + titleLabelX + font.width(Component.translatable(isAutoSmeltView() ? "dn.auto_smelt_filter_screen.desc" : "dn.filter_screen.desc")));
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

        int hovered = getFilterSlotAt(mouseX, mouseY);
        for (int slot = 0; slot < menu.getDankInventory().getFilterSlotCount(); slot++) {
            int x = leftPos + filterLeftPadding() + (slot % FILTER_COLUMNS) * pitch();
            int y = topPos + menu.getLayout().storageY() + (slot / FILTER_COLUMNS) * pitch();
            ItemStack filterStack = displayedFilterStack(slot);
            if (!filterStack.isEmpty()) {
                graphics.item(filterStack, x, y);
                graphics.fill(x, y, x + 16, y + 16, 0x55000000);
            }
            if (slot == hovered) {
                graphics.outline(x - 1, y - 1, 18, 18, theme.isLegacy() ? 0xFFD8DCE5 : 0xFFFFFFFF);
            }
        }

        super.extractContents(graphics);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        if (modeButton != null) {
            modeButton.setMessage(filterModeLabel());
        }
        graphics.text(font, Component.translatable(isAutoSmeltView() ? "dn.auto_smelt_filter_screen.desc" : "dn.filter_screen.desc"), titleLabelX, titleLabelY, theme.titleColor(), false);
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, theme.titleColor(), false);
        if (!theme.isLegacy()) {
            // Legacy's baked header traces run under this spot; the mode button above already names the mode.
            graphics.text(font, Component.translatable(isAutoSmeltView() ? "dn.auto_smelt_mode_label.desc" : "dn.filter_mode_label.desc"), 118, 6, theme.text(0xFFE8EDF5), false);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        super.extractRenderState(graphics);

        int hovered = getFilterSlotAt(mouseX, mouseY);
        if (hovered >= 0) {
            ItemStack filterStack = displayedFilterStack(hovered);
            if (!filterStack.isEmpty() && minecraft != null) {
                graphics.setTooltipForNextFrame(font, getTooltipFromItem(minecraft, filterStack), filterStack.getTooltipImage(), filterStack, mouseX, mouseY);
            }
        }

        renderEnergyTooltip(graphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_MIDDLE && isWithin(event.x(), event.y(), leftPos, topPos, imageWidth, imageHeight)) {
            return true;
        }

        if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && event.hasShiftDown()) {
            Slot hoveredSlot = findMenuSlot(event.x(), event.y());
            int hoveredMenuIndex = hoveredSlot == null ? -1 : menu.slots.indexOf(hoveredSlot);
            if (hoveredMenuIndex >= menu.getPlayerInventorySlotStartIndex() && hoveredSlot.hasItem()) {
                int filterSlot = isAutoSmeltView()
                        ? menu.addGhostAutoSmeltFilterStack(hoveredSlot.getItem())
                        : menu.addGhostFilterStack(hoveredSlot.getItem());
                if (filterSlot >= 0) {
                    ClientPacketDistributor.sendToServer(new DeepNullPayloads.MenuFilterSlotPayload(filterSlot, hoveredSlot.getItem().copyWithCount(1)));
                    return true;
                }
            }
        }

        int filterSlot = getFilterSlotAt(event.x(), event.y());
        if (filterSlot >= 0) {
            ItemStack carried = menu.getCarried();
            if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT || carried.isEmpty()) {
                setDisplayedFilterStack(filterSlot, ItemStack.EMPTY);
                ClientPacketDistributor.sendToServer(new DeepNullPayloads.MenuFilterSlotPayload(filterSlot, ItemStack.EMPTY));
                return true;
            }
            if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
                ItemStack ghostStack = carried.copyWithCount(1);
                setDisplayedFilterStack(filterSlot, ghostStack);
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
        DeepNullFilterMode next = isAutoSmeltView()
                ? (menu.getAutoSmeltFilterMode() == DeepNullFilterMode.WHITELIST ? DeepNullFilterMode.BLACKLIST : DeepNullFilterMode.WHITELIST)
                : menu.getFilterMode().cycle(true);
        if (isAutoSmeltView()) {
            menu.setAutoSmeltFilterMode(next);
        } else {
            menu.setFilterMode(next);
        }
        ClientPacketDistributor.sendToServer(new DeepNullPayloads.MenuFilterModePayload(next.ordinal()));
    }

    private Component filterModeLabel() {
        return Component.translatable("dn.filter_mode_cycle.desc", displayedFilterMode().displayName());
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

    private DeepNullFilterMode displayedFilterMode() {
        return isAutoSmeltView() ? menu.getAutoSmeltFilterMode() : menu.getFilterMode();
    }

    private ItemStack displayedFilterStack(int slot) {
        return isAutoSmeltView() ? menu.getAutoSmeltFilterStack(slot) : menu.getFilterStack(slot);
    }

    private void setDisplayedFilterStack(int slot, ItemStack stack) {
        if (isAutoSmeltView()) {
            menu.setAutoSmeltFilterStack(slot, stack);
        } else {
            menu.setFilterStack(slot, stack);
        }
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
