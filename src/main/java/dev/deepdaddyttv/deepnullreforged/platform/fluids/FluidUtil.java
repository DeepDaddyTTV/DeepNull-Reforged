package dev.deepdaddyttv.deepnullreforged.platform.fluids;

import dev.deepdaddyttv.deepnullreforged.platform.transfer.StorageFluidHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.Material;

/** World fluid helpers for the DampNull: source pickup, placement and handler-to-handler transfer. */
public final class FluidUtil {
    private FluidUtil() {
    }

    /** The fluid storage at {@code pos}, found through Fabric's Transfer API. */
    public static IFluidHandler getFluidHandler(Level level, BlockPos pos, Direction side) {
        Storage<FluidVariant> storage = clientSafe(level, () -> FluidStorage.SIDED.find(level, pos, side));
        return storage == null ? null : new StorageFluidHandler(storage);
    }

    /**
     * Runs a sided Transfer API lookup. On a client world Fabric API's fallback providers throw "Sided ... storage may
     * only be queried for a server world" (e.g. clicking Tech Reborn oil), so there it counts as no storage and the
     * click falls back to the block's own handling. Server lookups are left alone.
     */
    public static <T> T clientSafe(Level level, java.util.function.Supplier<T> lookup) {
        if (level == null || !level.isClientSide) return lookup.get();
        try {
            return lookup.get();
        } catch (IllegalArgumentException | IllegalStateException e) {
            return null;
        }
    }

    /** Lava-tagged fluids; falls back to vanilla lava before tags are bound (headless checks). */
    private static boolean isLava(Fluid fluid) {
        try {
            return fluid.is(FluidTags.LAVA);
        } catch (IllegalStateException unbound) {
            return fluid.isSame(Fluids.LAVA);
        }
    }

    public static FluidStack tryFluidTransfer(IFluidHandler destination, IFluidHandler source, int maxAmount, boolean doTransfer) {
        FluidStack drainable = source.drain(maxAmount, IFluidHandler.FluidAction.SIMULATE);
        if (drainable.isEmpty()) return FluidStack.EMPTY;
        int fillable = destination.fill(drainable, IFluidHandler.FluidAction.SIMULATE);
        if (fillable <= 0) return FluidStack.EMPTY;
        FluidStack drained = source.drain(new FluidStack(drainable, fillable), IFluidHandler.FluidAction.SIMULATE);
        if (drained.isEmpty()) return FluidStack.EMPTY;
        if (!doTransfer) return drained;
        FluidStack taken = source.drain(drained, IFluidHandler.FluidAction.EXECUTE);
        int filled = destination.fill(taken, IFluidHandler.FluidAction.EXECUTE);
        return new FluidStack(taken, filled);
    }

    /** Takes the source block at {@code pos} into the held DampNull's handler. */
    public static FluidActionResult tryPickUpFluid(ItemStack container, Player player, Level level, BlockPos pos,
                                                   Direction side, IFluidHandler handler) {
        if (container.isEmpty() || level == null || pos == null || !level.mayInteract(player, pos)) return FluidActionResult.FAILURE;
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BucketPickup)) return FluidActionResult.FAILURE;
        Fluid fluid = level.getFluidState(pos).getType();
        if (fluid == Fluids.EMPTY || !level.getFluidState(pos).isSource()) return FluidActionResult.FAILURE;
        FluidStack source = new FluidStack(fluid instanceof FlowingFluid ? ((FlowingFluid) fluid).getSource() : fluid, 1000);
        if (handler.fill(source, IFluidHandler.FluidAction.SIMULATE) != 1000) return FluidActionResult.FAILURE;
        Fluid taken = ((BucketPickup) state.getBlock()).takeLiquid(level, pos, state);
        if (taken == Fluids.EMPTY) return FluidActionResult.FAILURE;
        // Some mods hand back the flowing variant of the source they removed (Create honey, chocolate): store the
        // source that was there. If the tanks refuse what came back, put the block back so no fluid is lost.
        FluidStack stored = taken.isSame(source.getFluid()) ? source : new FluidStack(taken, 1000);
        if (handler.fill(stored, IFluidHandler.FluidAction.SIMULATE) != 1000) {
            level.setBlock(pos, state, 11);
            return FluidActionResult.FAILURE;
        }
        handler.fill(stored, IFluidHandler.FluidAction.EXECUTE);
        SoundEvent sound = isLava(stored.getFluid()) ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL;
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
        return new FluidActionResult(container);
    }

    /** Places one bucket of {@code resource} from {@code source} at {@code pos}. */
    public static boolean tryPlaceFluid(Player player, Level level, InteractionHand hand, BlockPos pos,
                                        IFluidHandler source, FluidStack resource) {
        if (level == null || pos == null || resource.isEmpty() || resource.getAmount() < 1000) return false;
        Fluid fluid = resource.getFluid();
        if (!(fluid instanceof FlowingFluid)) return false;
        BlockState state = level.getBlockState(pos);
        Material material = state.getMaterial();
        boolean replaceable = state.canBeReplaced(fluid);
        boolean container = state.getBlock() instanceof LiquidBlockContainer
                && ((LiquidBlockContainer) state.getBlock()).canPlaceLiquid(level, pos, state, fluid);
        if (!level.isEmptyBlock(pos) && !replaceable && !container) return false;
        FluidStack drained = source.drain(new FluidStack(resource, 1000), IFluidHandler.FluidAction.SIMULATE);
        if (drained.getAmount() < 1000) return false;

        if (level.dimensionType().ultraWarm() && fluid.is(FluidTags.WATER)) {
            source.drain(drained, IFluidHandler.FluidAction.EXECUTE);
            level.playSound(player, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F,
                    2.6F + (level.random.nextFloat() - level.random.nextFloat()) * 0.8F);
            for (int i = 0; i < 8; i++) {
                level.addParticle(ParticleTypes.LARGE_SMOKE, pos.getX() + Math.random(), pos.getY() + Math.random(),
                        pos.getZ() + Math.random(), 0.0D, 0.0D, 0.0D);
            }
            return true;
        }
        if (container && fluid == Fluids.WATER) {
            ((LiquidBlockContainer) state.getBlock()).placeLiquid(level, pos, state, ((FlowingFluid) fluid).getSource(false));
        } else {
            if (!level.isClientSide && replaceable && !material.isLiquid()) level.destroyBlock(pos, true);
            if (!level.setBlock(pos, fluid.defaultFluidState().createLegacyBlock(), 11)) return false;
        }
        source.drain(drained, IFluidHandler.FluidAction.EXECUTE);
        SoundEvent sound = fluid.is(FluidTags.LAVA) ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY;
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }
}
