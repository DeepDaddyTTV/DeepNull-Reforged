package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullLayout;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.network.SelectSlotPacket;
import dev.deepdaddyttv.deepnullreforged.network.OpenMenuViewPacket;
import net.minecraft.util.Hand;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.network.MenuSlotActionPacket;
import net.minecraft.client.util.InputMappings;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.IFormattableTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class DeepNullScreen extends ContainerScreen<DeepNullMenu> {
    private static final ResourceLocation UPGRADE_BUTTON_TEXTURE = DeepNullReforged.id("textures/gui/widgets/deepnull_upgrade_button.png");
    private static final int TAB_BUTTON_U = 98;
    private static final int UPGRADE_BUTTON_V = 37;
    private static final int UPGRADE_BUTTON_Y = 80;
    private static final int TAB_BUTTON_WIDTH = 13;
    private static final int TAB_BUTTON_HEIGHT = 19;
    private final ResourceLocation texture;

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
    public void render(MatrixStack matrix, int mouseX, int mouseY, float partialTicks) {
        renderBackground(matrix);
        super.render(matrix, mouseX, mouseY, partialTicks);
        renderTooltip(matrix, mouseX, mouseY);
    }

    @Override
    protected void renderBg(MatrixStack matrix, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        minecraft.getTextureManager().bind(texture);
        blit(matrix, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        TitleBarDecoration.coverForTitle(matrix, texture, leftPos, topPos, TitleBarDecoration.STANDARD_X, titleLabelX, font.width(title));
        // The Upgrades tab on the right edge (main line).
        minecraft.getTextureManager().bind(UPGRADE_BUTTON_TEXTURE);
        blit(matrix, upgradeButtonX(), topPos + UPGRADE_BUTTON_Y, TAB_BUTTON_U, UPGRADE_BUTTON_V, TAB_BUTTON_WIDTH, TAB_BUTTON_HEIGHT);
    }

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
        return super.hasClickedOutside(mouseX, mouseY, left, top, button) && !isOverUpgradeButton(mouseX, mouseY);
    }

    @Override
    protected void renderLabels(MatrixStack matrix, int mouseX, int mouseY) {
        // Main-line screens draw both labels in white over the dark GUI texture.
        font.draw(matrix, title, titleLabelX, titleLabelY, 0xFFFFFF);
        font.draw(matrix, inventory.getDisplayName(), inventoryLabelX, inventoryLabelY, 0xFFFFFF);
        // Mode markers over each stored item: extraction along the top edge, placement along the bottom.
        matrix.pushPose();
        matrix.translate(0.0D, 0.0D, 300.0D);
        DeepNullItemHandler handler = menu.getHandler();
        for (int index = 0; index < menu.getTier().slots(); index++) {
            Slot slot = menu.slots.get(index);
            if (!slot.hasItem()) continue;
            fill(matrix, slot.x, slot.y, slot.x + 16, slot.y + 2, extractionColor(handler, index));
            fill(matrix, slot.x, slot.y + 14, slot.x + 16, slot.y + 16, placementColor(handler, index));
        }
        matrix.popPose();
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
                DeepNullItemHandler handler = menu.getHandler();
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
        return line.withStyle(net.minecraft.util.text.TextFormatting.GRAY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && isOverUpgradeButton(mouseX, mouseY)) {
            if (minecraft.player.inventory.getCarried().isEmpty()) {
                DeepNullNetwork.CHANNEL.sendToServer(new OpenMenuViewPacket(OpenMenuViewPacket.UPGRADES));
            }
            return true;
        }
        if ((button == 0 || button == 1) && hoveredSlot != null) {
            int slot = menu.slots.indexOf(hoveredSlot);
            if (slot >= 0 && slot < menu.getTier().slots() && handleModeClick(slot, button == 0)) return true;
        }
        if (button == 2 && hoveredSlot != null) {
            int slot = menu.slots.indexOf(hoveredSlot);
            if (slot >= 0 && slot < menu.getTier().slots()) {
                minecraft.player.getMainHandItem().getOrCreateTag().putInt(
                        dev.deepdaddyttv.deepnullreforged.item.DeepNullItem.SELECTED_SLOT_TAG, slot);
                DeepNullNetwork.CHANNEL.sendToServer(new SelectSlotPacket(slot, Hand.MAIN_HAND));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Main-line slot shortcuts: P+click placement, Ctrl+click extraction, Alt+click select. */
    private boolean handleModeClick(int slot, boolean primary) {
        int action;
        if (InputMappings.isKeyDown(minecraft.getWindow().getWindow(), GLFW.GLFW_KEY_P)) {
            action = primary ? MenuSlotActionPacket.CYCLE_PLACEMENT_FORWARD : MenuSlotActionPacket.CYCLE_PLACEMENT_BACKWARD;
        } else if (hasControlDown()) {
            action = primary ? MenuSlotActionPacket.CYCLE_EXTRACTION_FORWARD : MenuSlotActionPacket.CYCLE_EXTRACTION_BACKWARD;
        } else if (hasAltDown()) {
            action = MenuSlotActionPacket.SELECT;
        } else {
            return false;
        }
        if (MenuSlotActionPacket.apply(minecraft.player, slot, action)) {
            DeepNullNetwork.CHANNEL.sendToServer(new MenuSlotActionPacket(slot, action));
        }
        return true;
    }
}
