package dev.deepdaddyttv.deepnullreforged.client.render;

import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.withSettings;

class StoredFluidVisualTest {
    @Test
    void stillSpriteIsUsedWithOrWithoutTint() {
        var sprite = mock(TextureAtlasSprite.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var material = new Material.Baked(sprite, false);
        var model = new FluidModel(null, material, null, null, null);
        assertEquals(new StoredFluidVisual(sprite, 0xFFFFFFFF), StoredFluidVisual.fromModel(model, null));

        var state = mock(BlockState.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        BlockTintSource tint = blockState -> 0x32709F;
        model = new FluidModel(null, material, null, null, tint);
        assertEquals(new StoredFluidVisual(sprite, 0xFF32709F), StoredFluidVisual.fromModel(model, state));
    }
}
