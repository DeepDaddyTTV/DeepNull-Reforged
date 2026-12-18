package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The Dock, Workbench and Controller outlines follow their model, so their shapes hold many small boxes. Vanilla
 * spawns at least eight break particles per box, which turns into a cloud. These blocks break like one block instead:
 * the same particle grid as vanilla, spread over the shape's overall bounds.
 */
public final class BlockBreakParticles {
    private static final double STEP = 0.25D;

    private BlockBreakParticles() {
    }

    public static boolean handles(BlockState state) {
        return state.is(ModBlocks.DEEP_NULL_DOCK.get()) || state.is(ModBlocks.NULL_WORKBENCH.get())
                || state.is(ModBlocks.NULL_CONTROLLER.get());
    }

    /** Spawns the break particles for one of these blocks; false leaves it to vanilla. */
    public static boolean addDestroyEffects(ClientLevel level, BlockPos pos, BlockState state) {
        if (!handles(state)) {
            return false;
        }
        var shape = state.getShape(level, pos);
        if (shape.isEmpty()) {
            return false;
        }
        AABB box = shape.bounds();
        double dx = Math.min(1.0D, box.maxX - box.minX);
        double dy = Math.min(1.0D, box.maxY - box.minY);
        double dz = Math.min(1.0D, box.maxZ - box.minZ);
        int countX = Math.max(2, Mth.ceil(dx / STEP));
        int countY = Math.max(2, Mth.ceil(dy / STEP));
        int countZ = Math.max(2, Mth.ceil(dz / STEP));
        var engine = Minecraft.getInstance().particleEngine;
        for (int ix = 0; ix < countX; ix++) {
            for (int iy = 0; iy < countY; iy++) {
                for (int iz = 0; iz < countZ; iz++) {
                    double fx = (ix + 0.5D) / countX;
                    double fy = (iy + 0.5D) / countY;
                    double fz = (iz + 0.5D) / countZ;
                    double x = pos.getX() + fx * dx + box.minX;
                    double y = pos.getY() + fy * dy + box.minY;
                    double z = pos.getZ() + fz * dz + box.minZ;
                    engine.add(new TerrainParticle(level, x, y, z, fx - 0.5D, fy - 0.5D, fz - 0.5D, state, pos));
                }
            }
        }
        return true;
    }
}
