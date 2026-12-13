package dev.deepdaddyttv.deepnullreforged.block.entity;

import dev.deepdaddyttv.deepnullreforged.util.StackCompat;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.core.Direction;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import dev.deepdaddyttv.deepnullreforged.capability.Capabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import net.minecraftforge.energy.IEnergyStorage;
import java.util.ArrayList;
import java.util.List;

public class DeepNullDockBlockEntity extends BlockEntity {
    @Override
    public <T> net.minecraftforge.common.util.LazyOptional<T> getCapability(net.minecraftforge.common.capabilities.Capability<T> capability, @org.jetbrains.annotations.Nullable net.minecraft.core.Direction side) {
        net.minecraftforge.common.util.LazyOptional<T> own = dev.deepdaddyttv.deepnullreforged.registry.ModCapabilities.dockCapability(this, capability, side);
        return own.isPresent() ? own : super.getCapability(capability, side);
    }

    private static final String STORED_DANK_TAG = "StoredDeepNull";
    private static final String GENERATOR_BUFFER_TAG = "GeneratorBuffer";
    private static final String AUTO_EXPORT_TAG = "AutoExport";
    private static final int EMPTY_DOCK_SLOT = 0;
    private static final int GENERATOR_BUFFER_SLOT = 0;
    /** Auto-Export moves stored contents every this many ticks. */
    public static final int AUTO_EXPORT_INTERVAL = 10;
    /** Most items Auto-Export moves out of a docked DeepNull per cycle, across all sides. */
    public static final int AUTO_EXPORT_ITEMS_PER_CYCLE = 64;
    /** Most fluid, in mB, Auto-Export moves out of a docked DampNull per cycle, across all sides. */
    public static final int AUTO_EXPORT_FLUID_PER_CYCLE = 1000;

    private ItemStack storedDeepNull = ItemStack.EMPTY;
    private ItemStack generatorBuffer = ItemStack.EMPTY;
    private boolean autoExportEnabled;
    private ItemStack cachedStack;
    private CompoundTag cachedData;
    private DeepNullInventory cachedInventory;
    private net.minecraftforge.common.util.LazyOptional<IEnergyStorage> @Nullable [] energyTargets;
    private @Nullable ItemStack energyCacheStack;
    private @Nullable CompoundTag energyCacheData;
    private int cachedEnergy;
    private int cachedEnergyRate;
    private final IItemHandler automationHandler = new DockAutomationHandler(this);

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

    // CustomData is replaced on every persisted edit, including writes from handheld mirrors.
    // A linked Null can also change remotely without a local component write; never cache it.
    private @Nullable DeepNullInventory automationInventory() {
        CompoundTag data = StackCompat.customDataView(storedDeepNull);
        if (cachedInventory != null && cachedStack == storedDeepNull && cachedData == data) return cachedInventory;
        DeepNullInventory inventory = createInventory();
        cachedInventory = inventory != null && !inventory.isOnEnderChannel() ? inventory : null;
        cachedStack = storedDeepNull;
        cachedData = StackCompat.customDataView(storedDeepNull);
        return inventory;
    }

    public void restoreState(DockState state) {
        this.storedDeepNull = state.storedDeepNull().copy();
        this.generatorBuffer = state.generatorBuffer().copy();
        this.autoExportEnabled = state.autoExportEnabled();
        setChangedAndSync(true);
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

        if (dock.autoExportEnabled && level.getGameTime() % AUTO_EXPORT_INTERVAL == 0L) {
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
        HolderLookup.Provider registries = null;
        super.saveAdditional(tag);
        if (hasStoredDeepNull()) {
            tag.put(STORED_DANK_TAG, StackCompat.save(storedDeepNull));
        }
        if (!generatorBuffer.isEmpty()) {
            tag.put(GENERATOR_BUFFER_TAG, StackCompat.save(generatorBuffer));
        }
        tag.putBoolean(AUTO_EXPORT_TAG, autoExportEnabled);
    }

    @Override
    public void load(CompoundTag tag) {
        HolderLookup.Provider registries = null;
        super.load(tag);
        if (tag.contains(STORED_DANK_TAG, Tag.TAG_COMPOUND)) {
            storedDeepNull = StackCompat.parseItem(tag.getCompound(STORED_DANK_TAG));
        } else {
            storedDeepNull = ItemStack.EMPTY;
        }
        if (tag.contains(GENERATOR_BUFFER_TAG, Tag.TAG_COMPOUND)) {
            generatorBuffer = StackCompat.parseItem(tag.getCompound(GENERATOR_BUFFER_TAG));
        } else {
            generatorBuffer = ItemStack.EMPTY;
        }
        autoExportEnabled = tag.getBoolean(AUTO_EXPORT_TAG);
    }

    @Override
    public CompoundTag getUpdateTag() {
        HolderLookup.Provider registries = null;
        return saveWithoutMetadata();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void setChangedAndSync(boolean invalidateCapabilities) {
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
     * @return the energy sent this tick
     */
    public int pushEnergy(Level level, BlockPos pos) {
        // Runs every tick: capability caches find neighbours, energy is read and written without rebuilding the
        // Null's inventory, an empty Null stops before any lookup, and no block update goes to clients.
        refreshEnergyCache();
        if (cachedEnergy <= 0 || cachedEnergyRate <= 0 || !(level instanceof ServerLevel serverLevel)) {
            return 0;
        }
        int sides = Direction.values().length;
        if (energyTargets == null) {
            // One cache per side for the facing side, and one for the side-less lookup some energy mods expose instead.
            @SuppressWarnings("unchecked")
            net.minecraftforge.common.util.LazyOptional<IEnergyStorage>[] created = new net.minecraftforge.common.util.LazyOptional[sides * 2];
            energyTargets = created;
        }
        List<IEnergyStorage> targets = new ArrayList<>(6);
        for (Direction direction : Direction.values()) {
            BlockPos targetPos = pos.relative(direction);
            // Forge capability results stay valid until the neighbour invalidates them, so only re-query then.
            IEnergyStorage target = cachedEnergyTarget(serverLevel, targetPos, direction.ordinal(), direction.getOpposite());
            if (target == null) {
                target = cachedEnergyTarget(serverLevel, targetPos, sides + direction.ordinal(), null);
            }
            if (target != null) {
                targets.add(target);
            }
        }
        return pushEnergyTo(targets);
    }

    @Nullable
    private IEnergyStorage cachedEnergyTarget(ServerLevel serverLevel, BlockPos targetPos, int slot, @Nullable Direction side) {
        net.minecraftforge.common.util.LazyOptional<IEnergyStorage> cached = energyTargets[slot];
        if (cached == null || !cached.isPresent()) {
            BlockEntity neighbour = serverLevel.isLoaded(targetPos) ? serverLevel.getBlockEntity(targetPos) : null;
            cached = neighbour == null || neighbour instanceof DeepNullDockBlockEntity
                    ? net.minecraftforge.common.util.LazyOptional.empty()
                    : neighbour.getCapability(Capabilities.EnergyStorage.BLOCK, side);
            energyTargets[slot] = cached;
        }
        return cached.resolve().orElse(null);
    }

    /**
     * Sends the docked Null's energy into each target in turn, up to its transfer rate per target. The energy and
     * rate are cached against the Null's data, so a tick where nothing is accepted reads nothing, and a tick that
     * sends energy writes the new total once. Energy a target refuses stays in the Null.
     *
     * @return the energy sent
     */
    public int pushEnergyTo(List<IEnergyStorage> targets) {
        refreshEnergyCache();
        if (cachedEnergy <= 0 || cachedEnergyRate <= 0 || targets.isEmpty()) {
            return 0;
        }
        int sent = 0;
        for (IEnergyStorage target : targets) {
            int offer = Math.min(cachedEnergyRate, cachedEnergy - sent);
            if (offer <= 0) {
                break;
            }
            if (!target.canReceive()) {
                continue;
            }
            int received = target.receiveEnergy(offer, false);
            sent += Math.max(0, Math.min(received, offer));
        }
        if (sent > 0 && !isCreativeNull()) {
            cachedEnergy -= sent;
            DeepNullInventory.writeStoredEnergy(storedDeepNull, cachedEnergy);
            energyCacheData = StackCompat.customDataView(storedDeepNull);
            // Saved with the world; no block update, since clients show nothing from a dock's energy.
            setChanged();
        }
        return sent;
    }

    private void refreshEnergyCache() {
        CompoundTag data = StackCompat.customDataView(storedDeepNull);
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

    /**
     * With Auto-Export on, moves the docked DeepNull's items into touching inventories, up to
     * {@link #AUTO_EXPORT_ITEMS_PER_CYCLE} per cycle. It goes through the same handler as hoppers and pipes, so each
     * slot's extraction setting and keep amount are respected. Other Docking Stations are skipped, so two docks never
     * trade items back and forth.
     *
     * @return the number of items moved
     */
    public int pushStoredItems(Level level, BlockPos pos) {
        DeepNullInventory inventory = automationInventory();
        if (inventory == null || inventory.isFluidOnly()) {
            return 0;
        }
        IItemHandler source = automationHandler;
        int moved = 0;
        for (Direction direction : Direction.values()) {
            if (moved >= AUTO_EXPORT_ITEMS_PER_CYCLE) {
                break;
            }
            IItemHandler target = neighbourHandler(level, pos, direction, Capabilities.ItemHandler.BLOCK);
            if (target == null) {
                continue;
            }
            for (int slot = 0; slot < source.getSlots() && moved < AUTO_EXPORT_ITEMS_PER_CYCLE; slot++) {
                ItemStack offer = source.extractItem(slot, AUTO_EXPORT_ITEMS_PER_CYCLE - moved, true);
                if (offer.isEmpty()) {
                    continue;
                }
                int accepted = offer.getCount() - ItemHandlerHelper.insertItem(target, offer.copy(), true).getCount();
                if (accepted <= 0) {
                    continue;
                }
                ItemStack taken = source.extractItem(slot, accepted, false);
                if (taken.isEmpty()) {
                    continue;
                }
                ItemStack rest = ItemHandlerHelper.insertItem(target, taken.copy(), false);
                if (!rest.isEmpty()) {
                    // The target took less than it promised: put the rest back where it came from.
                    DeepNullInventory current = createInventory();
                    ItemStack left = current == null ? rest : current.insertItem(slot, rest, false);
                    if (!left.isEmpty() && level instanceof ServerLevel) {
                        net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, left);
                    }
                }
                moved += taken.getCount() - rest.getCount();
            }
        }
        return moved;
    }

    /**
     * With Auto-Export on, moves the docked DampNull's fluids into touching tanks, up to
     * {@link #AUTO_EXPORT_FLUID_PER_CYCLE} mB per cycle. A DampNull with a generator upgrade keeps its fluids, since
     * it needs them to generate; its output is pushed instead. Other Docking Stations are skipped.
     *
     * @return the fluid moved, in mB
     */
    public int pushStoredFluids(Level level, BlockPos pos) {
        DeepNullInventory inventory = createInventory();
        if (inventory == null || !inventory.isFluidOnly() || hasGeneratorUpgrade(inventory)) {
            return 0;
        }
        net.minecraftforge.fluids.capability.IFluidHandler source = getCapability(Capabilities.FluidHandler.BLOCK, null).resolve().orElse(null);
        if (source == null) {
            return 0;
        }
        int moved = 0;
        for (Direction direction : Direction.values()) {
            if (moved >= AUTO_EXPORT_FLUID_PER_CYCLE) {
                break;
            }
            net.minecraftforge.fluids.capability.IFluidHandler target = neighbourHandler(level, pos, direction, Capabilities.FluidHandler.BLOCK);
            if (target == null) {
                continue;
            }
            for (int tank = 0; tank < source.getTanks() && moved < AUTO_EXPORT_FLUID_PER_CYCLE; tank++) {
                FluidStack stored = source.getFluidInTank(tank);
                if (stored.isEmpty()) {
                    continue;
                }
                FluidStack offer = source.drain(new FluidStack(stored, Math.min(stored.getAmount(), AUTO_EXPORT_FLUID_PER_CYCLE - moved)),
                        net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE);
                if (offer.isEmpty()) {
                    continue;
                }
                int accepted = target.fill(offer, net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE);
                if (accepted <= 0) {
                    continue;
                }
                FluidStack drained = source.drain(new FluidStack(offer, accepted), net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                if (drained.isEmpty()) {
                    continue;
                }
                int filled = target.fill(drained, net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                if (filled < drained.getAmount()) {
                    // The target took less than it promised: put the rest back.
                    source.fill(new FluidStack(drained, drained.getAmount() - filled), net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                }
                moved += filled;
            }
        }
        return moved;
    }

    /** The capability of the block touching this side, or null for nothing, a non-container or another dock. */
    private static <T> @Nullable T neighbourHandler(Level level, BlockPos pos, Direction direction, net.minecraftforge.common.capabilities.Capability<T> capability) {
        BlockPos targetPos = pos.relative(direction);
        if (!level.isLoaded(targetPos)) {
            return null;
        }
        BlockEntity neighbour = level.getBlockEntity(targetPos);
        if (neighbour == null || neighbour instanceof DeepNullDockBlockEntity) {
            return null;
        }
        T handler = neighbour.getCapability(capability, direction.getOpposite()).resolve().orElse(null);
        return handler != null ? handler : neighbour.getCapability(capability, null).resolve().orElse(null);
    }

    private void pushGeneratorBuffer(Level level, BlockPos pos) {
        if (!autoExportEnabled || !exposesGeneratorBuffer() || generatorBuffer.isEmpty()) {
            return;
        }

        ItemStack remaining = generatorBuffer.copy();
        for (Direction direction : Direction.values()) {
            IItemHandler target = Capabilities.block(level, Capabilities.ItemHandler.BLOCK, pos.relative(direction), direction.getOpposite());
            if (target == null) {
                target = Capabilities.block(level, Capabilities.ItemHandler.BLOCK, pos.relative(direction), null);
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

    public record DockState(ItemStack storedDeepNull, ItemStack generatorBuffer, boolean autoExportEnabled) {
    }

    private static final class DockAutomationHandler implements IItemHandlerModifiable {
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
