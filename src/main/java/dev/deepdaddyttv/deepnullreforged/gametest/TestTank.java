package dev.deepdaddyttv.deepnullreforged.gametest;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** A tank block for tests: on the GameTest server a lodestone offers Fabric's own fluid storage on its six sides. */
public final class TestTank {
    private static final Block BLOCK = Blocks.LODESTONE;
    private static final long CAPACITY = 16 * FluidConstants.BUCKET;
    private static final Map<BlockPos, SingleFluidStorage> TANKS = new ConcurrentHashMap<>();

    private TestTank() {
    }

    /** Called from mod init, and only on the GameTest server. */
    public static void register() {
        FluidStorage.SIDED.registerForBlocks((level, pos, state, blockEntity, side) -> side == null ? null : TANKS.get(pos), BLOCK);
    }

    static SingleFluidStorage place(GameTestHelper helper, BlockPos pos, Fluid fluid, long droplets) {
        SingleFluidStorage tank = SingleFluidStorage.withFixedCapacity(CAPACITY, () -> {
        });
        try (var tx = Transaction.openOuter()) {
            tank.insert(FluidVariant.of(fluid), droplets, tx);
            tx.commit();
        }
        TANKS.put(helper.absolutePos(pos).immutable(), tank);
        helper.setBlock(pos, BLOCK);
        return tank;
    }
}
