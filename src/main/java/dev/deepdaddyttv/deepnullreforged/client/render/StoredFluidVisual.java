package dev.deepdaddyttv.deepnullreforged.client.render;

import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The still sprite and tint used to draw a stored fluid in tanks and on the held Null. */
public record StoredFluidVisual(@Nullable TextureAtlasSprite sprite, int tint) {
    private static final int FALLBACK_TINT = 0xFF3AA7FF;

    public static StoredFluidVisual of(FluidStack stack) {
        Minecraft minecraft = Minecraft.getInstance();
        if (stack.isEmpty() || minecraft == null) {
            return new StoredFluidVisual(null, FALLBACK_TINT);
        }
        FluidModel model = minecraft.getModelManager().getFluidStateModelSet().get(stack.getFluid().defaultFluidState());
        return fromModel(model, stack.getFluid().defaultFluidState().createLegacyBlock());
    }

    static StoredFluidVisual fromModel(@Nullable FluidModel model, @Nullable BlockState state) {
        if (model == null) {
            return new StoredFluidVisual(null, FALLBACK_TINT);
        }
        var source = model.tintSource();
        int tint = source == null || state == null ? 0xFFFFFFFF : source.color(state);
        if ((tint >>> 24) == 0) {
            tint |= 0xFF000000;
        }
        return new StoredFluidVisual(model.stillMaterial().sprite(), tint);
    }
}
