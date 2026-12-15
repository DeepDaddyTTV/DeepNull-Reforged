package dev.deepdaddyttv.deepnullreforged.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

/** The still sprite and tint a stored fluid is drawn with. */
public record StoredFluidVisual(TextureAtlasSprite sprite, int tint) {
    public static StoredFluidVisual of(FluidStack stack) {
        IClientFluidTypeExtensions client = IClientFluidTypeExtensions.of(stack.getFluid());
        ResourceLocation still = client.getStillTexture(stack);
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(still == null ? ResourceLocation.withDefaultNamespace("block/water_still") : still);
        int tint = client.getTintColor(stack);
        return new StoredFluidVisual(sprite, tint == 0 ? 0xFF3AA7FF : tint | 0xFF000000);
    }
}
