package dev.deepdaddyttv.deepnullreforged.capability;

import dev.deepdaddyttv.deepnullreforged.capability.legacy.IEnergyStorage;
import dev.deepdaddyttv.deepnullreforged.capability.legacy.IFluidHandler;
import dev.deepdaddyttv.deepnullreforged.capability.legacy.IFluidHandlerItem;
import dev.deepdaddyttv.deepnullreforged.capability.legacy.IItemHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

/**
 * Reads other blocks' and items' transfer capabilities as DeepNull's slot-based handlers. NeoForge 26.3 removed
 * its own adapters along with the legacy handler interfaces, so the adapters live here.
 */
public final class LegacyCapabilityBridge {
    private LegacyCapabilityBridge() {
    }

    public static @Nullable IItemHandler getItemHandler(Level level, BlockPos pos, @Nullable Direction side) {
        return adaptItemHandler(level.getCapability(Capabilities.Item.BLOCK, pos, side));
    }

    public static @Nullable IFluidHandler getFluidHandler(Level level, BlockPos pos, @Nullable Direction side) {
        return adaptFluidHandler(level.getCapability(Capabilities.Fluid.BLOCK, pos, side));
    }

    public static @Nullable IEnergyStorage getEnergyStorage(ItemStack stack) {
        return adaptEnergyStorage(stack.getCapability(Capabilities.Energy.ITEM, ItemAccess.forStack(stack)));
    }

    public static @Nullable IItemHandler adaptItemHandler(@Nullable ResourceHandler<ItemResource> handler) {
        return handler == null ? null : new ItemAdapter(handler);
    }

    public static @Nullable IFluidHandler adaptFluidHandler(@Nullable ResourceHandler<FluidResource> handler) {
        return handler == null ? null : new FluidAdapter(handler);
    }

    public static @Nullable IFluidHandlerItem adaptFluidHandlerItem(@Nullable ResourceHandler<FluidResource> handler, ItemAccess access) {
        return handler == null ? null : new FluidItemAdapter(handler, access);
    }

    public static @Nullable IEnergyStorage adaptEnergyStorage(@Nullable EnergyHandler handler) {
        return handler == null ? null : new EnergyAdapter(handler);
    }

    private record ItemAdapter(ResourceHandler<ItemResource> handler) implements IItemHandler {
        @Override
        public int getSlots() {
            return handler.size();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return ItemUtil.getStack(handler, slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return ItemUtil.insertItemReturnRemaining(handler, slot, stack, simulate, null);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemResource resource = handler.getResource(slot);
            if (resource.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            try (Transaction transaction = Transaction.openRoot()) {
                int extracted = handler.extract(slot, resource, Math.min(amount, resource.getMaxStackSize()), transaction);
                if (!simulate) {
                    transaction.commit();
                }
                return resource.toStack(extracted);
            }
        }

        @Override
        public int getSlotLimit(int slot) {
            return handler.getCapacityAsInt(slot, ItemResource.EMPTY);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return handler.isValid(slot, ItemResource.of(stack));
        }
    }

    private static class FluidAdapter implements IFluidHandler {
        protected final ResourceHandler<FluidResource> handler;

        FluidAdapter(ResourceHandler<FluidResource> handler) {
            this.handler = handler;
        }

        @Override
        public int getTanks() {
            return handler.size();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return FluidUtil.getStack(handler, tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            return handler.getCapacityAsInt(tank, FluidResource.EMPTY);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return handler.isValid(tank, FluidResource.of(stack));
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) {
                return 0;
            }
            try (Transaction transaction = Transaction.openRoot()) {
                int filled = handler.insert(FluidResource.of(resource), resource.getAmount(), transaction);
                if (action.execute()) {
                    transaction.commit();
                }
                return filled;
            }
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) {
                return FluidStack.EMPTY;
            }
            FluidResource wanted = FluidResource.of(resource);
            try (Transaction transaction = Transaction.openRoot()) {
                int drained = handler.extract(wanted, resource.getAmount(), transaction);
                if (action.execute()) {
                    transaction.commit();
                }
                return wanted.toStack(drained);
            }
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (maxDrain <= 0) {
                return FluidStack.EMPTY;
            }
            for (int tank = 0; tank < handler.size(); tank++) {
                FluidResource resource = handler.getResource(tank);
                if (resource.isEmpty()) {
                    continue;
                }
                try (Transaction transaction = Transaction.openRoot()) {
                    int drained = handler.extract(resource, maxDrain, transaction);
                    if (drained <= 0) {
                        continue;
                    }
                    if (action.execute()) {
                        transaction.commit();
                    }
                    return resource.toStack(drained);
                }
            }
            return FluidStack.EMPTY;
        }
    }

    private static final class FluidItemAdapter extends FluidAdapter implements IFluidHandlerItem {
        private final ItemAccess access;

        FluidItemAdapter(ResourceHandler<FluidResource> handler, ItemAccess access) {
            super(handler);
            this.access = access;
        }

        @Override
        public ItemStack getContainer() {
            return access.getResource().toStack(access.getAmount());
        }
    }

    private record EnergyAdapter(EnergyHandler handler) implements IEnergyStorage {
        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            if (toReceive <= 0) {
                return 0;
            }
            try (Transaction transaction = Transaction.openRoot()) {
                int received = handler.insert(toReceive, transaction);
                if (!simulate) {
                    transaction.commit();
                }
                return received;
            }
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            if (toExtract <= 0) {
                return 0;
            }
            try (Transaction transaction = Transaction.openRoot()) {
                int extracted = handler.extract(toExtract, transaction);
                if (!simulate) {
                    transaction.commit();
                }
                return extracted;
            }
        }

        @Override
        public int getEnergyStored() {
            return handler.getAmountAsInt();
        }

        @Override
        public int getMaxEnergyStored() {
            return handler.getCapacityAsInt();
        }

        @Override
        public boolean canExtract() {
            return handler.getCapacityAsLong() > 0;
        }

        @Override
        public boolean canReceive() {
            return handler.getCapacityAsLong() > 0;
        }
    }
}
