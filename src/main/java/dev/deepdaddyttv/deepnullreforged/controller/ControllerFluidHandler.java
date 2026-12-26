package dev.deepdaddyttv.deepnullreforged.controller;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** One fluid handler over every active member's own dock fluid handler, tanks in member priority order. The parts refuse what their filter discards. */
final class ControllerFluidHandler implements IFluidHandler {
    record Part(IFluidHandler handler, boolean mayExtract, Predicate<FluidStack> discards) {
    }

    private final Supplier<List<Part>> parts;

    ControllerFluidHandler(Supplier<List<Part>> parts) {
        this.parts = parts;
    }

    private record Located(Part part, int tank) {
    }

    private Located locate(int tank) {
        int offset = tank;
        for (Part part : parts.get()) {
            int size = part.handler().getTanks();
            if (offset < size) {
                return new Located(part, offset);
            }
            offset -= size;
        }
        return null;
    }

    @Override
    public int getTanks() {
        int total = 0;
        for (Part part : parts.get()) {
            total += part.handler().getTanks();
        }
        return total;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        Located at = locate(tank);
        return at == null ? FluidStack.EMPTY : at.part().handler().getFluidInTank(at.tank());
    }

    @Override
    public int getTankCapacity(int tank) {
        Located at = locate(tank);
        return at == null ? 0 : at.part().handler().getTankCapacity(at.tank());
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        Located at = locate(tank);
        return at != null && (at.part().handler().isFluidValid(at.tank(), stack) || at.part().discards().test(stack));
    }

    /**
     * Members already holding the fluid first, then the rest, each in priority order. What none of them stores is
     * destroyed if a member's filter discards it, and refused otherwise.
     */
    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty()) {
            return 0;
        }
        List<Part> members = parts.get();
        int filled = 0;
        for (int pass = 0; pass < 2 && filled < resource.getAmount(); pass++) {
            for (Part part : members) {
                if (holds(part.handler(), resource) != (pass == 0)) {
                    continue;
                }
                filled += part.handler().fill(resource.copyWithAmount(resource.getAmount() - filled), action);
                if (filled >= resource.getAmount()) {
                    break;
                }
            }
        }
        if (filled < resource.getAmount() && members.stream().anyMatch(part -> part.discards().test(resource))) {
            return resource.getAmount();
        }
        return filled;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty()) {
            return FluidStack.EMPTY;
        }
        int drained = 0;
        for (Part part : parts.get()) {
            if (!part.mayExtract()) {
                continue;
            }
            drained += part.handler().drain(resource.copyWithAmount(resource.getAmount() - drained), action).getAmount();
            if (drained >= resource.getAmount()) {
                break;
            }
        }
        return drained <= 0 ? FluidStack.EMPTY : resource.copyWithAmount(drained);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        for (Part part : parts.get()) {
            if (!part.mayExtract()) {
                continue;
            }
            FluidStack simulated = part.handler().drain(maxDrain, FluidAction.SIMULATE);
            if (!simulated.isEmpty()) {
                return drain(simulated.copyWithAmount(maxDrain), action);
            }
        }
        return FluidStack.EMPTY;
    }

    private static boolean holds(IFluidHandler handler, FluidStack resource) {
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            if (FluidStack.isSameFluidSameComponents(handler.getFluidInTank(tank), resource)) {
                return true;
            }
        }
        return false;
    }
}
