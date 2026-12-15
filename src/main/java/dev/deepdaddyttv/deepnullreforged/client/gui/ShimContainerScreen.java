package dev.deepdaddyttv.deepnullreforged.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A container screen with the drawing and input hooks the newer screens are written against.
 * {@link #extractContents} draws the background first, calls super for the vanilla container (widgets, slots, labels,
 * carried item), then draws its own overlays on top.
 */
public abstract class ShimContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    private GuiGraphicsExtractor current;
    private boolean drawingVanillaContents;

    protected ShimContainerScreen(T menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title);
        this.imageWidth = width;
        this.imageHeight = height;
    }

    protected GuiGraphicsExtractor currentGraphics() {
        return current;
    }

    @Override
    public final void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        GuiGraphicsExtractor extractor = new GuiGraphicsExtractor(graphics);
        current = extractor;
        try {
            extractRenderState(extractor, mouseX, mouseY, partialTick);
        } finally {
            extractor.finish();
            current = null;
        }
    }

    /** The whole frame: dimmed backdrop, {@link #extractContents} and the slot tooltip. */
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics.raw(), mouseX, mouseY, partialTick);
        extractContents(graphics, mouseX, mouseY, partialTick);
        extractTooltip(graphics, mouseX, mouseY);
    }

    /** The vanilla container: widgets, slots, labels and the carried item. */
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        drawingVanillaContents = true;
        try {
            super.render(graphics.raw(), mouseX, mouseY, partialTick);
        } finally {
            drawingVanillaContents = false;
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (!drawingVanillaContents) {
            super.renderBackground(graphics, mouseX, mouseY, partialTick);
        }
    }

    @Override
    protected final void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        // Drawn by extractContents before the vanilla container.
    }

    @Override
    protected final void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        extractLabels(current != null ? current : new GuiGraphicsExtractor(graphics), mouseX, mouseY);
    }

    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics.raw(), mouseX, mouseY);
    }

    @Override
    protected final void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        extractTooltip(current != null ? current : new GuiGraphicsExtractor(graphics), mouseX, mouseY);
    }

    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.renderTooltip(graphics.raw(), mouseX, mouseY);
    }

    /** Called from the Fabric renderSlot mixin in place of the item and its decorations (NeoForge's renderSlotContents). */
    public final void deepnull$renderSlotContents(GuiGraphics graphics, ItemStack stack, Slot slot, String countString) {
        renderSlotContents(current != null ? current : new GuiGraphicsExtractor(graphics), stack, slot, countString);
    }

    protected void renderSlotContents(GuiGraphicsExtractor graphics, ItemStack stack, Slot slot, String countString) {
        GuiGraphics raw = graphics.raw();
        if (slot.isFake()) {
            raw.renderFakeItem(stack, slot.x, slot.y, slot.x + slot.y * imageWidth);
        } else {
            raw.renderItem(stack, slot.x, slot.y, slot.x + slot.y * imageWidth);
        }
        raw.renderItemDecorations(font, stack, slot.x, slot.y, countString);
    }

    @Override
    public final boolean mouseClicked(double mouseX, double mouseY, int button) {
        return mouseClicked(new MouseButtonEvent(mouseX, mouseY, button), false);
    }

    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return super.mouseClicked(event.x(), event.y(), event.button());
    }

    @Override
    public final boolean mouseReleased(double mouseX, double mouseY, int button) {
        return mouseReleased(new MouseButtonEvent(mouseX, mouseY, button));
    }

    public boolean mouseReleased(MouseButtonEvent event) {
        return super.mouseReleased(event.x(), event.y(), event.button());
    }

    @Override
    public final boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return mouseDragged(new MouseButtonEvent(mouseX, mouseY, button), dragX, dragY);
    }

    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        return super.mouseDragged(event.x(), event.y(), event.button(), dragX, dragY);
    }

    @Override
    public final boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return keyPressed(new KeyEvent(keyCode, scanCode, modifiers));
    }

    public boolean keyPressed(KeyEvent event) {
        return super.keyPressed(event.key(), event.scancode(), event.modifiers());
    }

    @Override
    public final boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        return keyReleased(new KeyEvent(keyCode, scanCode, modifiers));
    }

    public boolean keyReleased(KeyEvent event) {
        return super.keyReleased(event.key(), event.scancode(), event.modifiers());
    }

    @Override
    public final boolean charTyped(char codePoint, int modifiers) {
        return charTyped(new CharacterEvent(codePoint, modifiers));
    }

    public boolean charTyped(CharacterEvent event) {
        return super.charTyped((char) event.codepoint(), event.modifiers());
    }
}
