package dev.deepdaddyttv.deepnullreforged.capability;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;

/**
 * Fabric Transfer API views of a docking station. Every view reads the dock's live stored Null on each call,
 * so side queries never see stale state, and every mutation is journaled against one dock snapshot so an
 * aborted transaction restores items, fluids, energy and the generator buffer together.
 */
public final class DockTransferStorages {
    private final DeepNullDockBlockEntity dock;
    private final Journal journal = new Journal();
    private final ItemStorage items = new ItemStorage(() -> itemHandler(true));
    private final ItemStorage storingItems = new ItemStorage(() -> itemHandler(false));
    private final ItemStorage pullingItems = new ItemStorage(this::pullingHandler);
    private final FluidStorage fluids = new FluidStorage(true);
    private final FluidStorage storingFluids = new FluidStorage(false);
    private final EnergyView energy = new EnergyView();

    public DockTransferStorages(DeepNullDockBlockEntity dock) {
        this.dock = dock;
    }

    public SlottedStorage<ItemVariant> items() {
        return items;
    }

    /**
     * The docked Null's slots, refusing the items its filter discards. Hoppers, pipes and the dock's own Pull faces throw
     * those away at once, but a Null Controller first offers them to every linked Null that may store them.
     */
    public SlottedStorage<ItemVariant> storingItems() {
        return storingItems;
    }

    /** What the dock's own Pull faces fill: they destroy what the filter discards, but stop at a slot's void limit. */
    public SlottedStorage<ItemVariant> pullingItems() {
        return pullingItems;
    }

    public @Nullable SlottedStorage<FluidVariant> fluids() {
        DeepNullInventory inventory = dock.createInventory();
        return inventory != null && inventory.supportsFluidStorage() ? fluids : null;
    }

    /**
     * The docked Null's tanks, refusing the fluids its filter discards. Pipes and the dock's own Pull faces pour those
     * away at once, but a Null Controller first offers them to every linked Null that may store them.
     */
    public @Nullable SlottedStorage<FluidVariant> storingFluids() {
        return fluids() == null ? null : storingFluids;
    }

    public @Nullable EnergyStorage energy() {
        DeepNullInventory inventory = dock.createInventory();
        return inventory != null && inventory.hasEnergyUpgrade() ? energy : null;
    }

    /** A side's view of a storage: inserts and extracts pass only while that side's mode allows them. */
    public static final class GatedSlottedStorage<T> implements SlottedStorage<T> {
        private final SlottedStorage<T> delegate;
        private final java.util.function.BooleanSupplier canInsert;
        private final java.util.function.BooleanSupplier canExtract;

        public GatedSlottedStorage(SlottedStorage<T> delegate, java.util.function.BooleanSupplier canInsert, java.util.function.BooleanSupplier canExtract) {
            this.delegate = delegate;
            this.canInsert = canInsert;
            this.canExtract = canExtract;
        }

        @Override
        public int getSlotCount() {
            return delegate.getSlotCount();
        }

        @Override
        public SingleSlotStorage<T> getSlot(int slot) {
            return new GatedSlot<>(delegate.getSlot(slot), canInsert, canExtract);
        }

        @Override
        public long insert(T resource, long maxAmount, TransactionContext transaction) {
            return canInsert.getAsBoolean() ? delegate.insert(resource, maxAmount, transaction) : 0;
        }

        @Override
        public long extract(T resource, long maxAmount, TransactionContext transaction) {
            return canExtract.getAsBoolean() ? delegate.extract(resource, maxAmount, transaction) : 0;
        }

        @Override
        public boolean supportsInsertion() {
            return canInsert.getAsBoolean() && delegate.supportsInsertion();
        }

        @Override
        public boolean supportsExtraction() {
            return canExtract.getAsBoolean() && delegate.supportsExtraction();
        }

        @Override
        public Iterator<StorageView<T>> iterator() {
            List<StorageView<T>> views = new ArrayList<>();
            for (int slot = 0; slot < delegate.getSlotCount(); slot++) {
                views.add(getSlot(slot));
            }
            return views.iterator();
        }
    }

    private record GatedSlot<T>(SingleSlotStorage<T> delegate, java.util.function.BooleanSupplier canInsert,
                                java.util.function.BooleanSupplier canExtract) implements SingleSlotStorage<T> {
        @Override
        public long insert(T resource, long maxAmount, TransactionContext transaction) {
            return canInsert.getAsBoolean() ? delegate.insert(resource, maxAmount, transaction) : 0;
        }

        @Override
        public long extract(T resource, long maxAmount, TransactionContext transaction) {
            return canExtract.getAsBoolean() ? delegate.extract(resource, maxAmount, transaction) : 0;
        }

        @Override
        public boolean isResourceBlank() {
            return delegate.isResourceBlank();
        }

        @Override
        public T getResource() {
            return delegate.getResource();
        }

        @Override
        public long getAmount() {
            return delegate.getAmount();
        }

        @Override
        public long getCapacity() {
            return delegate.getCapacity();
        }
    }

    /** A side's view of the docked Null's energy, gated the same way. */
    public record GatedEnergy(EnergyStorage delegate, java.util.function.BooleanSupplier canExtract,
                              java.util.function.BooleanSupplier canInsert) implements EnergyStorage {
        @Override
        public long insert(long maxAmount, TransactionContext transaction) {
            return canInsert.getAsBoolean() ? delegate.insert(maxAmount, transaction) : 0;
        }

        @Override
        public long extract(long maxAmount, TransactionContext transaction) {
            return canExtract.getAsBoolean() ? delegate.extract(maxAmount, transaction) : 0;
        }

        @Override
        public boolean supportsInsertion() {
            return canInsert.getAsBoolean();
        }

        @Override
        public boolean supportsExtraction() {
            return canExtract.getAsBoolean();
        }

        @Override
        public long getAmount() {
            return delegate.getAmount();
        }

        @Override
        public long getCapacity() {
            return delegate.getCapacity();
        }
    }

    private static int clampInt(long value) {
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, value));
    }

    // A Null on an Ender channel keeps its storage in the channel, so the channel joins the transaction too.
    private void snapshot(TransactionContext transaction) {
        journal.updateSnapshots(transaction);
        dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory inventory = dock.createInventory();
        if (inventory != null) {
            inventory.snapshotLinkedStorage(transaction);
        }
    }

    private final class Journal extends SnapshotParticipant<DeepNullDockBlockEntity.DockState> {
        @Override
        protected DeepNullDockBlockEntity.DockState createSnapshot() {
            return dock.snapshotState();
        }

        @Override
        protected void readSnapshot(DeepNullDockBlockEntity.DockState snapshot) {
            dock.restoreState(snapshot);
        }

        @Override
        protected void onFinalCommit() {
            dock.markStoredDeepNullChanged();
        }
    }

    private IItemHandler pullingHandler() {
        return dock.getPullingAutomationHandler();
    }

    private IItemHandler itemHandler(boolean discards) {
        return discards ? dock.getAutomationHandler(null) : dock.getStoringAutomationHandler();
    }

    private final class ItemStorage implements SlottedStorage<ItemVariant> {
        /** The dock's handler to fill and empty. They differ in what they destroy and what they refuse. */
        private final Supplier<IItemHandler> source;

        private ItemStorage(Supplier<IItemHandler> source) {
            this.source = source;
        }

        private IItemHandler handler() {
            return source.get();
        }

        @Override
        public int getSlotCount() {
            return handler().getSlots();
        }

        @Override
        public SingleSlotStorage<ItemVariant> getSlot(int slot) {
            return new ItemSlot(slot, source);
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource.isBlank() || maxAmount <= 0) {
                return 0;
            }
            if (handler() instanceof DeepNullDockBlockEntity.DockAutomationHandler preferred) {
                // Hoppers and pipes: fill the slot that already holds the item before starting an empty one.
                ItemStack offered = resource.toStack(clampInt(maxAmount));
                int accepted = offered.getCount() - preferred.insertPreferred(offered.copy(), true).getCount();
                if (accepted <= 0) {
                    return 0;
                }
                snapshot(transaction);
                return accepted - preferred.insertPreferred(offered.copyWithCount(accepted), false).getCount();
            }
            long inserted = 0;
            for (int slot = 0; slot < getSlotCount() && inserted < maxAmount; slot++) {
                inserted += new ItemSlot(slot, source).insert(resource, maxAmount - inserted, transaction);
            }
            return inserted;
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            long extracted = 0;
            for (int slot = 0; slot < getSlotCount() && extracted < maxAmount; slot++) {
                extracted += new ItemSlot(slot, source).extract(resource, maxAmount - extracted, transaction);
            }
            return extracted;
        }

        @Override
        public Iterator<StorageView<ItemVariant>> iterator() {
            List<StorageView<ItemVariant>> views = new ArrayList<>();
            for (int slot = 0; slot < getSlotCount(); slot++) {
                views.add(new ItemSlot(slot, source));
            }
            return views.iterator();
        }
    }

    private final class ItemSlot implements SingleSlotStorage<ItemVariant> {
        private final int slot;
        private final Supplier<IItemHandler> source;

        private ItemSlot(int slot, Supplier<IItemHandler> source) {
            this.slot = slot;
            this.source = source;
        }

        private IItemHandler handler() {
            return source.get();
        }

        private boolean valid() {
            return slot >= 0 && slot < handler().getSlots();
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource.isBlank() || maxAmount <= 0 || !valid()) {
                return 0;
            }
            ItemStack offered = resource.toStack(clampInt(maxAmount));
            ItemStack simulated = handler().insertItem(slot, offered, true);
            int accepted = offered.getCount() - simulated.getCount();
            if (accepted <= 0) {
                return 0;
            }
            snapshot(transaction);
            ItemStack remainder = handler().insertItem(slot, offered.copyWithCount(accepted), false);
            return accepted - remainder.getCount();
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            if (resource.isBlank() || maxAmount <= 0 || !valid() || !resource.matches(handler().getStackInSlot(slot))) {
                return 0;
            }
            ItemStack simulated = handler().extractItem(slot, clampInt(maxAmount), true);
            if (simulated.isEmpty() || !resource.matches(simulated)) {
                return 0;
            }
            snapshot(transaction);
            return handler().extractItem(slot, simulated.getCount(), false).getCount();
        }

        @Override
        public boolean isResourceBlank() {
            return getResource().isBlank();
        }

        @Override
        public ItemVariant getResource() {
            return valid() ? ItemVariant.of(handler().getStackInSlot(slot)) : ItemVariant.blank();
        }

        @Override
        public long getAmount() {
            return valid() ? handler().getStackInSlot(slot).getCount() : 0;
        }

        @Override
        public long getCapacity() {
            // Report the real DeepNull slot limit, not a vanilla stack size.
            return valid() ? handler().getSlotLimit(slot) : 0;
        }
    }

    private final class FluidStorage implements SlottedStorage<FluidVariant> {
        /** Whether fluids the filter discards are swallowed; otherwise they are refused. */
        private final boolean swallowsDiscarded;

        private FluidStorage(boolean swallowsDiscarded) {
            this.swallowsDiscarded = swallowsDiscarded;
        }

        @Override
        public int getSlotCount() {
            DeepNullInventory inventory = dock.createInventory();
            return inventory != null && inventory.supportsFluidStorage() ? inventory.getFluidSlotCount() : 0;
        }

        @Override
        public SingleSlotStorage<FluidVariant> getSlot(int slot) {
            return new FluidSlot(slot, swallowsDiscarded);
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            DeepNullInventory inventory = dock.createInventory();
            int millibuckets = clampInt(maxAmount / FluidSlot.DROPLETS_PER_MB);
            if (inventory == null || !inventory.supportsFluidStorage() || millibuckets <= 0 || !FluidSlot.representable(resource)) {
                return 0;
            }
            // Pipes and pumps: fill the tank that already holds the fluid before starting an empty one.
            FluidStack offered = new FluidStack(resource.getFluid(), millibuckets);
            if (swallowsDiscarded && inventory.discardsFluid(offered)) {
                return maxAmount;
            }
            int accepted = inventory.fillFluid(offered, true);
            if (accepted <= 0) {
                return 0;
            }
            snapshot(transaction);
            DeepNullInventory live = dock.createInventory();
            return live == null ? 0 : (long) live.fillFluid(offered.copyWithAmount(accepted), false) * FluidSlot.DROPLETS_PER_MB;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            long extracted = 0;
            for (int slot = 0; slot < getSlotCount() && extracted < maxAmount; slot++) {
                extracted += new FluidSlot(slot, swallowsDiscarded).extract(resource, maxAmount - extracted, transaction);
            }
            return extracted;
        }

        @Override
        public Iterator<StorageView<FluidVariant>> iterator() {
            List<StorageView<FluidVariant>> views = new ArrayList<>();
            for (int slot = 0; slot < getSlotCount(); slot++) {
                views.add(new FluidSlot(slot, swallowsDiscarded));
            }
            return views.iterator();
        }
    }

    private final class FluidSlot implements SingleSlotStorage<FluidVariant> {
        static final long DROPLETS_PER_MB = FluidConstants.BUCKET / FluidType.BUCKET_VOLUME;
        private final int slot;
        private final boolean swallowsDiscarded;

        private FluidSlot(int slot, boolean swallowsDiscarded) {
            this.slot = slot;
            this.swallowsDiscarded = swallowsDiscarded;
        }

        private @Nullable DeepNullInventory inventory() {
            DeepNullInventory inventory = dock.createInventory();
            if (inventory == null || !inventory.supportsFluidStorage() || slot < 0 || slot >= inventory.getFluidSlotCount()) {
                return null;
            }
            return inventory;
        }

        static boolean representable(FluidVariant resource) {
            // Tanks store plain fluids in whole millibuckets; refuse variants we cannot keep faithfully.
            return !resource.isBlank() && resource.equals(FluidVariant.of(resource.getFluid()));
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            DeepNullInventory inventory = inventory();
            int millibuckets = clampInt(maxAmount / DROPLETS_PER_MB);
            if (inventory == null || millibuckets <= 0 || !representable(resource)) {
                return 0;
            }
            FluidStack offered = new FluidStack(resource.getFluid(), millibuckets);
            if (swallowsDiscarded && inventory.discardsFluid(offered)) {
                return maxAmount;
            }
            // Keep a fluid in the tank that already holds it: an empty tank only takes it once those are full.
            if (inventory.getFluidInSlot(slot).isEmpty() && inventory.hasMatchingFluidSlotWithRoom(offered)) {
                return 0;
            }
            int accepted = inventory.fillFluid(slot, offered, true);
            if (accepted <= 0) {
                return 0;
            }
            snapshot(transaction);
            DeepNullInventory live = inventory();
            return live == null ? 0 : (long) live.fillFluid(slot, offered.copyWithAmount(accepted), false) * DROPLETS_PER_MB;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            DeepNullInventory inventory = inventory();
            int millibuckets = clampInt(maxAmount / DROPLETS_PER_MB);
            // Pipes, tanks and storage buses may always drain a docked DampNull; Auto-Export only decides
            // whether the dock pushes out on its own.
            if (inventory == null || millibuckets <= 0 || !representable(resource)) {
                return 0;
            }
            FluidStack existing = inventory.getFluidInSlot(slot);
            if (existing.isEmpty() || existing.getFluid() != resource.getFluid()) {
                return 0;
            }
            FluidStack simulated = inventory.drainFluid(slot, millibuckets, true);
            if (simulated.isEmpty()) {
                return 0;
            }
            snapshot(transaction);
            DeepNullInventory live = inventory();
            return live == null ? 0 : (long) live.drainFluid(slot, simulated.getAmount(), false).getAmount() * DROPLETS_PER_MB;
        }

        @Override
        public boolean isResourceBlank() {
            return getResource().isBlank();
        }

        @Override
        public FluidVariant getResource() {
            DeepNullInventory inventory = inventory();
            FluidStack stack = inventory == null ? FluidStack.EMPTY : inventory.getFluidInSlot(slot);
            return stack.isEmpty() ? FluidVariant.blank() : FluidVariant.of(stack.getFluid());
        }

        @Override
        public long getAmount() {
            DeepNullInventory inventory = inventory();
            return inventory == null ? 0 : (long) inventory.getFluidInSlot(slot).getAmount() * DROPLETS_PER_MB;
        }

        @Override
        public long getCapacity() {
            DeepNullInventory inventory = inventory();
            return inventory == null ? 0 : (long) inventory.getFluidCapacity() * DROPLETS_PER_MB;
        }
    }

    private final class EnergyView implements EnergyStorage {
        private @Nullable DeepNullInventory inventory() {
            DeepNullInventory inventory = dock.createInventory();
            return inventory != null && inventory.hasEnergyUpgrade() ? inventory : null;
        }

        @Override
        public long insert(long maxAmount, TransactionContext transaction) {
            DeepNullInventory inventory = inventory();
            // Which faces take energy in is decided by the Dock Sides wrappers (GatedEnergy): Push faces and the
            // side-less view of a pushing dock refuse it, so a battery can't hand energy straight back.
            if (inventory == null || maxAmount <= 0) {
                return 0;
            }
            int accepted = inventory.receiveEnergy(clampInt(maxAmount), true);
            if (accepted <= 0) {
                return 0;
            }
            snapshot(transaction);
            DeepNullInventory live = inventory();
            return live == null ? 0 : live.receiveEnergy(accepted, false);
        }

        @Override
        public long extract(long maxAmount, TransactionContext transaction) {
            DeepNullInventory inventory = inventory();
            // Machines may always draw energy from a docked Null through an open face.
            if (inventory == null || maxAmount <= 0) {
                return 0;
            }
            int available = inventory.extractEnergy(clampInt(maxAmount), true);
            if (available <= 0) {
                return 0;
            }
            snapshot(transaction);
            DeepNullInventory live = inventory();
            return live == null ? 0 : live.extractEnergy(available, false);
        }


        @Override
        public long getAmount() {
            DeepNullInventory inventory = inventory();
            return inventory == null ? 0 : inventory.getEnergyStored();
        }

        @Override
        public long getCapacity() {
            DeepNullInventory inventory = inventory();
            return inventory == null ? 0 : inventory.getEnergyCapacity();
        }
    }
}
