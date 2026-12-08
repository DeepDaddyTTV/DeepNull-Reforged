package dev.deepdaddyttv.deepnullreforged.compat;

/**
 * GUI depths for 1.19. Container slots draw their items with a blit offset of 100, so an item model reaches
 * about z 210 and vanilla draws the stack count at z 300. Newer versions draw items at z 150 and counts at
 * z 200, which is what the shared screen code was written for.
 */
public final class GuiDepth {
    /** Blit offset container screens use while drawing slot items. */
    public static final int SLOT_ITEM_OFFSET = 100;
    /** ItemRenderer.renderGuiItem lifts the model by 100 more and scales it by 16, so a block model's front face sits here. */
    public static final float SLOT_ITEM_FRONT = SLOT_ITEM_OFFSET + 100.0F + 8.0F;
    /** Where vanilla 1.19 draws a slot's stack count (renderGuiItemDecorations adds 200 to the blit offset). */
    public static final float SLOT_ITEM_COUNT = SLOT_ITEM_OFFSET + 200.0F;
    /** For panels and popups that must cover slot items and their counts. */
    public static final float ABOVE_SLOT_ITEMS = 310.0F;

    private GuiDepth() {
    }
}
