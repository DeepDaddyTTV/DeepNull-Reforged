package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import dev.deepdaddyttv.deepnullreforged.block.DockFacing;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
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
        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D, 0.5D);
        // Stand the Null on the dock's cradle, whether the dock is on a floor, a wall or a ceiling.
        Direction facing = dock.getBlockState().hasProperty(DeepNullDockBlock.FACING)
                ? dock.getBlockState().getValue(DeepNullDockBlock.FACING)
                : Direction.UP;
        applyFacingPose(poseStack, facing);
        poseStack.translate(0.0D, -0.02D, 0.0D);
        // Turns around the dock's own axis, like a globe.
        poseStack.mulPose(Vector3f.YP.rotationDegrees(rotation));
        poseStack.scale(0.5F, 0.5F, 0.5F);
        minecraft.getItemRenderer().renderStatic(storedDeepNull, TransformType.NONE, packedLight, packedOverlay, poseStack, buffer, 0);
        poseStack.popPose();
    }

    /**
     * Turns a pose stack centred on the block the same way {@link DockFacing#turnPoint} turns a point: a quarter turn
     * around X tips the floor pose onto a wall, then a turn around Y faces it out from that wall.
     */
    static void applyFacingPose(PoseStack poseStack, Direction facing) {
        switch (facing) {
            case UP -> {
            }
            case DOWN -> poseStack.mulPose(Vector3f.XP.rotationDegrees(180.0F));
            default -> {
                float yaw = switch (facing) {
                    case SOUTH -> 180.0F;
                    case EAST -> -90.0F;
                    case WEST -> 90.0F;
                    default -> 0.0F;
                };
                if (yaw != 0.0F) {
                    poseStack.mulPose(Vector3f.YP.rotationDegrees(yaw));
                }
                poseStack.mulPose(Vector3f.XP.rotationDegrees(-90.0F));
            }
        }
    }
}
