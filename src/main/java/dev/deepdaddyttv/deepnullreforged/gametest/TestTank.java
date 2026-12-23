package dev.deepdaddyttv.deepnullreforged.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.server.loading.ServerModLoader;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** A tank block for tests: on the GameTest server a lodestone offers NeoForge's own fluid storage on its six sides. */
final class TestTank {
    private static final Block BLOCK = Blocks.LODESTONE;
    private static final int CAPACITY = 16_000;
    private static final Map<BlockPos, FluidStacksResourceHandler> TANKS = new ConcurrentHashMap<>();

    private TestTank() {
    }

    static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterCapabilitiesEvent event) -> {
            if (ServerModLoader.isGameTestServer()) {
                event.registerBlock(Capabilities.Fluid.BLOCK, (level, pos, state, blockEntity, side) -> side == null ? null : TANKS.get(pos), BLOCK);
            }
        });
    }

    static FluidStacksResourceHandler place(GameTestHelper helper, BlockPos pos, Fluid fluid, int amount) {
        FluidStacksResourceHandler tank = new FluidStacksResourceHandler(1, CAPACITY);
        try (var tx = Transaction.openRoot()) {
            tank.insert(FluidResource.of(fluid), amount, tx);
            tx.commit();
        }
        TANKS.put(helper.absolutePos(pos).immutable(), tank);
        helper.setBlock(pos, BLOCK);
        return tank;
    }
}
