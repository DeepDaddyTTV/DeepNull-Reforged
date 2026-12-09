package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import dev.deepdaddyttv.deepnullreforged.block.DockFacing;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import com.mojang.math.Matrix4f;
import net.minecraft.core.Direction;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.block.model.ItemTransforms.TransformType;
import net.minecraft.world.item.ItemStack;

public final class DeepNullDockRenderer implements BlockEntityRenderer<DeepNullDockBlockEntity> {
    public DeepNullDockRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(DeepNullDockBlockEntity dock, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        ItemStack storedDeepNull = dock.getStoredDeepNull();
        if (storedDeepNull.isEmpty()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        float rotation = ContainedSpin.dockedNullDegrees(Util.getMillis(), DeepNullConfig.animateDockedNulls());
        Direction facing = dock.getBlockState().hasProperty(DeepNullDockBlock.FACING)
                ? dock.getBlockState().getValue(DeepNullDockBlock.FACING)
                : Direction.UP;
        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D, 0.5D);
        // Stand the Null on the dock's cradle, whether the dock is on a floor, a wall or a ceiling.
        Matrix4f turn = facingPose(facing);
        poseStack.last().pose().multiply(turn);
        poseStack.last().normal().mul(new com.mojang.math.Matrix3f(turn));
        poseStack.translate(0.0D, -0.02D, 0.0D);
        // Turns around the dock's own axis, like a globe.
        poseStack.mulPose(Vector3f.YP.rotationDegrees(rotation));
        poseStack.scale(0.5F, 0.5F, 0.5F);
        minecraft.getItemRenderer().renderStatic(storedDeepNull, TransformType.NONE, packedLight, packedOverlay, poseStack, buffer, 0);
        poseStack.popPose();
    }

    /** The same turn the blockstate gives the dock model, built from {@link DockFacing#turnPoint}. */
    private static Matrix4f facingPose(Direction facing) {
        Matrix4f pose = new Matrix4f();
        pose.setIdentity();
        if (facing == Direction.UP) {
            return pose;
        }
        double[] x = DockFacing.turnPoint(1.5D, 0.5D, 0.5D, facing);
        double[] y = DockFacing.turnPoint(0.5D, 1.5D, 0.5D, facing);
        double[] z = DockFacing.turnPoint(0.5D, 0.5D, 1.5D, facing);
        // Columns are where the floor pose's x, y and z axes end up (loadTransposed reads row by row).
        pose.loadTransposed(java.nio.FloatBuffer.wrap(new float[]{
                (float) (x[0] - 0.5D), (float) (y[0] - 0.5D), (float) (z[0] - 0.5D), 0.0F,
                (float) (x[1] - 0.5D), (float) (y[1] - 0.5D), (float) (z[1] - 0.5D), 0.0F,
                (float) (x[2] - 0.5D), (float) (y[2] - 0.5D), (float) (z[2] - 0.5D), 0.0F,
                0.0F, 0.0F, 0.0F, 1.0F}));
        return pose;
    }
}
