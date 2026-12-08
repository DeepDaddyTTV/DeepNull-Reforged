package dev.deepdaddyttv.deepnullreforged.inventory;

import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;

/** Per-slot amount kept back from automation and hand extraction; main-line protocol ids. */
public enum ItemExtractionMode {
    KEEP_ALL(1, Integer.MAX_VALUE, "dn.not_extract.desc", null),
    KEEP_1(2, 1, "dn.extract_all_but.desc", 1),
    KEEP_16(3, 16, "dn.extract_all_but.desc", 16),
    KEEP_64(4, 64, "dn.extract_all_but.desc", 64),
    KEEP_NONE(5, 0, "dn.extract_all.desc", null),
    CUSTOM(6, -1, "dn.extract_all_but.desc", null);

    private static final ItemExtractionMode[] CYCLE_VALUES = {KEEP_ALL, KEEP_1, KEEP_16, KEEP_64, KEEP_NONE};

    private final int protocolId;
    private final int keptAmount;
    private final String translationKey;
    private final Integer numericSuffix;

    ItemExtractionMode(int protocolId, int keptAmount, String translationKey, Integer numericSuffix) {
        this.protocolId = protocolId;
        this.keptAmount = keptAmount;
        this.translationKey = translationKey;
        this.numericSuffix = numericSuffix;
    }

    public int keptAmount() {
        return keptAmount;
    }

    public int protocolId() {
        return protocolId;
    }

    public static ItemExtractionMode byProtocolId(int id) {
        for (ItemExtractionMode mode : values()) {
            if (mode.protocolId == id) return mode;
        }
        return null;
    }

    public Component tooltip(int amountOverride) {
        MutableComponent base = new TranslatableComponent(translationKey);
        if (this == CUSTOM) return base.append(" " + Math.max(0, amountOverride));
        if (numericSuffix != null) return base.append(" " + numericSuffix);
        return this == KEEP_ALL ? new TranslatableComponent("dn.do.desc").append(" ").append(base) : base;
    }

    public ItemExtractionMode cycle(boolean forward) {
        int index = cycleIndex(this, forward);
        int next = forward ? (index + 1) % CYCLE_VALUES.length : Math.floorMod(index - 1, CYCLE_VALUES.length);
        return CYCLE_VALUES[next];
    }

    public static int cycleIndex(ItemExtractionMode mode, boolean forwardFromCustom) {
        if (mode == CUSTOM) return forwardFromCustom ? CYCLE_VALUES.length - 1 : 3;
        for (int index = 0; index < CYCLE_VALUES.length; index++) {
            if (CYCLE_VALUES[index] == mode) return index;
        }
        return 0;
    }
}
