package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

/**
 * The faint fill of the Null Controller's range box. 1.21.1's debugFilledBox is a triangle strip (quads sent to it
 * come out as stray triangles), and both it and debugQuads write depth, so the huge box hid every block entity drawn
 * after it, docked Nulls included. This one takes quads, blends, skips culling and writes colour only.
 */
final class RangeFillRenderType extends RenderType {
    static final RenderType FILL = new RangeFillRenderType();

    private RangeFillRenderType() {
        super("deepnullreforged_range_fill", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, true,
                () -> {
                    POSITION_COLOR_SHADER.setupRenderState();
                    TRANSLUCENT_TRANSPARENCY.setupRenderState();
                    NO_CULL.setupRenderState();
                    LEQUAL_DEPTH_TEST.setupRenderState();
                    COLOR_WRITE.setupRenderState();
                },
                () -> {
                    COLOR_WRITE.clearRenderState();
                    LEQUAL_DEPTH_TEST.clearRenderState();
                    NO_CULL.clearRenderState();
                    TRANSLUCENT_TRANSPARENCY.clearRenderState();
                    POSITION_COLOR_SHADER.clearRenderState();
                });
    }
}
