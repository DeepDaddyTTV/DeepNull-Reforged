package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NullShortcutRailPositionTest {
    @Test
    void railPositionCarriesOverToTheNextScreen() {
        String before = DeepNullConfig.shortcutRailPosition();
        try {
            DeepNullConfig.setShortcutRailPosition(NullShortcutController.Anchor.RIGHT.name());
            assertEquals(NullShortcutController.Anchor.RIGHT, NullShortcutController.savedAnchor());
            DeepNullConfig.setShortcutRailPosition(NullShortcutController.Anchor.GAP.name());
            assertEquals(NullShortcutController.Anchor.GAP, NullShortcutController.savedAnchor());
        } finally {
            DeepNullConfig.setShortcutRailPosition(before);
        }
    }

    @Test
    void unknownPositionsFallBackToTop() {
        assertEquals(NullShortcutController.Anchor.TOP, NullShortcutController.Anchor.parse("sideways"));
        assertEquals(NullShortcutController.Anchor.LEFT, NullShortcutController.Anchor.parse(" left "));
        assertEquals(NullShortcutController.Anchor.TOP, NullShortcutController.Anchor.parse(null));
    }
}
