package dev.deepdaddyttv.deepnullreforged.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.gametest.GameTestHooks;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** A tank block for tests: on the GameTest server a lodestone offers NeoForge's own fluid tank on its six sides. */
public final class TestTank {
    private static final Block BLOCK = Blocks.LODESTONE;
    private static final int CAPACITY = 16_000;
    private static final Map<BlockPos, FluidTank> TANKS = new ConcurrentHashMap<>();

    private TestTank() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterCapabilitiesEvent event) -> {
            if (GameTestHooks.isGametestServer()) {
                event.registerBlock(Capabilities.FluidHandler.BLOCK, (level, pos, state, blockEntity, side) -> side == null ? null : TANKS.get(pos), BLOCK);
            }
        });
    }

    static FluidTank place(GameTestHelper helper, BlockPos pos, Fluid fluid, int amount) {
        FluidTank tank = new FluidTank(CAPACITY);
        tank.fill(new FluidStack(fluid, amount), IFluidHandler.FluidAction.EXECUTE);
        TANKS.put(helper.absolutePos(pos).immutable(), tank);
        helper.setBlock(pos, BLOCK);
        return tank;
    }
}
