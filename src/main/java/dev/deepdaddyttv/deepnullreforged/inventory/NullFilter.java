package dev.deepdaddyttv.deepnullreforged.inventory;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.Arrays;
import java.util.function.Predicate;

/**
 * What a Filter Upgrade lets into its Null: three lists of 27 spaces, and the Unlisted switch for everything that is
 * on neither Allowed nor Blocked. Those decide what may go in. Discarded then destroys part of that instead of storing
 * it. A named item, fluid or chemical beats a preset, so "Discard Plain Stones" with "Allow Cobblestone" keeps the
 * cobblestone. Between two presets Blocked beats Allowed.
 */
public final class NullFilter {
    public static final int LIST_SIZE = 27;

    static final String TAG = "Filter";
    private static final String TANKS_TAG = "Tanks";
    private static final String OTHERS_TAG = "Others";
    private static final String SLOT_TAG = "Slot";

    // Filters saved before 5.0.0: one item list and a mode. Modes 2 to 7 were the presets.
    private static final String LEGACY_ITEMS_TAG = "FilterItems";
    private static final String LEGACY_MODE_TAG = "FilterMode";
    private static final String LEGACY_STACK_TAG = "Stack";
    private static final int LEGACY_BLACKLIST = 1;
    private static final int LEGACY_FIRST_PRESET = 2;
    private static final int LEGACY_PRESET_COUNT = 6;

    private static final Predicate<FilterEntry> NO_PRESETS = entry -> false;

    private final boolean forTanks;
    private final FilterEntry[][] lists = new FilterEntry[FilterList.values().length][LIST_SIZE];
    private boolean othersAllowed = true;

    NullFilter(boolean forTanks) {
        this.forTanks = forTanks;
        clear();
    }

    void clear() {
        for (FilterEntry[] list : lists) {
            Arrays.fill(list, FilterEntry.EMPTY);
        }
        othersAllowed = true;
    }

    /** The Unlisted switch. */
    public boolean othersAllowed() {
        return othersAllowed;
    }

    void setOthersAllowed(boolean othersAllowed) {
        this.othersAllowed = othersAllowed;
    }

    public FilterEntry get(FilterList list, int slot) {
        return slot < 0 || slot >= LIST_SIZE ? FilterEntry.EMPTY : lists[list.ordinal()][slot];
    }

    /** Whether the entry can go into this filter at all: items on a DeepNull, fluids and chemicals on a DampNull. */
    public boolean accepts(FilterEntry entry) {
        return !entry.isEmpty() && entry.isForTanks() == forTanks && !(entry.item().getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DeepNullItem);
    }

    /**
     * Puts an entry in a space, and takes the same item or preset out of the list's other spaces. Allowed and Blocked
     * contradict each other, so it leaves the other one too. Discarded works on top of either.
     */
    boolean set(FilterList list, int slot, FilterEntry entry) {
        if (slot < 0 || slot >= LIST_SIZE || (!entry.isEmpty() && !accepts(entry))) {
            return false;
        }
        if (!entry.isEmpty()) {
            for (FilterList other : FilterList.values()) {
                if ((other == FilterList.DISCARDED) != (list == FilterList.DISCARDED)) {
                    continue;
                }
                FilterEntry[] entries = lists[other.ordinal()];
                for (int i = 0; i < LIST_SIZE; i++) {
                    if (entries[i].sameTarget(entry)) {
                        entries[i] = FilterEntry.EMPTY;
                    }
                }
            }
        }
        lists[list.ordinal()][slot] = entry;
        return true;
    }

    /** The space a new entry would take in a list: where it already is, else the first free one, else -1. */
    public int spaceFor(FilterList list, FilterEntry entry) {
        int free = -1;
        for (int slot = 0; slot < LIST_SIZE; slot++) {
            FilterEntry existing = get(list, slot);
            if (existing.sameTarget(entry)) {
                return slot;
            }
            if (free < 0 && existing.isEmpty()) {
                free = slot;
            }
        }
        return free;
    }

    public int count(FilterList list) {
        int count = 0;
        for (FilterEntry entry : lists[list.ordinal()]) {
            if (!entry.isEmpty()) {
                count++;
            }
        }
        return count;
    }

    private boolean hasEntries() {
        for (FilterList list : FilterList.values()) {
            if (count(list) > 0) {
                return true;
            }
        }
        return false;
    }

    /** One tooltip line: how many entries each list holds, and what happens to everything else. */
    public Component summary() {
        return Component.translatable("dn.filter_summary.desc", count(FilterList.ALLOWED), count(FilterList.BLOCKED), count(FilterList.DISCARDED),
                Component.translatable(othersAllowed ? "dn.filter_others.allowed" : "dn.filter_others.blocked"));
    }

    /**
     * Whether Allowed, Blocked and the Unlisted switch let something in. Discarded has no say in this: it only decides
     * what happens to a thing that may go in.
     */
    public boolean letsIn(ItemStack stack) {
        return letsIn(named(stack), presets(stack));
    }

    public boolean letsIn(FluidStack stack) {
        return letsIn(named(stack), NO_PRESETS);
    }

    public boolean letsIn(StoredChemical stack) {
        return letsIn(named(stack), NO_PRESETS);
    }

    /** Whether something may go in, but is destroyed instead of stored. */
    public boolean discards(ItemStack stack) {
        return discards(named(stack), presets(stack));
    }

    public boolean discards(FluidStack stack) {
        return discards(named(stack), NO_PRESETS);
    }

    public boolean discards(StoredChemical stack) {
        return discards(named(stack), NO_PRESETS);
    }

    /** Whether something may go in and stay in. */
    public boolean stores(ItemStack stack) {
        return letsIn(stack) && !discards(stack);
    }

    public boolean stores(FluidStack stack) {
        return letsIn(stack) && !discards(stack);
    }

    public boolean stores(StoredChemical stack) {
        return letsIn(stack) && !discards(stack);
    }

    private static Predicate<FilterEntry> named(ItemStack stack) {
        return entry -> entry.names(stack);
    }

    private static Predicate<FilterEntry> named(FluidStack stack) {
        return entry -> entry.names(stack);
    }

    private static Predicate<FilterEntry> named(StoredChemical stack) {
        return entry -> entry.names(stack);
    }

    private static Predicate<FilterEntry> presets(ItemStack stack) {
        return entry -> entry.preset() != null && entry.preset().matches(stack);
    }

    private boolean letsIn(Predicate<FilterEntry> named, Predicate<FilterEntry> presets) {
        if (has(FilterList.BLOCKED, named)) {
            return false;
        }
        if (has(FilterList.ALLOWED, named)) {
            return true;
        }
        return !has(FilterList.BLOCKED, presets) && (has(FilterList.ALLOWED, presets) || othersAllowed);
    }

    private boolean discards(Predicate<FilterEntry> named, Predicate<FilterEntry> presets) {
        return letsIn(named, presets)
                && (has(FilterList.DISCARDED, named) || has(FilterList.DISCARDED, presets) && !has(FilterList.ALLOWED, named));
    }

    private boolean has(FilterList list, Predicate<FilterEntry> matcher) {
        for (FilterEntry entry : lists[list.ordinal()]) {
            if (!entry.isEmpty() && matcher.test(entry)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether the player asked for this item, not just left the filter open. Generators and docked automation only
     * start a new slot for items that pass this; a filter with nothing on its lists never does.
     */
    boolean explicitlyAllows(ItemStack stack) {
        return hasEntries() && stores(stack);
    }

    void save(HolderLookup.Provider registries, CompoundTag root) {
        root.remove(LEGACY_ITEMS_TAG);
        root.remove(LEGACY_MODE_TAG);
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(TANKS_TAG, forTanks);
        tag.putBoolean(OTHERS_TAG, othersAllowed);
        for (FilterList list : FilterList.values()) {
            ListTag saved = new ListTag();
            for (int slot = 0; slot < LIST_SIZE; slot++) {
                FilterEntry entry = get(list, slot);
                if (!entry.isEmpty()) {
                    CompoundTag entryTag = entry.save(registries);
                    entryTag.putInt(SLOT_TAG, slot);
                    saved.add(entryTag);
                }
            }
            if (!saved.isEmpty()) {
                tag.put(list.tag(), saved);
            }
        }
        root.put(TAG, tag);
    }

    static void remove(CompoundTag root) {
        root.remove(TAG);
        root.remove(LEGACY_ITEMS_TAG);
        root.remove(LEGACY_MODE_TAG);
    }

    /**
     * Whether the data holds a filter of this kind. A DeepNull's item filter means nothing on a DampNull: read there,
     * its "Unlisted: Block" would quietly refuse every fluid.
     */
    boolean canRead(CompoundTag root) {
        if (root.contains(TAG)) {
            return root.getCompound(TAG).getBoolean(TANKS_TAG) == forTanks;
        }
        return !forTanks;
    }

    void load(HolderLookup.Provider registries, CompoundTag root) {
        clear();
        if (!canRead(root)) {
            return;
        }
        if (!root.contains(TAG)) {
            loadLegacy(registries, root);
            return;
        }
        CompoundTag tag = root.getCompound(TAG);
        othersAllowed = !tag.contains(OTHERS_TAG) || tag.getBoolean(OTHERS_TAG);
        for (FilterList list : FilterList.values()) {
            ListTag saved = tag.getList(list.tag(), Tag.TAG_COMPOUND);
            for (int i = 0; i < saved.size(); i++) {
                CompoundTag entryTag = saved.getCompound(i);
                int slot = entryTag.contains(SLOT_TAG) ? entryTag.getInt(SLOT_TAG) : -1;
                FilterEntry entry = FilterEntry.load(registries, entryTag);
                if (slot >= 0 && slot < LIST_SIZE && accepts(entry)) {
                    lists[list.ordinal()][slot] = entry;
                }
            }
        }
    }

    private void loadLegacy(HolderLookup.Provider registries, CompoundTag root) {
        int mode = root.contains(LEGACY_MODE_TAG) ? root.getInt(LEGACY_MODE_TAG) : LEGACY_BLACKLIST;
        othersAllowed = mode == LEGACY_BLACKLIST;
        int preset = mode - LEGACY_FIRST_PRESET;
        if (preset >= 0 && preset < LEGACY_PRESET_COUNT) {
            lists[FilterList.ALLOWED.ordinal()][0] = FilterEntry.of(FilterPreset.values()[preset]);
            return;
        }
        // An unknown mode used to be read as a whitelist.
        FilterList list = mode == LEGACY_BLACKLIST ? FilterList.BLOCKED : FilterList.ALLOWED;
        ListTag items = root.getList(LEGACY_ITEMS_TAG, Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag entryTag = items.getCompound(i);
            int slot = entryTag.contains(SLOT_TAG) ? entryTag.getInt(SLOT_TAG) : -1;
            if (slot >= 0 && slot < LIST_SIZE) {
                lists[list.ordinal()][slot] = FilterEntry.of(ItemStack.parseOptional(registries, entryTag.getCompound(LEGACY_STACK_TAG)));
            }
        }
    }
}
