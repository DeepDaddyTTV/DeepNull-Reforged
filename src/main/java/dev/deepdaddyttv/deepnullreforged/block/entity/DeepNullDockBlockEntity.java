package dev.deepdaddyttv.deepnullreforged.block.entity;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.api.DockableNull;
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import dev.deepdaddyttv.deepnullreforged.block.DockAccess;
import dev.deepdaddyttv.deepnullreforged.block.DockFace;
import dev.deepdaddyttv.deepnullreforged.block.DockSideMode;
import dev.deepdaddyttv.deepnullreforged.capability.DeepNullEnergyStorage;
import dev.deepdaddyttv.deepnullreforged.capability.DeepNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.controller.DockRegistry;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import java.util.UUID;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.core.Direction;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import net.neoforged.neoforge.energy.IEnergyStorage;
import java.util.ArrayList;
import java.util.List;

public class DeepNullDockBlockEntity extends BlockEntity {
    private static final String STORED_DANK_TAG = "StoredDeepNull";
    private static final String GENERATOR_BUFFER_TAG = "GeneratorBuffer";
    // Read only to migrate docks saved before side modes: Auto-Export on became Push on every side.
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
    // The Null Controller this dock is linked to, if any. A dock belongs to one controller at most.
    private @Nullable BlockPos controllerPos;
    // The controller's dimension; null means the dock's own.
    private @Nullable ResourceKey<Level> controllerDimension;
    // The player who placed the dock. Docks placed before 5.0.0 have none and stay visible to every Controller.
    private @Nullable UUID owner;
    private DockAccess access = DockAccess.OWNER;
    private int resendTicks;
    private ItemStack cachedStack;
    private CustomData cachedData;
    private DeepNullInventory cachedInventory;
    private BlockCapabilityCache<?, ?> @Nullable [] energyTargets;
    private @Nullable ItemStack energyCacheStack;
    private @Nullable CustomData energyCacheData;
    private int cachedEnergy;
    private int cachedEnergyRate;
    private final IItemHandler automationHandler = new DockAutomationHandler(this, true);
    private final IItemHandler storingItemHandler = new DockAutomationHandler(this, false);

    public static final int ITEM_PUSH_INTERVAL = 1;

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

    /** The dock's item view for the block on {@code side}; null on a Blocked face. A null side gets the full view. */
    public @Nullable IItemHandler getAutomationHandler(@Nullable Direction side) {
        if (side != null && !getSideMode(side).isOpen()) {
            return null;
        }
        return automationHandler;
    }

    /** The dock's tanks for the block on {@code side}. Fluid a pipe sends in is destroyed when the filter discards it. */
    public @Nullable IFluidHandler getFluidHandler(@Nullable Direction side) {
        if (side != null && !getSideMode(side).isOpen()) {
            return null;
        }
        // Pipes, tanks and storage buses may always drain a docked DampNull through an open face.
        DeepNullFluidHandler handler = storingFluidHandler();
        return handler == null ? null : handler.swallowingDiscarded();
    }

    /**
     * The docked Null's slots, refusing the items its filter discards. Hoppers, pipes and the dock's own Pull faces throw
     * those away at once, but a Null Controller first offers them to every linked Null that may store them.
     */
    public IItemHandler getStoringItemHandler() {
        return storingItemHandler;
    }

    /** Whether the docked Null's filter destroys this item when automation puts it in. */
    public boolean discards(ItemStack stack) {
        DeepNullInventory inventory = stack.isEmpty() ? null : automationInventory();
        return inventory != null && inventory.discardsItem(stack);
    }

    /** Whether the docked DampNull's filter destroys this fluid when automation puts it in. */
    public boolean discards(FluidStack stack) {
        DeepNullInventory inventory = stack.isEmpty() ? null : createInventory();
        return inventory != null && inventory.discardsFluid(stack);
    }

    /** The docked Null's tanks, refusing the fluids its filter discards, as {@link #getStoringItemHandler()} does for items. */
    public @Nullable IFluidHandler getStoringFluidHandler() {
        return storingFluidHandler();
    }

    private @Nullable DeepNullFluidHandler storingFluidHandler() {
        DeepNullInventory inventory = createInventory();
        if (inventory == null || !inventory.supportsFluidStorage()) {
            return null;
        }
        return new DeepNullFluidHandler(this::createInventory, this::getStoredDeepNull, () -> true);
    }

    public @Nullable IEnergyStorage getEnergyStorage(@Nullable Direction side) {
        DeepNullInventory inventory = createInventory();
        if (inventory == null || !inventory.hasEnergyUpgrade()) {
            return null;
        }
        if (side == null) {
            // A side-less lookup (some energy mods) takes no energy in while any side pushes or pulls: a battery
            // that sends to its neighbours (a Powah cell) would hand every bit straight back.
            return new DeepNullEnergyStorage(this::createInventory, () -> true, () -> !isAutoExportEnabled());
        }
        if (!getSideMode(side).isOpen()) {
            return null;
        }
        // Pushing faces take no energy in, so a battery the dock pushes into can't hand it straight back.
        return new DeepNullEnergyStorage(this::createInventory, () -> true, () -> getSideMode(side).allowsEnergyIn());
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
        int clamped = Mth.clamp(limit, MIN_TRANSFER_LIMIT, MAX_TRANSFER_LIMIT);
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
        int clamped = Mth.clamp(limit, MIN_FLUID_TRANSFER_LIMIT, MAX_FLUID_TRANSFER_LIMIT);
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

        if (automating) {
            if (fluidOnly) {
                dock.moveFluids(level, pos);
                dock.pullChemicals(level, pos);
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
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (hasDockedNull()) {
            tag.put(STORED_DANK_TAG, storedDeepNull.saveOptional(registries));
        }
        if (!generatorBuffer.isEmpty()) {
            tag.put(GENERATOR_BUFFER_TAG, generatorBuffer.saveOptional(registries));
        }
        tag.putInt(SIDES_TAG, packSideModes());
        tag.putInt(TOP_TAG, topDirection.get3DDataValue());
        tag.putInt(LIMIT_TAG, transferLimit);
        tag.putInt(FLUID_LIMIT_TAG, fluidTransferLimit);
        if (controllerPos != null) {
            tag.putLong(CONTROLLER_TAG, controllerPos.asLong());
            if (controllerDimension != null) {
                tag.putString(CONTROLLER_DIMENSION_TAG, controllerDimension.location().toString());
            }
        }
        if (owner != null) {
            tag.putUUID(OWNER_TAG, owner);
        }
        tag.putInt(ACCESS_TAG, access.ordinal());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(STORED_DANK_TAG, Tag.TAG_COMPOUND)) {
            storedDeepNull = ItemStack.parseOptional(registries, tag.getCompound(STORED_DANK_TAG));
        } else {
            storedDeepNull = ItemStack.EMPTY;
        }
        if (tag.contains(GENERATOR_BUFFER_TAG, Tag.TAG_COMPOUND)) {
            generatorBuffer = ItemStack.parseOptional(registries, tag.getCompound(GENERATOR_BUFFER_TAG));
        } else {
            generatorBuffer = ItemStack.EMPTY;
        }
        if (tag.contains(SIDES_TAG, Tag.TAG_INT)) {
            int sides = tag.getInt(SIDES_TAG);
            for (int i = 0; i < sideModes.length; i++) {
                sideModes[i] = DockSideMode.byId((sides >> (i * 3)) & 7);
            }
        } else {
            // Docks saved before side modes: Auto-Export on pushed out of every side, off left them all Neutral.
            java.util.Arrays.fill(sideModes, tag.getBoolean(AUTO_EXPORT_TAG) ? DockSideMode.PUSH : DockSideMode.NEUTRAL);
        }
        Direction top = tag.contains(TOP_TAG, Tag.TAG_INT) ? Direction.from3DDataValue(tag.getInt(TOP_TAG)) : Direction.NORTH;
        topDirection = top.getAxis().isHorizontal() ? top : Direction.NORTH;
        transferLimit = tag.contains(LIMIT_TAG, Tag.TAG_INT)
                ? Mth.clamp(tag.getInt(LIMIT_TAG), MIN_TRANSFER_LIMIT, MAX_TRANSFER_LIMIT) : MAX_TRANSFER_LIMIT;
        fluidTransferLimit = tag.contains(FLUID_LIMIT_TAG, Tag.TAG_INT)
                ? Mth.clamp(tag.getInt(FLUID_LIMIT_TAG), MIN_FLUID_TRANSFER_LIMIT, MAX_FLUID_TRANSFER_LIMIT) : MAX_FLUID_TRANSFER_LIMIT;
        controllerPos = tag.contains(CONTROLLER_TAG, Tag.TAG_LONG) ? BlockPos.of(tag.getLong(CONTROLLER_TAG)) : null;
        ResourceLocation dimension = tag.contains(CONTROLLER_DIMENSION_TAG, Tag.TAG_STRING)
                ? ResourceLocation.tryParse(tag.getString(CONTROLLER_DIMENSION_TAG)) : null;
        controllerDimension = dimension == null ? null : ResourceKey.create(Registries.DIMENSION, dimension);
        owner = tag.hasUUID(OWNER_TAG) ? tag.getUUID(OWNER_TAG) : null;
        access = DockAccess.byId(tag.getInt(ACCESS_TAG));
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel serverLevel) {
            DockRegistry.add(serverLevel, worldPosition);
        }
    }

    /** The Null Controller this dock is linked to (its position in {@link #getControllerLink()}'s dimension), or null. */
    public @Nullable BlockPos getControllerPos() {
        return controllerPos;
    }

    /** The linked controller with its dimension, or null when the dock is not linked. */
    public @Nullable GlobalPos getControllerLink() {
        if (controllerPos == null) {
            return null;
        }
        ResourceKey<Level> dimension = controllerDimension != null ? controllerDimension : level != null ? level.dimension() : Level.OVERWORLD;
        return GlobalPos.of(dimension, controllerPos);
    }

    public boolean isLinkedTo(GlobalPos controller) {
        return controller.equals(getControllerLink());
    }

    public void setControllerLink(@Nullable GlobalPos link) {
        controllerPos = link == null ? null : link.pos().immutable();
        controllerDimension = link == null || (level != null && link.dimension().equals(level.dimension())) ? null : link.dimension();
        setChangedAndSync(false);
    }

    /** Same-dimension link, kept for callers that only know a position. */
    public void setControllerPos(@Nullable BlockPos pos) {
        setControllerLink(pos == null ? null : GlobalPos.of(level != null ? level.dimension() : Level.OVERWORLD, pos));
    }

    public @Nullable UUID getOwner() {
        return owner;
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        updateEnderShare();
        setChangedAndSync(false);
    }

    public DockAccess getAccess() {
        return access;
    }

    public void setAccess(DockAccess access) {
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
        return allows(player.getUUID()) || access == DockAccess.TEAM && player.level().isClientSide();
    }

    /**
     * Tells a refused player why, and sends the dock again two ticks later. Their client may have taken the Null out
     * or broken the dock already, and Minecraft only puts a wrongly broken block back at the end of the tick.
     */
    public void refuse(net.minecraft.world.entity.player.Player player) {
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            serverPlayer.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.deepnullreforged.dock.no_access"), true);
            resendTicks = 2;
        }
    }

    /**
     * Whether a Null Controller owned by {@code controllerOwner} may list and use this dock. Docks with no owner
     * (placed before 5.0.0) are open to every Controller.
     */
    public boolean allowsController(@Nullable UUID controllerOwner) {
        return allows(controllerOwner);
    }

    private boolean allows(@Nullable UUID user) {
        return access.allows(owner, user);
    }

    /** Tells the docked Null's Ender channel who this dock is shared with, so cards linked here follow Dock Access. */
    public void updateEnderShare() {
        EnderChannels channels = level == null || level.isClientSide ? null : EnderChannels.get();
        if (channels != null) {
            channels.dockChanged(net.minecraft.core.GlobalPos.of(level.dimension(), worldPosition.immutable()), owner, access,
                    DeepNullInventory.enderLinkOf(storedDeepNull));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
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
            energyTargets = new BlockCapabilityCache[sides * 2];
            for (Direction direction : Direction.values()) {
                energyTargets[direction.ordinal()] = BlockCapabilityCache.create(
                        Capabilities.EnergyStorage.BLOCK, serverLevel, pos.relative(direction), direction.getOpposite());
                energyTargets[sides + direction.ordinal()] = BlockCapabilityCache.create(
                        Capabilities.EnergyStorage.BLOCK, serverLevel, pos.relative(direction), null);
            }
        }
        List<IEnergyStorage> targets = new ArrayList<>(6);
        for (Direction direction : Direction.values()) {
            if (!getSideMode(direction).pushes()) {
                continue;
            }
            @SuppressWarnings("unchecked")
            IEnergyStorage target = ((BlockCapabilityCache<IEnergyStorage, Direction>) energyTargets[direction.ordinal()]).getCapability();
            if (target == null) {
                @SuppressWarnings("unchecked")
                IEnergyStorage sideless = ((BlockCapabilityCache<IEnergyStorage, Direction>) energyTargets[sides + direction.ordinal()]).getCapability();
                target = sideless;
            }
            if (target != null && !(level.getBlockEntity(pos.relative(direction)) instanceof DeepNullDockBlockEntity)) {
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
            IItemHandler target = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.relative(direction), direction.getOpposite());
            if (target == null) {
                target = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.relative(direction), null);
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

    private static boolean hasGeneratorUpgrade(DeepNullInventory inventory) {
        return inventory.hasStoneGeneratorUpgrade() || inventory.hasObsidianGeneratorUpgrade();
    }

    /**
     * Push faces for items: pushes the docked Null's stored items into the inventories on Push and Push/Pull faces,
     * up to the Transfer Rate per face. It takes through the dock's own automation view, so each slot's extraction
     * setting (Keep 1 and the rest) holds. Other docks are skipped so two docks never pass items back and forth.
     *
     * @return the items moved
     */
    public int pushItems(Level level, BlockPos pos) {
        int moved = 0;
        for (Direction direction : Direction.values()) {
            if (!getSideMode(direction).pushes() || level.getBlockEntity(pos.relative(direction)) instanceof DeepNullDockBlockEntity) {
                continue;
            }
            IItemHandler target = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.relative(direction), direction.getOpposite());
            if (target == null) {
                continue;
            }
            int budget = transferLimit;
            for (int slot = 0; slot < automationHandler.getSlots() && budget > 0; slot++) {
                ItemStack available = automationHandler.extractItem(slot, budget, true);
                if (available.isEmpty()) {
                    continue;
                }
                ItemStack left = ItemHandlerHelper.insertItemStacked(target, available, true);
                int accepted = available.getCount() - left.getCount();
                if (accepted <= 0) {
                    continue;
                }
                ItemStack taken = automationHandler.extractItem(slot, accepted, false);
                ItemStack refused = ItemHandlerHelper.insertItemStacked(target, taken, false);
                if (!refused.isEmpty()) {
                    // The target changed its mind between simulate and insert: put the rest back, whatever the filter
                    // says about it now.
                    automationInventory().insertReturnedCraftingStack(refused, false);
                }
                int sent = taken.getCount() - refused.getCount();
                budget -= sent;
                moved += sent;
            }
        }
        return moved;
    }

    /**
     * Pull faces for items: pulls items from the inventories on Pull and Push/Pull faces into the docked Null, up to the
     * Transfer Rate per face. Items go in the way any automation insert does, so filters, Fuzzy and matching slots all
     * apply. Items the filter discards are pulled and destroyed. Other docks are skipped.
     *
     * @return the items moved
     */
    public int pullItems(Level level, BlockPos pos) {
        DeepNullInventory inventory = automationInventory();
        if (inventory == null || inventory.isFluidOnly()) {
            return 0;
        }
        int moved = 0;
        for (Direction direction : Direction.values()) {
            if (!getSideMode(direction).pulls() || level.getBlockEntity(pos.relative(direction)) instanceof DeepNullDockBlockEntity) {
                continue;
            }
            IItemHandler source = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.relative(direction), direction.getOpposite());
            if (source == null) {
                continue;
            }
            int budget = transferLimit;
            for (int slot = 0; slot < source.getSlots() && budget > 0; slot++) {
                ItemStack available = source.extractItem(slot, budget, true);
                if (available.isEmpty()) {
                    continue;
                }
                ItemStack left = insertPulled(inventory, available.copy(), true);
                int accepted = available.getCount() - left.getCount();
                if (accepted <= 0) {
                    continue;
                }
                ItemStack taken = source.extractItem(slot, accepted, false);
                ItemStack refused = insertPulled(inventory, taken, false);
                if (!refused.isEmpty()) {
                    returnPulled(level, pos, inventory, source, slot, refused);
                }
                int got = taken.getCount() - refused.getCount();
                budget -= got;
                moved += got;
            }
        }
        return moved;
    }

    /** What the Null doesn't take of a pulled stack. What its filter discards is taken and destroyed. */
    private static ItemStack insertPulled(DeepNullInventory inventory, ItemStack stack, boolean simulate) {
        return inventory.discardsItem(stack) ? ItemStack.EMPTY : inventory.insertForAutomation(stack, simulate);
    }

    /**
     * The source handed over something other than it promised, and the Null has no place for it: put it back, or keep it
     * in the Null whatever the filter says, or drop it.
     */
    private static void returnPulled(Level level, BlockPos pos, DeepNullInventory inventory, IItemHandler source, int slot, ItemStack refused) {
        ItemStack left = ItemHandlerHelper.insertItemStacked(source, source.insertItem(slot, refused.copy(), false), false);
        left = inventory.insertReturnedCraftingStack(left, false);
        if (!left.isEmpty()) {
            net.minecraft.world.Containers.dropItemStack(level, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, left);
        }
    }

    /**
     * Pull and Push faces for a docked DampNull: pulls fluid from tanks on Pull faces and pushes it into tanks on Push
     * faces, up to the fluid Transfer Rate per face. Fluids the filter discards are pulled and destroyed. Other docks are skipped.
     *
     * @return the millibuckets moved
     */
    public int moveFluids(Level level, BlockPos pos) {
        DeepNullFluidHandler storing = storingFluidHandler();
        if (storing == null) {
            return 0;
        }
        IFluidHandler own = storing.swallowingDiscarded();
        int moved = 0;
        for (Direction direction : Direction.values()) {
            DockSideMode mode = getSideMode(direction);
            if ((!mode.pulls() && !mode.pushes()) || level.getBlockEntity(pos.relative(direction)) instanceof DeepNullDockBlockEntity) {
                continue;
            }
            IFluidHandler other = level.getCapability(Capabilities.FluidHandler.BLOCK, pos.relative(direction), direction.getOpposite());
            if (other == null) {
                continue;
            }
            if (mode.pulls()) {
                moved += FluidUtil.tryFluidTransfer(own, other, fluidTransferLimit, true).getAmount();
            }
            if (mode.pushes()) {
                moved += FluidUtil.tryFluidTransfer(other, own, fluidTransferLimit, true).getAmount();
            }
        }
        return moved;
    }

    /**
     * Pull faces for the Mekanism chemicals of a docked DampNull with the Chemical Upgrade, up to the fluid Transfer Rate
     * per face. Chemicals the filter discards are pulled and destroyed. Other docks are skipped.
     *
     * @return the millibuckets moved
     */
    public long pullChemicals(Level level, BlockPos pos) {
        if (!net.neoforged.fml.ModList.get().isLoaded("mekanism")) {
            return 0L;
        }
        DeepNullInventory inventory = createInventory();
        if (inventory == null || !inventory.supportsChemicalStorage()) {
            return 0L;
        }
        long moved = 0L;
        for (Direction direction : Direction.values()) {
            if (getSideMode(direction).pulls() && !(level.getBlockEntity(pos.relative(direction)) instanceof DeepNullDockBlockEntity)) {
                moved += dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismTransferCompat.pullIntoDock(
                        this, level, pos.relative(direction), direction.getOpposite(), fluidTransferLimit);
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
        IEnergyStorage own = null;
        int received = 0;
        for (Direction direction : Direction.values()) {
            if (!getSideMode(direction).pullsEnergy() || level.getBlockEntity(pos.relative(direction)) instanceof DeepNullDockBlockEntity) {
                continue;
            }
            IEnergyStorage source = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos.relative(direction), direction.getOpposite());
            if (source == null) {
                source = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos.relative(direction), null);
            }
            if (source == null || !source.canExtract()) {
                continue;
            }
            if (own == null) {
                own = new DeepNullEnergyStorage(this::createInventory);
            }
            int room = own.receiveEnergy(cachedEnergyRate, true);
            if (room <= 0) {
                break;
            }
            int offered = Math.min(room, source.extractEnergy(room, true));
            if (offered <= 0) {
                continue;
            }
            received += own.receiveEnergy(source.extractEnergy(offered, false), false);
        }
        return received;
    }

    public record DockState(ItemStack storedDeepNull, ItemStack generatorBuffer) {
    }

    private static final class DockAutomationHandler implements IItemHandlerModifiable {
        private final DeepNullDockBlockEntity dock;
        /** Whether items on the filter's Discarded list or above a slot's void limit are taken and destroyed, or refused. */
        private final boolean discards;

        private DockAutomationHandler(DeepNullDockBlockEntity dock, boolean discards) {
            this.dock = dock;
            this.discards = discards;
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
            if (discards && inventory.discardsItem(stack)) {
                return ItemStack.EMPTY;
            }
            if (inventory.hasVoidLimitFor(stack)) {
                if (discards) {
                    return inventory.insertForAutomationVoiding(stack, simulate);
                }
                // This asks every slot at once. Asked again for the next slot, a simulated insert would count the same room twice.
                return slot == 0 ? inventory.insertForAutomation(stack, simulate) : stack;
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
