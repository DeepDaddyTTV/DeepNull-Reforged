package dev.deepdaddyttv.deepnullreforged.controller;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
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
    public static final int ENDER_SLOT = 1;
    private static final String DATA_TAG = "Controller";

    public enum AccessMode { PRIVATE, MEMBERS, PUBLIC }

    /** A linked dock. Priority: higher goes first. */
    public static final class Member {
        private final BlockPos dock;
        private String name;
        private int priority;
        private boolean mayExtract;

        Member(BlockPos dock, String name, int priority, boolean mayExtract) {
            this.dock = dock.immutable();
            this.name = name;
            this.priority = priority;
            this.mayExtract = mayExtract;
        }

        public BlockPos dock() { return dock; }
        public String name() { return name; }
        public int priority() { return priority; }
        public boolean mayExtract() { return mayExtract; }
    }

    public enum LinkResult { LINKED, NOT_A_DOCK, OUT_OF_RANGE, LINKED_ELSEWHERE, ALREADY_LINKED, FULL }

    private @Nullable UUID owner;
    private AccessMode accessMode = AccessMode.PRIVATE;
    private final Set<UUID> accessList = new HashSet<>();
    private final List<Member> members = new ArrayList<>();
    private final List<BlockPos> lastScan = new ArrayList<>();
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
        }
    };

    private long partsTick = Long.MIN_VALUE;
    private List<ControllerResourceHandler.Part<ItemResource>> itemParts = List.of();
    private List<ControllerResourceHandler.Part<FluidResource>> fluidParts = List.of();
    private final ResourceHandler<ItemResource> itemHandler = new ControllerResourceHandler<>(() -> { refreshParts(); return itemParts; });
    private final ResourceHandler<FluidResource> fluidHandler = new ControllerResourceHandler<>(() -> { refreshParts(); return fluidParts; });
    private List<ControllerEnergyHandler.Part> energyParts = List.of();
    private final ControllerEnergyHandler energyHandler = new ControllerEnergyHandler(() -> { refreshParts(); return energyParts; });

    public NullControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NULL_CONTROLLER.get(), pos, state);
    }

    /** Range upgrades go in the range slot, the Controller Ender upgrade in the other. */
    public static boolean acceptsUpgrade(int slot, ItemStack stack) {
        if (!(stack.getItem() instanceof ControllerUpgradeItem upgrade)) {
            return false;
        }
        return slot == RANGE_SLOT ? upgrade.isRange() : !upgrade.isRange();
    }

    // ---- owner and access ----

    public @Nullable UUID getOwner() { return owner; }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        setChanged();
    }

    public AccessMode getAccessMode() { return accessMode; }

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

    /**
     * Whether a player standing by the controller at {@code controllerPos} can still reach the linked dock at
     * {@code dockPos} through it: near the controller, allowed to use it, and the dock still linked and in range.
     */
    public static boolean reaches(net.minecraft.world.entity.player.Player player, BlockPos controllerPos, BlockPos dockPos) {
        net.minecraft.world.level.Level level = player.level();
        return level.getBlockEntity(controllerPos) instanceof NullControllerBlockEntity controller
                && player.distanceToSqr(controllerPos.getCenter()) <= 64.0D
                && controller.canUse(player.getUUID())
                && controller.member(dockPos).isPresent()
                && controller.inRange(dockPos)
                && level.getBlockEntity(dockPos) instanceof DeepNullDockBlockEntity dock
                && controllerPos.equals(dock.getControllerPos());
    }

    // ---- range and upgrades ----

    public ItemStackHandler getUpgrades() { return upgrades; }

    public int getRange() {
        ItemStack range = upgrades.getStackInSlot(RANGE_SLOT);
        int tier = range.getItem() instanceof ControllerUpgradeItem upgrade && upgrade.isRange() ? upgrade.rangeTier() : -1;
        return DeepNullConfig.controllerRange(tier);
    }

    public boolean inRange(BlockPos pos) {
        int range = getRange();
        return Math.abs(pos.getX() - worldPosition.getX()) <= range
                && Math.abs(pos.getY() - worldPosition.getY()) <= range
                && Math.abs(pos.getZ() - worldPosition.getZ()) <= range;
    }

    // ---- scan and membership ----

    /**
     * Finds every dock in range by walking the block entities of the loaded chunks the range covers. Runs on
     * placement and on Rescan, never every tick. Nothing joins until the player links it.
     */
    public List<BlockPos> scan() {
        lastScan.clear();
        if (level == null) {
            return List.of();
        }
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
                    if (blockEntity instanceof DeepNullDockBlockEntity && inRange(blockEntity.getBlockPos())) {
                        lastScan.add(blockEntity.getBlockPos().immutable());
                    }
                }
            }
        }
        lastScan.sort(Comparator.comparingDouble(pos -> pos.distSqr(worldPosition)));
        return List.copyOf(lastScan);
    }

    public List<BlockPos> getLastScan() { return List.copyOf(lastScan); }

    public List<Member> getMembers() { return List.copyOf(members); }

    public Optional<Member> member(BlockPos dock) {
        return members.stream().filter(member -> member.dock.equals(dock)).findFirst();
    }

    public LinkResult link(BlockPos dockPos) {
        if (level == null || !(level.getBlockEntity(dockPos) instanceof DeepNullDockBlockEntity dock)) {
            return LinkResult.NOT_A_DOCK;
        }
        if (member(dockPos).isPresent()) {
            return LinkResult.ALREADY_LINKED;
        }
        if (!inRange(dockPos)) {
            return LinkResult.OUT_OF_RANGE;
        }
        BlockPos linkedTo = dock.getControllerPos();
        if (linkedTo != null && !linkedTo.equals(worldPosition) && stillClaims(linkedTo, dockPos)) {
            return LinkResult.LINKED_ELSEWHERE;
        }
        if (members.size() >= DeepNullConfig.controllerMemberCap()) {
            return LinkResult.FULL;
        }
        members.add(new Member(dockPos, "", 0, true));
        dock.setControllerPos(worldPosition);
        invalidateParts();
        setChanged();
        return LinkResult.LINKED;
    }

    /** Whether the controller at {@code controllerPos} still lists {@code dockPos}; a dead link can be taken over. */
    private boolean stillClaims(BlockPos controllerPos, BlockPos dockPos) {
        if (level == null || !level.isLoaded(controllerPos)) {
            return true; // can't tell; don't steal from an unloaded controller
        }
        return level.getBlockEntity(controllerPos) instanceof NullControllerBlockEntity other && other.member(dockPos).isPresent();
    }

    public boolean unlink(BlockPos dockPos) {
        boolean removed = members.removeIf(member -> member.dock.equals(dockPos));
        if (removed) {
            if (level != null && level.isLoaded(dockPos) && level.getBlockEntity(dockPos) instanceof DeepNullDockBlockEntity dock
                    && worldPosition.equals(dock.getControllerPos())) {
                dock.setControllerPos(null);
            }
            invalidateParts();
            setChanged();
        }
        return removed;
    }

    public void setPriority(BlockPos dock, int priority) {
        member(dock).ifPresent(member -> { member.priority = priority; invalidateParts(); setChanged(); });
    }

    public void setMayExtract(BlockPos dock, boolean mayExtract) {
        member(dock).ifPresent(member -> { member.mayExtract = mayExtract; invalidateParts(); setChanged(); });
    }

    public void rename(BlockPos dock, String name) {
        member(dock).ifPresent(member -> { member.name = name.length() > 32 ? name.substring(0, 32) : name; setChanged(); });
    }

    /** Where a member stands right now. */
    public enum MemberState { ACTIVE, UNLOADED, OUT_OF_RANGE, EMPTY, LINK_LOST, DUPLICATE_CHANNEL }

    public MemberState stateOf(Member member) {
        if (level == null || !level.isLoaded(member.dock)) {
            return MemberState.UNLOADED;
        }
        if (!(level.getBlockEntity(member.dock) instanceof DeepNullDockBlockEntity dock) || !worldPosition.equals(dock.getControllerPos())) {
            return MemberState.LINK_LOST;
        }
        if (!inRange(member.dock)) {
            return MemberState.OUT_OF_RANGE;
        }
        return dock.hasStoredDeepNull() ? MemberState.ACTIVE : MemberState.EMPTY;
    }

    /**
     * Members that take part in I/O, highest priority first and then nearest first, with each Ender channel counted
     * once so two docks on one channel never double up.
     */
    public List<DeepNullDockBlockEntity> activeDocks() {
        List<Member> ordered = new ArrayList<>(members);
        ordered.sort(Comparator.comparingInt((Member member) -> -member.priority)
                .thenComparingDouble(member -> member.dock.distSqr(worldPosition)));
        List<DeepNullDockBlockEntity> docks = new ArrayList<>();
        Set<UUID> channels = new HashSet<>();
        for (Member member : ordered) {
            if (stateOf(member) != MemberState.ACTIVE) {
                continue;
            }
            DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) level.getBlockEntity(member.dock);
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
        List<ControllerResourceHandler.Part<ItemResource>> items = new ArrayList<>();
        List<ControllerResourceHandler.Part<FluidResource>> fluids = new ArrayList<>();
        List<ControllerEnergyHandler.Part> energy = new ArrayList<>();
        for (DeepNullDockBlockEntity dock : activeDocks()) {
            boolean mayExtract = member(dock.getBlockPos()).map(Member::mayExtract).orElse(false);
            items.add(new ControllerResourceHandler.Part<>(dock.getTransferItemHandler(null), mayExtract));
            ResourceHandler<FluidResource> fluid = dock.getTransferFluidHandler(null);
            if (fluid != null) {
                fluids.add(new ControllerResourceHandler.Part<>(fluid, mayExtract));
            }
            var dockEnergy = dock.getTransferEnergyHandler(null);
            if (dockEnergy != null) {
                energy.add(new ControllerEnergyHandler.Part(dockEnergy, mayExtract));
            }
        }
        itemParts = items;
        fluidParts = fluids;
        energyParts = energy;
    }

    public ResourceHandler<ItemResource> getItemHandler() { return itemHandler; }

    public ResourceHandler<FluidResource> getFluidHandler() { return fluidHandler; }

    public net.neoforged.neoforge.transfer.energy.EnergyHandler getEnergyHandler() { return energyHandler; }

    // ---- saving ----

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag data = new CompoundTag();
        if (owner != null) {
            data.putString("Owner", owner.toString());
        }
        data.putString("Access", accessMode.name());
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
            entry.putLong("Dock", member.dock.asLong());
            entry.putString("Name", member.name);
            entry.putInt("Priority", member.priority);
            entry.putBoolean("MayExtract", member.mayExtract);
            list.add(entry);
        }
        data.put("Members", list);
        output.store(DATA_TAG, CompoundTag.CODEC, data);
        upgrades.serialize(output.child("Upgrades"));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag data = input.read(DATA_TAG, CompoundTag.CODEC).orElseGet(CompoundTag::new);
        owner = data.getString("Owner").map(UUID::fromString).orElse(null);
        accessMode = data.getString("Access").map(name -> {
            try { return AccessMode.valueOf(name); } catch (IllegalArgumentException e) { return AccessMode.PRIVATE; }
        }).orElse(AccessMode.PRIVATE);
        accessList.clear();
        for (Tag tag : data.getListOrEmpty("AccessList")) {
            if (tag instanceof CompoundTag entry) {
                entry.getString("Id").map(UUID::fromString).ifPresent(accessList::add);
            }
        }
        members.clear();
        for (Tag tag : data.getListOrEmpty("Members")) {
            if (tag instanceof CompoundTag entry) {
                members.add(new Member(BlockPos.of(entry.getLongOr("Dock", 0L)), entry.getStringOr("Name", ""),
                        entry.getIntOr("Priority", 0), entry.getBooleanOr("MayExtract", true)));
            }
        }
        upgrades.deserialize(input.childOrEmpty("Upgrades"));
        invalidateParts();
    }

    /** Breaking the controller hands its docks back: each linked dock forgets it. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level == null) {
            return;
        }
        for (Member member : List.copyOf(members)) {
            if (level.isLoaded(member.dock) && level.getBlockEntity(member.dock) instanceof DeepNullDockBlockEntity dock
                    && worldPosition.equals(dock.getControllerPos())) {
                dock.setControllerPos(null);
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
    protected void applyImplicitComponents(net.minecraft.core.component.DataComponentGetter components) {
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

}
