package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;

import java.util.List;

/**
 * Asks before Clear destroys what a slot holds (main line). While it is open it takes every click and key:
 * Destroy (or Enter) confirms; Cancel, Esc or a click outside it closes it.
 */
final class ClearConfirmPrompt {
    enum Click { NONE, CONFIRM, CANCEL }

    private static final int MAX_WIDTH = 184;
    private static final int PADDING = 8;
    private static final int BUTTON_WIDTH = 56;
    private static final int BUTTON_HEIGHT = 14;
    private static final int DANGER = 0xFFC94545;

    private boolean open;
    private Component title = TextComponent.EMPTY;
    private Component body = TextComponent.EMPTY;
    private Rect2i bounds = new Rect2i(0, 0, 0, 0);

    boolean isOpen() { return open; }

    void open(Component title, Component body) {
        this.title = title;
        this.body = body;
        this.open = true;
    }

    void close() { open = false; }

    void layout(Font font, int guiLeft, int guiTop, int guiWidth, int guiHeight) {
        int width = Math.min(MAX_WIDTH, Math.max(120, guiWidth - 8));
        int lines = font.split(body, width - PADDING * 2).size();
        int height = PADDING + font.lineHeight + 4 + lines * font.lineHeight + 6 + BUTTON_HEIGHT + PADDING;
        int x = guiLeft + (guiWidth - width) / 2;
        int y = guiTop + Math.max(4, (guiHeight - height) / 2);
        bounds = new Rect2i(x, y, width, height);
    }

    void render(PoseStack matrix, Font font, int mouseX, int mouseY) {
        if (!open) return;
        int x = bounds.getX();
        int y = bounds.getY();
        matrix.pushPose();
        matrix.translate(0.0D, 0.0D, 400.0D);
        GuiComponent.fill(matrix, x, y, x + bounds.getWidth(), y + bounds.getHeight(), 0xF0121820);
        NullShortcutController.outline(matrix, x, y, bounds.getWidth(), bounds.getHeight(), DANGER);
        font.draw(matrix, title, x + PADDING, y + PADDING, 0xFFFFFF);
        List<FormattedCharSequence> lines = font.split(body, bounds.getWidth() - PADDING * 2);
        int lineY = y + PADDING + font.lineHeight + 4;
        for (FormattedCharSequence line : lines) {
            font.draw(matrix, line, x + PADDING, lineY, 0xBAC6D4);
            lineY += font.lineHeight;
        }
        drawButton(matrix, font, destroyBounds(), new TranslatableComponent("dn.clear_confirm.destroy"), true, isWithin(destroyBounds(), mouseX, mouseY));
        drawButton(matrix, font, cancelBounds(), new TranslatableComponent("gui.cancel"), false, isWithin(cancelBounds(), mouseX, mouseY));
        matrix.popPose();
    }

    Click click(double mouseX, double mouseY) {
        if (isWithin(destroyBounds(), mouseX, mouseY)) return Click.CONFIRM;
        if (isWithin(cancelBounds(), mouseX, mouseY) || !isWithin(bounds, mouseX, mouseY)) return Click.CANCEL;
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

    private static void drawButton(PoseStack matrix, Font font, Rect2i b, Component label, boolean danger, boolean hovered) {
        int fill = danger ? (hovered ? 0xFF8A3434 : 0xFF6B2C2C) : (hovered ? 0xFF34475A : 0xFF283746);
        GuiComponent.fill(matrix, b.getX(), b.getY(), b.getX() + b.getWidth(), b.getY() + b.getHeight(), fill);
        NullShortcutController.outline(matrix, b.getX(), b.getY(), b.getWidth(), b.getHeight(), danger ? DANGER : 0xFF718BA3);
        font.draw(matrix, label, b.getX() + (b.getWidth() - font.width(label)) / 2.0F, b.getY() + 3, 0xFFFFFF);
    }

    private static boolean isWithin(Rect2i b, double mouseX, double mouseY) {
        return mouseX >= b.getX() && mouseX < b.getX() + b.getWidth() && mouseY >= b.getY() && mouseY < b.getY() + b.getHeight();
    }
}
