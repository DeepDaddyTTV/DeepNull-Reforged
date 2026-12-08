package dev.deepdaddyttv.deepnullreforged.platform.transfer;

import dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.nbt.CompoundTag;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;

/** Exposes an {@link IFluidHandler} (millibuckets) to Fabric's Transfer API (droplets, 81 per mB). */
public final class FluidHandlerStorage extends SnapshotParticipant<CompoundTag> implements Storage<FluidVariant> {
    public static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000;

    private final Supplier<IFluidHandler> handler;
    private final StorageState state;

    public FluidHandlerStorage(Supplier<IFluidHandler> handler, StorageState state) {
        this.handler = handler;
        this.state = state;
    }

    static FluidStack toStack(FluidVariant variant, long droplets) {
        return new FluidStack(variant.getFluid(), (int) Math.min(Integer.MAX_VALUE, droplets / DROPLETS_PER_MB), variant.copyNbt());
    }

    static FluidVariant toVariant(FluidStack stack) {
        return FluidVariant.of(stack.getFluid(), stack.getTag());
    }

    @Override
    protected CompoundTag createSnapshot() {
        return state.capture();
    }

    @Override
    protected void readSnapshot(CompoundTag snapshot) {
        state.restore(snapshot);
    }

    @Override
    protected void onFinalCommit() {
        state.commit();
    }

    @Override
    public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        FluidStack offer = toStack(resource, maxAmount);
        if (resource.isBlank() || offer.isEmpty()) return 0;
        IFluidHandler fluids = handler.get();
        if (fluids.fill(offer, IFluidHandler.FluidAction.SIMULATE) <= 0) return 0;
        updateSnapshots(transaction);
        return fluids.fill(offer, IFluidHandler.FluidAction.EXECUTE) * DROPLETS_PER_MB;
    }

    @Override
    public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        FluidStack wanted = toStack(resource, maxAmount);
        if (resource.isBlank() || wanted.isEmpty()) return 0;
        IFluidHandler fluids = handler.get();
        if (fluids.drain(wanted, IFluidHandler.FluidAction.SIMULATE).isEmpty()) return 0;
        updateSnapshots(transaction);
        return fluids.drain(wanted, IFluidHandler.FluidAction.EXECUTE).getAmount() * DROPLETS_PER_MB;
    }

    @Override
    public Iterator<StorageView<FluidVariant>> iterator(TransactionContext transaction) {
        IFluidHandler fluids = handler.get();
        List<StorageView<FluidVariant>> views = new ArrayList<StorageView<FluidVariant>>(fluids.getTanks());
        for (int tank = 0; tank < fluids.getTanks(); tank++) {
            final int index = tank;
            views.add(new StorageView<FluidVariant>() {
                private FluidStack stack() {
                    IFluidHandler current = handler.get();
                    return index < current.getTanks() ? current.getFluidInTank(index) : FluidStack.EMPTY;
                }

                @Override
                public long extract(FluidVariant resource, long maxAmount, TransactionContext tx) {
                    FluidStack stored = stack();
                    if (stored.isEmpty() || !toVariant(stored).equals(resource)) return 0;
                    return FluidHandlerStorage.this.extract(resource, maxAmount, tx);
                }

                @Override
                public boolean isResourceBlank() {
                    return stack().isEmpty();
                }

                @Override
                public FluidVariant getResource() {
                    FluidStack stored = stack();
                    return stored.isEmpty() ? FluidVariant.blank() : toVariant(stored);
                }

                @Override
                public long getAmount() {
                    return stack().getAmount() * DROPLETS_PER_MB;
                }

                @Override
                public long getCapacity() {
                    IFluidHandler current = handler.get();
                    return index < current.getTanks() ? current.getTankCapacity(index) * DROPLETS_PER_MB : 0;
                }
            });
        }
        return views.iterator();
    }
}
