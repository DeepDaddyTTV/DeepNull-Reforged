package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;

/** Stands the Null from the Style and Sync tabs on the Workbench's glass work surface. */
public final class NullWorkbenchRenderer implements BlockEntityRenderer<NullWorkbenchBlockEntity> {
    private static final float DISPLAY_SCALE = 0.85F;
    // The Null sits on the glass work surface of the main half.
    private static final double TABLETOP_Y = 14.0D / 16.0D;
    private static final double LEGACY_TABLETOP_Y = 12.0D / 16.0D;

    private BakedModel measuredModel;
    private double measuredMinY;

    public NullWorkbenchRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(NullWorkbenchBlockEntity workbench, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        BlockState state = workbench.getBlockState();
        ItemStack stack = workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT);
        if (stack.isEmpty() || state.getValue(NullWorkbenchBlock.PART) != NullWorkbenchPart.MAIN) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        BakedModel model = minecraft.getItemRenderer().getModel(stack, workbench.getLevel(), null, 0);
        if (model != measuredModel) {
            measuredMinY = fixedModelMinY(model);
            measuredModel = model;
        }

        Direction facing = state.getValue(NullWorkbenchBlock.FACING);
        boolean legacy = DeepNullConfig.replaceBlocksWithLegacy();
        // The original table: the Null sits across both halves.
        Direction extensionDirection = facing.getCounterClockWise();
        poseStack.pushPose();
        poseStack.translate(
                0.5D + (legacy ? extensionDirection.getStepX() : 0),
                displayCenterY(measuredMinY, legacy),
                0.5D + (legacy ? extensionDirection.getStepZ() : 0)
        );
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));
        poseStack.scale(DISPLAY_SCALE, DISPLAY_SCALE, DISPLAY_SCALE);
        minecraft.getItemRenderer().render(stack, ItemDisplayContext.FIXED, false, poseStack, buffer, packedLight, packedOverlay, model);
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(NullWorkbenchBlockEntity workbench) {
        // The display can be on the neighboring half, not inside the owning block.
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(NullWorkbenchBlockEntity workbench) {
        return displayBounds(workbench.getBlockPos(), workbench.getBlockState().getValue(NullWorkbenchBlock.FACING));
    }

    static AABB displayBounds(BlockPos mainPos, Direction facing) {
        return AABB.encapsulatingFullBlocks(mainPos, mainPos.relative(facing.getCounterClockWise()).above());
    }

    static double displayCenterY(double modelMinY, boolean legacy) {
        return (legacy ? LEGACY_TABLETOP_Y : TABLETOP_Y) + 0.01D - modelMinY * DISPLAY_SCALE;
    }

    /** The lowest point of the model as an item frame would show it, measured from its centre. */
    private static double fixedModelMinY(BakedModel model) {
        PoseStack poseStack = new PoseStack();
        BakedModel transformed = model.applyTransform(ItemDisplayContext.FIXED, poseStack, false);
        poseStack.translate(-0.5F, -0.5F, -0.5F);
        Matrix4f pose = poseStack.last().pose();
        float minY = Float.POSITIVE_INFINITY;
        if (!transformed.isCustomRenderer()) {
            RandomSource random = RandomSource.create(42L);
            minY = Math.min(minY, minY(transformed.getQuads(null, null, random), pose));
            for (Direction direction : Direction.values()) {
                minY = Math.min(minY, minY(transformed.getQuads(null, direction, random), pose));
            }
        }
        if (minY == Float.POSITIVE_INFINITY) {
            // Nulls are drawn by their own renderer, as a full cube.
            for (int corner = 0; corner < 8; corner++) {
                minY = Math.min(minY, pose.transformPosition(new Vector3f(corner & 1, corner >> 1 & 1, corner >> 2)).y);
            }
        }
        return minY;
    }

    private static float minY(List<BakedQuad> quads, Matrix4f pose) {
        int stride = DefaultVertexFormat.BLOCK.getVertexSize() / Integer.BYTES;
        float minY = Float.POSITIVE_INFINITY;
        for (BakedQuad quad : quads) {
            int[] vertices = quad.getVertices();
            for (int i = 0; i + 2 < vertices.length; i += stride) {
                Vector3f point = new Vector3f(Float.intBitsToFloat(vertices[i]), Float.intBitsToFloat(vertices[i + 1]), Float.intBitsToFloat(vertices[i + 2]));
                minY = Math.min(minY, pose.transformPosition(point).y);
            }
        }
        return minY;
    }
}
