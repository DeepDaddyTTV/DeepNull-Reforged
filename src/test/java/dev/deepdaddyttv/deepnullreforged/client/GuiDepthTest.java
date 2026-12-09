package dev.deepdaddyttv.deepnullreforged.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class GuiDepthTest {
    @Test
    void storedCountsDrawInFrontOfSlotItems() {
        assertTrue(GuiDepth.SLOT_ITEM_COUNT > GuiDepth.SLOT_ITEM_FRONT, "a stored count must sit in front of the item model");
    }

    @Test
    void panelsDrawInFrontOfCounts() {
        assertTrue(GuiDepth.ABOVE_SLOT_ITEMS > GuiDepth.SLOT_ITEM_COUNT, "the Info panel and extraction popup must cover slot counts");
    }
}
