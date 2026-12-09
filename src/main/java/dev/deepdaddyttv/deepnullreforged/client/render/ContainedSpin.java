package dev.deepdaddyttv.deepnullreforged.client.render;

import net.minecraft.world.item.ItemDisplayContext;

/**
 * How far the item or fluid shown inside a Null has turned. The dock draws its Null with
 * {@link ItemDisplayContext#NONE}; when docked Nulls are set not to animate, the contents hold still too.
 */
public final class ContainedSpin {
    private ContainedSpin() {
    }

    public static float degrees(ItemDisplayContext displayContext, long millis, boolean animateDockedNulls) {
        if (displayContext == ItemDisplayContext.NONE && !animateDockedNulls) {
            return 0.0F;
        }
        return (millis % 24_000L) * 0.015F;
    }

    /** A docked Null turns upright around the vertical axis, one turn every 24 seconds; still, it faces 30 degrees round. */
    public static float dockedNullDegrees(long millis, boolean animateDockedNulls) {
        return animateDockedNulls ? (millis % 24_000L) * 0.015F : 30.0F;
    }
}
