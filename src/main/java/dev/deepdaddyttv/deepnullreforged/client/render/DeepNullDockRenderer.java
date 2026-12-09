package dev.deepdaddyttv.deepnullreforged.client.render;


import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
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
        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D, 0.5D);
        // Stand the Null on the dock's cradle, whether the dock is on a floor, a wall or a ceiling.
        Direction facing = dock.getBlockState().hasProperty(DeepNullDockBlock.FACING)
                ? dock.getBlockState().getValue(DeepNullDockBlock.FACING)
                : Direction.UP;
        applyFacing(poseStack, facing);
        poseStack.translate(0.0D, -0.02D, 0.0D);
        // Turns around the dock's own axis, like a globe.
        poseStack.mulPose(Vector3f.YP.rotationDegrees(rotation));
        poseStack.scale(0.5F, 0.5F, 0.5F);
        minecraft.getItemRenderer().renderStatic(storedDeepNull, TransformType.NONE, packedLight, packedOverlay, poseStack, buffer, 0);
        poseStack.popPose();
    }

    /**
     * The same turn the blockstate gives the dock model (DOWN x=180, NORTH x=90, EAST x=90 y=90, SOUTH x=90 y=180,
     * WEST x=90 y=270). Block models apply a variant's x turn first, then y, both clockwise, as in DockFacing.
     */
    private static void applyFacing(PoseStack poseStack, Direction facing) {
        int x = facing == Direction.UP ? 0 : facing == Direction.DOWN ? 180 : 90;
        int y = switch (facing) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
        if (y != 0) {
            poseStack.mulPose(Vector3f.YP.rotationDegrees(-y));
        }
        if (x != 0) {
            poseStack.mulPose(Vector3f.XP.rotationDegrees(-x));
        }
    }
}
