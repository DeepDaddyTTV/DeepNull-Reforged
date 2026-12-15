package net.neoforged.neoforge.fluids.capability.wrappers;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * An item fluid handler over a Fabric Transfer API item storage (FluidStorage.ITEM), for containers other than vanilla
 * buckets. Works on a copy of one item; {@link #getContainer()} gives the item as it is after the executed changes.
 * Fabric counts fluids in droplets (81 per millibucket).
 */
public final class TransferItemFluidHandler implements IFluidHandlerItem {
    private static final long DROPLETS_PER_MB = 81L;

    private final net.minecraft.world.SimpleContainer container;
    private final Storage<FluidVariant> storage;

    private TransferItemFluidHandler(net.minecraft.world.SimpleContainer container, Storage<FluidVariant> storage) {
        this.container = container;
        this.storage = storage;
    }

    public static @Nullable TransferItemFluidHandler of(ItemStack stack) {
        // A one-slot container holding a copy, so the item can change (fill, empty, turn into another item).
        net.minecraft.world.SimpleContainer container = new net.minecraft.world.SimpleContainer(1);
        container.setItem(0, stack.copyWithCount(1));
        ContainerItemContext context = ContainerItemContext.ofSingleSlot(
                net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage.of(container, null).getSlot(0));
        Storage<FluidVariant> storage = context.find(FluidStorage.ITEM);
        return storage == null ? null : new TransferItemFluidHandler(container, storage);
    }

    private List<StorageView<FluidVariant>> views() {
        List<StorageView<FluidVariant>> views = new ArrayList<>();
        for (StorageView<FluidVariant> view : storage) {
            views.add(view);
        }
        return views;
    }

    @Override
    public ItemStack getContainer() {
        return container.getItem(0);
    }

    @Override
    public int getTanks() {
        return Math.max(1, views().size());
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        List<StorageView<FluidVariant>> views = views();
        if (tank < 0 || tank >= views.size() || views.get(tank).isResourceBlank()) {
            return FluidStack.EMPTY;
        }
        StorageView<FluidVariant> view = views.get(tank);
        return new FluidStack(view.getResource().getFluid(), (int) (view.getAmount() / DROPLETS_PER_MB));
    }

    @Override
    public int getTankCapacity(int tank) {
        List<StorageView<FluidVariant>> views = views();
        return tank < 0 || tank >= views.size() ? 0 : (int) Math.min(Integer.MAX_VALUE, views.get(tank).getCapacity() / DROPLETS_PER_MB);
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return true;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !storage.supportsInsertion()) {
            return 0;
        }
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(FluidVariant.of(resource.getFluid()), resource.getAmount() * DROPLETS_PER_MB, transaction);
            // Only whole millibuckets count; a container that takes part of one takes none of it.
            long whole = inserted / DROPLETS_PER_MB;
            if (whole <= 0 || inserted % DROPLETS_PER_MB != 0) {
                return 0;
            }
            if (!action.simulate()) {
                transaction.commit();
            }
            return (int) whole;
        }
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !storage.supportsExtraction()) {
            return FluidStack.EMPTY;
        }
        try (Transaction transaction = Transaction.openOuter()) {
            long extracted = storage.extract(FluidVariant.of(resource.getFluid()), resource.getAmount() * DROPLETS_PER_MB, transaction);
            long whole = extracted / DROPLETS_PER_MB;
            if (whole <= 0 || extracted % DROPLETS_PER_MB != 0) {
                return FluidStack.EMPTY;
            }
            if (!action.simulate()) {
                transaction.commit();
            }
            return resource.copyWithAmount((int) whole);
        }
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        for (StorageView<FluidVariant> view : views()) {
            if (!view.isResourceBlank() && view.getAmount() > 0) {
                return drain(new FluidStack(view.getResource().getFluid(), maxDrain), action);
            }
        }
        return FluidStack.EMPTY;
    }
}
