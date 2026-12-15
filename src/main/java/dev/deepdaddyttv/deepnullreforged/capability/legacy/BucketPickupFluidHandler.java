package dev.deepdaddyttv.deepnullreforged.capability.legacy;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidInstance;
import org.jetbrains.annotations.Nullable;

/**
 * Drains one bucket from a {@link BucketPickup} block (a fluid source or a waterlogged block) in the world.
 * Draining for real picks the block up; it never accepts fluid.
 */
public final class BucketPickupFluidHandler implements IFluidHandler {
    private final @Nullable Player player;
    private final BucketPickup pickup;
    private final Level level;
    private final BlockPos pos;

    public BucketPickupFluidHandler(@Nullable Player player, BucketPickup pickup, Level level, BlockPos pos) {
        this.player = player;
        this.pickup = pickup;
        this.level = level;
        this.pos = pos;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        FluidState state = level.getFluidState(pos);
        return state.isSource() ? new FluidStack(state.getType(), FluidInstance.BUCKET_VOLUME) : FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        return FluidInstance.BUCKET_VOLUME;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return true;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return 0;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        FluidStack available = getFluidInTank(0);
        if (resource.isEmpty() || !FluidStack.isSameFluid(available, resource)) {
            return FluidStack.EMPTY;
        }
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        FluidStack available = getFluidInTank(0);
        if (available.isEmpty() || maxDrain < FluidInstance.BUCKET_VOLUME) {
            return FluidStack.EMPTY;
        }
        if (action.simulate()) {
            return available;
        }
        ItemStack picked = pickup.pickupBlock(player, level, pos, level.getBlockState(pos));
        if (picked.getItem() instanceof BucketItem bucket && bucket.getContent() != Fluids.EMPTY) {
            return new FluidStack(bucket.getContent(), FluidInstance.BUCKET_VOLUME);
        }
        return FluidStack.EMPTY;
    }
}
