package dev.deepdaddyttv.deepnullreforged.block.entity;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.capability.DockTransferStorages;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModCapabilities;
import net.minecraft.core.Direction;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import dev.deepdaddyttv.deepnullreforged.compat.component.DataComponents;
import dev.deepdaddyttv.deepnullreforged.compat.component.CustomData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import dev.deepdaddyttv.deepnullreforged.compat.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import dev.deepdaddyttv.deepnullreforged.compat.component.CustomData;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayList;
import java.util.List;

public class DeepNullDockBlockEntity extends BlockEntity {
    private static final String STORED_DANK_TAG = "StoredDeepNull";
    private static final String GENERATOR_BUFFER_TAG = "GeneratorBuffer";
    private static final String AUTO_EXPORT_TAG = "AutoExport";
    private static final int EMPTY_DOCK_SLOT = 0;
    private static final int GENERATOR_BUFFER_SLOT = 0;

    private ItemStack storedDeepNull = ItemStack.EMPTY;
    private @Nullable BlockApiCache<EnergyStorage, Direction>[] energyTargets;
    private @Nullable DeepNullInventory cachedInventory;
    private @Nullable ItemStack cachedStack;
    private @Nullable net.minecraft.nbt.CompoundTag cachedData;
    private @Nullable ItemStack energyCacheStack;
    private @Nullable CustomData energyCacheData;
    private int cachedEnergy;
    private int cachedEnergyRate;
    private ItemStack generatorBuffer = ItemStack.EMPTY;
    private boolean autoExportEnabled;
    private boolean syncPendingOnCommit;
    private final IItemHandler automationHandler = new DockAutomationHandler(this);
    private final DockTransferStorages transferStorages = new DockTransferStorages(this);

    public record DockState(ItemStack storedDeepNull, ItemStack generatorBuffer, boolean autoExportEnabled) {
    }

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

    public DockTransferStorages getTransferStorages() {
        return transferStorages;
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

    /**
     * Puts the dock back as it was before a transfer that was only tried out. Nobody is notified: changes inside a
     * transaction are only sent once it commits, so neighbours, clients and the save never saw the attempt. Notifying
     * here would make a storage bus drop the dock between trying an insert and doing it.
     */
    public void restoreState(DockState state) {
        ItemStack snapshot = state.storedDeepNull();
        if (!storedDeepNull.isEmpty() && !snapshot.isEmpty() && storedDeepNull.getItem() == snapshot.getItem()) {
            // Restore the same stack object: an open Null screen is bound to it, and would otherwise go on
            // changing a stack that is no longer in the dock.
            storedDeepNull.setTag(snapshot.getTag() == null ? null : snapshot.getTag().copy());
            storedDeepNull.setCount(snapshot.getCount());
        } else {
            storedDeepNull = snapshot.copy();
        }
        generatorBuffer = state.generatorBuffer().copy();
        autoExportEnabled = state.autoExportEnabled();
        // These hold contents from inside the rolled-back transfer; drop them so the next read loads the restored data.
        cachedInventory = null;
        cachedStack = null;
        cachedData = null;
        energyCacheStack = null;
        energyCacheData = null;
    }

    // Automation reads (storage buses, pipes) poll every slot often. Reuse one decoded inventory until the Null's
    // data changes. CustomData is replaced on every persisted edit, so an identity check is enough. A Null on an
    // Ender channel can change remotely without a local write, so it is never cached.
    private @Nullable DeepNullInventory automationInventory() {
        // On 1.18.2 custom data lives in the stack's root tag, and every persisted edit replaces that tag object.
        // Reading it as CustomData would copy the whole tag on every automation call.
        net.minecraft.nbt.CompoundTag data = storedDeepNull.getTag();
        if (cachedInventory != null && cachedStack == storedDeepNull && cachedData == data) {
            return cachedInventory;
        }
        DeepNullInventory inventory = createInventory();
        cachedInventory = inventory != null && !inventory.isOnEnderChannel() ? inventory : null;
        cachedStack = storedDeepNull;
        cachedData = storedDeepNull.getTag();
        return inventory;
    }

    public boolean exposesGeneratorBuffer() {
        DeepNullInventory inventory = automationInventory();
        return inventory != null && inventory.isFluidOnly() && hasGeneratorUpgrade(inventory);
    }

    public ItemStack getGeneratorBuffer() {
        return generatorBuffer;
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
        if (level.isClientSide || !dock.hasStoredDeepNull()) {
            return;
        }

        // Peek upgrades without decoding the whole Null; most docks have nothing to do this tick.
        ItemStack storedDeepNull = dock.getStoredDeepNull();
        boolean fluidOnly = storedDeepNull.getItem() instanceof DampNullItem;

        if (dock.autoExportEnabled && DeepNullInventory.peekHasAnyUpgrade(storedDeepNull, DeepNullUpgradeType.ENERGY, DeepNullUpgradeType.DEEP_ENERGY)) {
            dock.pushEnergy(level, pos);
        }

        // Spread docks over the interval so many Auto-Export docks don't all push on the same tick.
        if (dock.autoExportEnabled && Math.floorMod(level.getGameTime() + pos.asLong(), ITEM_PUSH_INTERVAL) == 0L) {
            if (fluidOnly) {
                dock.pushStoredFluids(level, pos);
            } else {
                dock.pushStoredItems(level, pos);
            }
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
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        RegistryAccess registries = level == null ? null : level.registryAccess();
        if (hasStoredDeepNull()) {
            tag.put(STORED_DANK_TAG, storedDeepNull.saveOptional(registries));
        }
        if (!generatorBuffer.isEmpty()) {
            tag.put(GENERATOR_BUFFER_TAG, generatorBuffer.saveOptional(registries));
        }
        tag.putBoolean(AUTO_EXPORT_TAG, autoExportEnabled);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        RegistryAccess registries = level == null ? null : level.registryAccess();
        if (tag.contains(STORED_DANK_TAG, Tag.TAG_COMPOUND)) {
            storedDeepNull = dev.deepdaddyttv.deepnullreforged.compat.ItemStacks.parseOptional(registries, tag.getCompound(STORED_DANK_TAG));
        } else {
            storedDeepNull = ItemStack.EMPTY;
        }
        if (tag.contains(GENERATOR_BUFFER_TAG, Tag.TAG_COMPOUND)) {
            generatorBuffer = dev.deepdaddyttv.deepnullreforged.compat.ItemStacks.parseOptional(registries, tag.getCompound(GENERATOR_BUFFER_TAG));
        } else {
            generatorBuffer = ItemStack.EMPTY;
        }
        autoExportEnabled = tag.getBoolean(AUTO_EXPORT_TAG);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void setChangedAndSync(boolean invalidateCapabilities) {
        // Inside a transfer transaction, sync once when the outermost transaction commits.
        if (Transaction.getLifecycle() == Transaction.Lifecycle.OPEN) {
            TransactionContext transaction = Transaction.getCurrentUnsafe();
            if (transaction != null) {
                if (!syncPendingOnCommit) {
                    syncPendingOnCommit = true;
                    transaction.addOuterCloseCallback(result -> {
                        syncPendingOnCommit = false;
                        if (result.wasCommitted()) {
                            syncImmediately(invalidateCapabilities);
                        }
                    });
                }
                return;
            }
        }
        syncImmediately(invalidateCapabilities);
    }

    private void syncImmediately(boolean invalidateCapabilities) {
        setChanged();
        Level level = getLevel();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, 3);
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

        if (!ItemStack.isSameItemSameTags(generatorBuffer, stack)) {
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
     * <p>This runs every tick, so it stays cheap: neighbours are found through API caches, the energy is read
     * and written without rebuilding the Null's inventory, an empty Null stops before any lookup, and the change is
     * saved without sending a block update to clients.
     *
     * @return the energy sent this tick
     */
    @SuppressWarnings("unchecked")
    public int pushEnergy(Level level, BlockPos pos) {
        refreshEnergyCache();
        if (cachedEnergy <= 0 || cachedEnergyRate <= 0 || !(level instanceof ServerLevel serverLevel)) {
            return 0;
        }
        if (energyTargets == null) {
            energyTargets = new BlockApiCache[Direction.values().length];
            for (Direction direction : Direction.values()) {
                energyTargets[direction.ordinal()] = BlockApiCache.create(EnergyStorage.SIDED, serverLevel, pos.relative(direction));
            }
        }
        List<EnergyStorage> targets = new ArrayList<>(6);
        for (Direction direction : Direction.values()) {
            BlockApiCache<EnergyStorage, Direction> cache = energyTargets[direction.ordinal()];
            if (cache.getBlockEntity() instanceof DeepNullDockBlockEntity) {
                continue;
            }
            EnergyStorage target = cache.find(direction.getOpposite());
            if (target == null) {
                // Some energy mods only expose a side-less storage.
                target = cache.find(null);
            }
            if (target != null && target.supportsInsertion()) {
                targets.add(target);
            }
        }
        return pushEnergyTo(targets);
    }

    /**
     * Sends the docked Null's energy into each target in turn, up to its transfer rate per target. The energy and
     * rate are cached against the Null's data, so a tick where nothing is accepted reads nothing, and a tick that
     * sends energy writes the new total once. Energy a target refuses stays in the Null.
     *
     * @return the energy sent
     */
    public int pushEnergyTo(List<EnergyStorage> targets) {
        refreshEnergyCache();
        if (cachedEnergy <= 0 || cachedEnergyRate <= 0 || targets.isEmpty()) {
            return 0;
        }
        int sent = 0;
        for (EnergyStorage target : targets) {
            int offer = Math.min(cachedEnergyRate, cachedEnergy - sent);
            if (offer <= 0) {
                break;
            }
            try (Transaction transfer = Transaction.openOuter()) {
                long received = target.insert(offer, transfer);
                transfer.commit();
                sent += (int) Math.max(0, Math.min(received, offer));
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

    /** Ticks between Auto-Export item pushes, the same pace as a hopper. */
    static final long ITEM_PUSH_INTERVAL = 8L;
    /** Most items one Auto-Export push moves, over all sides together. */
    static final int ITEM_PUSH_PER_CYCLE = 64;

    /**
     * Auto-Export: the dock pushes the docked Null's items into the inventories around it, up to
     * {@link #ITEM_PUSH_PER_CYCLE} items per push. Only what each slot's extraction setting allows leaves (Keep 1
     * keeps one). Other docks are skipped, and so is a hopper that feeds back into this dock, so items never bounce.
     *
     * @return the number of items moved
     */
    public int pushStoredItems(Level level, BlockPos pos) {
        if (!autoExportEnabled || storedDeepNull.isEmpty() || storedDeepNull.getItem() instanceof DampNullItem) {
            return 0;
        }
        int budget = ITEM_PUSH_PER_CYCLE;
        int moved = 0;
        for (Direction direction : Direction.values()) {
            if (budget <= 0) {
                break;
            }
            BlockPos targetPos = pos.relative(direction);
            if (!isPushTarget(level, targetPos, direction)) {
                continue;
            }
            net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.item.ItemVariant> target =
                    net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(level, targetPos, direction.getOpposite());
            if (target == null || !target.supportsInsertion()) {
                continue;
            }
            for (int slot = 0; slot < automationHandler.getSlots() && budget > 0; slot++) {
                ItemStack offer = automationHandler.extractItem(slot, Math.min(budget, 64), true);
                if (offer.isEmpty()) {
                    continue;
                }
                try (Transaction transfer = Transaction.openOuter()) {
                    long accepted = target.insert(net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(offer), offer.getCount(), transfer);
                    if (accepted <= 0) {
                        continue;
                    }
                    ItemStack taken = automationHandler.extractItem(slot, (int) accepted, false);
                    if (taken.getCount() == accepted) {
                        transfer.commit();
                        budget -= taken.getCount();
                        moved += taken.getCount();
                    } else if (!taken.isEmpty()) {
                        // The Null gave less than planned: undo the insert and put back what came out.
                        automationHandler.insertItem(slot, taken, false);
                    }
                }
            }
        }
        return moved;
    }

    /** Most fluid one Auto-Export push pours into each neighbour: one bucket. */
    static final long FLUID_PUSH_PER_TARGET = net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET;

    /**
     * Auto-Export on a docked DampNull: pours its stored fluids into the tanks around it, up to a bucket per
     * neighbour per push. Other docks and hoppers that feed back into this dock are skipped.
     *
     * @return the droplets moved
     */
    public long pushStoredFluids(Level level, BlockPos pos) {
        if (!autoExportEnabled || !(storedDeepNull.getItem() instanceof DampNullItem)) {
            return 0L;
        }
        var fluids = transferStorages.fluids();
        if (fluids == null) {
            return 0L;
        }
        long moved = 0L;
        for (Direction direction : Direction.values()) {
            BlockPos targetPos = pos.relative(direction);
            if (!isPushTarget(level, targetPos, direction)) {
                continue;
            }
            var into = net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(level, targetPos, direction.getOpposite());
            if (into == null || !into.supportsInsertion()) {
                continue;
            }
            moved += net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil.move(fluids, into, variant -> true, FLUID_PUSH_PER_TARGET, null);
            if (!hasStoredDeepNull()) {
                break;
            }
        }
        return moved;
    }

    /** Auto-Export never pushes into another dock, or into a hopper that feeds back into this one. */
    private static boolean isPushTarget(Level level, BlockPos targetPos, Direction direction) {
        if (level.getBlockEntity(targetPos) instanceof DeepNullDockBlockEntity) {
            return false;
        }
        BlockState state = level.getBlockState(targetPos);
        return !(state.hasProperty(net.minecraft.world.level.block.HopperBlock.FACING)
                && state.getValue(net.minecraft.world.level.block.HopperBlock.FACING) == direction.getOpposite());
    }

    private void pushGeneratorBuffer(Level level, BlockPos pos) {
        if (!autoExportEnabled || !exposesGeneratorBuffer() || generatorBuffer.isEmpty()) {
            return;
        }

        ItemStack remaining = generatorBuffer.copy();
        for (Direction direction : Direction.values()) {
            IItemHandler target = ModCapabilities.getBlockItemHandler(level, pos.relative(direction), direction.getOpposite());
            if (target == null) {
                target = ModCapabilities.getBlockItemHandler(level, pos.relative(direction), null);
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

    private static boolean hasGeneratorUpgrade(DeepNullInventory inventory) {
        return inventory.hasStoneGeneratorUpgrade() || inventory.hasObsidianGeneratorUpgrade();
    }

    public static final class DockAutomationHandler implements IItemHandlerModifiable {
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
            // Storage grids (AE2) and hoppers see only what they could take out: the stored amount minus what the
            // slot's extraction setting keeps. 64 cobblestone on Keep 1 shows as 63.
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

        /** An unaimed insert: matching slots first, then an empty one. */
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
            } else if (ItemStack.isSameItemSameTags(stack, stored)) {
                inventory.setStackInSlot(slot, stack.copyWithCount(stack.getCount() + hidden));
            }
        }
    }
}
