package dev.deepdaddyttv.deepnullreforged.block.entity;

import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.Direction;
import dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.platform.transfer.FluidHandlerStorage;
import dev.deepdaddyttv.deepnullreforged.platform.transfer.ItemHandlerStorage;
import dev.deepdaddyttv.deepnullreforged.platform.transfer.StorageState;
import net.fabricmc.fabric.api.block.entity.BlockEntityClientSerializable;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandler;
import dev.deepdaddyttv.deepnullreforged.platform.items.EmptyHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.platform.items.ItemStackHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class DeepNullDockBlockEntity extends BlockEntity implements BlockEntityClientSerializable {
    private final ItemStackHandler holder = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            return stack.getItem() instanceof DeepNullItem || stack.getItem() instanceof DampNullItem;
        }

        @Override
        public int getSlotLimit(int slot) { return 1; }

        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };

    /** Docked DeepNull storage as automation sees it: the default Keep 1 mode extracts everything (main line). */
    private final IItemHandler dockItems = new IItemHandler() {
        private IItemHandler nested() {
            ItemStack nested = getNull();
            return nested.getItem() instanceof DeepNullItem ? ((DeepNullItem) nested.getItem()).createHandler(nested) : EmptyHandler.INSTANCE;
        }

        @Override
        public int getSlots() { return nested().getSlots(); }

        @Nonnull
        @Override
        public ItemStack getStackInSlot(int slot) { return nested().getStackInSlot(slot); }

        @Nonnull
        @Override
        public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
            return nested().insertItem(slot, stack, simulate);
        }

        @Nonnull
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            IItemHandler nested = nested();
            return nested instanceof DeepNullItemHandler
                    ? ((DeepNullItemHandler) nested).extractItemForDockAutomation(slot, amount, simulate)
                    : nested.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) { return nested().getSlotLimit(slot); }

        @Override
        public boolean isItemValid(int slot, @Nonnull ItemStack stack) { return nested().isItemValid(slot, stack); }
    };

    /** Transactions snapshot the docked Null's NBT; the Null's handlers live entirely in that tag. */
    private final StorageState nullState = new StorageState() {
        @Override
        public CompoundTag capture() {
            CompoundTag snapshot = new CompoundTag();
            CompoundTag tag = getNull().getTag();
            if (tag != null) snapshot.put("Tag", tag.copy());
            return snapshot;
        }

        @Override
        public void restore(CompoundTag snapshot) {
            getNull().setTag(snapshot.contains("Tag") ? snapshot.getCompound("Tag").copy() : null);
        }

        @Override
        public void commit() {
            setChanged();
        }
    };
    private final StorageState holderState = new StorageState() {
        @Override
        public CompoundTag capture() {
            return holder.serializeNBT();
        }

        @Override
        public void restore(CompoundTag snapshot) {
            holder.deserializeNBT(snapshot);
        }

        @Override
        public void commit() {
            changed();
        }
    };
    private final Storage<ItemVariant> dockItemStorage = new ItemHandlerStorage(() -> dockItems, nullState);
    private final Storage<ItemVariant> holderStorage = new ItemHandlerStorage(() -> holder, holderState);
    private final Storage<FluidVariant> dockFluidStorage = new FluidHandlerStorage(() -> {
        ItemStack nested = getNull();
        return ((DampNullItem) nested.getItem()).createHandler(nested);
    }, nullState);

    /** Automation registration for the dock: hoppers, pipes and other mods' fluid transfer. */
    public static void registerStorages() {
        ItemStorage.SIDED.registerForBlockEntity((dock, side) -> dock.getItemStorage(side), ModContent.DEEP_NULL_DOCK_TILE.get());
        FluidStorage.SIDED.registerForBlockEntity((dock, side) -> dock.fluidStorage(), ModContent.DEEP_NULL_DOCK_TILE.get());
    }

    public Storage<ItemVariant> getItemStorage(@Nullable Direction side) {
        return getNull().getItem() instanceof DeepNullItem ? dockItemStorage : holderStorage;
    }

    @Nullable
    private Storage<FluidVariant> fluidStorage() {
        return getNull().getItem() instanceof DampNullItem ? dockFluidStorage : null;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            sync();
        }
    }

    public DeepNullDockBlockEntity() {
        super(ModContent.DEEP_NULL_DOCK_TILE.get());
    }

    public ItemStack getNull() { return holder.getStackInSlot(0); }

    public boolean insertNull(ItemStack stack) {
        if (!getNull().isEmpty() || !holder.isItemValid(0, stack)) return false;
        ItemStack one = stack.copy();
        one.setCount(1);
        holder.setStackInSlot(0, one);
        stack.shrink(1);
        return true;
    }

    public ItemStack removeNull() {
        return holder.extractItem(0, 1, false);
    }

    @Override
    public CompoundTag save(CompoundTag root) {
        super.save(root);
        root.put("Null", holder.serializeNBT());
        return root;
    }

    @Override
    public void load(BlockState state, CompoundTag root) {
        super.load(state, root);
        holder.deserializeNBT(root.getCompound("Null"));
    }

    @Override
    public CompoundTag toClientTag(CompoundTag root) {
        root.put("Null", holder.serializeNBT());
        return root;
    }

    @Override
    public void fromClientTag(CompoundTag root) {
        holder.deserializeNBT(root.getCompound("Null"));
    }
}
