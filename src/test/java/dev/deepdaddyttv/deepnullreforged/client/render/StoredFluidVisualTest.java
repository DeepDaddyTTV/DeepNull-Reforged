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
    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() {
        dev.deepdaddyttv.deepnullreforged.testutil.MinecraftBootstrap.ensureBootstrapped();
    }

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

    @Test
    void biomeTintedFluidUsesTheWorldColour() {
        var sprite = mock(TextureAtlasSprite.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var material = new Material.Baked(sprite, false);
        var state = mock(BlockState.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var level = mock(net.minecraft.client.renderer.block.BlockAndTintGetter.class, withSettings().mockMaker(MockMakers.PROXY));
        BlockTintSource water = new BlockTintSource() {
            @Override
            public int color(BlockState blockState) {
                return -1;
            }

            @Override
            public int colorInWorld(BlockState blockState, net.minecraft.client.renderer.block.BlockAndTintGetter getter, net.minecraft.core.BlockPos pos) {
                return 0x3F76E4;
            }
        };
        var model = new FluidModel(null, material, null, null, water);
        assertEquals(new StoredFluidVisual(sprite, 0xFF3F76E4),
                StoredFluidVisual.fromModel(model, state, level, net.minecraft.core.BlockPos.ZERO));
    }
}
