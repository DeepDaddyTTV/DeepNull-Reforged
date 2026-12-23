package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalDouble;
import net.minecraft.client.renderer.RenderType;
import org.lwjgl.opengl.GL11;

/**
 * Lines like vanilla {@link RenderType#lines()}, but with no depth test and no depth write, so they draw through
 * blocks. Used for the Null Controller's range and dock boxes while its highlight button is on.
 */
final class SeeThroughLinesRenderType extends RenderType {
    /** The same width as {@link RenderType#lines()}, which grows with the window. */
    private static final LineStateShard LINE_WIDTH = new LineStateShard(OptionalDouble.empty());
    private static boolean depthTestWasOn;

    static final RenderType LINES = new SeeThroughLinesRenderType();

    private SeeThroughLinesRenderType() {
        super("deepnullreforged_controller_outline_see_through", DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES,
                1536, false, true,
                () -> {
                    RENDERTYPE_LINES_SHADER.setupRenderState();
                    LINE_WIDTH.setupRenderState();
                    VIEW_OFFSET_Z_LAYERING.setupRenderState();
                    TRANSLUCENT_TRANSPARENCY.setupRenderState();
                    ITEM_ENTITY_TARGET.setupRenderState();
                    COLOR_WRITE.setupRenderState();
                    NO_CULL.setupRenderState();
                    turnDepthTestOff();
                },
                () -> {
                    restoreDepthTest();
                    NO_CULL.clearRenderState();
                    COLOR_WRITE.clearRenderState();
                    ITEM_ENTITY_TARGET.clearRenderState();
                    TRANSLUCENT_TRANSPARENCY.clearRenderState();
                    VIEW_OFFSET_Z_LAYERING.clearRenderState();
                    LINE_WIDTH.clearRenderState();
                    RENDERTYPE_LINES_SHADER.clearRenderState();
                });
    }

    /**
     * Vanilla's NO_DEPTH_TEST changes nothing: it expects the test to be off already. Sodium or Iris can leave it on,
     * and then blocks hide the lines, so this turns it off.
     */
    private static void turnDepthTestOff() {
        depthTestWasOn = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        RenderSystem.disableDepthTest();
        RenderSystem.depthFunc(GL11.GL_ALWAYS);
    }

    private static void restoreDepthTest() {
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        if (depthTestWasOn) {
            RenderSystem.enableDepthTest();
        }
    }
}
