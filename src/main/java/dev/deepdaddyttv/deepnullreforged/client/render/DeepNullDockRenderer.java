package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import dev.deepdaddyttv.deepnullreforged.block.DockFacing;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemStack;

/** Shows the docked Null above the dock, slowly turning unless the client config turns the animation off. */
public final class DeepNullDockRenderer extends BlockEntityRenderer<DeepNullDockBlockEntity> {
    public DeepNullDockRenderer(BlockEntityRenderDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public void render(DeepNullDockBlockEntity dock, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ItemStack stored = dock.getNull();
        if (stored.isEmpty()) return;
        // Turns upright around its vertical axis like a globe, one turn every 24 seconds; still, it faces 30 degrees round.
        float rotation = DeepNullConfig.animateDockedNulls() ? (System.currentTimeMillis() % 24_000L) * 0.015F : 30.0F;
        pose.pushPose();
        pose.translate(0.5D, 0.5D, 0.5D);
        // Stand the Null on the dock's cradle, whether the dock is on a floor, a wall or a ceiling.
        net.minecraft.world.level.block.state.BlockState state = dock.getBlockState();
        float[] q = DockFacing.rotation(state.hasProperty(DeepNullDockBlock.FACING)
                ? state.getValue(DeepNullDockBlock.FACING) : net.minecraft.core.Direction.UP);
        pose.mulPose(new com.mojang.math.Quaternion(q[0], q[1], q[2], q[3]));
        pose.translate(0.0D, -0.02D, 0.0D);
        // Turns around the dock's own axis, like a globe.
        pose.mulPose(Vector3f.YP.rotationDegrees(rotation));
        pose.scale(0.5F, 0.5F, 0.5F);
        Minecraft.getInstance().getItemRenderer().renderStatic(stored, ItemTransforms.TransformType.NONE, light, OverlayTexture.NO_OVERLAY, pose, buffers);
        pose.popPose();
    }
}
