package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.deepdaddyttv.deepnullreforged.controller.ControllerUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The Null Controller's range outline, in the style of Functional Storage: thin green lines round the range, a faint
 * green fill, and a white box round each linked dock in this dimension. It draws only while the player holds a Null
 * Controller or a Controller upgrade, or while the Controller's box button is on, and uses vanilla line and debug-box
 * render types so shader packs draw it too. While the highlight button is on, the lines skip the depth test and show
 * through blocks. Unlimited range (Controller Ender upgrade) draws only the dock boxes.
 */
public final class NullControllerRenderer implements BlockEntityRenderer<NullControllerBlockEntity> {
    private static final int LINE_COLOR = 0xFF80FF80;
    private static final int FILL_COLOR = 0x1880FF80;
    private static final int DOCK_COLOR = 0xFFFFFFFF;
    private static final double MAX_DRAW = 160.0D;

    public NullControllerRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static boolean holdingControllerItem() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && (isControllerItem(player.getMainHandItem()) || isControllerItem(player.getOffhandItem()));
    }

    private static boolean isControllerItem(ItemStack stack) {
        return stack.is(ModItems.NULL_CONTROLLER.get()) || stack.getItem() instanceof ControllerUpgradeItem;
    }

    @Override
    public void render(NullControllerBlockEntity controller, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                       int packedLight, int packedOverlay) {
        boolean seeThrough = controller.showsOutline();
        if (!seeThrough && !holdingControllerItem()) {
            return;
        }
        // While the highlight button is on, the lines show through blocks; the faint fill stays behind them.
        RenderType lineType = seeThrough ? RangeFill.SEE_THROUGH_LINES : RenderType.lines();
        BlockPos pos = controller.getBlockPos();
        int range = controller.isUnlimited() ? -1 : controller.getRange();
        PoseStack.Pose pose = poseStack.last();
        if (range >= 0) {
            AABB area = new AABB(0, 0, 0, 1, 1, 1).inflate(range);
            fill(pose, buffers.getBuffer(RangeFill.TYPE), area, FILL_COLOR);
            box(pose, buffers.getBuffer(lineType), area, LINE_COLOR);
        }
        List<Vec3> docks = new ArrayList<>();
        for (NullControllerBlockEntity.Member member : controller.getMembers()) {
            if (controller.getLevel() != null && member.dock().dimension().equals(controller.getLevel().dimension())) {
                BlockPos dock = member.pos();
                docks.add(new Vec3(dock.getX() - pos.getX(), dock.getY() - pos.getY(), dock.getZ() - pos.getZ()));
            }
        }
        if (!docks.isEmpty()) {
            VertexConsumer lines = buffers.getBuffer(lineType);
            for (Vec3 dock : docks) {
                box(pose, lines, new AABB(dock, dock.add(1, 1, 1)).inflate(0.02D), DOCK_COLOR);
            }
        }
    }

    /**
     * The faint fill: quads, translucent, both faces, and no depth write. 1.21.1's debugFilledBox is a triangle strip
     * (quads drawn into it come out as stray triangles) and writes depth, which hid docked Nulls drawn after it.
     */
    private static final class RangeFill extends RenderType {
        static final RenderType TYPE = RenderType.create("deepnullreforged_controller_range_fill",
                com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR, com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS,
                1536, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(POSITION_COLOR_SHADER)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                        .createCompositeState(false));

        /** Like {@link RenderType#lines()}, but with no depth test and no depth write: drawn through blocks. */
        static final RenderType SEE_THROUGH_LINES = RenderType.create("deepnullreforged_controller_outline_see_through",
                com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR_NORMAL, com.mojang.blaze3d.vertex.VertexFormat.Mode.LINES,
                1536, false, false,
                RenderType.CompositeState.builder()
                        .setShaderState(RENDERTYPE_LINES_SHADER)
                        .setLineState(new LineStateShard(java.util.OptionalDouble.empty()))
                        .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setOutputState(ITEM_ENTITY_TARGET)
                        .setWriteMaskState(COLOR_WRITE)
                        .setCullState(NO_CULL)
                        .setDepthTestState(NO_DEPTH_TEST)
                        .createCompositeState(false));

        private RangeFill(String name, com.mojang.blaze3d.vertex.VertexFormat format, com.mojang.blaze3d.vertex.VertexFormat.Mode mode,
                          int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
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
        buffer.addVertex(pose, (float) x1, (float) y1, (float) z1).setColor(color).setNormal(pose, normal.x(), normal.y(), normal.z());
        buffer.addVertex(pose, (float) x2, (float) y2, (float) z2).setColor(color).setNormal(pose, normal.x(), normal.y(), normal.z());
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
    public boolean shouldRenderOffScreen(NullControllerBlockEntity controller) {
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
}
