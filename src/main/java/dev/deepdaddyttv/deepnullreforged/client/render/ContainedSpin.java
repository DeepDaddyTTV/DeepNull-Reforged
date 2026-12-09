package dev.deepdaddyttv.deepnullreforged.client.render;

import net.minecraft.client.renderer.block.model.ItemTransforms.TransformType;

/**
 * How far the item or fluid shown inside a Null has turned. The dock draws its Null with
 * {@link TransformType#NONE}; when docked Nulls are set not to animate, the contents hold still too.
 */
public final class ContainedSpin {
    private ContainedSpin() {
    }

    public static float degrees(TransformType displayContext, long millis, boolean animateDockedNulls) {
        if (displayContext == TransformType.NONE && !animateDockedNulls) {
            return 0.0F;
        }
        return (millis % 24_000L) * 0.015F;
    }
}
