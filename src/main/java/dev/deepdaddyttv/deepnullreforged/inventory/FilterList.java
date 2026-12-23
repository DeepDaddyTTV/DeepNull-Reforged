package dev.deepdaddyttv.deepnullreforged.inventory;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** The three lists of a Filter Upgrade. The order is the one the screen shows, and the one used on the network. */
public enum FilterList {
    /** May go into the Null. */
    ALLOWED("allowed", "Allowed", ChatFormatting.GREEN, 0xFF3FBF5F),
    /** Never goes into the Null, and is left alone. */
    BLOCKED("blocked", "Blocked", ChatFormatting.GOLD, 0xFFE08A2B),
    /** Destroyed instead of stored, but only if the rest of the filter lets it into the Null. */
    DISCARDED("discarded", "Discarded", ChatFormatting.RED, 0xFFD93636);

    private final String id;
    private final String tag;
    private final ChatFormatting textColor;
    private final int lineColor;

    FilterList(String id, String tag, ChatFormatting textColor, int lineColor) {
        this.id = id;
        this.tag = tag;
        this.textColor = textColor;
        this.lineColor = lineColor;
    }

    String tag() {
        return tag;
    }

    public ChatFormatting textColor() {
        return textColor;
    }

    public int lineColor() {
        return lineColor;
    }

    public Component displayName() {
        return Component.translatable("filter.list." + id);
    }

    /** What the list does, for items or for a DampNull's fluids. */
    public Component effect(boolean fluids) {
        return Component.translatable("filter.list." + id + (fluids ? ".fluid_effect" : ".effect"));
    }

    public static FilterList byId(int id) {
        FilterList[] values = values();
        return id < 0 || id >= values.length ? ALLOWED : values[id];
    }
}
