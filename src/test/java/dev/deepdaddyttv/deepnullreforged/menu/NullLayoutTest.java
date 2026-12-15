package dev.deepdaddyttv.deepnullreforged.menu;

import dev.deepdaddyttv.deepnullreforged.UiTheme;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class NullLayoutTest {
    @Test
    void legacyKeepsThe430Geometry() {
        NullLayout legacy = NullLayout.LEGACY;
        // 4.3.0: slots at 9 + col * 21, 19 + row * 21; inventory 28 + rows * 21; hotbar 95 + rows * 21;
        // height 141 + (rows - 1) * 21; widths 202 / 252 with the grid at 59 beside the energy column.
        for (int rows = 1; rows <= 6; rows++) {
            assertEquals(28 + rows * 21, legacy.inventoryY(rows));
            assertEquals(95 + rows * 21, legacy.hotbarY(rows));
            assertEquals(141 + (rows - 1) * 21, legacy.height(rows));
        }
        assertEquals(9, legacy.storageX(false));
        assertEquals(59, legacy.storageX(true));
        assertEquals(19, legacy.storageY());
        assertEquals(202, legacy.width(false));
        assertEquals(252, legacy.width(true));
    }

    @Test
    void vanillaMatchesAChestOfTheSameHeight() {
        NullLayout vanilla = NullLayout.VANILLA;
        // A vanilla chest with R rows is 176 x (114 + 18R); its inventory starts 13 px under the grid.
        for (int rows = 1; rows <= 6; rows++) {
            assertEquals(114 + rows * 18, vanilla.height(rows));
            assertEquals(31 + rows * 18, vanilla.inventoryY(rows));
            assertEquals(vanilla.inventoryY(rows) + 58, vanilla.hotbarY(rows));
        }
        assertEquals(176, vanilla.width(false));
        assertEquals(8, vanilla.storageX(false));
    }

    @Test
    void bothVanillaThemesShareOneLayout() {
        assertSame(NullLayout.LEGACY, NullLayout.of(UiTheme.LEGACY));
        assertSame(NullLayout.VANILLA, NullLayout.of(UiTheme.VANILLA));
        assertSame(NullLayout.VANILLA, NullLayout.of(UiTheme.VANILLA_DARK));
        assertSame(NullLayout.VANILLA, NullLayout.of(UiTheme.MODERN));
        assertSame(NullLayout.VANILLA, NullLayout.of(UiTheme.VANILLA_EXTRA_DARK));
    }

    @Test
    void reimaginedKeepsTheLegacyLayout() {
        assertSame(NullLayout.LEGACY, NullLayout.of(UiTheme.REIMAGINED));
    }

    @Test
    void themeButtonCyclesThroughEveryTheme() {
        assertEquals(UiTheme.LEGACY, UiTheme.REIMAGINED.next());
        assertEquals(UiTheme.MODERN, UiTheme.LEGACY.next());
        assertEquals(UiTheme.VANILLA, UiTheme.MODERN.next());
        assertEquals(UiTheme.VANILLA_DARK, UiTheme.VANILLA.next());
        assertEquals(UiTheme.VANILLA_EXTRA_DARK, UiTheme.VANILLA_DARK.next());
        assertEquals(UiTheme.REIMAGINED, UiTheme.VANILLA_EXTRA_DARK.next());
    }
}
