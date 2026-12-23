package dev.deepdaddyttv.deepnullreforged.inventory;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;

/** One space of a filter list: an item, a preset, a fluid or a chemical. At most one of the four is set. */
public final class FilterEntry {
    public static final FilterEntry EMPTY = new FilterEntry(ItemStack.EMPTY, null, FluidStack.EMPTY, StoredChemical.EMPTY);

    private static final String ITEM_TAG = "Item";
    private static final String PRESET_TAG = "Preset";
    private static final String FLUID_TAG = "Fluid";
    private static final String CHEMICAL_TAG = "Chemical";
    // A fluid is saved the way every other version does it, not in this version's tank format.
    private static final String FLUID_ID_TAG = "id";
    private static final String FLUID_AMOUNT_TAG = "amount";

    public static final StreamCodec<RegistryFriendlyByteBuf, FilterEntry> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC, FilterEntry::item,
            ByteBufCodecs.STRING_UTF8, entry -> entry.preset == null ? "" : entry.preset.id(),
            FluidStack.OPTIONAL_STREAM_CODEC, FilterEntry::fluid,
            ByteBufCodecs.COMPOUND_TAG, entry -> entry.chemical.isEmpty() ? new CompoundTag() : entry.chemical.save(),
            FilterEntry::fromNetwork
    );

    private final ItemStack item;
    private final @Nullable FilterPreset preset;
    private final FluidStack fluid;
    private final StoredChemical chemical;

    private FilterEntry(ItemStack item, @Nullable FilterPreset preset, FluidStack fluid, StoredChemical chemical) {
        this.item = item;
        this.preset = preset;
        this.fluid = fluid;
        this.chemical = chemical;
    }

    public static FilterEntry of(ItemStack stack) {
        return stack.isEmpty() ? EMPTY : new FilterEntry(stack.copyWithCount(1), null, FluidStack.EMPTY, StoredChemical.EMPTY);
    }

    public static FilterEntry of(FilterPreset preset) {
        return new FilterEntry(ItemStack.EMPTY, preset, FluidStack.EMPTY, StoredChemical.EMPTY);
    }

    public static FilterEntry of(FluidStack fluid) {
        return fluid.isEmpty() ? EMPTY : new FilterEntry(ItemStack.EMPTY, null, fluid.copyWithAmount(FluidType.BUCKET_VOLUME), StoredChemical.EMPTY);
    }

    public static FilterEntry of(StoredChemical chemical) {
        return chemical.isEmpty() ? EMPTY : new FilterEntry(ItemStack.EMPTY, null, FluidStack.EMPTY, chemical.copyWithAmount(1L));
    }

    private static FilterEntry fromNetwork(ItemStack item, String presetName, FluidStack fluid, CompoundTag chemical) {
        FilterPreset preset = FilterPreset.byName(presetName);
        if (preset != null) {
            return of(preset);
        }
        if (!item.isEmpty()) {
            return of(item);
        }
        return fluid.isEmpty() ? of(StoredChemical.load(chemical)) : of(fluid);
    }

    public boolean isEmpty() {
        return item.isEmpty() && preset == null && fluid.isEmpty() && chemical.isEmpty();
    }

    public ItemStack item() {
        return item;
    }

    public @Nullable FilterPreset preset() {
        return preset;
    }

    public FluidStack fluid() {
        return fluid;
    }

    public StoredChemical chemical() {
        return chemical;
    }

    /** Whether this belongs in a DampNull's filter. DeepNulls filter items, DampNulls filter what their tanks hold. */
    public boolean isForTanks() {
        return !fluid.isEmpty() || !chemical.isEmpty();
    }

    public Component displayName() {
        if (preset != null) {
            return preset.displayName();
        }
        if (!item.isEmpty()) {
            return item.getHoverName();
        }
        return fluid.isEmpty() ? chemical.getHoverName() : fluid.getHoverName();
    }

    /** Whether both entries stand for the same thing. Damage, enchantments and other data never count. */
    public boolean sameTarget(FilterEntry other) {
        if (isEmpty() || other.isEmpty()) {
            return false;
        }
        if (preset != null || other.preset != null) {
            return preset == other.preset;
        }
        return names(other.item) || names(other.fluid) || names(other.chemical);
    }

    boolean names(ItemStack stack) {
        return !item.isEmpty() && !stack.isEmpty() && ItemStack.isSameItem(item, stack);
    }

    boolean names(FluidStack stack) {
        return !fluid.isEmpty() && !stack.isEmpty() && FluidStack.isSameFluid(fluid, stack);
    }

    boolean names(StoredChemical stack) {
        return chemical.isSameChemical(stack);
    }

    CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (preset != null) {
            tag.putString(PRESET_TAG, preset.id());
        } else if (!item.isEmpty()) {
            tag.put(ITEM_TAG, item.saveOptional(registries));
        } else if (!fluid.isEmpty()) {
            CompoundTag fluidTag = new CompoundTag();
            fluidTag.putString(FLUID_ID_TAG, BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString());
            fluidTag.putInt(FLUID_AMOUNT_TAG, fluid.getAmount());
            tag.put(FLUID_TAG, fluidTag);
        } else if (!chemical.isEmpty()) {
            tag.put(CHEMICAL_TAG, chemical.save());
        }
        return tag;
    }

    static FilterEntry load(HolderLookup.Provider registries, CompoundTag tag) {
        if (tag.contains(PRESET_TAG, Tag.TAG_STRING)) {
            FilterPreset preset = FilterPreset.byName(tag.getString(PRESET_TAG));
            return preset == null ? EMPTY : of(preset);
        }
        if (tag.contains(ITEM_TAG)) {
            return of(ItemStack.parseOptional(registries, tag.getCompound(ITEM_TAG)));
        }
        if (tag.contains(FLUID_TAG)) {
            ResourceLocation id = ResourceLocation.tryParse(tag.getCompound(FLUID_TAG).getString(FLUID_ID_TAG));
            return id == null ? EMPTY : BuiltInRegistries.FLUID.getOptional(id)
                    .map(known -> of(new FluidStack(known, FluidType.BUCKET_VOLUME))).orElse(EMPTY);
        }
        return of(StoredChemical.load(tag.getCompound(CHEMICAL_TAG)));
    }
}
