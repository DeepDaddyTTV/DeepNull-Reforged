package dev.deepdaddyttv.deepnullreforged.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.Nullable;

/**
 * Remembers a neighbour's capability until the neighbour invalidates it or its block entity
 * changes, so per-tick pushes skip the lookup.
 */
public final class BlockCapabilityCache<T, C> {
    private final Capability<T> capability;
    private final ServerLevel level;
    private final BlockPos pos;
    private final @Nullable Direction side;
    private @Nullable BlockEntity cachedEntity;
    private LazyOptional<T> cached = LazyOptional.empty();

    private BlockCapabilityCache(Capability<T> capability, ServerLevel level, BlockPos pos, @Nullable Direction side) {
        this.capability = capability;
        this.level = level;
        this.pos = pos.immutable();
        this.side = side;
    }

    public static <T> BlockCapabilityCache<T, Direction> create(Capability<T> capability, ServerLevel level, BlockPos pos, @Nullable Direction side) {
        return new BlockCapabilityCache<>(capability, level, pos, side);
    }

    public @Nullable T getCapability() {
        if (!level.isLoaded(pos)) {
            cachedEntity = null;
            cached = LazyOptional.empty();
            return null;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity != cachedEntity || !cached.isPresent()) {
            cachedEntity = blockEntity;
            cached = blockEntity == null || blockEntity.isRemoved() ? LazyOptional.empty() : blockEntity.getCapability(capability, side);
        }
        return cached.resolve().orElse(null);
    }
}
