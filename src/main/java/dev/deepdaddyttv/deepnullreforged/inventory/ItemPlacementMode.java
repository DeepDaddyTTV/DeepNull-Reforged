package dev.deepdaddyttv.deepnullreforged.inventory;

import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;

/** Per-slot amount kept back when placing or using the selected item from a held Null. */
public enum ItemPlacementMode {
    KEEP_ALL(Integer.MAX_VALUE, "dn.not_place.desc", null),
    KEEP_1(1, "dn.place_all_but.desc", 1),
    KEEP_16(16, "dn.place_all_but.desc", 16),
    KEEP_64(64, "dn.place_all_but.desc", 64),
    KEEP_NONE(0, "dn.place_all.desc", null);

    private final int keptAmount;
    private final String translationKey;
    private final Integer numericSuffix;

    ItemPlacementMode(int keptAmount, String translationKey, Integer numericSuffix) {
        this.keptAmount = keptAmount;
        this.translationKey = translationKey;
        this.numericSuffix = numericSuffix;
    }

    public int keptAmount() {
        return keptAmount;
    }

    public Component tooltip() {
        MutableComponent base = new TranslatableComponent(translationKey);
        if (numericSuffix != null) return base.append(" " + numericSuffix);
        return this == KEEP_ALL ? new TranslatableComponent("dn.do.desc").append(" ").append(base) : base;
    }

    public ItemPlacementMode cycle(boolean forward) {
        ItemPlacementMode[] values = values();
        int next = forward ? (ordinal() + 1) % values.length : Math.floorMod(ordinal() - 1, values.length);
        return values[next];
    }
}
