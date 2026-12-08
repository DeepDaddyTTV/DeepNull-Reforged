package dev.deepdaddyttv.deepnullreforged.client.render;

import dev.deepdaddyttv.deepnullreforged.client.ClientFluidRendering;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/** The still sprite and tint used to draw a stored fluid in tanks and on the held Null. */
public record StoredFluidVisual(@Nullable TextureAtlasSprite sprite, int tint) {
    private static final int FALLBACK_TINT = 0xFF3AA7FF;

    public static StoredFluidVisual of(FluidStack stack) {
        if (stack.isEmpty()) {
            return new StoredFluidVisual(null, FALLBACK_TINT);
        }
        return of(ClientFluidRendering.getStillSprite(stack), ClientFluidRendering.getTint(stack));
    }

    static StoredFluidVisual of(@Nullable TextureAtlasSprite sprite, int tint) {
        if ((tint >>> 24) == 0) {
            tint |= 0xFF000000;
        }
        return new StoredFluidVisual(sprite, tint);
    }
}
