package dev.deepdaddyttv.deepnullreforged.inventory;

import net.minecraft.network.chat.Component;

/** Mode of the Auto-Smelt filter. The Filter Upgrade uses {@link NullFilter} instead. */
public enum DeepNullFilterMode {
    WHITELIST("whitelist"),
    BLACKLIST("blacklist");

    private final String id;

    DeepNullFilterMode(String id) {
        this.id = id;
    }

    public Component displayName() {
        return Component.translatable("filter.mode." + id);
    }

    public static DeepNullFilterMode byId(int id) {
        return id == WHITELIST.ordinal() ? WHITELIST : BLACKLIST;
    }
}
