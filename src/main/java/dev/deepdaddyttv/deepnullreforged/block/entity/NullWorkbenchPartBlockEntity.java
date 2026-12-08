package dev.deepdaddyttv.deepnullreforged.block.entity;

import dev.deepdaddyttv.deepnullreforged.registry.ModBlockEntities;
import dev.deepdaddyttv.deepnullreforged.registry.ModCapabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.Nullable;

/**
 * Holds no data. Forge only finds capabilities on block entities, so the Workbench's second half carries this
 * one to hand automation through to the main half.
 */
public class NullWorkbenchPartBlockEntity extends BlockEntity {
    public NullWorkbenchPartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NULL_WORKBENCH_PART.get(), pos, state);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (level != null) {
            LazyOptional<T> forwarded = ModCapabilities.workbenchPartCapability(level, worldPosition, getBlockState(), capability);
            if (forwarded.isPresent()) {
                return forwarded;
            }
        }
        return super.getCapability(capability, side);
    }
}
