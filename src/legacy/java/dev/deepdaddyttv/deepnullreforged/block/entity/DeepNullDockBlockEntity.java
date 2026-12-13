package dev.deepdaddyttv.deepnullreforged.block.entity;

import dev.deepdaddyttv.deepnullreforged.capability.DeepNullEnergyStorage;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.ITickableTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Holds one Null. Hoppers and pipes always insert into a docked DeepNull; taking items, fluids or energy out
 * needs Auto-Export (Shift + right-click with an empty hand), which also pushes energy into neighbours each tick.
 */
public class DeepNullDockBlockEntity extends TileEntity implements ITickableTileEntity {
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

    private final IItemHandlerModifiable automationItems = new DockAutomationHandler();
    private final LazyOptional<IItemHandler> itemCapability = LazyOptional.of(() -> automationItems);
    private final LazyOptional<IFluidHandler> fluidCapability = LazyOptional.of(DockFluidHandler::new);
    private final LazyOptional<IEnergyStorage> energyCapability = LazyOptional.of(DockEnergyStorage::new);
    // Mekanism gas tanks of a docked DampNull, resolved per call like the fluid view.
    private final LazyOptional<Object> gasCapability = LazyOptional.of(() -> dev.deepdaddyttv.deepnullreforged.integration.mekanism
            .MekanismSupport.createGasHandler(this::getNull, this::markNullChanged));

    public DeepNullDockBlockEntity() {
        super(ModContent.DEEP_NULL_DOCK_TILE.get());
    }

    /**
     * Automation sees the docked Null through the dock: items (a docked DeepNull, or the empty dock's Null slot),
     * fluids for a docked DampNull and energy for a docked DeepNull with an Energy Upgrade.
     */
    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> capability, @Nullable Direction side) {
        ItemStack nested = getNull();
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY && !(nested.getItem() instanceof DampNullItem)) {
            return itemCapability.cast();
        }
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY && nested.getItem() instanceof DampNullItem) {
            return fluidCapability.cast();
        }
        if (nested.getItem() instanceof DampNullItem
                && dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismSupport.isGasCapability(capability)) {
            return gasCapability.cast();
        }
        if (capability == CapabilityEnergy.ENERGY && nested.getItem() instanceof DeepNullItem
                && dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.hasEnergy(nested)) {
            return energyCapability.cast();
        }
        return super.getCapability(capability, side);
    }

    /** The dock's energy view: always accepts, gives only with Auto-Export on. */
    public IEnergyStorage getEnergyStorage() {
        return energyCapability.orElseThrow(IllegalStateException::new);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        itemCapability.invalidate();
        fluidCapability.invalidate();
        energyCapability.invalidate();
        gasCapability.invalidate();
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
        if (!(nested.getItem() instanceof DeepNullItem)) return;
        if (autoExportEnabled && dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.hasEnergy(nested)) pushEnergy();
        if (autoExportEnabled && level.getGameTime() % ITEM_PUSH_INTERVAL == 0L) pushItems();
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
            TileEntity target = level.getBlockEntity(worldPosition.relative(direction));
            if (target == null || target instanceof DeepNullDockBlockEntity) continue;
            IEnergyStorage receiver = target.getCapability(CapabilityEnergy.ENERGY, direction.getOpposite()).orElse(null);
            if (receiver == null || !receiver.canReceive()) continue;
            int accepted = receiver.receiveEnergy(offer, false);
            if (accepted <= 0) continue;
            storage.extractEnergy(accepted, false);
            sent += accepted;
        }
        // Saved with the world; clients show nothing from a dock's energy.
        if (sent > 0) setChanged();
        return sent;
    }

    /** Ticks between Auto-Export item pushes, the same pace as a hopper. */
    public static final long ITEM_PUSH_INTERVAL = 8L;
    /** Most items Auto-Export sends into one neighbour per push. */
    public static final int ITEMS_PER_PUSH = 64;

    /**
     * Sends the docked Null's stored items into touching inventories, never past a slot's extraction setting, up to
     * {@link #ITEMS_PER_PUSH} per neighbour. Other docks are skipped so two docks never pass items back and forth.
     *
     * @return the items sent
     */
    public int pushItems() {
        if (level == null) return 0;
        DeepNullItemHandler handler = createNullHandler();
        if (handler == null) return 0;
        int sent = 0;
        for (Direction direction : Direction.values()) {
            TileEntity target = level.getBlockEntity(worldPosition.relative(direction));
            if (target == null || target instanceof DeepNullDockBlockEntity) continue;
            Object found = ((LazyOptional<?>) target.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, direction.getOpposite())).orElse(null);
            if (!(found instanceof IItemHandler)) continue;
            IItemHandler receiver = (IItemHandler) found;
            int budget = ITEMS_PER_PUSH;
            for (int slot = 0; slot < handler.getSlots() && budget > 0; slot++) {
                ItemStack offer = handler.extractItem(slot, budget, true);
                if (offer.isEmpty()) continue;
                int accepted = offer.getCount() - net.minecraftforge.items.ItemHandlerHelper.insertItemStacked(receiver, offer, true).getCount();
                if (accepted <= 0) continue;
                ItemStack taken = handler.extractItem(slot, accepted, false);
                if (taken.isEmpty()) continue;
                ItemStack rest = net.minecraftforge.items.ItemHandlerHelper.insertItemStacked(receiver, taken, false);
                if (!rest.isEmpty()) handler.insertItem(slot, rest, false);
                int moved = taken.getCount() - rest.getCount();
                sent += moved;
                budget -= moved;
            }
        }
        if (sent > 0) markNullChanged();
        return sent;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public CompoundNBT save(CompoundNBT root) {
        super.save(root);
        root.put("Null", holder.serializeNBT());
        root.putBoolean(AUTO_EXPORT_TAG, autoExportEnabled);
        return root;
    }

    @Override
    public void load(BlockState blockState, CompoundNBT root) {
        super.load(blockState, root);
        holder.deserializeNBT(root.getCompound("Null"));
        autoExportEnabled = root.getBoolean(AUTO_EXPORT_TAG);
    }

    @Override
    public CompoundNBT getUpdateTag() {
        return save(new CompoundNBT());
    }

    @Nullable
    @Override
    public SUpdateTileEntityPacket getUpdatePacket() {
        CompoundNBT root = new CompoundNBT();
        root.put("Null", holder.serializeNBT());
        return new SUpdateTileEntityPacket(worldPosition, 0, root);
    }

    @Override
    public void onDataPacket(NetworkManager network, SUpdateTileEntityPacket packet) {
        holder.deserializeNBT(packet.getTag().getCompound("Null"));
    }

    /**
     * Item automation, as on the main line: an empty dock takes a Null into its one slot; a docked DeepNull takes
     * items, and gives them (Auto-Export on or off) as far as each slot's extraction setting allows.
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
            // Storage grids (AE2, Refined Storage) and hoppers see only what they could take out: the stored
            // amount minus what the slot's extraction setting keeps, so 64 cobblestone on Keep 1 shows as 63.
            // The networkedStorageCompatibility server option turns this off to show the full stored amount.
            ItemStack stored = handler.getStackInSlot(slot);
            if (!dev.deepdaddyttv.deepnullreforged.DeepNullConfig.networkedStorageCompatibility()) return stored.copy();
            int extractable = stored.isEmpty() ? 0 : handler.getExtractableAmount(slot);
            return extractable <= 0 ? ItemStack.EMPTY : net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(stored, extractable);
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
            // Hoppers, pipes and storage buses may always pull, whatever Auto-Export says, but only what each
            // slot's extraction setting and the Null's filters allow. Auto-Export is the dock pushing out itself.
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
                handler.setStackInSlot(slot, net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(stored, hidden));
            } else if (ItemStack.isSame(stack, stored) && ItemStack.tagMatches(stack, stored)) {
                handler.setStackInSlot(slot, net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(stack, stack.getCount() + hidden));
            }
        }
    }

    /** The docked DampNull's tanks; pipes may always fill and drain them. */
    private final class DockFluidHandler implements IFluidHandler {
        // Resolved per call: the docked Null can change while automation holds this handler.
        private IFluidHandler tanks() {
            ItemStack nested = getNull();
            return nested.getItem() instanceof DampNullItem ? ((DampNullItem) nested.getItem()).createHandler(nested) : EMPTY_TANKS;
        }

        @Override public int getTanks() { return tanks().getTanks(); }
        @Override public FluidStack getFluidInTank(int tank) { return tanks().getFluidInTank(tank); }
        @Override public int getTankCapacity(int tank) { return tanks().getTankCapacity(tank); }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return tanks().isFluidValid(tank, stack); }
        @Override public int fill(FluidStack resource, FluidAction action) { return tanks().fill(resource, action); }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            // Pipes and tanks may always drain a docked DampNull; Auto-Export only turns on the dock's own push.
            return tanks().drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return tanks().drain(maxDrain, action);
        }
    }

    private static final IFluidHandler EMPTY_TANKS = net.minecraftforge.fluids.capability.templates.EmptyFluidHandler.INSTANCE;

    /** The docked DeepNull's energy; machines may always charge and draw it. Auto-Export is the dock's own push. */
    private final class DockEnergyStorage implements IEnergyStorage {
        private IEnergyStorage storage() {
            ItemStack nested = getNull();
            return nested.getItem() instanceof DeepNullItem && dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.hasEnergy(nested)
                    ? ((DeepNullItem) nested.getItem()).createEnergyStorage(nested) : null;
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            IEnergyStorage storage = storage();
            return storage == null ? 0 : storage.receiveEnergy(maxReceive, simulate);
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            IEnergyStorage storage = storage();
            // Machines may always draw energy from a docked Null; Auto-Export only turns on the dock's own push.
            return storage == null ? 0 : storage.extractEnergy(maxExtract, simulate);
        }

        @Override
        public int getEnergyStored() {
            IEnergyStorage storage = storage();
            return storage == null ? 0 : storage.getEnergyStored();
        }

        @Override
        public int getMaxEnergyStored() {
            IEnergyStorage storage = storage();
            return storage == null ? 0 : storage.getMaxEnergyStored();
        }

        @Override
        public boolean canExtract() {
            return storage() != null;
        }

        @Override
        public boolean canReceive() {
            return storage() != null;
        }
    }
}
