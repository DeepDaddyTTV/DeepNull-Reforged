package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Displays the Null currently in the workbench on the glass work surface of its main half. */
public final class NullWorkbenchRenderer implements BlockEntityRenderer<NullWorkbenchBlockEntity> {
    private static final float DISPLAY_SCALE = 0.85F;
    private static final double TABLETOP_Y = 14.0D / 16.0D;
    private static final double LEGACY_TABLETOP_Y = 12.0D / 16.0D;
    // A full-cube item model in the FIXED context spans -0.25..0.25 before scaling; rest its base on the tabletop.
    private static final double FIXED_MODEL_MIN_Y = -0.25D;

    public NullWorkbenchRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(NullWorkbenchBlockEntity workbench, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        BlockState state = workbench.getBlockState();
        if (!state.hasProperty(NullWorkbenchBlock.FACING)
                || state.getValue(NullWorkbenchBlock.PART) != NullWorkbenchPart.MAIN) {
            return;
        }
        ItemStack stack = workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT);
        if (stack.isEmpty() || workbench.getLevel() == null) {
            return;
        }

        Direction facing = state.getValue(NullWorkbenchBlock.FACING);
        boolean legacy = DeepNullConfig.replaceBlocksWithLegacy();
        // The original table shows the Null on its second half.
        BlockPos displayPos = legacy ? workbench.getBlockPos().relative(facing.getCounterClockWise()) : workbench.getBlockPos();
        int light = LevelRenderer.getLightColor(workbench.getLevel(), displayPos.above());

        poseStack.pushPose();
        poseStack.translate(
                0.5D + displayPos.getX() - workbench.getBlockPos().getX(),
                (legacy ? LEGACY_TABLETOP_Y : TABLETOP_Y) + 0.01D - FIXED_MODEL_MIN_Y * DISPLAY_SCALE,
                0.5D + displayPos.getZ() - workbench.getBlockPos().getZ()
        );
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));
        poseStack.scale(DISPLAY_SCALE, DISPLAY_SCALE, DISPLAY_SCALE);
        Minecraft.getInstance().getItemRenderer().renderStatic(
                stack, ItemDisplayContext.FIXED, light, packedOverlay, poseStack, buffer, workbench.getLevel(), workbench.getBlockPos().hashCode());
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(NullWorkbenchBlockEntity workbench) {
        // The display reaches above the owning block, and the original table shows it on the neighboring half.
        return true;
    }
}
