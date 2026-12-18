package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * The Dock, Workbench and Controller outlines follow their model, so their shapes hold many small boxes. Vanilla
 * spawns at least eight break particles per box, which turns into a cloud. These blocks break like one block instead:
 * the same particle grid as vanilla, spread over the shape's overall bounds.
 */
public final class BlockBreakParticles implements IClientBlockExtensions {
    private static final double STEP = 0.25D;

    private BlockBreakParticles() {
    }

    public static void register(RegisterClientExtensionsEvent event) {
        event.registerBlock(new BlockBreakParticles(), ModBlocks.DEEP_NULL_DOCK.get(), ModBlocks.NULL_WORKBENCH.get(),
                ModBlocks.NULL_CONTROLLER.get());
    }

    @Override
    public boolean addDestroyEffects(BlockState state, Level level, BlockPos pos, ParticleEngine engine) {
        if (!(level instanceof ClientLevel clientLevel)) {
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
        for (int ix = 0; ix < countX; ix++) {
            for (int iy = 0; iy < countY; iy++) {
                for (int iz = 0; iz < countZ; iz++) {
                    double fx = (ix + 0.5D) / countX;
                    double fy = (iy + 0.5D) / countY;
                    double fz = (iz + 0.5D) / countZ;
                    double x = pos.getX() + fx * dx + box.minX;
                    double y = pos.getY() + fy * dy + box.minY;
                    double z = pos.getZ() + fz * dz + box.minZ;
                    engine.add(new TerrainParticle(clientLevel, x, y, z, fx - 0.5D, fy - 0.5D, fz - 0.5D, state, pos)
                            .updateSprite(state, pos));
                }
            }
        }
        return true;
    }
}
