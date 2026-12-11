package dev.deepdaddyttv.deepnullreforged.client.theme;

import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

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
    public static void sidePanel(GuiGraphicsExtractor graphics, NullTheme theme, Identifier legacyTexture, int x, int y, int width) {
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
        if (capacity <= 0 || stored <= 0) {
            return;
        }
        int innerHeight = well.getHeight() - 2;
        int fill = Math.max(1, Math.round(innerHeight * Math.min(1.0F, stored / (float) capacity)));
        theme.blit(graphics, "energy_fill", well.getX() + 1, well.getY() + 1 + innerHeight - fill, well.getWidth() - 2, fill,
                NullTheme.energyTint(menu.getTier()));
    }
}
