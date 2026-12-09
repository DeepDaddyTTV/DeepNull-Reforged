package dev.deepdaddyttv.deepnullreforged.client;

/**
 * Tells real edits of the extraction amount box apart from the value-change calls Minecraft's EditBox makes on every
 * cursor move, such as a click in the field. Those repeat the shown text, and re-sending it would turn a Do not
 * extract slot (shown as its capacity) into a typed amount.
 */
final class ExtractionBoxEdits {
    private String last = "";

    /** Records text the screen put in the box itself. */
    void shown(String value) {
        last = value;
    }

    /** True when {@code value} differs from the last shown or accepted text; it then becomes the last text. */
    boolean accept(String value) {
        if (value.equals(last)) {
            return false;
        }
        last = value;
        return true;
    }
}
