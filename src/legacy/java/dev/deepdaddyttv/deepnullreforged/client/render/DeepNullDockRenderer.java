package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.util.math.vector.Vector3f;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.item.ItemStack;

/** Shows the docked Null above the dock, slowly turning unless the client config turns the animation off. */
public final class DeepNullDockRenderer extends TileEntityRenderer<DeepNullDockBlockEntity> {
    public DeepNullDockRenderer(TileEntityRendererDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public void render(DeepNullDockBlockEntity dock, float partialTick, MatrixStack pose, IRenderTypeBuffer buffers, int light, int overlay) {
        ItemStack stored = dock.getNull();
        if (stored.isEmpty()) return;
        // Turns upright around its vertical axis like a globe, one turn every 24 seconds; still, it faces 30 degrees round.
        float rotation = DeepNullConfig.animateDockedNulls() ? (System.currentTimeMillis() % 24_000L) * 0.015F : 30.0F;
        pose.pushPose();
        pose.translate(0.5D, 0.5D, 0.5D);
        // Stand the Null on the dock's cradle, whether the dock is on a floor, a wall or a ceiling.
        net.minecraft.block.BlockState state = dock.getBlockState();
        net.minecraft.util.Direction facing = state.hasProperty(dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock.FACING)
                ? state.getValue(dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock.FACING) : net.minecraft.util.Direction.UP;
        if (facing != net.minecraft.util.Direction.UP) {
            net.minecraft.util.math.vector.Matrix4f turn = facingPose(facing);
            pose.last().pose().multiply(turn);
            pose.last().normal().mul(new net.minecraft.util.math.vector.Matrix3f(turn));
        }
        pose.translate(0.0D, -0.02D, 0.0D);
        // Turns around the dock's own axis, like a globe.
        pose.mulPose(Vector3f.YP.rotationDegrees(rotation));
        pose.scale(0.5F, 0.5F, 0.5F);
        Minecraft.getInstance().getItemRenderer().renderStatic(stored, ItemCameraTransforms.TransformType.NONE, light, OverlayTexture.NO_OVERLAY, pose, buffers);
        pose.popPose();
    }

    /** The same turn the blockstate gives the dock model, built from DockFacing.turnPoint (row-major). */
    private static net.minecraft.util.math.vector.Matrix4f facingPose(net.minecraft.util.Direction facing) {
        double[] x = dev.deepdaddyttv.deepnullreforged.block.DockFacing.turnPoint(1.5D, 0.5D, 0.5D, facing);
        double[] y = dev.deepdaddyttv.deepnullreforged.block.DockFacing.turnPoint(0.5D, 1.5D, 0.5D, facing);
        double[] z = dev.deepdaddyttv.deepnullreforged.block.DockFacing.turnPoint(0.5D, 0.5D, 1.5D, facing);
        return new net.minecraft.util.math.vector.Matrix4f(new float[]{
                (float) (x[0] - 0.5D), (float) (y[0] - 0.5D), (float) (z[0] - 0.5D), 0.0F,
                (float) (x[1] - 0.5D), (float) (y[1] - 0.5D), (float) (z[1] - 0.5D), 0.0F,
                (float) (x[2] - 0.5D), (float) (y[2] - 0.5D), (float) (z[2] - 0.5D), 0.0F,
                0.0F, 0.0F, 0.0F, 1.0F});
    }
}
