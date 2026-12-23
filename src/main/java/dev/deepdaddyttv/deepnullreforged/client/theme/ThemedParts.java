package dev.deepdaddyttv.deepnullreforged.client.theme;

import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Rect2i;
import dev.deepdaddyttv.deepnullreforged.client.gui.RenderPipelines;
import net.minecraft.resources.ResourceLocation;

/** Pieces several themed screens share. */
public final class ThemedParts {
    /** The legacy info tab art, and its size in the widget texture. */
    private static final int INFO_TAB_U = 105;
    private static final int INFO_TAB_V = 6;
    public static final int SIDE_PANEL_WIDTH = 146;
    public static final int SIDE_PANEL_HEIGHT = 170;

    private ThemedParts() {
    }

    /** The Info / Stoneworks panel beside a screen. */
    public static void sidePanel(GuiGraphicsExtractor graphics, NullTheme theme, ResourceLocation legacyTexture, int x, int y, int width) {
        if (theme.isLegacy()) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, legacyTexture, x, y, INFO_TAB_U, INFO_TAB_V, width, SIDE_PANEL_HEIGHT,
                    SIDE_PANEL_WIDTH, SIDE_PANEL_HEIGHT, 256, 256);
        } else {
            theme.panel(graphics, x, y, width, SIDE_PANEL_HEIGHT);
        }
    }

    /** A vanilla-theme energy column: a sunken well with a tier-tinted fill rising from the bottom. */
    public static void energyColumn(GuiGraphicsExtractor graphics, NullTheme theme, DeepNullMenu menu, Rect2i well) {
        theme.blit(graphics, "energy_well", well.getX(), well.getY(), well.getWidth(), well.getHeight());
        int capacity = menu.getDisplayedEnergyCapacity();
        int stored = menu.getDisplayedEnergyStored();
        if (capacity > 0 && stored > 0) {
            int innerHeight = well.getHeight() - 2;
            int fill = Math.max(1, Math.round(innerHeight * Math.min(1.0F, stored / (float) capacity)));
            theme.blit(graphics, "energy_fill", well.getX() + 1, well.getY() + 1 + innerHeight - fill, well.getWidth() - 2, fill,
                    NullTheme.energyTint(menu.getTier()));
        }
        if (!theme.isLegacy()) {
            // A faint bolt in the middle of the well, over the fill.
            // Wide wells (Legacy Reimagined's 50 px column) get the bolt at double size.
            int scale = well.getWidth() >= 30 ? 2 : 1;
            int w = BOLT_WIDTH * scale;
            int h = BOLT_HEIGHT * scale;
            theme.blit(graphics, "energy_bolt", well.getX() + (well.getWidth() - w) / 2, well.getY() + (well.getHeight() - h) / 2, w, h);
        }
    }

    private static final int BOLT_WIDTH = 6;
    private static final int BOLT_HEIGHT = 8;

    /**
     * Legacy Reimagined's header: a line under the title the width of the panel, and one right-angle circuit cluster
     * centred on the panel (moved right of a long title). Only one trace meets the line; the top one stops at the
     * panel's highlight row.
     */
    public static void circuitHeader(GuiGraphicsExtractor graphics, NullTheme theme, int left, int top, int width, int titleRight) {
        if (!theme.isReimagined()) {
            return;
        }
        int c = theme.accentColor();
        headerLine(graphics, theme, left, top, width);
        int tx = Math.max(titleRight, left + width / 2 - 25);
        int a = tx + 5;
        int b = tx + 11;
        int branch = tx + 23;
        vertical(graphics, a, top + 10, top + 16, c);
        horizontal(graphics, a, tx + 33, top + 10, c);
        node(graphics, tx + 34, top + 10, c);
        vertical(graphics, b, top + 3, top + 10, c);
        horizontal(graphics, b, b + 8, top + 3, c);
        vertical(graphics, b + 8, top + 1, top + 3, c);
        vertical(graphics, branch, top + 5, top + 10, c);
        horizontal(graphics, branch, tx + 43, top + 5, c);
        node(graphics, tx + 44, top + 5, c);
    }

    /** Only the line of Legacy Reimagined's header, for a screen with a button where the circuit goes. */
    public static void headerLine(GuiGraphicsExtractor graphics, NullTheme theme, int left, int top, int width) {
        if (theme.isReimagined()) {
            graphics.fill(left + 3, top + 16, left + width - 4, top + 17, theme.accentColor());
        }
    }

    private static void horizontal(GuiGraphicsExtractor graphics, int x1, int x2, int y, int color) {
        graphics.fill(x1, y, x2 + 1, y + 1, color);
    }

    private static void vertical(GuiGraphicsExtractor graphics, int x, int y1, int y2, int color) {
        graphics.fill(x, y1, x + 1, y2 + 1, color);
    }

    private static void node(GuiGraphicsExtractor graphics, int x, int y, int color) {
        graphics.fill(x - 1, y - 1, x + 2, y + 2, color);
        graphics.fill(x, y, x + 1, y + 1, 0xFF202226);
    }

    /** A button in the theme's own style with its label centred, for buttons the screens draw themselves. */
    public static void button(GuiGraphicsExtractor graphics, NullTheme theme, net.minecraft.client.gui.Font font,
                              int x, int y, int width, int height, String label, boolean hovered, boolean active) {
        theme.button(graphics, x, y, width, height, hovered, active);
        dev.deepdaddyttv.deepnullreforged.UiTheme t = theme.theme();
        boolean shadow = t != dev.deepdaddyttv.deepnullreforged.UiTheme.MODERN && t != dev.deepdaddyttv.deepnullreforged.UiTheme.REIMAGINED;
        int textY = y + (height - (theme.isLegacy() ? 8 : 7)) / 2;
        int room = width - 6;
        int full = font.width(label);
        if (full <= room) {
            graphics.text(font, label, x + (width - full + 1) / 2, textY, theme.buttonTextColor(active), shadow);
            return;
        }
        // Too long: shrink the label (down to 60%) before cutting it, so long names such as tags stay readable.
        float scale = Math.max(0.6F, (float) room / full);
        String text = full * scale > room ? font.plainSubstrByWidth(label, (int) (room / scale)) : label;
        float drawnWidth = font.width(text) * scale;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x + (width - drawnWidth) / 2F, textY + font.lineHeight * (1F - scale) / 2F);
        graphics.pose().scale(scale, scale);
        graphics.text(font, text, 0, 0, theme.buttonTextColor(active), shadow);
        graphics.pose().popMatrix();
    }

    /** Close box size: Legacy's box has a rim and a right/bottom shadow, so it is one pixel bigger to centre the X. */
    public static int closeSize(NullTheme theme) {
        return theme.isLegacy() ? 12 : 11;
    }

    /** A small close box with a 5x5 X centred on its face, for side popups. {@code x, y} is its top-left corner. */
    public static void closeButton(GuiGraphicsExtractor graphics, NullTheme theme, int x, int y, boolean hovered) {
        int size = closeSize(theme);
        theme.button(graphics, x, y, size, size, hovered, true);
        int color = hovered ? 0xFFFF6B6B : theme.buttonTextColor(true);
        int face = theme.isLegacy() ? size - 3 : size;
        int gx = x + (theme.isLegacy() ? 1 : 0) + (face - 5) / 2;
        int gy = y + (theme.isLegacy() ? 1 : 0) + (face - 5) / 2;
        for (int i = 0; i < 5; i++) {
            graphics.fill(gx + i, gy + i, gx + i + 1, gy + i + 1, color);
            graphics.fill(gx + 4 - i, gy + i, gx + 5 - i, gy + i + 1, color);
        }
    }
}
