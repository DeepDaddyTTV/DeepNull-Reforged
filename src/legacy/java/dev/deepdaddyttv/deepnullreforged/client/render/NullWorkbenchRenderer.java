package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.util.math.vector.Vector3f;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Direction;
import net.minecraft.item.ItemStack;
import net.minecraft.block.BlockState;

/** Shows the Null in the workbench on the tabletop of the extension half. */
public final class NullWorkbenchRenderer extends TileEntityRenderer<NullWorkbenchBlockEntity> {
    private static final float DISPLAY_SCALE = 0.85F;
    // Tabletop height plus half the Null's height in the fixed display (a full cube at half scale).
    private static final double CENTER_Y = 12.0D / 16.0D + 0.01D + 0.25D * DISPLAY_SCALE;

    public NullWorkbenchRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public void render(NullWorkbenchBlockEntity workbench, float partialTick, MatrixStack pose, IRenderTypeBuffer buffers, int light, int overlay) {
        BlockState state = workbench.getBlockState();
        if (!(state.getBlock() instanceof NullWorkbenchBlock) || state.getValue(NullWorkbenchBlock.PART) != NullWorkbenchPart.MAIN) return;
        ItemStack stack = workbench.getStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT);
        if (stack.isEmpty()) return;
        Direction facing = state.getValue(NullWorkbenchBlock.FACING);
        Direction extension = NullWorkbenchBlock.extensionDirection(facing);
        int displayLight = workbench.getLevel() == null ? light
                : WorldRenderer.getLightColor(workbench.getLevel(), workbench.getBlockPos().relative(extension).above());
        pose.pushPose();
        pose.translate(0.5D + extension.getStepX(), CENTER_Y, 0.5D + extension.getStepZ());
        pose.mulPose(Vector3f.YP.rotationDegrees(180.0F - facing.toYRot()));
        pose.scale(DISPLAY_SCALE, DISPLAY_SCALE, DISPLAY_SCALE);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemCameraTransforms.TransformType.FIXED, displayLight,
                OverlayTexture.NO_OVERLAY, pose, buffers);
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(NullWorkbenchBlockEntity workbench) {
        // The display is on the neighbouring half, not inside the owning block.
        return true;
    }
}
