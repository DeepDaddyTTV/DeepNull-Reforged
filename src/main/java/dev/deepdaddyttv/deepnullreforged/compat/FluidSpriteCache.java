package dev.deepdaddyttv.deepnullreforged.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** Looks up fluid textures on the block atlas, as the later NeoForge helper does. */
public final class FluidSpriteCache {
    private FluidSpriteCache() {
    }

    public static TextureAtlasSprite getSprite(ResourceLocation texture) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
    }
}
