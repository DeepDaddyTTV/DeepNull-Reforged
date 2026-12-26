package dev.deepdaddyttv.deepnullreforged.menu;

import dev.deepdaddyttv.deepnullreforged.inventory.NullFilter;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterList;
import dev.deepdaddyttv.deepnullreforged.inventory.FilterEntry;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.NullSlotDomain;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.StoredChemical;
import dev.deepdaddyttv.deepnullreforged.inventory.StoneworksMaterial;
import dev.deepdaddyttv.deepnullreforged.inventory.StoneGeneratorVariant;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferDirectionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode;
import dev.deepdaddyttv.deepnullreforged.capability.DeepNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModMenus;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidType;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidUtil;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.capability.IFluidHandlerItem;
import dev.deepdaddyttv.deepnullreforged.compat.items.SlotItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;

public class DeepNullMenu extends AbstractContainerMenu {

    public enum SourceType {
        ITEM,
        DOCK
    }

    public enum ViewMode {
        MAIN,
        UPGRADES,
        FILTER,
        AUTO_SMELT_FILTER,
        FLUID
    }

    public record OpenData(
            int sourceTypeId,
            int viewModeId,
            int tierId,
            int inventorySlot,
            BlockPos dockPos,
            int syncedUpgradeMask,
            int syncedEnergyStored,
            boolean syncedChargingEnabled,
            ItemStack expectedItem,
            @Nullable BlockPos controllerPos,
            int glassOverride
    ) {
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenData> STREAM_CODEC = StreamCodec.of(
                OpenData::encode,
                OpenData::decode
        );

        public static OpenData forItem(DeepNullTier tier, ViewMode viewMode, int inventorySlot, int upgradeMask, int energyStored, boolean chargingEnabled, BlockPos dockPos, ItemStack expectedItem, int glassOverride) {
            return new OpenData(SourceType.ITEM.ordinal(), viewMode.ordinal(), tier.ordinalId(), inventorySlot, dockPos, upgradeMask, energyStored, chargingEnabled, expectedItem, null, glassOverride);
        }

        public static OpenData forDock(DeepNullTier tier, ViewMode viewMode, BlockPos dockPos, int upgradeMask, int energyStored, boolean chargingEnabled, ItemStack expectedItem, @Nullable BlockPos controllerPos, int glassOverride) {
            return new OpenData(SourceType.DOCK.ordinal(), viewMode.ordinal(), tier.ordinalId(), -1, dockPos, upgradeMask, energyStored, chargingEnabled, expectedItem, controllerPos, glassOverride);
        }

        public SourceType sourceType() {
            int clamped = Math.max(0, Math.min(sourceTypeId, SourceType.values().length - 1));
            return SourceType.values()[clamped];
        }

        public ViewMode viewMode() {
            int clamped = Math.max(0, Math.min(viewModeId, ViewMode.values().length - 1));
            return ViewMode.values()[clamped];
        }

        public DeepNullTier tier() {
            return DeepNullTier.byId(tierId);
        }

        private static void encode(RegistryFriendlyByteBuf buffer, OpenData data) {
            ByteBufCodecs.VAR_INT.encode(buffer, data.sourceTypeId);
            ByteBufCodecs.VAR_INT.encode(buffer, data.viewModeId);
            ByteBufCodecs.VAR_INT.encode(buffer, data.tierId);
            ByteBufCodecs.VAR_INT.encode(buffer, data.inventorySlot);
            BlockPos.STREAM_CODEC.encode(buffer, data.dockPos);
            ByteBufCodecs.VAR_INT.encode(buffer, data.syncedUpgradeMask);
            ByteBufCodecs.VAR_INT.encode(buffer, data.syncedEnergyStored);
            ByteBufCodecs.BOOL.encode(buffer, data.syncedChargingEnabled);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, data.expectedItem);
            ByteBufCodecs.BOOL.encode(buffer, data.controllerPos != null);
            if (data.controllerPos != null) {
                BlockPos.STREAM_CODEC.encode(buffer, data.controllerPos);
            }
            ByteBufCodecs.VAR_INT.encode(buffer, data.glassOverride + 1);
        }

        private static OpenData decode(RegistryFriendlyByteBuf buffer) {
            return new OpenData(
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    BlockPos.STREAM_CODEC.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.VAR_INT.decode(buffer),
                    ByteBufCodecs.BOOL.decode(buffer),
                    ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer),
                    buffer.isReadable() && ByteBufCodecs.BOOL.decode(buffer) ? BlockPos.STREAM_CODEC.decode(buffer) : null,
                    buffer.isReadable() ? ByteBufCodecs.VAR_INT.decode(buffer) - 1 : -1
            );
        }
    }

    private final SourceType sourceType;
    private final ViewMode viewMode;
    private final NullLayout layout;
    private final DeepNullTier tier;
    private final DeepNullInventory dankInventory;
    private final int inventorySlot;
    private final @Nullable BlockPos dockPos;
    /** Set when a docked Null was opened through a Null Controller: the player stands at the controller, not the dock. */
    private @Nullable BlockPos controllerPos;
    // The dock's level on the server; a dock opened through a Null Controller may be in another dimension.
    private net.minecraft.world.level.@Nullable Level dockLevel;
    private final int storageSlotCount;
    private final int upgradeSlotStartIndex;
    private final int upgradeSlotCount;
    private final int playerInventorySlotStartIndex;
    private final List<DeepNullUpgradeType> visibleUpgradeTypes;
    private final SimpleContainer fluidSlotContainer;
    private int syncedUpgradeMask;
    private int syncedEnergyStored;
    private int syncedEnergyCapacity;
    private boolean syncedChargingEnabled;
    private final @Nullable ServerPlayer serverPlayer;
    private List<FluidStack> lastSyncedFluids = List.of();
    private List<StoredChemical> lastSyncedChemicals = List.of();
    private long extractionEditId = Long.MIN_VALUE;
    private long lastExtractionEditId = Long.MIN_VALUE;
    private long lastStorageActionNonce = Long.MIN_VALUE;
    private List<ExtractionSnapshot> extractionSnapshots = List.of();

    public static DeepNullMenu forItem(int containerId, Inventory playerInventory, int inventorySlot, DeepNullTier tier) {
        return forItem(containerId, playerInventory, inventorySlot, tier, ViewMode.MAIN);
    }

    public static DeepNullMenu forItem(int containerId, Inventory playerInventory, int inventorySlot, DeepNullTier tier, ViewMode viewMode) {
        ItemStack stack = playerInventory.getItem(inventorySlot);
        DeepNullInventory inventory = new DeepNullInventory(tier, stack, playerInventory.player.level().registryAccess(), null);
        return new DeepNullMenu(
                containerId,
                playerInventory,
                SourceType.ITEM,
                viewMode,
                tier,
                inventory,
                inventorySlot,
                null,
                upgradeMask(inventory),
                inventory.getEnergyStored(),
                inventory.isChargingEnabled(), ItemStack.EMPTY
        );
    }

    public static DeepNullMenu forDock(int containerId, Inventory playerInventory, DeepNullDockBlockEntity dock) {
        return forDock(containerId, playerInventory, dock, ViewMode.MAIN);
    }

    public static DeepNullMenu forDock(int containerId, Inventory playerInventory, DeepNullDockBlockEntity dock, ViewMode viewMode) {
        DeepNullInventory inventory = dock.createInventory();
        DeepNullMenu menu = new DeepNullMenu(
                containerId,
                playerInventory,
                SourceType.DOCK,
                viewMode,
                dock.getTier(),
                inventory == null ? DeepNullInventory.client(dock.getTier()) : inventory,
                -1,
                dock.getBlockPos(),
                inventory == null ? 0 : upgradeMask(inventory),
                inventory == null ? 0 : inventory.getEnergyStored(),
                inventory != null && inventory.isChargingEnabled(), ItemStack.EMPTY
        );
        menu.dockLevel = dock.getLevel();
        return menu;
    }

    public DeepNullMenu(int containerId, Inventory playerInventory, OpenData openData) {
        this(
                containerId,
                playerInventory,
                openData.sourceType(),
                openData.viewMode(),
                openData.tier(),
                null,
                openData.inventorySlot(),
                openData.dockPos(),
                openData.syncedUpgradeMask(),
                openData.syncedEnergyStored(),
                openData.syncedChargingEnabled(), openData.expectedItem(),
                NullLayout.client()
        );
        this.controllerPos = openData.controllerPos();
        this.syncedGlassOverride = openData.glassOverride();
    }

    private static final int NO_SYNCED_GLASS = Integer.MIN_VALUE;
    /** The Null's Style glass colour as the server saw it when the menu opened (-1 = default glass). */
    private int syncedGlassOverride = NO_SYNCED_GLASS;

    /** The Null's Style glass colour, or -1 when it keeps its default glass; themed screens tint their accents with it. */
    public int getGlassOverride() {
        if (syncedGlassOverride != NO_SYNCED_GLASS) {
            return syncedGlassOverride;
        }
        return dankInventory == null ? -1 : dankInventory.getGlassOverride();
    }

    private DeepNullMenu(
            int containerId,
            Inventory playerInventory,
            SourceType sourceType,
            ViewMode viewMode,
            DeepNullTier tier,
            @Nullable DeepNullInventory inventory,
            int inventorySlot,
            @Nullable BlockPos dockPos,
            int syncedUpgradeMask,
            int syncedEnergyStored,
            boolean syncedChargingEnabled, ItemStack expectedItem
    ) {
        this(containerId, playerInventory, sourceType, viewMode, tier, inventory, inventorySlot, dockPos, syncedUpgradeMask,
                syncedEnergyStored, syncedChargingEnabled, expectedItem, NullLayout.LEGACY);
    }

    private DeepNullMenu(
            int containerId,
            Inventory playerInventory,
            SourceType sourceType,
            ViewMode viewMode,
            DeepNullTier tier,
            @Nullable DeepNullInventory inventory,
            int inventorySlot,
            @Nullable BlockPos dockPos,
            int syncedUpgradeMask,
            int syncedEnergyStored,
            boolean syncedChargingEnabled, ItemStack expectedItem,
            NullLayout layout
    ) {
        super(ModMenus.DEEP_NULL_MENU.get(), containerId);
        this.layout = layout;
        this.sourceType = sourceType;
        this.viewMode = viewMode;
        this.tier = tier;
        this.inventorySlot = inventorySlot;
        // Only a dock menu has a dock; a held Null is sent the player's position, which must not count.
        this.dockPos = sourceType == SourceType.DOCK ? dockPos : null;
        this.dankInventory = inventory == null
                ? resolveClientInventory(playerInventory, sourceType, tier, inventorySlot, dockPos, expectedItem)
                : inventory;
        this.visibleUpgradeTypes = resolveVisibleUpgradeTypes();
        this.fluidSlotContainer = new SimpleContainer(tier.slotCount());
        this.syncedUpgradeMask = syncedUpgradeMask;
        this.syncedEnergyStored = syncedEnergyStored;
        this.syncedChargingEnabled = syncedChargingEnabled;
        this.serverPlayer = playerInventory.player instanceof ServerPlayer player ? player : null;

        this.storageSlotCount = addDeepNullSlots();
        this.upgradeSlotStartIndex = slots.size();
        this.upgradeSlotCount = addUpgradeSlots();
        this.playerInventorySlotStartIndex = slots.size();
        addPlayerInventorySlots(playerInventory, viewModeRows());

        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return DeepNullMenu.this.dankInventory.getSelectedSlot();
            }

            @Override
            public void set(int value) {
                DeepNullMenu.this.dankInventory.setSelectedSlot(value);
            }
        });
        // Container data travels as 16-bit shorts and upgrade bits reach past 15, so the mask goes in two halves.
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return upgradeMask(DeepNullMenu.this.dankInventory) & 0xFFFF;
            }

            @Override
            public void set(int value) {
                DeepNullMenu.this.syncedUpgradeMask = (DeepNullMenu.this.syncedUpgradeMask & 0xFFFF0000) | (value & 0xFFFF);
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return upgradeMask(DeepNullMenu.this.dankInventory) >>> 16;
            }

            @Override
            public void set(int value) {
                DeepNullMenu.this.syncedUpgradeMask = (DeepNullMenu.this.syncedUpgradeMask & 0xFFFF) | ((value & 0xFFFF) << 16);
            }
        });
        // Container data is sent as 16-bit shorts, so stored energy goes in two halves; one slot would wrap past 32,767 FE.
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return DeepNullMenu.this.dankInventory.getEnergyStored() & 0xFFFF;
            }

            @Override
            public void set(int value) {
                DeepNullMenu.this.syncedEnergyStored = (DeepNullMenu.this.syncedEnergyStored & 0xFFFF0000) | (value & 0xFFFF);
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return DeepNullMenu.this.dankInventory.getEnergyStored() >>> 16;
            }

            @Override
            public void set(int value) {
                DeepNullMenu.this.syncedEnergyStored = (DeepNullMenu.this.syncedEnergyStored & 0xFFFF) | ((value & 0xFFFF) << 16);
            }
        });
        // Capacity is synced too: the client's copy of the Null can lag behind its upgrades, which left the bar empty.
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return DeepNullMenu.this.dankInventory.getEnergyCapacity() & 0xFFFF;
            }

            @Override
            public void set(int value) {
                DeepNullMenu.this.syncedEnergyCapacity = (DeepNullMenu.this.syncedEnergyCapacity & 0xFFFF0000) | (value & 0xFFFF);
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return DeepNullMenu.this.dankInventory.getEnergyCapacity() >>> 16;
            }

            @Override
            public void set(int value) {
                DeepNullMenu.this.syncedEnergyCapacity = (DeepNullMenu.this.syncedEnergyCapacity & 0xFFFF) | ((value & 0xFFFF) << 16);
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return DeepNullMenu.this.dankInventory.isChargingEnabled() ? 1 : 0;
            }

            @Override
            public void set(int value) {
                DeepNullMenu.this.syncedChargingEnabled = value != 0;
            }
        });
        // Losing or regaining access changes no item in the menu, so the client's copy of the Null wouldn't notice.
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return DeepNullMenu.this.dankInventory.isEnderCutOff() ? 1 : 0;
            }

            @Override
            public void set(int value) {
                DeepNullMenu.this.dankInventory.setSyncedEnderCutOff(value != 0);
            }
        });
    }

    public DeepNullTier getTier() {
        return tier;
    }

    public ViewMode getViewMode() {
        return viewMode;
    }

    public SourceType getSourceType() {
        return sourceType;
    }

    public DeepNullInventory getDankInventory() {
        return dankInventory;
    }

    public int getInventorySlot() {
        return inventorySlot;
    }

    public @Nullable BlockPos getControllerPos() {
        return controllerPos;
    }

    /** Marks this dock menu as opened through the controller at {@code pos}. */
    public DeepNullMenu viaController(@Nullable BlockPos pos) {
        this.controllerPos = pos == null ? null : pos.immutable();
        return this;
    }

    public @Nullable BlockPos getDockPos() {
        return dockPos;
    }

    /** The open dock on the server side, looked up in the dock's own dimension. */
    public @Nullable DeepNullDockBlockEntity getDock(Player player) {
        if (dockPos == null) {
            return null;
        }
        net.minecraft.world.level.Level at = dockLevel != null ? dockLevel : player.level();
        return at.isLoaded(dockPos) && at.getBlockEntity(dockPos) instanceof DeepNullDockBlockEntity dock ? dock : null;
    }

    public int getStorageSlotCount() {
        return storageSlotCount;
    }

    public int getUpgradeSlotStartIndex() {
        return upgradeSlotStartIndex;
    }

    public int getUpgradeSlotCount() {
        return upgradeSlotCount;
    }

    public DeepNullUpgradeType getUpgradeTypeAt(int visibleIndex) {
        return visibleUpgradeTypes.get(visibleIndex);
    }

    public int getPlayerInventorySlotStartIndex() {
        return playerInventorySlotStartIndex;
    }

    public int getPlayerSlotCount() {
        return 36;
    }

    public boolean hasCurrentSourceIdentity() {
        if (serverPlayer == null) {
            return true;
        }
        if (sourceType == SourceType.ITEM) {
            return inventorySlot >= 0
                    && inventorySlot < serverPlayer.getInventory().getContainerSize()
                    && serverPlayer.getInventory().getItem(inventorySlot) == dankInventory.backingStack();
        }
        return getDock(serverPlayer) instanceof DeepNullDockBlockEntity dock
                && dock.getStoredDeepNull() == dankInventory.backingStack();
    }

    public boolean hasUpgrade(DeepNullUpgradeType type) {
        if (dankInventory.hasUpgrade(type)) {
            return true;
        }
        return !type.usesSharedSlot() && (syncedUpgradeMask & (1 << type.slot())) != 0;
    }

    public boolean hasEnergyUpgrade() {
        return dankInventory.hasEnergyUpgrade() || (syncedUpgradeMask & (1 << DeepNullUpgradeType.ENERGY.slot())) != 0;
    }

    public boolean supportsUpgrade(DeepNullUpgradeType type) {
        return dankInventory.supportsUpgrade(type);
    }

    public NullFilter getFilter() {
        return dankInventory.getFilter();
    }

    public boolean setFilterEntry(FilterList list, int slot, FilterEntry entry) {
        return dankInventory.setFilterEntry(list, slot, entry);
    }

    public boolean setFilterOthersAllowed(boolean allowed) {
        if (!dankInventory.supportsFiltering()) {
            return false;
        }
        dankInventory.setFilterOthersAllowed(allowed);
        return true;
    }

    /** What an item stands for in this Null's filter: itself on a DeepNull, the fluid it holds on a DampNull. */
    public FilterEntry filterEntryFor(ItemStack stack) {
        if (stack.isEmpty()) {
            return FilterEntry.EMPTY;
        }
        if (!dankInventory.isFluidOnly()) {
            FilterEntry entry = FilterEntry.of(stack);
            return getFilter().accepts(entry) ? entry : FilterEntry.EMPTY;
        }
        return FilterEntry.of(FluidUtil.getFluidContained(stack.copyWithCount(1)).orElse(FluidStack.EMPTY));
    }

    public DeepNullFilterMode getAutoSmeltFilterMode() {
        return dankInventory.getAutoSmeltFilterMode();
    }

    public boolean setAutoSmeltFilterMode(DeepNullFilterMode mode) {
        if (!dankInventory.supportsAutoSmeltFiltering()) {
            return false;
        }
        dankInventory.setAutoSmeltFilterMode(mode);
        return true;
    }

    public ItemStack getAutoSmeltFilterStack(int slot) {
        return dankInventory.getAutoSmeltFilterStack(slot);
    }

    public boolean setAutoSmeltFilterStack(int slot, ItemStack stack) {
        if (!dankInventory.supportsAutoSmeltFiltering()) {
            return false;
        }
        dankInventory.setAutoSmeltFilterStack(slot, stack);
        return true;
    }

    public boolean selectStorageSlot(int slot) {
        if (!isStorageSlot(slot)) {
            return false;
        }
        dankInventory.setSelectedSlot(slot);
        return true;
    }

    public boolean selectStorageSlot(NullSlotDomain domain, int slot) {
        if (domain == null || !isStorageSlot(slot)) {
            return false;
        }
        boolean selectable = switch (domain) {
            case ITEM_STORAGE -> !isFluidStorageView() && !dankInventory.getStackInSlot(slot).isEmpty();
            case FLUID_STORAGE -> isFluidStorageView()
                    && (!dankInventory.getFluidInSlot(slot).isEmpty() || !dankInventory.getChemicalInSlot(slot).isEmpty());
        };
        return selectable && selectStorageSlot(slot);
    }

    public boolean cycleExtractionMode(int slot, boolean forward) {
        if (!isStorageSlot(slot) || dankInventory.getStackInSlot(slot).isEmpty()) {
            return false;
        }
        dankInventory.cycleExtractionMode(slot, forward);
        return true;
    }

    public boolean setCustomExtractionMinimum(int slot, int amount) {
        return setCustomExtractionMinimum(slot, amount, false);
    }

    public boolean setCustomExtractionMinimum(int slot, int amount, boolean applyAll) {
        if (applyAll) {
            return dankInventory.setCustomExtractionMinimumAllOccupied(amount);
        }
        if (!isStorageSlot(slot) || dankInventory.getStackInSlot(slot).isEmpty()) {
            return false;
        }
        var currentMode = dankInventory.getExtractionMode(slot);
        int currentMinimum = dankInventory.getExtractionMinimum(slot);
        dankInventory.setCustomExtractionMinimum(slot, amount);
        return currentMode != dankInventory.getExtractionMode(slot)
                || currentMinimum != dankInventory.getExtractionMinimum(slot);
    }

    public boolean beginExtractionEdit(long editId, int slot, boolean applyAll) {
        if (editId <= lastExtractionEditId
                || !hasCurrentSourceIdentity()
                || viewMode != ViewMode.MAIN
                || dankInventory.isFluidOnly()
                || !isStorageSlot(slot)
                || dankInventory.getStackInSlot(slot).isEmpty()) {
            return false;
        }

        ArrayList<ExtractionSnapshot> snapshots = new ArrayList<>();
        for (int target = 0; target < dankInventory.getSlots(); target++) {
            ItemStack stack = dankInventory.getStackInSlot(target);
            if (stack.isEmpty() || (!applyAll && target != slot)) {
                continue;
            }
            snapshots.add(new ExtractionSnapshot(
                    target,
                    stack.copyWithCount(1),
                    dankInventory.getExtractionMode(target),
                    dankInventory.getCustomExtractionAmount(target)
            ));
        }
        if (snapshots.isEmpty()) {
            return false;
        }
        extractionEditId = editId;
        lastExtractionEditId = editId;
        extractionSnapshots = List.copyOf(snapshots);
        return true;
    }

    public boolean acceptStorageActionNonce(long nonce) {
        if (nonce <= lastStorageActionNonce) {
            return false;
        }
        lastStorageActionNonce = nonce;
        return true;
    }

    public boolean setExtractionEdit(long editId, ItemExtractionMode mode, int customAmount) {
        if (!hasExtractionEdit(editId) || mode == null) {
            return false;
        }
        if (!isExtractionSourceValid()) {
            invalidateExtractionEdit();
            return false;
        }
        for (ExtractionSnapshot snapshot : extractionSnapshots) {
            dankInventory.setExtractionSetting(snapshot.slot(), mode, customAmount);
        }
        return true;
    }

    /** Sets the void limit of the slots the open edit covers; 0 turns it off. */
    public boolean setVoidLimitEdit(long editId, int limit) {
        if (!hasExtractionEdit(editId)) {
            return false;
        }
        if (!isExtractionSourceValid()) {
            invalidateExtractionEdit();
            return false;
        }
        for (ExtractionSnapshot snapshot : extractionSnapshots) {
            dankInventory.setVoidLimit(snapshot.slot(), limit);
        }
        return true;
    }

    public boolean undoExtractionEdit(long editId) {
        if (!hasExtractionEdit(editId)) {
            return false;
        }
        if (!isExtractionSourceValid()) {
            invalidateExtractionEdit();
            return false;
        }
        for (ExtractionSnapshot snapshot : extractionSnapshots) {
            dankInventory.setExtractionSetting(snapshot.slot(), snapshot.mode(), snapshot.customAmount());
        }
        return true;
    }

    /** The slots the open extraction edit changes, for syncing their settings back to the client. */
    public List<Integer> extractionEditSlots() {
        return extractionSnapshots.stream().map(ExtractionSnapshot::slot).toList();
    }

    /** Client side: takes the server's extraction settings so the screen and Info tab show what was applied. */
    public void acceptExtractionSettings(List<Integer> slots, List<Integer> modeIds, List<Integer> amounts, List<Integer> voidLimits) {
        for (int i = 0; i < slots.size() && i < modeIds.size() && i < amounts.size() && i < voidLimits.size(); i++) {
            int slot = slots.get(i);
            ItemExtractionMode mode = ItemExtractionMode.byProtocolId(modeIds.get(i));
            if (mode != null && slot >= 0 && slot < dankInventory.getSlots()) {
                dankInventory.setExtractionSetting(slot, mode, amounts.get(i));
                dankInventory.setVoidLimit(slot, voidLimits.get(i));
            }
        }
    }

    public boolean invalidateExtractionEdit(long editId) {
        if (extractionEditId != editId) {
            return false;
        }
        invalidateExtractionEdit();
        return true;
    }

    private boolean hasExtractionEdit(long editId) {
        return extractionEditId == editId && !extractionSnapshots.isEmpty();
    }

    private boolean isExtractionSourceValid() {
        if (!hasCurrentSourceIdentity()) {
            return false;
        }
        for (ExtractionSnapshot snapshot : extractionSnapshots) {
            ItemStack current = dankInventory.getStackInSlot(snapshot.slot());
            if (current.isEmpty() || !ItemStack.isSameItemSameComponents(current, snapshot.identity())) {
                return false;
            }
        }
        return true;
    }

    private void invalidateExtractionEdit() {
        extractionEditId = Long.MIN_VALUE;
        extractionSnapshots = List.of();
    }

    private record ExtractionSnapshot(int slot, ItemStack identity, ItemExtractionMode mode, int customAmount) {
    }

    public boolean cyclePlacementMode(int slot, boolean forward) {
        if (!isStorageSlot(slot) || dankInventory.getStackInSlot(slot).isEmpty()) {
            return false;
        }
        dankInventory.cyclePlacementMode(slot, forward);
        return true;
    }

    public boolean toggleTagMatching(int slot) {
        if (!isStorageSlot(slot) || dankInventory.getStackInSlot(slot).isEmpty() || !dankInventory.supportsTagMatching(slot)) {
            return false;
        }
        dankInventory.toggleTagMatching(slot);
        return true;
    }

    public boolean moveStorageSlot(int fromSlot, int toSlot) {
        if (!isStorageSlot(fromSlot) || !isStorageSlot(toSlot)) {
            return false;
        }
        return dankInventory.moveSlot(fromSlot, toSlot);
    }

    public boolean moveStorageSlot(NullSlotDomain domain, int fromSlot, int toSlot) {
        if (domain == null || !isStorageSlot(fromSlot) || !isStorageSlot(toSlot)) {
            return false;
        }
        return switch (domain) {
            case ITEM_STORAGE -> !isFluidStorageView() && dankInventory.moveSlot(fromSlot, toSlot);
            case FLUID_STORAGE -> isFluidStorageView() && dankInventory.moveTankSlot(fromSlot, toSlot);
        };
    }

    public boolean mergeStorageSlot(NullSlotDomain domain, int fromSlot, int toSlot) {
        if (domain == null || !isStorageSlot(fromSlot) || !isStorageSlot(toSlot)) {
            return false;
        }
        return switch (domain) {
            case ITEM_STORAGE -> !isFluidStorageView() && dankInventory.mergeSlot(fromSlot, toSlot);
            case FLUID_STORAGE -> isFluidStorageView() && dankInventory.mergeTankSlot(fromSlot, toSlot);
        };
    }

    public boolean compactItemStorage() {
        return viewMode == ViewMode.MAIN && !dankInventory.isFluidOnly() && dankInventory.compactItemSlots();
    }

    public boolean clearStorageSlot(NullSlotDomain domain, int slot) {
        if (domain == null || !isStorageSlot(slot)) {
            return false;
        }
        return switch (domain) {
            case ITEM_STORAGE -> {
                if (isFluidStorageView() || dankInventory.getStackInSlot(slot).isEmpty()) {
                    yield false;
                }
                dankInventory.setStackInSlot(slot, ItemStack.EMPTY);
                yield true;
            }
            case FLUID_STORAGE -> isFluidStorageView() && dankInventory.clearFluidSlot(slot);
        };
    }

    public boolean clearFluidSlot(int slot) {
        if (slot < 0 || slot >= dankInventory.getFluidSlotCount()) {
            return false;
        }
        return dankInventory.clearFluidSlot(slot);
    }

    public boolean setLocked(boolean locked) {
        if (!dankInventory.supportsLocking()) {
            return false;
        }
        dankInventory.setLocked(locked);
        return true;
    }

    /** Unlinks the open Null's Ender channel and tells the player where the items went. */
    public boolean unlinkEnderChannel(net.minecraft.world.entity.player.Player player) {
        DeepNullInventory.UnlinkResult result = dankInventory.unlinkChannel(player);
        String key = switch (result) {
            case UNLINKED_TO_ORIGINAL -> "upgrade.ender_upgrade.unlinked_to_original";
            case UNLINKED_HERE -> "upgrade.ender_upgrade.unlinked_here";
            case TANKS_IN_THE_WAY -> "upgrade.ender_upgrade.unlink_tanks_full";
            case NOT_LINKED -> "upgrade.ender_upgrade.unlink_not_linked";
        };
        player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(key));
        return result == DeepNullInventory.UnlinkResult.UNLINKED_TO_ORIGINAL || result == DeepNullInventory.UnlinkResult.UNLINKED_HERE;
    }

    public boolean setChargingEnabled(boolean chargingEnabled) {
        if (!hasEnergyUpgrade()) {
            return false;
        }
        dankInventory.setChargingEnabled(chargingEnabled);
        return true;
    }

    public boolean setTransferLocked(boolean transferLocked) {
        return setTransferOutputMode(transferLocked ? TransferOutputMode.LOCKED : TransferOutputMode.ALL);
    }

    public boolean setTransferOutputMode(TransferOutputMode transferOutputMode) {
        if (dankInventory.getTransferOutputMode() == transferOutputMode) {
            return false;
        }
        dankInventory.setTransferOutputMode(transferOutputMode);
        return true;
    }

    public boolean setTransferDirectionMode(TransferDirectionMode transferDirectionMode) {
        if (dankInventory.getTransferDirectionMode() == transferDirectionMode) {
            return false;
        }
        dankInventory.setTransferDirectionMode(transferDirectionMode);
        return true;
    }

    public StoneGeneratorVariant getStoneGeneratorVariant() {
        return dankInventory.getStoneGeneratorVariant();
    }

    public boolean setStoneGeneratorVariant(StoneGeneratorVariant variant) {
        if (!dankInventory.hasStoneGeneratorUpgrade()) {
            return false;
        }
        dankInventory.setStoneGeneratorVariant(variant);
        return true;
    }

    public int getStoneworksTargetStacks() {
        return dankInventory.getStoneworksTargetStacks();
    }

    public boolean setStoneworksTargetStacks(int amount) {
        if (!dankInventory.hasStoneworksUpgrade()) {
            return false;
        }
        if (dankInventory.getStoneworksTargetStacks() == amount) {
            return false;
        }
        dankInventory.setStoneworksTargetStacks(amount);
        return true;
    }

    public boolean isStoneworksMonitoring(StoneworksMaterial material) {
        return dankInventory.isStoneworksMonitoring(material);
    }

    /** Changes one slot's Fuzzy settings; needs the Fuzzy upgrade. */
    public boolean setFuzzySettings(int slot, boolean ignoreComponents, String tag) {
        if (dankInventory.isFluidOnly() || !dankInventory.hasFuzzyUpgrade() || slot < 0 || slot >= dankInventory.getSlots()) {
            return false;
        }
        dankInventory.setFuzzySettings(slot, ignoreComponents, tag);
        return true;
    }

    public boolean toggleStoneworksMonitoring(StoneworksMaterial material) {
        if (!dankInventory.hasStoneworksUpgrade()) {
            return false;
        }
        dankInventory.toggleStoneworksMonitoring(material);
        return true;
    }

    public List<StoneworksMaterial> getVisibleStoneworksMaterials() {
        return dankInventory.getVisibleStoneworksMaterials();
    }

    public ItemStack getStoneworksDisplayStack(StoneworksMaterial material) {
        return dankInventory.getStoneworksDisplayStack(material);
    }

    public int getDisplayedEnergyStored() {
        return hasEnergyUpgrade() ? syncedEnergyStored : 0;
    }

    public int getDisplayedEnergyCapacity() {
        if (!hasEnergyUpgrade()) {
            return 0;
        }
        int local = dankInventory.getEnergyCapacity();
        return local > 0 ? local : syncedEnergyCapacity;
    }

    public boolean isChargingEnabledDisplayed() {
        return hasEnergyUpgrade() && syncedChargingEnabled;
    }

    @Override
    public void broadcastChanges() {
        dankInventory.reloadFromBacking();
        super.broadcastChanges();
        syncFluidContentsToClient(false);
    }

    public void syncFluidContentsToClient(boolean force) {
        if (serverPlayer == null || !isFluidStorageView()) {
            return;
        }
        List<FluidStack> fluids = dankInventory.copyFluidStacks();
        List<StoredChemical> chemicals = dankInventory.copyChemicalStacks();
        if (!force && sameFluidContents(lastSyncedFluids, fluids) && sameChemicalContents(lastSyncedChemicals, chemicals)) {
            return;
        }
        lastSyncedFluids = fluids;
        lastSyncedChemicals = chemicals;
        DeepNullPayloads.sendFluidContents(serverPlayer, containerId, fluids, chemicals);
    }

    public void acceptFluidContents(List<FluidStack> fluids, List<StoredChemical> chemicals) {
        dankInventory.replaceFluidContents(fluids, chemicals);
    }

    private static boolean sameFluidContents(List<FluidStack> left, List<FluidStack> right) {
        if (left.size() != right.size()) {
            return false;
        }
        for (int index = 0; index < left.size(); index++) {
            FluidStack leftStack = left.get(index);
            FluidStack rightStack = right.get(index);
            if (leftStack.isEmpty() || rightStack.isEmpty()) {
                if (leftStack.isEmpty() != rightStack.isEmpty()) {
                    return false;
                }
            } else if (leftStack.getAmount() != rightStack.getAmount()
                    || !FluidStack.isSameFluidSameComponents(leftStack, rightStack)) {
                return false;
            }
        }
        return true;
    }

    private static boolean sameChemicalContents(List<StoredChemical> left, List<StoredChemical> right) {
        if (left.size() != right.size()) {
            return false;
        }
        for (int index = 0; index < left.size(); index++) {
            StoredChemical leftStack = left.get(index);
            StoredChemical rightStack = right.get(index);
            if (leftStack.isEmpty() || rightStack.isEmpty()) {
                if (leftStack.isEmpty() != rightStack.isEmpty()) {
                    return false;
                }
            } else if (!leftStack.chemicalId().equals(rightStack.chemicalId())
                    || leftStack.amount() != rightStack.amount()
                    || !leftStack.iconPath().equals(rightStack.iconPath())
                    || leftStack.tint() != rightStack.tint()
                    || !leftStack.translationKey().equals(rightStack.translationKey())
                    || leftStack.gaseous() != rightStack.gaseous()) {
                return false;
            }
        }
        return true;
    }

    public int addGhostAutoSmeltFilterStack(ItemStack stack) {
        if (!dankInventory.supportsAutoSmeltFiltering() || stack.isEmpty()) {
            return -1;
        }
        int filterSlot = firstEmptyAutoSmeltFilterSlot();
        if (filterSlot < 0) {
            return -1;
        }
        dankInventory.setAutoSmeltFilterStack(filterSlot, stack.copyWithCount(1));
        return filterSlot;
    }

    @Override
    public boolean stillValid(Player player) {
        if (!player.isAlive()) {
            return false;
        }

        if (sourceType == SourceType.ITEM) {
            if (inventorySlot < 0 || inventorySlot >= player.getInventory().getContainerSize()) {
                return false;
            }
            return player.getInventory().getItem(inventorySlot).getItem() instanceof DeepNullItem;
        }

        if (dockPos == null) {
            return false;
        }

        if (!(getDock(player) instanceof DeepNullDockBlockEntity dock)) {
            return false;
        }

        if (controllerPos != null) {
            return dock.hasStoredDeepNull()
                    && dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity.reaches(player, controllerPos,
                    net.minecraft.core.GlobalPos.of(dock.getLevel().dimension(), dockPos));
        }
        return player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(dockPos)) <= 64.0D && dock.hasStoredDeepNull()
                && dock.allowsPlayer(player);
    }

    @Override
    public void removed(Player player) {
        invalidateExtractionEdit();
        if (!player.level().isClientSide() && dankInventory != null) {
            dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.audit(player, dankInventory);
        }
        super.removed(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) {
            return ItemStack.EMPTY;
        }

        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        ItemStack stackInSlot = slot.getItem();
        ItemStack original = stackInSlot.copy();
        int storageSlots = getStorageSlotCount();
        int upgradeStart = getUpgradeSlotStartIndex();
        int upgradeEnd = upgradeStart + getUpgradeSlotCount();
        int playerStart = getPlayerInventorySlotStartIndex();
        int playerEnd = playerStart + getPlayerSlotCount();

        if (index < storageSlots) {
            // Every way out of a Null, docked or held, leaves the slot's keep amount.
            ItemStack movable = dankInventory.getExtractableStackInSlot(index);
            if (movable.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack remaining = movable.copy();
            if (!moveItemStackTo(remaining, playerStart, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
            int moved = movable.getCount() - remaining.getCount();
            if (moved <= 0) {
                return ItemStack.EMPTY;
            }
            dankInventory.extractItem(index, moved, false);
            slot.setChanged();
            slot.onTake(player, movable.copyWithCount(moved));
            broadcastChanges();
            return ItemStack.EMPTY;
        }

        if (index >= upgradeStart && index < upgradeEnd) {
            if (!moveItemStackTo(stackInSlot, playerStart, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
            finishQuickMove(player, slot, stackInSlot, original);
            return original;
        }

        if (index < playerStart || index >= playerEnd) {
            return ItemStack.EMPTY;
        }

        if (viewMode == ViewMode.FILTER) {
            // The screen adds the item to its open list itself; the server doesn't know which one that is.
            return ItemStack.EMPTY;
        }

        if (viewMode == ViewMode.AUTO_SMELT_FILTER) {
            if (index >= playerStart && index < playerEnd) {
                int filterSlot = addGhostAutoSmeltFilterStack(stackInSlot);
                if (filterSlot < 0) {
                    return ItemStack.EMPTY;
                }
                broadcastChanges();
                return ItemStack.EMPTY;
            }
            return ItemStack.EMPTY;
        }

        if (moveItemStackTo(stackInSlot, upgradeStart, upgradeEnd, false)) {
            finishQuickMove(player, slot, stackInSlot, original);
            return original;
        }

        if (isFluidStorageView()) {
            FluidDeposit deposit = tryStoreFluidFromContainer(stackInSlot, -1, true);
            if (deposit == null) {
                return ItemStack.EMPTY;
            }
            slot.set(deposit.remaining());
            deposit.returnOverflow(player);
            slot.setChanged();
            slot.onTake(player, original.copyWithCount(1));
            broadcastChanges();
            return original;
        }

        if (viewMode != ViewMode.MAIN && !isFluidStorageView()) {
            return ItemStack.EMPTY;
        }

        ItemStack remaining = dankInventory.insertIntoFirstAvailableSlot(stackInSlot, false);
        if (remaining.getCount() == stackInSlot.getCount()) {
            return ItemStack.EMPTY;
        }

        slot.set(remaining);
        finishQuickMove(player, slot, remaining, original);
        return original;
    }

    private void finishQuickMove(Player player, Slot slot, ItemStack currentStack, ItemStack originalStack) {
        if (currentStack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (currentStack.getCount() != originalStack.getCount()) {
            slot.onTake(player, currentStack);
        }
        broadcastChanges();
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput clickType, Player player) {
        if (clickType == ContainerInput.THROW && isStorageSlot(slotId)) {
            Slot slot = slots.get(slotId);
            if (getCarried().isEmpty() && (button == 0 || button == 1) && slot.mayPickup(player)) {
                ItemStack dropped = slot.remove(button == 0 ? 1 : slot.getItem().getMaxStackSize());
                if (!dropped.isEmpty()) {
                    slot.onTake(player, dropped);
                    player.drop(dropped, true, net.minecraft.util.Prediction.SERVER_ONLY);
                    broadcastChanges();
                }
            }
            return;
        }
        if (clickType == ContainerInput.CLONE || clickType == ContainerInput.PICKUP_ALL) {
            return;
        }
        if (clickType == ContainerInput.SWAP && isStorageSlot(slotId)) {
            if (!isFluidStorageView() && viewMode == ViewMode.MAIN) {
                swapWithHotbar(slotId, button, player);
            }
            return;
        }
        if (clickType == ContainerInput.THROW && isStorageSlot(slotId)) {
            throwSingleStorageStack(slotId, button, player);
            return;
        }
        if (isFluidStorageView() && clickType == ContainerInput.PICKUP && slotId >= 0 && slotId < storageSlotCount) {
            ItemStack carried = getCarried();
            if (!carried.isEmpty()) {
                // Left-click fills the held container from the tank; right-click pours the container into it.
                FluidDeposit result = button == 0
                        ? tryFillContainerFromTank(carried, slotId)
                        : button == 1 ? tryStoreFluidFromContainer(carried, slotId, false) : null;
                if (result != null) {
                    setCarried(result.remaining());
                    result.returnOverflow(player);
                    broadcastChanges();
                }
                return;
            }
        }
        if (!isFluidStorageView()
                && viewMode == ViewMode.MAIN
                && clickType == ContainerInput.PICKUP
                && (button == 0 || button == 1)
                && slotId >= 0
                && slotId < storageSlotCount) {
            ItemStack carried = getCarried();
            if (!carried.isEmpty() && slots.get(slotId) instanceof StorageSlot storageSlot) {
                int requested = button == 1 ? 1 : carried.getCount();
                ItemStack attempted = carried.copyWithCount(requested);
                ItemStack remainder = storageSlot.getItemHandler().insertItem(storageSlot.getSlotIndex(), attempted, false);
                int accepted = requested - remainder.getCount();
                if (accepted > 0) {
                    carried.shrink(accepted);
                    setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
                    storageSlot.setChanged();
                    broadcastChanges();
                    return;
                }
            }
        }
        super.clicked(slotId, button, clickType, player);
    }

    /**
     * Number keys (and the off-hand key) over a storage slot, docked or held. The player gets what the slot can
     * give past its keep amount, and the item they held goes into the Null; if it can't all go in, nothing moves.
     */
    private void swapWithHotbar(int slotId, int button, Player player) {
        Inventory inventory = player.getInventory();
        int playerSlot = button == 40 ? Inventory.SLOT_OFFHAND : button;
        if (playerSlot != Inventory.SLOT_OFFHAND && (playerSlot < 0 || playerSlot >= 9)) {
            return;
        }
        if (sourceType == SourceType.ITEM && playerSlot == inventorySlot) {
            return; // never move the open Null
        }
        ItemStack held = inventory.getItem(playerSlot);
        ItemStack out = dankInventory.getExtractableStackInSlot(slotId);
        if (held.isEmpty()) {
            if (out.isEmpty()) {
                return;
            }
            inventory.setItem(playerSlot, dankInventory.extractItem(slotId, out.getCount(), false));
        } else if (out.isEmpty()) {
            if (!dankInventory.getStackInSlot(slotId).isEmpty()) {
                return;
            }
            ItemStack remainder = dankInventory.insertItem(slotId, held.copy(), false);
            inventory.setItem(playerSlot, remainder);
        } else {
            if (ItemStack.isSameItemSameComponents(held, out)) {
                return;
            }
            if (!dankInventory.insertIntoFirstAvailableSlot(held.copy(), true).isEmpty()) {
                return;
            }
            ItemStack taken = dankInventory.extractItem(slotId, out.getCount(), false);
            dankInventory.insertIntoFirstAvailableSlot(held.copy(), false);
            inventory.setItem(playerSlot, taken);
        }
        broadcastChanges();
    }

    private void throwSingleStorageStack(int slotId, int button, Player player) {
        if (isFluidStorageView() || !getCarried().isEmpty() || button < 0 || button > 1 || !player.canDropItems()) {
            return;
        }

        Slot slot = slots.get(slotId);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return;
        }

        int requested = button == 0 ? 1 : slot.getItem().getMaxStackSize();
        ItemStack thrown = slot.safeTake(requested, requested, player);
        if (thrown.isEmpty()) {
            return;
        }

        player.drop(thrown, true, net.minecraft.util.Prediction.SERVER_ONLY);
        player.handleCreativeModeItemDrop(thrown);
        slot.setChanged();
        broadcastChanges();
    }

    private int addDeepNullSlots() {
        if (!isStorageView()) {
            return 0;
        }
        int leftPadding = storageLeftPadding();
        int topPadding = storageTopPadding();
        int slotCount = isFluidStorageView() ? dankInventory.getFluidSlotCount() : tier.slotCount();
        for (int slotIndex = 0; slotIndex < slotCount; slotIndex++) {
            int row = slotIndex / 9;
            int column = slotIndex % 9;
            if (isFluidStorageView()) {
                addSlot(new FluidStorageSlot(fluidSlotContainer, slotIndex, leftPadding + column * layout.pitch(), topPadding + row * layout.pitch()));
            } else {
                addSlot(new StorageSlot(dankInventory, slotIndex, leftPadding + column * layout.pitch(), topPadding + row * layout.pitch()));
            }
        }
        return slotCount;
    }

    private int addUpgradeSlots() {
        if (viewMode != ViewMode.UPGRADES) {
            return 0;
        }
        int leftPadding = storageLeftPadding();
        for (int visibleIndex = 0; visibleIndex < visibleUpgradeTypes.size(); visibleIndex++) {
            DeepNullUpgradeType type = visibleUpgradeTypes.get(visibleIndex);
            addSlot(new UpgradeSlot(dankInventory, type, leftPadding + (visibleIndex % 9) * layout.pitch(),
                    layout.storageY() + (visibleIndex / 9) * layout.pitch()));
        }
        return visibleUpgradeTypes.size();
    }

    private void addPlayerInventorySlots(Inventory playerInventory, int rows) {
        int leftPadding = playerInventoryLeftPadding();
        int startY = playerInventoryStartY(rows);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                int index = column + row * 9 + 9;
                addSlot(createPlayerSlot(playerInventory, index, leftPadding + column * layout.pitch(), startY + row * layout.pitch()));
            }
        }

        int hotbarY = hotbarY(rows);
        for (int column = 0; column < 9; column++) {
            addSlot(createPlayerSlot(playerInventory, column, leftPadding + column * layout.pitch(), hotbarY));
        }
    }

    private Slot createPlayerSlot(Inventory inventory, int slotIndex, int x, int y) {
        if (sourceType == SourceType.ITEM && slotIndex == inventorySlot) {
            return new LockedPlayerSlot(inventory, slotIndex, x, y);
        }
        return new Slot(inventory, slotIndex, x, y, playerSection(slotIndex));
    }

    static Slot.Section playerSection(int slotIndex) {
        return slotIndex < 9 ? Slot.Section.HOTBAR : Slot.Section.INVENTORY;
    }

    private boolean isStorageSlot(int slot) {
        return slot >= 0 && slot < getStorageSlotCount();
    }

    private boolean isStorageView() {
        return viewMode == ViewMode.MAIN || viewMode == ViewMode.FLUID;
    }

    private boolean isFluidStorageView() {
        return viewMode == ViewMode.FLUID && dankInventory.supportsFluidStorage();
    }

    private boolean usesIntegratedEnergyLayout() {
        return hasEnergyUpgrade()
                && tier.supportsEnergyUpgrade()
                && (viewMode == ViewMode.MAIN
                || viewMode == ViewMode.UPGRADES
                || viewMode == ViewMode.FILTER
                || viewMode == ViewMode.AUTO_SMELT_FILTER);
    }

    private static int upgradeMask(DeepNullInventory inventory) {
        int mask = 0;
        for (DeepNullUpgradeType type : DeepNullUpgradeType.values()) {
            if (inventory.hasUpgrade(type)) {
                mask |= 1 << type.slot();
            }
        }
        return mask;
    }

    /** Upgrade slots wrap after nine, so a Null with more than nine kinds of upgrade gets a second row. */
    public int getUpgradeRows() {
        return Math.max(1, (visibleUpgradeTypes.size() + 8) / 9);
    }

    private List<DeepNullUpgradeType> resolveVisibleUpgradeTypes() {
        if (viewMode != ViewMode.UPGRADES) {
            return List.of();
        }
        return Arrays.stream(DeepNullUpgradeType.values())
                .filter(DeepNullUpgradeType::isUpgradeScreenRepresentative)
                .filter(dankInventory::supportsUpgrade)
                .filter(type -> type != DeepNullUpgradeType.GAS || DeepNullConfig.isChemicalStorageAvailable())
                .toList();
    }

    private int storageLeftPadding() {
        return layout.storageX(usesIntegratedEnergyLayout());
    }

    private int storageTopPadding() {
        return layout.storageY();
    }

    private int playerInventoryLeftPadding() {
        return layout.storageX(usesIntegratedEnergyLayout());
    }

    private int playerInventoryStartY(int rows) {
        return layout.inventoryY(rows);
    }

    private int hotbarY(int rows) {
        return layout.hotbarY(rows);
    }

    /** Where this menu's slots sit; the screen draws its background to match. */
    public NullLayout getLayout() {
        return layout;
    }

    private int firstEmptyAutoSmeltFilterSlot() {
        for (int slot = 0; slot < dankInventory.getFilterSlotCount(); slot++) {
            if (dankInventory.getAutoSmeltFilterStack(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    private record FluidDeposit(ItemStack remaining, ItemStack overflow) {
        void returnOverflow(Player player) {
            if (!overflow.isEmpty() && !player.getInventory().add(overflow) && !player.level().isClientSide()) {
                player.drop(overflow, false, net.minecraft.util.Prediction.SERVER_ONLY);
            }
        }
    }

    private @Nullable FluidDeposit tryStoreFluidFromContainer(ItemStack stack, int preferredSlot, boolean allowFirstEmptyFallback) {
        if (!dankInventory.supportsFluidStorage() || stack.isEmpty()) {
            return null;
        }

        ItemStack working = stack.copyWithCount(1);
        IFluidHandlerItem itemHandler = FluidUtil.getFluidHandler(working).orElse(null);
        FluidStack contained = itemHandler == null
                ? FluidStack.EMPTY
                : FluidUtil.getFluidContained(working).orElseGet(() -> firstFluidIn(itemHandler));
        if (contained.isEmpty()) {
            return null;
        }

        int targetSlot = resolveFluidTargetSlot(contained, preferredSlot, allowFirstEmptyFallback);
        if (targetSlot < 0) {
            return null;
        }

        DeepNullFluidHandler targetHandler = new DeepNullFluidHandler(dankInventory, ItemStack.EMPTY, targetSlot);
        FluidStack transferred = FluidUtil.tryFluidTransfer(targetHandler, itemHandler, contained.getAmount(), true);
        if (transferred.isEmpty()) {
            return null;
        }

        if (dankInventory.getSelectedSlot() != targetSlot) {
            dankInventory.setSelectedSlot(targetSlot);
        }
        ItemStack result = itemHandler.getContainer();
        return stack.getCount() == 1 ? new FluidDeposit(result, ItemStack.EMPTY)
                : new FluidDeposit(stack.copyWithCount(stack.getCount() - 1), result);
    }

    /**
     * Fills one of the held containers from {@code tank}. An empty bucket takes 1000 mB if the tank holds that much of a
     * fluid that has a bucket; any other fluid container takes as much as it can hold. Returns null when nothing moved.
     */
    private @Nullable FluidDeposit tryFillContainerFromTank(ItemStack stack, int tank) {
        if (!dankInventory.supportsFluidStorage() || stack.isEmpty() || tank < 0 || tank >= dankInventory.getFluidSlotCount()) {
            return null;
        }
        FluidStack inTank = dankInventory.getFluidInSlot(tank);
        if (inTank.isEmpty()) {
            return null;
        }
        ItemStack working = stack.copyWithCount(1);
        ItemStack result;
        if (working.is(Items.BUCKET)) {
            ItemStack filledBucket = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValueOrThrow(inTank.getFluid().getBucket()));
            if (filledBucket.isEmpty() || filledBucket.is(Items.BUCKET)) {
                return null;
            }
            FluidStack drained = dankInventory.drainFluid(tank, FluidType.BUCKET_VOLUME, true);
            if (drained.getAmount() != FluidType.BUCKET_VOLUME) {
                return null;
            }
            dankInventory.drainFluid(tank, FluidType.BUCKET_VOLUME, false);
            result = filledBucket;
        } else {
            IFluidHandlerItem itemHandler = FluidUtil.getFluidHandler(working).orElse(null);
            if (itemHandler == null) {
                return null;
            }
            DeepNullFluidHandler source = new DeepNullFluidHandler(dankInventory, ItemStack.EMPTY, tank);
            FluidStack moved = FluidUtil.tryFluidTransfer(itemHandler, source, Integer.MAX_VALUE, true);
            if (moved.isEmpty()) {
                return null;
            }
            result = itemHandler.getContainer();
        }
        if (dankInventory.getSelectedSlot() != tank) {
            dankInventory.setSelectedSlot(tank);
        }
        return stack.getCount() == 1 ? new FluidDeposit(result, ItemStack.EMPTY)
                : new FluidDeposit(stack.copyWithCount(stack.getCount() - 1), result);
    }

    private int resolveFluidTargetSlot(FluidStack contained, int preferredSlot, boolean allowFirstEmptyFallback) {
        if (preferredSlot >= 0 && preferredSlot < dankInventory.getFluidSlotCount()) {
            FluidStack existing = dankInventory.getFluidInSlot(preferredSlot);
            if (!dankInventory.hasChemicalInSlot(preferredSlot) && (existing.isEmpty() || FluidStack.isSameFluidSameComponents(existing, contained))) {
                return preferredSlot;
            }
        }

        int matchingSlot = dankInventory.findMatchingFluidSlot(contained);
        if (matchingSlot >= 0) {
            return matchingSlot;
        }

        if (!allowFirstEmptyFallback) {
            return -1;
        }

        return dankInventory.findFirstEmptyFluidSlot();
    }

    private static FluidStack firstFluidIn(IFluidHandlerItem itemHandler) {
        for (int tank = 0; tank < itemHandler.getTanks(); tank++) {
            FluidStack fluidInTank = itemHandler.getFluidInTank(tank);
            if (!fluidInTank.isEmpty()) {
                return fluidInTank;
            }
        }
        return FluidStack.EMPTY;
    }

    private int viewModeRows() {
        return switch (viewMode) {
            case MAIN -> tier.rows();
            case UPGRADES -> getUpgradeRows();
            case FILTER, AUTO_SMELT_FILTER -> 3;
            case FLUID -> tier.rows();
        };
    }

    private static DeepNullInventory resolveClientInventory(
            Inventory playerInventory,
            SourceType sourceType,
            DeepNullTier tier,
            int inventorySlot,
            @Nullable BlockPos dockPos, ItemStack expectedItem
    ) {
        ItemStack local = ItemStack.EMPTY;
        if (sourceType == SourceType.ITEM && inventorySlot >= 0 && inventorySlot < playerInventory.getContainerSize()) {
            local = playerInventory.getItem(inventorySlot);
        } else if (sourceType == SourceType.DOCK && dockPos != null
                && playerInventory.player.level().getBlockEntity(dockPos) instanceof DeepNullDockBlockEntity dock
                && dock.getStoredDeepNull().is(expectedItem.getItem())) {
            var inventory = dock.createInventory();
            if (inventory != null) return inventory;
        }
        // The menu-open packet can arrive before the held item or dock update.
        return new DeepNullInventory(tier, local.is(expectedItem.getItem()) ? local : expectedItem,
                playerInventory.player.level().registryAccess(), null);
    }

    private static final class LockedPlayerSlot extends Slot {
        private LockedPlayerSlot(Inventory container, int slot, int x, int y) {
            super(container, slot, x, y, playerSection(slot));
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }

    public static class StorageSlot extends SlotItemHandler {
        private StorageSlot(DeepNullInventory itemHandler, int index, int xPosition, int yPosition) {
            super(itemHandler, index, xPosition, yPosition);
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            // Never below what is stored, or vanilla would move the difference onto the cursor.
            return Math.max(((DeepNullInventory) getItemHandler()).getFillLimit(index), getItem().getCount());
        }
    }

    public static final class FluidStorageSlot extends Slot {
        private FluidStorageSlot(SimpleContainer container, int slot, int xPosition, int yPosition) {
            super(container, slot, xPosition, yPosition, Slot.Section.CONTAINER);
        }

        @Override
        public boolean isHighlightable() {
            return false; // The fluid screen highlights the tank window, not the 16x16 item slot.
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }

    public static final class UpgradeSlot extends SlotItemHandler {
        private final DeepNullUpgradeType upgradeType;

        private UpgradeSlot(DeepNullInventory inventory, DeepNullUpgradeType upgradeType, int xPosition, int yPosition) {
            super(inventory.getUpgradeHandler(), upgradeType.slot(), xPosition, yPosition);
            this.upgradeType = upgradeType;
        }

        public DeepNullUpgradeType getUpgradeType() {
            return upgradeType;
        }
    }
}
