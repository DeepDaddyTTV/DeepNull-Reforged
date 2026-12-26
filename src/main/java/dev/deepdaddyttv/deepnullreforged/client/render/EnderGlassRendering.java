package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.deepdaddyttv.deepnullreforged.integration.iris.IrisCompat;
import dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;

/**
 * The EnderNull's panes, drawn by Minecraft's End portal effect in place of the still portal texture its model has.
 * Shader packs draw that effect in their own way or not at all, so while one is on, the still texture stays.
 */
final class EnderGlassRendering {
    private static final ResourceLocation STILL_TEXTURE = ResourceLocation.withDefaultNamespace("entity/end_portal");

    private EnderGlassRendering() {
    }

    /** Whether this design's panes should be drawn with {@link #renderPanes} right now, and left out of its model. */
    static boolean replacesPanes(StyleGlassVariant variant) {
        return variant == StyleGlassVariant.ENDER && !IrisCompat.isShaderPackInUse();
    }

    static boolean isPane(BakedQuad quad) {
        return STILL_TEXTURE.equals(quad.getSprite().contents().name());
    }

    static void renderPanes(BakedModel model, PoseStack poseStack, MultiBufferSource buffer) {
        VertexConsumer consumer = buffer.getBuffer(RenderType.endPortal());
        PoseStack.Pose pose = poseStack.last();
        RandomSource random = RandomSource.create(42L);
        for (Direction direction : Direction.values()) {
            renderPanes(model, direction, random, pose, consumer);
        }
        renderPanes(model, null, random, pose, consumer);
    }

    private static void renderPanes(BakedModel model, Direction direction, RandomSource random, PoseStack.Pose pose, VertexConsumer consumer) {
        for (BakedQuad quad : model.getQuads(null, direction, random)) {
            if (!isPane(quad)) {
                continue;
            }
            // Four corners, each starting with its position. The effect needs nothing else.
            int[] vertices = quad.getVertices();
            int stride = vertices.length / 4;
            for (int corner = 0; corner < 4; corner++) {
                int offset = corner * stride;
                consumer.addVertex(pose, Float.intBitsToFloat(vertices[offset]), Float.intBitsToFloat(vertices[offset + 1]),
                        Float.intBitsToFloat(vertices[offset + 2]));
            }
        }
    }
}
