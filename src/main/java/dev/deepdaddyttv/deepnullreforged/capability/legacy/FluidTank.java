package dev.deepdaddyttv.deepnullreforged.capability.legacy;

import net.neoforged.neoforge.fluids.FluidStack;

/** A single fluid tank, used by the GameTests as a plain fluid target or source. */
public class FluidTank implements IFluidHandler {
    protected FluidStack fluid = FluidStack.EMPTY;
    protected int capacity;

    public FluidTank(int capacity) {
        this.capacity = capacity;
    }

    public int getCapacity() {
        return capacity;
    }

    public FluidStack getFluid() {
        return fluid;
    }

    public int getFluidAmount() {
        return fluid.getAmount();
    }

    public void setFluid(FluidStack stack) {
        fluid = stack;
    }

    public boolean isEmpty() {
        return fluid.isEmpty();
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return fluid;
    }

    @Override
    public int getTankCapacity(int tank) {
        return capacity;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return true;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || (!fluid.isEmpty() && !FluidStack.isSameFluidSameComponents(fluid, resource))) {
            return 0;
        }
        int filled = Math.min(capacity - fluid.getAmount(), resource.getAmount());
        if (filled > 0 && action.execute()) {
            fluid = fluid.isEmpty() ? resource.copyWithAmount(filled) : fluid.copyWithAmount(fluid.getAmount() + filled);
        }
        return Math.max(filled, 0);
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !FluidStack.isSameFluidSameComponents(fluid, resource)) {
            return FluidStack.EMPTY;
        }
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        int drained = Math.min(maxDrain, fluid.getAmount());
        if (drained <= 0) {
            return FluidStack.EMPTY;
        }
        FluidStack result = fluid.copyWithAmount(drained);
        if (action.execute()) {
            fluid = drained >= fluid.getAmount() ? FluidStack.EMPTY : fluid.copyWithAmount(fluid.getAmount() - drained);
        }
        return result;
    }
}
