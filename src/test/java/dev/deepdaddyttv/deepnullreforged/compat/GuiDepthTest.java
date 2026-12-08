package dev.deepdaddyttv.deepnullreforged.compat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuiDepthTest {
    @Test
    void storageCountsDrawInFrontOfSlotItems() {
        // A DeepNull storage count must sit in front of the item model, or only a sliver of it shows.
        assertTrue(GuiDepth.SLOT_ITEM_COUNT > GuiDepth.SLOT_ITEM_FRONT);
        assertEquals(300.0F, GuiDepth.SLOT_ITEM_COUNT, "Matches vanilla 1.19 slot counts");
    }

    @Test
    void panelsCoverSlotItemsAndCounts() {
        assertTrue(GuiDepth.ABOVE_SLOT_ITEMS > GuiDepth.SLOT_ITEM_COUNT);
    }
}
