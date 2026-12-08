package dev.deepdaddyttv.deepnullreforged.platform.transfer;

import dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Lets the DampNull fill from and drain into another mod's Transfer API fluid storage. */
public final class StorageFluidHandler implements IFluidHandler {
    private final Storage<FluidVariant> storage;

    public StorageFluidHandler(Storage<FluidVariant> storage) {
        this.storage = storage;
    }

    private List<StorageView<FluidVariant>> views() {
        List<StorageView<FluidVariant>> views = new ArrayList<StorageView<FluidVariant>>();
        try (Transaction transaction = Transaction.openOuter()) {
            Iterator<StorageView<FluidVariant>> iterator = storage.iterator(transaction);
            while (iterator.hasNext()) views.add(iterator.next());
        }
        return views;
    }

    @Override
    public int getTanks() {
        return views().size();
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        List<StorageView<FluidVariant>> views = views();
        if (tank < 0 || tank >= views.size() || views.get(tank).isResourceBlank()) return FluidStack.EMPTY;
        StorageView<FluidVariant> view = views.get(tank);
        return FluidHandlerStorage.toStack(view.getResource(), view.getAmount());
    }

    @Override
    public int getTankCapacity(int tank) {
        List<StorageView<FluidVariant>> views = views();
        if (tank < 0 || tank >= views.size()) return 0;
        return (int) Math.min(Integer.MAX_VALUE, views.get(tank).getCapacity() / FluidHandlerStorage.DROPLETS_PER_MB);
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return true;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty()) return 0;
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(FluidHandlerStorage.toVariant(resource),
                    resource.getAmount() * FluidHandlerStorage.DROPLETS_PER_MB, transaction);
            if (action.execute()) transaction.commit();
            return (int) (inserted / FluidHandlerStorage.DROPLETS_PER_MB);
        }
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty()) return FluidStack.EMPTY;
        try (Transaction transaction = Transaction.openOuter()) {
            long extracted = storage.extract(FluidHandlerStorage.toVariant(resource),
                    resource.getAmount() * FluidHandlerStorage.DROPLETS_PER_MB, transaction);
            if (action.execute()) transaction.commit();
            return new FluidStack(resource, (int) (extracted / FluidHandlerStorage.DROPLETS_PER_MB));
        }
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        for (StorageView<FluidVariant> view : views()) {
            if (view.isResourceBlank()) continue;
            return drain(FluidHandlerStorage.toStack(view.getResource(), maxDrain * FluidHandlerStorage.DROPLETS_PER_MB), action);
        }
        return FluidStack.EMPTY;
    }
}
