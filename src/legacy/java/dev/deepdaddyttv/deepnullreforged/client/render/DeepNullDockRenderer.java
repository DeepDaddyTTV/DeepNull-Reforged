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
        pose.translate(0.5D, 0.48D, 0.5D);
        pose.mulPose(Vector3f.YP.rotationDegrees(rotation));
        pose.scale(0.5F, 0.5F, 0.5F);
        Minecraft.getInstance().getItemRenderer().renderStatic(stored, ItemCameraTransforms.TransformType.NONE, light, OverlayTexture.NO_OVERLAY, pose, buffers);
        pose.popPose();
    }
}
