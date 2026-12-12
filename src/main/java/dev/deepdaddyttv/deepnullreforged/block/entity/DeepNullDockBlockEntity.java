package dev.deepdaddyttv.deepnullreforged.block.entity;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.capability.LegacyCapabilityBridge;
import dev.deepdaddyttv.deepnullreforged.capability.TransferCapabilityAdapters;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.RootCommitJournal;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class DeepNullDockBlockEntity extends BlockEntity {
    private static final String STORED_DANK_TAG = "StoredDeepNull";
    private static final String GENERATOR_BUFFER_TAG = "GeneratorBuffer";
    private static final String AUTO_EXPORT_TAG = "AutoExport";
    private static final String CONTROLLER_TAG = "Controller";
    private static final int EMPTY_DOCK_SLOT = 0;
    private static final int GENERATOR_BUFFER_SLOT = 0;

    private ItemStack storedDeepNull = ItemStack.EMPTY;
    private ItemStack generatorBuffer = ItemStack.EMPTY;
    private boolean autoExportEnabled;
    // The Null Controller this dock is linked to, if any. A dock belongs to one controller at most.
    private @Nullable BlockPos controllerPos;
    private final RootCommitJournal syncContents = new RootCommitJournal(() -> syncImmediately(false));
    private final RootCommitJournal syncCapabilities = new RootCommitJournal(() -> syncImmediately(true));
    private final IItemHandler automationHandler = new DockAutomationHandler(this);
    private ItemStack cachedStack;
    private CustomData cachedData;
    private DeepNullInventory cachedInventory;
    private BlockCapabilityCache<?, ?> @Nullable [] energyTargets;
    private BlockCapabilityCache<?, ?> @Nullable [] itemTargets;
    /** Auto-Export pushes stored items every this many ticks... */
    public static final int ITEM_PUSH_INTERVAL = 10;
    /** ...and at most this many items into each neighbour per push. */
    public static final int ITEM_PUSH_PER_SIDE = 64;
    private @Nullable ItemStack energyCacheStack;
    private @Nullable CustomData energyCacheData;
    private int cachedEnergy;
    private int cachedEnergyRate;
    private record ItemState(ItemStack stack, @Nullable CustomData data, ItemStack buffer) {}
    private final SnapshotJournal<ItemState> itemJournal = new SnapshotJournal<>() {
        protected ItemState createSnapshot() {
            return new ItemState(storedDeepNull, storedDeepNull.get(DataComponents.CUSTOM_DATA), generatorBuffer.copy());
        }
        protected void revertToSnapshot(ItemState state) {
            storedDeepNull = state.stack();
            if (!storedDeepNull.isEmpty()) {
                if (state.data() == null) storedDeepNull.remove(DataComponents.CUSTOM_DATA);
                else storedDeepNull.set(DataComponents.CUSTOM_DATA, state.data());
            }
            generatorBuffer = state.buffer();
            cachedInventory = null;
        }
    };
    private final ResourceHandler<ItemResource> transferItemHandler = TransferCapabilityAdapters.item(
            (IItemHandlerModifiable) automationHandler, tx -> {
                snapshotItemStorage(tx);
                DeepNullInventory inventory = automationInventory();
                if (inventory != null) inventory.snapshotLinkedStorage(tx);
            });
    private final ResourceHandler<FluidResource> transferFluidHandler = TransferCapabilityAdapters.fluid(
            this::createInventory,
            this::snapshotState,
            this::restoreState,
            false,
            // Pipes, tanks and storage buses may always drain a docked DampNull. Auto-Export only decides
            // whether the dock pushes out on its own.
            () -> true
    );
    private final EnergyHandler transferEnergyHandler = TransferCapabilityAdapters.energy(
            this::createInventory,
            this::snapshotState,
            this::restoreState,
            // Machines may always draw energy from a docked Null; Auto-Export only turns on the dock's own push.
            () -> true,
            // While the dock pushes, it takes no energy in: a battery that sends to its neighbours (a Powah cell)
            // would hand every bit straight back, and neither would ever fill.
            () -> !isAutoExportEnabled()
    );

    public DeepNullDockBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.DEEP_NULL_DOCK.get(), pos, blockState);
    }

    public boolean hasStoredDeepNull() {
        return !storedDeepNull.isEmpty() && storedDeepNull.getItem() instanceof DeepNullItem;
    }

    public ItemStack getStoredDeepNull() {
        return storedDeepNull;
    }

    public void setStoredDeepNull(ItemStack stack) {
        storedDeepNull = stack.copyWithCount(1);
        generatorBuffer = ItemStack.EMPTY;
        setChangedAndSync(true);
    }

    public void setStoredDeepNullClient(ItemStack stack) {
        storedDeepNull = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        Level level = getLevel();
        if (level != null) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, 3);
        }
    }

    public boolean canAcceptDeepNull(ItemStack stack) {
        return !hasStoredDeepNull() && !stack.isEmpty() && stack.getItem() instanceof DeepNullItem;
    }

    public ItemStack removeStoredDeepNull() {
        ItemStack result = storedDeepNull.copy();
        storedDeepNull = ItemStack.EMPTY;
        generatorBuffer = ItemStack.EMPTY;
        setChangedAndSync(true);
        return result;
    }

    public DeepNullTier getTier() {
        if (storedDeepNull.getItem() instanceof DeepNullItem deepNullItem) {
            return deepNullItem.tier();
        }
        return DeepNullTier.REDSTONE;
    }

    public @Nullable DeepNullInventory createInventory() {
        if (!hasStoredDeepNull() || level == null) {
            return null;
        }
        return new DeepNullInventory(getTier(), storedDeepNull, level.registryAccess(), () -> setChangedAndSync(false));
    }

    public IItemHandler getAutomationHandler(@Nullable Direction side) {
        return automationHandler;
    }

    public void snapshotItemStorage(TransactionContext tx) {
        itemJournal.updateSnapshots(tx);
    }

    // CustomData is replaced on every persisted edit, including writes from handheld mirrors.
    // A linked Null can also change remotely without a local component write; never cache it.
    private @Nullable DeepNullInventory automationInventory() {
        CustomData data = storedDeepNull.get(DataComponents.CUSTOM_DATA);
        if (cachedInventory != null && cachedStack == storedDeepNull && cachedData == data) return cachedInventory;
        DeepNullInventory inventory = createInventory();
        cachedInventory = inventory != null && !inventory.isOnEnderChannel() ? inventory : null;
        cachedStack = storedDeepNull;
        cachedData = storedDeepNull.get(DataComponents.CUSTOM_DATA);
        return inventory;
    }

    public ResourceHandler<ItemResource> getTransferItemHandler(@Nullable Direction side) {
        return transferItemHandler;
    }

    public @Nullable ResourceHandler<FluidResource> getTransferFluidHandler(@Nullable Direction side) {
        DeepNullInventory inventory = createInventory();
        return inventory != null && inventory.supportsFluidStorage() ? transferFluidHandler : null;
    }

    public @Nullable EnergyHandler getTransferEnergyHandler(@Nullable Direction side) {
        DeepNullInventory inventory = createInventory();
        return inventory != null && inventory.hasEnergyUpgrade() ? transferEnergyHandler : null;
    }

    public boolean exposesGeneratorBuffer() {
        DeepNullInventory inventory = createInventory();
        return inventory != null && inventory.isFluidOnly() && hasGeneratorUpgrade(inventory);
    }

    public ItemStack getGeneratorBuffer() {
        return generatorBuffer;
    }

    public boolean isAutoExportEnabled() {
        return autoExportEnabled;
    }

    public void setAutoExportEnabled(boolean enabled) {
        if (autoExportEnabled == enabled) {
            return;
        }
        autoExportEnabled = enabled;
        setChangedAndSync(true);
    }

    public boolean toggleAutoExport() {
        setAutoExportEnabled(!autoExportEnabled);
        return autoExportEnabled;
    }

    public DockState snapshotState() {
        return new DockState(storedDeepNull.copy(), generatorBuffer.copy(), autoExportEnabled);
    }

    public void restoreState(DockState state) {
        this.storedDeepNull = state.storedDeepNull().copy();
        this.generatorBuffer = state.generatorBuffer().copy();
        this.autoExportEnabled = state.autoExportEnabled();
        setChangedAndSync(false);
    }

    /**
     * True when a Docking Station touching this one (sides, edges or corners) holds a DampNull with at least one
     * bucket of water. That water lets a docked DeepNull's Stoneworks make clay, like carrying a DampNull does.
     * The water is not used up.
     */
    public static boolean hasNearbyWaterDampNull(Level level, BlockPos pos) {
        return nearbyWaterDampNull(level, pos, DeepNullInventory.STONEWORKS_CLAY_WATER) != null;
    }

    /** Water for Stoneworks clay, drawn from a docked water DampNull touching this dock (corners included). */
    public static DeepNullInventory.StoneworksWater nearbyStoneworksWater(Level level, BlockPos pos) {
        return new DeepNullInventory.StoneworksWater() {
            @Override
            public boolean has(int amount) {
                return nearbyWaterDampNull(level, pos, amount) != null;
            }

            @Override
            public void use(int amount) {
                DeepNullInventory damp = nearbyWaterDampNull(level, pos, amount);
                if (damp != null) {
                    damp.drainFluid(new FluidStack(Fluids.WATER, amount), false);
                }
            }
        };
    }

    private static @Nullable DeepNullInventory nearbyWaterDampNull(Level level, BlockPos pos, int amount) {
        for (BlockPos neighbor : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (neighbor.equals(pos) || !level.isLoaded(neighbor)) {
                continue;
            }
            if (level.getBlockEntity(neighbor) instanceof DeepNullDockBlockEntity other
                    && other.getStoredDeepNull().getItem() instanceof DampNullItem) {
                DeepNullInventory dampInventory = other.createInventory();
                if (dampInventory != null && dampInventory.containsFluidAmountAtLeast(Fluids.WATER, amount)) {
                    return dampInventory;
                }
            }
        }
        return null;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DeepNullDockBlockEntity dock) {
        if (!dock.hasStoredDeepNull()) {
            return;
        }

        ItemStack storedDeepNull = dock.getStoredDeepNull();
        boolean fluidOnly = storedDeepNull.getItem() instanceof DampNullItem;

        if (dock.autoExportEnabled && DeepNullInventory.peekHasAnyUpgrade(storedDeepNull, DeepNullUpgradeType.ENERGY, DeepNullUpgradeType.DEEP_ENERGY)) {
            dock.pushEnergy(level, pos);
        }

        if (!fluidOnly && dock.autoExportEnabled && level.getGameTime() % ITEM_PUSH_INTERVAL == Math.floorMod(pos.hashCode(), ITEM_PUSH_INTERVAL)) {
            dock.pushItems(level, pos);
        }

        if (!fluidOnly) {
            if (!dock.generatorBuffer.isEmpty()) {
                dock.generatorBuffer = ItemStack.EMPTY;
                dock.setChangedAndSync(false);
            }
            if (level.getGameTime() % 20L != 0L || !DeepNullInventory.peekHasAnyUpgrade(storedDeepNull, DeepNullUpgradeType.STONEWORKS)) {
                return;
            }
            DeepNullInventory inventory = dock.createInventory();
            if (inventory != null && inventory.hasStoneworksUpgrade()) {
                inventory.runStoneworksCycle(nearbyStoneworksWater(level, pos));
            }
            return;
        }

        if (!DeepNullInventory.peekHasAnyUpgrade(storedDeepNull, DeepNullUpgradeType.STONE_GENERATOR, DeepNullUpgradeType.OBSIDIAN_GENERATOR)) {
            if (!dock.generatorBuffer.isEmpty()) {
                dock.generatorBuffer = ItemStack.EMPTY;
                dock.setChangedAndSync(false);
            }
            return;
        }

        DeepNullInventory inventory = dock.createInventory();
        if (inventory == null || !hasGeneratorUpgrade(inventory)) {
            if (!dock.generatorBuffer.isEmpty()) {
                dock.generatorBuffer = ItemStack.EMPTY;
                dock.setChangedAndSync(false);
            }
            return;
        }

        dock.pushGeneratorBuffer(level, pos);
        if (inventory.hasStoneGeneratorUpgrade()) {
            if (!inventory.hasStoneGenerationRequirements() || level.getGameTime() % 20L != 0L) {
                return;
            }
            dock.generateStone(inventory);
            dock.pushGeneratorBuffer(level, pos);
            return;
        }

        if (!inventory.hasObsidianGenerationRequirements() || level.getGameTime() % 100L != 0L) {
            return;
        }

        dock.generateObsidian(inventory);
        dock.pushGeneratorBuffer(level, pos);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        storeItem(output, STORED_DANK_TAG, storedDeepNull);
        storeItem(output, GENERATOR_BUFFER_TAG, generatorBuffer);
        output.putBoolean(AUTO_EXPORT_TAG, autoExportEnabled);
        if (controllerPos != null) {
            output.putLong(CONTROLLER_TAG, controllerPos.asLong());
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        storedDeepNull = readItem(input, STORED_DANK_TAG);
        generatorBuffer = readItem(input, GENERATOR_BUFFER_TAG);
        autoExportEnabled = input.getBooleanOr(AUTO_EXPORT_TAG, false);
        controllerPos = input.getLong(CONTROLLER_TAG).map(BlockPos::of).orElse(null);
    }

    /** The Null Controller this dock is linked to, or null. */
    public @Nullable BlockPos getControllerPos() {
        return controllerPos;
    }

    public void setControllerPos(@Nullable BlockPos pos) {
        controllerPos = pos;
        setChanged();
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            if (!storedDeepNull.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), storedDeepNull.copy());
                storedDeepNull = ItemStack.EMPTY;
            }
            if (!generatorBuffer.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), generatorBuffer.copy());
                generatorBuffer = ItemStack.EMPTY;
            }
        }
    }

    private void setChangedAndSync(boolean invalidateCapabilities) {
        if (Transaction.getLifecycle() == Transaction.Lifecycle.OPEN) {
            (invalidateCapabilities ? syncCapabilities : syncContents).updateSnapshots(Transaction.getCurrentOpenedTransaction());
            return;
        }
        syncImmediately(invalidateCapabilities);
    }

    private void syncImmediately(boolean invalidateCapabilities) {
        setChanged();
        Level level = getLevel();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, 3);
            if (invalidateCapabilities) {
                level.invalidateCapabilities(worldPosition);
            }
        }
    }

    public void markStoredDeepNullChanged() {
        setChangedAndSync(false);
    }

    private void generateStone(DeepNullInventory inventory) {
        if (!inventory.hasStoneGeneratorUpgrade()) {
            return;
        }

        ItemStack generated = inventory.getStoneGeneratorOutput(inventory.getStoneGenerationRate());
        if (generated.isEmpty()) {
            return;
        }

        ItemStack remainder = insertIntoGeneratorBuffer(generated, true);
        if (remainder.getCount() == generated.getCount()) {
            return;
        }

        insertIntoGeneratorBuffer(generated, false);
    }

    private void generateObsidian(DeepNullInventory inventory) {
        if (!inventory.hasObsidianGeneratorUpgrade()) {
            return;
        }

        ItemStack generated = inventory.getObsidianGeneratorOutput();
        if (generated.isEmpty()) {
            return;
        }

        ItemStack remainder = insertIntoGeneratorBuffer(generated, true);
        if (remainder.getCount() == generated.getCount()) {
            return;
        }
        if (!inventory.consumeObsidianGeneratorInputs()) {
            return;
        }

        insertIntoGeneratorBuffer(generated, false);
    }

    private ItemStack insertIntoGeneratorBuffer(ItemStack stack, boolean simulate) {
        if (!exposesGeneratorBuffer() || stack.isEmpty()) {
            return stack;
        }

        int bufferSize = DeepNullConfig.getDockGeneratorBufferSize();
        if (generatorBuffer.isEmpty()) {
            int inserted = Math.min(bufferSize, stack.getCount());
            if (!simulate) {
                generatorBuffer = stack.copyWithCount(inserted);
                setChangedAndSync(false);
            }
            return remainder(stack, inserted);
        }

        if (!ItemStack.isSameItemSameComponents(generatorBuffer, stack)) {
            return stack;
        }

        int space = bufferSize - generatorBuffer.getCount();
        if (space <= 0) {
            return stack;
        }

        int inserted = Math.min(space, stack.getCount());
        if (!simulate) {
            generatorBuffer.grow(inserted);
            setChangedAndSync(false);
        }
        return remainder(stack, inserted);
    }

    /**
     * With Auto-Export on, sends the docked Null's energy into neighbouring blocks that accept it, up to the Null's
     * transfer rate per neighbour each tick. Other Docking Stations are skipped so two docks never trade energy back
     * and forth.
     *
     * <p>This runs every tick, so it stays cheap: neighbours are found through capability caches, the energy is read
     * and written without rebuilding the Null's inventory, an empty Null stops before any lookup, and the change is
     * saved without sending a block update to clients.
     *
     * @return the energy sent this tick
     */
    public int pushEnergy(Level level, BlockPos pos) {
        refreshEnergyCache();
        if (cachedEnergy <= 0 || cachedEnergyRate <= 0 || !(level instanceof ServerLevel serverLevel)) {
            return 0;
        }
        int sides = Direction.values().length;
        if (energyTargets == null) {
            // One cache per side for the facing side, and one for the side-less lookup some energy mods expose instead.
            energyTargets = new BlockCapabilityCache[sides * 2];
            for (Direction direction : Direction.values()) {
                energyTargets[direction.ordinal()] = BlockCapabilityCache.create(
                        Capabilities.Energy.BLOCK, serverLevel, pos.relative(direction), direction.getOpposite());
                energyTargets[sides + direction.ordinal()] = BlockCapabilityCache.create(
                        Capabilities.Energy.BLOCK, serverLevel, pos.relative(direction), null);
            }
        }
        List<EnergyHandler> targets = new ArrayList<>(6);
        for (Direction direction : Direction.values()) {
            @SuppressWarnings("unchecked")
            EnergyHandler target = ((BlockCapabilityCache<EnergyHandler, Direction>) energyTargets[direction.ordinal()]).getCapability();
            if (target == null) {
                @SuppressWarnings("unchecked")
                EnergyHandler sideless = ((BlockCapabilityCache<EnergyHandler, Direction>) energyTargets[sides + direction.ordinal()]).getCapability();
                target = sideless;
            }
            if (target != null && !(level.getBlockEntity(pos.relative(direction)) instanceof DeepNullDockBlockEntity)) {
                targets.add(target);
            }
        }
        return pushEnergyTo(targets);
    }

    /**
     * Auto-Export for items: pushes the docked Null's stored items into the inventories around the dock, up to
     * {@link #ITEM_PUSH_PER_SIDE} items per side. It takes through the dock's own automation view, so each slot's
     * extraction setting (Keep 1 and the rest) holds, and an Ender-linked Null moves its channel's real stock. Other
     * docks are skipped so two docks never pass items back and forth.
     *
     * @return the items moved
     */
    public int pushItems(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return 0;
        }
        if (itemTargets == null) {
            itemTargets = new BlockCapabilityCache[Direction.values().length];
            for (Direction direction : Direction.values()) {
                itemTargets[direction.ordinal()] = BlockCapabilityCache.create(
                        Capabilities.Item.BLOCK, serverLevel, pos.relative(direction), direction.getOpposite());
            }
        }
        int moved = 0;
        for (Direction direction : Direction.values()) {
            @SuppressWarnings("unchecked")
            ResourceHandler<ItemResource> target =
                    ((BlockCapabilityCache<ResourceHandler<ItemResource>, Direction>) itemTargets[direction.ordinal()]).getCapability();
            if (target == null || level.getBlockEntity(pos.relative(direction)) instanceof DeepNullDockBlockEntity) {
                continue;
            }
            try (Transaction transfer = Transaction.openRoot()) {
                int sent = net.neoforged.neoforge.transfer.ResourceHandlerUtil.moveStacking(
                        transferItemHandler, target, resource -> true, ITEM_PUSH_PER_SIDE, transfer);
                transfer.commit();
                moved += sent;
            }
        }
        return moved;
    }

    /**
     * Sends the docked Null's energy into each target in turn, up to its transfer rate per target. The energy and
     * rate are cached against the Null's data, so a tick where nothing is accepted reads nothing, and a tick that
     * sends energy writes the new total once. Energy a target refuses stays in the Null.
     *
     * @return the energy sent
     */
    public int pushEnergyTo(List<EnergyHandler> targets) {
        refreshEnergyCache();
        if (cachedEnergy <= 0 || cachedEnergyRate <= 0 || targets.isEmpty()) {
            return 0;
        }
        int sent = 0;
        for (EnergyHandler target : targets) {
            int offer = Math.min(cachedEnergyRate, cachedEnergy - sent);
            if (offer <= 0) {
                break;
            }
            try (Transaction transfer = Transaction.openRoot()) {
                int received = target.insert(offer, transfer);
                transfer.commit();
                sent += Math.max(0, Math.min(received, offer));
            }
        }
        if (sent > 0 && !isCreativeNull()) {
            cachedEnergy -= sent;
            DeepNullInventory.writeStoredEnergy(storedDeepNull, cachedEnergy);
            energyCacheData = storedDeepNull.get(DataComponents.CUSTOM_DATA);
            // Saved with the world; no block update, since clients show nothing from a dock's energy.
            setChanged();
        }
        return sent;
    }

    private void refreshEnergyCache() {
        CustomData data = storedDeepNull.get(DataComponents.CUSTOM_DATA);
        if (energyCacheStack == storedDeepNull && energyCacheData == data) {
            return;
        }
        energyCacheStack = storedDeepNull;
        energyCacheData = data;
        cachedEnergy = DeepNullInventory.peekStoredEnergy(storedDeepNull);
        cachedEnergyRate = DeepNullInventory.peekEnergyTransferRate(storedDeepNull);
    }

    private boolean isCreativeNull() {
        return storedDeepNull.getItem() instanceof DeepNullItem item && item.tier().creative();
    }

    private void pushGeneratorBuffer(Level level, BlockPos pos) {
        if (!autoExportEnabled || !exposesGeneratorBuffer() || generatorBuffer.isEmpty()) {
            return;
        }

        ItemStack remaining = generatorBuffer.copy();
        for (Direction direction : Direction.values()) {
            IItemHandler target = LegacyCapabilityBridge.getItemHandler(level, pos.relative(direction), direction.getOpposite());
            if (target == null) {
                target = LegacyCapabilityBridge.getItemHandler(level, pos.relative(direction), null);
            }
            if (target == null) {
                continue;
            }
            remaining = ItemHandlerHelper.insertItem(target, remaining, false);
            if (remaining.isEmpty()) {
                break;
            }
        }

        if (remaining.getCount() != generatorBuffer.getCount()) {
            generatorBuffer = remaining;
            setChangedAndSync(false);
        }
    }

    private static ItemStack remainder(ItemStack stack, int extracted) {
        if (stack.isEmpty() || extracted <= 0) {
            return stack;
        }
        if (extracted >= stack.getCount()) {
            return ItemStack.EMPTY;
        }
        return stack.copyWithCount(stack.getCount() - extracted);
    }

    private static void storeItem(ValueOutput output, String key, ItemStack stack) {
        if (!stack.isEmpty()) {
            output.store(key, ItemStack.OPTIONAL_CODEC, stack);
        }
    }

    private static ItemStack readItem(ValueInput input, String key) {
        return input.read(key, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }

    private static boolean hasGeneratorUpgrade(DeepNullInventory inventory) {
        return inventory.hasStoneGeneratorUpgrade() || inventory.hasObsidianGeneratorUpgrade();
    }

    public record DockState(ItemStack storedDeepNull, ItemStack generatorBuffer, boolean autoExportEnabled) {
    }

    private static final class DockAutomationHandler implements IItemHandlerModifiable, TransferCapabilityAdapters.PreferredItemInsert {
        private final DeepNullDockBlockEntity dock;

        private DockAutomationHandler(DeepNullDockBlockEntity dock) {
            this.dock = dock;
        }

        @Override
        public int getSlots() {
            DeepNullInventory inventory = dock.automationInventory();
            if (inventory == null) {
                return 1;
            }
            if (inventory.isFluidOnly() && hasGeneratorUpgrade(inventory)) {
                return 1;
            }
            return inventory.isFluidOnly() ? 0 : inventory.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            DeepNullInventory inventory = dock.automationInventory();
            if (inventory == null) {
                return ItemStack.EMPTY;
            }
            if (inventory.isFluidOnly() && hasGeneratorUpgrade(inventory)) {
                return slot == GENERATOR_BUFFER_SLOT ? dock.generatorBuffer : ItemStack.EMPTY;
            }
            if (inventory.isFluidOnly()) {
                return ItemStack.EMPTY;
            }
            // Storage grids (AE2, Refined Storage) and hoppers see only what they could take out: the stored
            // amount minus what the slot's extraction setting keeps. 64 cobblestone on Keep 1 shows as 63.
            // The networkedStorageCompatibility server option turns this off to show the full stored amount.
            ItemStack stored = inventory.getStackInSlot(slot);
            if (!DeepNullConfig.networkedStorageCompatibility()) {
                return stored.copy();
            }
            int extractable = stored.isEmpty() ? 0 : inventory.getExtractableAmount(slot);
            return extractable <= 0 ? ItemStack.EMPTY : stored.copyWithCount(extractable);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            DeepNullInventory inventory = dock.automationInventory();
            if (inventory == null) {
                if (slot != EMPTY_DOCK_SLOT || !dock.canAcceptDeepNull(stack)) {
                    return stack;
                }
                if (!simulate) {
                    dock.setStoredDeepNull(stack);
                }
                return remainder(stack, 1);
            }
            if (inventory.isFluidOnly()) {
                return stack;
            }
            // Keep an item in the slot that already holds it: an empty slot only takes it once those slots are full.
            if (slot >= 0 && slot < inventory.getSlots() && inventory.getStackInSlot(slot).isEmpty()
                    && inventory.hasMatchingSlotWithRoom(stack)) {
                return stack;
            }
            return inventory.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack insertPreferred(ItemStack stack, boolean simulate) {
            DeepNullInventory inventory = dock.automationInventory();
            if (inventory == null || inventory.isFluidOnly()) {
                ItemStack remaining = stack;
                for (int slot = 0; slot < getSlots() && !remaining.isEmpty(); slot++) {
                    remaining = insertItem(slot, remaining, simulate);
                }
                return remaining;
            }
            return inventory.insertForAutomation(stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            // Hoppers, pipes and storage buses may always pull, whatever Auto-Export says, but only what each
            // slot's extraction setting and the Null's filters allow. Auto-Export is the dock pushing out itself.
            DeepNullInventory inventory = dock.automationInventory();
            if (inventory == null) {
                return ItemStack.EMPTY;
            }
            if (inventory.isFluidOnly() && hasGeneratorUpgrade(inventory)) {
                if (slot != GENERATOR_BUFFER_SLOT || dock.generatorBuffer.isEmpty() || amount <= 0) {
                    return ItemStack.EMPTY;
                }
                int extracted = Math.min(amount, dock.generatorBuffer.getCount());
                ItemStack result = dock.generatorBuffer.copyWithCount(extracted);
                if (!simulate) {
                    dock.generatorBuffer.shrink(extracted);
                    if (dock.generatorBuffer.isEmpty()) {
                        dock.generatorBuffer = ItemStack.EMPTY;
                    }
                    dock.setChangedAndSync(false);
                }
                return result;
            }
            return inventory.isFluidOnly() ? ItemStack.EMPTY : inventory.extractItemForDockAutomation(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            DeepNullInventory inventory = dock.automationInventory();
            if (inventory == null) {
                return slot == EMPTY_DOCK_SLOT ? 1 : 0;
            }
            if (inventory.isFluidOnly() && hasGeneratorUpgrade(inventory)) {
                return slot == GENERATOR_BUFFER_SLOT ? DeepNullConfig.getDockGeneratorBufferSize() : 0;
            }
            return inventory.isFluidOnly() ? 0 : inventory.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            DeepNullInventory inventory = dock.automationInventory();
            if (inventory == null) {
                return slot == EMPTY_DOCK_SLOT && dock.canAcceptDeepNull(stack);
            }
            if (inventory.isFluidOnly()) {
                return false;
            }
            return inventory.isItemValid(slot, stack);
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            DeepNullInventory inventory = dock.automationInventory();
            if (inventory == null) {
                if (slot == EMPTY_DOCK_SLOT && dock.canAcceptDeepNull(stack)) {
                    dock.setStoredDeepNull(stack);
                }
                return;
            }
            if (inventory.isFluidOnly()) {
                return;
            }
            // getStackInSlot hides what the extraction setting keeps, so a caller that reads, changes and writes
            // back a slot works on the visible part only. Keep the hidden part when writing.
            ItemStack stored = inventory.getStackInSlot(slot);
            int hidden = stored.isEmpty() ? 0 : stored.getCount() - getStackInSlot(slot).getCount();
            if (hidden <= 0) {
                inventory.setStackInSlot(slot, stack);
            } else if (stack.isEmpty()) {
                inventory.setStackInSlot(slot, stored.copyWithCount(hidden));
            } else if (ItemStack.isSameItemSameComponents(stack, stored)) {
                inventory.setStackInSlot(slot, stack.copyWithCount(stack.getCount() + hidden));
            }
        }
    }
}
