package dev.deepdaddyttv.deepnullreforged.block.entity;

import dev.deepdaddyttv.deepnullreforged.capability.DeepNullEnergyStorage;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandler;
import dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandlerModifiable;
import dev.deepdaddyttv.deepnullreforged.platform.items.ItemStackHandler;
import dev.deepdaddyttv.deepnullreforged.platform.transfer.FluidHandlerStorage;
import dev.deepdaddyttv.deepnullreforged.platform.transfer.ItemHandlerStorage;
import dev.deepdaddyttv.deepnullreforged.platform.items.ItemHandlerHelper;
import dev.deepdaddyttv.deepnullreforged.platform.transfer.StorageState;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.fabricmc.fabric.api.block.entity.BlockEntityClientSerializable;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TickableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import team.reborn.energy.Energy;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Holds one Null. Hoppers, pipes and machines may always insert into and take items, fluids or energy out of a
 * docked Null; Auto-Export (Shift + right-click with an empty hand) only makes the dock push energy out on its own.
 */
public class DeepNullDockBlockEntity extends BlockEntity implements BlockEntityClientSerializable, TickableBlockEntity {
    private static final String AUTO_EXPORT_TAG = "AutoExport";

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
    private boolean autoExportEnabled;

    /** Transactions snapshot the holder, which carries the docked Null and the whole tag its handlers live in. */
    private static final String ENDER_CHANNEL_SNAPSHOT = "DeepNullEnderChannel";
    private static final String ENDER_STORAGE_SNAPSHOT = "DeepNullEnderStorage";
    private final StorageState state = new StorageState() {
        @Override
        public CompoundTag capture() {
            CompoundTag snapshot = holder.serializeNBT();
            // A docked Null on an Ender channel keeps its contents in the channel: roll that back too.
            dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels.Channel channel =
                    dev.deepdaddyttv.deepnullreforged.inventory.EnderLink.resolve(getNull());
            if (channel != null) {
                snapshot.putString(ENDER_CHANNEL_SNAPSHOT, channel.id().toString());
                snapshot.put(ENDER_STORAGE_SNAPSHOT, channel.storage());
            }
            return snapshot;
        }

        @Override
        public void restore(CompoundTag snapshot) {
            dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels channels = dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels.get();
            if (channels != null && snapshot.contains(ENDER_CHANNEL_SNAPSHOT)) {
                dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels.Channel channel = channels.channel(
                        dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels.parseUuid(snapshot.getString(ENDER_CHANNEL_SNAPSHOT)));
                if (channel != null && channel.storage() != snapshot.getCompound(ENDER_STORAGE_SNAPSHOT)) {
                    channel.setStorage(snapshot.getCompound(ENDER_STORAGE_SNAPSHOT));
                }
            }
            // Keep the docked stack object when the same Null is still there: an open menu and handlers write to it.
            ItemStack current = getNull();
            ItemStackHandler saved = new ItemStackHandler(1);
            saved.deserializeNBT(snapshot);
            ItemStack previous = saved.getStackInSlot(0);
            if (!current.isEmpty() && !previous.isEmpty() && current.getItem() == previous.getItem()) {
                current.setTag(previous.getTag());
                current.setCount(previous.getCount());
            } else {
                holder.deserializeNBT(snapshot);
            }
        }

        @Override
        public void commit() {
            changed();
        }
    };
    private final IItemHandlerModifiable automationItems = new DockAutomationHandler();
    private final Storage<ItemVariant> itemStorage = new ItemHandlerStorage(() -> automationItems, state);

    /** The slot view hoppers and pipes use through the dock's item storage. */
    public IItemHandlerModifiable getAutomationItems() {
        return automationItems;
    }
    private final Storage<FluidVariant> fluidStorage = new FluidHandlerStorage(DockFluidHandler::new, state);

    /** Automation registration for the dock: hoppers, pipes and other mods' fluid transfer. */
    public static void registerStorages() {
        ItemStorage.SIDED.registerForBlockEntity((dock, side) -> dock.getItemStorage(side), ModContent.DEEP_NULL_DOCK_TILE.get());
        FluidStorage.SIDED.registerForBlockEntity((dock, side) -> dock.getFluidStorage(side), ModContent.DEEP_NULL_DOCK_TILE.get());
    }

    public DeepNullDockBlockEntity() {
        super(ModContent.DEEP_NULL_DOCK_TILE.get());
    }

    public Storage<ItemVariant> getItemStorage(@Nullable Direction side) {
        return itemStorage;
    }

    @Nullable
    public Storage<FluidVariant> getFluidStorage(@Nullable Direction side) {
        return getNull().getItem() instanceof DampNullItem ? fluidStorage : null;
    }

    public ItemStack getNull() { return holder.getStackInSlot(0); }

    /** A handler over the docked DeepNull's contents, or null when no DeepNull is docked. */
    @Nullable
    public DeepNullItemHandler createNullHandler() {
        ItemStack nested = getNull();
        return nested.getItem() instanceof DeepNullItem ? ((DeepNullItem) nested.getItem()).createHandler(nested) : null;
    }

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

    public boolean isAutoExportEnabled() {
        return autoExportEnabled;
    }

    public void setAutoExportEnabled(boolean enabled) {
        if (autoExportEnabled == enabled) return;
        autoExportEnabled = enabled;
        setChanged();
    }

    public boolean toggleAutoExport() {
        setAutoExportEnabled(!autoExportEnabled);
        return autoExportEnabled;
    }

    /** Marks the dock for saving after something edited the docked Null's tag in place, such as an open menu. */
    public void markNullChanged() {
        setChanged();
    }

    @Override
    public void tick() {
        if (level == null || level.isClientSide) return;
        ItemStack nested = getNull();
        if (autoExportEnabled && nested.getItem() instanceof DampNullItem && level.getGameTime() % EXPORT_INTERVAL == 0L) pushContents();
        if (!(nested.getItem() instanceof DeepNullItem)) return;
        if (autoExportEnabled && dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.hasEnergy(nested)) pushEnergy();
        if (autoExportEnabled && level.getGameTime() % EXPORT_INTERVAL == 0L) pushContents();
        // Stoneworks runs on a docked Null too; clay takes its water from a DampNull docked in a touching dock.
        if (level.getGameTime() % 20L == 0L && dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.isInstalled(nested)) {
            DeepNullItemHandler handler = createNullHandler();
            if (handler != null && dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.runCycle(handler, level,
                    dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.nearbyDockWater(level, worldPosition))) {
                markNullChanged();
            }
        }
    }

    /**
     * Sends the docked Null's energy into neighbouring blocks that accept it, up to the Null's transfer rate per
     * neighbour each tick. Other docks are skipped so two docks never pass energy back and forth.
     *
     * @return the energy sent
     */
    public int pushEnergy() {
        if (level == null) return 0;
        ItemStack nested = getNull();
        if (!(nested.getItem() instanceof DeepNullItem)) return 0;
        DeepNullEnergyStorage storage = ((DeepNullItem) nested.getItem()).createEnergyStorage(nested);
        int sent = 0;
        for (Direction direction : Direction.values()) {
            int offer = storage.extractEnergy(Integer.MAX_VALUE, true);
            if (offer <= 0) break;
            BlockEntity target = level.getBlockEntity(worldPosition.relative(direction));
            if (target == null || target instanceof DeepNullDockBlockEntity || !Energy.valid(target)) continue;
            // simulate() switches a handler into simulation for good, so the real insert uses a fresh one.
            int accepted = (int) Math.min(offer, Math.max(0.0D, Energy.of(target).side(direction.getOpposite()).simulate().insert(offer)));
            if (accepted <= 0) continue;
            Energy.of(target).side(direction.getOpposite()).insert(accepted);
            storage.extractEnergy(accepted, false);
            sent += accepted;
        }
        // Saved with the world; clients show nothing from a dock's energy.
        if (sent > 0) setChanged();
        return sent;
    }

    /** How often Auto-Export pushes stored items or fluids, in ticks (a hopper's pace). */
    public static final long EXPORT_INTERVAL = 8L;
    /** The most Auto-Export moves into one neighbour per push: a stack of items, or a bucket of fluid. */
    public static final int EXPORT_ITEMS = 64;
    public static final long EXPORT_DROPLETS = 81000L;

    /**
     * Auto-Export also pushes the docked Null's stored items, or a DampNull's fluids, into neighbouring inventories,
     * leaving each slot's keep amount behind (the dock's automation view already holds it back). Other docks are
     * skipped, and so is a hopper that feeds into this dock, so nothing goes round in a loop.
     *
     * @return how many items or droplets moved
     */
    public long pushContents() {
        if (level == null || level.isClientSide) return 0L;
        boolean fluids = getNull().getItem() instanceof DampNullItem;
        long moved = 0L;
        for (Direction direction : Direction.values()) {
            net.minecraft.core.BlockPos targetPos = worldPosition.relative(direction);
            if (level.getBlockEntity(targetPos) instanceof DeepNullDockBlockEntity) continue;
            BlockState targetState = level.getBlockState(targetPos);
            if (targetState.getBlock() instanceof net.minecraft.world.level.block.HopperBlock
                    && targetState.getValue(net.minecraft.world.level.block.HopperBlock.FACING) == direction.getOpposite()) continue;
            if (fluids) {
                Storage<FluidVariant> target = dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidUtil.clientSafe(level,
                        () -> net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(level, targetPos, direction.getOpposite()));
                if (target != null) moved += net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil.move(fluidStorage, target, v -> true, EXPORT_DROPLETS, null);
            } else {
                Storage<ItemVariant> target = dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidUtil.clientSafe(level,
                        () -> ItemStorage.SIDED.find(level, targetPos, direction.getOpposite()));
                if (target != null) moved += net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil.move(itemStorage, target, v -> true, EXPORT_ITEMS, null);
            }
        }
        return moved;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            if (level instanceof ServerLevel) sync();
        }
    }

    @Override
    public CompoundTag save(CompoundTag root) {
        super.save(root);
        root.put("Null", holder.serializeNBT());
        root.putBoolean(AUTO_EXPORT_TAG, autoExportEnabled);
        return root;
    }

    @Override
    public void load(BlockState blockState, CompoundTag root) {
        super.load(blockState, root);
        holder.deserializeNBT(root.getCompound("Null"));
        autoExportEnabled = root.getBoolean(AUTO_EXPORT_TAG);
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

    /**
     * Item automation, as on the main line: an empty dock takes a Null into its one slot; a docked DeepNull takes
     * items, and gives them whether Auto-Export is on or off, as far as each slot's extraction setting allows.
     * A docked DampNull has no item slots.
     */
    private final class DockAutomationHandler implements IItemHandlerModifiable {
        @Override
        public int getSlots() {
            ItemStack nested = getNull();
            if (nested.isEmpty()) return 1;
            DeepNullItemHandler handler = createNullHandler();
            return handler == null ? 0 : handler.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            DeepNullItemHandler handler = createNullHandler();
            if (handler == null) return ItemStack.EMPTY;
            ItemStack stored = handler.getStackInSlot(slot);
            // Storage mods and hoppers see only what they could take out: the stored amount minus what the slot's
            // extraction setting keeps, so 64 cobblestone on Keep 1 shows as 63. The networkedStorageCompatibility
            // server option turns this off to show the full stored amount.
            if (!dev.deepdaddyttv.deepnullreforged.DeepNullConfig.networkedStorageCompatibility()) return stored.copy();
            int extractable = stored.isEmpty() ? 0 : handler.getExtractableAmount(slot);
            if (extractable <= 0) return ItemStack.EMPTY;
            ItemStack visible = stored.copy();
            visible.setCount(Math.min(extractable, stored.getCount()));
            return visible;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (getNull().isEmpty()) {
                if (slot != 0 || !holder.isItemValid(0, stack)) return stack;
                return holder.insertItem(0, stack, simulate);
            }
            DeepNullItemHandler handler = createNullHandler();
            if (handler == null) return stack;
            // Keep an item in the slot that already holds it: an empty slot only takes it once those slots are full.
            if (slot >= 0 && slot < handler.getSlots() && handler.getStackInSlot(slot).isEmpty()
                    && hasMatchingSlotWithRoom(handler, stack)) return stack;
            return handler.insertItem(slot, stack, simulate);
        }

        private boolean hasMatchingSlotWithRoom(DeepNullItemHandler handler, ItemStack stack) {
            for (int other = 0; other < handler.getSlots(); other++) {
                if (handler.getStackInSlot(other).isEmpty()) continue;
                if (handler.insertItem(other, stack, true).getCount() < stack.getCount()) return true;
            }
            return false;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            // Hoppers, pipes and storage mods may always pull, whatever Auto-Export says, but only what each slot's
            // extraction setting and the Null's filters allow. Auto-Export is the dock pushing out on its own.
            DeepNullItemHandler handler = createNullHandler();
            return handler == null ? ItemStack.EMPTY : handler.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            if (getNull().isEmpty()) return slot == 0 ? 1 : 0;
            DeepNullItemHandler handler = createNullHandler();
            return handler == null ? 0 : handler.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (getNull().isEmpty()) return slot == 0 && holder.isItemValid(0, stack);
            DeepNullItemHandler handler = createNullHandler();
            return handler != null && handler.isItemValid(slot, stack);
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            if (getNull().isEmpty()) {
                if (slot == 0 && holder.isItemValid(0, stack)) holder.setStackInSlot(0, stack);
                return;
            }
            DeepNullItemHandler handler = createNullHandler();
            if (handler == null) return;
            // getStackInSlot hides what the extraction setting keeps, so a caller that reads, changes and writes
            // back a slot works on the visible part only. Keep the hidden part when writing.
            ItemStack stored = handler.getStackInSlot(slot);
            int hidden = stored.isEmpty() ? 0 : stored.getCount() - getStackInSlot(slot).getCount();
            if (hidden <= 0) {
                handler.setStackInSlot(slot, stack);
            } else if (stack.isEmpty()) {
                handler.setStackInSlot(slot, ItemHandlerHelper.copyStackWithSize(stored, hidden));
            } else if (ItemHandlerHelper.canItemStacksStack(stack, stored)) {
                handler.setStackInSlot(slot, ItemHandlerHelper.copyStackWithSize(stack, stack.getCount() + hidden));
            }
        }
    }

    /** The docked DampNull's tanks. Pipes and tanks may always drain them; Auto-Export is the dock pushing out itself. */
    private final class DockFluidHandler implements IFluidHandler {
        private final IFluidHandler tanks;

        private DockFluidHandler() {
            ItemStack nested = getNull();
            this.tanks = ((DampNullItem) nested.getItem()).createHandler(nested);
        }

        @Override public int getTanks() { return tanks.getTanks(); }
        @Override public FluidStack getFluidInTank(int tank) { return tanks.getFluidInTank(tank); }
        @Override public int getTankCapacity(int tank) { return tanks.getTankCapacity(tank); }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return tanks.isFluidValid(tank, stack); }
        @Override public int fill(FluidStack resource, FluidAction action) { return tanks.fill(resource, action); }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return tanks.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return tanks.drain(maxDrain, action);
        }
    }
}
