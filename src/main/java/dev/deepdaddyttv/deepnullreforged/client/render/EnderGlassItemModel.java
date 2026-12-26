package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.deepdaddyttv.deepnullreforged.integration.iris.IrisCompat;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The EnderNull: its frame, with the panes drawn by Minecraft's End portal effect. Shader packs draw that effect in
 * their own way or not at all, so while one is on, the panes use the still portal texture of the plain model instead.
 */
final class EnderGlassItemModel implements ItemModel {
    private final ItemModel still;
    private final ItemModel frame;
    private final ItemModel portalPanes;

    private EnderGlassItemModel(ItemModel still, ItemModel frame, ItemModel portalPanes) {
        this.still = still;
        this.frame = frame;
        this.portalPanes = portalPanes;
    }

    /**
     * @param still      the whole Null with the still texture on its panes
     * @param frame      the same Null with nothing on its panes
     * @param frameModel the model {@code frame} was baked from, for its display settings
     */
    static ItemModel bake(ItemModel still, ItemModel frame, Identifier frameModel, ItemModel.BakingContext context, Matrix4fc transformation) {
        ModelBaker baker = context.blockModelBaker();
        ResolvedModel resolved = baker.getModel(frameModel);
        ModelRenderProperties properties = ModelRenderProperties.fromResolvedModel(baker, resolved, resolved.getTopTextureSlots());
        return new EnderGlassItemModel(still, frame, new SpecialModelWrapper<>(new PortalPanes(), properties, transformation));
    }

    @Override
    public void update(
            ItemStackRenderState output,
            ItemStack item,
            ItemModelResolver resolver,
            ItemDisplayContext displayContext,
            @Nullable ClientLevel level,
            @Nullable ItemOwner owner,
            int seed
    ) {
        if (IrisCompat.isShaderPackInUse()) {
            still.update(output, item, resolver, displayContext, level, owner, seed);
            return;
        }
        frame.update(output, item, resolver, displayContext, level, owner, seed);
        portalPanes.update(output, item, resolver, displayContext, level, owner, seed);
        // Slots keep a drawn item until it changes; an animated one is drawn again every frame.
        output.setAnimated();
    }

    /** The outer and inner side of the five panes. The top of a Null is open. */
    private static final class PortalPanes implements NoDataSpecialModelRenderer {
        private static final List<Vector3fc> VERTICES = createVertices();

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, int overlayCoords, boolean hasFoil, int outlineColor) {
            collector.submitCustomGeometry(poseStack, RenderTypes.endPortal(), (pose, buffer) -> {
                for (Vector3fc vertex : VERTICES) {
                    buffer.addVertex(pose, vertex);
                }
            });
            if (outlineColor != 0) {
                // The portal effect has no outline of its own: a glowing Null would be outlined round the holes in its frame.
                collector.submitCustomGeometry(poseStack, RenderTypes.outline(AbstractEndPortalRenderer.END_SKY_LOCATION), (pose, buffer) -> {
                    for (Vector3fc vertex : VERTICES) {
                        buffer.addVertex(pose, vertex).setUv(0.0F, 0.0F).setColor(outlineColor);
                    }
                });
            }
        }

        @Override
        public void getExtents(Consumer<Vector3fc> output) {
            VERTICES.forEach(output);
        }

        private static List<Vector3fc> createVertices() {
            List<Vector3fc> vertices = new ArrayList<>();
            addPane(vertices, Direction.NORTH, 3, 3, 1, 13, 13, 2);
            addPane(vertices, Direction.SOUTH, 3, 3, 14, 13, 13, 15);
            addPane(vertices, Direction.WEST, 1, 3, 3, 2, 13, 13);
            addPane(vertices, Direction.EAST, 14, 3, 3, 15, 13, 13);
            addPane(vertices, Direction.DOWN, 3, 1, 3, 13, 2, 13);
            return List.copyOf(vertices);
        }

        /** Corners in sixteenths of a block, as in the model file. */
        private static void addPane(List<Vector3fc> vertices, Direction outside, float x1, float y1, float z1, float x2, float y2, float z2) {
            Vector3f from = new Vector3f(x1, y1, z1).div(16.0F);
            Vector3f to = new Vector3f(x2, y2, z2).div(16.0F);
            for (Direction face : List.of(outside, outside.getOpposite())) {
                for (int corner = 0; corner < 4; corner++) {
                    vertices.add(FaceInfo.fromFacing(face).getVertexInfo(corner).select(from, to));
                }
            }
        }
    }
}
