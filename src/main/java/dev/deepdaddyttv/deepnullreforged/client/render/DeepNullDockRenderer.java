package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import dev.deepdaddyttv.deepnullreforged.block.DockFacing;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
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
        poseStack.pushPose();
        Direction facing = dock.getBlockState().hasProperty(DeepNullDockBlock.FACING)
                ? dock.getBlockState().getValue(DeepNullDockBlock.FACING)
                : Direction.UP;
        poseStack.translate(0.5D, 0.5D, 0.5D);
        // Stand the Null on the dock's cradle, whether the dock is on a floor, a wall or a ceiling.
        poseStack.mulPoseMatrix(facingPose(facing));
        poseStack.translate(0.0D, -0.02D, 0.0D);
        // Turns around the dock's own axis, like a globe.
        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));
        poseStack.scale(0.5F, 0.5F, 0.5F);
        minecraft.getItemRenderer().renderStatic(storedDeepNull, ItemDisplayContext.NONE, packedLight, packedOverlay, poseStack, buffer, dock.getLevel(), 0);
        poseStack.popPose();
    }

    /** The same turn the blockstate gives the dock model, built from {@link DockFacing#turnPoint}. */
    private static Matrix4f facingPose(Direction facing) {
        Matrix4f pose = new Matrix4f();
        if (facing == Direction.UP) {
            return pose;
        }
        double[] x = DockFacing.turnPoint(1.5D, 0.5D, 0.5D, facing);
        double[] y = DockFacing.turnPoint(0.5D, 1.5D, 0.5D, facing);
        double[] z = DockFacing.turnPoint(0.5D, 0.5D, 1.5D, facing);
        pose.set(
                (float) (x[0] - 0.5D), (float) (x[1] - 0.5D), (float) (x[2] - 0.5D), 0.0F,
                (float) (y[0] - 0.5D), (float) (y[1] - 0.5D), (float) (y[2] - 0.5D), 0.0F,
                (float) (z[0] - 0.5D), (float) (z[1] - 0.5D), (float) (z[2] - 0.5D), 0.0F,
                0.0F, 0.0F, 0.0F, 1.0F);
        return pose;
    }
}
