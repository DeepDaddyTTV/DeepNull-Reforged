package dev.deepdaddyttv.deepnullreforged.capability.legacy;

import dev.deepdaddyttv.deepnullreforged.capability.LegacyCapabilityBridge;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import org.jetbrains.annotations.Nullable;

/** The fluid helpers DeepNull used from NeoForge's pre-26.3 FluidUtil, rebuilt on the transfer API. */
public final class FluidUtil {
    private FluidUtil() {
    }

    /**
     * A fluid handler for a stack. The stack sits in a one-slot container, so filling or emptying it can swap the
     * item (an empty bucket becomes a water bucket); {@link IFluidHandlerItem#getContainer()} returns the result.
     */
    public static Optional<IFluidHandlerItem> getFluidHandler(ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        SimpleContainer container = new SimpleContainer(1);
        container.setItem(0, stack);
        ItemAccess access = ItemAccess.forHandlerIndex(VanillaContainerWrapper.of(container), 0);
        return Optional.ofNullable(LegacyCapabilityBridge.adaptFluidHandlerItem(access.getCapability(Capabilities.Fluid.ITEM), access));
    }

    public static Optional<FluidStack> getFluidContained(ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        FluidStack contained = net.neoforged.neoforge.transfer.fluid.FluidUtil.getFirstStackContained(stack.copyWithCount(1));
        return contained.isEmpty() ? Optional.empty() : Optional.of(contained);
    }

    public static Optional<IFluidHandler> getFluidHandler(Level level, BlockPos pos, @Nullable Direction side) {
        return Optional.ofNullable(LegacyCapabilityBridge.getFluidHandler(level, pos, side));
    }

    /** Moves up to {@code maxAmount} of the source's first drainable fluid into the destination. */
    public static FluidStack tryFluidTransfer(IFluidHandler destination, IFluidHandler source, int maxAmount, boolean doTransfer) {
        FluidStack drainable = source.drain(maxAmount, IFluidHandler.FluidAction.SIMULATE);
        if (drainable.isEmpty()) {
            return FluidStack.EMPTY;
        }
        int fillable = destination.fill(drainable, IFluidHandler.FluidAction.SIMULATE);
        if (fillable <= 0) {
            return FluidStack.EMPTY;
        }
        FluidStack toMove = drainable.copyWithAmount(Math.min(fillable, drainable.getAmount()));
        if (!doTransfer) {
            return toMove;
        }
        FluidStack drained = source.drain(toMove, IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) {
            return FluidStack.EMPTY;
        }
        return drained.copyWithAmount(destination.fill(drained, IFluidHandler.FluidAction.EXECUTE));
    }

    /**
     * Places {@code resource} as a fluid block at {@code pos} the way a bucket would, then drains it from the source.
     * Fails without changing anything when the source can't supply it or the block can't be placed.
     */
    public static boolean tryPlaceFluid(@Nullable Player player, Level level, InteractionHand hand, BlockPos pos,
                                        IFluidHandler source, FluidStack resource) {
        if (resource.isEmpty()) {
            return false;
        }
        FluidStack available = source.drain(resource, IFluidHandler.FluidAction.SIMULATE);
        if (available.getAmount() < resource.getAmount()) {
            return false;
        }
        if (!net.neoforged.neoforge.transfer.fluid.FluidUtil.tryPlaceFluid(FluidResource.of(resource), player, level, pos, false)) {
            return false;
        }
        source.drain(resource, IFluidHandler.FluidAction.EXECUTE);
        return true;
    }
}
