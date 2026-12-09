package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import dev.deepdaddyttv.deepnullreforged.block.DockFacing;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class DeepNullDockRenderer implements BlockEntityRenderer<DeepNullDockBlockEntity, DeepNullDockRenderer.RenderState> {
    private final ItemModelResolver itemModelResolver;

    public DeepNullDockRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(
            DeepNullDockBlockEntity dock,
            RenderState state,
            float partialTick,
            Vec3 cameraPosition,
            ModelFeatureRenderer.CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(dock, state, partialTick, cameraPosition, breakProgress);
        state.item.clear();
        ItemStack storedDeepNull = dock.getStoredDeepNull();
        state.hasItem = !storedDeepNull.isEmpty();
        if (!state.hasItem) {
            return;
        }

        state.facing = dock.getBlockState().hasProperty(DeepNullDockBlock.FACING)
                ? dock.getBlockState().getValue(DeepNullDockBlock.FACING)
                : Direction.UP;
        state.rotation = ContainedSpin.dockedNullDegrees(System.currentTimeMillis(), DeepNullConfig.animateDockedNulls());
        itemModelResolver.updateForTopItem(state.item, storedDeepNull, ItemDisplayContext.NONE, dock.getLevel(), null, dock.getBlockPos().hashCode());
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        if (!state.hasItem) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D, 0.5D);
        // Stand the Null on the dock's cradle, whether the dock is on a floor, a wall or a ceiling.
        poseStack.mulPose(facingPose(state.facing));
        poseStack.translate(0.0D, -0.02D, 0.0D);
        // Turns around the dock's own axis, like a globe.
        poseStack.mulPose(Axis.YP.rotationDegrees(state.rotation));
        poseStack.scale(0.5F, 0.5F, 0.5F);
        state.item.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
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

    public static final class RenderState extends BlockEntityRenderState {
        private final ItemStackRenderState item = new ItemStackRenderState();
        private boolean hasItem;
        private float rotation;
        private Direction facing = Direction.UP;
    }
}
