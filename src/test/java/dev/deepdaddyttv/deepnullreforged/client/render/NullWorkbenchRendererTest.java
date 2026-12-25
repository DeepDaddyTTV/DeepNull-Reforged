package dev.deepdaddyttv.deepnullreforged.client.render;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NullWorkbenchRendererTest {
    @Test
    void adjacentDisplayIsNotCulledWithTheOwningTableHalf() {
        assertTrue(new NullWorkbenchRenderer(null).shouldRenderOffScreen(null));
    }

    @Test
    void boundsIncludeBothHalvesAndTheDisplayForEveryFacing() {
        BlockPos main = new BlockPos(15, 64, 15);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            AABB bounds = NullWorkbenchRenderer.displayBounds(main, facing);
            assertTrue(bounds.contains(Vec3.atCenterOf(main)));
            assertTrue(bounds.contains(Vec3.atCenterOf(main.relative(facing.getCounterClockWise())).add(0, 0.8, 0)));
            assertEquals(2.0, bounds.maxY - bounds.minY);
        }
    }

    @Test
    void modelBottomRestsAboveTableRegardlessOfModelOrigin() {
        for (double minY : new double[] {-0.5, -0.25, 0.0, 0.25}) {
            assertEquals(14.0 / 16.0 + 0.01, NullWorkbenchRenderer.displayCenterY(minY, false) + minY * 0.85F, 0.000001);
            assertEquals(12.0 / 16.0 + 0.01, NullWorkbenchRenderer.displayCenterY(minY, true) + minY * 0.85F, 0.000001);
        }
    }
}
