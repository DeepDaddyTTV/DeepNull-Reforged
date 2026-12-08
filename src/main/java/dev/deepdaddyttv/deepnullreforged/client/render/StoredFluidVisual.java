package dev.deepdaddyttv.deepnullreforged.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.neoforged.neoforge.fluids.FluidStack;

public record StoredFluidVisual(TextureAtlasSprite sprite, int tint) {
    public static StoredFluidVisual of(FluidStack stack) {
        var model = Minecraft.getInstance().getModelManager().getFluidStateModelSet()
                .get(stack.getFluid().defaultFluidState());
        return fromModel(model, stack);
    }

    static StoredFluidVisual fromModel(FluidModel model, FluidStack stack) {
        var source = model.fluidTintSource();
        int tint = source == null ? 0xFFFFFFFF : source.colorAsStack(stack);
        return new StoredFluidVisual(model.stillMaterial().sprite(), tint);
    }
}
