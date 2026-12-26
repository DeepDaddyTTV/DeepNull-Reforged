package dev.deepdaddyttv.deepnullreforged.client;

import net.minecraft.client.renderer.Rect2i;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SidePanelSlideTest {
    private static final int TABS = 19;
    private static final int KEYS = NullShortcutController.LEFT_RAIL_WIDTH;

    @Test
    void screenStaysCentredWithoutAPanelOrWithRoomForOne() {
        assertEquals(139, SidePanelSlide.leftPos(480, 202, false, TABS, 0, KEYS));
        assertEquals(219, SidePanelSlide.leftPos(640, 202, true, TABS, 0, KEYS));
        assertEquals(173, SidePanelSlide.leftPos(548, 202, true, TABS, 0, KEYS));
    }

    @Test
    void narrowWindowFitsScreenAndPanelSideBySide() {
        for (int screen : new int[]{176, 202, 252}) {
            for (int window = screen + TABS + 4 + 146 + 8; window < screen + 346; window++) {
                int left = SidePanelSlide.leftPos(window, screen, true, TABS, 0, KEYS);
                assertTrue(left >= 4 && left + screen + TABS + 4 + 146 <= window - 4, screen + " in " + window + ": " + left);
            }
        }
    }

    @Test
    void shortcutKeysKeepTheirRoomAtScaleFour() {
        assertEquals(54, SidePanelSlide.leftPos(480, 202, true, TABS, 0, KEYS));
        assertEquals(53, SidePanelSlide.leftPos(480, 252, true, TABS, 0, KEYS));
        assertEquals(29, SidePanelSlide.leftPos(480, 252, true, TABS, 0, 0));
    }

    @Test
    void standardWindowFitsTheWidestScreen() {
        assertEquals(1, SidePanelSlide.leftPos(426, 252, true, TABS, 0, KEYS));
        assertEquals(2, SidePanelSlide.leftPos(427, 252, true, TABS, 0, KEYS));
        assertEquals(86, SidePanelSlide.leftPos(425, 252, true, TABS, 0, KEYS));
    }

    @Test
    void windowTooNarrowForBothKeepsTheScreenCentred() {
        assertEquals(59, SidePanelSlide.leftPos(320, 202, true, TABS, 0, KEYS));
        assertEquals(84, SidePanelSlide.leftPos(370, 202, true, TABS, 0, KEYS));
    }

    @Test
    void keysOnTheRightMoveAwayFromThePanel() {
        var panel = new Rect2i(279, 16, 146, 170);
        assertEquals(NullShortcutController.Anchor.LEFT,
                NullShortcutController.visibleAnchor(NullShortcutController.Anchor.RIGHT, 54, 12, 202, 246, 5, TABS, panel));
        assertEquals(NullShortcutController.Anchor.RIGHT,
                NullShortcutController.visibleAnchor(NullShortcutController.Anchor.RIGHT, 139, 12, 202, 246, 5, TABS, null));
        assertEquals(NullShortcutController.Anchor.TOP,
                NullShortcutController.visibleAnchor(NullShortcutController.Anchor.LEFT, 20, 12, 202, 246, 5, TABS, panel));
    }
}
