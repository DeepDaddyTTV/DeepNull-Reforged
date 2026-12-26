package dev.deepdaddyttv.deepnullreforged.controller;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The Null Controller's state: owner and access, the linked docks (members) with their settings, its upgrades, and
 * the last scan. It stores no items; its item and fluid handlers fan out over the members' own dock handlers.
 */
public class NullControllerBlockEntity extends BlockEntity {
    public static final int RANGE_SLOT = 0;
    /** Holds an Ender card whose channel's items can be taken out from the controller screen. */
    public static final int CARD_SLOT = 1;
    private static final String DATA_TAG = "Controller";
    // Members saved before cross-dimension links carry no dimension: they are in the controller's own.
    private static final ResourceKey<Level> OWN_DIMENSION = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(dev.deepdaddyttv.deepnullreforged.DeepNullReforged.MODID, "own_dimension"));

    public enum AccessMode { PRIVATE, MEMBERS, PUBLIC }

    /** A linked dock. Priority: higher goes first. */
    public static final class Member {
        private final GlobalPos dock;
        private String name;
        private int priority;
        private boolean mayExtract;

        Member(GlobalPos dock, String name, int priority, boolean mayExtract) {
            this.dock = GlobalPos.of(dock.dimension(), dock.pos().immutable());
            this.name = name;
            this.priority = priority;
            this.mayExtract = mayExtract;
        }

        public GlobalPos dock() { return dock; }
        public BlockPos pos() { return dock.pos(); }
        public String name() { return name; }
        public int priority() { return priority; }
        public boolean mayExtract() { return mayExtract; }
    }

    public enum LinkResult { LINKED, NOT_A_DOCK, OUT_OF_RANGE, LINKED_ELSEWHERE, ALREADY_LINKED, FULL, NO_ACCESS }

    private @Nullable UUID owner;
    private AccessMode accessMode = AccessMode.PRIVATE;
    private boolean showOutline;
    private final Set<UUID> accessList = new HashSet<>();
    private final List<Member> members = new ArrayList<>();
    private final List<GlobalPos> lastScan = new ArrayList<>();
    /** The scan result isn't saved, so the first screen opening after a load scans again (DeepPC ccf7529). */
    private boolean scannedSinceLoad;
    private final ItemStackHandler upgrades = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return acceptsUpgrade(slot, stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            invalidateParts();
            setChanged();
            if (slot == RANGE_SLOT && level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
    };

    private long partsTick = Long.MIN_VALUE;
    private List<SharedDock> sharedDocks = List.of();
    private List<ControllerItemHandler.Part> itemParts = List.of();
    private List<ControllerFluidHandler.Part> fluidParts = List.of();
    private final ControllerItemHandler itemHandler = new ControllerItemHandler(() -> { refreshParts(); return itemParts; });
    private final ControllerFluidHandler fluidHandler = new ControllerFluidHandler(() -> { refreshParts(); return fluidParts; });
    private List<ControllerEnergyHandler.Part> energyParts = List.of();
    private final ControllerEnergyHandler energyHandler = new ControllerEnergyHandler(() -> { refreshParts(); return energyParts; });

    public NullControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NULL_CONTROLLER.get(), pos, state);
    }

    /** The range slot takes a Range upgrade or the Controller Ender upgrade; the card slot takes a linked Ender card. */
    public static boolean acceptsUpgrade(int slot, ItemStack stack) {
        if (slot == RANGE_SLOT) {
            return stack.getItem() instanceof ControllerUpgradeItem && !DisabledItems.isDisabled(stack);
        }
        return stack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem
                && dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem.getChannel(stack) != null;
    }

    public GlobalPos globalPos() {
        return GlobalPos.of(level != null ? level.dimension() : Level.OVERWORLD, worldPosition);
    }

    /** A position in this controller's own dimension. */
    public GlobalPos here(BlockPos pos) {
        return GlobalPos.of(level != null ? level.dimension() : Level.OVERWORLD, pos);
    }

    /** The level a dock lives in: any loaded dimension on the server, only this one on the client. */
    public @Nullable Level levelOf(GlobalPos pos) {
        if (level == null) {
            return null;
        }
        if (pos.dimension().equals(level.dimension())) {
            return level;
        }
        MinecraftServer server = level.getServer();
        return server == null ? null : server.getLevel(pos.dimension());
    }

    /** The dock at {@code pos} if its chunk is loaded. */
    public @Nullable DeepNullDockBlockEntity dockAt(GlobalPos pos) {
        Level dockLevel = levelOf(pos);
        if (dockLevel == null || !dockLevel.isLoaded(pos.pos())) {
            return null;
        }
        return dockLevel.getBlockEntity(pos.pos()) instanceof DeepNullDockBlockEntity dock ? dock : null;
    }

    // ---- owner and access ----

    public @Nullable UUID getOwner() { return owner; }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        setChanged();
    }

    public AccessMode getAccessMode() { return accessMode; }

    /** Whether the range outline stays on without holding a Controller or a Range upgrade (the box button). */
    public boolean showsOutline() { return showOutline; }

    public void setShowOutline(boolean show) {
        if (showOutline != show) {
            showOutline = show;
            syncToClients();
        }
    }

    public void setAccessMode(AccessMode mode) {
        accessMode = mode;
        setChanged();
    }

    public Set<UUID> getAccessList() { return Set.copyOf(accessList); }

    public void grantAccess(UUID player) { if (accessList.add(player)) setChanged(); }

    public void revokeAccess(UUID player) { if (accessList.remove(player)) setChanged(); }

    /** Whether this player may use the controller. Operators are checked by the caller. */
    public boolean canUse(UUID player) {
        return switch (accessMode) {
            case PUBLIC -> true;
            case MEMBERS -> player.equals(owner) || accessList.contains(player)
                    || (owner != null && dev.deepdaddyttv.deepnullreforged.integration.ftbteams.FtbTeamsCompat.sameTeam(owner, player));
            case PRIVATE -> owner == null || player.equals(owner);
        };
    }

    /** Whether the dock's own access setting lets this controller list and use it. */
    public boolean dockAllows(DeepNullDockBlockEntity dock) {
        return dock.allowsController(owner);
    }

    /**
     * Whether a player standing by the controller at {@code controllerPos} can still reach the linked dock at
     * {@code dockPos} through it: near the controller, allowed to use it, and the dock still linked, in range and
     * allowing this controller.
     */
    public static boolean reaches(net.minecraft.world.entity.player.Player player, BlockPos controllerPos, GlobalPos dockPos) {
        Level level = player.level();
        if (!(level.getBlockEntity(controllerPos) instanceof NullControllerBlockEntity controller)
                || player.distanceToSqr(controllerPos.getCenter()) > 64.0D
                || !controller.canUse(player.getUUID())
                || controller.member(dockPos).isEmpty()
                || !controller.inRange(dockPos)) {
            return false;
        }
        DeepNullDockBlockEntity dock = controller.dockAt(dockPos);
        return dock != null && dock.isLinkedTo(controller.globalPos()) && controller.dockAllows(dock);
    }

    // ---- range and upgrades ----

    public ItemStackHandler getUpgrades() { return upgrades; }

    /** True with the Controller Ender upgrade in the range slot: no range limit, every dimension. */
    public boolean isUnlimited() {
        ItemStack range = upgrades.getStackInSlot(RANGE_SLOT);
        return range.getItem() instanceof ControllerUpgradeItem upgrade && !upgrade.isRange() && !DisabledItems.isDisabled(range);
    }

    /** The range in blocks; meaningless when {@link #isUnlimited()}. */
    public int getRange() {
        ItemStack range = upgrades.getStackInSlot(RANGE_SLOT);
        int tier = range.getItem() instanceof ControllerUpgradeItem upgrade && upgrade.isRange() && !DisabledItems.isDisabled(range) ? upgrade.rangeTier() : -1;
        return DeepNullConfig.controllerRange(tier);
    }

    public boolean inRange(BlockPos pos) {
        return inRange(here(pos));
    }

    public boolean inRange(GlobalPos pos) {
        if (isUnlimited()) {
            return true;
        }
        if (level == null || !pos.dimension().equals(level.dimension())) {
            return false;
        }
        int range = getRange();
        BlockPos at = pos.pos();
        return Math.abs(at.getX() - worldPosition.getX()) <= range
                && Math.abs(at.getY() - worldPosition.getY()) <= range
                && Math.abs(at.getZ() - worldPosition.getZ()) <= range;
    }

    // ---- scan and membership ----

    /**
     * Finds every dock in range that lets this controller see it. A ranged controller walks the block entities of
     * the loaded chunks its range covers; an unlimited one reads the server's dock list. Runs on placement and on
     * Rescan, never every tick. Nothing joins until the player links it.
     */
    public List<GlobalPos> scan() {
        scannedSinceLoad = true;
        lastScan.clear();
        if (level == null) {
            return List.of();
        }
        if (isUnlimited() && level instanceof ServerLevel serverLevel) {
            DockRegistry registry = DockRegistry.get(serverLevel);
            for (GlobalPos pos : registry.all()) {
                Level dockLevel = levelOf(pos);
                if (dockLevel == null || !dockLevel.isLoaded(pos.pos())) {
                    continue;
                }
                if (dockLevel.getBlockEntity(pos.pos()) instanceof DeepNullDockBlockEntity dock) {
                    if (dockAllows(dock)) {
                        lastScan.add(pos);
                    }
                } else {
                    registry.forget(pos);
                }
            }
        } else {
            int range = getRange();
            int minChunkX = (worldPosition.getX() - range) >> 4;
            int maxChunkX = (worldPosition.getX() + range) >> 4;
            int minChunkZ = (worldPosition.getZ() - range) >> 4;
            int maxChunkZ = (worldPosition.getZ() + range) >> 4;
            for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
                for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                    if (!level.hasChunk(chunkX, chunkZ)) {
                        continue;
                    }
                    LevelChunk chunk = level.getChunk(chunkX, chunkZ);
                    for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                        if (blockEntity instanceof DeepNullDockBlockEntity dock && inRange(blockEntity.getBlockPos()) && dockAllows(dock)) {
                            lastScan.add(here(blockEntity.getBlockPos().immutable()));
                        }
                    }
                }
            }
        }
        GlobalPos self = globalPos();
        lastScan.sort(Comparator.comparing((GlobalPos pos) -> !pos.dimension().equals(self.dimension()))
                .thenComparing(pos -> pos.dimension().location().toString())
                .thenComparingDouble(pos -> pos.pos().distSqr(worldPosition)));
        return List.copyOf(lastScan);
    }

    public List<GlobalPos> getLastScan() { return List.copyOf(lastScan); }

    /** Scans once if nothing has since this controller was loaded, so the list isn't empty after a reload. */
    public void scanIfStale() {
        if (!scannedSinceLoad) {
            scan();
        }
    }

    public List<Member> getMembers() { return List.copyOf(members); }

    public Optional<Member> member(GlobalPos dock) {
        return members.stream().filter(member -> member.dock.equals(dock)).findFirst();
    }

    public Optional<Member> member(BlockPos dock) {
        return member(here(dock));
    }

    public LinkResult link(BlockPos dockPos) {
        return link(here(dockPos));
    }

    public LinkResult link(GlobalPos dockPos) {
        DeepNullDockBlockEntity dock = dockAt(dockPos);
        if (dock == null) {
            return LinkResult.NOT_A_DOCK;
        }
        if (member(dockPos).isPresent()) {
            return LinkResult.ALREADY_LINKED;
        }
        if (!inRange(dockPos)) {
            return LinkResult.OUT_OF_RANGE;
        }
        if (!dockAllows(dock)) {
            return LinkResult.NO_ACCESS;
        }
        GlobalPos linkedTo = dock.getControllerLink();
        if (!freeToLink(dock, dockPos)) {
            return LinkResult.LINKED_ELSEWHERE;
        }
        if (members.size() >= DeepNullConfig.controllerMemberCap()) {
            return LinkResult.FULL;
        }
        if (linkedTo != null && !linkedTo.equals(globalPos()) && levelOf(linkedTo) instanceof Level otherLevel
                && otherLevel.isLoaded(linkedTo.pos()) && otherLevel.getBlockEntity(linkedTo.pos()) instanceof NullControllerBlockEntity other) {
            other.unlink(dockPos);
        }
        members.add(new Member(dockPos, "", 0, true));
        dock.setControllerLink(globalPos());
        invalidateParts();
        syncToClients();
        return LinkResult.LINKED;
    }

    /** Whether no other controller holds this dock. */
    public boolean freeToLink(DeepNullDockBlockEntity dock, GlobalPos dockPos) {
        GlobalPos linkedTo = dock.getControllerLink();
        return linkedTo == null || linkedTo.equals(globalPos()) || !stillClaims(linkedTo, dockPos);
    }

    /**
     * Whether the controller at {@code controllerPos} still lists {@code dockPos} and may use it. A dead link, or one
     * whose owner left the dock owner's team, can be taken over.
     */
    private boolean stillClaims(GlobalPos controllerPos, GlobalPos dockPos) {
        Level controllerLevel = levelOf(controllerPos);
        if (controllerLevel == null || !controllerLevel.isLoaded(controllerPos.pos())) {
            return true; // can't tell; don't steal from an unloaded controller
        }
        return controllerLevel.getBlockEntity(controllerPos.pos()) instanceof NullControllerBlockEntity other
                && other.member(dockPos).isPresent() && dockAt(dockPos) instanceof DeepNullDockBlockEntity dock && other.dockAllows(dock);
    }

    public boolean unlink(BlockPos dockPos) {
        return unlink(here(dockPos));
    }

    public boolean unlink(GlobalPos dockPos) {
        boolean removed = members.removeIf(member -> member.dock.equals(dockPos));
        if (removed) {
            DeepNullDockBlockEntity dock = dockAt(dockPos);
            if (dock != null && dock.isLinkedTo(globalPos())) {
                dock.setControllerLink(null);
            }
            invalidateParts();
            syncToClients();
        }
        return removed;
    }

    public void setPriority(BlockPos dock, int priority) { setPriority(here(dock), priority); }

    public void setPriority(GlobalPos dock, int priority) {
        member(dock).ifPresent(member -> { member.priority = priority; invalidateParts(); setChanged(); });
    }

    public void setMayExtract(BlockPos dock, boolean mayExtract) { setMayExtract(here(dock), mayExtract); }

    public void setMayExtract(GlobalPos dock, boolean mayExtract) {
        member(dock).ifPresent(member -> { member.mayExtract = mayExtract; invalidateParts(); setChanged(); });
    }

    public void rename(BlockPos dock, String name) { rename(here(dock), name); }

    public void rename(GlobalPos dock, String name) {
        member(dock).ifPresent(member -> { member.name = name.length() > 32 ? name.substring(0, 32) : name; setChanged(); });
    }

    /** Where a member stands right now. */
    public enum MemberState { ACTIVE, UNLOADED, OUT_OF_RANGE, EMPTY, LINK_LOST, DUPLICATE_CHANNEL, NO_ACCESS }

    /**
     * Renames the Null in a dock this controller lists (linked, or found by the last scan and allowed to list it):
     * its item name, as an anvil would. A blank name clears it. The row's own label is cleared so the Null's name shows.
     */
    public boolean renameNull(GlobalPos dockPos, String name) {
        DeepNullDockBlockEntity dock = dockAt(dockPos);
        if (dock == null || !dockAllows(dock) || (member(dockPos).isEmpty() && !lastScan.contains(dockPos))) {
            return false;
        }
        ItemStack stored = dock.getStoredDeepNull();
        if (stored.isEmpty()) {
            return false;
        }
        String clean = name.length() > 50 ? name.substring(0, 50) : name;
        if (clean.isBlank()) {
            stored.remove(net.minecraft.core.component.DataComponents.CUSTOM_NAME);
        } else {
            stored.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(clean));
        }
        dock.markStoredDeepNullChanged();
        if (member(dockPos).isPresent()) {
            rename(dockPos, "");
        }
        return true;
    }

    public MemberState stateOf(Member member) {
        Level dockLevel = levelOf(member.dock);
        if (dockLevel == null || !dockLevel.isLoaded(member.dock.pos())) {
            return MemberState.UNLOADED;
        }
        if (!(dockLevel.getBlockEntity(member.dock.pos()) instanceof DeepNullDockBlockEntity dock) || !dock.isLinkedTo(globalPos())) {
            return MemberState.LINK_LOST;
        }
        if (!inRange(member.dock)) {
            return MemberState.OUT_OF_RANGE;
        }
        if (!dockAllows(dock)) {
            return MemberState.NO_ACCESS;
        }
        return dock.hasDockedNull() ? MemberState.ACTIVE : MemberState.EMPTY;
    }

    /**
     * Members that take part in I/O, highest priority first and then nearest first, with each Ender channel counted
     * once so two docks on one channel never double up.
     */
    public List<DeepNullDockBlockEntity> activeDocks() {
        List<Member> ordered = new ArrayList<>(members);
        GlobalPos self = globalPos();
        ordered.sort(Comparator.comparingInt((Member member) -> -member.priority)
                .thenComparing(member -> !member.dock.dimension().equals(self.dimension()))
                .thenComparingDouble(member -> member.dock.pos().distSqr(worldPosition)));
        List<DeepNullDockBlockEntity> docks = new ArrayList<>();
        Set<UUID> channels = new HashSet<>();
        for (Member member : ordered) {
            if (stateOf(member) != MemberState.ACTIVE) {
                continue;
            }
            DeepNullDockBlockEntity dock = dockAt(member.dock);
            if (dock == null) {
                continue;
            }
            DeepNullInventory inventory = dock.createInventory();
            UUID channel = inventory == null ? null : inventory.getEnderChannelId();
            if (channel != null && !channels.add(channel)) {
                continue;
            }
            docks.add(dock);
        }
        return docks;
    }

    private void invalidateParts() {
        partsTick = Long.MIN_VALUE;
    }

    private void refreshParts() {
        long now = level == null ? 0 : level.getGameTime();
        if (partsTick == now) {
            return;
        }
        partsTick = now;
        List<SharedDock> shared = new ArrayList<>();
        List<ControllerItemHandler.Part> items = new ArrayList<>();
        List<ControllerFluidHandler.Part> fluids = new ArrayList<>();
        List<ControllerEnergyHandler.Part> energy = new ArrayList<>();
        for (DeepNullDockBlockEntity dock : activeDocks()) {
            if (!dock.hasStoredDeepNull()) {
                continue; // an add-on's Null has no storage to share
            }
            boolean mayExtract = member(GlobalPos.of(dock.getLevel().dimension(), dock.getBlockPos())).map(Member::mayExtract).orElse(false);
            shared.add(new SharedDock(dock, mayExtract));
            items.add(new ControllerItemHandler.Part(dock.getStoringItemHandler(), mayExtract, dock::discards));
            net.neoforged.neoforge.fluids.capability.IFluidHandler fluid = dock.getStoringFluidHandler();
            if (fluid != null) {
                fluids.add(new ControllerFluidHandler.Part(fluid, mayExtract, dock::discards));
            }
            var dockEnergy = dock.getEnergyStorage(null);
            if (dockEnergy != null) {
                energy.add(new ControllerEnergyHandler.Part(dockEnergy, mayExtract));
            }
        }
        sharedDocks = shared;
        itemParts = items;
        fluidParts = fluids;
        energyParts = energy;
    }

    /** An active member with a DeepNull or DampNull, and whether the controller may take from it. */
    public record SharedDock(DeepNullDockBlockEntity dock, boolean mayExtract) {
    }

    /** The members whose storage the controller shares, in priority order. */
    public List<SharedDock> getSharedDocks() {
        refreshParts();
        return sharedDocks;
    }

    public net.neoforged.neoforge.items.IItemHandler getItemHandler() { return itemHandler; }

    public net.neoforged.neoforge.fluids.capability.IFluidHandler getFluidHandler() { return fluidHandler; }

    public net.neoforged.neoforge.energy.IEnergyStorage getEnergyHandler() { return energyHandler; }

    // ---- client sync (the range outline draws the range and the linked docks) ----

    private void syncToClients() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    // ---- saving ----

    @Override
    protected void saveAdditional(CompoundTag output, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(output, registries);
        CompoundTag data = new CompoundTag();
        if (owner != null) {
            data.putString("Owner", owner.toString());
        }
        data.putString("Access", accessMode.name());
        if (showOutline) {
            data.putBoolean("ShowOutline", true);
        }
        ListTag access = new ListTag();
        for (UUID id : accessList) {
            CompoundTag entry = new CompoundTag();
            entry.putString("Id", id.toString());
            access.add(entry);
        }
        data.put("AccessList", access);
        ListTag list = new ListTag();
        for (Member member : members) {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Dock", member.dock.pos().asLong());
            entry.putString("Dimension", member.dock.dimension().location().toString());
            entry.putString("Name", member.name);
            entry.putInt("Priority", member.priority);
            entry.putBoolean("MayExtract", member.mayExtract);
            list.add(entry);
        }
        data.put("Members", list);
        output.put(DATA_TAG, data);
        output.put("Upgrades", upgrades.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag input, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(input, registries);
        CompoundTag data = input.getCompound(DATA_TAG);
        owner = parseUuid(data.getString("Owner"));
        showOutline = data.getBoolean("ShowOutline");
        AccessMode mode;
        try {
            mode = AccessMode.valueOf(data.getString("Access"));
        } catch (IllegalArgumentException e) {
            mode = AccessMode.PRIVATE;
        }
        accessMode = mode;
        accessList.clear();
        for (Tag tag : data.getList("AccessList", Tag.TAG_COMPOUND)) {
            if (tag instanceof CompoundTag entry) {
                UUID id = parseUuid(entry.getString("Id"));
                if (id != null) {
                    accessList.add(id);
                }
            }
        }
        members.clear();
        for (Tag tag : data.getList("Members", Tag.TAG_COMPOUND)) {
            if (tag instanceof CompoundTag entry) {
                ResourceLocation id = entry.contains("Dimension") ? ResourceLocation.tryParse(entry.getString("Dimension")) : null;
                ResourceKey<Level> dimension = id == null ? null : ResourceKey.create(Registries.DIMENSION, id);
                members.add(new Member(GlobalPos.of(dimension != null ? dimension : OWN_DIMENSION, BlockPos.of(entry.getLong("Dock"))),
                        entry.getString("Name"),
                        entry.getInt("Priority"), !entry.contains("MayExtract") || entry.getBoolean("MayExtract")));
            }
        }
        upgrades.deserializeNBT(registries, input.getCompound("Upgrades"));
        // Before the card slot, the second slot held the Controller Ender upgrade: move it to the range slot.
        ItemStack second = upgrades.getStackInSlot(CARD_SLOT);
        if (second.getItem() instanceof ControllerUpgradeItem && upgrades.getStackInSlot(RANGE_SLOT).isEmpty()) {
            upgrades.setStackInSlot(RANGE_SLOT, second);
            upgrades.setStackInSlot(CARD_SLOT, ItemStack.EMPTY);
        }
        invalidateParts();
    }

    @Override
    public void setLevel(Level newLevel) {
        super.setLevel(newLevel);
        for (int i = 0; i < members.size(); i++) {
            Member member = members.get(i);
            if (member.dock.dimension().equals(OWN_DIMENSION)) {
                members.set(i, new Member(GlobalPos.of(newLevel.dimension(), member.dock.pos()), member.name, member.priority, member.mayExtract));
            }
        }
    }

    /** Breaking the controller hands its docks back: each linked dock forgets it. */
    /** Called by the block when the controller is broken or replaced. */
    public void onBroken() {
        if (level == null) {
            return;
        }
        GlobalPos self = globalPos();
        for (Member member : List.copyOf(members)) {
            DeepNullDockBlockEntity dock = dockAt(member.dock);
            if (dock != null && dock.isLinkedTo(self)) {
                dock.setControllerLink(null);
            }
        }
        // Upgrades stay inside the dropped controller (loot table copies minecraft:container).
    }

    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        List<ItemStack> stacks = new ArrayList<>();
        for (int slot = 0; slot < upgrades.getSlots(); slot++) {
            stacks.add(upgrades.getStackInSlot(slot).copy());
        }
        if (stacks.stream().anyMatch(stack -> !stack.isEmpty())) {
            components.set(net.minecraft.core.component.DataComponents.CONTAINER,
                    net.minecraft.world.item.component.ItemContainerContents.fromItems(stacks));
        }
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput components) {
        super.applyImplicitComponents(components);
        var contents = components.get(net.minecraft.core.component.DataComponents.CONTAINER);
        if (contents == null) {
            return;
        }
        net.minecraft.core.NonNullList<ItemStack> stacks = net.minecraft.core.NonNullList.withSize(upgrades.getSlots(), ItemStack.EMPTY);
        contents.copyInto(stacks);
        for (int slot = 0; slot < stacks.size(); slot++) {
            if (acceptsUpgrade(slot, stacks.get(slot))) {
                upgrades.setStackInSlot(slot, stacks.get(slot).copyWithCount(1));
            }
        }
    }


    private static @org.jetbrains.annotations.Nullable UUID parseUuid(String value) {
        if (value == null || value.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
