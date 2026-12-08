package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.compat.Components;

import dev.deepdaddyttv.deepnullreforged.client.compat.Widgets;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import net.minecraft.client.Minecraft;
import dev.deepdaddyttv.deepnullreforged.client.compat.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.PacketDistributor;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DeepNullUpgradeScreen extends AbstractContainerScreen<DeepNullMenu> {
    private static final int TOOLTIP_WRAP_WIDTH = 200;
    private static final ResourceLocation BACKGROUND_TEXTURE = DeepNullReforged.id("textures/gui/deepnull_upgrade.png");
    private static final ResourceLocation ENERGY_BACKGROUND_TEXTURE = DeepNullReforged.id("textures/gui/deepnull_upgrade_energy.png");
    private static final ResourceLocation ENERGY_FILL_TEXTURE = DeepNullReforged.id("textures/gui/deepnull_upgrade_energy_fill.png");
    private static final int BASE_IMAGE_WIDTH = 202;
    private static final int ENERGY_IMAGE_WIDTH = 252;
    private static final int ENERGY_LABEL_X = 57;
    private static final int ENERGY_TOOLTIP_WIDTH = 50;

    private final Inventory playerInventory;
    private final boolean integratedEnergyGui;
    private final ResourceLocation backgroundTexture;
    private Button filterButton;
    private Button autoSmeltButton;
    // The Unlink option opened by right-clicking the Ender Upgrade slot; null when closed.
    private @org.jetbrains.annotations.Nullable Slot unlinkSlot;
    private static final int UNLINK_WIDTH = 44;
    private static final int UNLINK_HEIGHT = 14;

    public DeepNullUpgradeScreen(DeepNullMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.playerInventory = playerInventory;
        this.integratedEnergyGui = menu.hasEnergyUpgrade() && menu.getTier().supportsEnergyUpgrade();
        this.backgroundTexture = integratedEnergyGui ? ENERGY_BACKGROUND_TEXTURE : BACKGROUND_TEXTURE;
        this.imageWidth = integratedEnergyGui ? ENERGY_IMAGE_WIDTH : BASE_IMAGE_WIDTH;
        this.imageHeight = 141;
        this.inventoryLabelX = integratedEnergyGui ? ENERGY_LABEL_X : 7;
        this.inventoryLabelY = this.imageHeight - 103;
        this.titleLabelX = 7;
        this.titleLabelY = 6;
    }

    @Override
    protected void init() {
        super.init();

        addRenderableWidget(Widgets.button(Components.translatable("dn.back.desc"), button ->
                        PacketDistributor.sendToServer(new DeepNullPayloads.OpenMenuViewPayload(DeepNullMenu.ViewMode.MAIN.ordinal())))
                .bounds(leftPos, topPos - 20, 50, 18)
                .build());

        filterButton = Widgets.button(Components.translatable("dn.configure_filter.desc"), button ->
                        PacketDistributor.sendToServer(new DeepNullPayloads.OpenMenuViewPayload(DeepNullMenu.ViewMode.FILTER.ordinal())))
                .bounds(leftPos + 55, topPos - 20, 146, 18)
                .build();
        addRenderableWidget(filterButton);

        autoSmeltButton = Widgets.button(Components.translatable("dn.configure_auto_smelt.desc"), button ->
                        PacketDistributor.sendToServer(new DeepNullPayloads.OpenMenuViewPayload(DeepNullMenu.ViewMode.AUTO_SMELT_FILTER.ordinal())))
                .bounds(leftPos + 55, topPos - 20, 146, 18)
                .build();
        addRenderableWidget(autoSmeltButton);
        layoutConfigButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (filterButton != null) {
            layoutConfigButtons();
        }
    }

    @Override
    protected void renderBg(PoseStack poseStack, float partialTick, int mouseX, int mouseY) {
        GuiGraphics guiGraphics = GuiGraphics.of(poseStack);
        guiGraphics.blit(backgroundTexture, leftPos, topPos, 0.0F, 0.0F, imageWidth, imageHeight, 256, 256);
        TitleBarDecoration.coverForTitle(guiGraphics, backgroundTexture, leftPos, topPos,
                integratedEnergyGui ? TitleBarDecoration.WIDE_X : TitleBarDecoration.STANDARD_X, titleLabelX,
                font.width(ClientUiText.upgradeScreenTitle(menu.getDankInventory().isFluidOnly())));
        renderEnergyFill(guiGraphics);
        boolean fluidOnly = menu.getDankInventory().isFluidOnly();
        for (int slot = 0; slot < menu.getUpgradeSlotCount(); slot++) {
            DeepNullUpgradeType type = menu.getUpgradeTypeAt(slot);
            if (menu.supportsUpgrade(type)) {
                Slot upgradeSlot = menu.slots.get(menu.getUpgradeSlotStartIndex() + slot);
                renderUpgradePreview(guiGraphics, type, upgradeSlot);
                continue;
            }
            if (fluidOnly) {
                continue;
            }
            Slot upgradeSlot = menu.slots.get(menu.getUpgradeSlotStartIndex() + slot);
            renderUpgradePreview(guiGraphics, type, upgradeSlot);
            guiGraphics.fill(leftPos + upgradeSlot.x, topPos + upgradeSlot.y, leftPos + upgradeSlot.x + 16, topPos + upgradeSlot.y + 16, 0x88441111);
        }
    }

    @Override
    protected void renderLabels(PoseStack poseStack, int mouseX, int mouseY) {
        GuiGraphics guiGraphics = GuiGraphics.of(poseStack);
        Component screenTitle = ClientUiText.upgradeScreenTitle(menu.getDankInventory().isFluidOnly());
        guiGraphics.drawString(font, screenTitle, titleLabelX, titleLabelY, 0xFFFFFFFF, false);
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

    private void renderUnlinkOption(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (unlinkSlot == null) {
            return;
        }
        int x = unlinkX();
        int y = unlinkY();
        boolean hovered = isWithin(mouseX, mouseY, x, y, UNLINK_WIDTH, UNLINK_HEIGHT);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0.0F, 0.0F, 400.0F);
        guiGraphics.fill(x, y, x + UNLINK_WIDTH, y + UNLINK_HEIGHT, hovered ? 0xF0503040 : 0xF0201820);
        guiGraphics.renderOutline(x, y, UNLINK_WIDTH, UNLINK_HEIGHT, 0xFFB070FF);
        Component label = Components.translatable("upgrade.ender_upgrade.unlink");
        guiGraphics.drawString(font, label, x + (UNLINK_WIDTH - font.width(label)) / 2, y + 3, 0xFFFFFFFF, false);
        guiGraphics.pose().popPose();
        if (hovered) {
            guiGraphics.renderTooltip(font, Components.translatable("upgrade.ender_upgrade.unlink.tooltip"), mouseX, mouseY);
        }
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        GuiGraphics guiGraphics = GuiGraphics.of(poseStack);
        renderBackground(guiGraphics.pose());
        super.render(guiGraphics.pose(), mouseX, mouseY, partialTick);
        renderTooltip(guiGraphics.pose(), mouseX, mouseY);
        renderUnlinkOption(guiGraphics, mouseX, mouseY);
        renderUpgradeTooltip(guiGraphics, mouseX, mouseY);
        renderEnergyTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (unlinkSlot != null) {
            boolean onOption = isWithin(mouseX, mouseY, unlinkX(), unlinkY(), UNLINK_WIDTH, UNLINK_HEIGHT);
            unlinkSlot = null;
            if (onOption && ClientModEvents.isPrimaryGuiButton(button)) {
                PacketDistributor.sendToServer(DeepNullPayloads.MenuEnderUnlinkPayload.INSTANCE);
            }
            return true;
        }
        // Right-clicking the Ender Upgrade slot of a Null on a channel opens the Unlink option.
        if (button == 1 && hoveredSlot instanceof DeepNullMenu.UpgradeSlot upgradeSlot
                && upgradeSlot.getUpgradeType() == DeepNullUpgradeType.ENDER
                && menu.getCarried().isEmpty()
                && menu.getDankInventory().isOnEnderChannel()) {
            unlinkSlot = upgradeSlot;
            return true;
        }
        if (button == 2 && isWithin(mouseX, mouseY, leftPos, topPos, imageWidth, imageHeight)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void renderUpgradePreview(GuiGraphics guiGraphics, DeepNullUpgradeType type, Slot slot) {
        if (slot.hasItem()) {
            return;
        }

        guiGraphics.blit(iconTexture(type), leftPos + slot.x, topPos + slot.y, 0.0F, 0.0F, 16, 16, 16, 16);
        guiGraphics.fill(
                leftPos + slot.x,
                topPos + slot.y,
                leftPos + slot.x + 16,
                topPos + slot.y + 16,
                menu.supportsUpgrade(type) ? 0x88000000 : 0xAA220000
        );
    }

    private ResourceLocation iconTexture(DeepNullUpgradeType type) {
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
        };
        ResourceLocation widgetTexture = DeepNullReforged.id("textures/gui/widgets/" + placeholderName + ".png");
        if (Minecraft.getInstance().getResourceManager().hasResource(widgetTexture)) {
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
        };
        if (itemIconName != null) {
            return DeepNullReforged.id("textures/item/" + itemIconName + ".png");
        }
        return DeepNullReforged.id("textures/item/filter_upgrade.png");
    }

    private void layoutConfigButtons() {
        if (filterButton == null || autoSmeltButton == null) {
            return;
        }

        boolean hasFilter = menu.hasUpgrade(DeepNullUpgradeType.FILTER);
        boolean hasAutoSmelt = menu.hasUpgrade(DeepNullUpgradeType.AUTO_SMELTING);

        filterButton.visible = hasFilter;
        filterButton.active = hasFilter;
        autoSmeltButton.visible = hasAutoSmelt;
        autoSmeltButton.active = hasAutoSmelt;

        if (hasFilter && hasAutoSmelt) {
            Widgets.setPosition(filterButton, leftPos + 55, topPos - 20);
            filterButton.setWidth(71);
            Widgets.setPosition(autoSmeltButton, leftPos + 130, topPos - 20);
            autoSmeltButton.setWidth(71);
            return;
        }

        if (hasFilter) {
            Widgets.setPosition(filterButton, leftPos + 55, topPos - 20);
            filterButton.setWidth(146);
        }

        if (hasAutoSmelt) {
            Widgets.setPosition(autoSmeltButton, leftPos + 55, topPos - 20);
            autoSmeltButton.setWidth(146);
        }
    }

    private void renderUpgradeTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        Slot hovered = hoveredSlot;
        if (!(hovered instanceof DeepNullMenu.UpgradeSlot) || hovered.hasItem()) {
            return;
        }

        DeepNullUpgradeType type = ((DeepNullMenu.UpgradeSlot) hovered).getUpgradeType();
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(Components.translatable("item." + DeepNullReforged.MODID + "." + type.itemId()));
        tooltip.add(Components.translatable("upgrade." + type.itemId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(ClientUiText.upgradeKindText(menu.getDankInventory().isFluidOnly(), type).withStyle(ChatFormatting.GRAY));
        tooltip.add(Components.translatable("upgrade." + type.itemId() + ".tiers", ClientUiText.supportedTierText(type)).withStyle(ChatFormatting.DARK_GRAY));
        if (!menu.supportsUpgrade(type)) {
            tooltip.add(Components.translatable("dn.upgrade_unavailable.desc").withStyle(ChatFormatting.RED));
        }
        // Wrap long descriptions so the hint stays on screen at large GUI scales.
        int maxWidth = Math.max(100, Math.min(TOOLTIP_WRAP_WIDTH, Math.max(mouseX, width - mouseX) - 24));
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (Component line : tooltip) {
            lines.addAll(font.split(line, maxWidth));
        }
        guiGraphics.renderTooltip(font, lines, mouseX, mouseY);
    }

    private void renderEnergyFill(GuiGraphics guiGraphics) {
        if (!integratedEnergyGui || menu.getDisplayedEnergyCapacity() <= 0 || menu.getDisplayedEnergyStored() <= 0) {
            return;
        }
        int fillHeight = Math.max(1, Math.round(imageHeight * Math.min(1.0F, menu.getDisplayedEnergyStored() / (float) menu.getDisplayedEnergyCapacity())));
        int drawY = topPos + (imageHeight - fillHeight);
        int sourceY = imageHeight - fillHeight;
        guiGraphics.blit(ENERGY_FILL_TEXTURE, leftPos, drawY, 0.0F, sourceY, imageWidth, fillHeight, 256, 256);
    }

    private void renderEnergyTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        if (!integratedEnergyGui) {
            return;
        }
        int x = leftPos;
        int y = topPos;
        if (mouseX < x || mouseX >= x + ENERGY_TOOLTIP_WIDTH || mouseY < y || mouseY >= y + imageHeight) {
            return;
        }
        guiGraphics.renderTooltip(
                font,
                List.of(
                        Components.translatable("dn.energy.desc"),
                        Components.literal(menu.getDisplayedEnergyStored() + " / " + menu.getDisplayedEnergyCapacity() + " FE")
                ),
                Optional.empty(),
                mouseX,
                mouseY
        );
    }

    private static boolean isWithin(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}
