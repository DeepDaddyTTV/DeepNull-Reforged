package dev.deepdaddyttv.deepnullreforged.block.entity;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.api.DockableNull;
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
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import dev.deepdaddyttv.deepnullreforged.block.DockFace;
import dev.deepdaddyttv.deepnullreforged.block.DockSideMode;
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
import dev.deepdaddyttv.deepnullreforged.capability.legacy.IItemHandler;
import dev.deepdaddyttv.deepnullreforged.capability.legacy.IItemHandlerModifiable;
import dev.deepdaddyttv.deepnullreforged.capability.legacy.ItemHandlerHelper;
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
    // Read only to migrate docks saved before side modes: Auto-Export on became Push/Pull on every side.
    private static final String AUTO_EXPORT_TAG = "AutoExport";
    private static final String SIDES_TAG = "SideModes";
    private static final String TOP_TAG = "Top";
    private static final String LIMIT_TAG = "TransferLimit";
    private static final String FLUID_LIMIT_TAG = "FluidTransferLimit";
    public static final int MIN_TRANSFER_LIMIT = 1;
    public static final int MAX_TRANSFER_LIMIT = 64;
    public static final int MIN_FLUID_TRANSFER_LIMIT = 1;
    public static final int MAX_FLUID_TRANSFER_LIMIT = 1000;
    private static final String CONTROLLER_TAG = "Controller";
    private static final String CONTROLLER_DIMENSION_TAG = "ControllerDimension";
    private static final String OWNER_TAG = "Owner";
    private static final String ACCESS_TAG = "Access";
    private static final int EMPTY_DOCK_SLOT = 0;
    private static final int GENERATOR_BUFFER_SLOT = 0;

    private ItemStack storedDeepNull = ItemStack.EMPTY;
    private ItemStack generatorBuffer = ItemStack.EMPTY;
    // What each face does, by DockFace ordinal. New docks are Neutral everywhere, as docks always have been.
    private final DockSideMode[] sideModes = defaultSideModes();
    // A floor or ceiling dock's Top face: the direction its placer faced. Wall docks use straight up.
    private Direction topDirection = Direction.NORTH;
    // Transfer Rate: items a docked DeepNull moves per Push or Pull face each tick (1-64), and millibuckets a
    // docked DampNull moves (1-1,000). Each is kept, so swapping Null types keeps both settings.
    private int transferLimit = MAX_TRANSFER_LIMIT;
    private int fluidTransferLimit = MAX_FLUID_TRANSFER_LIMIT;
    @SuppressWarnings("unchecked")
    private final ResourceHandler<ItemResource>[] sidedItemHandlers = new ResourceHandler[6];
    @SuppressWarnings("unchecked")
    private final ResourceHandler<FluidResource>[] sidedFluidHandlers = new ResourceHandler[6];
    private final EnergyHandler[] sidedEnergyHandlers = new EnergyHandler[6];
    // The Null Controller this dock is linked to, if any. A dock belongs to one controller at most.
    private @Nullable BlockPos controllerPos;
    // The controller's dimension; null means the dock's own (docks linked before 5.0.0 cross-dimension links).
    private net.minecraft.resources.@Nullable ResourceKey<Level> controllerDimension;
    // The player who placed the dock. Docks placed before 5.0.0 have none and stay visible to every Controller.
    private java.util.@Nullable UUID owner;
    private dev.deepdaddyttv.deepnullreforged.block.DockAccess access = dev.deepdaddyttv.deepnullreforged.block.DockAccess.OWNER;
    private int resendTicks;
    private final RootCommitJournal syncContents = new RootCommitJournal(() -> syncImmediately(false));
    private final RootCommitJournal syncCapabilities = new RootCommitJournal(() -> syncImmediately(true));
    private final IItemHandler automationHandler = new DockAutomationHandler(this, true, true);
    private ItemStack cachedStack;
    private CustomData cachedData;
    private DeepNullInventory cachedInventory;
    private BlockCapabilityCache<?, ?> @Nullable [] energyTargets;
    private BlockCapabilityCache<?, ?> @Nullable [] itemTargets;
    /** Push and Pull faces move items and fluid every this many ticks... */
    public static final int ITEM_PUSH_INTERVAL = 1;
    /** ...and at most this many items through each face per move (64 a tick). */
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
            (IItemHandlerModifiable) automationHandler, this::snapshotItems);
    private final ResourceHandler<ItemResource> storingItemHandler = TransferCapabilityAdapters.item(
            new DockAutomationHandler(this, false, false), this::snapshotItems);
    /** What the Pull faces fill: they destroy what the filter discards, but stop at a slot's void limit. */
    private final ResourceHandler<ItemResource> pullingItemHandler = TransferCapabilityAdapters.item(
            new DockAutomationHandler(this, true, false), this::snapshotItems);
    private final ResourceHandler<FluidResource> transferFluidHandler = TransferCapabilityAdapters.fluid(
            this::createInventory,
            this::snapshotState,
            this::restoreState,
            false,
            // Pipes, tanks and storage buses may always drain a docked DampNull. Auto-Export only decides
            // whether the dock pushes out on its own.
            () -> true
    );
    private final ResourceHandler<FluidResource> storingFluidHandler = new StoringFluids(transferFluidHandler);
    private final EnergyHandler transferEnergyHandler = TransferCapabilityAdapters.energy(
            this::createInventory,
            this::snapshotState,
            this::restoreState,
            // Each side's mode decides what goes in and out; see energyFor.
            () -> true,
            () -> true
    );
    // A side-less lookup (some energy mods) takes no energy in while any side pushes: a battery that sends to its
    // neighbours (a Powah cell) would hand every bit straight back, and neither would ever fill.
    private final EnergyHandler unsidedEnergyHandler = new GatedEnergy(transferEnergyHandler, () -> true, () -> !isAutoExportEnabled());

    public DeepNullDockBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.DEEP_NULL_DOCK.get(), pos, blockState);
    }

    public boolean hasStoredDeepNull() {
        return !storedDeepNull.isEmpty() && storedDeepNull.getItem() instanceof DeepNullItem;
    }

    /** True for a docked DeepNull or DampNull, and for an add-on's Null, which has no {@link #createInventory() inventory}. */
    public boolean hasDockedNull() {
        return hasStoredDeepNull() || storedDeepNull.getItem() instanceof DockableNull;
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
        return !hasDockedNull() && (stack.getItem() instanceof DeepNullItem || stack.getItem() instanceof DockableNull);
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

    private void snapshotItems(TransactionContext tx) {
        snapshotItemStorage(tx);
        DeepNullInventory inventory = automationInventory();
        if (inventory != null) inventory.snapshotLinkedStorage(tx);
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
        cachedInventory = inventory != null && !inventory.dependsOnEnderChannel() ? inventory : null;
        cachedStack = storedDeepNull;
        cachedData = storedDeepNull.get(DataComponents.CUSTOM_DATA);
        return inventory;
    }

    /** The dock's full item view, with no side rules. For the dock's own pushes and side-less callers. */
    public ResourceHandler<ItemResource> getTransferItemHandler() {
        return transferItemHandler;
    }

    public @Nullable ResourceHandler<ItemResource> getTransferItemHandler(@Nullable Direction side) {
        if (side == null) {
            return transferItemHandler;
        }
        if (!getSideMode(side).isOpen()) {
            return null;
        }
        ResourceHandler<ItemResource> handler = sidedItemHandlers[side.ordinal()];
        if (handler == null) {
            handler = new GatedResources<>(transferItemHandler, () -> getSideMode(side).isOpen(), () -> getSideMode(side).isOpen());
            sidedItemHandlers[side.ordinal()] = handler;
        }
        return handler;
    }

    /**
     * The docked Null's slots, refusing the items its filter discards. Hoppers, pipes and the dock's own Pull faces throw
     * those away at once, but a Null Controller first offers them to every linked Null that may store them.
     */
    public ResourceHandler<ItemResource> getStoringItemHandler() {
        return storingItemHandler;
    }

    /** Whether the docked Null's filter destroys this item when automation puts it in. */
    public boolean discards(ItemResource resource) {
        DeepNullInventory inventory = resource.isEmpty() ? null : automationInventory();
        return inventory != null && inventory.discardsItem(resource.toStack(1));
    }

    /** Whether the docked DampNull's filter destroys this fluid when automation puts it in. */
    public boolean discards(FluidResource resource) {
        DeepNullInventory inventory = resource.isEmpty() ? null : createInventory();
        return inventory != null && inventory.discardsFluid(resource.toStack(1));
    }

    /** The docked Null's tanks, refusing the fluids its filter discards, as {@link #getStoringItemHandler()} does for items. */
    public @Nullable ResourceHandler<FluidResource> getStoringFluidHandler() {
        return getTransferFluidHandler(null) == null ? null : storingFluidHandler;
    }

    public @Nullable ResourceHandler<FluidResource> getTransferFluidHandler(@Nullable Direction side) {
        DeepNullInventory inventory = createInventory();
        if (inventory == null || !inventory.supportsFluidStorage()) {
            return null;
        }
        if (side == null) {
            return transferFluidHandler;
        }
        if (!getSideMode(side).isOpen()) {
            return null;
        }
        ResourceHandler<FluidResource> handler = sidedFluidHandlers[side.ordinal()];
        if (handler == null) {
            handler = new GatedResources<>(transferFluidHandler, () -> getSideMode(side).isOpen(), () -> getSideMode(side).isOpen());
            sidedFluidHandlers[side.ordinal()] = handler;
        }
        return handler;
    }

    public @Nullable EnergyHandler getTransferEnergyHandler(@Nullable Direction side) {
        DeepNullInventory inventory = createInventory();
        if (inventory == null || !inventory.hasEnergyUpgrade()) {
            return null;
        }
        if (side == null) {
            return unsidedEnergyHandler;
        }
        if (!getSideMode(side).isOpen()) {
            return null;
        }
        EnergyHandler handler = sidedEnergyHandlers[side.ordinal()];
        if (handler == null) {
            handler = new GatedEnergy(transferEnergyHandler, () -> getSideMode(side).isOpen(), () -> getSideMode(side).allowsEnergyIn());
            sidedEnergyHandlers[side.ordinal()] = handler;
        }
        return handler;
    }

    public boolean exposesGeneratorBuffer() {
        DeepNullInventory inventory = createInventory();
        return inventory != null && inventory.isFluidOnly() && hasGeneratorUpgrade(inventory);
    }

    public ItemStack getGeneratorBuffer() {
        return generatorBuffer;
    }

    /** True when any face pushes or pulls by itself, which is what Auto-Export used to mean. */
    public boolean isAutoExportEnabled() {
        for (DockSideMode mode : sideModes) {
            if (mode.pushes() || mode.pulls()) {
                return true;
            }
        }
        return false;
    }

    /** Sets every face to Push (on) or Neutral (off), the same as an old dock with Auto-Export on or off. */
    public void setAutoExportEnabled(boolean enabled) {
        setAllSideModes(enabled ? DockSideMode.PUSH : DockSideMode.NEUTRAL);
    }

    public int getTransferLimit() {
        return transferLimit;
    }

    public void setTransferLimit(int limit) {
        int clamped = Math.clamp(limit, MIN_TRANSFER_LIMIT, MAX_TRANSFER_LIMIT);
        if (clamped != transferLimit) {
            transferLimit = clamped;
            setChangedAndSync(false);
        }
    }

    /** Millibuckets a docked DampNull moves through each Push or Pull face per tick. */
    public int fluidTransferLimit() {
        return fluidTransferLimit;
    }

    public void setFluidTransferLimit(int limit) {
        int clamped = Math.clamp(limit, MIN_FLUID_TRANSFER_LIMIT, MAX_FLUID_TRANSFER_LIMIT);
        if (clamped != fluidTransferLimit) {
            fluidTransferLimit = clamped;
            setChangedAndSync(false);
        }
    }

    /** True when the docked Null is a DampNull, so the Transfer Rate is in millibuckets. */
    public boolean hasFluidNull() {
        return storedDeepNull.getItem() instanceof DampNullItem;
    }

    public Direction getFacing() {
        BlockState state = getBlockState();
        return state.hasProperty(DeepNullDockBlock.FACING) ? state.getValue(DeepNullDockBlock.FACING) : Direction.UP;
    }

    public Direction getTopDirection() {
        return topDirection;
    }

    /** Sets a floor or ceiling dock's Top face (the placer's facing). Ignored for vertical directions. */
    public void setTopDirection(Direction top) {
        if (top.getAxis().isHorizontal() && top != topDirection) {
            topDirection = top;
            setChangedAndSync(true);
        }
    }

    /** The world direction of a face of this dock. */
    public Direction directionOf(DockFace face) {
        return face.toDirection(getFacing(), topDirection);
    }

    public DockFace faceOf(Direction direction) {
        return DockFace.fromDirection(direction, getFacing(), topDirection);
    }

    /** The mode of the face pointing in world direction {@code side}. */
    public DockSideMode getSideMode(Direction side) {
        return sideModes[faceOf(side).ordinal()];
    }

    public DockSideMode getSideMode(DockFace face) {
        return sideModes[face.ordinal()];
    }

    public void setSideMode(Direction side, DockSideMode mode) {
        setSideMode(faceOf(side), mode);
    }

    public void setSideMode(DockFace face, DockSideMode mode) {
        if (sideModes[face.ordinal()] == mode) {
            return;
        }
        sideModes[face.ordinal()] = mode;
        setChangedAndSync(true);
    }

    public void setAllSideModes(DockSideMode mode) {
        boolean changed = false;
        for (int i = 0; i < sideModes.length; i++) {
            changed |= sideModes[i] != mode;
            sideModes[i] = mode;
        }
        if (changed) {
            setChangedAndSync(true);
        }
    }

    public DockSideMode cycleSideMode(DockFace face, boolean forward) {
        DockSideMode mode = forward ? getSideMode(face).next() : getSideMode(face).previous();
        setSideMode(face, mode);
        return mode;
    }

    /** Every face's mode packed into one int (3 bits per face, by DockFace order), as the Synchronizer stores them. */
    public int packSideModes() {
        int packed = 0;
        for (int i = 0; i < sideModes.length; i++) {
            packed |= sideModes[i].ordinal() << (i * 3);
        }
        return packed;
    }

    public void applySideModes(int packed) {
        boolean changed = false;
        for (int i = 0; i < sideModes.length; i++) {
            DockSideMode mode = DockSideMode.byId((packed >> (i * 3)) & 7);
            changed |= sideModes[i] != mode;
            sideModes[i] = mode;
        }
        if (changed) {
            setChangedAndSync(true);
        }
    }

    private static DockSideMode[] defaultSideModes() {
        DockSideMode[] modes = new DockSideMode[DockFace.values().length];
        java.util.Arrays.fill(modes, DockSideMode.NEUTRAL);
        return modes;
    }

    public DockState snapshotState() {
        return new DockState(storedDeepNull.copy(), generatorBuffer.copy());
    }

    public void restoreState(DockState state) {
        this.storedDeepNull = state.storedDeepNull().copy();
        this.generatorBuffer = state.generatorBuffer().copy();
        setChangedAndSync(false);
    }

    /**
     * True when a Docking Station touching this one (sides, edges or corners), or one on the same Null Controller,
     * holds a DampNull with at least one bucket of water. That water lets a docked DeepNull's Stoneworks make clay, like carrying a DampNull does.
     * The water is not used up.
     */
    public static boolean hasNearbyWaterDampNull(Level level, BlockPos pos) {
        return nearbyWaterDampNull(level, pos, DeepNullInventory.STONEWORKS_CLAY_WATER) != null;
    }

    /** Water for Stoneworks clay, drawn from a docked water DampNull touching this dock (corners included) or on its controller. */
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
        return controllerWaterDampNull(level, pos, amount);
    }

    /**
     * A water DampNull on the same Null Controller as this dock counts as touching it, wherever its dock stands.
     * Both docks must be active members (linked, in range, allowed and holding a Null).
     */
    private static @Nullable DeepNullInventory controllerWaterDampNull(Level level, BlockPos pos, int amount) {
        if (!(level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity self)) {
            return null;
        }
        for (DeepNullDockBlockEntity other : self.controllerPeers()) {
            if (other.getStoredDeepNull().getItem() instanceof DampNullItem) {
                DeepNullInventory dampInventory = other.createInventory();
                if (dampInventory != null && dampInventory.containsFluidAmountAtLeast(Fluids.WATER, amount)) {
                    return dampInventory;
                }
            }
        }
        return null;
    }

    /**
     * The docks this dock works with: loaded docks touching it (corners included), then the other active docks on its
     * Null Controller in the controller's order. Each dock is listed once. Server side only.
     */
    public java.util.List<DeepNullDockBlockEntity> connectedDocks() {
        java.util.Set<DeepNullDockBlockEntity> docks = new java.util.LinkedHashSet<>();
        if (level instanceof ServerLevel) {
            for (BlockPos neighbor : BlockPos.betweenClosed(worldPosition.offset(-1, -1, -1), worldPosition.offset(1, 1, 1))) {
                if (!neighbor.equals(worldPosition) && level.isLoaded(neighbor)
                        && level.getBlockEntity(neighbor) instanceof DeepNullDockBlockEntity other) {
                    docks.add(other);
                }
            }
            docks.addAll(controllerPeers());
        }
        return java.util.List.copyOf(docks);
    }

    /**
     * The other active docks on this dock's Null Controller, in the controller's order. Empty unless this dock is
     * itself an active member (linked, in range, allowed and holding a Null).
     */
    private java.util.List<DeepNullDockBlockEntity> controllerPeers() {
        if (!(level instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return java.util.List.of();
        }
        net.minecraft.core.GlobalPos link = getControllerLink();
        if (link == null) {
            return java.util.List.of();
        }
        Level controllerLevel = serverLevel.getServer().getLevel(link.dimension());
        if (controllerLevel == null || !controllerLevel.isLoaded(link.pos())
                || !(controllerLevel.getBlockEntity(link.pos()) instanceof dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity controller)) {
            return java.util.List.of();
        }
        java.util.List<DeepNullDockBlockEntity> docks = new ArrayList<>(controller.activeDocks());
        if (!docks.remove(this)) {
            return java.util.List.of();
        }
        return docks;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DeepNullDockBlockEntity dock) {
        if (dock.resendTicks > 0 && --dock.resendTicks == 0) {
            level.sendBlockUpdated(pos, state, state, 3);
        }
        if (level instanceof ServerLevel serverLevel && dock.storedDeepNull.getItem() instanceof DockableNull addOn) {
            addOn.dockedTick(serverLevel, pos, dock, dock.storedDeepNull);
            return;
        }
        if (!dock.hasStoredDeepNull()) {
            return;
        }

        ItemStack storedDeepNull = dock.getStoredDeepNull();
        boolean fluidOnly = storedDeepNull.getItem() instanceof DampNullItem;

        boolean automating = dock.isAutoExportEnabled();
        if (automating && DeepNullInventory.peekHasAnyUpgrade(storedDeepNull, DeepNullUpgradeType.ENERGY, DeepNullUpgradeType.DEEP_ENERGY)) {
            dock.pullEnergy(level, pos);
            dock.pushEnergy(level, pos);
        }

        if (automating && level.getGameTime() % ITEM_PUSH_INTERVAL == Math.floorMod(pos.hashCode(), ITEM_PUSH_INTERVAL)) {
            if (fluidOnly) {
                dock.moveFluids(level, pos);
            } else {
                dock.pullItems(level, pos);
                dock.pushItems(level, pos);
            }
        }

        if (fluidOnly && level.getGameTime() % 20L == 0L
                && DeepNullInventory.peekHasAnyUpgrade(storedDeepNull, DeepNullUpgradeType.UNLIMITED_WATER)) {
            DeepNullInventory inventory = dock.createInventory();
            if (inventory != null && inventory.tickUnlimitedFill()) {
                dock.setChangedAndSync(false);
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
                net.minecraft.server.level.ServerPlayer owner = dock.getOwner() == null || level.getServer() == null
                        ? null : level.getServer().getPlayerList().getPlayer(dock.getOwner());
                dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.runAs(owner, () -> inventory.runStoneworksCycle(nearbyStoneworksWater(level, pos)));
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
        output.putInt(SIDES_TAG, packSideModes());
        output.putInt(TOP_TAG, topDirection.get3DDataValue());
        output.putInt(LIMIT_TAG, transferLimit);
        output.putInt(FLUID_LIMIT_TAG, fluidTransferLimit);
        if (controllerPos != null) {
            output.putLong(CONTROLLER_TAG, controllerPos.asLong());
            if (controllerDimension != null) {
                output.putString(CONTROLLER_DIMENSION_TAG, controllerDimension.identifier().toString());
            }
        }
        if (owner != null) {
            output.putString(OWNER_TAG, owner.toString());
        }
        output.putInt(ACCESS_TAG, access.ordinal());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        storedDeepNull = readItem(input, STORED_DANK_TAG);
        generatorBuffer = readItem(input, GENERATOR_BUFFER_TAG);
        java.util.Optional<Integer> sides = input.getInt(SIDES_TAG);
        if (sides.isPresent()) {
            for (int i = 0; i < sideModes.length; i++) {
                sideModes[i] = DockSideMode.byId((sides.get() >> (i * 3)) & 7);
            }
        } else {
            // Docks saved before side modes: Auto-Export on pushed out of every side, off left them all Neutral.
            java.util.Arrays.fill(sideModes, input.getBooleanOr(AUTO_EXPORT_TAG, false) ? DockSideMode.PUSH : DockSideMode.NEUTRAL);
        }
        Direction top = Direction.from3DDataValue(input.getIntOr(TOP_TAG, Direction.NORTH.get3DDataValue()));
        topDirection = top.getAxis().isHorizontal() ? top : Direction.NORTH;
        transferLimit = Math.clamp(input.getIntOr(LIMIT_TAG, MAX_TRANSFER_LIMIT), MIN_TRANSFER_LIMIT, MAX_TRANSFER_LIMIT);
        fluidTransferLimit = Math.clamp(input.getIntOr(FLUID_LIMIT_TAG, MAX_FLUID_TRANSFER_LIMIT), MIN_FLUID_TRANSFER_LIMIT, MAX_FLUID_TRANSFER_LIMIT);
        controllerPos = input.getLong(CONTROLLER_TAG).map(BlockPos::of).orElse(null);
        controllerDimension = input.getString(CONTROLLER_DIMENSION_TAG)
                .map(net.minecraft.resources.Identifier::tryParse)
                .map(id -> net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, id))
                .orElse(null);
        owner = input.getString(OWNER_TAG).map(dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels::parseUuidPublic).orElse(null);
        access = dev.deepdaddyttv.deepnullreforged.block.DockAccess.byId(input.getIntOr(ACCESS_TAG, 0));
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel serverLevel) {
            dev.deepdaddyttv.deepnullreforged.controller.DockRegistry.add(serverLevel, worldPosition);
        }
    }

    /** The Null Controller this dock is linked to (its position in {@link #getControllerLink()}'s dimension), or null. */
    public @Nullable BlockPos getControllerPos() {
        return controllerPos;
    }

    /** The linked controller with its dimension, or null when the dock is not linked. */
    public net.minecraft.core.@Nullable GlobalPos getControllerLink() {
        if (controllerPos == null) {
            return null;
        }
        var dimension = controllerDimension != null ? controllerDimension : level != null ? level.dimension() : Level.OVERWORLD;
        return net.minecraft.core.GlobalPos.of(dimension, controllerPos);
    }

    public boolean isLinkedTo(net.minecraft.core.GlobalPos controller) {
        return controller.equals(getControllerLink());
    }

    public void setControllerLink(net.minecraft.core.@Nullable GlobalPos link) {
        controllerPos = link == null ? null : link.pos().immutable();
        controllerDimension = link == null || (level != null && link.dimension().equals(level.dimension())) ? null : link.dimension();
        setChangedAndSync(false);
    }

    /** Same-dimension link, kept for callers that only know a position. */
    public void setControllerPos(@Nullable BlockPos pos) {
        setControllerLink(pos == null ? null : net.minecraft.core.GlobalPos.of(level != null ? level.dimension() : Level.OVERWORLD, pos));
    }

    public java.util.@Nullable UUID getOwner() {
        return owner;
    }

    public void setOwner(java.util.@Nullable UUID owner) {
        this.owner = owner;
        updateEnderShare();
        setChangedAndSync(false);
    }

    public dev.deepdaddyttv.deepnullreforged.block.DockAccess getAccess() {
        return access;
    }

    public void setAccess(dev.deepdaddyttv.deepnullreforged.block.DockAccess access) {
        this.access = access;
        updateEnderShare();
        leaveRefusedController();
        setChangedAndSync(false);
    }

    /** Unlinks this dock from a Controller that may no longer use it, so its owner's own Controller can link it. */
    private void leaveRefusedController() {
        net.minecraft.core.GlobalPos link = getControllerLink();
        if (link == null || level == null || level.getServer() == null) {
            return;
        }
        // This loads the Controller's chunk if needed: it only runs when a player changes the access.
        ServerLevel controllerLevel = level.getServer().getLevel(link.dimension());
        if (controllerLevel != null
                && controllerLevel.getBlockEntity(link.pos()) instanceof dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity controller
                && !controller.dockAllows(this)) {
            controller.unlink(net.minecraft.core.GlobalPos.of(level.dimension(), worldPosition));
            setControllerLink(null);
        }
    }

    /**
     * Whether this player may take the docked Null, open its screen, change the dock or break it. A client can't tell
     * who is on the owner's FTB team, so there it says yes and the server decides.
     */
    public boolean allowsPlayer(net.minecraft.world.entity.player.Player player) {
        return allows(player.getUUID())
                || access == dev.deepdaddyttv.deepnullreforged.block.DockAccess.TEAM && player.level().isClientSide();
    }

    /**
     * Tells a refused player why, and sends the dock again two ticks later. Their client may have taken the Null out
     * or broken the dock already, and Minecraft only puts a wrongly broken block back at the end of the tick.
     */
    public void refuse(net.minecraft.world.entity.player.Player player) {
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            serverPlayer.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.deepnullreforged.dock.no_access"));
            resendTicks = 2;
        }
    }

    /**
     * Whether a Null Controller owned by {@code controllerOwner} may list and use this dock. Docks with no owner
     * (placed before 5.0.0) are open to every Controller.
     */
    public boolean allowsController(java.util.@Nullable UUID controllerOwner) {
        return allows(controllerOwner);
    }

    private boolean allows(java.util.@Nullable UUID user) {
        return access.allows(owner, user);
    }

    /** Tells the docked Null's Ender channel who this dock is shared with, so cards linked here follow Dock Access. */
    public void updateEnderShare() {
        dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels channels = level == null || level.isClientSide()
                ? null : dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels.get();
        if (channels != null) {
            channels.dockChanged(net.minecraft.core.GlobalPos.of(level.dimension(), worldPosition.immutable()), owner, access,
                    DeepNullInventory.enderLinkOf(storedDeepNull));
        }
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
        if (level instanceof ServerLevel serverLevel) {
            dev.deepdaddyttv.deepnullreforged.controller.DockRegistry.remove(serverLevel, pos);
        }
        if (level != null) {
            if (!storedDeepNull.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), storedDeepNull.copy());
                storedDeepNull = ItemStack.EMPTY;
                updateEnderShare();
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
                updateEnderShare(); // a Null may have been docked or taken out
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
            if (!getSideMode(direction).pushes()) {
                continue;
            }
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
     * Push faces for items: pushes the docked Null's stored items into the inventories on Push and Push/Pull faces, up to
     * {@link #ITEM_PUSH_PER_SIDE} items per face. It takes through the dock's own automation view, so each slot's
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
            if (!getSideMode(direction).pushes()) {
                continue;
            }
            @SuppressWarnings("unchecked")
            ResourceHandler<ItemResource> target =
                    ((BlockCapabilityCache<ResourceHandler<ItemResource>, Direction>) itemTargets[direction.ordinal()]).getCapability();
            if (target == null || level.getBlockEntity(pos.relative(direction)) instanceof DeepNullDockBlockEntity) {
                continue;
            }
            try (Transaction transfer = Transaction.openRoot()) {
                int sent = net.neoforged.neoforge.transfer.ResourceHandlerUtil.moveStacking(
                        transferItemHandler, target, resource -> true, transferLimit, transfer);
                transfer.commit();
                moved += sent;
            }
        }
        return moved;
    }

    /**
     * Pull faces for items: pulls items from the inventories on Pull and Push/Pull faces into the docked Null, up to
     * {@link #ITEM_PUSH_PER_SIDE} per face. Items go in the way any automation insert does, so filters, Fuzzy and
     * matching slots all apply. Items the filter discards are pulled and destroyed. Other docks are skipped.
     *
     * @return the items moved
     */
    public int pullItems(Level level, BlockPos pos) {
        int moved = 0;
        for (Direction direction : Direction.values()) {
            if (!getSideMode(direction).pulls() || level.getBlockEntity(pos.relative(direction)) instanceof DeepNullDockBlockEntity) {
                continue;
            }
            ResourceHandler<ItemResource> source = level.getCapability(Capabilities.Item.BLOCK, pos.relative(direction), direction.getOpposite());
            if (source == null) {
                continue;
            }
            try (Transaction transfer = Transaction.openRoot()) {
                int got = net.neoforged.neoforge.transfer.ResourceHandlerUtil.move(source, pullingItemHandler, resource -> true, transferLimit, transfer);
                transfer.commit();
                moved += got;
            }
        }
        return moved;
    }

    /** Fluid a docked DampNull moves through each Push or Pull face per move (1,000 mB a tick). */
    public static final int FLUID_PER_SIDE = 1000;

    /**
     * Pull and Push faces for a docked DampNull: pulls fluid from tanks on Pull faces and pushes it into tanks on Push
     * faces, up to {@link #FLUID_PER_SIDE} mB per face. Fluids the filter discards are pulled and destroyed. Other docks are skipped.
     *
     * @return the millibuckets moved
     */
    public int moveFluids(Level level, BlockPos pos) {
        int moved = 0;
        for (Direction direction : Direction.values()) {
            DockSideMode mode = getSideMode(direction);
            if ((!mode.pulls() && !mode.pushes()) || level.getBlockEntity(pos.relative(direction)) instanceof DeepNullDockBlockEntity) {
                continue;
            }
            ResourceHandler<FluidResource> other = level.getCapability(Capabilities.Fluid.BLOCK, pos.relative(direction), direction.getOpposite());
            if (other == null) {
                continue;
            }
            if (mode.pulls()) {
                try (Transaction transfer = Transaction.openRoot()) {
                    moved += net.neoforged.neoforge.transfer.ResourceHandlerUtil.move(other, transferFluidHandler, resource -> true, fluidTransferLimit(), transfer);
                    transfer.commit();
                }
            }
            if (mode.pushes()) {
                try (Transaction transfer = Transaction.openRoot()) {
                    moved += net.neoforged.neoforge.transfer.ResourceHandlerUtil.move(transferFluidHandler, other, resource -> true, fluidTransferLimit(), transfer);
                    transfer.commit();
                }
            }
        }
        return moved;
    }

    /**
     * Pull faces for energy: draws energy from the blocks on Pull faces into the docked Null, up to its transfer rate
     * per face. Push/Pull faces only push energy, so a battery is never filled and drained by the same face.
     *
     * @return the energy received
     */
    public int pullEnergy(Level level, BlockPos pos) {
        refreshEnergyCache();
        if (cachedEnergyRate <= 0) {
            return 0;
        }
        int received = 0;
        for (Direction direction : Direction.values()) {
            if (!getSideMode(direction).pullsEnergy() || level.getBlockEntity(pos.relative(direction)) instanceof DeepNullDockBlockEntity) {
                continue;
            }
            EnergyHandler source = level.getCapability(Capabilities.Energy.BLOCK, pos.relative(direction), direction.getOpposite());
            if (source == null) {
                source = level.getCapability(Capabilities.Energy.BLOCK, pos.relative(direction), null);
            }
            if (source == null) {
                continue;
            }
            try (Transaction transfer = Transaction.openRoot()) {
                received += net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil.move(source, transferEnergyHandler, cachedEnergyRate, transfer);
                transfer.commit();
            }
        }
        return received;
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
        if (!exposesGeneratorBuffer() || generatorBuffer.isEmpty()) {
            return;
        }

        ItemStack remaining = generatorBuffer.copy();
        if (isAutoExportEnabled()) {
            remaining = pushGeneratorBufferToSides(level, pos, remaining);
        }
        if (!remaining.isEmpty() && level.getGameTime() % 20L == 0L) {
            remaining = depositIntoControllerDeepNulls(remaining);
        }

        if (remaining.getCount() != generatorBuffer.getCount()) {
            generatorBuffer = remaining;
            setChangedAndSync(false);
        }
    }

    /**
     * Generator output also goes into DeepNulls docked on the same Null Controller, in the controller's priority order
     * (highest first, then nearest). A DeepNull takes it when it already holds the item or its filter allows it, as
     * with carried Nulls.
     */
    private ItemStack depositIntoControllerDeepNulls(ItemStack remaining) {
        for (DeepNullDockBlockEntity peer : controllerPeers()) {
            if (remaining.isEmpty()) {
                break;
            }
            if (peer.getStoredDeepNull().getItem() instanceof DampNullItem) {
                continue;
            }
            DeepNullInventory target = peer.createInventory();
            if (target != null && target.allowsGeneratedOutput(remaining)) {
                remaining = target.insertAutomationOutput(remaining.copy(), false);
            }
        }
        return remaining;
    }

    private ItemStack pushGeneratorBufferToSides(Level level, BlockPos pos, ItemStack remaining) {
        for (Direction direction : Direction.values()) {
            if (!getSideMode(direction).pushes()) {
                continue;
            }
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
        return remaining;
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

    public record DockState(ItemStack storedDeepNull, ItemStack generatorBuffer) {
    }

    /** A side's view of a resource handler: inserts and extracts pass only while that side's mode allows them. */
    private static final class GatedResources<T extends net.neoforged.neoforge.transfer.resource.Resource>
            extends net.neoforged.neoforge.transfer.DelegatingResourceHandler<T> {
        private final java.util.function.BooleanSupplier canInsert;
        private final java.util.function.BooleanSupplier canExtract;

        GatedResources(ResourceHandler<T> delegate, java.util.function.BooleanSupplier canInsert, java.util.function.BooleanSupplier canExtract) {
            super(delegate);
            this.canInsert = canInsert;
            this.canExtract = canExtract;
        }

        @Override
        public int insert(int index, T resource, int amount, TransactionContext transaction) {
            return canInsert.getAsBoolean() ? super.insert(index, resource, amount, transaction) : 0;
        }

        @Override
        public int insert(T resource, int amount, TransactionContext transaction) {
            return canInsert.getAsBoolean() ? super.insert(resource, amount, transaction) : 0;
        }

        @Override
        public int extract(int index, T resource, int amount, TransactionContext transaction) {
            return canExtract.getAsBoolean() ? super.extract(index, resource, amount, transaction) : 0;
        }

        @Override
        public int extract(T resource, int amount, TransactionContext transaction) {
            return canExtract.getAsBoolean() ? super.extract(resource, amount, transaction) : 0;
        }
    }

    /** See {@link #getStoringFluidHandler()}. */
    private final class StoringFluids extends net.neoforged.neoforge.transfer.DelegatingResourceHandler<FluidResource> {
        StoringFluids(ResourceHandler<FluidResource> delegate) {
            super(delegate);
        }

        @Override
        public boolean isValid(int index, FluidResource resource) {
            return !discards(resource) && super.isValid(index, resource);
        }

        @Override
        public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
            return discards(resource) ? 0 : super.insert(index, resource, amount, transaction);
        }

        @Override
        public int insert(FluidResource resource, int amount, TransactionContext transaction) {
            return discards(resource) ? 0 : super.insert(resource, amount, transaction);
        }
    }

    /** A side's view of the docked Null's energy, gated the same way. */
    private record GatedEnergy(EnergyHandler delegate, java.util.function.BooleanSupplier canExtract,
                               java.util.function.BooleanSupplier canInsert) implements EnergyHandler {
        @Override
        public long getAmountAsLong() {
            return delegate.getAmountAsLong();
        }

        @Override
        public long getCapacityAsLong() {
            return delegate.getCapacityAsLong();
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            return canInsert.getAsBoolean() ? delegate.insert(amount, transaction) : 0;
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            return canExtract.getAsBoolean() ? delegate.extract(amount, transaction) : 0;
        }
    }

    private static final class DockAutomationHandler implements IItemHandlerModifiable, TransferCapabilityAdapters.PreferredItemInsert {
        private final DeepNullDockBlockEntity dock;
        /** Whether items on the filter's Discarded list are taken and destroyed, or refused. */
        private final boolean discards;
        /** Whether items above a slot's void limit are taken and destroyed, or refused. */
        private final boolean voidsAboveLimit;

        private DockAutomationHandler(DeepNullDockBlockEntity dock, boolean discards, boolean voidsAboveLimit) {
            this.dock = dock;
            this.discards = discards;
            this.voidsAboveLimit = voidsAboveLimit;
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
            if (discards && inventory.discardsItem(stack) || inventory.hasVoidLimitFor(stack)) {
                return insertPreferred(stack, simulate);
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
            // Auto-Smelting or Compression may still turn a discarded item into one the Null stores.
            ItemStack remaining = voidsAboveLimit ? inventory.insertForAutomationVoiding(stack, simulate) : inventory.insertForAutomation(stack, simulate);
            return discards && inventory.discardsItem(remaining) ? ItemStack.EMPTY : remaining;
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
            if (inventory.isFluidOnly()) {
                return ItemStack.EMPTY;
            }
            ItemStack extracted = inventory.extractItemForDockAutomation(slot, amount, simulate);
            if (!simulate && !extracted.isEmpty()) {
                dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fireForOwner(dock.getLevel(), dock.getOwner(), dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.DOCK_EXTRACT);
            }
            return extracted;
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
            return discards && inventory.discardsItem(stack) || inventory.isItemValid(slot, stack);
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
