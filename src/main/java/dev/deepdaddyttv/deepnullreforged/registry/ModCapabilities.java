package dev.deepdaddyttv.deepnullreforged.registry;

import dev.deepdaddyttv.deepnullreforged.compat.transfer.ItemStorageCompat;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.capability.DeepNullEnergyStorage;
import dev.deepdaddyttv.deepnullreforged.capability.DeepNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import dev.deepdaddyttv.deepnullreforged.compat.transfer.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;

public final class ModCapabilities {
    private ModCapabilities() {
    }

    public static void register() {
        EnergyStorage.ITEM.registerFallback((stack, context) ->
                stack.getItem() instanceof DeepNullItem
                        && DeepNullInventory.peekHasAnyUpgrade(stack, DeepNullUpgradeType.ENERGY, DeepNullUpgradeType.DEEP_ENERGY)
                        ? new NullItemEnergyStorage(context) : null);
        ItemStorageCompat.ITEM.registerForItems(
                (stack, context) -> new HeldNullItemStorage(context, stack.getItem()),
                ModItems.REDSTONE_DEEP_NULL.get(),
                ModItems.LAPIS_DEEP_NULL.get(),
                ModItems.IRON_DEEP_NULL.get(),
                ModItems.GOLD_DEEP_NULL.get(),
                ModItems.DIAMOND_DEEP_NULL.get(),
                ModItems.EMERALD_DEEP_NULL.get(),
                ModItems.CREATIVE_DEEP_NULL.get()
        );
        FluidStorage.ITEM.registerForItems(
                (stack, context) -> new HeldDampNullFluidStorage(context, stack.getItem()),
                ModItems.REDSTONE_DAMP_NULL.get(),
                ModItems.LAPIS_DAMP_NULL.get(),
                ModItems.IRON_DAMP_NULL.get(),
                ModItems.GOLD_DAMP_NULL.get(),
                ModItems.DIAMOND_DAMP_NULL.get(),
                ModItems.EMERALD_DAMP_NULL.get(),
                ModItems.CREATIVE_DAMP_NULL.get()
        );
        // Expose docks to other mods' pipes, hoppers and storage networks through the Fabric Transfer API.
        ItemStorage.SIDED.registerForBlockEntity(
                (dock, side) -> dock.getTransferStorages().items(), ModBlockEntities.DEEP_NULL_DOCK.get());
        FluidStorage.SIDED.registerForBlockEntity(
                (dock, side) -> dock.getTransferStorages().fluids(), ModBlockEntities.DEEP_NULL_DOCK.get());
        EnergyStorage.SIDED.registerForBlockEntity(
                (dock, side) -> dock.getTransferStorages().energy(), ModBlockEntities.DEEP_NULL_DOCK.get());
        // Hoppers and pipes reach the Null Workbench's inputs and output on either half.
        ItemStorage.SIDED.registerForBlocks((level, pos, state, blockEntity, side) -> {
            BlockPos mainPos = resolveNullWorkbenchMainPos(pos, state);
            return mainPos != null && level.getBlockEntity(mainPos) instanceof NullWorkbenchBlockEntity workbench
                    ? workbench.getTransferStorage()
                    : null;
        }, ModBlocks.NULL_WORKBENCH.get());
    }

    private static final class NullItemEnergyStorage implements EnergyStorage {
        private final ContainerItemContext context;

        private NullItemEnergyStorage(ContainerItemContext context) {
            this.context = context;
        }

        private DeepNullInventory inventory() {
            return createInventory(context.getItemVariant().toStack());
        }

        private long transfer(long amount, boolean insert, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
            if (amount < 0) throw new IllegalArgumentException("Negative energy transfer");
            DeepNullInventory inventory = inventory();
            if (inventory == null || context.getAmount() != 1 || amount == 0) return 0;
            try (Transaction nested = transaction.openNested()) {
                // An Ender-linked Null writes its channel directly; roll that back with the caller's transaction.
                inventory.snapshotLinkedStorage(nested);
                int moved = insert ? inventory.receiveEnergy(toInt(amount), false) : inventory.extractEnergy(toInt(amount), false);
                if (moved == 0) return 0;
                if (context.exchange(ItemVariant.of(inventory.backingStack()), 1, nested) != 1) return 0;
                nested.commit();
                return moved;
            }
        }

        @Override public long insert(long amount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) { return transfer(amount, true, transaction); }
        @Override public long extract(long amount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) { return transfer(amount, false, transaction); }
        @Override public long getAmount() { DeepNullInventory inventory = inventory(); return inventory == null ? 0 : inventory.getEnergyStored(); }
        @Override public long getCapacity() { DeepNullInventory inventory = inventory(); return inventory == null ? 0 : inventory.getEnergyCapacity(); }
    }

    /**
     * A held DampNull shows its selected tank, like a bucket. Every change is made on a copy of the DampNull and
     * exchanged back into the caller's context inside the caller's transaction, so the DampNull in the slot is what
     * changes, and an aborted transfer leaves it untouched (an Ender channel rolls back with it).
     */
    private static final class HeldDampNullFluidStorage implements SingleSlotStorage<FluidVariant> {
        private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / FluidType.BUCKET_VOLUME;
        private final ContainerItemContext context;
        private final net.minecraft.world.item.Item item;

        private HeldDampNullFluidStorage(ContainerItemContext context, net.minecraft.world.item.Item item) {
            this.context = context;
            this.item = item;
        }

        private ItemStack current() {
            ItemVariant variant = context.getItemVariant();
            return context.getAmount() == 1 && variant.isOf(item) ? variant.toStack(1) : ItemStack.EMPTY;
        }

        private static int selectedTank(@Nullable DeepNullInventory inventory) {
            if (inventory == null || !inventory.supportsFluidStorage() || inventory.getFluidSlotCount() <= 0) {
                return -1;
            }
            int selected = inventory.getSelectedSlot();
            return selected >= 0 && selected < inventory.getFluidSlotCount() ? selected : 0;
        }

        private static boolean representable(FluidVariant resource) {
            return !resource.isBlank() && resource.equals(FluidVariant.of(resource.getFluid()));
        }

        private FluidStack stored() {
            ItemStack stack = current();
            DeepNullInventory inventory = stack.isEmpty() ? null : createInventory(stack);
            int tank = selectedTank(inventory);
            return tank < 0 ? FluidStack.EMPTY : inventory.getFluidInSlot(tank);
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
            return representable(resource) ? move(resource, maxAmount, transaction, true) : 0;
        }

        @Override
        public long extract(FluidVariant resource, long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
            return representable(resource) ? move(resource, maxAmount, transaction, false) : 0;
        }

        private long move(FluidVariant resource, long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction, boolean insert) {
            int millibuckets = toInt(maxAmount / DROPLETS_PER_MB);
            if (millibuckets <= 0) return 0;
            ItemStack working = current();
            DeepNullInventory inventory = working.isEmpty() ? null : createInventory(working);
            int tank = selectedTank(inventory);
            if (tank < 0) return 0;
            if (!insert) {
                FluidStack existing = inventory.getFluidInSlot(tank);
                if (existing.isEmpty() || existing.getFluid() != resource.getFluid()) return 0;
            }
            try (Transaction nested = transaction.openNested()) {
                inventory.snapshotLinkedStorage(nested);
                int moved = insert
                        ? inventory.fillFluid(tank, new FluidStack(resource.getFluid(), millibuckets), false)
                        : inventory.drainFluid(tank, millibuckets, false).getAmount();
                if (moved <= 0 || context.exchange(ItemVariant.of(inventory.backingStack()), 1, nested) != 1) return 0;
                nested.commit();
                return (long) moved * DROPLETS_PER_MB;
            }
        }

        @Override
        public boolean isResourceBlank() {
            return stored().isEmpty();
        }

        @Override
        public FluidVariant getResource() {
            FluidStack stack = stored();
            return stack.isEmpty() ? FluidVariant.blank() : FluidVariant.of(stack.getFluid());
        }

        @Override
        public long getAmount() {
            return (long) stored().getAmount() * DROPLETS_PER_MB;
        }

        @Override
        public long getCapacity() {
            ItemStack stack = current();
            DeepNullInventory inventory = stack.isEmpty() ? null : createInventory(stack);
            return selectedTank(inventory) < 0 ? 0 : (long) inventory.getFluidCapacity() * DROPLETS_PER_MB;
        }
    }

    /**
     * Item storage for a held DeepNull. Each change is made on a copy of the Null in the caller's
     * transaction, then exchanged back into the context, so aborted transfers leave the Null untouched.
     */
    private static final class HeldNullItemStorage implements SlottedStorage<ItemVariant> {
        private final ContainerItemContext context;
        private final net.minecraft.world.item.Item item;

        private HeldNullItemStorage(ContainerItemContext context, net.minecraft.world.item.Item item) {
            this.context = context;
            this.item = item;
        }

        private ItemStack current() {
            ItemVariant variant = context.getItemVariant();
            return context.getAmount() == 1 && variant.isOf(item) ? variant.toStack(1) : ItemStack.EMPTY;
        }

        private @Nullable DeepNullInventory inventory() {
            ItemStack stack = current();
            DeepNullInventory inventory = stack.isEmpty() ? null : createInventory(stack);
            return inventory == null || inventory.isFluidOnly() ? null : inventory;
        }

        @Override
        public int getSlotCount() {
            return item instanceof DeepNullItem deepNullItem && !current().isEmpty() ? deepNullItem.tier().slotCount() : 0;
        }

        @Override
        public SingleSlotStorage<ItemVariant> getSlot(int slot) {
            return new Slot(slot);
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
            long inserted = 0;
            for (int slot = 0; slot < getSlotCount() && inserted < maxAmount; slot++) {
                inserted += move(slot, resource, maxAmount - inserted, transaction, true);
            }
            return inserted;
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
            long extracted = 0;
            for (int slot = 0; slot < getSlotCount() && extracted < maxAmount; slot++) {
                extracted += move(slot, resource, maxAmount - extracted, transaction, false);
            }
            return extracted;
        }

        @Override
        public java.util.Iterator<StorageView<ItemVariant>> iterator() {
            List<StorageView<ItemVariant>> views = new ArrayList<>();
            for (int slot = 0; slot < getSlotCount(); slot++) {
                views.add(new Slot(slot));
            }
            return views.iterator();
        }

        private long move(int slot, ItemVariant resource, long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction, boolean insert) {
            if (resource.isBlank() || maxAmount <= 0) return 0;
            ItemStack working = current();
            DeepNullInventory inventory = working.isEmpty() ? null : createInventory(working);
            if (inventory == null || inventory.isFluidOnly() || slot < 0 || slot >= inventory.getSlots()) return 0;
            if (!insert && !resource.matches(inventory.getStackInSlot(slot))) return 0;
            int amount = toInt(maxAmount);
            try (Transaction nested = transaction.openNested()) {
                inventory.snapshotLinkedStorage(nested);
                int moved = insert
                        ? amount - inventory.insertItem(slot, resource.toStack(amount), false).getCount()
                        : inventory.extractItem(slot, amount, false).getCount();
                if (moved <= 0 || context.exchange(ItemVariant.of(inventory.backingStack()), 1, nested) != 1) return 0;
                nested.commit();
                return moved;
            }
        }

        private final class Slot implements SingleSlotStorage<ItemVariant> {
            private final int slot;

            private Slot(int slot) {
                this.slot = slot;
            }

            private ItemStack stored() {
                DeepNullInventory inventory = inventory();
                return inventory == null || slot < 0 || slot >= inventory.getSlots() ? ItemStack.EMPTY : inventory.getStackInSlot(slot);
            }

            @Override
            public long insert(ItemVariant resource, long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
                return move(slot, resource, maxAmount, transaction, true);
            }

            @Override
            public long extract(ItemVariant resource, long maxAmount, net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext transaction) {
                return move(slot, resource, maxAmount, transaction, false);
            }

            @Override
            public boolean isResourceBlank() {
                return stored().isEmpty();
            }

            @Override
            public ItemVariant getResource() {
                return ItemVariant.of(stored());
            }

            @Override
            public long getAmount() {
                return stored().getCount();
            }

            @Override
            public long getCapacity() {
                DeepNullInventory inventory = inventory();
                return inventory == null || slot < 0 || slot >= inventory.getSlots() ? 0 : inventory.getSlotLimit(slot);
            }
        }
    }

    public static @Nullable IItemHandler getItemHandler(ItemStack stack) {
        DeepNullInventory inventory = createInventory(stack);
        return inventory == null || inventory.isFluidOnly() ? null : new VisibleItemHandler(inventory);
    }

    public static @Nullable IFluidHandlerItem getFluidHandler(ItemStack stack) {
        if (!(stack.getItem() instanceof DampNullItem)) {
            return null;
        }
        DeepNullInventory inventory = createInventory(stack);
        if (inventory == null || !inventory.supportsFluidStorage()) {
            return null;
        }
        return new DeepNullFluidHandler(inventory, stack, true);
    }

    public static @Nullable IEnergyStorage getEnergyStorage(ItemStack stack) {
        if (stack.getItem() instanceof DeepNullItem) {
            // Gate on a cheap upgrade peek; full decodes are expensive and this is probed constantly.
            if (!DeepNullInventory.peekHasAnyUpgrade(stack, DeepNullUpgradeType.ENERGY, DeepNullUpgradeType.DEEP_ENERGY)) {
                return null;
            }
            DeepNullInventory inventory = createInventory(stack);
            return inventory != null && inventory.hasEnergyUpgrade() ? new DeepNullEnergyStorage(inventory) : null;
        }

        EnergyStorage fabricStorage = ContainerItemContext.withInitial(stack).find(EnergyStorage.ITEM);
        return fabricStorage == null ? null : new FabricEnergyStorage(fabricStorage);
    }

    public static @Nullable IItemHandler getBlockItemHandler(Level level, BlockPos pos, @Nullable Direction side) {
        BlockState state = level.getBlockState(pos);
        BlockEntity blockEntity = level.getBlockEntity(pos);

        IItemHandler localHandler = createBlockItemHandler(level, pos, state, blockEntity, side);
        if (localHandler != null) {
            return localHandler;
        }

        Storage<ItemVariant> storage = findSidedItem(level, pos, side);
        if (storage instanceof SlottedStorage<ItemVariant> slottedStorage) {
            return new FabricSlottedItemHandler(slottedStorage);
        }

        return null;
    }

    /**
     * Fabric only lets a server world fall through to the end of the sided item lookup: on a client world a block
     * with no storage (a Tech Reborn oil source, for one) throws and closes the game. Blocks that do expose storage
     * still answer on the client, so client-side previews keep working; anything else reads as no storage.
     */
    private static @Nullable Storage<ItemVariant> findSidedItem(Level level, BlockPos pos, @Nullable Direction side) {
        return clientSafeLookup(level.isClientSide(), () -> ItemStorage.SIDED.find(level, pos, side));
    }

    /**
     * Fabric only lets a server world fall through to the end of the sided fluid lookup: on a client world a block
     * with no storage (a Tech Reborn oil source, for one) throws and closes the game. Blocks that do expose storage
     * still answer on the client, so client-side previews keep working; anything else reads as no storage.
     */
    private static @Nullable Storage<FluidVariant> findSidedFluid(Level level, BlockPos pos, @Nullable Direction side) {
        return clientSafeLookup(level.isClientSide(), () -> FluidStorage.SIDED.find(level, pos, side));
    }

    /** Runs a sided lookup; on a client world, Fabric's "server world only" refusal reads as no storage. Package-private for tests. */
    static <T> @Nullable T clientSafeLookup(boolean clientSide, java.util.function.Supplier<T> lookup) {
        try {
            return lookup.get();
        } catch (IllegalArgumentException clientWorldQuery) {
            if (!clientSide) {
                throw clientWorldQuery;
            }
            return null;
        }
    }

    public static @Nullable IFluidHandler getBlockFluidHandler(Level level, BlockPos pos, @Nullable Direction side) {
        BlockState state = level.getBlockState(pos);
        BlockEntity blockEntity = level.getBlockEntity(pos);

        IFluidHandler localHandler = createBlockFluidHandler(level, pos, state, blockEntity, side);
        if (localHandler != null) {
            return localHandler;
        }

        Storage<FluidVariant> storage = findSidedFluid(level, pos, side);
        return storage == null ? null : new FabricFluidHandler(storage);
    }

    public static @Nullable IEnergyStorage getBlockEnergyStorage(Level level, BlockPos pos, @Nullable Direction side) {
        BlockState state = level.getBlockState(pos);
        BlockEntity blockEntity = level.getBlockEntity(pos);

        IEnergyStorage localStorage = createBlockEnergyStorage(level, pos, state, blockEntity, side);
        if (localStorage != null) {
            return localStorage;
        }

        EnergyStorage storage = EnergyStorage.SIDED.find(level, pos, side);
        return storage == null ? null : new FabricEnergyStorage(storage);
    }

    private static @Nullable DeepNullInventory createInventory(ItemStack stack) {
        if (!(stack.getItem() instanceof DeepNullItem deepNullItem)) {
            return null;
        }

        return new DeepNullInventory(
                deepNullItem.tier(),
                stack,
                ModCapabilities::currentRegistries,
                null
        );
    }

    private static @Nullable IItemHandler createDockEntityHandler(DeepNullDockBlockEntity dock, @Nullable Direction side) {
        return dock.getAutomationHandler(side);
    }

    private static @Nullable IFluidHandler createDockEntityFluidHandler(DeepNullDockBlockEntity dock, @Nullable Direction side) {
        DeepNullInventory inventory = dock.createInventory();
        if (inventory == null || !inventory.supportsFluidStorage()) {
            return null;
        }
        return new DeepNullFluidHandler(inventory, dock.getStoredDeepNull());
    }

    private static @Nullable IEnergyStorage createDockEntityEnergyStorage(DeepNullDockBlockEntity dock, @Nullable Direction side) {
        DeepNullInventory inventory = dock.createInventory();
        if (inventory == null || !inventory.hasEnergyUpgrade()) {
            return null;
        }
        return new DeepNullEnergyStorage(inventory);
    }

    private static @Nullable IItemHandler createBlockItemHandler(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, @Nullable Direction side) {
        if (blockEntity instanceof DeepNullDockBlockEntity dock) {
            return createDockEntityHandler(dock, side);
        }
        if (blockEntity instanceof NullWorkbenchBlockEntity workbench) {
            return workbench.getAutomationHandler();
        }

        BlockPos mainPos = resolveNullWorkbenchMainPos(pos, state);
        if (mainPos != null && level.getBlockEntity(mainPos) instanceof NullWorkbenchBlockEntity workbench) {
            return workbench.getAutomationHandler();
        }

        return null;
    }

    private static @Nullable IFluidHandler createBlockFluidHandler(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, @Nullable Direction side) {
        if (blockEntity instanceof DeepNullDockBlockEntity dock) {
            return createDockEntityFluidHandler(dock, side);
        }
        if (level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock) {
            return createDockEntityFluidHandler(dock, side);
        }
        return null;
    }

    private static @Nullable IEnergyStorage createBlockEnergyStorage(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, @Nullable Direction side) {
        if (blockEntity instanceof DeepNullDockBlockEntity dock) {
            return createDockEntityEnergyStorage(dock, side);
        }
        if (level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock) {
            return createDockEntityEnergyStorage(dock, side);
        }
        return null;
    }

    private static @Nullable BlockPos resolveNullWorkbenchMainPos(BlockPos pos, BlockState state) {
        if (!state.is(ModBlocks.NULL_WORKBENCH.get())) {
            return null;
        }

        return state.getValue(NullWorkbenchBlock.PART) == NullWorkbenchPart.MAIN
                ? pos
                : pos.relative(state.getValue(NullWorkbenchBlock.FACING).getClockWise()); // the second half sits counter-clockwise of the main half
    }

    private static @Nullable RegistryAccess currentRegistries() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            return server.registryAccess();
        }

        try {
            Class<?> minecraftClass = Class.forName("net.minecraft.client.Minecraft");
            Object minecraft = minecraftClass.getMethod("getInstance").invoke(null);
            Object level = minecraftClass.getField("level").get(minecraft);
            if (level == null) {
                return null;
            }
            return (RegistryAccess) level.getClass().getMethod("registryAccess").invoke(level);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    private static int fromFabricAmount(long amount) {
        return (int) Math.min(Integer.MAX_VALUE, amount * FluidType.BUCKET_VOLUME / FluidConstants.BUCKET);
    }

    private static long toFabricAmount(int amount) {
        return Math.max(0L, (long) amount * FluidConstants.BUCKET / FluidType.BUCKET_VOLUME);
    }

    private static int toInt(long value) {
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0L, value));
    }

    private static @Nullable StorageView<FluidVariant> firstFluidView(Storage<FluidVariant> storage) {
        for (StorageView<FluidVariant> view : dev.deepdaddyttv.deepnullreforged.compat.transfer.StorageViews.of(storage)) {
            if (!view.isResourceBlank() && view.getAmount() > 0) {
                return view;
            }
        }
        return null;
    }

    private static final class VisibleItemHandler implements IItemHandlerModifiable {
        private final DeepNullInventory inventory;

        private VisibleItemHandler(DeepNullInventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public int getSlots() {
            return inventory.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
            // Expose the full stored count so automation round-trips cannot collapse it to one vanilla stack.
            return stack.copy();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return inventory.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return inventory.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return inventory.isItemValid(slot, stack);
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            inventory.setStackInSlot(slot, stack);
        }
    }

    private static final class FabricSlottedItemHandler implements IItemHandler {
        private final SlottedStorage<ItemVariant> storage;

        private FabricSlottedItemHandler(SlottedStorage<ItemVariant> storage) {
            this.storage = storage;
        }

        @Override
        public int getSlots() {
            return storage.getSlotCount();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            SingleSlotStorage<ItemVariant> singleSlot = storage.getSlot(slot);
            return singleSlot.isResourceBlank()
                    ? ItemStack.EMPTY
                    : singleSlot.getResource().toStack(toInt(singleSlot.getAmount()));
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }

            try (Transaction transaction = Transaction.openOuter()) {
                long inserted = storage.getSlot(slot).insert(ItemVariant.of(stack), stack.getCount(), transaction);
                if (!simulate) {
                    transaction.commit();
                }

                return inserted >= stack.getCount()
                        ? ItemStack.EMPTY
                        : stack.copyWithCount(toInt(stack.getCount() - inserted));
            }
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount <= 0) {
                return ItemStack.EMPTY;
            }

            SingleSlotStorage<ItemVariant> singleSlot = storage.getSlot(slot);
            if (singleSlot.isResourceBlank()) {
                return ItemStack.EMPTY;
            }

            ItemVariant resource = singleSlot.getResource();
            try (Transaction transaction = Transaction.openOuter()) {
                long extracted = singleSlot.extract(resource, amount, transaction);
                if (!simulate) {
                    transaction.commit();
                }

                return extracted <= 0 ? ItemStack.EMPTY : resource.toStack(toInt(extracted));
            }
        }

        @Override
        public int getSlotLimit(int slot) {
            return toInt(storage.getSlot(slot).getCapacity());
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return !stack.isEmpty() && storage.getSlot(slot).supportsInsertion();
        }
    }

    private static final class FabricFluidHandler implements IFluidHandler {
        private final Storage<FluidVariant> storage;

        private FabricFluidHandler(Storage<FluidVariant> storage) {
            this.storage = storage;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            if (tank != 0) {
                return FluidStack.EMPTY;
            }

            StorageView<FluidVariant> view = firstFluidView(storage);
            return view == null
                    ? FluidStack.EMPTY
                    : new FluidStack(view.getResource().getFluid(), fromFabricAmount(view.getAmount()));
        }

        @Override
        public int getTankCapacity(int tank) {
            if (tank != 0) {
                return 0;
            }

            long capacity = 0L;
            for (StorageView<FluidVariant> view : dev.deepdaddyttv.deepnullreforged.compat.transfer.StorageViews.of(storage)) {
                capacity += view.getCapacity();
            }

            return fromFabricAmount(capacity);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return tank == 0 && !stack.isEmpty() && storage.supportsInsertion();
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) {
                return 0;
            }

            try (Transaction transaction = Transaction.openOuter()) {
                long inserted = transferWholeAmount(FluidVariant.of(resource.getFluid()), toFabricAmount(resource.getAmount()), true, transaction);
                if (!action.simulate()) {
                    transaction.commit();
                }

                return fromFabricAmount(inserted);
            }
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) {
                return FluidStack.EMPTY;
            }

            try (Transaction transaction = Transaction.openOuter()) {
                long extracted = transferWholeAmount(FluidVariant.of(resource.getFluid()), toFabricAmount(resource.getAmount()), false, transaction);
                if (!action.simulate()) {
                    transaction.commit();
                }

                return extracted <= 0
                        ? FluidStack.EMPTY
                        : resource.copyWithAmount(fromFabricAmount(extracted));
            }
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (maxDrain <= 0) {
                return FluidStack.EMPTY;
            }

            StorageView<FluidVariant> view = firstFluidView(storage);
            if (view == null) {
                return FluidStack.EMPTY;
            }

            FluidVariant resource = view.getResource();
            try (Transaction transaction = Transaction.openOuter()) {
                long extracted = transferWholeAmount(resource, toFabricAmount(maxDrain), false, transaction);
                if (!action.simulate()) {
                    transaction.commit();
                }

                return extracted <= 0
                        ? FluidStack.EMPTY
                        : new FluidStack(resource.getFluid(), fromFabricAmount(extracted));
            }
        }

        private long transferWholeAmount(FluidVariant resource, long maximum, boolean insert, Transaction transaction) {
            // The legacy facade cannot represent fractional mB or component-bearing variants.
            if (!resource.equals(FluidVariant.of(resource.getFluid()))) {
                return 0;
            }
            long available;
            try (Transaction preview = transaction.openNested()) {
                available = insert ? storage.insert(resource, maximum, preview) : storage.extract(resource, maximum, preview);
            }
            long whole = toFabricAmount(fromFabricAmount(available));
            if (whole <= 0) {
                return 0;
            }
            try (Transaction transfer = transaction.openNested()) {
                long moved = insert ? storage.insert(resource, whole, transfer) : storage.extract(resource, whole, transfer);
                if (moved != whole) {
                    return 0;
                }
                transfer.commit();
                return moved;
            }
        }
    }

    private static final class FabricEnergyStorage implements IEnergyStorage {
        private final EnergyStorage storage;

        private FabricEnergyStorage(EnergyStorage storage) {
            this.storage = storage;
        }

        @Override
        public int receiveEnergy(int maxReceive, boolean simulate) {
            if (maxReceive <= 0) {
                return 0;
            }

            try (Transaction transaction = Transaction.openOuter()) {
                long inserted = storage.insert(maxReceive, transaction);
                if (!simulate) {
                    transaction.commit();
                }
                return toInt(inserted);
            }
        }

        @Override
        public int extractEnergy(int maxExtract, boolean simulate) {
            if (maxExtract <= 0) {
                return 0;
            }

            try (Transaction transaction = Transaction.openOuter()) {
                long extracted = storage.extract(maxExtract, transaction);
                if (!simulate) {
                    transaction.commit();
                }
                return toInt(extracted);
            }
        }

        @Override
        public int getEnergyStored() {
            return toInt(storage.getAmount());
        }

        @Override
        public int getMaxEnergyStored() {
            return toInt(storage.getCapacity());
        }

        @Override
        public boolean canExtract() {
            return storage.supportsExtraction();
        }

        @Override
        public boolean canReceive() {
            return storage.supportsInsertion();
        }
    }
}
