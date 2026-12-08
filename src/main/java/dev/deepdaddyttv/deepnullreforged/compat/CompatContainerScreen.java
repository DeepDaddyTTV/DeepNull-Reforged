package dev.deepdaddyttv.deepnullreforged.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.jetbrains.annotations.Nullable;

/**
 * Container screen that routes the 1.19 PoseStack render calls to GuiGraphics-shaped methods,
 * and exposes the slot hooks the shared screens override.
 */
public abstract class CompatContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected CompatContainerScreen(T menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    // ---- render routing ----

    @Override
    public final void render(PoseStack pose, int mouseX, int mouseY, float partialTick) {
        render(GuiGraphics.of(pose), mouseX, mouseY, partialTick);
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        superRender(graphics, mouseX, mouseY, partialTick);
    }

    /** The vanilla container render: background, slots, labels, carried item. */
    protected final void superRender(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics.pose(), mouseX, mouseY, partialTick);
    }

    @Override
    protected final void renderBg(PoseStack pose, float partialTick, int mouseX, int mouseY) {
        renderBg(GuiGraphics.of(pose), partialTick, mouseX, mouseY);
    }

    protected abstract void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY);

    @Override
    protected final void renderLabels(PoseStack pose, int mouseX, int mouseY) {
        renderLabels(GuiGraphics.of(pose), mouseX, mouseY);
    }

    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics.pose(), mouseX, mouseY);
    }

    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics.pose(), mouseX, mouseY);
    }

    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics.pose());
    }

    // ---- slot hooks ----

    @Override
    protected final void renderSlot(PoseStack pose, Slot slot) {
        renderSlot(GuiGraphics.of(pose), slot);
    }

    protected void renderSlot(GuiGraphics graphics, Slot slot) {
        if (slot.hasItem() && overridesSlotContents(slot)) {
            renderSlotContents(graphics, slot.getItem(), slot, null);
            return;
        }
        super.renderSlot(graphics.pose(), slot);
    }

    /** Return true to draw this slot's stack through {@link #renderSlotContents}. */
    protected boolean overridesSlotContents(Slot slot) {
        return false;
    }

    protected void renderSlotContents(GuiGraphics graphics, ItemStack stack, Slot slot, @Nullable String countString) {
        setBlitOffset(GuiDepth.SLOT_ITEM_OFFSET);
        itemRenderer.blitOffset = GuiDepth.SLOT_ITEM_OFFSET;
        RenderSystem.enableDepthTest();
        graphics.renderItem(stack, slot.x, slot.y);
        graphics.renderItemDecorations(font, stack, slot.x, slot.y, countString);
        itemRenderer.blitOffset = 0.0F;
        setBlitOffset(0);
    }

    @Override
    public java.util.List<Component> getTooltipFromItem(ItemStack stack) {
        return getTooltipFromContainerItem(stack);
    }

    protected java.util.List<Component> getTooltipFromContainerItem(ItemStack stack) {
        return super.getTooltipFromItem(stack);
    }

    /** Return false to hide the hover highlight on a slot. */
    protected boolean shouldHighlightSlot(Slot slot) {
        return !(slot instanceof HighlightableSlot highlightable) || highlightable.isHighlightable();
    }

    @Override
    public int getSlotColor(int index) {
        if (index >= 0 && index < menu.slots.size() && !shouldHighlightSlot(menu.slots.get(index))) {
            return 0;
        }
        return super.getSlotColor(index);
    }
}
