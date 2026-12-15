package dev.deepdaddyttv.deepnullreforged.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;
import java.util.function.IntUnaryOperator;

final class InfoPanelScroll {
    static Rect2i bounds(int screenWidth, int left, int menuWidth, int top, int width, int height, int tabWidth) {
        int rightX = left + menuWidth + tabWidth + 4;
        int rightSpace = screenWidth - 4 - rightX;
        int leftEnd = left - 4;
        if (rightSpace >= width) return new Rect2i(rightX, top, width, height);
        if (leftEnd - 4 < rightSpace) return new Rect2i(rightX, top, rightSpace, height);
        int available = Math.clamp(leftEnd - 4, 1, width);
        return new Rect2i(Math.max(0, leftEnd - available), top, available, height);
    }

    /** Below this width the side panel switches to tighter insets and smaller body text. */
    static final int NARROW_WIDTH = 112;

    static boolean narrow(int panelWidth) {
        return panelWidth < NARROW_WIDTH;
    }

    static int textInset(int panelWidth) {
        return narrow(panelWidth) ? 8 : 14;
    }

    /** Width left for body text once the left inset and the scrollbar side are taken out. */
    static int textWidth(int panelWidth) {
        return Math.max(1, panelWidth - textInset(panelWidth) - (narrow(panelWidth) ? 8 : 10));
    }

    /**
     * Body text scale for the side panel. A narrow panel drops one GUI-scale step so whole
     * words still fit on a line, and font pixels stay whole screen pixels.
     */
    static float textScale(int panelWidth, int guiScale) {
        if (!narrow(panelWidth) || guiScale <= 1) {
            return 1F;
        }
        return Math.max(0.5F, (guiScale - 1F) / guiScale);
    }

    /** Width, in unscaled font units, available for wrapping at {@code scale}. */
    static int wrapWidth(int maxWidth, float scale) {
        return Math.max(1, (int) Math.floor(maxWidth / (double) scale + 1.0E-4));
    }

    /**
     * Shrinks {@code scale} just enough that the longest single word fits on one line, so the wrap only
     * ever breaks at spaces ("Cobblestone" never becomes "Cobblest / one" in a narrow panel).
     */
    static float wholeWordScale(Font font, Component text, int maxWidth, float scale) {
        int longest = 0;
        for (String word : text.getString().split("\\s+")) {
            longest = Math.max(longest, font.width(word));
        }
        return fitScale(longest, maxWidth, scale);
    }

    static float fitScale(int longestWordWidth, int maxWidth, float scale) {
        if (longestWordWidth <= 0 || longestWordWidth * (double) scale <= maxWidth) {
            return scale;
        }
        return Math.max(0.25F, (float) (Math.max(1, maxWidth) / (double) longestWordWidth) - 1.0E-4F);
    }

    static int lineAdvance(int lines, int lineHeight, float scale) {
        return (int) Math.ceil(lines * lineHeight * (double) scale - 1.0E-4);
    }

    static int drawWrapped(GuiGraphics graphics, Font font, Component text, int x, int y, int maxWidth,
                           int color, int lineHeight, float scale) {
        scale = wholeWordScale(font, text, maxWidth, scale);
        List<FormattedCharSequence> lines = font.split(text, wrapWidth(maxWidth, scale));
        graphics.pose().pushPose();
        graphics.pose().translate((float) x, (float) y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        for (int index = 0; index < lines.size(); index++) {
            graphics.drawString(font, lines.get(index), 0, index * lineHeight, color, false);
        }
        graphics.pose().popPose();
        return y + lineAdvance(lines.size(), lineHeight, scale);
    }

    static void fittedText(GuiGraphics graphics, Font font, Component text, int x, int y, int width, int color) {
        float scale = Math.min(1F, (float) Math.max(1, width) / Math.max(1, font.width(text)));
        graphics.pose().pushPose();
        graphics.pose().translate((float) x, y + font.lineHeight * (1F - scale) / 2, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    static int drawWrapped(dev.deepdaddyttv.deepnullreforged.client.gui.GuiGraphicsExtractor graphics, Font font, Component text, int x, int y,
                           int maxWidth, int color, int lineHeight, float scale) {
        return drawWrapped(graphics.raw(), font, text, x, y, maxWidth, color, lineHeight, scale);
    }

    static void fittedText(dev.deepdaddyttv.deepnullreforged.client.gui.GuiGraphicsExtractor graphics, Font font, Component text, int x, int y,
                           int width, int color) {
        fittedText(graphics.raw(), font, text, x, y, width, color);
    }

    private double offset;
    private int maximum;
    private int context = Integer.MIN_VALUE;

    void reset() {
        context = Integer.MIN_VALUE;
        offset = 0;
        maximum = 0;
    }

    void wheel(double delta) {
        offset = Math.clamp(offset - delta * 14, 0, maximum);
    }

    int offset() {
        return (int) offset;
    }

    void setExtent(int content, int viewport) {
        maximum = Math.max(0, content - viewport);
        offset = Math.min(offset, maximum);
    }

    void draw(GuiGraphics graphics, int key, int left, int top, int right, int bottom, IntUnaryOperator body) {
        if (key != context) {
            reset();
            context = key;
        }
        int start = top - offset();
        graphics.enableScissor(left, top, right, bottom);
        try {
            setExtent(body.applyAsInt(start) - start, bottom - top);
        } finally {
            graphics.disableScissor();
        }
        if (maximum > 0) {
            int height = bottom - top;
            int thumb = Math.max(6, height * height / (height + maximum));
            int y = top + (int) Math.round(offset / maximum * (height - thumb));
            graphics.fill(right - 2, top, right, bottom, 0x55343B41);
            graphics.fill(right - 2, y, right, y + thumb, 0xFF9DAAB7);
        }
    }
}
