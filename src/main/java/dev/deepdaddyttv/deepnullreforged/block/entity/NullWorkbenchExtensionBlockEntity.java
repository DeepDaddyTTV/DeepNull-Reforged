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
 * The second half of the Null Workbench. It holds nothing itself; it hands out the main half's capabilities, so
 * hoppers and pipes on either half reach the Workbench. Forge looks capabilities up on block entities only.
 */
public class NullWorkbenchExtensionBlockEntity extends BlockEntity {
    public NullWorkbenchExtensionBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NULL_WORKBENCH_EXTENSION.get(), pos, state);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && level != null) {
            BlockPos mainPos = ModCapabilities.resolveNullWorkbenchMainPos(worldPosition, getBlockState());
            if (mainPos != null && !mainPos.equals(worldPosition)
                    && level.getBlockEntity(mainPos) instanceof NullWorkbenchBlockEntity workbench) {
                LazyOptional<T> provided = workbench.getCapability(capability, side);
                if (provided.isPresent()) {
                    return provided;
                }
            }
        }
        return super.getCapability(capability, side);
    }
}
