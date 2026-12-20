package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.deepdaddyttv.deepnullreforged.controller.ControllerUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity;
import dev.deepdaddyttv.deepnullreforged.integration.iris.IrisCompat;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The Null Controller's range outline, in the style of Functional Storage: thin green lines round the range, a faint
 * green fill, and a white box round each linked dock in this dimension. It draws only while the player holds a Null
 * Controller or a Controller upgrade, or while the Controller's box button is on, and uses vanilla line and debug-box
 * render types so shader packs draw it too. Unlimited range (Controller Ender upgrade) draws only the dock boxes.
 *
 * <p>While the Controller's highlight button is on, the lines skip the depth test and show through blocks, so the
 * whole range and every linked dock stay visible. The faint fill stays behind blocks.
 */
public final class NullControllerRenderer implements BlockEntityRenderer<NullControllerBlockEntity, NullControllerRenderer.RenderState> {
    private static final int LINE_COLOR = 0xFF80FF80;
    private static final int FILL_COLOR = 0x1880FF80;
    private static final int DOCK_COLOR = 0xFFFFFFFF;
    private static final float LINE_WIDTH = 2.0F;
    private static final double MAX_DRAW = 160.0D;

    /** Line pipeline like the block outline, but with no depth test and no depth write: drawn through blocks. */
    private static final RenderPipeline SEE_THROUGH_LINES_PIPELINE = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(DeepNullReforged.MODID, "pipeline/controller_outline_see_through"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .build();
    private static final RenderType SEE_THROUGH_LINES = RenderType.create("deepnullreforged_controller_outline_see_through",
            RenderSetup.builder(SEE_THROUGH_LINES_PIPELINE)
                    .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                    .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                    .createRenderSetup());

    /** Like the debug filled box, but our own pipeline so shader packs can be told how to draw it. */
    private static final RenderPipeline FILL_PIPELINE = RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(DeepNullReforged.MODID, "pipeline/controller_range_fill"))
            .build();
    private static final RenderType FILL = RenderType.create("deepnullreforged_controller_range_fill",
            RenderSetup.builder(FILL_PIPELINE)
                    .sortOnUpload()
                    .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                    .createRenderSetup());

    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(SEE_THROUGH_LINES_PIPELINE);
        event.registerPipeline(FILL_PIPELINE);
        // Shader packs (Iris) draw only pipelines they know; without this the highlight vanishes with shaders on.
        IrisCompat.assignPipeline(SEE_THROUGH_LINES_PIPELINE, "LINES");
        IrisCompat.assignPipeline(FILL_PIPELINE, "BASIC");
    }

    public NullControllerRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(NullControllerBlockEntity controller, RenderState state, float partialTick, Vec3 cameraPosition,
                                   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(controller, state, partialTick, cameraPosition, breakProgress);
        state.docks.clear();
        state.seeThrough = controller.showsOutline();
        state.visible = state.seeThrough || holdingControllerItem();
        if (!state.visible) {
            return;
        }
        BlockPos pos = controller.getBlockPos();
        state.range = controller.isUnlimited() ? -1 : controller.getRange();
        for (NullControllerBlockEntity.Member member : controller.getMembers()) {
            if (controller.getLevel() != null && member.dock().dimension().equals(controller.getLevel().dimension())) {
                BlockPos dock = member.pos();
                state.docks.add(new Vec3(dock.getX() - pos.getX(), dock.getY() - pos.getY(), dock.getZ() - pos.getZ()));
            }
        }
    }

    private static boolean holdingControllerItem() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && (isControllerItem(player.getMainHandItem()) || isControllerItem(player.getOffhandItem()));
    }

    private static boolean isControllerItem(ItemStack stack) {
        return stack.is(ModItems.NULL_CONTROLLER.get()) || stack.getItem() instanceof ControllerUpgradeItem;
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.visible) {
            return;
        }
        RenderType lines = state.seeThrough ? SEE_THROUGH_LINES : RenderTypes.secondaryBlockOutline();
        if (state.range >= 0) {
            AABB area = new AABB(0, 0, 0, 1, 1, 1).inflate(state.range);
            collector.submitCustomGeometry(poseStack, FILL, (pose, buffer) -> fill(pose, buffer, area, FILL_COLOR));
            collector.submitCustomGeometry(poseStack, lines, (pose, buffer) -> box(pose, buffer, area, LINE_COLOR));
        }
        if (!state.docks.isEmpty()) {
            List<Vec3> docks = List.copyOf(state.docks);
            collector.submitCustomGeometry(poseStack, lines, (pose, buffer) -> {
                for (Vec3 dock : docks) {
                    box(pose, buffer, new AABB(dock, dock.add(1, 1, 1)).inflate(0.02D), DOCK_COLOR);
                }
            });
        }
    }

    private static void box(PoseStack.Pose pose, VertexConsumer buffer, AABB b, int color) {
        double[] xs = {b.minX, b.maxX};
        double[] ys = {b.minY, b.maxY};
        double[] zs = {b.minZ, b.maxZ};
        for (double y : ys) {
            for (double z : zs) {
                line(pose, buffer, b.minX, y, z, b.maxX, y, z, color);
            }
        }
        for (double x : xs) {
            for (double z : zs) {
                line(pose, buffer, x, b.minY, z, x, b.maxY, z, color);
            }
        }
        for (double x : xs) {
            for (double y : ys) {
                line(pose, buffer, x, y, b.minZ, x, y, b.maxZ, color);
            }
        }
    }

    private static void line(PoseStack.Pose pose, VertexConsumer buffer, double x1, double y1, double z1, double x2, double y2, double z2, int color) {
        Vector3f normal = new Vector3f((float) (x2 - x1), (float) (y2 - y1), (float) (z2 - z1)).normalize();
        buffer.addVertex(pose, (float) x1, (float) y1, (float) z1).setColor(color).setNormal(pose, normal).setLineWidth(LINE_WIDTH);
        buffer.addVertex(pose, (float) x2, (float) y2, (float) z2).setColor(color).setNormal(pose, normal).setLineWidth(LINE_WIDTH);
    }

    private static void fill(PoseStack.Pose pose, VertexConsumer buffer, AABB b, int color) {
        float x1 = (float) b.minX, y1 = (float) b.minY, z1 = (float) b.minZ;
        float x2 = (float) b.maxX, y2 = (float) b.maxY, z2 = (float) b.maxZ;
        quad(pose, buffer, color, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
        quad(pose, buffer, color, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1);
        quad(pose, buffer, color, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1);
        quad(pose, buffer, color, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2);
        quad(pose, buffer, color, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1);
        quad(pose, buffer, color, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, int color, float... v) {
        for (int i = 0; i < 12; i += 3) {
            buffer.addVertex(pose, v[i], v[i + 1], v[i + 2]).setColor(color);
        }
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return (int) MAX_DRAW;
    }

    @Override
    public AABB getRenderBoundingBox(NullControllerBlockEntity controller) {
        return AABB.INFINITE;
    }

    public static final class RenderState extends BlockEntityRenderState {
        private boolean visible;
        private boolean seeThrough;
        private int range;
        private final List<Vec3> docks = new ArrayList<>();
    }
}
