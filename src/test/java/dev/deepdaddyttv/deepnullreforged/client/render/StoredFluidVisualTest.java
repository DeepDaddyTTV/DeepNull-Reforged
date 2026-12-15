package dev.deepdaddyttv.deepnullreforged.client.render;

import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.fluid.FluidTintSource;
import net.neoforged.neoforge.fluids.FluidStack;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.withSettings;

class StoredFluidVisualTest {
    @Test
    void stillSpriteIsUsedWithOrWithoutStackTint() {
        var sprite = mock(TextureAtlasSprite.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var material = new Material.Baked(sprite, false);
        var model = new FluidModel(null, material, null, null, null, null);
        assertEquals(new StoredFluidVisual(sprite, 0xFFFFFFFF), StoredFluidVisual.fromModel(model, null));

        var tint = new FluidTintSource() {
            @Override
            public int color(FluidState state) {
                throw new AssertionError("The state tint ignores stack components");
            }

            @Override
            public <T extends net.minecraft.core.TypedInstance<net.minecraft.world.level.material.Fluid> & net.minecraft.core.component.DataComponentGetter> int colorAsStack(T stack) {
                return 0xA032709F;
            }
        };
        model = new FluidModel(null, material, null, null, tint, null);
        assertEquals(new StoredFluidVisual(sprite, 0xA032709F), StoredFluidVisual.fromModel(model, null));
    }
}
