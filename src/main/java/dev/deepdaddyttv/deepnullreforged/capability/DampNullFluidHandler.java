package dev.deepdaddyttv.deepnullreforged.capability;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels;
import dev.deepdaddyttv.deepnullreforged.inventory.EnderLink;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import dev.deepdaddyttv.deepnullreforged.platform.Constants;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandler;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandlerItem;

import javax.annotation.Nonnull;

public class DampNullFluidHandler implements IFluidHandlerItem {
    private static final String TANKS = "DampNullTanks";
    private final ItemStack owner;
    private final DeepNullTier tier;
    private final FluidStack[] fluids;
    private CompoundTag lastSaved;
    // The Ender channel's contents (or the client's copy of them) this handler shows; null for the Null's own.
    private CompoundTag lastView;
    private static final CompoundTag EMPTY_VIEW = new CompoundTag();

    public DampNullFluidHandler(ItemStack owner, DeepNullTier tier) {
        this.owner = owner;
        this.tier = tier;
        // Never drop tanks saved beyond a lowered configured tank count; they only drain.
        this.fluids = new FluidStack[Math.max(tier.tanks(), savedTankSpan(owner))];
        for (int i = 0; i < fluids.length; i++) fluids[i] = FluidStack.EMPTY;
        load();
    }

    @Nonnull
    @Override
    public ItemStack getContainer() { return owner; }

    @Override
    public int getTanks() { return fluids.length; }

    @Nonnull
    @Override
    public FluidStack getFluidInTank(int tank) {
        refresh();
        return validTank(tank) ? fluids[tank].copy() : FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) { return tier.fluidCapacity(); }

    @Override
    public boolean isFluidValid(int tank, @Nonnull FluidStack stack) { return validTank(tank) && !stack.isEmpty(); }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return fill(resource, action, false);
    }

    /** Fills only tanks that already hold this fluid (main line: Shift+right-click pulls matching fluids). */
    public int fillExisting(FluidStack resource, FluidAction action) {
        return fill(resource, action, true);
    }

    /**
     * Picking up fluid from the world (Ryan 2026-12-10): a fluid the DampNull already holds only tops up its own tank
     * and never starts a second one. Once that tank is full the rest is voided ({@code voidFullFluidsOnSponge}), or
     * refused when voiding is off. A new fluid takes an empty tank as usual.
     */
    public int fillPickup(FluidStack resource, FluidAction action) {
        if (!containsFluid(resource)) return fill(resource, action, false);
        int accepted = fill(resource, action, true);
        return dev.deepdaddyttv.deepnullreforged.DeepNullConfig.voidFullFluidsOnSponge() ? resource.getAmount() : accepted;
    }

    private int fill(FluidStack resource, FluidAction action, boolean existingOnly) {
        refresh();
        if (resource.isEmpty()) return 0;
        if (tier.creative()) {
            int tank = findMatching(resource);
            if (tank < 0 && !existingOnly) tank = findEmpty();
            if (tank < 0) return 0;
            if (action.execute() && fluids[tank].isEmpty()) {
                fluids[tank] = resource.copy();
                fluids[tank].setAmount(Math.min(1000, resource.getAmount()));
                save();
            }
            return resource.getAmount();
        }
        int remaining = resource.getAmount();
        // Top up matching tanks before using empty ones, including overflow.
        for (int pass = 0; pass < (existingOnly ? 1 : 2) && remaining > 0; pass++) {
            for (int tank = 0; tank < fluids.length && remaining > 0; tank++) {
                boolean empty = fluids[tank].isEmpty();
                if (pass == 0 ? empty || !fluids[tank].isFluidEqual(resource) : !empty || tank >= tier.tanks()) continue;
                int accepted = Math.min(remaining, Math.max(0, tier.fluidCapacity() - fluids[tank].getAmount()));
                if (accepted > 0 && action.execute()) {
                    if (empty) {
                        fluids[tank] = resource.copy();
                        fluids[tank].setAmount(accepted);
                    } else fluids[tank].grow(accepted);
                }
                remaining -= accepted;
            }
        }
        int accepted = resource.getAmount() - remaining;
        if (accepted > 0 && action.execute()) save();
        return accepted;
    }

    @Nonnull
    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        refresh();
        if (resource.isEmpty()) return FluidStack.EMPTY;
        int remaining = resource.getAmount();
        for (int tank = 0; tank < fluids.length && remaining > 0; tank++) {
            if (!fluids[tank].isFluidEqual(resource)) continue;
            int drained = tier.creative() ? remaining : Math.min(remaining, fluids[tank].getAmount());
            remaining -= drained;
            if (action.execute() && !tier.creative()) {
                fluids[tank].shrink(drained);
                if (fluids[tank].isEmpty()) fluids[tank] = FluidStack.EMPTY;
            }
        }
        if (remaining == resource.getAmount()) return FluidStack.EMPTY;
        FluidStack result = resource.copy();
        result.setAmount(resource.getAmount() - remaining);
        if (action.execute() && !tier.creative()) save();
        return result;
    }

    @Nonnull
    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        refresh();
        if (maxDrain <= 0) return FluidStack.EMPTY;
        for (FluidStack fluid : fluids) {
            if (fluid.isEmpty()) continue;
            FluidStack requested = fluid.copy();
            requested.setAmount(maxDrain);
            return drain(requested, action);
        }
        return FluidStack.EMPTY;
    }

    // ---- Single-tank operations for the DampNull screen (main line) ----

    /** Tanks shown in the screen: the configured count, plus any older tanks that still hold fluid. */
    public int visibleTanks() {
        refresh();
        int count = Math.min(fluids.length, tier.tanks());
        for (int tank = count; tank < fluids.length; tank++) if (!fluids[tank].isEmpty()) count = tank + 1;
        return count;
    }

    /** Fills one tank only, if it is empty or already holds this fluid. */
    public int fillTank(int tank, FluidStack resource, FluidAction action) {
        refresh();
        if (!validTank(tank) || resource.isEmpty()) return 0;
        FluidStack existing = fluids[tank];
        if (!existing.isEmpty() && !existing.isFluidEqual(resource)) return 0;
        if (existing.isEmpty() && tank >= tier.tanks()) return 0;
        if (tier.creative()) {
            if (action.execute() && existing.isEmpty()) {
                fluids[tank] = resource.copy();
                fluids[tank].setAmount(Math.min(1000, resource.getAmount()));
                save();
            }
            return resource.getAmount();
        }
        int accepted = Math.min(resource.getAmount(), Math.max(0, tier.fluidCapacity() - existing.getAmount()));
        if (accepted > 0 && action.execute()) {
            if (existing.isEmpty()) {
                fluids[tank] = resource.copy();
                fluids[tank].setAmount(accepted);
            } else fluids[tank].grow(accepted);
            save();
        }
        return accepted;
    }

    /** Empties one tank, destroying its fluid. */
    public boolean clearTank(int tank) {
        refresh();
        if (!validTank(tank) || fluids[tank].isEmpty()) return false;
        fluids[tank] = FluidStack.EMPTY;
        save();
        return true;
    }

    /** Swaps two tanks' contents; one of them may be empty. */
    public boolean swapTanks(int first, int second) {
        refresh();
        if (!validTank(first) || !validTank(second) || first == second) return false;
        if (fluids[first].isEmpty() && fluids[second].isEmpty()) return false;
        // A tank above the configured count only drains, so nothing new moves into it.
        if ((first >= tier.tanks() && fluids[first].isEmpty()) || (second >= tier.tanks() && fluids[second].isEmpty())) return false;
        FluidStack held = fluids[first];
        fluids[first] = fluids[second];
        fluids[second] = held;
        save();
        return true;
    }

    /** Moves as much of {@code source} into {@code target} as fits; both must hold the same fluid. */
    public boolean mergeTanks(int source, int target) {
        refresh();
        if (!validTank(source) || !validTank(target) || source == target) return false;
        FluidStack from = fluids[source];
        FluidStack to = fluids[target];
        if (from.isEmpty() || to.isEmpty() || !from.isFluidEqual(to)) return false;
        if (tier.creative()) {
            fluids[source] = FluidStack.EMPTY;
            save();
            return true;
        }
        int moved = Math.min(from.getAmount(), Math.max(0, tier.fluidCapacity() - to.getAmount()));
        if (moved <= 0) return false;
        to.grow(moved);
        from.shrink(moved);
        if (from.isEmpty()) fluids[source] = FluidStack.EMPTY;
        save();
        return true;
    }

    /** Drains up to {@code amount} from one tank. */
    public FluidStack drainTank(int tank, int amount, FluidAction action) {
        refresh();
        if (!validTank(tank) || amount <= 0 || fluids[tank].isEmpty()) return FluidStack.EMPTY;
        FluidStack result = fluids[tank].copy();
        result.setAmount(tier.creative() ? amount : Math.min(amount, fluids[tank].getAmount()));
        if (action.execute() && !tier.creative()) {
            fluids[tank].shrink(result.getAmount());
            if (fluids[tank].isEmpty()) fluids[tank] = FluidStack.EMPTY;
            save();
        }
        return result;
    }

    /** First tank holding this fluid, else the first empty usable tank; -1 when none. */
    public int tankFor(FluidStack stack) {
        refresh();
        int tank = findMatching(stack);
        return tank >= 0 ? tank : findEmpty();
    }

    /** True when some tank already holds this fluid. */
    public boolean containsFluid(FluidStack stack) {
        refresh();
        return !stack.isEmpty() && findMatching(stack) >= 0;
    }

    private int findMatching(FluidStack stack) {
        for (int i = 0; i < fluids.length; i++) if (fluids[i].isFluidEqual(stack)) return i;
        return -1;
    }

    private int findEmpty() {
        int usable = Math.min(fluids.length, tier.tanks());
        for (int i = 0; i < usable; i++) if (fluids[i].isEmpty()) return i;
        return -1;
    }

    private static int savedTankSpan(ItemStack owner) {
        CompoundTag root = owner.getTagElement(TANKS);
        CompoundTag mirror = EnderLink.mirror(owner);
        int span = 0;
        if (mirror != null) {
            ListTag shared = mirror.getList("Fluids", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < shared.size(); i++) span = Math.max(span, shared.getCompound(i).getInt("Tank") + 1);
        }
        if (root == null) return Math.min(span, 256);
        ListTag list = root.getList("Fluids", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) span = Math.max(span, list.getCompound(i).getInt("Tank") + 1);
        return Math.min(span, 256);
    }

    private boolean validTank(int tank) { return tank >= 0 && tank < fluids.length; }

    /**
     * What the tanks show when this DampNull is on an Ender channel: the channel's contents on the server, or the
     * client's copy of them. Null when it shows its own tanks.
     */
    private CompoundTag currentView() {
        EnderChannels.Channel channel = EnderLink.resolve(owner);
        if (channel != null) return channel.storage();
        if (!EnderLink.isOnChannel(owner)) return null;
        CompoundTag mirror = EnderLink.mirror(owner);
        return mirror == null ? EMPTY_VIEW : mirror;
    }

    private void refresh() {
        if (owner.getTagElement(TANKS) != lastSaved || currentView() != lastView) load();
    }

    private void load() {
        CompoundTag root = owner.getTagElement(TANKS);
        lastSaved = root;
        lastView = currentView();
        java.util.Arrays.fill(fluids, FluidStack.EMPTY);
        if (lastView != null) {
            EnderChannels.Channel channel = EnderLink.resolve(owner);
            if (channel != null) EnderLink.updateMirror(owner, channel.storage());
            root = lastView;
        }
        if (root == null) return;
        ListTag list = root.getList("Fluids", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int tank = entry.getInt("Tank");
            if (validTank(tank)) fluids[tank] = FluidStack.loadFluidStackFromNBT(entry);
        }
    }

    private void save() {
        ListTag list = new ListTag();
        for (int tank = 0; tank < fluids.length; tank++) {
            if (fluids[tank].isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putInt("Tank", tank);
            fluids[tank].writeToNBT(entry);
            list.add(entry);
        }
        CompoundTag view = currentView();
        if (view != null) {
            // On an Ender channel the tanks hold the channel's contents: they go to the channel, never into this
            // DampNull's own tanks, which stay hidden until it leaves the channel.
            EnderChannels.Channel channel = EnderLink.resolve(owner);
            if (channel != null) {
                CompoundTag storage = channel.storage().copy();
                storage.put("Fluids", list);
                channel.setStorage(storage);
                EnderLink.updateMirror(owner, storage);
                lastView = storage;
            }
            return;
        }
        CompoundTag root = new CompoundTag();
        root.put("Fluids", list);
        owner.getOrCreateTag().put(TANKS, root);
        lastSaved = root;
    }
}
