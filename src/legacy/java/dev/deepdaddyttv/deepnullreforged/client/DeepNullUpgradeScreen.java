package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.matrix.MatrixStack;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullUpgradeMenu;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.network.OpenMenuViewPacket;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.IFormattableTextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Slot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The main line's Upgrades screen: one slot per upgrade the Null's tier accepts, with previews of empty ones. */
public class DeepNullUpgradeScreen extends ContainerScreen<DeepNullUpgradeMenu> {
    private static final ResourceLocation BACKGROUND_TEXTURE = DeepNullReforged.id("textures/gui/deepnull_upgrade.png");
    private static final ResourceLocation ENERGY_BACKGROUND_TEXTURE = DeepNullReforged.id("textures/gui/deepnull_upgrade_energy.png");
    private static final ResourceLocation ENERGY_FILL_TEXTURE = DeepNullReforged.id("textures/gui/deepnull_upgrade_energy_fill.png");
    private static final int BASE_IMAGE_WIDTH = 202;
    private static final int ENERGY_IMAGE_WIDTH = 252;
    private static final int IMAGE_HEIGHT = 141;
    private static final int ENERGY_LABEL_X = 57;
    private static final int ENERGY_TOOLTIP_WIDTH = 50;

    private final boolean integratedEnergyGui;
    private final ResourceLocation backgroundTexture;

    public DeepNullUpgradeScreen(DeepNullUpgradeMenu menu, PlayerInventory inventory, ITextComponent title) {
        super(menu, inventory, title);
        this.integratedEnergyGui = menu.usesEnergyLayout();
        this.backgroundTexture = integratedEnergyGui ? ENERGY_BACKGROUND_TEXTURE : BACKGROUND_TEXTURE;
        this.imageWidth = integratedEnergyGui ? ENERGY_IMAGE_WIDTH : BASE_IMAGE_WIDTH;
        this.imageHeight = IMAGE_HEIGHT;
        this.inventoryLabelX = integratedEnergyGui ? ENERGY_LABEL_X : 7;
        this.inventoryLabelY = this.imageHeight - 103;
        this.titleLabelX = 7;
        this.titleLabelY = 6;
    }

    @Override
    protected void init() {
        super.init();
        addButton(new Button(leftPos, topPos - 20, 50, 18, new TranslationTextComponent("dn.back.desc"), button -> {
            if (minecraft.player.inventory.getCarried().isEmpty()) {
                DeepNullNetwork.CHANNEL.sendToServer(new OpenMenuViewPacket(OpenMenuViewPacket.MAIN));
            }
        }));
        // Configure buttons for an installed Filter or Auto-Smelting Upgrade (main line).
        filterButton = addButton(new Button(leftPos + 55, topPos - 20, 146, 18, new TranslationTextComponent("dn.configure_filter.desc"), button -> {
            if (minecraft.player.inventory.getCarried().isEmpty()) {
                DeepNullNetwork.CHANNEL.sendToServer(new OpenMenuViewPacket(OpenMenuViewPacket.FILTER));
            }
        }));
        autoSmeltButton = addButton(new Button(leftPos + 55, topPos - 20, 146, 18, new TranslationTextComponent("dn.configure_auto_smelt.desc"), button -> {
            if (minecraft.player.inventory.getCarried().isEmpty()) {
                DeepNullNetwork.CHANNEL.sendToServer(new OpenMenuViewPacket(OpenMenuViewPacket.AUTO_SMELT_FILTER));
            }
        }));
        layoutConfigButtons();
    }

    private Button filterButton;
    private Button autoSmeltButton;

    @Override
    public void tick() {
        super.tick();
        layoutConfigButtons();
    }

    private void layoutConfigButtons() {
        if (filterButton == null || autoSmeltButton == null) return;
        boolean filter = !menu.isFluidOnly() && menu.hasUpgrade(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType.FILTER);
        boolean autoSmelt = !menu.isFluidOnly() && menu.hasUpgrade(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType.AUTO_SMELTING);
        filterButton.visible = filterButton.active = filter;
        autoSmeltButton.visible = autoSmeltButton.active = autoSmelt;
        if (filter && autoSmelt) {
            filterButton.x = leftPos + 55;
            filterButton.setWidth(71);
            autoSmeltButton.x = leftPos + 130;
            autoSmeltButton.setWidth(71);
        } else {
            filterButton.x = autoSmeltButton.x = leftPos + 55;
            filterButton.setWidth(146);
            autoSmeltButton.setWidth(146);
        }
    }

    private ITextComponent screenTitle() {
        return new TranslationTextComponent(menu.isFluidOnly() ? "dn.dampnull_upgrades_screen.desc" : "dn.upgrades_screen.desc");
    }

    // The Unlink option opened by right-clicking the Ender Upgrade slot; null when closed (main line).
    private Slot unlinkSlot;
    private static final int UNLINK_WIDTH = 44;
    private static final int UNLINK_HEIGHT = 14;

    @Override
    public void render(MatrixStack matrix, int mouseX, int mouseY, float partialTicks) {
        renderBackground(matrix);
        super.render(matrix, mouseX, mouseY, partialTicks);
        if (unlinkSlot != null) {
            renderUnlinkOption(matrix, mouseX, mouseY);
            return;
        }
        if (!renderUpgradeTooltip(matrix, mouseX, mouseY) && !renderEnergyTooltip(matrix, mouseX, mouseY)) {
            renderTooltip(matrix, mouseX, mouseY);
        }
    }

    private int unlinkX() {
        return leftPos + unlinkSlot.x + 18;
    }

    private int unlinkY() {
        return topPos + unlinkSlot.y + 1;
    }

    private boolean onUnlinkOption(double mouseX, double mouseY) {
        return mouseX >= unlinkX() && mouseX < unlinkX() + UNLINK_WIDTH && mouseY >= unlinkY() && mouseY < unlinkY() + UNLINK_HEIGHT;
    }

    private void renderUnlinkOption(MatrixStack matrix, int mouseX, int mouseY) {
        int x = unlinkX();
        int y = unlinkY();
        boolean hovered = onUnlinkOption(mouseX, mouseY);
        matrix.pushPose();
        matrix.translate(0.0D, 0.0D, 400.0D);
        fill(matrix, x, y, x + UNLINK_WIDTH, y + UNLINK_HEIGHT, hovered ? 0xF0503040 : 0xF0201820);
        fill(matrix, x, y, x + UNLINK_WIDTH, y + 1, 0xFFB070FF);
        fill(matrix, x, y + UNLINK_HEIGHT - 1, x + UNLINK_WIDTH, y + UNLINK_HEIGHT, 0xFFB070FF);
        fill(matrix, x, y, x + 1, y + UNLINK_HEIGHT, 0xFFB070FF);
        fill(matrix, x + UNLINK_WIDTH - 1, y, x + UNLINK_WIDTH, y + UNLINK_HEIGHT, 0xFFB070FF);
        ITextComponent label = new TranslationTextComponent("upgrade.ender_upgrade.unlink");
        font.draw(matrix, label, x + (UNLINK_WIDTH - font.width(label)) / 2.0F, y + 3, 0xFFFFFF);
        matrix.popPose();
        if (hovered) renderTooltip(matrix, new TranslationTextComponent("upgrade.ender_upgrade.unlink.tooltip"), mouseX, mouseY);
    }

    @Override
    protected void renderBg(MatrixStack matrix, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        minecraft.getTextureManager().bind(backgroundTexture);
        blit(matrix, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        TitleBarDecoration.coverForTitle(matrix, backgroundTexture, leftPos, topPos,
                integratedEnergyGui ? TitleBarDecoration.WIDE_X : TitleBarDecoration.STANDARD_X, titleLabelX, font.width(screenTitle()));
        renderEnergyFill(matrix);

        for (int index = 0; index < menu.getUpgradeSlotCount(); index++) {
            Slot slot = menu.slots.get(index);
            if (slot.hasItem()) continue;
            DeepNullUpgradeType type = menu.getUpgradeTypeAt(index);
            if (menu.supportsUpgrade(type)) {
                renderUpgradePreview(matrix, type, slot, 0x88000000);
            } else if (!menu.isFluidOnly()) {
                renderUpgradePreview(matrix, type, slot, 0x88441111);
            }
        }
    }

    @Override
    protected void renderLabels(MatrixStack matrix, int mouseX, int mouseY) {
        font.draw(matrix, screenTitle(), titleLabelX, titleLabelY, 0xFFFFFF);
    }

    private void renderUpgradePreview(MatrixStack matrix, DeepNullUpgradeType type, Slot slot, int overlayColor) {
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        minecraft.getTextureManager().bind(iconTexture(type));
        blit(matrix, leftPos + slot.x, topPos + slot.y, 0.0F, 0.0F, 16, 16, 16, 16);
        fill(matrix, leftPos + slot.x, topPos + slot.y, leftPos + slot.x + 16, topPos + slot.y + 16, overlayColor);
    }

    private ResourceLocation iconTexture(DeepNullUpgradeType type) {
        ResourceLocation placeholder = DeepNullReforged.id("textures/gui/widgets/" + type.itemId() + "_placeholder.png");
        if (minecraft.getResourceManager().hasResource(placeholder)) return placeholder;
        return DeepNullReforged.id("textures/item/" + type.itemId() + ".png");
    }

    private boolean renderUpgradeTooltip(MatrixStack matrix, int mouseX, int mouseY) {
        Slot hovered = hoveredSlot;
        if (!(hovered instanceof DeepNullUpgradeMenu.UpgradeSlot) || hovered.hasItem()
                || !minecraft.player.inventory.getCarried().isEmpty()) {
            return false;
        }
        DeepNullUpgradeType type = ((DeepNullUpgradeMenu.UpgradeSlot) hovered).getUpgradeType();
        List<ITextComponent> tooltip = new ArrayList<ITextComponent>();
        tooltip.add(new TranslationTextComponent("item." + DeepNullReforged.MODID + "." + type.itemId()));
        tooltip.add(new TranslationTextComponent("upgrade." + type.itemId() + ".desc").withStyle(TextFormatting.GRAY));
        tooltip.add(upgradeKindText(menu.isFluidOnly(), type).withStyle(TextFormatting.GRAY));
        tooltip.add(new TranslationTextComponent("upgrade." + type.itemId() + ".tiers", supportedTierText(type)).withStyle(TextFormatting.DARK_GRAY));
        if (!menu.supportsUpgrade(type)) {
            tooltip.add(new TranslationTextComponent("dn.upgrade_unavailable.desc").withStyle(TextFormatting.RED));
        }
        renderComponentTooltip(matrix, TooltipWrap.wrap(tooltip), mouseX, mouseY);
        return true;
    }

    static IFormattableTextComponent upgradeKindText(boolean fluidOnly, DeepNullUpgradeType type) {
        if (fluidOnly) {
            return new TranslationTextComponent(type == DeepNullUpgradeType.ENDER ? "upgrade.kind.anynull" : "upgrade.kind.dampnull");
        }
        switch (type) {
            case STONE_GENERATOR:
            case OBSIDIAN_GENERATOR:
            case SPONGE:
            case GAS:
                return new TranslationTextComponent("upgrade.kind.dampnull");
            case ENDER:
                return new TranslationTextComponent("upgrade.kind.anynull");
            default:
                return new TranslationTextComponent("upgrade.kind.deepnull");
        }
    }

    static ITextComponent supportedTierText(DeepNullUpgradeType type) {
        switch (type) {
            case FILTER: return new TranslationTextComponent("upgrade.tiers.iron_plus");
            case ENERGY: return new TranslationTextComponent("upgrade.tiers.diamond_plus");
            case DEEP_ENERGY: return new TranslationTextComponent("upgrade.tiers.emerald_only");
            default: return new TranslationTextComponent("upgrade.tiers.every_tier");
        }
    }

    private void renderEnergyFill(MatrixStack matrix) {
        int capacity = menu.getEnergyCapacity();
        int stored = menu.getEnergyStored();
        if (!integratedEnergyGui || capacity <= 0 || stored <= 0) return;
        int fillHeight = Math.max(1, Math.round(imageHeight * Math.min(1.0F, stored / (float) capacity)));
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        minecraft.getTextureManager().bind(ENERGY_FILL_TEXTURE);
        blit(matrix, leftPos, topPos + imageHeight - fillHeight, 0, imageHeight - fillHeight, imageWidth, fillHeight);
    }

    private boolean renderEnergyTooltip(MatrixStack matrix, int mouseX, int mouseY) {
        if (!integratedEnergyGui || mouseX < leftPos || mouseX >= leftPos + ENERGY_TOOLTIP_WIDTH
                || mouseY < topPos || mouseY >= topPos + imageHeight) {
            return false;
        }
        renderComponentTooltip(matrix, Arrays.<ITextComponent>asList(
                new TranslationTextComponent("dn.energy.desc").withStyle(TextFormatting.AQUA),
                new StringTextComponent(menu.getEnergyStored() + " / " + menu.getEnergyCapacity() + " FE").withStyle(TextFormatting.GRAY)
        ), mouseX, mouseY);
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (unlinkSlot != null) {
            boolean onOption = onUnlinkOption(mouseX, mouseY);
            unlinkSlot = null;
            if (onOption && button == 0) DeepNullNetwork.CHANNEL.sendToServer(new dev.deepdaddyttv.deepnullreforged.network.EnderUnlinkPacket());
            return true;
        }
        // Right-clicking the Ender Upgrade slot of a Null on a channel opens the Unlink option.
        if (button == 1 && hoveredSlot instanceof DeepNullUpgradeMenu.UpgradeSlot
                && ((DeepNullUpgradeMenu.UpgradeSlot) hoveredSlot).getUpgradeType() == DeepNullUpgradeType.ENDER
                && minecraft.player.inventory.getCarried().isEmpty()
                && menu.isOnEnderChannel()) {
            unlinkSlot = hoveredSlot;
            return true;
        }
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        return button == 2 && mouseX >= leftPos && mouseX < leftPos + imageWidth && mouseY >= topPos && mouseY < topPos + imageHeight;
    }
}
