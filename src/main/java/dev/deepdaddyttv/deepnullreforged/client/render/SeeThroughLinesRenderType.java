package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

/**
 * Lines like vanilla {@link RenderType#lines()}, but with no depth test and no depth write, so they draw through
 * blocks. Used for the Null Controller's range and dock boxes while its highlight button is on.
 */
final class SeeThroughLinesRenderType extends RenderType {
    static final RenderType LINES = new SeeThroughLinesRenderType();

    private SeeThroughLinesRenderType() {
        super("deepnullreforged_controller_outline_see_through", DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES,
                1536, false, true,
                () -> {
                    RENDERTYPE_LINES_SHADER.setupRenderState();
                    DEFAULT_LINE.setupRenderState();
                    VIEW_OFFSET_Z_LAYERING.setupRenderState();
                    TRANSLUCENT_TRANSPARENCY.setupRenderState();
                    ITEM_ENTITY_TARGET.setupRenderState();
                    COLOR_WRITE.setupRenderState();
                    NO_CULL.setupRenderState();
                    NO_DEPTH_TEST.setupRenderState();
                },
                () -> {
                    NO_DEPTH_TEST.clearRenderState();
                    NO_CULL.clearRenderState();
                    COLOR_WRITE.clearRenderState();
                    ITEM_ENTITY_TARGET.clearRenderState();
                    TRANSLUCENT_TRANSPARENCY.clearRenderState();
                    VIEW_OFFSET_Z_LAYERING.clearRenderState();
                    DEFAULT_LINE.clearRenderState();
                    RENDERTYPE_LINES_SHADER.clearRenderState();
                });
    }
}
