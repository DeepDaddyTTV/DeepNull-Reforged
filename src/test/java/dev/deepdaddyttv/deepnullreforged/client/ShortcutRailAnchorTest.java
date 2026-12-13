package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShortcutRailAnchorTest {
    @Test
    void savedAnchorRoundTrips() {
        for (NullShortcutController.Anchor anchor : NullShortcutController.Anchor.values()) {
            DeepNullConfig.setShortcutRailAnchor(anchor.name());
            assertEquals(anchor, NullShortcutController.Anchor.parse(DeepNullConfig.shortcutRailAnchor()));
        }
        DeepNullConfig.setShortcutRailAnchor("TOP");
    }

    @Test
    void unknownAnchorFallsBackToTop() {
        assertEquals(NullShortcutController.Anchor.TOP, NullShortcutController.Anchor.parse("nonsense"));
        assertEquals(NullShortcutController.Anchor.TOP, NullShortcutController.Anchor.parse(null));
        assertEquals(NullShortcutController.Anchor.GAP, NullShortcutController.Anchor.parse("gap"));
    }
}
