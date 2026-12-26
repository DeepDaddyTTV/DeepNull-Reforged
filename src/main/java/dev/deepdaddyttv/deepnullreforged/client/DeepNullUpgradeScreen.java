package dev.deepdaddyttv.deepnullreforged.client;

import net.minecraft.world.item.ItemStack;
import dev.deepdaddyttv.deepnullreforged.item.TooltipWrap;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;

import dev.deepdaddyttv.deepnullreforged.client.theme.NullTheme;
import dev.deepdaddyttv.deepnullreforged.client.theme.ThemeSwitch;
import dev.deepdaddyttv.deepnullreforged.client.theme.ThemedParts;
import net.minecraft.client.renderer.Rect2i;

public class DeepNullUpgradeScreen extends AbstractContainerScreen<DeepNullMenu> {
    private static final Identifier BACKGROUND_TEXTURE = DeepNullReforged.id("textures/gui/deepnull_upgrade.png");
    private static final Identifier ENERGY_BACKGROUND_TEXTURE = DeepNullReforged.id("textures/gui/deepnull_upgrade_energy.png");
    private static final Identifier ENERGY_FILL_TEXTURE = DeepNullReforged.id("textures/gui/deepnull_upgrade_energy_fill.png");
    private static final int ENERGY_LABEL_X = 57;
    private static final int ENERGY_TOOLTIP_WIDTH = 50;

    private final boolean integratedEnergyGui;
    private final Identifier backgroundTexture;
    private final NullTheme theme;
    private Button filterButton;
    private Button autoSmeltButton;
    // The Unlink option opened by right-clicking the Ender Upgrade slot; null when closed.
    private @org.jetbrains.annotations.Nullable Slot unlinkSlot;
    private static final int UNLINK_WIDTH = 44;
    private static final int UNLINK_HEIGHT = 14;

    public DeepNullUpgradeScreen(DeepNullMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, imageWidthFor(menu), menu.getLayout().height(menu.getUpgradeRows()));
        this.theme = ThemeSwitch.themeFor(menu);
        this.integratedEnergyGui = menu.hasEnergyUpgrade() && menu.getTier().supportsEnergyUpgrade();
        this.backgroundTexture = integratedEnergyGui ? ENERGY_BACKGROUND_TEXTURE : BACKGROUND_TEXTURE;
        this.inventoryLabelX = integratedEnergyGui ? ENERGY_LABEL_X : 7;
        this.inventoryLabelY = this.imageHeight - 103;
        this.titleLabelX = 7;
        this.titleLabelY = 6;
    }

    @Override
    protected void init() {
        super.init();

        addRenderableWidget(new ThemedButton(leftPos, topPos - 20, 50, 18, Component.translatable("dn.back.desc"), button ->
                        ClientPacketDistributor.sendToServer(new DeepNullPayloads.OpenMenuViewPayload(DeepNullMenu.ViewMode.MAIN.ordinal())), () -> theme));

        filterButton = addRenderableWidget(new ThemedButton(leftPos + 55, topPos - 20, headerButtonWidth(), 18, Component.translatable("dn.configure_filter.desc"), button ->
                        ClientPacketDistributor.sendToServer(new DeepNullPayloads.OpenMenuViewPayload(DeepNullMenu.ViewMode.FILTER.ordinal())), () -> theme));

        autoSmeltButton = addRenderableWidget(new ThemedButton(leftPos + 55, topPos - 20, headerButtonWidth(), 18, Component.translatable("dn.configure_auto_smelt.desc"), button ->
                        ClientPacketDistributor.sendToServer(new DeepNullPayloads.OpenMenuViewPayload(DeepNullMenu.ViewMode.AUTO_SMELT_FILTER.ordinal())), () -> theme));

        layoutConfigButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        layoutConfigButtons();
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        if (theme.isLegacy()) {
            blitRows(graphics, backgroundTexture, topPos, topPos + imageHeight);
            TitleBarDecoration.coverForTitle(graphics, backgroundTexture, leftPos, topPos,
                    integratedEnergyGui ? TitleBarDecoration.WIDE_X : TitleBarDecoration.STANDARD_X, titleLabelX,
                    font.width(ClientUiText.upgradeScreenTitle(menu.getDankInventory().isFluidOnly())));
            renderEnergyFill(graphics);
        } else {
            theme.panel(graphics, leftPos, topPos, imageWidth, imageHeight);
            ThemedParts.circuitHeader(graphics, theme, leftPos, topPos, imageWidth, leftPos + titleLabelX + font.width(ClientUiText.upgradeScreenTitle(menu.getDankInventory().isFluidOnly())));
            for (Slot slot : menu.slots) {
                theme.slot(graphics, leftPos + slot.x, topPos + slot.y);
            }
            if (integratedEnergyGui) {
                ThemedParts.energyColumn(graphics, theme, menu, energyWellBounds());
            }
        }

        for (int visibleIndex = 0; visibleIndex < menu.getUpgradeSlotCount(); visibleIndex++) {
            Slot upgradeSlot = menu.slots.get(menu.getUpgradeSlotStartIndex() + visibleIndex);
            DeepNullUpgradeType type = menu.getUpgradeTypeAt(visibleIndex);
            if (upgradeSlot.hasItem()) {
                continue;
            }

            if (menu.supportsUpgrade(type)) {
                renderUpgradePreview(graphics, type, upgradeSlot, 0x88000000);
                continue;
            }

            if (!menu.getDankInventory().isFluidOnly()) {
                renderUpgradePreview(graphics, type, upgradeSlot, 0x88441111);
            }
        }

        super.extractContents(graphics);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        graphics.text(font, ClientUiText.upgradeScreenTitle(menu.getDankInventory().isFluidOnly()), titleLabelX, titleLabelY, theme.titleColor(), false);
    }

    private Rect2i energyWellBounds() {
        int top = topPos + menu.getLayout().storageY() - 1;
        int bottom = topPos + menu.getLayout().hotbarY(menu.getUpgradeRows()) + 17;
        if (menu.getLayout().isLegacy()) {
            return new Rect2i(leftPos + 6, top, 48, bottom - top);
        }
        return new Rect2i(leftPos + 8, top, 18, bottom - top);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        super.extractRenderState(graphics);
        renderUnlinkOption(graphics, mouseX, mouseY);
        renderUpgradeTooltip(graphics, mouseX, mouseY);
        renderEnergyTooltip(graphics, mouseX, mouseY);
    }

    private int unlinkX() {
        return unlinkX(leftPos, imageWidth, unlinkSlot.x);
    }

    /** Right of the slot, or left of it when the right side would run past the screen's edge. */
    static int unlinkX(int left, int width, int slotX) {
        int right = left + slotX + 18;
        return right + UNLINK_WIDTH <= left + width - 4 ? right : left + slotX - 2 - UNLINK_WIDTH;
    }

    private int unlinkY() {
        return topPos + unlinkSlot.y + 1;
    }

    private void renderUnlinkOption(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (unlinkSlot == null) {
            return;
        }
        graphics.nextStratum();
        int x = unlinkX();
        int y = unlinkY();
        boolean hovered = isWithin(mouseX, mouseY, x, y, UNLINK_WIDTH, UNLINK_HEIGHT);
        graphics.fill(x, y, x + UNLINK_WIDTH, y + UNLINK_HEIGHT, hovered ? 0xF0503040 : 0xF0201820);
        graphics.outline(x, y, UNLINK_WIDTH, UNLINK_HEIGHT, 0xFFB070FF);
        Component label = Component.translatable("upgrade.ender_upgrade.unlink");
        graphics.text(font, label, x + (UNLINK_WIDTH - font.width(label)) / 2, y + 3, 0xFFFFFFFF, false);
        if (hovered) {
            graphics.setTooltipForNextFrame(font, Component.translatable("upgrade.ender_upgrade.unlink.tooltip"), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (unlinkSlot != null) {
            boolean onOption = isWithin(event.x(), event.y(), unlinkX(), unlinkY(), UNLINK_WIDTH, UNLINK_HEIGHT);
            unlinkSlot = null;
            if (onOption && ClientModEvents.isPrimaryGuiButton(event.button())) {
                ClientPacketDistributor.sendToServer(DeepNullPayloads.MenuEnderUnlinkPayload.INSTANCE);
            }
            return true;
        }
        // Right-clicking the Ender Upgrade slot of a Null on a channel opens the Unlink option.
        if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT && SlotWidgets.slot(getHoveredSlot()) instanceof DeepNullMenu.UpgradeSlot upgradeSlot
                && upgradeSlot.getUpgradeType() == DeepNullUpgradeType.ENDER
                && menu.getCarried().isEmpty()
                && menu.getDankInventory().isOnEnderChannel()) {
            unlinkSlot = upgradeSlot;
            return true;
        }
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        return event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_MIDDLE && isWithin(event.x(), event.y(), leftPos, topPos, imageWidth, imageHeight);
    }

    private void renderUpgradePreview(GuiGraphicsExtractor graphics, DeepNullUpgradeType type, Slot slot, int overlayColor) {
        graphics.blit(GuiPipeline.TEXTURED, themedIcon(iconTexture(type)), leftPos + slot.x, topPos + slot.y, 0.0F, 0.0F, 16, 16, 16, 16);
        graphics.fill(
                leftPos + slot.x,
                topPos + slot.y,
                leftPos + slot.x + 16,
                topPos + slot.y + 16,
                overlayColor
        );
    }

    /** On the dark themes (Legacy aside) the black slot outlines vanish, so they use light copies of the same art. */
    private Identifier themedIcon(Identifier texture) {
        String path = texture.getPath();
        if (!theme.isDark() || theme.isLegacy() || !path.startsWith(PLACEHOLDER_FOLDER)) {
            return texture;
        }
        Identifier light = DeepNullReforged.id(PLACEHOLDER_FOLDER + "light/" + path.substring(PLACEHOLDER_FOLDER.length()));
        return Minecraft.getInstance().getResourceManager().getResource(light).isPresent() ? light : texture;
    }

    private static final String PLACEHOLDER_FOLDER = "textures/gui/widgets/";

    private Identifier iconTexture(DeepNullUpgradeType type) {
        String placeholderName = switch (type) {
            case FILTER -> "filter_upgrade_placeholder";
            case FLUID -> "fluid_upgrade_placeholder";
            case ENERGY -> "energy_upgrade_placeholder";
            case DEEP_ENERGY -> "deep_energy_upgrade_placeholder";
            case AUTO_FEEDING -> "auto_feeding_upgrade_placeholder";
            case AUTO_SMELTING -> "auto_smelting_upgrade_placeholder";
            case BASIC_COMPRESSION -> "basic_compression_upgrade_placeholder";
            case ADVANCED_COMPRESSION -> "advanced_compression_upgrade_placeholder";
            case STONEWORKS -> "stoneworks_upgrade_placeholder";
            case STONE_GENERATOR -> "stone_generator_upgrade_placeholder";
            case OBSIDIAN_GENERATOR -> "obsidian_generator_upgrade_placeholder";
            case SPONGE -> "sponge_upgrade_placeholder";
            case GAS -> "gas_upgrade_placeholder";
            case ENDER -> "ender_upgrade_placeholder";
            case FUZZY -> "fuzzy_upgrade_placeholder";
            case UNLIMITED_WATER, UNLIMITED_LAVA -> "unlimited_upgrade_placeholder";
            case BALLOON -> "balloon_upgrade_placeholder";
        };
        Identifier widgetTexture = DeepNullReforged.id("textures/gui/widgets/" + placeholderName + ".png");
        if (Minecraft.getInstance().getResourceManager().getResource(widgetTexture).isPresent()) {
            return widgetTexture;
        }
        String itemIconName = switch (type) {
            case FILTER -> "filter_upgrade";
            case FLUID -> "fluid_upgrade";
            case ENERGY -> "energy_upgrade";
            case DEEP_ENERGY -> "deep_energy_upgrade";
            case AUTO_FEEDING -> "auto_feeding_upgrade";
            case AUTO_SMELTING -> "auto_smelting_upgrade";
            case BASIC_COMPRESSION -> "basic_compression_upgrade";
            case ADVANCED_COMPRESSION -> "advanced_compression_upgrade";
            case STONEWORKS -> "stoneworks_upgrade";
            case STONE_GENERATOR -> "stone_generator_upgrade";
            case OBSIDIAN_GENERATOR -> "obsidian_generator_upgrade";
            case SPONGE -> "sponge_upgrade";
            case GAS -> "gas_upgrade";
            case ENDER -> "ender_upgrade";
            case FUZZY -> "fuzzy_upgrade";
            case UNLIMITED_WATER -> "unlimited_water_upgrade";
            case UNLIMITED_LAVA -> "unlimited_lava_upgrade";
            case BALLOON -> "balloon_upgrade";
        };
        return DeepNullReforged.id("textures/item/" + itemIconName + ".png");
    }

    private void layoutConfigButtons() {
        if (filterButton == null || autoSmeltButton == null) {
            return;
        }

        boolean hasFilter = menu.hasUpgrade(DeepNullUpgradeType.FILTER);
        boolean hasAutoSmelt = menu.hasUpgrade(DeepNullUpgradeType.AUTO_SMELTING);

        filterButton.setVisible(hasFilter);
        filterButton.active = hasFilter;
        autoSmeltButton.setVisible(hasAutoSmelt);
        autoSmeltButton.active = hasAutoSmelt;

        // Sharing the header row, each button is half as wide: "Configure Auto-Smelt" no longer fits, so both
        // show a short label and keep the full one as a tooltip.
        boolean shared = hasFilter && hasAutoSmelt;
        setConfigLabel(filterButton, "dn.configure_filter.desc", "dn.configure_filter.short", shared);
        setConfigLabel(autoSmeltButton, "dn.configure_auto_smelt.desc", "dn.configure_auto_smelt.short", shared);

        if (shared) {
            int half = (headerButtonWidth() - 4) / 2;
            filterButton.setPosition(leftPos + 55, topPos - 20);
            filterButton.setWidth(half);
            autoSmeltButton.setPosition(leftPos + 59 + half, topPos - 20);
            autoSmeltButton.setWidth(half);
            return;
        }

        if (hasFilter) {
            filterButton.setPosition(leftPos + 55, topPos - 20);
            filterButton.setWidth(headerButtonWidth());
        }

        if (hasAutoSmelt) {
            autoSmeltButton.setPosition(leftPos + 55, topPos - 20);
            autoSmeltButton.setWidth(headerButtonWidth());
        }
    }

    private static void setConfigLabel(net.minecraft.client.gui.components.Button button, String fullKey, String shortKey, boolean shared) {
        Component full = Component.translatable(fullKey);
        Component label = shared ? Component.translatable(shortKey) : full;
        if (label.equals(button.getMessage())) {
            return;
        }
        button.setMessage(label);
        button.setTooltip(shared ? net.minecraft.client.gui.components.Tooltip.create(full) : null);
    }

    @Override
    protected void updateSlotWidgets() {
        List<SlotWidget> widgets = new ArrayList<>();
        SlotWidget.TooltipProvider tooltips = SlotWidget.defaultTooltip(minecraft);
        for (Slot slot : menu.slots) {
            widgets.add(new SlotWidget(slot, minecraft, imageWidth, leftPos, topPos,
                    (filled, stack) -> isCutOffEnderSlot(filled) ? cutOffTooltip(stack) : tooltips.forFilledSlot(filled, stack)));
        }
        setSlotWidgets(widgets);
    }

    private boolean isCutOffEnderSlot(Slot slot) {
        return slot instanceof DeepNullMenu.UpgradeSlot upgrade && upgrade.getUpgradeType() == DeepNullUpgradeType.ENDER
                && menu.getDankInventory().isEnderCutOff();
    }

    /** Says on the installed Ender Upgrade why its storage doesn't show. */
    private Tooltip cutOffTooltip(ItemStack stack) {
        List<Component> tooltip = new ArrayList<>(getTooltipFromItem(minecraft, stack));
        for (String line : TooltipWrap.wrapWords(Component.translatable("upgrade.ender_upgrade.not_shared.desc").getString(), TooltipWrap.WIDTH)) {
            tooltip.add(Component.literal(line).withStyle(ChatFormatting.GOLD));
        }
        return Tooltip.createForItem(tooltip, stack);
    }

    private void renderUpgradeTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Slot hovered = SlotWidgets.slot(getHoveredSlot());
        if (!(hovered instanceof DeepNullMenu.UpgradeSlot) || hovered.hasItem()) {
            return;
        }

        DeepNullUpgradeType type = ((DeepNullMenu.UpgradeSlot) hovered).getUpgradeType();
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(Component.translatable("item." + DeepNullReforged.MODID + "." + type.itemId()));
        tooltip.add(Component.translatable("upgrade." + type.itemId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(ClientUiText.upgradeKindText(menu.getDankInventory().isFluidOnly(), type).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("upgrade." + type.itemId() + ".tiers", ClientUiText.supportedTierText(type)).withStyle(ChatFormatting.DARK_GRAY));
        if (!menu.supportsUpgrade(type)) {
            tooltip.add(Component.translatable("dn.upgrade_unavailable.desc").withStyle(ChatFormatting.RED));
        } else if (DisabledItems.isDisabled(type)) {
            tooltip.add(Component.translatable("dn.item_disabled.upgrade.desc").withStyle(ChatFormatting.RED));
        }
        // Wrapped to a fixed width: unwrapped, the description ran off the window at GUI scales 2 and 3.
        List<net.minecraft.util.FormattedCharSequence> lines = new ArrayList<>();
        for (Component line : tooltip) {
            lines.addAll(font.split(line, UPGRADE_TOOLTIP_WIDTH));
        }
        graphics.setTooltipForNextFrame(font, lines, mouseX, mouseY);
    }

    private static final int UPGRADE_TOOLTIP_WIDTH = 200;

    private void renderEnergyFill(GuiGraphicsExtractor graphics) {
        if (!integratedEnergyGui || menu.getDisplayedEnergyCapacity() <= 0 || menu.getDisplayedEnergyStored() <= 0) {
            return;
        }
        int fillHeight = Math.max(1, Math.round(imageHeight * Math.min(1.0F, menu.getDisplayedEnergyStored() / (float) menu.getDisplayedEnergyCapacity())));
        int drawY = topPos + (imageHeight - fillHeight);
        blitRows(graphics, ENERGY_FILL_TEXTURE, drawY, topPos + imageHeight);
    }

    /**
     * Draws a one-row legacy texture at this screen's height: the upgrade row is repeated once per extra row, and
     * everything below it moves down. Only the part between {@code fromY} and {@code toY} (screen coordinates) is drawn.
     */
    private void blitRows(GuiGraphicsExtractor graphics, Identifier texture, int fromY, int toY) {
        int pitch = menu.getLayout().pitch();
        int rowTop = menu.getLayout().storageY() - 1;
        int split = rowTop + pitch;
        int extra = (menu.getUpgradeRows() - 1) * pitch;
        // Above and including the first row.
        blitSlice(graphics, texture, 0, 0, split, fromY, toY);
        // Repeated rows.
        // Left of the slots (the energy column's frame) repeats a plain stretch from below the first row, so the
        // column's top edge isn't copied into the middle of it.
        int slotsLeft = menu.getLayout().storageX(integratedEnergyGui) - 2;
        for (int row = 1; row < menu.getUpgradeRows(); row++) {
            int destY = split + (row - 1) * pitch;
            blitSlice(graphics, texture, slotsLeft, imageWidth - slotsLeft, destY, rowTop, pitch, fromY, toY);
            blitSlice(graphics, texture, 0, slotsLeft, destY, split + 2, pitch, fromY, toY);
        }
        // The rest, moved down.
        blitSlice(graphics, texture, split + extra, split, imageHeight - extra - split, fromY, toY);
    }

    private void blitSlice(GuiGraphicsExtractor graphics, Identifier texture, int destY, int sourceY, int height, int fromY, int toY) {
        blitSlice(graphics, texture, 0, imageWidth, destY, sourceY, height, fromY, toY);
    }

    private void blitSlice(GuiGraphicsExtractor graphics, Identifier texture, int x, int width, int destY, int sourceY, int height,
            int fromY, int toY) {
        int top = Math.max(topPos + destY, fromY);
        int bottom = Math.min(topPos + destY + height, toY);
        if (bottom <= top || width <= 0) {
            return;
        }
        int offset = top - (topPos + destY);
        graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, texture, leftPos + x, top, (float) x, sourceY + offset, width, bottom - top, 256, 256);
    }

    private void renderEnergyTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (!integratedEnergyGui) {
            return;
        }
        int x = leftPos;
        int y = topPos;
        if (!theme.isLegacy()) {
            Rect2i well = energyWellBounds();
            if (!isWithin(mouseX, mouseY, well.getX(), well.getY(), well.getWidth(), well.getHeight())) {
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

    private static boolean isWithin(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private static int imageWidthFor(DeepNullMenu menu) {
        return menu.getLayout().width(menu.hasEnergyUpgrade() && menu.getTier().supportsEnergyUpgrade());
    }

    /** Width of the buttons above the screen beside Back: the legacy width, or the panel's width in the vanilla themes. */
    private int headerButtonWidth() {
        return ThemeSwitch.themeFor(menu.getLayout()).isLegacy() ? 146 : imageWidth - 56;
    }
}
