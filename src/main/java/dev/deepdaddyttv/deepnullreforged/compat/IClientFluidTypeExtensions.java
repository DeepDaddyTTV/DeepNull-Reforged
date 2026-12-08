package dev.deepdaddyttv.deepnullreforged.compat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidAttributes;
import net.minecraftforge.fluids.FluidStack;

/** The 1.19 client fluid lookups, served from 1.18.2 FluidAttributes. */
public final class IClientFluidTypeExtensions {
    private final FluidAttributes attributes;

    private IClientFluidTypeExtensions(FluidAttributes attributes) {
        this.attributes = attributes;
    }

    public static IClientFluidTypeExtensions of(Fluid fluid) {
        return new IClientFluidTypeExtensions(fluid.getAttributes());
    }

    public ResourceLocation getStillTexture() {
        return attributes.getStillTexture();
    }

    public ResourceLocation getStillTexture(FluidStack stack) {
        return attributes.getStillTexture(stack);
    }

    public ResourceLocation getFlowingTexture(FluidStack stack) {
        return attributes.getFlowingTexture(stack);
    }

    public int getTintColor() {
        return attributes.getColor();
    }

    public int getTintColor(FluidStack stack) {
        return attributes.getColor(stack);
    }
}
