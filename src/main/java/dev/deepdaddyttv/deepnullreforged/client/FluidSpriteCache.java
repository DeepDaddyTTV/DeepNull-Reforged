package dev.deepdaddyttv.deepnullreforged.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** Block-atlas sprite lookup for fluid textures. */
public final class FluidSpriteCache {
    private FluidSpriteCache() {
    }

    public static TextureAtlasSprite getSprite(ResourceLocation texture) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture);
    }
}
