package dev.deepdaddyttv.deepnullreforged.client;

/**
 * GUI depths for 1.20.1. AbstractContainerScreen.renderSlot lifts each slot by z 100 before drawing its item, and
 * GuiGraphics.renderItem draws the model at z 150 inside that, so a block model's front face reaches about z 258
 * and vanilla draws the stack count at z 300. Newer versions draw slot items without the extra 100, which is what
 * the shared screen code was written for.
 */
final class GuiDepth {
    /** renderSlot's lift for slot contents. */
    static final float SLOT_OFFSET = 100.0F;
    /** renderItem draws the model at z 150 and scales it by 16, so a full block's front face is 8 nearer. */
    static final float SLOT_ITEM_FRONT = SLOT_OFFSET + 150.0F + 8.0F;
    /** Same depth as vanilla slot counts, so a stored count draws over the item model. */
    static final float SLOT_ITEM_COUNT = SLOT_OFFSET + 200.0F;
    /** The Info panel and the custom extraction popup sit over slot items and their counts. */
    static final float ABOVE_SLOT_ITEMS = 400.0F;

    private GuiDepth() {
    }
}
