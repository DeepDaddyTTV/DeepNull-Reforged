package dev.deepdaddyttv.deepnullreforged.capability.legacy;

import net.neoforged.neoforge.fluids.FluidStack;

/** A tank-based fluid inventory. */
public interface IFluidHandler {
    int getTanks();

    FluidStack getFluidInTank(int tank);

    int getTankCapacity(int tank);

    boolean isFluidValid(int tank, FluidStack stack);

    /** @return the amount that was (or would be) filled */
    int fill(FluidStack resource, FluidAction action);

    /** Drains fluid matching {@code resource}, up to its amount. */
    FluidStack drain(FluidStack resource, FluidAction action);

    /** Drains up to {@code maxDrain} of whatever fluid comes first. */
    FluidStack drain(int maxDrain, FluidAction action);

    enum FluidAction {
        EXECUTE,
        SIMULATE;

        public boolean execute() {
            return this == EXECUTE;
        }

        public boolean simulate() {
            return this == SIMULATE;
        }
    }
}
