package dev.deepdaddyttv.deepnullreforged.client.render;

import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The still sprite and tint used to draw a stored fluid in tanks and on the held Null. */
public record StoredFluidVisual(@Nullable TextureAtlasSprite sprite, int tint) {
    private static final int FALLBACK_TINT = 0xFF3AA7FF;
    /** Vanilla's default water colour, used when there is no world to read the biome colour from. */
    static final int DEFAULT_WATER_TINT = 0xFF3F76E4;

    public static StoredFluidVisual of(FluidStack stack) {
        Minecraft minecraft = Minecraft.getInstance();
        if (stack.isEmpty() || minecraft == null) {
            return new StoredFluidVisual(null, FALLBACK_TINT);
        }
        FluidModel model = minecraft.getModelManager().getFluidStateModelSet().get(stack.getFluid().defaultFluidState());
        BlockPos pos = minecraft.player == null ? null : minecraft.player.blockPosition();
        return fromModel(model, stack.getFluid().defaultFluidState().createLegacyBlock(), minecraft.level, pos);
    }

    static StoredFluidVisual fromModel(@Nullable FluidModel model, @Nullable BlockState state) {
        return fromModel(model, state, null, null);
    }

    /**
     * Water's tint source has no colour of its own (it reads the biome), so outside a world it is white.
     * Use the colour where the player stands, or vanilla's default water colour.
     */
    static StoredFluidVisual fromModel(@Nullable FluidModel model, @Nullable BlockState state,
                                       @Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
        if (model == null) {
            return new StoredFluidVisual(null, FALLBACK_TINT);
        }
        var source = model.tintSource();
        int tint;
        if (source == null || state == null) {
            tint = 0xFFFFFFFF;
        } else if (level != null && pos != null) {
            tint = source.colorInWorld(state, level, pos);
        } else {
            tint = source.color(state);
        }
        if ((tint >>> 24) == 0) {
            tint |= 0xFF000000;
        }
        if (tint == 0xFFFFFFFF && source != null && state != null && state.getFluidState().is(FluidTags.WATER)) {
            tint = DEFAULT_WATER_TINT;
        }
        return new StoredFluidVisual(model.stillMaterial().sprite(), tint);
    }
}
