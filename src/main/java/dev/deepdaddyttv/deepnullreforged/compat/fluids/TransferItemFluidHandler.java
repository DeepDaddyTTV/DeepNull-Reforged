package dev.deepdaddyttv.deepnullreforged.compat.fluids;

import dev.deepdaddyttv.deepnullreforged.compat.fluids.capability.IFluidHandlerItem;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Lets the NeoForge-style fluid code reach any item that exposes {@link FluidStorage#ITEM}, such as another DampNull or a
 * modded tank. The item lives in a one-slot container so the storage can swap it, and {@link #getContainer()} hands back
 * whatever the item became. Fabric counts fluid in droplets (81 per mB); only whole millibuckets are moved.
 */
final class TransferItemFluidHandler implements IFluidHandlerItem {
    private static final long DROPLETS_PER_MB = 81L;

    private final SimpleContainer container;
    private final ContainerItemContext context;

    private TransferItemFluidHandler(SimpleContainer container) {
        this.container = container;
        this.context = ContainerItemContext.ofSingleSlot(ContainerStorage.of(container, null).getSlot(0));
    }

    static Optional<IFluidHandlerItem> of(ItemStack stack) {
        SimpleContainer container = new SimpleContainer(1);
        container.setItem(0, stack.copy());
        TransferItemFluidHandler handler = new TransferItemFluidHandler(container);
        return handler.storage() == null ? Optional.empty() : Optional.of(handler);
    }

    private @Nullable Storage<FluidVariant> storage() {
        return context.find(FluidStorage.ITEM);
    }

    private List<StorageView<FluidVariant>> views() {
        List<StorageView<FluidVariant>> views = new ArrayList<>();
        Storage<FluidVariant> storage = storage();
        if (storage != null) {
            for (StorageView<FluidVariant> view : storage) {
                views.add(view);
            }
        }
        return views;
    }

    @Override
    public ItemStack getContainer() {
        return container.getItem(0);
    }

    @Override
    public int getTanks() {
        return views().size();
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        List<StorageView<FluidVariant>> views = views();
        if (tank < 0 || tank >= views.size() || views.get(tank).isResourceBlank()) {
            return FluidStack.EMPTY;
        }
        StorageView<FluidVariant> view = views.get(tank);
        return new FluidStack(view.getResource().getFluid(), (int) Math.min(Integer.MAX_VALUE, view.getAmount() / DROPLETS_PER_MB));
    }

    @Override
    public int getTankCapacity(int tank) {
        List<StorageView<FluidVariant>> views = views();
        return tank < 0 || tank >= views.size() ? 0 : (int) Math.min(Integer.MAX_VALUE, views.get(tank).getCapacity() / DROPLETS_PER_MB);
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return !stack.isEmpty() && fill(stack.copyWithAmount(1), FluidAction.SIMULATE) > 0;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        Storage<FluidVariant> storage = storage();
        if (storage == null || resource.isEmpty()) {
            return 0;
        }
        FluidVariant variant = FluidVariant.of(resource.getFluid());
        long accepted;
        try (Transaction simulation = Transaction.openOuter()) {
            accepted = storage.insert(variant, resource.getAmount() * DROPLETS_PER_MB, simulation) / DROPLETS_PER_MB;
        }
        if (accepted <= 0 || action.simulate()) {
            return (int) Math.max(0, accepted);
        }
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(variant, accepted * DROPLETS_PER_MB, transaction);
            if (inserted != accepted * DROPLETS_PER_MB) {
                return 0;
            }
            transaction.commit();
        }
        return (int) accepted;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        Storage<FluidVariant> storage = storage();
        if (storage == null || resource.isEmpty()) {
            return FluidStack.EMPTY;
        }
        FluidVariant variant = FluidVariant.of(resource.getFluid());
        long available;
        try (Transaction simulation = Transaction.openOuter()) {
            available = storage.extract(variant, resource.getAmount() * DROPLETS_PER_MB, simulation) / DROPLETS_PER_MB;
        }
        if (available <= 0) {
            return FluidStack.EMPTY;
        }
        if (!action.simulate()) {
            try (Transaction transaction = Transaction.openOuter()) {
                if (storage.extract(variant, available * DROPLETS_PER_MB, transaction) != available * DROPLETS_PER_MB) {
                    return FluidStack.EMPTY;
                }
                transaction.commit();
            }
        }
        return new FluidStack(resource.getFluid(), (int) available);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        for (StorageView<FluidVariant> view : views()) {
            if (!view.isResourceBlank() && view.getAmount() >= DROPLETS_PER_MB) {
                return drain(new FluidStack(view.getResource().getFluid(), maxDrain), action);
            }
        }
        return FluidStack.EMPTY;
    }
}
