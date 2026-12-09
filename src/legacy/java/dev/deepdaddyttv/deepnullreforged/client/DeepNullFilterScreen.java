package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullFilterMenu;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullLayout;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.network.FilterEditPacket;
import dev.deepdaddyttv.deepnullreforged.network.OpenMenuViewPacket;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;

/** Ghost-slot Filter and Auto-Smelt filter screen (main line). */
public class DeepNullFilterScreen extends ContainerScreen<DeepNullFilterMenu> {
    private static final ResourceLocation BACKGROUND = DeepNullReforged.id("textures/gui/deepnull_filter.png");
    private static final int COLUMNS = 9;
    private Button modeButton;

    public DeepNullFilterScreen(DeepNullFilterMenu menu, PlayerInventory inventory, ITextComponent title) {
        super(menu, inventory, title);
        this.imageWidth = DeepNullLayout.WIDTH;
        this.imageHeight = DeepNullLayout.height(DeepNullFilterMenu.ROWS);
        this.inventoryLabelX = 7;
        this.inventoryLabelY = this.imageHeight - 103;
        this.titleLabelX = 7;
        this.titleLabelY = 6;
    }

    @Override
    protected void init() {
        super.init();
        addButton(new Button(leftPos, topPos - 20, 50, 18, new TranslationTextComponent("dn.back.desc"), button -> {
            if (minecraft.player.inventory.getCarried().isEmpty()) {
                DeepNullNetwork.CHANNEL.sendToServer(new OpenMenuViewPacket(OpenMenuViewPacket.UPGRADES));
            }
        }));
        modeButton = addButton(new Button(leftPos + 55, topPos - 20, 146, 18, modeLabel(), button -> cycleMode()));
    }

    private ITextComponent modeLabel() {
        return new TranslationTextComponent("dn.filter_mode_cycle.desc", menu.mode().displayName());
    }

    private void cycleMode() {
        DeepNullFilterMode next = menu.isAutoSmelt()
                ? (menu.mode() == DeepNullFilterMode.WHITELIST ? DeepNullFilterMode.BLACKLIST : DeepNullFilterMode.WHITELIST)
                : menu.mode().cycle(!hasShiftDown());
        menu.setMode(next);
        modeButton.setMessage(modeLabel());
        DeepNullNetwork.CHANNEL.sendToServer(new FilterEditPacket(menu.containerId, -1, ItemStack.EMPTY, next.ordinal()));
    }

    @Override
    public void render(MatrixStack matrix, int mouseX, int mouseY, float partialTicks) {
        renderBackground(matrix);
        super.render(matrix, mouseX, mouseY, partialTicks);
        int hovered = ghostAt(mouseX, mouseY);
        ItemStack ghost = menu.ghost(hovered);
        if (!ghost.isEmpty() && minecraft.player.inventory.getCarried().isEmpty()) renderTooltip(matrix, ghost, mouseX, mouseY);
        else renderTooltip(matrix, mouseX, mouseY);
    }

    @Override
    protected void renderBg(MatrixStack matrix, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);
        minecraft.getTextureManager().bind(BACKGROUND);
        blit(matrix, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int hovered = ghostAt(mouseX, mouseY);
        boolean presets = !menu.mode().usesGhostSlots();
        for (int slot = 0; slot < DeepNullFilterMenu.ROWS * COLUMNS; slot++) {
            int x = leftPos + DeepNullLayout.x(slot % COLUMNS);
            int y = topPos + DeepNullLayout.storageY(slot / COLUMNS);
            ItemStack ghost = menu.ghost(slot);
            if (!ghost.isEmpty()) {
                itemRenderer.renderAndDecorateItem(ghost, x, y);
                // Ghost items are dimmed; a preset mode ignores them, so they dim further.
                matrix.pushPose();
                matrix.translate(0.0D, 0.0D, 250.0D);
                fill(matrix, x, y, x + 16, y + 16, presets ? 0x99000000 : 0x55000000);
                matrix.popPose();
            }
            if (slot == hovered) NullShortcutController.outline(matrix, x - 1, y - 1, 18, 18, 0xFFD8DCE5);
        }
    }

    @Override
    protected void renderLabels(MatrixStack matrix, int mouseX, int mouseY) {
        font.draw(matrix, new TranslationTextComponent(menu.isAutoSmelt() ? "dn.auto_smelt_filter_screen.desc" : "dn.filter_screen.desc"),
                titleLabelX, titleLabelY, 0xFFFFFF);
        font.draw(matrix, inventory.getDisplayName(), inventoryLabelX, inventoryLabelY, 0xFFFFFF);
        font.draw(matrix, new TranslationTextComponent(menu.isAutoSmelt() ? "dn.auto_smelt_mode_label.desc" : "dn.filter_mode_label.desc"),
                118, 6, 0xE8EDF5);
    }

    private int ghostAt(double mouseX, double mouseY) {
        int relativeX = (int) Math.floor(mouseX) - leftPos;
        int relativeY = (int) Math.floor(mouseY) - topPos;
        for (int slot = 0; slot < DeepNullFilterMenu.ROWS * COLUMNS; slot++) {
            int x = DeepNullLayout.x(slot % COLUMNS);
            int y = DeepNullLayout.storageY(slot / COLUMNS);
            if (relativeX >= x - 1 && relativeX < x + 17 && relativeY >= y - 1 && relativeY < y + 17) return slot;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 2 && mouseX >= leftPos && mouseX < leftPos + imageWidth && mouseY >= topPos && mouseY < topPos + imageHeight) return true;
        if (button == 0 && hasShiftDown()) {
            // Shift-clicking an inventory item adds it as a ghost (main line).
            Slot hovered = getSlotUnderMouse();
            if (hovered != null && hovered.hasItem()) {
                int slot = menu.freeGhostSlot(hovered.getItem());
                if (slot >= 0) setGhost(slot, hovered.getItem());
                return true;
            }
        }
        int ghost = ghostAt(mouseX, mouseY);
        if (ghost >= 0) {
            ItemStack carried = minecraft.player.inventory.getCarried();
            if (button == 1 || carried.isEmpty()) setGhost(ghost, ItemStack.EMPTY);
            else if (button == 0) setGhost(ghost, carried);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void setGhost(int slot, ItemStack stack) {
        ItemStack ghost = stack.copy();
        if (!ghost.isEmpty()) ghost.setCount(1);
        menu.setGhost(slot, ghost);
        DeepNullNetwork.CHANNEL.sendToServer(new FilterEditPacket(menu.containerId, slot, ghost, 0));
    }
}
