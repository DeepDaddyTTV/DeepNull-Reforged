package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.integration.iris.IrisCompat;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The EnderNull's panes, drawn by Minecraft's End portal effect around a frame model with nothing on its panes. Shader
 * packs draw that effect in their own way or not at all, so while one is on, the plain model with the still portal
 * texture is used instead.
 */
final class EnderGlass {
    /** The styled EnderNull with nothing on its panes. */
    static final ModelResourceLocation FRAME_MODEL = ModelResourceLocation.standalone(DeepNullReforged.id("item/deep_null_ender_frame_styled"));
    private static final List<Vector3f> VERTICES = createVertices();

    private EnderGlass() {
    }

    static boolean usesPortalEffect() {
        return !IrisCompat.isShaderPackInUse();
    }

    static void render(PoseStack poseStack, MultiBufferSource buffer) {
        VertexConsumer consumer = buffer.getBuffer(PortalGlass.TYPE);
        PoseStack.Pose pose = poseStack.last();
        for (Vector3f vertex : VERTICES) {
            consumer.addVertex(pose, vertex).setUv(0.0F, 0.0F);
        }
    }

    /** The outer and inner side of the five panes. The top of a Null is open. */
    private static List<Vector3f> createVertices() {
        List<Vector3f> vertices = new ArrayList<>();
        addPane(vertices, Direction.NORTH, 3, 3, 1, 13, 13, 2);
        addPane(vertices, Direction.SOUTH, 3, 3, 14, 13, 13, 15);
        addPane(vertices, Direction.WEST, 1, 3, 3, 2, 13, 13);
        addPane(vertices, Direction.EAST, 14, 3, 3, 15, 13, 13);
        addPane(vertices, Direction.DOWN, 3, 1, 3, 13, 2, 13);
        return List.copyOf(vertices);
    }

    /** Corners in sixteenths of a block, as in the model file. */
    private static void addPane(List<Vector3f> vertices, Direction outside, float x1, float y1, float z1, float x2, float y2, float z2) {
        float[] sides = new float[Direction.values().length];
        sides[FaceInfo.Constants.MIN_X] = x1 / 16.0F;
        sides[FaceInfo.Constants.MIN_Y] = y1 / 16.0F;
        sides[FaceInfo.Constants.MIN_Z] = z1 / 16.0F;
        sides[FaceInfo.Constants.MAX_X] = x2 / 16.0F;
        sides[FaceInfo.Constants.MAX_Y] = y2 / 16.0F;
        sides[FaceInfo.Constants.MAX_Z] = z2 / 16.0F;
        for (Direction face : List.of(outside, outside.getOpposite())) {
            for (int corner = 0; corner < 4; corner++) {
                FaceInfo.VertexInfo info = FaceInfo.fromFacing(face).getVertexInfo(corner);
                vertices.add(new Vector3f(sides[info.xFace], sides[info.yFace], sides[info.zFace]));
            }
        }
    }

    /**
     * Like {@link RenderType#endPortal()}, but it counts for the outline of glowing entities, which would otherwise run
     * round the holes in the frame. Only that outline reads the texture coordinates.
     */
    private static final class PortalGlass extends RenderType {
        static final RenderType TYPE = RenderType.create("deepnullreforged_ender_glass",
                DefaultVertexFormat.POSITION, VertexFormat.Mode.QUADS, 1536, false, false,
                RenderType.CompositeState.builder()
                        .setShaderState(RENDERTYPE_END_PORTAL_SHADER)
                        .setTextureState(MultiTextureStateShard.builder()
                                .add(TheEndPortalRenderer.END_SKY_LOCATION, false, false)
                                .add(TheEndPortalRenderer.END_PORTAL_LOCATION, false, false)
                                .build())
                        .createCompositeState(true));

        private PortalGlass(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
        }
    }
}
