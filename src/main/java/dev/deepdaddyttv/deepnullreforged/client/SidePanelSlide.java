package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.client.theme.ThemedParts;
import net.minecraft.client.gui.components.events.GuiEventListener;

import java.util.List;

/**
 * Moves a Null screen to the left while a side panel is open and the window is too narrow to fit the panel beside the
 * centred screen, like the recipe book does.
 */
final class SidePanelSlide {
    private static final int EDGE = 4;
    /**
     * Least room left of the screen. Minecraft's standard windows are 426 or 427 wide, which fits the widest screen (with
     * an energy bar) and its panel only this way.
     */
    private static final int LEAST_LEFT_EDGE = 1;

    private SidePanelSlide() {
    }

    /**
     * Left edge of a screen. A window too narrow for the screen and the panel together keeps the screen centred.
     *
     * @param panelOpen whether a side panel is open
     * @param tabReach  how far the side tabs reach past the screen's right edge
     * @param leftReach how far the side tabs reach past the screen's left edge
     * @param keysWidth room the shortcut keys need on the left, kept free when the window is wide enough
     */
    static int leftPos(int windowWidth, int screenWidth, boolean panelOpen, int tabReach, int leftReach, int keysWidth) {
        int centred = (windowWidth - screenWidth) / 2;
        int total = screenWidth + tabReach + EDGE + ThemedParts.SIDE_PANEL_WIDTH;
        int furthestRight = windowWidth - EDGE - total;
        if (!panelOpen || centred <= furthestRight || furthestRight < LEAST_LEFT_EDGE + leftReach) {
            return centred;
        }
        int wanted = Math.max((windowWidth - total) / 2, leftReach + Math.max(EDGE, keysWidth));
        return Math.min(wanted, furthestRight);
    }

    /** Moves the screen's buttons along with it. Text boxes are placed by their own panels. */
    static void moveButtons(List<? extends GuiEventListener> children, int distance) {
        for (GuiEventListener child : children) {
            if (child instanceof ThemedButton button) {
                button.setX(button.getX() + distance);
            }
        }
    }
}
