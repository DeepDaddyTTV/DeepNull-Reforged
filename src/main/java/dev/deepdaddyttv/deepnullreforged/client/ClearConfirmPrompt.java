package dev.deepdaddyttv.deepnullreforged.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Asks before Clear destroys what a slot or tank holds. While it is open it takes every click and key:
 * Destroy (or Enter) confirms, Cancel, Esc or a click outside it closes it.
 */
final class ClearConfirmPrompt {
    enum Click { NONE, CONFIRM, CANCEL }

    private static final int MAX_WIDTH = 184;
    private static final int PADDING = 8;
    private static final int BUTTON_WIDTH = 56;
    private static final int BUTTON_HEIGHT = 14;
    private static final int DANGER = 0xFFC94545;

    private boolean open;
    private Component title = Component.empty();
    private Component body = Component.empty();
    private Rect2i bounds = new Rect2i(0, 0, 0, 0);

    boolean isOpen() {
        return open;
    }

    void open(Component title, Component body) {
        this.title = title;
        this.body = body;
        this.open = true;
    }

    void close() {
        open = false;
    }

    void layout(Font font, int guiLeft, int guiTop, int guiWidth, int guiHeight) {
        int width = Math.min(MAX_WIDTH, Math.max(120, guiWidth - 8));
        int lines = font.split(body, width - PADDING * 2).size();
        int height = PADDING + font.lineHeight + 4 + lines * font.lineHeight + 6 + BUTTON_HEIGHT + PADDING;
        int x = guiLeft + (guiWidth - width) / 2;
        int y = guiTop + Math.max(4, (guiHeight - height) / 2);
        bounds = new Rect2i(x, y, width, height);
    }

    void render(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        if (!open) {
            return;
        }
        int x = bounds.getX();
        int y = bounds.getY();
        // Above the slots, the storage-control row and the extraction editor.
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 500.0F);
        graphics.fill(x, y, x + bounds.getWidth(), y + bounds.getHeight(), 0xF0121820);
        graphics.renderOutline(x, y, bounds.getWidth(), bounds.getHeight(), DANGER);
        graphics.drawString(font, title, x + PADDING, y + PADDING, 0xFFFFFFFF, false);
        List<FormattedCharSequence> lines = font.split(body, bounds.getWidth() - PADDING * 2);
        int lineY = y + PADDING + font.lineHeight + 4;
        for (FormattedCharSequence line : lines) {
            graphics.drawString(font, line, x + PADDING, lineY, 0xFFBAC6D4, false);
            lineY += font.lineHeight;
        }
        drawButton(graphics, font, destroyBounds(), Component.translatable("dn.clear_confirm.destroy"), true, isWithin(destroyBounds(), mouseX, mouseY));
        drawButton(graphics, font, cancelBounds(), Component.translatable("gui.cancel"), false, isWithin(cancelBounds(), mouseX, mouseY));
        graphics.pose().popPose();
    }

    Click click(double mouseX, double mouseY) {
        if (isWithin(destroyBounds(), mouseX, mouseY)) {
            return Click.CONFIRM;
        }
        if (isWithin(cancelBounds(), mouseX, mouseY) || !isWithin(bounds, mouseX, mouseY)) {
            return Click.CANCEL;
        }
        return Click.NONE;
    }

    private Rect2i destroyBounds() {
        return new Rect2i(bounds.getX() + bounds.getWidth() - PADDING - BUTTON_WIDTH * 2 - 6,
                bounds.getY() + bounds.getHeight() - PADDING - BUTTON_HEIGHT, BUTTON_WIDTH, BUTTON_HEIGHT);
    }

    private Rect2i cancelBounds() {
        return new Rect2i(bounds.getX() + bounds.getWidth() - PADDING - BUTTON_WIDTH,
                bounds.getY() + bounds.getHeight() - PADDING - BUTTON_HEIGHT, BUTTON_WIDTH, BUTTON_HEIGHT);
    }

    private static void drawButton(GuiGraphics graphics, Font font, Rect2i b, Component label, boolean danger, boolean hovered) {
        int fill = danger ? (hovered ? 0xFF8A3434 : 0xFF6B2C2C) : (hovered ? 0xFF34475A : 0xFF283746);
        graphics.fill(b.getX(), b.getY(), b.getX() + b.getWidth(), b.getY() + b.getHeight(), fill);
        graphics.renderOutline(b.getX(), b.getY(), b.getWidth(), b.getHeight(), danger ? DANGER : 0xFF718BA3);
        graphics.drawString(font, label, b.getX() + (b.getWidth() - font.width(label)) / 2, b.getY() + 3, 0xFFFFFFFF, false);
    }

    private static boolean isWithin(Rect2i b, double mouseX, double mouseY) {
        return mouseX >= b.getX() && mouseX < b.getX() + b.getWidth() && mouseY >= b.getY() && mouseY < b.getY() + b.getHeight();
    }
}
