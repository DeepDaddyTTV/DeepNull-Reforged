package dev.deepdaddyttv.deepnullreforged.recovery;

import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DenNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DripNullItem;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public enum NullSnapshotType {
    DEEP("DeepNull", "DeepNull"),
    DAMP("DeepNull", "DampNull"),
    DRIP("DripNull", "DripNull"),
    DEN("DenNull", "DenNull");

    private final String rootTag;
    private final String displayName;

    NullSnapshotType(String rootTag, String displayName) {
        this.rootTag = rootTag;
        this.displayName = displayName;
    }

    public String rootTag() {
        return rootTag;
    }

    public String displayName() {
        return displayName;
    }

    public static @Nullable NullSnapshotType fromStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.getItem() instanceof DampNullItem) {
            return DAMP;
        }
        if (stack.getItem() instanceof DeepNullItem) {
            return DEEP;
        }
        if (stack.getItem() instanceof DripNullItem) {
            return DRIP;
        }
        if (stack.getItem() instanceof DenNullItem) {
            return DEN;
        }
        return null;
    }
}
