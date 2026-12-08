package dev.deepdaddyttv.deepnullreforged.platform.fluids;

import java.util.function.Predicate;

/** A single-tank fluid handler. */
public class FluidTank implements IFluidHandler {
    protected final Predicate<FluidStack> validator;
    protected FluidStack fluid = FluidStack.EMPTY;
    protected int capacity;

    public FluidTank(int capacity) {
        this(capacity, stack -> true);
    }

    public FluidTank(int capacity, Predicate<FluidStack> validator) {
        this.capacity = capacity;
        this.validator = validator;
    }

    public FluidStack getFluid() { return fluid; }
    public int getFluidAmount() { return fluid.getAmount(); }
    public int getCapacity() { return capacity; }
    public void setFluid(FluidStack stack) { this.fluid = stack; }
    public boolean isEmpty() { return fluid.isEmpty(); }

    @Override public int getTanks() { return 1; }
    @Override public FluidStack getFluidInTank(int tank) { return fluid; }
    @Override public int getTankCapacity(int tank) { return capacity; }
    @Override public boolean isFluidValid(int tank, FluidStack stack) { return validator.test(stack); }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !validator.test(resource)) return 0;
        if (action.simulate()) {
            if (fluid.isEmpty()) return Math.min(capacity, resource.getAmount());
            if (!fluid.isFluidEqual(resource)) return 0;
            return Math.min(capacity - fluid.getAmount(), resource.getAmount());
        }
        if (fluid.isEmpty()) {
            fluid = new FluidStack(resource, Math.min(capacity, resource.getAmount()));
            onContentsChanged();
            return fluid.getAmount();
        }
        if (!fluid.isFluidEqual(resource)) return 0;
        int filled = capacity - fluid.getAmount();
        if (resource.getAmount() < filled) {
            fluid.grow(resource.getAmount());
            filled = resource.getAmount();
        } else {
            fluid.setAmount(capacity);
        }
        if (filled > 0) onContentsChanged();
        return filled;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !resource.isFluidEqual(fluid)) return FluidStack.EMPTY;
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        int drained = Math.min(maxDrain, fluid.getAmount());
        FluidStack stack = new FluidStack(fluid, drained);
        if (action.execute() && drained > 0) {
            fluid.shrink(drained);
            if (fluid.getAmount() <= 0) fluid = FluidStack.EMPTY;
            onContentsChanged();
        }
        return stack;
    }

    protected void onContentsChanged() {
    }
}
