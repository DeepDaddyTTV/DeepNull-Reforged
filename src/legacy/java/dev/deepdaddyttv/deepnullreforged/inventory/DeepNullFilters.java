package dev.deepdaddyttv.deepnullreforged.inventory;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.util.NonNullList;
import net.minecraftforge.common.util.Constants;

/**
 * The Filter Upgrade's and Auto-Smelting Upgrade's ghost-slot filters (main line), kept at the Null's stack tag root
 * like its other settings. The item filter decides what may enter the Null; the auto-smelt filter decides what
 * auto-smelting turns into its smelted form.
 */
public final class DeepNullFilters {
    public static final int SLOTS = 27;
    public static final String FILTER_ITEMS_TAG = "FilterItems";
    public static final String FILTER_MODE_TAG = "FilterMode";
    public static final String AUTO_SMELT_ITEMS_TAG = "AutoSmeltFilterItems";
    public static final String AUTO_SMELT_MODE_TAG = "AutoSmeltFilterMode";

    private DeepNullFilters() {
    }

    public static NonNullList<ItemStack> stacks(ItemStack owner, boolean autoSmelt) {
        NonNullList<ItemStack> stacks = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        CompoundNBT tag = owner.getTag();
        if (tag == null) return stacks;
        ListNBT list = tag.getList(autoSmelt ? AUTO_SMELT_ITEMS_TAG : FILTER_ITEMS_TAG, Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundNBT entry = list.getCompound(i);
            int slot = entry.getInt("Slot");
            if (slot >= 0 && slot < SLOTS) stacks.set(slot, ItemStack.of(entry));
        }
        return stacks;
    }

    public static void setStack(ItemStack owner, boolean autoSmelt, int slot, ItemStack stack) {
        if (slot < 0 || slot >= SLOTS) return;
        NonNullList<ItemStack> stacks = stacks(owner, autoSmelt);
        ItemStack ghost = stack.copy();
        if (!ghost.isEmpty()) ghost.setCount(1);
        stacks.set(slot, ghost);
        ListNBT list = new ListNBT();
        for (int i = 0; i < SLOTS; i++) {
            if (stacks.get(i).isEmpty()) continue;
            CompoundNBT entry = stacks.get(i).save(new CompoundNBT());
            entry.putInt("Slot", i);
            list.add(entry);
        }
        owner.getOrCreateTag().put(autoSmelt ? AUTO_SMELT_ITEMS_TAG : FILTER_ITEMS_TAG, list);
    }

    /** First empty ghost slot after adding {@code stack}, or -1 when it is already listed or the filter is full. */
    public static int firstFreeSlot(ItemStack owner, boolean autoSmelt, ItemStack stack) {
        NonNullList<ItemStack> stacks = stacks(owner, autoSmelt);
        for (ItemStack listed : stacks) if (matches(listed, stack)) return -1;
        for (int i = 0; i < SLOTS; i++) if (stacks.get(i).isEmpty()) return i;
        return -1;
    }

    public static DeepNullFilterMode mode(ItemStack owner, boolean autoSmelt) {
        CompoundNBT tag = owner.getTag();
        String key = autoSmelt ? AUTO_SMELT_MODE_TAG : FILTER_MODE_TAG;
        // A new Filter Upgrade starts as an empty blacklist, so it lets everything in until items or another mode are
        // picked (an empty whitelist blocked everything). Auto-smelting also starts on a blacklist so everything smelts.
        if (tag == null || !tag.contains(key, Constants.NBT.TAG_ANY_NUMERIC)) return DeepNullFilterMode.BLACKLIST;
        DeepNullFilterMode mode = DeepNullFilterMode.byId(tag.getInt(key));
        return autoSmelt && !mode.usesGhostSlots() ? DeepNullFilterMode.BLACKLIST : mode;
    }

    public static void setMode(ItemStack owner, boolean autoSmelt, DeepNullFilterMode mode) {
        DeepNullFilterMode next = mode == null ? DeepNullFilterMode.BLACKLIST : mode;
        if (autoSmelt && !next.usesGhostSlots()) next = DeepNullFilterMode.BLACKLIST;
        owner.getOrCreateTag().putInt(autoSmelt ? AUTO_SMELT_MODE_TAG : FILTER_MODE_TAG, next.ordinal());
    }

    /** Whether {@code stack} may enter the Null; always true without a Filter Upgrade. */
    public static boolean passes(ItemStack owner, ItemStack stack) {
        if (stack.isEmpty() || !DeepNullData.hasUpgrade(owner, DeepNullUpgradeType.FILTER.itemId())) return true;
        DeepNullFilterMode mode = mode(owner, false);
        return mode.usesGhostSlots() ? passesGhostSlots(stacks(owner, false), mode, stack) : mode.matchesPreset(stack);
    }

    /** Whether auto-smelting may smelt {@code stack}; always true without an Auto-Smelting Upgrade. */
    public static boolean passesAutoSmelt(ItemStack owner, ItemStack stack) {
        if (stack.isEmpty() || !DeepNullData.hasUpgrade(owner, DeepNullUpgradeType.AUTO_SMELTING.itemId())) return true;
        return passesGhostSlots(stacks(owner, true), mode(owner, true), stack);
    }

    private static boolean passesGhostSlots(NonNullList<ItemStack> configured, DeepNullFilterMode mode, ItemStack stack) {
        boolean matched = false;
        for (ItemStack listed : configured) {
            if (matches(listed, stack)) {
                matched = true;
                break;
            }
        }
        return mode == DeepNullFilterMode.WHITELIST ? matched : !matched;
    }

    private static boolean matches(ItemStack listed, ItemStack stack) {
        return !listed.isEmpty() && !stack.isEmpty() && ItemStack.isSame(listed, stack);
    }
}
