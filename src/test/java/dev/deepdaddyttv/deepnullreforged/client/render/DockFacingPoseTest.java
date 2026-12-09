package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector4f;
import dev.deepdaddyttv.deepnullreforged.block.DockFacing;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DockFacingPoseTest {
    @Test
    void dockedNullPoseTurnsLikeTheDockShapes() {
        double[][] points = {{1.0D, 0.5D, 0.5D}, {0.5D, 1.0D, 0.5D}, {0.5D, 0.5D, 1.0D}, {0.9D, 0.8D, 0.2D}};
        for (Direction facing : Direction.values()) {
            PoseStack poseStack = new PoseStack();
            DeepNullDockRenderer.applyFacingPose(poseStack, facing);
            for (double[] point : points) {
                Vector4f turned = new Vector4f((float) (point[0] - 0.5D), (float) (point[1] - 0.5D), (float) (point[2] - 0.5D), 1.0F);
                turned.transform(poseStack.last().pose());
                double[] expected = DockFacing.turnPoint(point[0], point[1], point[2], facing);
                assertEquals(expected[0], turned.x() + 0.5D, 1.0E-4D, facing + " x");
                assertEquals(expected[1], turned.y() + 0.5D, 1.0E-4D, facing + " y");
                assertEquals(expected[2], turned.z() + 0.5D, 1.0E-4D, facing + " z");
            }
        }
    }
}
