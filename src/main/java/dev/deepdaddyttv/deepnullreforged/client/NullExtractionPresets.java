package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;

import java.util.Arrays;
import java.util.List;

/** The custom extraction editor's slider stops (main line). */
public final class NullExtractionPresets {
    private static final List<ItemExtractionMode> STOPS = Arrays.asList(
            ItemExtractionMode.KEEP_NONE,
            ItemExtractionMode.KEEP_1,
            ItemExtractionMode.KEEP_16,
            ItemExtractionMode.KEEP_64,
            ItemExtractionMode.KEEP_ALL
    );

    private NullExtractionPresets() {
    }

    public static int stopCount() {
        return STOPS.size();
    }

    public static ItemExtractionMode modeAt(int index) {
        return STOPS.get(Math.max(0, Math.min(STOPS.size() - 1, index)));
    }

    public static int indexOf(ItemExtractionMode mode, int customAmount) {
        if (mode == ItemExtractionMode.CUSTOM) {
            if (customAmount <= 0) return 0;
            if (customAmount <= 1) return 1;
            if (customAmount <= 16) return 2;
            if (customAmount <= 64) return 3;
            return 4;
        }
        int index = STOPS.indexOf(mode);
        return Math.max(index, 0);
    }

    public static int amountFor(ItemExtractionMode mode, int capacity) {
        switch (mode) {
            case KEEP_NONE: return 0;
            case KEEP_1: return 1;
            case KEEP_16: return 16;
            case KEEP_64: return 64;
            case KEEP_ALL: return Math.max(0, capacity);
            default: throw new IllegalArgumentException("CUSTOM requires an explicit amount");
        }
    }

    public static ItemExtractionMode modeForTypedAmount(int amount) {
        switch (Math.max(0, amount)) {
            case 0: return ItemExtractionMode.KEEP_NONE;
            case 1: return ItemExtractionMode.KEEP_1;
            case 16: return ItemExtractionMode.KEEP_16;
            case 64: return ItemExtractionMode.KEEP_64;
            default: return ItemExtractionMode.CUSTOM;
        }
    }
}
