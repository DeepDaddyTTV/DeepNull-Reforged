package dev.deepdaddyttv.deepnullreforged.capability;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels;
import dev.deepdaddyttv.deepnullreforged.inventory.EnderLink;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

import javax.annotation.Nonnull;

public class DampNullFluidHandler implements IFluidHandlerItem {
    private static final String TANKS = "DampNullTanks";
    private final ItemStack owner;
    private final DeepNullTier tier;
    private final FluidStack[] fluids;
    // Mekanism gases (main line Chemical Upgrade): a tank holds either a fluid or a gas. Entries are {Gas: id, Amount: long}.
    private final CompoundNBT[] gases;
    private CompoundNBT lastSaved;
    // The Ender channel's contents (or the client's copy of them) this handler shows; null for the Null's own.
    private CompoundNBT lastView;
    private static final CompoundNBT EMPTY_VIEW = new CompoundNBT();

    public DampNullFluidHandler(ItemStack owner, DeepNullTier tier) {
        this.owner = owner;
        this.tier = tier;
        // Never drop tanks saved beyond a lowered configured tank count; they only drain.
        this.fluids = new FluidStack[Math.max(tier.tanks(), savedTankSpan(owner))];
        for (int i = 0; i < fluids.length; i++) fluids[i] = FluidStack.EMPTY;
        this.gases = new CompoundNBT[fluids.length];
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
                if (pass == 0 ? empty || !fluids[tank].isFluidEqual(resource) : !empty || tank >= tier.tanks() || gases[tank] != null) continue;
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
        for (int tank = count; tank < fluids.length; tank++) if (!fluids[tank].isEmpty() || gases[tank] != null) count = tank + 1;
        return count;
    }

    /** Fills one tank only, if it is empty or already holds this fluid. */
    public int fillTank(int tank, FluidStack resource, FluidAction action) {
        refresh();
        if (!validTank(tank) || resource.isEmpty()) return 0;
        FluidStack existing = fluids[tank];
        if (!existing.isEmpty() && !existing.isFluidEqual(resource)) return 0;
        if (existing.isEmpty() && (tank >= tier.tanks() || gases[tank] != null)) return 0;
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
        if (!validTank(tank) || (fluids[tank].isEmpty() && gases[tank] == null)) return false;
        fluids[tank] = FluidStack.EMPTY;
        gases[tank] = null;
        save();
        return true;
    }

    /** Swaps two tanks' contents; one of them may be empty. */
    public boolean swapTanks(int first, int second) {
        refresh();
        if (!validTank(first) || !validTank(second) || first == second) return false;
        if (emptyTank(first) && emptyTank(second)) return false;
        // A tank above the configured count only drains, so nothing new moves into it.
        if ((first >= tier.tanks() && emptyTank(first)) || (second >= tier.tanks() && emptyTank(second))) return false;
        FluidStack held = fluids[first];
        fluids[first] = fluids[second];
        fluids[second] = held;
        CompoundNBT heldGas = gases[first];
        gases[first] = gases[second];
        gases[second] = heldGas;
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
        for (int i = 0; i < usable; i++) if (emptyTank(i)) return i;
        return -1;
    }

    private boolean emptyTank(int tank) { return fluids[tank].isEmpty() && gases[tank] == null; }

    // ---- Gas storage (Chemical Upgrade with Mekanism). Ids and amounts only, so this class needs no Mekanism. ----

    /** The gas id in a tank, or null when it holds no gas. */
    @javax.annotation.Nullable
    public String gasIn(int tank) {
        refresh();
        return validTank(tank) && gases[tank] != null ? gases[tank].getString("Gas") : null;
    }

    public long gasAmount(int tank) {
        refresh();
        if (!validTank(tank) || gases[tank] == null) return 0L;
        return tier.creative() ? Long.MAX_VALUE / 2 : gases[tank].getLong("Amount");
    }

    /** First tank holding this gas, else the first empty usable tank; -1 when none. */
    public int gasTankFor(String gas) {
        refresh();
        for (int i = 0; i < gases.length; i++) if (gases[i] != null && gases[i].getString("Gas").equals(gas)) return i;
        return findEmpty();
    }

    /** Puts gas into one tank (empty, or holding the same gas); returns the amount taken. */
    public long fillGas(int tank, String gas, long amount, boolean execute) {
        refresh();
        if (!validTank(tank) || amount <= 0 || gas.isEmpty()) return 0L;
        CompoundNBT existing = gases[tank];
        if (existing == null) {
            if (!fluids[tank].isEmpty() || tank >= tier.tanks()) return 0L;
        } else if (!existing.getString("Gas").equals(gas)) return 0L;
        if (tier.creative()) {
            if (execute && existing == null) {
                gases[tank] = gasEntry(gas, Math.min(1000L, amount));
                save();
            }
            return amount;
        }
        long stored = existing == null ? 0L : existing.getLong("Amount");
        long accepted = Math.min(amount, Math.max(0L, (long) tier.fluidCapacity() - stored));
        if (accepted > 0 && execute) {
            gases[tank] = gasEntry(gas, stored + accepted);
            save();
        }
        return accepted;
    }

    /** Takes up to {@code amount} gas from one tank; returns the amount taken. */
    public long drainGas(int tank, long amount, boolean execute) {
        refresh();
        if (!validTank(tank) || amount <= 0 || gases[tank] == null) return 0L;
        if (tier.creative()) return amount;
        long stored = gases[tank].getLong("Amount");
        long drained = Math.min(amount, stored);
        if (drained > 0 && execute) {
            gases[tank] = stored - drained <= 0 ? null : gasEntry(gases[tank].getString("Gas"), stored - drained);
            save();
        }
        return drained;
    }

    /** Replaces a tank's gas outright (Mekanism setChemicalInTank); an empty id or zero amount clears it. */
    public void setGas(int tank, String gas, long amount) {
        refresh();
        if (!validTank(tank)) return;
        if (gas == null || gas.isEmpty() || amount <= 0) {
            if (gases[tank] == null) return;
            gases[tank] = null;
        } else {
            if (!fluids[tank].isEmpty()) return;
            gases[tank] = gasEntry(gas, Math.min(amount, (long) tier.fluidCapacity()));
        }
        save();
    }

    private static CompoundNBT gasEntry(String gas, long amount) {
        CompoundNBT entry = new CompoundNBT();
        entry.putString("Gas", gas);
        entry.putLong("Amount", amount);
        return entry;
    }

    private static int savedTankSpan(ItemStack owner) {
        CompoundNBT root = owner.getTagElement(TANKS);
        CompoundNBT mirror = EnderLink.mirror(owner);
        int span = 0;
        if (mirror != null) {
            span = Math.max(span, listSpan(mirror, "Fluids"));
            span = Math.max(span, listSpan(mirror, "Gases"));
        }
        if (root == null) return Math.min(span, 256);
        span = Math.max(span, listSpan(root, "Fluids"));
        span = Math.max(span, listSpan(root, "Gases"));
        return Math.min(span, 256);
    }

    private static int listSpan(CompoundNBT root, String key) {
        ListNBT list = root.getList(key, Constants.NBT.TAG_COMPOUND);
        int span = 0;
        for (int i = 0; i < list.size(); i++) span = Math.max(span, list.getCompound(i).getInt("Tank") + 1);
        return span;
    }

    private boolean validTank(int tank) { return tank >= 0 && tank < fluids.length; }

    /**
     * What the tanks show when this DampNull is on an Ender channel: the channel's contents on the server, or the
     * client's copy of them. Null when it shows its own tanks.
     */
    private CompoundNBT currentView() {
        EnderChannels.Channel channel = EnderLink.resolve(owner);
        if (channel != null) return channel.storage();
        if (!EnderLink.isOnChannel(owner)) return null;
        CompoundNBT mirror = EnderLink.mirror(owner);
        return mirror == null ? EMPTY_VIEW : mirror;
    }

    private void refresh() {
        if (owner.getTagElement(TANKS) != lastSaved || currentView() != lastView) load();
    }

    private void load() {
        CompoundNBT root = owner.getTagElement(TANKS);
        lastSaved = root;
        lastView = currentView();
        java.util.Arrays.fill(fluids, FluidStack.EMPTY);
        java.util.Arrays.fill(gases, null);
        if (lastView != null) {
            EnderChannels.Channel channel = EnderLink.resolve(owner);
            if (channel != null) EnderLink.updateMirror(owner, channel.storage());
            root = lastView;
        }
        if (root == null) return;
        ListNBT list = root.getList("Fluids", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundNBT entry = list.getCompound(i);
            int tank = entry.getInt("Tank");
            if (validTank(tank)) fluids[tank] = FluidStack.loadFluidStackFromNBT(entry);
        }
        ListNBT gasList = root.getList("Gases", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < gasList.size(); i++) {
            CompoundNBT entry = gasList.getCompound(i);
            int tank = entry.getInt("Tank");
            if (validTank(tank) && fluids[tank].isEmpty() && !entry.getString("Gas").isEmpty() && entry.getLong("Amount") > 0) {
                gases[tank] = gasEntry(entry.getString("Gas"), entry.getLong("Amount"));
            }
        }
    }

    private void save() {
        ListNBT list = new ListNBT();
        for (int tank = 0; tank < fluids.length; tank++) {
            if (fluids[tank].isEmpty()) continue;
            CompoundNBT entry = new CompoundNBT();
            entry.putInt("Tank", tank);
            fluids[tank].writeToNBT(entry);
            list.add(entry);
        }
        ListNBT gasList = new ListNBT();
        for (int tank = 0; tank < gases.length; tank++) {
            if (gases[tank] == null) continue;
            CompoundNBT entry = gases[tank].copy();
            entry.putInt("Tank", tank);
            gasList.add(entry);
        }
        CompoundNBT view = currentView();
        if (view != null) {
            // On an Ender channel the tanks hold the channel's contents: they go to the channel, never into this
            // DampNull's own tanks, which stay hidden until it leaves the channel.
            EnderChannels.Channel channel = EnderLink.resolve(owner);
            if (channel != null) {
                CompoundNBT storage = channel.storage().copy();
                storage.put("Fluids", list);
                if (gasList.isEmpty()) storage.remove("Gases");
                else storage.put("Gases", gasList);
                channel.setStorage(storage);
                EnderLink.updateMirror(owner, storage);
                lastView = storage;
            }
            return;
        }
        CompoundNBT root = new CompoundNBT();
        root.put("Fluids", list);
        if (!gasList.isEmpty()) root.put("Gases", gasList);
        owner.getOrCreateTag().put(TANKS, root);
        lastSaved = root;
    }
}
