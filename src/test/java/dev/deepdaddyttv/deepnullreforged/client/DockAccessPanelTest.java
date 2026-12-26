package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.client.theme.ThemedParts;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DockAccessPanelTest {
    @Test
    void unlinkButtonStaysClearOfThePanelsBottomEdge() {
        assertTrue(DockAccessPanel.unlinkY(0) + DockAccessPanel.BUTTON_H <= ThemedParts.SIDE_PANEL_HEIGHT - 8);
    }
}
