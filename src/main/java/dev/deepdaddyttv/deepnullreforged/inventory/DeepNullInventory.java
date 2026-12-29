package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.api.StyleableNull;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.util.NbtCodecs;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import dev.deepdaddyttv.deepnullreforged.compat.fml.ModList;
import dev.deepdaddyttv.deepnullreforged.compat.items.IItemHandlerModifiable;
import dev.deepdaddyttv.deepnullreforged.compat.items.IItemHandler;
import dev.deepdaddyttv.deepnullreforged.compat.items.ItemStackHandler;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidType;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.capability.IFluidHandler;
import dev.deepdaddyttv.deepnullreforged.compat.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;

public class DeepNullInventory extends ItemStackHandler {
    private static final String ROOT_TAG = "DeepNull";
    private static final String ITEMS_TAG = "Inventory";
    private static final String STACK_TAG = "Stack";
    private static final String SLOT_TAG = "Slot";
    private static final String COUNT_TAG = "Count";
    private static final String SELECTED_TAG = "Selected";
    private static final String EXTRACTION_TAG = "ExtractionModes";
    private static final String CUSTOM_EXTRACTION_TAG = "CustomExtractionModes";
    private static final String VOID_LIMIT_TAG = "VoidLimits";
    private static final String PLACEMENT_TAG = "PlacementModes";
    private static final String TAG_MATCHING_TAG = "TagMatching";
    private static final String FUZZY_COMPONENTS_TAG = "FuzzyComponents";
    private static final String FUZZY_TAGS_TAG = "FuzzyTags";
    private static final String LOCKED_TAG = "Locked";
    private static final String UPGRADES_TAG = "Upgrades";
    private static final String AUTO_SMELT_FILTER_ITEMS_TAG = "AutoSmeltFilterItems";
    private static final String AUTO_SMELT_FILTER_MODE_TAG = "AutoSmeltFilterMode";
    private static final String CONTENT_MODE_TAG = "ContentMode";
    private static final String FLUIDS_TAG = "Fluids";
    private static final String CHEMICALS_TAG = "Chemicals";
    private static final String ENDER_MIRROR_ITEMS_TAG = "EnderMirrorItems";
    private static final String ENDER_MIRROR_FLUIDS_TAG = "EnderMirrorFluids";
    private static final String ENDER_MIRROR_CHEMICALS_TAG = "EnderMirrorChemicals";
    // Set on a Null that started an Ender channel from a Docking Station: it stays on that channel without a card.
    private static final String ENDER_CHANNEL_TAG = "EnderChannel";
    // Set while the installed Ender card doesn't work because its channel is no longer shared with who linked it.
    private static final String ENDER_CUT_OFF_TAG = "EnderCutOff";
    private static final String ENERGY_TAG = "Energy";
    private static final String CHARGING_TAG = "Charging";
    private static final String TRANSFER_LOCKED_TAG = "TransferLocked";
    private static final String TRANSFER_MODE_TAG = "TransferMode";
    private static final String TRANSFER_DIRECTION_TAG = "TransferDirection";
    private static final String AUTO_PICKUP_TAG = "AutoPickup";
    private static final String AUTO_FEEDING_TAG = "AutoFeeding";
    private static final String AUTO_SMELTING_TAG = "AutoSmelting";
    private static final String STONE_GENERATOR_VARIANT_TAG = "StoneGeneratorVariant";
    private static final String STONEWORKS_AMOUNT_TAG = "StoneworksAmount";
    private static final String STONEWORKS_MONITOR_TAG = "StoneworksMonitor";
    private static final String STONEWORKS_CURSOR_TAG = "StoneworksCursor";
    private static final String FRAME_COLOR_TAG = "FrameColor";
    private static final String GLASS_COLOR_TAG = "GlassColor";
    private static final String STYLE_VARIANT_TAG = "StyleVariant";
    private static final String TRIM_PATTERN_TAG = "TrimPattern";
    private static final String TRIM_COLOR_TAG = "TrimColor";
    private static final String SPONGE_ENABLED_TAG = "SpongeEnabled";
    private static final int FILTER_SLOT_COUNT = 27;
    private static final int CREATIVE_DISPLAY_ENERGY = Integer.MAX_VALUE / 2;
    private static final int CREATIVE_DISPLAY_FLUID = Integer.MAX_VALUE / 2;
    private static final int DEFAULT_STONEWORKS_AMOUNT = 1;
    private static final int MAX_STONEWORKS_AMOUNT = Integer.MAX_VALUE;
    private static final int DEFAULT_STYLE_COLOR = 0xFFFFFF;
    private static final int[] DEFAULT_DEEPNULL_GLASS_COLORS = {
            0xC62121,
            0x3A63CF,
            0xEBEBEB,
            0xEAE31C,
            0x29AFCE,
            0x0FDD74,
            0x9718E4
    };
    private static final int[] DEFAULT_DAMPNULL_GLASS_COLORS = {
            0xC82A2A,
            0x4269D1,
            0xEBEBEB,
            0xEBE428,
            0x34B3D0,
            0x1BDE7B,
            0x9C24E5
    };

    private final DeepNullTier tier;
    private final ItemStack backingStack;
    private final Supplier<HolderLookup.Provider> registriesSupplier;
    private final @Nullable Runnable changeListener;
    /** A scratch copy for trying inserts out: it reads a linked Ender channel but never writes to it. */
    private boolean simulationOnly;
    private final boolean fluidOnly;
    private final ItemExtractionMode[] extractionModes;
    private final int[] customExtractionAmounts;
    /** How many items a slot keeps before it destroys more of them, or 0 to fill up to the tier's capacity. */
    private final int[] voidLimits;
    private final ItemPlacementMode[] placementModes;
    private final boolean[] tagMatchingModes;
    private final boolean[] fuzzyIgnoreComponents;
    private final String[] fuzzyTags;
    private final UpgradeItemHandler upgradeHandler;
    private final NullFilter filter;
    private final NonNullList<ItemStack> autoSmeltFilterStacks;
    private final NonNullList<FluidStack> fluidStacks;
    private final NonNullList<StoredChemical> chemicalStacks;

    private int selectedSlot = -1;
    private boolean locked;
    private DeepNullFilterMode autoSmeltFilterMode = DeepNullFilterMode.BLACKLIST;
    private DeepNullContentMode contentMode = DeepNullContentMode.ITEMS;
    private StoneGeneratorVariant stoneGeneratorVariant = StoneGeneratorVariant.COBBLESTONE;
    private int storedEnergy;
    private boolean chargingEnabled;
    private TransferOutputMode transferOutputMode = defaultTransferOutputMode();
    private TransferDirectionMode transferDirectionMode = TransferDirectionMode.OMNIDIRECTIONAL;
    private boolean autoPickupEnabled = DeepNullConfig.defaultAutoPickupEnabled();
    private boolean autoFeedingEnabled = DeepNullConfig.defaultAutoFeedingEnabled();
    private boolean autoSmeltingEnabled = DeepNullConfig.defaultAutoSmeltingEnabled();
    private boolean spongeEnabled = true;
    private int stoneworksTargetStacks = DeepNullConfig.defaultStoneworksAmount();
    private final boolean[] stoneworksMonitoring = new boolean[StoneworksMaterial.values().length];
    private int stoneworksCursor;
    private int frameColor = DEFAULT_STYLE_COLOR;
    private int glassColor = DEFAULT_STYLE_COLOR;
    private StyleGlassVariant styleVariant = StyleGlassVariant.DEFAULT;
    private NullTrimPattern trimPattern = NullTrimPattern.NONE;
    private int trimColor = NullTrimPattern.DEFAULT_COLOR;
    private boolean pendingLinkCleanup;
    // The channel this Null started from a dock, if any. A Null with a linked card uses the card's channel instead.
    private @Nullable UUID originChannel;
    // True while the storage lists hold a channel's contents instead of this Null's own.
    private boolean showingLinkedStorage;
    // The channel the lists hold. Whether its card may use it is only checked when it is read, so what was taken
    // from the lists is always written back to it.
    private @Nullable UUID shownChannel;
    private boolean enderCutOff;

    public DeepNullInventory(DeepNullTier tier, ItemStack backingStack, @Nullable HolderLookup.Provider registries, @Nullable Runnable changeListener) {
        this(tier, backingStack, () -> registries, changeListener);
    }

    public DeepNullInventory(
            DeepNullTier tier,
            ItemStack backingStack,
            Supplier<HolderLookup.Provider> registriesSupplier,
            @Nullable Runnable changeListener
    ) {
        super(tier.slotCount());
        this.tier = tier;
        this.backingStack = backingStack;
        this.registriesSupplier = registriesSupplier;
        this.changeListener = changeListener;
        this.fluidOnly = backingStack.getItem() instanceof DampNullItem;
        this.frameColor = defaultFrameColor();
        this.glassColor = defaultGlassColor();
        this.styleVariant = StyleGlassVariant.DEFAULT;
        this.extractionModes = new ItemExtractionMode[getSlots()];
        this.customExtractionAmounts = new int[getSlots()];
        this.voidLimits = new int[getSlots()];
        this.placementModes = new ItemPlacementMode[getSlots()];
        this.tagMatchingModes = new boolean[getSlots()];
        this.fuzzyIgnoreComponents = new boolean[getSlots()];
        this.fuzzyTags = new String[getSlots()];
        Arrays.fill(this.fuzzyTags, "");
        this.upgradeHandler = new UpgradeItemHandler();
        this.filter = new NullFilter(fluidOnly);
        this.autoSmeltFilterStacks = NonNullList.withSize(FILTER_SLOT_COUNT, ItemStack.EMPTY);
        this.fluidStacks = NonNullList.withSize(initialFluidSlotCount(), FluidStack.EMPTY);
        this.chemicalStacks = NonNullList.withSize(initialFluidSlotCount(), StoredChemical.EMPTY);
        Arrays.fill(this.extractionModes, ItemExtractionMode.KEEP_1);
        Arrays.fill(this.placementModes, ItemPlacementMode.KEEP_1);
        Arrays.fill(this.stoneworksMonitoring, true);
        load();
        if (pendingLinkCleanup) {
            pendingLinkCleanup = false;
            save();
        }
    }

    public static DeepNullInventory client(DeepNullTier tier) {
        return new DeepNullInventory(tier, ItemStack.EMPTY, () -> null, null);
    }

    private static TransferOutputMode defaultTransferOutputMode() {
        return DeepNullConfig.defaultTransferLocked() ? TransferOutputMode.LOCKED : TransferOutputMode.ALL;
    }

    private static TransferOutputMode readTransferOutputMode(CompoundTag root) {
        if (hasNumeric(root, TRANSFER_MODE_TAG)) {
            return TransferOutputMode.byId(root.getIntOr(TRANSFER_MODE_TAG, TransferOutputMode.ALL.ordinal()));
        }
        if (root.getBooleanOr(TRANSFER_LOCKED_TAG, false)) {
            return TransferOutputMode.LOCKED;
        }
        return defaultTransferOutputMode();
    }

    private static TransferDirectionMode readTransferDirectionMode(CompoundTag root) {
        if (hasNumeric(root, TRANSFER_DIRECTION_TAG)) {
            return TransferDirectionMode.byId(root.getIntOr(TRANSFER_DIRECTION_TAG, TransferDirectionMode.OMNIDIRECTIONAL.ordinal()));
        }
        return TransferDirectionMode.OMNIDIRECTIONAL;
    }

    public static StyleRenderData readStyleRenderData(ItemStack stack, DeepNullTier tier, boolean fluidOnly) {
        CompoundTag root = getRootTagView(stack);
        boolean hasFrameOverride = root != null && hasNumeric(root, FRAME_COLOR_TAG);
        boolean hasGlassOverride = root != null && hasNumeric(root, GLASS_COLOR_TAG);
        int defaultFrame = stack.getItem() instanceof StyleableNull addOn ? addOnFrameColor(addOn, stack) : defaultFrameColor(tier, fluidOnly);
        return new StyleRenderData(
                hasFrameOverride || hasGlassOverride,
                root == null ? StyleGlassVariant.DEFAULT : StyleGlassVariant.byId(root.getStringOr(STYLE_VARIANT_TAG, "")),
                hasFrameOverride ? sanitizeStyleColor(root.getIntOr(FRAME_COLOR_TAG, defaultFrame)) : defaultFrame,
                hasGlassOverride ? sanitizeStyleColor(root.getIntOr(GLASS_COLOR_TAG, defaultGlassColor(tier, fluidOnly))) : defaultGlassColor(tier, fluidOnly),
                root == null ? NullTrimPattern.NONE : NullTrimPattern.byId(root.getStringOr(TRIM_PATTERN_TAG, NullTrimPattern.NONE.id())),
                root == null ? NullTrimPattern.DEFAULT_COLOR : sanitizeStyleColor(root.getIntOr(TRIM_COLOR_TAG, NullTrimPattern.DEFAULT_COLOR))
        );
    }

    /** The tier behind the default colours of anything the Style tab can colour, or null for other items. */
    public static @Nullable DeepNullTier styleTier(ItemStack stack) {
        if (stack.getItem() instanceof DeepNullItem item) {
            return item.tier();
        }
        return stack.getItem() instanceof StyleableNull item ? item.styleTier(stack) : null;
    }

    /** {@link #readStyleRenderData(ItemStack, DeepNullTier, boolean)} for anything the Style tab can colour, or null for other items. */
    public static @Nullable StyleRenderData readStyleRenderData(ItemStack stack) {
        DeepNullTier tier = styleTier(stack);
        return tier == null ? null : readStyleRenderData(stack, tier, stack.getItem() instanceof DampNullItem);
    }

    /**
     * Sets the colours and trim of an add-on's Null. Only the style is written: the rest of a DeepNull's data has no
     * meaning there. Default values are left out, so a reset item is the same as a new one.
     */
    public static void writeAddOnStyle(ItemStack stack, int frameColor, int glassColor, NullTrimPattern trim, int trimColor) {
        DeepNullTier tier = styleTier(stack);
        if (tier == null || !(stack.getItem() instanceof StyleableNull addOn) || stack.getItem() instanceof DeepNullItem) {
            return;
        }
        int defaultFrame = addOnFrameColor(addOn, stack);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            CompoundTag root = hasCompound(tag, ROOT_TAG) ? tag.getCompoundOrEmpty(ROOT_TAG) : new CompoundTag();
            putUnlessDefault(root, FRAME_COLOR_TAG, sanitizeStyleColor(frameColor), defaultFrame);
            putUnlessDefault(root, GLASS_COLOR_TAG, sanitizeStyleColor(glassColor), defaultGlassColor(tier, false));
            if (trim == NullTrimPattern.NONE) {
                root.remove(TRIM_PATTERN_TAG);
                root.remove(TRIM_COLOR_TAG);
            } else {
                root.putString(TRIM_PATTERN_TAG, trim.id());
                root.putInt(TRIM_COLOR_TAG, sanitizeStyleColor(trimColor));
            }
            if (root.isEmpty()) {
                tag.remove(ROOT_TAG);
            } else {
                tag.put(ROOT_TAG, root);
            }
        });
    }

    public static void resetAddOnStyle(ItemStack stack) {
        DeepNullTier tier = styleTier(stack);
        if (tier != null && stack.getItem() instanceof StyleableNull addOn) {
            writeAddOnStyle(stack, addOnFrameColor(addOn, stack), defaultGlassColor(tier, false), NullTrimPattern.NONE, NullTrimPattern.DEFAULT_COLOR);
        }
    }

    private static void putUnlessDefault(CompoundTag root, String key, int value, int defaultValue) {
        if (value == defaultValue) {
            root.remove(key);
        } else {
            root.putInt(key, value);
        }
    }

    /** The Style glass colour set on this Null, or -1 when it keeps its default glass. */
    public static int getGlassOverride(ItemStack stack) {
        CompoundTag root = getRootTagView(stack);
        if (root == null || !hasNumeric(root, GLASS_COLOR_TAG)) {
            return -1;
        }
        return sanitizeStyleColor(root.getIntOr(GLASS_COLOR_TAG, DEFAULT_STYLE_COLOR)) & 0xFFFFFF;
    }

    /** {@link #getGlassOverride(ItemStack)} for the Null this inventory belongs to. */
    public int getGlassOverride() {
        return backingStack == null || backingStack.isEmpty() ? -1 : getGlassOverride(backingStack);
    }

    public static boolean hasCustomStyle(ItemStack stack) {
        return hasColorOverrides(stack) || getStyleVariant(stack) != StyleGlassVariant.DEFAULT;
    }

    public static boolean hasColorOverrides(ItemStack stack) {
        CompoundTag root = getRootTagView(stack);
        if (root == null) {
            return false;
        }
        return hasNumeric(root, FRAME_COLOR_TAG) || hasNumeric(root, GLASS_COLOR_TAG);
    }

    public static NullTrimPattern getTrimPattern(ItemStack stack) {
        CompoundTag root = getRootTagView(stack);
        if (root == null) {
            return NullTrimPattern.NONE;
        }
        return NullTrimPattern.byId(root.getStringOr(TRIM_PATTERN_TAG, NullTrimPattern.NONE.id()));
    }

    public static StyleGlassVariant getStyleVariant(ItemStack stack) {
        CompoundTag root = getRootTagView(stack);
        if (root == null) {
            return StyleGlassVariant.DEFAULT;
        }
        return StyleGlassVariant.byId(root.getStringOr(STYLE_VARIANT_TAG, ""));
    }

    /**
     * Cheaply checks whether any of the given upgrades are installed, without decoding the
     * storage/filter/fluid data. Intended for capability-provider gating, where the answer is
     * "no" far more often than "yes" and callers outside this mod may probe it constantly.
     */
    public static boolean peekHasAnyUpgrade(ItemStack stack, DeepNullUpgradeType... types) {
        CompoundTag root = getRootTagView(stack);
        if (root == null) {
            return false;
        }
        for (DeepNullUpgradeType type : types) {
            if (type == DeepNullUpgradeType.ENDER && root.contains(ENDER_CHANNEL_TAG)) {
                return true;
            }
            if (DisabledItems.switchesOff(type)) {
                continue;
            }
            ItemStack upgradeStack = peekUpgradeEntry(root, type.slot());
            if (!upgradeStack.isEmpty() && upgradeStack.getItem() instanceof DeepNullUpgradeItem upgradeItem && upgradeItem.type() == type) {
                return true;
            }
        }
        return false;
    }

    /**
     * Looks up just the currently-selected slot's contents for rendering, without decoding the
     * rest of the storage/filter/fluid data. Safe to call every frame.
     */
    public static SelectedRenderPreview peekSelectedForRender(ItemStack stack, boolean fluidOnly) {
        CompoundTag root = getRootTagView(stack);
        if (root == null) {
            return SelectedRenderPreview.EMPTY;
        }

        int selectedSlot = root.getIntOr(SELECTED_TAG, -1);
        if (selectedSlot < 0) {
            return SelectedRenderPreview.EMPTY;
        }

        DeepNullContentMode contentMode = fluidOnly
                ? DeepNullContentMode.FLUIDS
                : DeepNullContentMode.byId(root.getIntOr(CONTENT_MODE_TAG, DeepNullContentMode.ITEMS.ordinal()));

        if (contentMode == DeepNullContentMode.FLUIDS) {
            boolean linked = isEnderMirrorLinked(root);
            String fluidsKey = linked ? ENDER_MIRROR_FLUIDS_TAG : FLUIDS_TAG;
            String chemicalsKey = linked ? ENDER_MIRROR_CHEMICALS_TAG : CHEMICALS_TAG;
            FluidStack fluid = peekFluidEntry(root.getListOrEmpty(fluidsKey), selectedSlot);
            StoredChemical chemical = fluid.isEmpty() ? peekChemicalEntry(root.getListOrEmpty(chemicalsKey), selectedSlot) : StoredChemical.EMPTY;
            return new SelectedRenderPreview(contentMode, selectedSlot, ItemStack.EMPTY, fluid, chemical);
        }

        String itemsKey = isEnderMirrorLinked(root) ? ENDER_MIRROR_ITEMS_TAG : ITEMS_TAG;
        ItemStack itemStack = peekStoredItemEntry(peekItemsList(root, itemsKey), selectedSlot);
        return new SelectedRenderPreview(contentMode, selectedSlot, itemStack, FluidStack.EMPTY, StoredChemical.EMPTY);
    }

    /**
     * Mirrors readPrimaryStorageFromRoot's fallback: items were historically stored as a compound
     * wrapping a nested "Items" list before migrating to a plain top-level list. Peek callers need
     * to recognize both, the same as a full load does, or pre-migration stacks read back empty.
     */
    private static Tag peekItemsList(CompoundTag root, String itemsKey) {
        if (hasList(root, itemsKey)) {
            return root.getListOrEmpty(itemsKey);
        }
        if (hasCompound(root, itemsKey)) {
            return root.getCompoundOrEmpty(itemsKey).getListOrEmpty("Items");
        }
        return new ListTag();
    }

    /** Whether this Null's contents live in an Ender channel or mirror rather than in the stack itself. */
    public static boolean isEnderLinked(ItemStack stack) {
        CompoundTag root = getRootTagView(stack);
        return root != null && isEnderMirrorLinked(root);
    }

    private static boolean isEnderMirrorLinked(CompoundTag root) {
        ItemStack enderUpgrade = peekUpgradeEntry(root, DeepNullUpgradeType.ENDER.slot());
        return root.contains(ENDER_CHANNEL_TAG)
                || (!enderUpgrade.isEmpty() && EnderUpgradeItem.isLinked(enderUpgrade) && !root.getBooleanOr(ENDER_CUT_OFF_TAG, false));
    }

    /**
     * Upgrades are saved by the upgrade handler as {"Items": [{Slot, ...item}]}, with each item
     * encoded inline next to its slot, so peek them in that layout.
     */
    private static ItemStack peekUpgradeEntry(CompoundTag root, int slot) {
        if (slot < 0) {
            return ItemStack.EMPTY;
        }
        ListTag items = root.getCompoundOrEmpty(UPGRADES_TAG).getListOrEmpty("Items");
        for (int i = 0; i < items.size(); i++) {
            CompoundTag entry = items.getCompoundOrEmpty(i);
            if (entry.getIntOr(SLOT_TAG, -1) != slot) {
                continue;
            }
            HolderLookup.Provider registries = dev.deepdaddyttv.deepnullreforged.registry.ModCapabilities.currentRegistries();
            if (registries == null) {
                return ItemStack.EMPTY;
            }
            CompoundTag itemTag = entry.copy();
            itemTag.remove(SLOT_TAG);
            try {
                return NbtCodecs.decodeItemStack(registries, itemTag);
            } catch (RuntimeException exception) {
                return ItemStack.EMPTY;
            }
        }
        return ItemStack.EMPTY;
    }


    private static ItemStack peekStoredItemEntry(Tag storedList, int slot) {
        if (slot < 0 || !(storedList instanceof ListTag listTag)) {
            return ItemStack.EMPTY;
        }
        for (int i = 0; i < listTag.size(); i++) {
            CompoundTag entry = listTag.getCompoundOrEmpty(i);
            if (entry.getIntOr(SLOT_TAG, -1) != slot) {
                continue;
            }
            ItemStack stack;
            try {
                stack = readItemValue(entry, STACK_TAG);
            } catch (RuntimeException exception) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
            int storedCount = hasNumeric(entry, COUNT_TAG) ? entry.getIntOr(COUNT_TAG, stack.getCount()) : stack.getCount();
            if (storedCount <= 0) {
                return ItemStack.EMPTY;
            }
            stack.setCount(storedCount);
            return stack;
        }
        return ItemStack.EMPTY;
    }

    private static FluidStack peekFluidEntry(Tag storedList, int slot) {
        if (slot < 0 || !(storedList instanceof ListTag listTag)) {
            return FluidStack.EMPTY;
        }
        for (int i = 0; i < listTag.size(); i++) {
            CompoundTag entry = listTag.getCompoundOrEmpty(i);
            if (entry.getIntOr(SLOT_TAG, -1) == slot) {
                try {
                    return readFluidValue(entry, STACK_TAG);
                } catch (RuntimeException exception) {
                    return FluidStack.EMPTY;
                }
            }
        }
        return FluidStack.EMPTY;
    }

    private static StoredChemical peekChemicalEntry(Tag storedList, int slot) {
        if (slot < 0 || !(storedList instanceof ListTag listTag)) {
            return StoredChemical.EMPTY;
        }
        for (int i = 0; i < listTag.size(); i++) {
            CompoundTag entry = listTag.getCompoundOrEmpty(i);
            if (entry.getIntOr(SLOT_TAG, -1) == slot) {
                try {
                    return StoredChemical.load(entry.getCompoundOrEmpty(STACK_TAG));
                } catch (RuntimeException exception) {
                    return StoredChemical.EMPTY;
                }
            }
        }
        return StoredChemical.EMPTY;
    }

    public record SelectedRenderPreview(DeepNullContentMode contentMode, int selectedSlot, ItemStack itemStack, FluidStack fluidStack, StoredChemical chemicalStack) {
        public static final SelectedRenderPreview EMPTY = new SelectedRenderPreview(DeepNullContentMode.ITEMS, -1, ItemStack.EMPTY, FluidStack.EMPTY, StoredChemical.EMPTY);
    }

    public DeepNullTier tier() {
        return tier;
    }

    public ItemStack backingStack() {
        return backingStack;
    }

    public boolean isFluidOnly() {
        return fluidOnly;
    }

    public boolean supportsLocking() {
        return tier.creative();
    }

    public IItemHandlerModifiable getUpgradeHandler() {
        return upgradeHandler;
    }

    public boolean supportsUpgrade(DeepNullUpgradeType type) {
        return type.isSupportedBy(tier, fluidOnly);
    }

    /** Whether the upgrade is installed and allowed to work. */
    public boolean hasUpgrade(DeepNullUpgradeType type) {
        return hasInstalledUpgrade(type) && !DisabledItems.switchesOff(type);
    }

    /**
     * Whether the upgrade is in its slot, also when the server has disabled it. What is saved goes by this, so a
     * disabled upgrade gets its settings and energy back once it is allowed again.
     */
    public boolean hasInstalledUpgrade(DeepNullUpgradeType type) {
        return stackHasUpgrade(type, upgradeHandler.getStackInSlot(type.slot()));
    }

    private boolean hasInstalledEnergyUpgrade() {
        return hasInstalledUpgrade(DeepNullUpgradeType.ENERGY) || hasInstalledUpgrade(DeepNullUpgradeType.DEEP_ENERGY);
    }

    public boolean supportsFiltering() {
        return hasUpgrade(DeepNullUpgradeType.FILTER);
    }

    /** The Filter Upgrade's lists. Change them through {@link #setFilterEntry} and {@link #setFilterOthersAllowed}. */
    public NullFilter getFilter() {
        return filter;
    }

    public boolean setFilterEntry(FilterList list, int slot, FilterEntry entry) {
        if (!supportsFiltering() || !filter.set(list, slot, entry)) {
            return false;
        }
        save();
        return true;
    }

    public void setFilterOthersAllowed(boolean allowed) {
        if (!supportsFiltering()) {
            return;
        }
        filter.setOthersAllowed(allowed);
        save();
    }

    /**
     * Whether the filter destroys this item when it is picked up or pushed into the docked Null. A locked Null leaves
     * everything alone, and Nulls are never destroyed.
     */
    public boolean discardsItem(ItemStack stack) {
        return canDiscard() && !fluidOnly && !stack.isEmpty() && !(stack.getItem() instanceof DeepNullItem)
                && !(stack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.api.DockableNull) && filter.discards(stack);
    }

    /** Whether the filter destroys this fluid when it is picked up or piped in. */
    public boolean discardsFluid(FluidStack stack) {
        return canDiscard() && acceptsNormalFluids() && !stack.isEmpty() && filter.discards(stack);
    }

    private boolean canDiscard() {
        return supportsFiltering() && !isTransferLocked() && !(supportsLocking() && locked);
    }

    /** Whether the filter lets this fluid in, whatever room the tanks have. */
    public boolean passesFilter(FluidStack stack) {
        return !supportsFiltering() || stack.isEmpty() || filter.stores(stack);
    }

    private boolean passesFilter(StoredChemical stack) {
        return !supportsFiltering() || stack.isEmpty() || filter.stores(stack);
    }

    public boolean supportsAutoSmeltFiltering() {
        return hasAutoSmeltingUpgrade();
    }

    public DeepNullFilterMode getAutoSmeltFilterMode() {
        return normalizeAutoSmeltFilterMode(autoSmeltFilterMode);
    }

    public void setAutoSmeltFilterMode(DeepNullFilterMode mode) {
        if (!supportsAutoSmeltFiltering()) {
            return;
        }
        autoSmeltFilterMode = normalizeAutoSmeltFilterMode(mode);
        save();
    }

    public ItemStack getAutoSmeltFilterStack(int slot) {
        validateFilterSlot(slot);
        return autoSmeltFilterStacks.get(slot);
    }

    public void setAutoSmeltFilterStack(int slot, ItemStack stack) {
        validateFilterSlot(slot);
        if (!supportsAutoSmeltFiltering()) {
            return;
        }
        if (stack.isEmpty() || stack.getItem() instanceof DeepNullItem) {
            autoSmeltFilterStacks.set(slot, ItemStack.EMPTY);
        } else {
            autoSmeltFilterStacks.set(slot, stack.copyWithCount(1));
        }
        save();
    }

    public DeepNullContentMode getContentMode() {
        return fluidOnly ? DeepNullContentMode.FLUIDS : contentMode;
    }

    public boolean isFluidMode() {
        return getContentMode() == DeepNullContentMode.FLUIDS && supportsFluidStorage();
    }

    public void setContentMode(DeepNullContentMode mode) {
        if (fluidOnly) {
            contentMode = DeepNullContentMode.FLUIDS;
            if (selectedSlot < 0 && getFluidSlotCount() > 0) {
                selectedSlot = 0;
            }
            save();
            return;
        }
        contentMode = DeepNullContentMode.ITEMS;
        if (selectedSlot >= 0 && getStackInSlot(selectedSlot).isEmpty()) {
            selectedSlot = findFirstOccupiedSlot();
            save();
        }
    }

    public int getFilterSlotCount() {
        return FILTER_SLOT_COUNT;
    }

    public FluidStack getStoredFluid() {
        return getSelectedFluid();
    }

    public boolean hasFluidUpgrade() {
        return fluidOnly || hasUpgrade(DeepNullUpgradeType.FLUID);
    }

    public boolean supportsFluidStorage() {
        return fluidOnly;
    }

    public boolean acceptsNormalFluids() {
        return supportsFluidStorage() && !hasGasUpgrade();
    }

    public boolean supportsChemicalStorage() {
        return fluidOnly && hasGasUpgrade() && !DisabledItems.isDisabled(DeepNullUpgradeType.GAS) && DeepNullConfig.isChemicalStorageAvailable();
    }

    public int getFluidCapacity() {
        return supportsFluidStorage() ? tier.fluidCapacity() : 0;
    }

    public int getFluidSlotCount() {
        return fluidStacks.size();
    }

    public FluidStack getFluidInSlot(int slot) {
        validateSlotIndex(slot);
        return displayedFluid(fluidStacks.get(slot));
    }

    public List<FluidStack> copyFluidStacks() {
        List<FluidStack> copy = new ArrayList<>(fluidStacks.size());
        for (FluidStack fluidStack : fluidStacks) {
            copy.add(fluidStack.isEmpty() ? FluidStack.EMPTY : fluidStack.copy());
        }
        return List.copyOf(copy);
    }

    public StoredChemical getChemicalInSlot(int slot) {
        validateSlotIndex(slot);
        return displayedChemical(chemicalStacks.get(slot));
    }

    public List<StoredChemical> copyChemicalStacks() {
        List<StoredChemical> copy = new ArrayList<>(chemicalStacks.size());
        for (StoredChemical chemicalStack : chemicalStacks) {
            copy.add(chemicalStack.copy());
        }
        return List.copyOf(copy);
    }

    public void replaceFluidContents(List<FluidStack> fluids, List<StoredChemical> chemicals) {
        int fluidCount = fluids == null ? 0 : fluids.size();
        int chemicalCount = chemicals == null ? 0 : chemicals.size();
        for (int slot = 0; slot < fluidStacks.size(); slot++) {
            FluidStack fluidStack = slot < fluidCount ? fluids.get(slot) : FluidStack.EMPTY;
            StoredChemical chemicalStack = slot < chemicalCount ? chemicals.get(slot) : StoredChemical.EMPTY;
            fluidStacks.set(slot, fluidStack == null || fluidStack.isEmpty() ? FluidStack.EMPTY : fluidStack.copy());
            chemicalStacks.set(slot, chemicalStack == null ? StoredChemical.EMPTY : chemicalStack.copy());
        }
    }

    public boolean hasChemicalInSlot(int slot) {
        validateSlotIndex(slot);
        return !chemicalStacks.get(slot).isEmpty();
    }

    public boolean hasFluidInSlot(int slot) {
        validateSlotIndex(slot);
        return !fluidStacks.get(slot).isEmpty();
    }

    public FluidStack getSelectedFluid() {
        if (selectedSlot < 0 || selectedSlot >= fluidStacks.size()) {
            return FluidStack.EMPTY;
        }
        return displayedFluid(fluidStacks.get(selectedSlot));
    }

    public StoredChemical getSelectedChemical() {
        if (selectedSlot < 0 || selectedSlot >= chemicalStacks.size()) {
            return StoredChemical.EMPTY;
        }
        return displayedChemical(chemicalStacks.get(selectedSlot));
    }

    public boolean hasAnyFluid() {
        for (FluidStack fluidStack : fluidStacks) {
            if (!fluidStack.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public boolean hasAnyChemical() {
        if (!supportsChemicalStorage()) {
            return false;
        }
        for (StoredChemical chemicalStack : chemicalStacks) {
            if (!chemicalStack.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public void reloadFromBacking() {
        load();
    }

    public int findMatchingFluidSlot(FluidStack stack) {
        if (!supportsFluidStorage() || stack.isEmpty()) {
            return -1;
        }

        for (int slot = 0; slot < fluidStacks.size(); slot++) {
            FluidStack existing = fluidStacks.get(slot);
            if (!existing.isEmpty() && FluidStack.isSameFluidSameComponents(existing, stack)) {
                return slot;
            }
        }
        return -1;
    }

    public int findFirstEmptyFluidSlot() {
        if (!supportsFluidStorage()) {
            return -1;
        }
        for (int slot = 0; slot < fluidStacks.size(); slot++) {
            if (isTankEmpty(slot)) {
                return slot;
            }
        }
        return -1;
    }

    public int findMatchingChemicalSlot(StoredChemical stack) {
        if (!supportsChemicalStorage() || stack.isEmpty()) {
            return -1;
        }

        for (int slot = 0; slot < chemicalStacks.size(); slot++) {
            StoredChemical existing = chemicalStacks.get(slot);
            if (!existing.isEmpty() && existing.isSameChemical(stack)) {
                return slot;
            }
        }
        return -1;
    }

    public int findFirstEmptyChemicalSlot() {
        return findFirstEmptyFluidSlot();
    }

    public int findChemicalInsertSlot(StoredChemical stack) {
        int matchingSlot = findMatchingChemicalSlot(stack);
        if (matchingSlot >= 0) {
            return matchingSlot;
        }
        if (selectedSlot >= 0 && selectedSlot < chemicalStacks.size() && isTankEmpty(selectedSlot)) {
            return selectedSlot;
        }
        return findFirstEmptyChemicalSlot();
    }

    public int findFluidPickupSlot(FluidStack stack) {
        if (!supportsFluidStorage() || stack.isEmpty()) {
            return -1;
        }

        if (selectedSlot >= 0 && selectedSlot < fluidStacks.size() && canInsertFluidIntoSlot(selectedSlot, stack)) {
            FluidStack selectedFluid = fluidStacks.get(selectedSlot);
            if (!selectedFluid.isEmpty() && FluidStack.isSameFluidSameComponents(selectedFluid, stack)) {
                return selectedSlot;
            }
        }

        for (int slot = 0; slot < fluidStacks.size(); slot++) {
            if (slot == selectedSlot || !canInsertFluidIntoSlot(slot, stack)) {
                continue;
            }
            FluidStack existing = fluidStacks.get(slot);
            if (!existing.isEmpty() && FluidStack.isSameFluidSameComponents(existing, stack)) {
                return slot;
            }
        }

        // A full tank of this fluid still claims it, so the pickup voids the overflow (when voiding is on)
        // instead of starting a second tank of the same fluid. Matches NeoForge.
        int fullMatch = findMatchingFluidSlot(stack);
        if (fullMatch >= 0) {
            return fullMatch;
        }

        if (selectedSlot >= 0 && selectedSlot < fluidStacks.size() && isTankEmpty(selectedSlot)) {
            return selectedSlot;
        }
        return -1;
    }

    public int findFluidInsertSlot(FluidStack stack) {
        if (!acceptsNormalFluids() || !passesFilter(stack)) {
            return -1;
        }
        int pickupSlot = findFluidPickupSlot(stack);
        if (pickupSlot >= 0) {
            return pickupSlot;
        }
        return findFirstEmptyFluidSlot();
    }

    private boolean canInsertFluidIntoSlot(int slot, FluidStack stack) {
        if (!supportsFluidStorage() || stack.isEmpty() || slot < 0 || slot >= fluidStacks.size()) {
            return false;
        }
        if (!chemicalStacks.get(slot).isEmpty()) {
            return false;
        }

        FluidStack existing = fluidStacks.get(slot);
        if (existing.isEmpty()) {
            return true;
        }
        if (!FluidStack.isSameFluidSameComponents(existing, stack)) {
            return false;
        }
        return tier.creative() || existing.getAmount() < getFluidCapacity();
    }

    public int fillFluid(FluidStack resource, boolean simulate) {
        if (!acceptsNormalFluids() || resource.isEmpty()) {
            return 0;
        }
        int remaining = resource.getAmount();
        int filled = 0;

        for (int slot = 0; slot < getFluidSlotCount() && remaining > 0; slot++) {
            FluidStack existing = fluidStacks.get(slot);
            if (existing.isEmpty() || !FluidStack.isSameFluidSameComponents(existing, resource)) {
                continue;
            }
            int slotFilled = fillFluid(slot, resource.copyWithAmount(remaining), simulate);
            remaining -= slotFilled;
            filled += slotFilled;
        }

        for (int slot = 0; slot < getFluidSlotCount() && remaining > 0; slot++) {
            if (!isTankEmpty(slot)) {
                continue;
            }
            int slotFilled = fillFluid(slot, resource.copyWithAmount(remaining), simulate);
            remaining -= slotFilled;
            filled += slotFilled;
        }

        return filled;
    }

    /** True when a tank already holding this fluid still has room. */
    public boolean hasMatchingFluidSlotWithRoom(FluidStack resource) {
        return !resource.isEmpty() && fillExistingFluidSlotsOnly(resource.copyWithAmount(1), true) > 0;
    }

    public int fillExistingFluidSlotsOnly(FluidStack resource, boolean simulate) {
        if (!acceptsNormalFluids() || resource.isEmpty()) {
            return 0;
        }

        int remaining = resource.getAmount();
        int filled = 0;

        for (int slot = 0; slot < getFluidSlotCount() && remaining > 0; slot++) {
            FluidStack existing = fluidStacks.get(slot);
            if (existing.isEmpty() || !FluidStack.isSameFluidSameComponents(existing, resource)) {
                continue;
            }
            int slotFilled = fillFluid(slot, resource.copyWithAmount(remaining), simulate);
            remaining -= slotFilled;
            filled += slotFilled;
        }

        return filled;
    }

    public int fillFluid(int slot, FluidStack resource, boolean simulate) {
        return passesFilter(resource) ? restoreFluid(slot, resource, simulate) : 0;
    }

    /** Fills a tank without asking the filter: for fluid that came out of it a moment ago and has to go back. */
    private int restoreFluid(int slot, FluidStack resource, boolean simulate) {
        validateSlotIndex(slot);
        if (!acceptsNormalFluids() || resource.isEmpty()) {
            return 0;
        }

        FluidStack existing = fluidStacks.get(slot);
        if (!chemicalStacks.get(slot).isEmpty()) {
            return 0;
        }
        if (!existing.isEmpty() && !FluidStack.isSameFluidSameComponents(existing, resource)) {
            return 0;
        }

        if (tier.creative()) {
            if (!simulate && existing.isEmpty()) {
                fluidStacks.set(slot, resource.copyWithAmount(FluidType.BUCKET_VOLUME));
                save();
            }
            return resource.getAmount();
        }

        int capacity = getFluidCapacity();
        if (capacity <= 0) {
            return 0;
        }

        int storedAmount = existing.isEmpty() ? 0 : existing.getAmount();
        int filled = Math.min(capacity - storedAmount, resource.getAmount());
        if (filled <= 0) {
            return 0;
        }

        if (!simulate) {
            if (existing.isEmpty()) {
                fluidStacks.set(slot, resource.copyWithAmount(filled));
            } else {
                existing.grow(filled);
            }
            save();
        }

        return filled;
    }

    public FluidStack drainFluid(FluidStack resource, boolean simulate) {
        if (!supportsFluidStorage() || resource.isEmpty()) {
            return FluidStack.EMPTY;
        }

        int remaining = resource.getAmount();
        FluidStack drained = FluidStack.EMPTY;
        for (int slot = 0; slot < getFluidSlotCount() && remaining > 0; slot++) {
            FluidStack existing = fluidStacks.get(slot);
            if (existing.isEmpty() || !FluidStack.isSameFluidSameComponents(existing, resource)) {
                continue;
            }
            FluidStack slotDrained = drainFluid(slot, remaining, simulate);
            if (slotDrained.isEmpty()) {
                continue;
            }
            remaining -= slotDrained.getAmount();
            if (drained.isEmpty()) {
                drained = slotDrained.copy();
            } else {
                drained.grow(slotDrained.getAmount());
            }
        }
        return drained;
    }

    public FluidStack drainFluid(int amount, boolean simulate) {
        if (!supportsFluidStorage() || amount <= 0) {
            return FluidStack.EMPTY;
        }

        if (selectedSlot >= 0 && selectedSlot < getFluidSlotCount()) {
            FluidStack selected = drainFluid(selectedSlot, amount, simulate);
            if (!selected.isEmpty()) {
                return selected;
            }
        }

        for (int slot = 0; slot < getFluidSlotCount(); slot++) {
            FluidStack drained = drainFluid(slot, amount, simulate);
            if (!drained.isEmpty()) {
                return drained;
            }
        }
        return FluidStack.EMPTY;
    }

    public FluidStack drainFluid(int slot, int amount, boolean simulate) {
        validateSlotIndex(slot);
        if (!supportsFluidStorage() || amount <= 0) {
            return FluidStack.EMPTY;
        }

        FluidStack existing = fluidStacks.get(slot);
        if (existing.isEmpty()) {
            return FluidStack.EMPTY;
        }

        if (tier.creative()) {
            return existing.copyWithAmount(amount);
        }

        if (isUnlimitedSource(existing)) {
            // Unlimited Water / Lava: a full tank hands out what is asked (up to a full tank) and stays full.
            return existing.copyWithAmount(Math.min(amount, getFluidCapacity()));
        }

        int drained = Math.min(amount, existing.getAmount());
        if (drained <= 0) {
            return FluidStack.EMPTY;
        }

        FluidStack result = existing.copyWithAmount(drained);
        if (!simulate) {
            existing.shrink(drained);
            if (existing.isEmpty()) {
                fluidStacks.set(slot, FluidStack.EMPTY);
            }
            save();
        }
        return result;
    }

    /**
     * Whether a tank is an endless source: a FULL tank of water with the Unlimited Water upgrade, or a full tank of lava
     * with the Unlimited Lava upgrade (Emerald DampNull). Water gets there by itself: see {@link #tickUnlimitedFill()}.
     */
    public boolean isUnlimitedSource(FluidStack stack) {
        if (!fluidOnly || stack.isEmpty()) {
            return false;
        }
        int capacity = getFluidCapacity();
        if (capacity <= 0 || stack.getAmount() < capacity) {
            return false;
        }
        if (stack.getFluid() == Fluids.WATER) {
            return hasUpgrade(DeepNullUpgradeType.UNLIMITED_WATER);
        }
        if (stack.getFluid() == Fluids.LAVA) {
            return hasUpgrade(DeepNullUpgradeType.UNLIMITED_LAVA);
        }
        return false;
    }

    /** Unlimited Water starts filling a tank once it holds two buckets, like a vanilla infinite water source. */
    public static final int UNLIMITED_WATER_MINIMUM = 2 * FluidType.BUCKET_VOLUME;
    /** How much Unlimited Water adds to a filling tank each second. */
    public static final int UNLIMITED_WATER_FILL_PER_SECOND = FluidType.BUCKET_VOLUME;

    /**
     * Called once a second: with Unlimited Water, every water tank holding at least two buckets gains a bucket until it
     * is full (from then on it stays full). Returns whether anything changed.
     */
    public boolean tickUnlimitedFill() {
        if (!fluidOnly || tier.creative() || !hasUpgrade(DeepNullUpgradeType.UNLIMITED_WATER)) {
            return false;
        }
        int capacity = getFluidCapacity();
        boolean changed = false;
        for (FluidStack stack : fluidStacks) {
            if (stack.getFluid() == Fluids.WATER
                    && stack.getAmount() >= UNLIMITED_WATER_MINIMUM && stack.getAmount() < capacity) {
                stack.setAmount(Math.min(capacity, stack.getAmount() + UNLIMITED_WATER_FILL_PER_SECOND));
                changed = true;
            }
        }
        if (changed) {
            save();
        }
        return changed;
    }

    public boolean clearFluidSlot(int slot) {
        validateSlotIndex(slot);
        if (!supportsFluidStorage() || (fluidStacks.get(slot).isEmpty() && chemicalStacks.get(slot).isEmpty())) {
            return false;
        }
        fluidStacks.set(slot, FluidStack.EMPTY);
        chemicalStacks.set(slot, StoredChemical.EMPTY);
        save();
        return true;
    }

    public boolean moveTankSlot(int fromSlot, int toSlot) {
        validateSlotIndex(fromSlot);
        validateSlotIndex(toSlot);
        if (!supportsFluidStorage() || fromSlot == toSlot) {
            return false;
        }

        FluidStack fromFluid = fluidStacks.get(fromSlot);
        FluidStack toFluid = fluidStacks.get(toSlot);
        StoredChemical fromChemical = chemicalStacks.get(fromSlot);
        StoredChemical toChemical = chemicalStacks.get(toSlot);
        if (fromFluid.isEmpty() && toFluid.isEmpty() && fromChemical.isEmpty() && toChemical.isEmpty()) {
            return false;
        }

        fluidStacks.set(fromSlot, toFluid);
        fluidStacks.set(toSlot, fromFluid);
        chemicalStacks.set(fromSlot, toChemical);
        chemicalStacks.set(toSlot, fromChemical);

        if (selectedSlot == fromSlot) {
            selectedSlot = toSlot;
        } else if (selectedSlot == toSlot) {
            selectedSlot = fromSlot;
        }

        save();
        return true;
    }

    public boolean mergeTankSlot(int fromSlot, int toSlot) {
        validateSlotIndex(fromSlot);
        validateSlotIndex(toSlot);
        if (!supportsFluidStorage() || fromSlot == toSlot || getFluidCapacity() <= 0) {
            return false;
        }
        int previousSelectedSlot = selectedSlot;

        FluidStack fromFluid = fluidStacks.get(fromSlot);
        FluidStack toFluid = fluidStacks.get(toSlot);
        if (!fromFluid.isEmpty() || !toFluid.isEmpty()) {
            if (fromFluid.isEmpty()
                    || toFluid.isEmpty()
                    || !chemicalStacks.get(fromSlot).isEmpty()
                    || !chemicalStacks.get(toSlot).isEmpty()
                    || !FluidStack.isSameFluidSameComponents(fromFluid, toFluid)) {
                return false;
            }
            int room = Math.max(0, getFluidCapacity() - toFluid.getAmount());
            int moved = Math.min(room, fromFluid.getAmount());
            if (moved <= 0 && !tier.creative()) {
                return false;
            }
            if (!tier.creative()) {
                fromFluid.shrink(moved);
                toFluid.grow(moved);
                if (fromFluid.isEmpty()) {
                    fluidStacks.set(fromSlot, FluidStack.EMPTY);
                }
            }
            selectedSlot = mergeSelectionAfter(previousSelectedSlot, fromSlot, toSlot);
            save();
            return true;
        }

        StoredChemical fromChemical = chemicalStacks.get(fromSlot);
        StoredChemical toChemical = chemicalStacks.get(toSlot);
        if (fromChemical.isEmpty() || toChemical.isEmpty() || !fromChemical.isSameChemical(toChemical)) {
            return false;
        }
        long room = Math.max(0L, (long) getFluidCapacity() - toChemical.amount());
        long moved = Math.min(room, fromChemical.amount());
        if (moved <= 0L && !tier.creative()) {
            return false;
        }
        if (!tier.creative()) {
            chemicalStacks.set(fromSlot, fromChemical.copyWithAmount(fromChemical.amount() - moved));
            chemicalStacks.set(toSlot, toChemical.copyWithAmount(toChemical.amount() + moved));
        }
        selectedSlot = mergeSelectionAfter(previousSelectedSlot, fromSlot, toSlot);
        save();
        return true;
    }

    public boolean setChemicalInSlot(int slot, StoredChemical chemical) {
        validateSlotIndex(slot);
        if (!supportsChemicalStorage()) {
            return false;
        }
        if (!chemical.isEmpty() && !fluidStacks.get(slot).isEmpty()) {
            return false;
        }
        if (chemical.isEmpty()) {
            chemicalStacks.set(slot, StoredChemical.EMPTY);
        } else {
            long amount = tier.creative() ? 1L : Math.min(chemical.amount(), getFluidCapacity());
            chemicalStacks.set(slot, amount <= 0L ? StoredChemical.EMPTY : chemical.copyWithAmount(amount));
        }
        if (!chemical.isEmpty()) {
            fluidStacks.set(slot, FluidStack.EMPTY);
        }
        save();
        return true;
    }

    public int fillChemical(StoredChemical resource, boolean simulate) {
        if (!supportsChemicalStorage() || resource.isEmpty()) {
            return 0;
        }
        int slot = findChemicalInsertSlot(resource);
        return slot < 0 ? 0 : fillChemical(slot, resource, simulate);
    }

    public int fillExistingChemicalSlotsOnly(StoredChemical resource, boolean simulate) {
        if (!supportsChemicalStorage() || resource.isEmpty()) {
            return 0;
        }
        long remaining = resource.amount();
        int filled = 0;

        for (int slot = 0; slot < getFluidSlotCount() && remaining > 0; slot++) {
            StoredChemical existing = chemicalStacks.get(slot);
            if (existing.isEmpty() || !existing.isSameChemical(resource)) {
                continue;
            }
            int slotFilled = fillChemical(slot, resource.copyWithAmount(remaining), simulate);
            remaining -= slotFilled;
            filled += slotFilled;
        }
        return filled;
    }

    public int fillChemical(int slot, StoredChemical resource, boolean simulate) {
        validateSlotIndex(slot);
        if (!supportsChemicalStorage() || resource.isEmpty() || !passesFilter(resource)) {
            return 0;
        }

        if (!fluidStacks.get(slot).isEmpty()) {
            return 0;
        }

        StoredChemical existing = chemicalStacks.get(slot);
        if (!existing.isEmpty() && !existing.isSameChemical(resource)) {
            return 0;
        }

        if (tier.creative()) {
            if (!simulate && existing.isEmpty()) {
                chemicalStacks.set(slot, resource.copyWithAmount(1));
                save();
            }
            return (int) Math.min(Integer.MAX_VALUE, resource.amount());
        }

        long capacity = getFluidCapacity();
        if (capacity <= 0L) {
            return 0;
        }

        long storedAmount = existing.isEmpty() ? 0L : existing.amount();
        int filled = (int) Math.min(Integer.MAX_VALUE, Math.min(capacity - storedAmount, resource.amount()));
        if (filled <= 0) {
            return 0;
        }

        if (!simulate) {
            if (existing.isEmpty()) {
                chemicalStacks.set(slot, resource.copyWithAmount(filled));
            } else {
                chemicalStacks.set(slot, existing.copyWithAmount(existing.amount() + filled));
            }
            save();
        }
        return filled;
    }

    public StoredChemical drainChemical(int slot, long amount, boolean simulate) {
        validateSlotIndex(slot);
        if (!supportsChemicalStorage() || amount <= 0L) {
            return StoredChemical.EMPTY;
        }

        StoredChemical existing = chemicalStacks.get(slot);
        if (existing.isEmpty()) {
            return StoredChemical.EMPTY;
        }

        if (tier.creative()) {
            return existing.copyWithAmount(amount);
        }

        long drained = Math.min(amount, existing.amount());
        if (drained <= 0L) {
            return StoredChemical.EMPTY;
        }

        StoredChemical result = existing.copyWithAmount(drained);
        if (!simulate) {
            long remaining = existing.amount() - drained;
            chemicalStacks.set(slot, remaining <= 0L ? StoredChemical.EMPTY : existing.copyWithAmount(remaining));
            save();
        }
        return result;
    }

    public StoredChemical drainChemical(StoredChemical resource, boolean simulate) {
        if (!supportsChemicalStorage() || resource.isEmpty()) {
            return StoredChemical.EMPTY;
        }

        long remaining = resource.amount();
        StoredChemical drained = StoredChemical.EMPTY;
        for (int slot = 0; slot < getFluidSlotCount() && remaining > 0; slot++) {
            StoredChemical existing = chemicalStacks.get(slot);
            if (existing.isEmpty() || !existing.isSameChemical(resource)) {
                continue;
            }
            StoredChemical slotDrained = drainChemical(slot, remaining, simulate);
            if (slotDrained.isEmpty()) {
                continue;
            }
            remaining -= slotDrained.amount();
            drained = drained.isEmpty()
                    ? slotDrained.copy()
                    : drained.copyWithAmount(drained.amount() + slotDrained.amount());
        }
        return drained;
    }

    public StoredChemical drainChemical(long amount, boolean simulate) {
        if (!supportsChemicalStorage() || amount <= 0L) {
            return StoredChemical.EMPTY;
        }

        if (selectedSlot >= 0 && selectedSlot < getFluidSlotCount()) {
            StoredChemical selected = drainChemical(selectedSlot, amount, simulate);
            if (!selected.isEmpty()) {
                return selected;
            }
        }

        for (int slot = 0; slot < getFluidSlotCount(); slot++) {
            StoredChemical drained = drainChemical(slot, amount, simulate);
            if (!drained.isEmpty()) {
                return drained;
            }
        }
        return StoredChemical.EMPTY;
    }

    public boolean hasEnergyUpgrade() {
        return hasUpgrade(DeepNullUpgradeType.ENERGY) || hasUpgrade(DeepNullUpgradeType.DEEP_ENERGY);
    }

    public boolean hasAutoFeedingUpgrade() {
        return hasUpgrade(DeepNullUpgradeType.AUTO_FEEDING);
    }

    public boolean isAutoFeedingEnabled() {
        return hasAutoFeedingUpgrade() && autoFeedingEnabled && DeepNullConfig.isAutoFeedingEnabled();
    }

    public void setAutoFeedingEnabled(boolean autoFeedingEnabled) {
        if (this.autoFeedingEnabled == autoFeedingEnabled) {
            return;
        }
        this.autoFeedingEnabled = autoFeedingEnabled;
        save();
    }

    public boolean hasAutoSmeltingUpgrade() {
        return hasUpgrade(DeepNullUpgradeType.AUTO_SMELTING);
    }

    public boolean isAutoSmeltingEnabled() {
        return hasAutoSmeltingUpgrade() && autoSmeltingEnabled && DeepNullConfig.isAutoSmeltingEnabled();
    }

    public void setAutoSmeltingEnabled(boolean autoSmeltingEnabled) {
        if (this.autoSmeltingEnabled == autoSmeltingEnabled) {
            return;
        }
        this.autoSmeltingEnabled = autoSmeltingEnabled;
        save();
    }

    public boolean hasBasicCompressionUpgrade() {
        return hasUpgrade(DeepNullUpgradeType.BASIC_COMPRESSION);
    }

    public boolean hasAdvancedCompressionUpgrade() {
        return hasUpgrade(DeepNullUpgradeType.ADVANCED_COMPRESSION);
    }

    public boolean hasStoneworksUpgrade() {
        return hasUpgrade(DeepNullUpgradeType.STONEWORKS);
    }

    public boolean isAutoPickupEnabled() {
        return !fluidOnly && autoPickupEnabled && DeepNullConfig.isAutoPickupEnabled();
    }

    public void setAutoPickupEnabled(boolean autoPickupEnabled) {
        if (this.autoPickupEnabled == autoPickupEnabled) {
            return;
        }
        this.autoPickupEnabled = autoPickupEnabled;
        save();
    }

    public boolean hasStoneGeneratorUpgrade() {
        return hasUpgrade(DeepNullUpgradeType.STONE_GENERATOR);
    }

    public boolean hasObsidianGeneratorUpgrade() {
        return hasUpgrade(DeepNullUpgradeType.OBSIDIAN_GENERATOR);
    }

    public boolean hasBalloonUpgrade() {
        return hasUpgrade(DeepNullUpgradeType.BALLOON);
    }

    /** Balloons carry normal fluids, so the Chemical Upgrade rules them out. */
    public boolean canThrowBalloons() {
        return fluidOnly && hasBalloonUpgrade() && acceptsNormalFluids();
    }

    public boolean hasSpongeUpgrade() {
        return hasUpgrade(DeepNullUpgradeType.SPONGE);
    }

    /** Also true while the upgrade is disabled: its tanks may hold chemicals, so they must not take fluids. */
    public boolean hasGasUpgrade() {
        return hasInstalledUpgrade(DeepNullUpgradeType.GAS);
    }

    public boolean hasDeepEnergyUpgrade() {
        return hasUpgrade(DeepNullUpgradeType.DEEP_ENERGY);
    }

    public int getFrameColor() {
        return frameColor;
    }

    public int getGlassColor() {
        return glassColor;
    }

    public StyleGlassVariant getStyleVariant() {
        return styleVariant;
    }

    public void setFrameColor(int frameColor) {
        int next = sanitizeStyleColor(frameColor);
        if (this.frameColor == next) {
            return;
        }
        this.frameColor = next;
        save();
    }

    public void setGlassColor(int glassColor) {
        int next = sanitizeStyleColor(glassColor);
        if (this.glassColor == next) {
            return;
        }
        this.glassColor = next;
        save();
    }

    public void setStyleColors(int frameColor, int glassColor) {
        int nextFrame = sanitizeStyleColor(frameColor);
        int nextGlass = sanitizeStyleColor(glassColor);
        if (this.frameColor == nextFrame && this.glassColor == nextGlass) {
            return;
        }
        this.frameColor = nextFrame;
        this.glassColor = nextGlass;
        save();
    }

    public void setStyleVariant(StyleGlassVariant styleVariant) {
        StyleGlassVariant next = styleVariant == null || !styleVariant.supports(fluidOnly)
                ? StyleGlassVariant.DEFAULT
                : styleVariant;
        if (this.styleVariant == next) {
            return;
        }
        this.styleVariant = next;
        save();
    }

    public void setStyle(int frameColor, int glassColor, StyleGlassVariant styleVariant) {
        int nextFrame = sanitizeStyleColor(frameColor);
        int nextGlass = sanitizeStyleColor(glassColor);
        StyleGlassVariant nextVariant = styleVariant == null || !styleVariant.supports(fluidOnly)
                ? StyleGlassVariant.DEFAULT
                : styleVariant;
        if (this.frameColor == nextFrame && this.glassColor == nextGlass && this.styleVariant == nextVariant) {
            return;
        }
        this.frameColor = nextFrame;
        this.glassColor = nextGlass;
        this.styleVariant = nextVariant;
        save();
    }

    public NullTrimPattern getTrimPattern() {
        return trimPattern;
    }

    public int getTrimColor() {
        return trimColor;
    }

    /** Sets the trim drawn on the frame ring. A trim colour is only kept while there is a pattern to colour. */
    public void setTrim(NullTrimPattern pattern, int color) {
        NullTrimPattern nextPattern = pattern == null ? NullTrimPattern.NONE : pattern;
        int nextColor = nextPattern == NullTrimPattern.NONE ? NullTrimPattern.DEFAULT_COLOR : sanitizeStyleColor(color);
        if (trimPattern == nextPattern && trimColor == nextColor) {
            return;
        }
        trimPattern = nextPattern;
        trimColor = nextColor;
        save();
    }

    public void resetStyleColors() {
        setStyle(defaultFrameColor(), defaultGlassColor(), StyleGlassVariant.DEFAULT);
        setTrim(NullTrimPattern.NONE, NullTrimPattern.DEFAULT_COLOR);
    }

    public CompoundTag exportConfiguration() {
        HolderLookup.Provider registries = registriesSupplier.get();
        CompoundTag tag = new CompoundTag();
        if (registries == null) {
            return tag;
        }
        sanitizeState();
        writeLocalStateToRoot(tag, registries);
        return tag;
    }

    public boolean importConfiguration(CompoundTag configuration) {
        HolderLookup.Provider registries = registriesSupplier.get();
        if (configuration == null || registries == null) {
            return false;
        }

        // Copied from the other kind of Null: keep this one's own filter, the settings mean nothing here.
        if (filter.canRead(configuration)) {
            filter.load(registries, configuration);
        }
        clearAutoSmeltFilterStacks();
        readItemList(registries, configuration.getListOrEmpty(AUTO_SMELT_FILTER_ITEMS_TAG), autoSmeltFilterStacks);
        selectedSlot = configuration.getIntOr(SELECTED_TAG, -1);
        readEnumModes(configuration.getIntArray(EXTRACTION_TAG).orElseGet(() -> new int[0]), extractionModes, ItemExtractionMode.values(), ItemExtractionMode.KEEP_1);
        readIntModes(configuration.getIntArray(CUSTOM_EXTRACTION_TAG).orElseGet(() -> new int[0]), customExtractionAmounts);
        readIntModes(configuration.getIntArray(VOID_LIMIT_TAG).orElseGet(() -> new int[0]), voidLimits);
        readEnumModes(configuration.getIntArray(PLACEMENT_TAG).orElseGet(() -> new int[0]), placementModes, ItemPlacementMode.values(), ItemPlacementMode.KEEP_1);
        readBooleanModes(configuration.getByteArray(TAG_MATCHING_TAG).orElseGet(() -> new byte[0]), tagMatchingModes);
        readFuzzySettings(configuration);
        locked = supportsLocking() && configuration.getBooleanOr(LOCKED_TAG, false);
        autoSmeltFilterMode = normalizeAutoSmeltFilterMode(DeepNullFilterMode.byId(configuration.getIntOr(AUTO_SMELT_FILTER_MODE_TAG, DeepNullFilterMode.WHITELIST.ordinal())));
        contentMode = fluidOnly
                ? DeepNullContentMode.FLUIDS
                : DeepNullContentMode.byId(configuration.getIntOr(CONTENT_MODE_TAG, DeepNullContentMode.ITEMS.ordinal()));
        chargingEnabled = configuration.getBooleanOr(CHARGING_TAG, false);
        transferOutputMode = readTransferOutputMode(configuration);
        transferDirectionMode = readTransferDirectionMode(configuration);
        autoPickupEnabled = configuration.getBooleanOr(AUTO_PICKUP_TAG, DeepNullConfig.defaultAutoPickupEnabled());
        autoFeedingEnabled = configuration.getBooleanOr(AUTO_FEEDING_TAG, DeepNullConfig.defaultAutoFeedingEnabled());
        autoSmeltingEnabled = configuration.getBooleanOr(AUTO_SMELTING_TAG, DeepNullConfig.defaultAutoSmeltingEnabled());
        stoneGeneratorVariant = StoneGeneratorVariant.byId(configuration.getIntOr(STONE_GENERATOR_VARIANT_TAG, StoneGeneratorVariant.COBBLESTONE.ordinal()));
        spongeEnabled = configuration.getBooleanOr(SPONGE_ENABLED_TAG, true);
        stoneworksTargetStacks = configuration.getIntOr(STONEWORKS_AMOUNT_TAG, DeepNullConfig.defaultStoneworksAmount());
        if (hasByteArray(configuration, STONEWORKS_MONITOR_TAG)) {
            readBooleanModes(configuration.getByteArray(STONEWORKS_MONITOR_TAG).orElse(new byte[0]), stoneworksMonitoring);
        } else {
            Arrays.fill(stoneworksMonitoring, true);
        }
        stoneworksCursor = configuration.getIntOr(STONEWORKS_CURSOR_TAG, 0);
        frameColor = hasNumeric(configuration, FRAME_COLOR_TAG)
                ? configuration.getIntOr(FRAME_COLOR_TAG, defaultFrameColor())
                : defaultFrameColor();
        glassColor = hasNumeric(configuration, GLASS_COLOR_TAG)
                ? configuration.getIntOr(GLASS_COLOR_TAG, defaultGlassColor())
                : defaultGlassColor();
        styleVariant = StyleGlassVariant.byId(configuration.getStringOr(STYLE_VARIANT_TAG, ""));
        if (!styleVariant.supports(fluidOnly)) {
            styleVariant = StyleGlassVariant.DEFAULT;
        }
        trimPattern = NullTrimPattern.byId(configuration.getStringOr(TRIM_PATTERN_TAG, NullTrimPattern.NONE.id()));
        trimColor = trimPattern == NullTrimPattern.NONE
                ? NullTrimPattern.DEFAULT_COLOR
                : sanitizeStyleColor(configuration.getIntOr(TRIM_COLOR_TAG, NullTrimPattern.DEFAULT_COLOR));
        sanitizeState();
        save();
        return true;
    }

    public int getStoneworksTargetStacks() {
        return stoneworksTargetStacks;
    }

    public void setStoneworksTargetStacks(int stoneworksTargetStacks) {
        int clamped = Math.max(0, Math.min(MAX_STONEWORKS_AMOUNT, stoneworksTargetStacks));
        if (this.stoneworksTargetStacks == clamped) {
            return;
        }
        this.stoneworksTargetStacks = clamped;
        save();
    }

    public boolean isStoneworksMonitoring(StoneworksMaterial material) {
        return stoneworksMonitoring[material.ordinal()];
    }

    public void setStoneworksMonitoring(StoneworksMaterial material, boolean monitoring) {
        if (stoneworksMonitoring[material.ordinal()] == monitoring) {
            return;
        }
        stoneworksMonitoring[material.ordinal()] = monitoring;
        save();
    }

    public void toggleStoneworksMonitoring(StoneworksMaterial material) {
        setStoneworksMonitoring(material, !isStoneworksMonitoring(material));
    }

    public List<StoneworksMaterial> getVisibleStoneworksMaterials() {
        List<StoneworksMaterial> visible = new ArrayList<>();
        for (StoneworksMaterial material : StoneworksMaterial.values()) {
            if (material != StoneworksMaterial.DUST || !resolveDustOutput().isEmpty()) {
                visible.add(material);
            }
        }
        return visible;
    }

    public ItemStack getStoneworksDisplayStack(StoneworksMaterial material) {
        return switch (material) {
            case DIRT -> new ItemStack(Items.DIRT);
            case GRAVEL -> new ItemStack(Items.GRAVEL);
            case SAND -> new ItemStack(Items.SAND);
            case DUST -> resolveDustOutput();
            case CLAY -> new ItemStack(Items.CLAY);
            case GLASS -> resolveGlassOutput();
        };
    }

    /** Water, in mB, that Stoneworks draws from a water DampNull for each block of clay. */
    public static final int STONEWORKS_CLAY_WATER = 250;

    /** Where Stoneworks gets the water for clay: a carried DampNull, or a docked one touching the dock. */
    public interface StoneworksWater {
        StoneworksWater NONE = new StoneworksWater() {
            @Override
            public boolean has(int amount) {
                return false;
            }

            @Override
            public void use(int amount) {
            }
        };

        boolean has(int amount);

        void use(int amount);
    }

    public boolean runStoneworksCycle(StoneworksWater water) {
        if (fluidOnly || !hasStoneworksUpgrade() || !DeepNullConfig.isStoneworksEnabled()) {
            return false;
        }
        if (countExtractableLike(new ItemStack(Items.COBBLESTONE)) <= 0) {
            return false;
        }

        StoneworksMaterial[] order = StoneworksMaterial.roundRobinOrder();
        boolean changed = false;
        int nextCursor = stoneworksCursor;
        for (int operations = 0; operations < 64; operations++) {
            boolean progressed = false;
            boolean hasWaterSupport = water.has(STONEWORKS_CLAY_WATER);
            for (int offset = 0; offset < order.length; offset++) {
                int index = (nextCursor + offset) % order.length;
                StoneworksMaterial material = order[index];
                if (!canRunStoneworksFor(material, hasWaterSupport)) {
                    continue;
                }

                if (runStoneworksFor(material, hasWaterSupport, 1) > 0) {
                    if (material == StoneworksMaterial.CLAY) {
                        water.use(STONEWORKS_CLAY_WATER);
                        dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fireForActor(
                                dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.CLAY);
                    }
                    nextCursor = (index + 1) % order.length;
                    changed = true;
                    progressed = true;
                    break;
                }
            }
            if (!progressed) {
                break;
            }
        }
        if (changed) {
            stoneworksCursor = nextCursor;
            save();
        }
        return changed;
    }

    public StoneGeneratorVariant getStoneGeneratorVariant() {
        return stoneGeneratorVariant;
    }

    public void setStoneGeneratorVariant(StoneGeneratorVariant stoneGeneratorVariant) {
        StoneGeneratorVariant next = stoneGeneratorVariant == null ? StoneGeneratorVariant.COBBLESTONE : stoneGeneratorVariant;
        if (this.stoneGeneratorVariant == next) {
            return;
        }
        this.stoneGeneratorVariant = next;
        save();
    }

    public int getStoneGenerationRate() {
        return hasStoneGeneratorUpgrade() && DeepNullConfig.isStoneGeneratorEnabled() ? tier.stoneGenerationRate() : 0;
    }

    public ItemStack getStoneGeneratorOutput() {
        return stoneGeneratorVariant.stack();
    }

    public ItemStack getStoneGeneratorOutput(int count) {
        return stoneGeneratorVariant.stack(count);
    }

    public ItemStack getObsidianGeneratorOutput() {
        return new ItemStack(Items.OBSIDIAN);
    }

    public boolean hasStoneGenerationRequirements() {
        return hasStoneGeneratorUpgrade()
                && DeepNullConfig.isStoneGeneratorEnabled()
                && supportsFluidStorage()
                && containsFluidAmountAtLeast(Fluids.WATER, FluidType.BUCKET_VOLUME)
                && containsFluidAmountAtLeast(Fluids.LAVA, FluidType.BUCKET_VOLUME);
    }

    public boolean hasObsidianGenerationRequirements() {
        return hasObsidianGeneratorUpgrade()
                && DeepNullConfig.isObsidianGeneratorEnabled()
                && supportsFluidStorage()
                && containsFluidAmountAtLeast(Fluids.WATER, FluidType.BUCKET_VOLUME)
                && containsFluidAmountAtLeast(Fluids.LAVA, FluidType.BUCKET_VOLUME);
    }

    public boolean consumeObsidianGeneratorInputs() {
        if (!hasObsidianGenerationRequirements()) {
            return false;
        }
        FluidStack drainedWater = drainFluid(new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME), false);
        FluidStack drainedLava = drainFluid(new FluidStack(Fluids.LAVA, FluidType.BUCKET_VOLUME), false);
        return drainedWater.getAmount() >= FluidType.BUCKET_VOLUME && drainedLava.getAmount() >= FluidType.BUCKET_VOLUME;
    }

    public boolean allowsAutomationOutput(ItemStack stack) {
        if (fluidOnly || stack.isEmpty() || (supportsLocking() && locked)) {
            return false;
        }
        return containsMatchingStack(stack) || filterExplicitlyAllows(stack);
    }

    public boolean allowsGeneratedOutput(ItemStack stack) {
        if (fluidOnly || stack.isEmpty() || (supportsLocking() && locked)) {
            return false;
        }
        return containsGeneratorSeedStack(stack) || filterExplicitlyAllows(stack);
    }

    public ItemStack insertAutomationOutput(ItemStack stack, boolean simulate) {
        if (fluidOnly || stack.isEmpty() || (supportsLocking() && locked)) {
            return stack;
        }
        if (containsMatchingStack(stack)) {
            return insertIntoExistingSlotsOnly(stack, simulate);
        }
        if (!filterExplicitlyAllows(stack)) {
            return stack;
        }
        return insertPreparedIntoFirstAvailableSlot(stack, simulate);
    }

    public int getEnergyStored() {
        if (!hasEnergyUpgrade()) {
            return 0;
        }
        return tier.creative() ? CREATIVE_DISPLAY_ENERGY : storedEnergy;
    }

    public int getEnergyCapacity() {
        if (!hasEnergyUpgrade()) {
            return 0;
        }
        return installedEnergyCapacity();
    }

    private int installedEnergyCapacity() {
        return hasInstalledUpgrade(DeepNullUpgradeType.DEEP_ENERGY) ? tier.deepEnergyCapacity() : tier.energyCapacity();
    }

    public int getEnergyTransferRate() {
        if (!hasEnergyUpgrade()) {
            return 0;
        }
        return hasDeepEnergyUpgrade() ? tier.deepEnergyTransfer() : tier.energyTransfer();
    }

    public boolean isChargingEnabled() {
        return hasEnergyUpgrade() && chargingEnabled;
    }

    public void setChargingEnabled(boolean chargingEnabled) {
        boolean next = hasEnergyUpgrade() && chargingEnabled;
        if (this.chargingEnabled == next) {
            return;
        }
        this.chargingEnabled = next;
        save();
    }

    public boolean isTransferLocked() {
        return transferOutputMode.isLocked();
    }

    public void setTransferLocked(boolean transferLocked) {
        setTransferOutputMode(transferLocked ? TransferOutputMode.LOCKED : TransferOutputMode.ALL);
    }

    public TransferOutputMode getTransferOutputMode() {
        return transferOutputMode;
    }

    public boolean isTransferMatchingOnly() {
        return transferOutputMode.matchingOnly();
    }

    public void setTransferOutputMode(TransferOutputMode transferOutputMode) {
        TransferOutputMode next = transferOutputMode == null ? TransferOutputMode.ALL : transferOutputMode;
        if (this.transferOutputMode == next) {
            return;
        }
        this.transferOutputMode = next;
        save();
    }

    public TransferOutputMode cycleTransferOutputMode() {
        TransferOutputMode next = transferOutputMode.cycle();
        setTransferOutputMode(next);
        return next;
    }

    public TransferDirectionMode getTransferDirectionMode() {
        return transferDirectionMode;
    }

    public void setTransferDirectionMode(TransferDirectionMode transferDirectionMode) {
        TransferDirectionMode next = transferDirectionMode == null ? TransferDirectionMode.OMNIDIRECTIONAL : transferDirectionMode;
        if (this.transferDirectionMode == next) {
            return;
        }
        this.transferDirectionMode = next;
        save();
    }

    public TransferDirectionMode cycleTransferDirectionMode() {
        TransferDirectionMode next = transferDirectionMode.cycle();
        setTransferDirectionMode(next);
        return next;
    }

    public boolean isSpongeEnabled() {
        return hasSpongeUpgrade() && spongeEnabled;
    }

    public void setSpongeEnabled(boolean spongeEnabled) {
        if (this.spongeEnabled == spongeEnabled) {
            return;
        }
        this.spongeEnabled = spongeEnabled;
        save();
    }

    public int receiveEnergy(int maxReceive, boolean simulate) {
        if (!hasEnergyUpgrade() || maxReceive <= 0) {
            return 0;
        }
        if (tier.creative()) {
            return maxReceive;
        }

        int received = Math.min(getEnergyCapacity() - storedEnergy, Math.min(getEnergyTransferRate(), maxReceive));
        if (received <= 0) {
            return 0;
        }

        if (!simulate) {
            storedEnergy += received;
            save();
        }

        return received;
    }

    public int extractEnergy(int maxExtract, boolean simulate) {
        if (!hasEnergyUpgrade() || maxExtract <= 0) {
            return 0;
        }
        if (tier.creative()) {
            return maxExtract;
        }

        int extracted = Math.min(storedEnergy, Math.min(getEnergyTransferRate(), maxExtract));
        if (extracted <= 0) {
            return 0;
        }

        if (!simulate) {
            storedEnergy -= extracted;
            save();
        }

        return extracted;
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        if (!supportsLocking()) {
            return;
        }
        this.locked = locked;
        save();
    }

    public int getSelectedSlot() {
        return selectedSlot;
    }

    public void setSelectedSlot(int selectedSlot) {
        int upperBound = fluidOnly ? getFluidSlotCount() : getSlots();
        if (selectedSlot < -1 || selectedSlot >= upperBound) {
            this.selectedSlot = -1;
        } else {
            this.selectedSlot = selectedSlot;
        }
        if (fluidOnly) {
            if (this.selectedSlot < 0 && getFluidSlotCount() > 0) {
                this.selectedSlot = 0;
            } else if (this.selectedSlot >= getFluidSlotCount()) {
                this.selectedSlot = getFluidSlotCount() > 0 ? 0 : -1;
            }
        } else if (this.selectedSlot >= 0 && getStackInSlot(this.selectedSlot).isEmpty()) {
            this.selectedSlot = findFirstOccupiedSlot();
        }
        save();
    }

    public ItemStack getSelectedStack() {
        if (selectedSlot < 0 || selectedSlot >= getSlots()) {
            return ItemStack.EMPTY;
        }
        return getStackInSlot(selectedSlot);
    }

    public void cycleSelected(boolean forward) {
        int next = contentMode == DeepNullContentMode.FLUIDS
                ? findNextFluidSlot(selectedSlot, forward)
                : findNextOccupiedSlot(selectedSlot, forward);
        if (next != selectedSlot) {
            setSelectedSlot(next);
        }
    }

    public ItemExtractionMode getExtractionMode(int slot) {
        validateSlotIndex(slot);
        return extractionModes[slot];
    }

    public int getExtractionMinimum(int slot) {
        validateSlotIndex(slot);
        return extractionModes[slot] == ItemExtractionMode.CUSTOM
                ? Math.max(0, customExtractionAmounts[slot])
                : Math.max(0, extractionModes[slot].keptAmount());
    }

    public int getCustomExtractionAmount(int slot) {
        validateSlotIndex(slot);
        return Math.max(0, customExtractionAmounts[slot]);
    }

    public Component getExtractionTooltip(int slot) {
        validateSlotIndex(slot);
        return extractionModes[slot].tooltip(getExtractionMinimum(slot));
    }

    public void setExtractionMode(int slot, ItemExtractionMode mode) {
        validateSlotIndex(slot);
        extractionModes[slot] = mode;
        if (mode != ItemExtractionMode.CUSTOM) {
            customExtractionAmounts[slot] = 0;
        }
        save();
    }

    public void setCustomExtractionMinimum(int slot, int amount) {
        if (setCustomExtractionMinimumInternal(slot, amount)) {
            save();
        }
    }

    public boolean setExtractionSetting(int slot, ItemExtractionMode mode, int customAmount) {
        validateSlotIndex(slot);
        ItemExtractionMode nextMode = mode == null ? ItemExtractionMode.KEEP_1 : mode;
        int nextCustomAmount = nextMode == ItemExtractionMode.CUSTOM
                ? Math.max(0, Math.min(getSlotLimit(slot), customAmount))
                : 0;
        if (extractionModes[slot] == nextMode && customExtractionAmounts[slot] == nextCustomAmount) {
            return false;
        }
        extractionModes[slot] = nextMode;
        customExtractionAmounts[slot] = nextCustomAmount;
        save();
        return true;
    }

    public boolean setCustomExtractionMinimumAllOccupied(int amount) {
        boolean changed = false;
        for (int slot = 0; slot < getSlots(); slot++) {
            if (getStackInSlot(slot).isEmpty()) {
                continue;
            }
            changed |= setCustomExtractionMinimumInternal(slot, amount);
        }
        if (changed) {
            save();
        }
        return changed;
    }

    private boolean setCustomExtractionMinimumInternal(int slot, int amount) {
        validateSlotIndex(slot);
        int clamped = Math.max(0, Math.min(getSlotLimit(slot), amount));
        ItemExtractionMode nextMode = switch (clamped) {
            case 0 -> ItemExtractionMode.KEEP_NONE;
            case 1 -> ItemExtractionMode.KEEP_1;
            case 16 -> ItemExtractionMode.KEEP_16;
            case 64 -> ItemExtractionMode.KEEP_64;
            default -> ItemExtractionMode.CUSTOM;
        };
        int nextCustomAmount = nextMode == ItemExtractionMode.CUSTOM ? clamped : 0;
        if (extractionModes[slot] == nextMode && customExtractionAmounts[slot] == nextCustomAmount) {
            return false;
        }
        extractionModes[slot] = nextMode;
        customExtractionAmounts[slot] = nextCustomAmount;
        return true;
    }

    public void cycleExtractionMode(int slot, boolean forward) {
        setExtractionMode(slot, getExtractionMode(slot).cycle(forward));
    }

    /** The amount above which the slot destroys more of its item, or 0 when it isn't set. */
    public int getVoidLimit(int slot) {
        validateSlotIndex(slot);
        return voidLimits[slot];
    }

    /** Sets the slot's void limit; 0 turns it off. What is already stored stays, even above the new limit. */
    public boolean setVoidLimit(int slot, int limit) {
        validateSlotIndex(slot);
        int clamped = fluidOnly ? 0 : Math.max(0, Math.min(getSlotLimit(slot), limit));
        if (voidLimits[slot] == clamped) {
            return false;
        }
        voidLimits[slot] = clamped;
        save();
        return true;
    }

    /** How many items the slot takes: its void limit when set, otherwise the tier's capacity. */
    public int getFillLimit(int slot) {
        validateSlotIndex(slot);
        return voidLimits[slot] > 0 ? Math.min(voidLimits[slot], getSlotLimit(slot)) : getSlotLimit(slot);
    }

    private boolean hasVoidLimits() {
        for (int limit : voidLimits) {
            if (limit > 0) {
                return true;
            }
        }
        return false;
    }

    /** Whether a slot with a void limit holds this item. Its overflow never starts another slot by itself. */
    public boolean hasVoidLimitFor(ItemStack stack) {
        for (int slot = 0; slot < getSlots(); slot++) {
            if (voidLimits[slot] > 0 && matchesIncoming(slot, stack)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether the Null destroys this item when it is picked up or pushed into the docked Null, because every slot
     * holding it is full and at least one of them has a void limit. As with the filter's Discarded list, a locked
     * Null leaves everything alone and Nulls are never destroyed.
     */
    public boolean voidsAboveLimit(ItemStack stack) {
        if (fluidOnly || stack.isEmpty() || isTransferLocked() || (supportsLocking() && locked)
                || stack.getItem() instanceof DeepNullItem
                || stack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.api.DockableNull || !passesFilter(stack)) {
            return false;
        }
        boolean limited = false;
        for (int slot = 0; slot < getSlots(); slot++) {
            if (!matchesIncoming(slot, stack)) {
                continue;
            }
            if (getStackInSlot(slot).getCount() < getFillLimit(slot)) {
                return false;
            }
            limited |= voidLimits[slot] > 0;
        }
        return limited;
    }

    public ItemPlacementMode getPlacementMode(int slot) {
        validateSlotIndex(slot);
        return placementModes[slot];
    }

    public void setPlacementMode(int slot, ItemPlacementMode mode) {
        validateSlotIndex(slot);
        placementModes[slot] = mode;
        save();
    }

    public void cyclePlacementMode(int slot, boolean forward) {
        setPlacementMode(slot, getPlacementMode(slot).cycle(forward));
    }

    public boolean isTagMatchingEnabled(int slot) {
        validateSlotIndex(slot);
        return tagMatchingModes[slot];
    }

    public boolean supportsTagMatching(int slot) {
        validateSlotIndex(slot);
        return DeepNullTagDictionary.isSupported(getStackInSlot(slot));
    }

    public void toggleTagMatching(int slot) {
        validateSlotIndex(slot);
        if (!supportsTagMatching(slot)) {
            tagMatchingModes[slot] = false;
        } else {
            tagMatchingModes[slot] = !tagMatchingModes[slot];
        }
        save();
    }

    // ---- Fuzzy upgrade ----

    public boolean hasFuzzyUpgrade() {
        return hasUpgrade(DeepNullUpgradeType.FUZZY);
    }

    /** With the Fuzzy upgrade: this slot also takes the same item with any components (damage, enchantments, names). */
    public boolean isFuzzyIgnoringComponents(int slot) {
        validateSlotIndex(slot);
        return fuzzyIgnoreComponents[slot];
    }

    /** With the Fuzzy upgrade: an item tag whose items this slot also takes, or "" for none. */
    public String getFuzzyTag(int slot) {
        validateSlotIndex(slot);
        return fuzzyTags[slot];
    }

    public void setFuzzySettings(int slot, boolean ignoreComponents, String tag) {
        validateSlotIndex(slot);
        fuzzyIgnoreComponents[slot] = ignoreComponents;
        String normalized = tag == null ? "" : tag.strip();
        fuzzyTags[slot] = Identifier.tryParse(normalized) == null ? "" : normalized;
        save();
    }

    /** Every item tag of the item in this slot, sorted, for the Fuzzy menu to cycle through. */
    public List<String> fuzzyTagChoices(int slot) {
        validateSlotIndex(slot);
        ItemStack stored = getStackInSlot(slot);
        if (stored.isEmpty()) {
            return List.of();
        }
        return stored.typeHolder().tags().map(tag -> tag.location().toString()).sorted().toList();
    }

    /**
     * Whether a Fuzzy slot claims {@code incoming} although it isn't the stored item exactly. Claimed items are
     * voided: storing them as the slot's item would turn one item into another (or repair a damaged tool).
     */
    public boolean fuzzyClaims(int slot, ItemStack incoming) {
        validateSlotIndex(slot);
        if (!hasFuzzyUpgrade() || incoming.isEmpty()) {
            return false;
        }
        ItemStack stored = getStackInSlot(slot);
        if (stored.isEmpty() || ItemStack.isSameItemSameComponents(stored, incoming)) {
            return false;
        }
        if (fuzzyIgnoreComponents[slot] && ItemStack.isSameItem(stored, incoming)) {
            return true;
        }
        if (!fuzzyTags[slot].isEmpty()) {
            Identifier id = Identifier.tryParse(fuzzyTags[slot]);
            return id != null && incoming.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, id));
        }
        return false;
    }

    // Voids what a Fuzzy slot claims. Runs after exact and tag-dictionary matches had their turn.
    private ItemStack voidFuzzyMatches(ItemStack stack, boolean simulate) {
        // The filter comes first: what it blocks is left alone, not voided.
        if (stack.isEmpty() || fluidOnly || !hasFuzzyUpgrade() || !passesFilter(stack)) {
            return stack;
        }
        for (int slot = 0; slot < getSlots(); slot++) {
            if (fuzzyClaims(slot, stack)) {
                return ItemStack.EMPTY;
            }
        }
        return stack;
    }

    private void readFuzzySettings(CompoundTag tag) {
        readBooleanModes(tag.getByteArray(FUZZY_COMPONENTS_TAG).orElseGet(() -> new byte[0]), fuzzyIgnoreComponents);
        Arrays.fill(fuzzyTags, "");
        var list = tag.getListOrEmpty(FUZZY_TAGS_TAG);
        for (int i = 0; i < Math.min(list.size(), fuzzyTags.length); i++) {
            fuzzyTags[i] = list.getStringOr(i, "");
        }
    }

    private void writeFuzzySettings(CompoundTag tag) {
        tag.putByteArray(FUZZY_COMPONENTS_TAG, booleanModesAsBytes(fuzzyIgnoreComponents));
        var list = new net.minecraft.nbt.ListTag();
        for (String value : fuzzyTags) {
            list.add(net.minecraft.nbt.StringTag.valueOf(value == null ? "" : value));
        }
        tag.put(FUZZY_TAGS_TAG, list);
    }

    public boolean moveSlot(int fromSlot, int toSlot) {
        validateSlotIndex(fromSlot);
        validateSlotIndex(toSlot);
        if (fromSlot == toSlot) {
            return false;
        }

        ItemStack fromStack = stacks.get(fromSlot);
        ItemStack toStack = stacks.get(toSlot);
        if (fromStack.isEmpty() && toStack.isEmpty()) {
            return false;
        }

        stacks.set(fromSlot, toStack);
        stacks.set(toSlot, fromStack);

        ItemExtractionMode extractionMode = extractionModes[fromSlot];
        extractionModes[fromSlot] = extractionModes[toSlot];
        extractionModes[toSlot] = extractionMode;

        int customExtractionAmount = customExtractionAmounts[fromSlot];
        customExtractionAmounts[fromSlot] = customExtractionAmounts[toSlot];
        customExtractionAmounts[toSlot] = customExtractionAmount;

        int voidLimit = voidLimits[fromSlot];
        voidLimits[fromSlot] = voidLimits[toSlot];
        voidLimits[toSlot] = voidLimit;

        ItemPlacementMode placementMode = placementModes[fromSlot];
        placementModes[fromSlot] = placementModes[toSlot];
        placementModes[toSlot] = placementMode;

        boolean tagMatching = tagMatchingModes[fromSlot];
        tagMatchingModes[fromSlot] = tagMatchingModes[toSlot];
        tagMatchingModes[toSlot] = tagMatching;

        boolean fuzzyComponents = fuzzyIgnoreComponents[fromSlot];
        fuzzyIgnoreComponents[fromSlot] = fuzzyIgnoreComponents[toSlot];
        fuzzyIgnoreComponents[toSlot] = fuzzyComponents;
        String fuzzyTag = fuzzyTags[fromSlot];
        fuzzyTags[fromSlot] = fuzzyTags[toSlot];
        fuzzyTags[toSlot] = fuzzyTag;

        if (selectedSlot == fromSlot) {
            selectedSlot = toSlot;
        } else if (selectedSlot == toSlot) {
            selectedSlot = fromSlot;
        }

        save();
        return true;
    }

    public boolean mergeSlot(int fromSlot, int toSlot) {
        validateSlotIndex(fromSlot);
        validateSlotIndex(toSlot);
        if (fluidOnly || fromSlot == toSlot) {
            return false;
        }
        int previousSelectedSlot = selectedSlot;
        ItemStack fromStack = stacks.get(fromSlot);
        ItemStack toStack = stacks.get(toSlot);
        if (fromStack.isEmpty() || toStack.isEmpty() || !ItemStack.isSameItemSameComponents(fromStack, toStack)) {
            return false;
        }

        int moved = Math.min(Math.max(0, getFillLimit(toSlot) - toStack.getCount()), fromStack.getCount());
        if (moved <= 0) {
            return false;
        }
        toStack.grow(moved);
        fromStack.shrink(moved);
        if (fromStack.isEmpty()) {
            stacks.set(fromSlot, ItemStack.EMPTY);
        }
        selectedSlot = mergeSelectionAfter(previousSelectedSlot, fromSlot, toSlot);
        save();
        return true;
    }

    public boolean compactItemSlots() {
        if (fluidOnly) {
            return false;
        }
        boolean changed = false;
        for (int targetSlot = 0; targetSlot < getSlots(); targetSlot++) {
            if (!stacks.get(targetSlot).isEmpty()) {
                continue;
            }
            int sourceSlot = nextOccupiedItemSlot(targetSlot + 1);
            if (sourceSlot < 0) {
                break;
            }
            changed |= moveSlot(sourceSlot, targetSlot);
        }
        return changed;
    }

    private static int mergeSelectionAfter(int previousSelectedSlot, int fromSlot, int toSlot) {
        return previousSelectedSlot == fromSlot ? toSlot : previousSelectedSlot;
    }

    private int nextOccupiedItemSlot(int startSlot) {
        for (int slot = Math.max(0, startSlot); slot < getSlots(); slot++) {
            if (!stacks.get(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    public int getExtractableAmount(int slot) {
        validateSlotIndex(slot);
        ItemStack stack = getStackInSlot(slot);
        if (stack.isEmpty()) {
            return 0;
        }
        int keptAmount = getExtractionMinimum(slot);
        if (keptAmount == Integer.MAX_VALUE) {
            return 0;
        }
        return Math.max(0, stack.getCount() - keptAmount);
    }

    public int getPlaceableAmount(int slot) {
        validateSlotIndex(slot);
        ItemStack stack = getStackInSlot(slot);
        if (stack.isEmpty()) {
            return 0;
        }
        int keptAmount = getPlacementMode(slot).keptAmount();
        if (keptAmount == Integer.MAX_VALUE) {
            return 0;
        }
        return Math.max(0, stack.getCount() - keptAmount);
    }

    public ItemStack getExtractableStackInSlot(int slot) {
        validateSlotIndex(slot);
        ItemStack stack = getStackInSlot(slot);
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        int extractableAmount = Math.min(stack.getMaxStackSize(), getExtractableAmount(slot));
        return extractableAmount <= 0 ? ItemStack.EMPTY : stack.copyWithCount(extractableAmount);
    }

    public ItemStack extractItemIgnoreExtractionMode(int slot, int amount, boolean simulate) {
        return extractItemInternal(slot, amount, simulate, true);
    }

    /**
     * Hoppers, pipes and other automation pulling from a docked Null keep the same amount behind as the slot's
     * extraction setting: Keep 1 leaves one, so a docked Stoneworks Null still has cobblestone to work with.
     */
    public ItemStack extractItemForDockAutomation(int slot, int amount, boolean simulate) {
        return extractItemInternal(slot, amount, simulate, false);
    }

    public int findMatchingSlot(ItemStack stack) {
        if (stack.isEmpty()) {
            return -1;
        }

        for (int slot = 0; slot < getSlots(); slot++) {
            if (ItemStack.isSameItemSameComponents(getStackInSlot(slot), stack)) {
                return slot;
            }
        }

        for (int slot = 0; slot < getSlots(); slot++) {
            if (ItemStack.isSameItem(getStackInSlot(slot), stack)) {
                return slot;
            }
        }

        for (int slot = 0; slot < getSlots(); slot++) {
            if (matchesIncoming(slot, stack)) {
                return slot;
            }
        }
        return -1;
    }

    public boolean containsMatchingStack(ItemStack stack) {
        return findMatchingSlot(stack) >= 0;
    }

    public boolean containsExtractableMatchingStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        for (int slot = 0; slot < getSlots(); slot++) {
            if (getExtractableAmount(slot) <= 0) {
                continue;
            }

            ItemStack stored = getStackInSlot(slot);
            if (ItemStack.isSameItemSameComponents(stored, stack) || ItemStack.isSameItem(stored, stack)) {
                return true;
            }
        }

        return false;
    }

    public boolean containsGeneratorSeedStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        for (int slot = 0; slot < getSlots(); slot++) {
            if (getExtractionMode(slot) == ItemExtractionMode.KEEP_ALL) {
                continue;
            }

            ItemStack stored = getStackInSlot(slot);
            if (ItemStack.isSameItemSameComponents(stored, stack) || ItemStack.isSameItem(stored, stack)) {
                return true;
            }
        }

        return false;
    }

    public boolean matchesIncoming(int slot, ItemStack incomingStack) {
        validateSlotIndex(slot);
        ItemStack storedStack = getStackInSlot(slot);
        if (storedStack.isEmpty() || incomingStack.isEmpty()) {
            return false;
        }
        if (ItemStack.isSameItemSameComponents(storedStack, incomingStack)) {
            return true;
        }
        return isTagMatchingEnabled(slot) && DeepNullTagDictionary.canMatch(storedStack, incomingStack);
    }

    public ItemStack insertIntoMatchingSlots(ItemStack stack, boolean simulate) {
        ItemStack transformedRemainder = tryInsertAutoTransformed(stack, simulate, false, DeepNullInventory::insertRawPickup, DeepNullInventory::insertIntoExistingSlotsOnly);
        if (transformedRemainder != null) {
            return transformedRemainder;
        }
        return insertIntoExistingSlotsOnly(stack, simulate);
    }

    public ItemStack insertIntoFirstAvailableSlot(ItemStack stack, boolean simulate) {
        ItemStack transformedRemainder = tryInsertAutoTransformed(stack, simulate, false,
                DeepNullInventory::insertPreparedIntoFirstAvailableSlot, DeepNullInventory::insertPreparedIntoFirstAvailableSlot);
        if (transformedRemainder != null) {
            return transformedRemainder;
        }
        return insertPreparedIntoFirstAvailableSlot(stack, simulate);
    }

    public ItemStack insertReturnedCraftingStack(ItemStack stack, boolean simulate) {
        if (fluidOnly || stack.isEmpty() || stack.getItem() instanceof DeepNullItem) {
            return stack;
        }

        ItemStack remaining = insertReturnedIntoMatchingSlots(stack, simulate, true);
        remaining = insertReturnedIntoMatchingSlots(remaining, simulate, false);
        for (int slot = 0; slot < getSlots() && !remaining.isEmpty(); slot++) {
            if (getStackInSlot(slot).isEmpty()) {
                remaining = insertReturnedItem(slot, remaining, simulate);
            }
        }
        return remaining;
    }

    public ItemStack insertPickedUpIntoMatchingSlots(ItemStack stack, boolean simulate) {
        ItemStack transformedRemainder = tryInsertAutoTransformed(stack, simulate, true, DeepNullInventory::insertRawPickup, DeepNullInventory::insertIntoExistingSlotsOnly);
        if (transformedRemainder != null) {
            return transformedRemainder;
        }
        return insertIntoExistingSlotsOnly(stack, simulate);
    }

    public ItemStack insertIntoExistingSlotsOnly(ItemStack stack, boolean simulate) {
        ItemStack remaining = insertIntoMatchingSlotsPrepared(stack, simulate, true);
        remaining = insertIntoMatchingSlotsPrepared(remaining, simulate, false);
        return voidFuzzyMatches(remaining, simulate);
    }

    /**
     * Automation (hoppers, pipes) inserting into a docked Null: fill the slots that already hold the item first, then
     * an empty slot, the same order the Null uses for its own inserts. No compression or auto-smelting.
     */
    public ItemStack insertForAutomation(ItemStack stack, boolean simulate) {
        if (fluidOnly || stack.isEmpty()) {
            return stack;
        }
        return insertPreparedIntoFirstAvailableSlot(stack, simulate);
    }

    /** As {@link #insertForAutomation}, but what a slot's void limit leaves over is destroyed. */
    public ItemStack insertForAutomationVoiding(ItemStack stack, boolean simulate) {
        ItemStack remaining = insertForAutomation(stack, simulate);
        if (remaining.isEmpty() || !hasVoidLimits()) {
            return remaining;
        }
        if (simulate) {
            // Whether the slots end up full only shows once the item is stored, so store it in a copy.
            DeepNullInventory copy = simulationCopy();
            remaining = copy.insertForAutomation(stack, false);
            return copy.voidsAboveLimit(remaining) ? ItemStack.EMPTY : remaining;
        }
        return voidsAboveLimit(remaining) ? ItemStack.EMPTY : remaining;
    }

    /** True when a slot already holding this item (or tag-matching it) still has room for at least one more. */
    public boolean hasMatchingSlotWithRoom(ItemStack stack) {
        if (fluidOnly || stack.isEmpty()) {
            return false;
        }
        return insertIntoExistingSlotsOnly(stack.copyWithCount(1), true).isEmpty();
    }

    public ItemStack insertPickedUpIntoFirstAvailableSlot(ItemStack stack, boolean simulate) {
        ItemStack transformedRemainder = tryInsertAutoTransformed(stack, simulate, true, DeepNullInventory::insertRawPickup, DeepNullInventory::insertRawPickup);
        if (transformedRemainder != null) {
            return transformedRemainder;
        }
        return insertRawPickup(stack, simulate);
    }

    private ItemStack insertRawPickup(ItemStack stack, boolean simulate) {
        // An item that already has a slot stays in it: when that slot is full the overflow is voided
        // (voidFullItemsOnPickup) or left for the player's inventory, and never starts a second slot.
        if (hasStoredMatch(stack)) {
            return insertIntoExistingSlotsOnly(stack, simulate);
        }
        return insertPreparedIntoFirstAvailableSlot(stack, simulate);
    }

    private boolean hasStoredMatch(ItemStack stack) {
        for (int slot = 0; slot < getSlots(); slot++) {
            if (!getStackInSlot(slot).isEmpty() && matchesIncoming(slot, stack)) {
                return true;
            }
        }
        return false;
    }

    public boolean shouldVoidOverflowingPickup(ItemStack stack) {
        if (fluidOnly || stack.isEmpty() || stack.getItem() instanceof DeepNullItem || !passesFilter(stack)) {
            return false;
        }

        boolean matchedStoredSlot = false;
        for (int slot = 0; slot < getSlots(); slot++) {
            ItemStack existing = getStackInSlot(slot);
            if (existing.isEmpty() || !matchesIncoming(slot, stack)) {
                continue;
            }
            matchedStoredSlot = true;
            if (existing.getCount() < getSlotLimit(slot)) {
                return false;
            }
        }

        return matchedStoredSlot;
    }

    public boolean transferItemsToTarget(IItemHandler target) {
        if (transferOutputMode.isLocked()) {
            return false;
        }
        return transferOutputMode.matchingOnly()
                ? moveItemsToMatchingTarget(target)
                : moveItemsToAnyTarget(target);
    }

    public boolean transferItemsFromTargetMatching(IItemHandler target) {
        boolean movedAny = false;
        for (int targetSlot = 0; targetSlot < target.getSlots(); targetSlot++) {
            ItemStack preview = target.getStackInSlot(targetSlot);
            if (preview.isEmpty()) {
                continue;
            }

            ItemStack remainder = insertIntoExistingSlotsOnly(preview.copy(), true);
            int accepted = preview.getCount() - remainder.getCount();
            if (accepted <= 0) {
                continue;
            }

            ItemStack extracted = target.extractItem(targetSlot, accepted, false);
            if (extracted.isEmpty()) {
                continue;
            }

            ItemStack leftover = insertIntoExistingSlotsOnly(extracted, false);
            int moved = extracted.getCount() - leftover.getCount();
            if (moved <= 0) {
                if (!leftover.isEmpty()) {
                    reinsertIntoTarget(target, targetSlot, leftover);
                }
                continue;
            }

            if (!leftover.isEmpty()) {
                reinsertIntoTarget(target, targetSlot, leftover);
            }
            movedAny = true;
        }
        return movedAny;
    }

    public boolean transferFluidsToTarget(IFluidHandler target) {
        if (transferOutputMode.isLocked()) {
            return false;
        }
        return transferOutputMode.matchingOnly()
                ? moveFluidsToMatchingTarget(target)
                : moveFluidsToAnyTarget(target);
    }

    public boolean transferFluidsFromTargetMatching(IFluidHandler target) {
        boolean movedAny = false;
        boolean progressed;
        do {
            progressed = false;
            for (int tank = 0; tank < target.getTanks(); tank++) {
                FluidStack available = target.getFluidInTank(tank);
                if (available.isEmpty()) {
                    continue;
                }

                int accepted = fillExistingFluidSlotsOnly(available.copy(), true);
                if (accepted <= 0) {
                    continue;
                }

                FluidStack drained = target.drain(available.copyWithAmount(accepted), IFluidHandler.FluidAction.EXECUTE);
                if (drained.isEmpty()) {
                    continue;
                }

                int inserted = fillExistingFluidSlotsOnly(drained, false);
                if (inserted <= 0) {
                    target.fill(drained, IFluidHandler.FluidAction.EXECUTE);
                    continue;
                }

                if (inserted < drained.getAmount()) {
                    target.fill(drained.copyWithAmount(drained.getAmount() - inserted), IFluidHandler.FluidAction.EXECUTE);
                }
                movedAny = true;
                progressed = true;
            }
        } while (progressed);
        return movedAny;
    }

    private ItemStack insertPreparedIntoFirstAvailableSlot(ItemStack stack, boolean simulate) {
        if (!passesFilter(stack)) {
            return stack;
        }
        ItemStack remaining = insertIntoMatchingSlotsPrepared(stack, simulate, true);
        remaining = insertIntoMatchingSlotsPrepared(remaining, simulate, false);
        remaining = voidFuzzyMatches(remaining, simulate);
        if (hasVoidLimitFor(remaining)) {
            return remaining;
        }
        for (int slot = 0; slot < getSlots() && !remaining.isEmpty(); slot++) {
            if (getStackInSlot(slot).isEmpty()) {
                remaining = insertItem(slot, remaining, simulate);
                if (voidLimits[slot] > 0) {
                    break;
                }
            }
        }
        return remaining;
    }

    private ItemStack insertReturnedIntoMatchingSlots(ItemStack stack, boolean simulate, boolean exactMatchOnly) {
        ItemStack remaining = stack;
        for (int slot = 0; slot < getSlots() && !remaining.isEmpty(); slot++) {
            ItemStack existing = getStackInSlot(slot);
            if (existing.isEmpty()) {
                continue;
            }
            boolean exactMatch = ItemStack.isSameItemSameComponents(existing, remaining);
            if (exactMatchOnly != exactMatch) {
                continue;
            }
            if (!exactMatchOnly && !matchesIncoming(slot, remaining)) {
                continue;
            }
            remaining = insertReturnedItem(slot, remaining, simulate);
        }
        return remaining;
    }

    @Override
    public int getSlotLimit(int slot) {
        return tier.perSlotCapacity();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        validateSlotIndex(slot);
        if (fluidOnly) {
            return false;
        }
        if (stack.isEmpty() || stack.getCount() <= 0 || stack.getItem() instanceof DeepNullItem) {
            return false;
        }
        if (!passesFilter(stack)) {
            return false;
        }
        if (supportsLocking() && locked) {
            return false;
        }
        ItemStack existing = getStackInSlot(slot);
        return existing.isEmpty() || matchesIncoming(slot, stack);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        validateSlotIndex(slot);
        if (!isItemValid(slot, stack)) {
            return stack;
        }

        ItemStack existing = getStackInSlot(slot);
        int limit = getFillLimit(slot);
        if (existing.isEmpty()) {
            int inserted = Math.min(stack.getCount(), limit);
            if (!simulate) {
                setStackInSlot(slot, stack.copyWithCount(inserted));
            }
            return remainder(stack, inserted);
        }

        ItemStack normalizedInsert = normalizeForInsert(slot, stack);
        if (normalizedInsert.isEmpty()) {
            return stack;
        }

        int space = limit - existing.getCount();
        if (space <= 0) {
            return stack;
        }

        int inserted = Math.min(space, normalizedInsert.getCount());
        if (!simulate) {
            existing.grow(inserted);
            onContentsChanged(slot);
        }
        return remainder(stack, inserted);
    }

    private ItemStack insertReturnedItem(int slot, ItemStack stack, boolean simulate) {
        validateSlotIndex(slot);
        if (stack.isEmpty() || stack.getCount() <= 0 || stack.getItem() instanceof DeepNullItem) {
            return stack;
        }

        ItemStack existing = getStackInSlot(slot);
        int limit = getSlotLimit(slot);
        if (existing.isEmpty()) {
            int inserted = Math.min(stack.getCount(), limit);
            if (!simulate) {
                setStackInSlot(slot, stack.copyWithCount(inserted));
            }
            return remainder(stack, inserted);
        }

        ItemStack normalizedInsert = normalizeForInsert(slot, stack);
        if (normalizedInsert.isEmpty()) {
            return stack;
        }

        int space = limit - existing.getCount();
        if (space <= 0) {
            return stack;
        }

        int inserted = Math.min(space, normalizedInsert.getCount());
        if (!simulate) {
            existing.grow(inserted);
            onContentsChanged(slot);
        }
        return remainder(stack, inserted);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return extractItemInternal(slot, amount, simulate, false);
    }

    public ItemStack consumeStoredItem(int slot, int amount) {
        return extractItemInternal(slot, amount, false, true);
    }

    @Override
    protected void onContentsChanged(int slot) {
        super.onContentsChanged(slot);
        // An emptied slot keeps its extraction setting, like its placement setting (always remember slot settings).
        if (!fluidOnly && contentMode == DeepNullContentMode.ITEMS) {
            if (selectedSlot >= 0 && getStackInSlot(selectedSlot).isEmpty()) {
                selectedSlot = findNextOccupiedSlot(selectedSlot, true);
                if (selectedSlot >= 0 && getStackInSlot(selectedSlot).isEmpty()) {
                    selectedSlot = -1;
                }
            } else if (selectedSlot < 0) {
                selectedSlot = findFirstOccupiedSlot();
            }
        }
        if (!supportsTagMatching(slot)) {
            tagMatchingModes[slot] = false;
        }
        save();
    }

    private ItemStack insertIntoMatchingSlotsPrepared(ItemStack stack, boolean simulate, boolean exactMatchOnly) {
        ItemStack remaining = stack;
        for (int slot = 0; slot < getSlots() && !remaining.isEmpty(); slot++) {
            ItemStack existing = getStackInSlot(slot);
            if (existing.isEmpty()) {
                continue;
            }
            boolean exactMatch = ItemStack.isSameItemSameComponents(existing, remaining);
            if (exactMatchOnly != exactMatch) {
                continue;
            }
            if (!exactMatchOnly && !matchesIncoming(slot, remaining)) {
                continue;
            }
            if (exactMatchOnly || isTagMatchingEnabled(slot)) {
                remaining = insertItem(slot, remaining, simulate);
            }
        }
        return remaining;
    }

    private @Nullable ItemStack tryInsertAutoSmelted(ItemStack stack) {
        SmeltConversion conversion = resolveAutoSmelt(stack);
        if (conversion == null || !passesFilter(conversion.outputSample())) {
            return null;
        }

        DeepNullInventory simulationInventory = simulationCopy();
        ItemStack convertedStack = conversion.outputForInputs(stack.getCount());
        ItemStack convertedRemainder = simulationInventory.insertRawPickup(convertedStack, false);
        int insertedOutput = convertedStack.getCount() - convertedRemainder.getCount();
        int consumedInputs = insertedOutput / conversion.outputPerInput();
        if (consumedInputs <= 0) {
            // With no room for the smelted item, the raw one is stored as usual.
            return null;
        }

        insertRawPickup(conversion.outputForInputs(consumedInputs), false);
        fireConversionAdvancement(dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.AUTO_SMELT);
        return remainder(stack, consumedInputs);
    }

    /** Stores items without converting them, by the rules of the insert that asked for the conversion. */
    @FunctionalInterface
    private interface RawInsert {
        ItemStack insert(DeepNullInventory inventory, ItemStack stack, boolean simulate);
    }

    private DeepNullInventory simulationCopy() {
        DeepNullInventory copy = new DeepNullInventory(tier, backingStack.copy(), registriesSupplier, null);
        copy.simulationOnly = true;
        return copy;
    }

    private void fireConversionAdvancement(String action) {
        if (!simulationOnly) {
            dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fireForActor(action);
        }
    }

    /**
     * @param outputInsert where the converted items go
     * @param rawInsert where the raw items that aren't converted go
     */
    private @Nullable ItemStack tryInsertAutoCompressed(ItemStack stack, RawInsert outputInsert, RawInsert rawInsert) {
        CompressionConversion conversion = resolveCompression(stack);
        if (conversion == null || !passesFilter(conversion.outputSample())) {
            return null;
        }

        DeepNullInventory simulationInventory = simulationCopy();
        ItemStack convertedStack = conversion.outputForInputs(stack.getCount());
        ItemStack convertedRemainder = outputInsert.insert(simulationInventory, convertedStack, false);
        int insertedOutput = convertedStack.getCount() - convertedRemainder.getCount();
        int consumedInputs = conversion.inputCountForProduced(insertedOutput);
        if (consumedInputs <= 0) {
            // Compression is optional; a full output must not block normal storage of the input.
            return null;
        }

        outputInsert.insert(this, conversion.outputForInputs(consumedInputs), false);
        fireConversionAdvancement(dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.COMPRESS);
        ItemStack leftover = remainder(stack, consumedInputs);
        // Items short of a whole craft, or whose output has no room, are stored raw.
        return leftover.isEmpty() ? leftover : rawInsert.insert(this, leftover, false);
    }

    /**
     * Smelts, then compresses, as the installed upgrades allow. Whatever has no room once converted is stored raw.
     * What a pickup makes follows the pickup rule too: an item that has a slot never starts a second one.
     *
     * @param outputInsert where the compressed items go
     * @param rawInsert where the raw items that aren't converted go
     * @return what is left over, or null when nothing was converted
     */
    private @Nullable ItemStack tryInsertAutoTransformed(ItemStack stack, boolean simulate, boolean allowAutoSmelt, RawInsert outputInsert, RawInsert rawInsert) {
        if (!(allowAutoSmelt && resolveAutoSmelt(stack) != null) && resolveCompression(stack) == null) {
            return null;
        }
        if (simulate) {
            // Each step takes up room the next one can't use, so run the real insert on a copy.
            return simulationCopy().tryInsertAutoTransformed(stack, false, allowAutoSmelt, outputInsert, rawInsert);
        }

        ItemStack smeltedRemainder = allowAutoSmelt ? tryInsertAutoSmelted(stack) : null;
        if (smeltedRemainder == null) {
            return tryInsertAutoCompressed(stack, outputInsert, rawInsert);
        }
        if (smeltedRemainder.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack compressedRemainder = tryInsertAutoCompressed(smeltedRemainder, outputInsert, rawInsert);
        return compressedRemainder != null ? compressedRemainder : rawInsert.insert(this, smeltedRemainder, false);
    }

    private ItemStack extractItemInternal(int slot, int amount, boolean simulate, boolean ignoreExtractionMode) {
        if (slot < 0 || slot >= getSlots() || amount <= 0) {
            return ItemStack.EMPTY;
        }

        ItemStack existing = getStackInSlot(slot);
        if (existing.isEmpty()) {
            return ItemStack.EMPTY;
        }

        int maxAvailable = ignoreExtractionMode ? existing.getCount() : getExtractableAmount(slot);
        int extracted = Math.min(amount, existing.getMaxStackSize());
        extracted = Math.min(extracted, maxAvailable);
        if (extracted <= 0) {
            return ItemStack.EMPTY;
        }

        ItemStack result = existing.copyWithCount(extracted);
        if (!simulate && !(supportsLocking() && locked)) {
            existing.shrink(extracted);
            if (existing.isEmpty()) {
                setStackInSlot(slot, ItemStack.EMPTY);
            } else {
                onContentsChanged(slot);
            }
        }
        return result;
    }

    private boolean moveItemsToAnyTarget(IItemHandler target) {
        boolean movedAny = false;
        boolean progressed;
        do {
            progressed = false;
            for (int slot = 0; slot < getSlots(); slot++) {
                ItemStack extractable = getExtractableStackInSlot(slot);
                if (extractable.isEmpty()) {
                    continue;
                }

                ItemStack remaining = extractable.copy();
                for (int targetSlot = 0; targetSlot < target.getSlots() && !remaining.isEmpty(); targetSlot++) {
                    remaining = target.insertItem(targetSlot, remaining, false);
                }

                int moved = extractable.getCount() - remaining.getCount();
                if (moved <= 0) {
                    continue;
                }

                extractItem(slot, moved, false);
                movedAny = true;
                progressed = true;
            }
        } while (progressed);
        return movedAny;
    }

    private boolean moveItemsToMatchingTarget(IItemHandler target) {
        boolean movedAny = false;
        boolean progressed;
        do {
            progressed = false;
            for (int slot = 0; slot < getSlots(); slot++) {
                ItemStack extractable = getExtractableStackInSlot(slot);
                if (extractable.isEmpty()) {
                    continue;
                }

                if (!targetContainsMatchingItem(target, extractable)) {
                    continue;
                }

                ItemStack remaining = extractable.copy();
                for (int targetSlot = 0; targetSlot < target.getSlots() && !remaining.isEmpty(); targetSlot++) {
                    ItemStack targetStack = target.getStackInSlot(targetSlot);
                    if (!targetStack.isEmpty()
                            && !ItemStack.isSameItemSameComponents(targetStack, extractable)
                            && !ItemStack.isSameItem(targetStack, extractable)) {
                        continue;
                    }
                    remaining = target.insertItem(targetSlot, remaining, false);
                }

                int moved = extractable.getCount() - remaining.getCount();
                if (moved <= 0) {
                    continue;
                }

                extractItem(slot, moved, false);
                movedAny = true;
                progressed = true;
            }
        } while (progressed);
        return movedAny;
    }

    private boolean targetContainsMatchingItem(IItemHandler target, ItemStack candidate) {
        for (int slot = 0; slot < target.getSlots(); slot++) {
            ItemStack targetStack = target.getStackInSlot(slot);
            if (targetStack.isEmpty()) {
                continue;
            }
            if (ItemStack.isSameItemSameComponents(targetStack, candidate) || ItemStack.isSameItem(targetStack, candidate)) {
                return true;
            }
        }
        return false;
    }

    private boolean moveFluidsToAnyTarget(IFluidHandler target) {
        boolean movedAny = false;
        boolean progressed;
        do {
            progressed = false;
            for (int slot = 0; slot < getFluidSlotCount(); slot++) {
                FluidStack stored = getFluidInSlot(slot);
                if (stored.isEmpty()) {
                    continue;
                }

                int accepted = target.fill(stored.copy(), IFluidHandler.FluidAction.SIMULATE);
                if (accepted <= 0) {
                    continue;
                }

                FluidStack drained = drainFluid(slot, accepted, false);
                if (drained.isEmpty()) {
                    continue;
                }

                int filled = target.fill(drained, IFluidHandler.FluidAction.EXECUTE);
                if (filled <= 0) {
                    restoreFluid(slot, drained, false);
                    continue;
                }

                if (filled < drained.getAmount()) {
                    restoreFluid(slot, drained.copyWithAmount(drained.getAmount() - filled), false);
                }
                movedAny = true;
                progressed = true;
            }
        } while (progressed);
        return movedAny;
    }

    private boolean moveFluidsToMatchingTarget(IFluidHandler target) {
        boolean movedAny = false;
        boolean progressed;
        do {
            progressed = false;
            for (int slot = 0; slot < getFluidSlotCount(); slot++) {
                FluidStack stored = getFluidInSlot(slot);
                if (stored.isEmpty()) {
                    continue;
                }

                if (!targetContainsMatchingFluid(target, stored)) {
                    continue;
                }

                int accepted = target.fill(stored.copy(), IFluidHandler.FluidAction.SIMULATE);
                if (accepted <= 0) {
                    continue;
                }

                FluidStack drained = drainFluid(slot, accepted, false);
                if (drained.isEmpty()) {
                    continue;
                }

                int filled = target.fill(drained, IFluidHandler.FluidAction.EXECUTE);
                if (filled <= 0) {
                    restoreFluid(slot, drained, false);
                    continue;
                }

                if (filled < drained.getAmount()) {
                    restoreFluid(slot, drained.copyWithAmount(drained.getAmount() - filled), false);
                }
                movedAny = true;
                progressed = true;
            }
        } while (progressed);
        return movedAny;
    }

    private boolean targetContainsMatchingFluid(IFluidHandler target, FluidStack candidate) {
        for (int tank = 0; tank < target.getTanks(); tank++) {
            FluidStack targetFluid = target.getFluidInTank(tank);
            if (!targetFluid.isEmpty()
                    && FluidStack.isSameFluidSameComponents(targetFluid, candidate)
                    && target.isFluidValid(tank, candidate)) {
                return true;
            }
        }
        return false;
    }

    private void reinsertIntoTarget(IItemHandler target, int preferredSlot, ItemStack stack) {
        ItemStack remaining = target.insertItem(preferredSlot, stack, false);
        for (int slot = 0; slot < target.getSlots() && !remaining.isEmpty(); slot++) {
            if (slot == preferredSlot) {
                continue;
            }
            remaining = target.insertItem(slot, remaining, false);
        }
    }

    private ItemStack normalizeForInsert(int slot, ItemStack incomingStack) {
        ItemStack existing = getStackInSlot(slot);
        if (existing.isEmpty()) {
            return incomingStack;
        }
        if (ItemStack.isSameItemSameComponents(existing, incomingStack)) {
            return incomingStack;
        }
        if (isTagMatchingEnabled(slot) && DeepNullTagDictionary.canMatch(existing, incomingStack)) {
            return existing.copyWithCount(incomingStack.getCount());
        }
        return ItemStack.EMPTY;
    }

    private void load() {
        HolderLookup.Provider registries = registriesSupplier.get();
        if (backingStack.isEmpty() || registries == null) {
            return;
        }
        CompoundTag tag = backingStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!hasCompound(tag, ROOT_TAG)) {
            return;
        }
        CompoundTag root = tag.getCompoundOrEmpty(ROOT_TAG);
        originChannel = EnderChannels.parseUuid(root.getStringOr(ENDER_CHANNEL_TAG, ""));
        boolean wasCutOff = root.getBooleanOr(ENDER_CUT_OFF_TAG, false);
        enderCutOff = wasCutOff;
        readPrimaryStorageFromRoot(registries, root);
        if (hasCompound(root, UPGRADES_TAG)) {
            upgradeHandler.deserializeNBT(registries, root.getCompoundOrEmpty(UPGRADES_TAG));
            upgradeHandler.ensureSlotCount();
        }
        filter.load(registries, root);
        readItemList(registries, root.getListOrEmpty(AUTO_SMELT_FILTER_ITEMS_TAG), autoSmeltFilterStacks);
        selectedSlot = root.getIntOr(SELECTED_TAG, -1);
        readEnumModes(root.getIntArray(EXTRACTION_TAG).orElseGet(() -> new int[0]), extractionModes, ItemExtractionMode.values(), ItemExtractionMode.KEEP_1);
        readIntModes(root.getIntArray(CUSTOM_EXTRACTION_TAG).orElseGet(() -> new int[0]), customExtractionAmounts);
        readIntModes(root.getIntArray(VOID_LIMIT_TAG).orElseGet(() -> new int[0]), voidLimits);
        readEnumModes(root.getIntArray(PLACEMENT_TAG).orElseGet(() -> new int[0]), placementModes, ItemPlacementMode.values(), ItemPlacementMode.KEEP_1);
        readBooleanModes(root.getByteArray(TAG_MATCHING_TAG).orElseGet(() -> new byte[0]), tagMatchingModes);
        readFuzzySettings(root);
        locked = supportsLocking() && root.getBooleanOr(LOCKED_TAG, false);
        autoSmeltFilterMode = normalizeAutoSmeltFilterMode(DeepNullFilterMode.byId(root.getIntOr(AUTO_SMELT_FILTER_MODE_TAG, DeepNullFilterMode.WHITELIST.ordinal())));
        contentMode = fluidOnly
                ? DeepNullContentMode.FLUIDS
                : DeepNullContentMode.byId(root.getIntOr(CONTENT_MODE_TAG, DeepNullContentMode.ITEMS.ordinal()));
        storedEnergy = Math.max(0, root.getIntOr(ENERGY_TAG, 0));
        chargingEnabled = root.getBooleanOr(CHARGING_TAG, false);
        transferOutputMode = readTransferOutputMode(root);
        transferDirectionMode = readTransferDirectionMode(root);
        autoPickupEnabled = root.getBooleanOr(AUTO_PICKUP_TAG, DeepNullConfig.defaultAutoPickupEnabled());
        autoFeedingEnabled = root.getBooleanOr(AUTO_FEEDING_TAG, DeepNullConfig.defaultAutoFeedingEnabled());
        autoSmeltingEnabled = root.getBooleanOr(AUTO_SMELTING_TAG, DeepNullConfig.defaultAutoSmeltingEnabled());
        stoneGeneratorVariant = StoneGeneratorVariant.byId(root.getIntOr(STONE_GENERATOR_VARIANT_TAG, StoneGeneratorVariant.COBBLESTONE.ordinal()));
        spongeEnabled = root.getBooleanOr(SPONGE_ENABLED_TAG, true);
        stoneworksTargetStacks = root.getIntOr(STONEWORKS_AMOUNT_TAG, DeepNullConfig.defaultStoneworksAmount());
        if (hasByteArray(root, STONEWORKS_MONITOR_TAG)) {
            readBooleanModes(root.getByteArray(STONEWORKS_MONITOR_TAG).orElse(new byte[0]), stoneworksMonitoring);
        } else {
            Arrays.fill(stoneworksMonitoring, true);
        }
        stoneworksCursor = root.getIntOr(STONEWORKS_CURSOR_TAG, 0);
        frameColor = hasNumeric(root, FRAME_COLOR_TAG)
                ? root.getIntOr(FRAME_COLOR_TAG, defaultFrameColor())
                : defaultFrameColor();
        glassColor = hasNumeric(root, GLASS_COLOR_TAG)
                ? root.getIntOr(GLASS_COLOR_TAG, defaultGlassColor())
                : defaultGlassColor();
        styleVariant = StyleGlassVariant.byId(root.getStringOr(STYLE_VARIANT_TAG, ""));
        if (!styleVariant.supports(fluidOnly)) {
            styleVariant = StyleGlassVariant.DEFAULT;
        }
        trimPattern = NullTrimPattern.byId(root.getStringOr(TRIM_PATTERN_TAG, NullTrimPattern.NONE.id()));
        trimColor = trimPattern == NullTrimPattern.NONE
                ? NullTrimPattern.DEFAULT_COLOR
                : sanitizeStyleColor(root.getIntOr(TRIM_COLOR_TAG, NullTrimPattern.DEFAULT_COLOR));

        EnderChannels.Channel channel = resolveChannel(true);
        if (enderCutOff != wasCutOff) {
            storeEnderCutOff();
        }
        if (channel != null) {
            overlayChannelStorage(registries, channel);
            cacheLinkedStorageLocallyIfChanged(registries);
        } else if (isOnEnderChannel()) {
            overlayMirrorStorageFromRoot(registries, root);
        }

        if (selectedSlot < -1 || selectedSlot >= getSlots()) {
            selectedSlot = -1;
        }
        if (fluidOnly) {
            if (selectedSlot < 0 && getFluidSlotCount() > 0) {
                selectedSlot = 0;
            }
        } else if (selectedSlot >= 0 && getStackInSlot(selectedSlot).isEmpty()) {
            selectedSlot = findFirstOccupiedSlot();
        }
        sanitizeState();
    }

    private void save() {
        HolderLookup.Provider registries = registriesSupplier.get();
        if (backingStack.isEmpty() || registries == null) {
            return;
        }

        sanitizeState();

        CompoundTag tag = backingStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag root = tag.getCompound(ROOT_TAG).map(CompoundTag::copy).orElseGet(CompoundTag::new);
        EnderChannels.Channel channel = resolveChannel(false);

        writeLocalStateToRoot(root, registries);
        if (originChannel != null) {
            root.putString(ENDER_CHANNEL_TAG, originChannel.toString());
        } else {
            root.remove(ENDER_CHANNEL_TAG);
        }
        if (enderCutOff) {
            root.putBoolean(ENDER_CUT_OFF_TAG, true);
        } else {
            root.remove(ENDER_CUT_OFF_TAG);
        }
        if (channel != null) {
            writeMirrorStorageToRoot(root, registries);
            CustomData.update(DataComponents.CUSTOM_DATA, backingStack, customTag -> customTag.put(ROOT_TAG, root));
            if (!simulationOnly) {
                writeChannelStorage(registries, channel);
            }
        } else if (showingLinkedStorage && EnderChannels.get() == null && isOnEnderChannel()) {
            // Client side: channels live only on the server, so the lists are the channel's mirror. The server
            // syncs slots into this view one at a time; keep them in the mirror instead of swapping the view for
            // this Null's own (empty) items, which dropped whatever the first synced slot held.
            writeMirrorStorageToRoot(root, registries);
            CustomData.update(DataComponents.CUSTOM_DATA, backingStack, customTag -> customTag.put(ROOT_TAG, root));
        } else {
            if (showingLinkedStorage) {
                // The lists hold a channel's view (the card was removed, the channel is gone, or it cannot be
                // reached from here). That view must never be saved as this Null's own items.
                readPrimaryStorageFromRoot(registries, root);
            }
            writePrimaryStorageToRoot(root, registries);
            clearMirrorStorage(root);
            CustomData.update(DataComponents.CUSTOM_DATA, backingStack, customTag -> customTag.put(ROOT_TAG, root));
        }

        if (changeListener != null) {
            changeListener.run();
        }
    }

    private void readPrimaryStorageFromRoot(HolderLookup.Provider registries, CompoundTag root) {
        showingLinkedStorage = false;
        shownChannel = null;
        clearStorageContents();
        if (!fluidOnly) {
            if (hasList(root, ITEMS_TAG)) {
                readStoredItemList(registries, root.getListOrEmpty(ITEMS_TAG), stacks);
            } else if (hasCompound(root, ITEMS_TAG)) {
                deserializeNBT(registries, root.getCompoundOrEmpty(ITEMS_TAG));
            }
        }
        if (supportsFluidStorage()) {
            if (hasList(root, FLUIDS_TAG)) {
                readFluidList(registries, root.getListOrEmpty(FLUIDS_TAG), fluidStacks);
            } else if (hasCompound(root, "Fluid")) {
                FluidStack migrated = FluidStack.parseOptional(registries, root.getCompoundOrEmpty("Fluid"));
                if (!migrated.isEmpty() && !fluidStacks.isEmpty()) {
                    fluidStacks.set(0, migrated);
                }
            }
            if (hasList(root, CHEMICALS_TAG)) {
                readChemicalList(root.getListOrEmpty(CHEMICALS_TAG), chemicalStacks);
            }
        }
    }

    private void overlayChannelStorage(HolderLookup.Provider registries, EnderChannels.Channel channel) {
        showingLinkedStorage = true;
        shownChannel = channel.id();
        readStorageFromRoot(registries, channel.storage(), ITEMS_TAG, FLUIDS_TAG, CHEMICALS_TAG);
    }

    private void overlayMirrorStorageFromRoot(HolderLookup.Provider registries, CompoundTag root) {
        showingLinkedStorage = true;
        readStorageFromRoot(registries, root, ENDER_MIRROR_ITEMS_TAG, ENDER_MIRROR_FLUIDS_TAG, ENDER_MIRROR_CHEMICALS_TAG);
    }

    private void readStorageFromRoot(
            HolderLookup.Provider registries,
            CompoundTag root,
            String itemsKey,
            String fluidsKey,
            String chemicalsKey
    ) {
        clearStorageContents();
        if (!fluidOnly && hasList(root, itemsKey)) {
            readStoredItemList(registries, root.getListOrEmpty(itemsKey), stacks);
        }
        if (supportsFluidStorage()) {
            if (hasList(root, fluidsKey)) {
                readFluidList(registries, root.getListOrEmpty(fluidsKey), fluidStacks);
            }
            if (hasList(root, chemicalsKey)) {
                readChemicalList(root.getListOrEmpty(chemicalsKey), chemicalStacks);
            }
        }
    }

    private void writeLocalStateToRoot(CompoundTag root, HolderLookup.Provider registries) {
        root.put(UPGRADES_TAG, upgradeHandler.serializeNBT(registries));
        root.put(AUTO_SMELT_FILTER_ITEMS_TAG, writeItemList(registries, autoSmeltFilterStacks));
        root.putInt(SELECTED_TAG, selectedSlot);
        root.putIntArray(EXTRACTION_TAG, Arrays.stream(extractionModes).mapToInt(Enum::ordinal).toArray());
        root.putIntArray(CUSTOM_EXTRACTION_TAG, Arrays.copyOf(customExtractionAmounts, customExtractionAmounts.length));
        if (hasVoidLimits()) {
            root.putIntArray(VOID_LIMIT_TAG, Arrays.copyOf(voidLimits, voidLimits.length));
        } else {
            root.remove(VOID_LIMIT_TAG);
        }
        root.putIntArray(PLACEMENT_TAG, Arrays.stream(placementModes).mapToInt(Enum::ordinal).toArray());
        root.putByteArray(TAG_MATCHING_TAG, booleanModesAsBytes(tagMatchingModes));
        writeFuzzySettings(root);

        if (supportsLocking() && locked) {
            root.putBoolean(LOCKED_TAG, true);
        } else {
            root.remove(LOCKED_TAG);
        }

        if (hasInstalledUpgrade(DeepNullUpgradeType.FILTER)) {
            filter.save(registries, root);
        } else {
            NullFilter.remove(root);
        }

        if (hasInstalledUpgrade(DeepNullUpgradeType.AUTO_SMELTING)) {
            root.putInt(AUTO_SMELT_FILTER_MODE_TAG, normalizeAutoSmeltFilterMode(autoSmeltFilterMode).ordinal());
        } else {
            root.remove(AUTO_SMELT_FILTER_MODE_TAG);
        }

        if (!fluidOnly && contentMode != DeepNullContentMode.ITEMS) {
            root.putInt(CONTENT_MODE_TAG, contentMode.ordinal());
        } else {
            root.remove(CONTENT_MODE_TAG);
        }

        if (hasInstalledEnergyUpgrade() && storedEnergy > 0) {
            root.putInt(ENERGY_TAG, storedEnergy);
        } else {
            root.remove(ENERGY_TAG);
        }

        if (hasInstalledEnergyUpgrade() && chargingEnabled) {
            root.putBoolean(CHARGING_TAG, true);
        } else {
            root.remove(CHARGING_TAG);
        }

        if (transferOutputMode != TransferOutputMode.ALL) {
            root.putInt(TRANSFER_MODE_TAG, transferOutputMode.ordinal());
        } else {
            root.remove(TRANSFER_MODE_TAG);
        }

        if (transferOutputMode.isLocked()) {
            root.putBoolean(TRANSFER_LOCKED_TAG, true);
        } else {
            root.remove(TRANSFER_LOCKED_TAG);
        }

        if (transferDirectionMode != TransferDirectionMode.OMNIDIRECTIONAL) {
            root.putInt(TRANSFER_DIRECTION_TAG, transferDirectionMode.ordinal());
        } else {
            root.remove(TRANSFER_DIRECTION_TAG);
        }

        root.putBoolean(AUTO_PICKUP_TAG, autoPickupEnabled);
        root.putBoolean(AUTO_FEEDING_TAG, autoFeedingEnabled);
        root.putBoolean(AUTO_SMELTING_TAG, autoSmeltingEnabled);

        if (stoneGeneratorVariant != StoneGeneratorVariant.COBBLESTONE) {
            root.putInt(STONE_GENERATOR_VARIANT_TAG, stoneGeneratorVariant.ordinal());
        } else {
            root.remove(STONE_GENERATOR_VARIANT_TAG);
        }

        if (!spongeEnabled) {
            root.putBoolean(SPONGE_ENABLED_TAG, false);
        } else {
            root.remove(SPONGE_ENABLED_TAG);
        }

        if (stoneworksTargetStacks != DeepNullConfig.defaultStoneworksAmount()) {
            root.putInt(STONEWORKS_AMOUNT_TAG, stoneworksTargetStacks);
        } else {
            root.remove(STONEWORKS_AMOUNT_TAG);
        }
        root.putByteArray(STONEWORKS_MONITOR_TAG, booleanModesAsBytes(stoneworksMonitoring));
        if (stoneworksCursor != 0) {
            root.putInt(STONEWORKS_CURSOR_TAG, stoneworksCursor);
        } else {
            root.remove(STONEWORKS_CURSOR_TAG);
        }

        if (frameColor != defaultFrameColor()) {
            root.putInt(FRAME_COLOR_TAG, frameColor);
        } else {
            root.remove(FRAME_COLOR_TAG);
        }

        if (glassColor != defaultGlassColor()) {
            root.putInt(GLASS_COLOR_TAG, glassColor);
        } else {
            root.remove(GLASS_COLOR_TAG);
        }

        if (styleVariant != StyleGlassVariant.DEFAULT) {
            root.putString(STYLE_VARIANT_TAG, styleVariant.id());
        } else {
            root.remove(STYLE_VARIANT_TAG);
        }

        if (trimPattern != NullTrimPattern.NONE) {
            root.putString(TRIM_PATTERN_TAG, trimPattern.id());
            root.putInt(TRIM_COLOR_TAG, trimColor);
        } else {
            root.remove(TRIM_PATTERN_TAG);
            root.remove(TRIM_COLOR_TAG);
        }
    }

    private void writePrimaryStorageToRoot(CompoundTag root, HolderLookup.Provider registries) {
        if (!fluidOnly) {
            root.put(ITEMS_TAG, writeStoredItemList(registries, stacks, root.get(ITEMS_TAG)));
        }
        if (supportsFluidStorage()) {
            putOrRemoveList(root, FLUIDS_TAG, writeFluidList(registries, fluidStacks, root.get(FLUIDS_TAG)));
            putOrRemoveList(root, CHEMICALS_TAG, writeChemicalList(chemicalStacks));
        } else {
            root.remove(FLUIDS_TAG);
            root.remove(CHEMICALS_TAG);
        }
    }

    private void writeMirrorStorageToRoot(CompoundTag root, HolderLookup.Provider registries) {
        if (!fluidOnly) {
            putOrRemoveList(root, ENDER_MIRROR_ITEMS_TAG, writeStoredItemList(registries, stacks, root.get(ENDER_MIRROR_ITEMS_TAG)));
        }
        if (supportsFluidStorage()) {
            putOrRemoveList(root, ENDER_MIRROR_FLUIDS_TAG, writeFluidList(registries, fluidStacks, root.get(ENDER_MIRROR_FLUIDS_TAG)));
            putOrRemoveList(root, ENDER_MIRROR_CHEMICALS_TAG, writeChemicalList(chemicalStacks));
        } else {
            root.remove(ENDER_MIRROR_FLUIDS_TAG);
            root.remove(ENDER_MIRROR_CHEMICALS_TAG);
        }
    }

    private void clearMirrorStorage(CompoundTag root) {
        root.remove(ENDER_MIRROR_ITEMS_TAG);
        root.remove(ENDER_MIRROR_FLUIDS_TAG);
        root.remove(ENDER_MIRROR_CHEMICALS_TAG);
    }

    private void writeChannelStorage(HolderLookup.Provider registries, EnderChannels.Channel channel) {
        CompoundTag storage = channel.storage().copy();
        if (!fluidOnly) {
            putOrRemoveList(storage, ITEMS_TAG, writeStoredItemList(registries, stacks, storage.get(ITEMS_TAG)));
        }
        if (supportsFluidStorage()) {
            putOrRemoveList(storage, FLUIDS_TAG, writeFluidList(registries, fluidStacks, storage.get(FLUIDS_TAG)));
            putOrRemoveList(storage, CHEMICALS_TAG, writeChemicalList(chemicalStacks));
        }
        if (!storage.equals(channel.storage())) {
            channel.setStorage(storage);
        }
    }

    private void cacheLinkedStorageLocallyIfChanged(HolderLookup.Provider registries) {
        CompoundTag currentTag = backingStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag currentRoot = currentTag.getCompound(ROOT_TAG).map(CompoundTag::copy).orElseGet(CompoundTag::new);
        CompoundTag updatedRoot = currentRoot.copy();
        writeMirrorStorageToRoot(updatedRoot, registries);
        if (updatedRoot.equals(currentRoot)) {
            return;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, backingStack, tag -> tag.put(ROOT_TAG, updatedRoot));
        if (changeListener != null) {
            changeListener.run();
        }
    }

    // The installed card stopped or started working. The copy of the channel's contents kept for clients goes with it.
    private void storeEnderCutOff() {
        CustomData.update(DataComponents.CUSTOM_DATA, backingStack, tag -> {
            CompoundTag root = tag.getCompoundOrEmpty(ROOT_TAG);
            if (enderCutOff) {
                root.putBoolean(ENDER_CUT_OFF_TAG, true);
                clearMirrorStorage(root);
            } else {
                root.remove(ENDER_CUT_OFF_TAG);
            }
            tag.put(ROOT_TAG, root);
        });
        if (changeListener != null) {
            changeListener.run();
        }
    }

    private void clearStorageContents() {
        for (int slot = 0; slot < stacks.size(); slot++) {
            stacks.set(slot, ItemStack.EMPTY);
        }
        for (int slot = 0; slot < fluidStacks.size(); slot++) {
            fluidStacks.set(slot, FluidStack.EMPTY);
        }
        for (int slot = 0; slot < chemicalStacks.size(); slot++) {
            chemicalStacks.set(slot, StoredChemical.EMPTY);
        }
    }

    private void putOrRemoveList(CompoundTag root, String key, net.minecraft.nbt.ListTag value) {
        if (value.isEmpty()) {
            root.remove(key);
            return;
        }
        root.put(key, value);
    }

    private ItemStack getEnderUpgradeStack() {
        if (DeepNullUpgradeType.ENDER.slot() < 0 || DeepNullUpgradeType.ENDER.slot() >= upgradeHandler.getSlots()) {
            return ItemStack.EMPTY;
        }
        return upgradeHandler.getStackInSlot(DeepNullUpgradeType.ENDER.slot());
    }

    public void snapshotLinkedStorage(net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext tx) {
        EnderChannels.Channel channel = resolveChannel(false);
        if (channel != null) channel.snapshot(tx);
    }

    /** True when this Null is on an Ender channel, through a linked card or as the Null the channel started from. */
    public boolean isOnEnderChannel() {
        return originChannel != null || !enderCutOff && hasMatchingEnderCard();
    }

    /** True when this Null's contents can change without the Null itself changing: a card that is cut off may work again. */
    public boolean dependsOnEnderChannel() {
        return originChannel != null || hasMatchingEnderCard();
    }

    /**
     * True when the installed Ender card doesn't work because the storage is no longer shared with who linked it. The
     * Null then shows its own contents, as if the card weren't there.
     */
    public boolean isEnderCutOff() {
        return enderCutOff && hasMatchingEnderCard();
    }

    /**
     * For the client's copy in an open menu: the server decides whether the card works. The menu's slots already hold
     * what the server shows, so they now count as this Null's own contents, or as the channel's.
     */
    public void setSyncedEnderCutOff(boolean cutOff) {
        if (enderCutOff != cutOff) {
            enderCutOff = cutOff;
            showingLinkedStorage = isOnEnderChannel();
        }
    }

    private boolean hasMatchingEnderCard() {
        return EnderUpgradeItem.matchesNull(getEnderUpgradeStack(), tier, fluidOnly);
    }

    /** The channel this Null shows, or null when it has none, it cannot be reached, or this is not the server thread. */
    public @Nullable UUID getEnderChannelId() {
        EnderChannels.Channel channel = resolveChannel(false);
        return channel == null ? null : channel.id();
    }

    private @Nullable EnderChannels.Channel resolveChannel(boolean allowMutation) {
        EnderChannels channels = EnderChannels.get();
        if (channels == null) {
            return null;
        }
        enderCutOff = false;
        ItemStack card = getEnderUpgradeStack();
        UUID id = null;
        if (!card.isEmpty() && EnderUpgradeItem.isLinked(card)) {
            if (!EnderUpgradeItem.matchesNull(card, tier, fluidOnly)) {
                return null;
            }
            id = EnderUpgradeItem.getChannel(card);
            if (id == null) {
                if (!allowMutation) {
                    return null;
                }
                id = migrateLegacyLink(channels, card);
            }
            if (id != null && !id.equals(shownChannel) && !mayUse(channels.channel(id), card)) {
                enderCutOff = true;
                id = null;
            }
        }
        if (id == null) {
            id = originChannel;
        }
        if (id == null) {
            return null;
        }
        EnderChannels.Channel channel = channels.channel(id);
        if (channel != null && channel.matches(tier, fluidOnly)) {
            return channel;
        }
        if (allowMutation) {
            // The channel was unlinked elsewhere: this Null and its card go back to being unlinked.
            if (id.equals(EnderUpgradeItem.getChannel(card))) {
                EnderUpgradeItem.clearLink(card);
            }
            if (id.equals(originChannel)) {
                originChannel = null;
            }
            pendingLinkCleanup = true;
        }
        return null;
    }

    private static boolean mayUse(EnderChannels.@Nullable Channel channel, ItemStack card) {
        return channel == null || channel.allows(EnderUpgradeItem.linkedBy(card));
    }

    /** How a Null is on an Ender channel, or null when it isn't. */
    public static EnderChannels.@Nullable NullLink enderLinkOf(ItemStack nullStack) {
        CompoundTag root = getRootTagView(nullStack);
        EnderChannels channels = EnderChannels.get();
        if (root == null || channels == null || !(nullStack.getItem() instanceof DeepNullItem nullItem)) {
            return null;
        }
        UUID origin = EnderChannels.parseUuid(root.getStringOr(ENDER_CHANNEL_TAG, ""));
        ItemStack card = peekUpgradeEntry(root, DeepNullUpgradeType.ENDER.slot());
        UUID channel = EnderUpgradeItem.matchesNull(card, nullItem.tier(), nullItem instanceof DampNullItem)
                ? EnderUpgradeItem.getChannel(card) : null;
        if (channel != null && !channel.equals(origin) && (origin == null || mayUse(channels.channel(channel), card))) {
            return new EnderChannels.NullLink(channel, EnderUpgradeItem.linkedBy(card), false);
        }
        return origin == null ? null : new EnderChannels.NullLink(origin, null, true);
    }

    // Converts a card that still holds an old dock-position link. The docked Null becomes the channel's
    // original Null, and every old card pointing at that dock ends up on the same channel.
    private @Nullable UUID migrateLegacyLink(EnderChannels channels, ItemStack card) {
        EnderUpgradeItem.LinkData link = EnderUpgradeItem.getLink(card);
        if (link == null) {
            return null;
        }
        pendingLinkCleanup = true;
        UUID existing = channels.legacyChannel(link.dimension(), link.pos());
        if (existing != null) {
            EnderUpgradeItem.setChannel(card, existing, link.fluidOnly(), link.tier(), null);
            return existing;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        Level level = server == null ? null : server.getLevel(link.dimension());
        UUID created = level != null && level.getBlockEntity(link.pos()) instanceof DeepNullDockBlockEntity dock
                ? startChannelFromDock(channels, dock)
                : null;
        if (created == null || !channels.channel(created).matches(link.tier(), link.fluidOnly())) {
            EnderUpgradeItem.clearLink(card);
            return null;
        }
        channels.rememberLegacyChannel(link.dimension(), link.pos(), created);
        EnderUpgradeItem.setChannel(card, created, link.fluidOnly(), link.tier(), null);
        return created;
    }

    /**
     * Links a card to the Null docked at {@code dock}. If that Null is not on a channel yet, a new channel is
     * made, the Null's items move into it, and the Null becomes the channel's original Null.
     *
     * @param linkedBy who links it. The card works while the dock is shared with them; with null it always works.
     * @return the channel the card now points at, or null when nothing was linked
     */
    public static @Nullable UUID linkDockedNull(DeepNullDockBlockEntity dock, ItemStack card, @Nullable UUID linkedBy) {
        EnderChannels channels = EnderChannels.get();
        if (channels == null || !(dock.getStoredDeepNull().getItem() instanceof DeepNullItem nullItem)) {
            return null;
        }
        UUID previous = EnderUpgradeItem.getChannel(card);
        UUID previouslyLinkedBy = EnderUpgradeItem.linkedBy(card);
        UUID id = startChannelFromDock(channels, dock);
        if (id == null) {
            return null;
        }
        EnderUpgradeItem.setChannel(card, id, nullItem instanceof DampNullItem, nullItem.tier(), linkedBy);
        dock.updateEnderShare();
        // A relinked card leaves its old channel behind. Delete it when it holds nothing, so empty channels
        // do not pile up in the save; one that still holds anything stays for its other cards.
        if (previous != null && !previous.equals(id)) {
            EnderChannels.Channel old = channels.channel(previous);
            if (old != null && old.allows(previouslyLinkedBy) && isStorageEmpty(old.storage())) {
                channels.remove(previous);
            }
        }
        return id;
    }

    private static boolean isStorageEmpty(CompoundTag storage) {
        return storage.getListOrEmpty(ITEMS_TAG).isEmpty()
                && storage.getListOrEmpty(FLUIDS_TAG).isEmpty()
                && storage.getListOrEmpty(CHEMICALS_TAG).isEmpty();
    }

    private static @Nullable UUID startChannelFromDock(EnderChannels channels, DeepNullDockBlockEntity dock) {
        ItemStack nullStack = dock.getStoredDeepNull();
        Level level = dock.getLevel();
        if (level == null || nullStack.isEmpty() || !(nullStack.getItem() instanceof DeepNullItem nullItem)) {
            return null;
        }
        boolean nullFluidOnly = nullItem instanceof DampNullItem;
        CompoundTag tag = nullStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag root = hasCompound(tag, ROOT_TAG) ? tag.getCompoundOrEmpty(ROOT_TAG).copy() : new CompoundTag();

        // Already on a channel: through its own card, or as an original Null. Share that channel.
        ItemStack installedCard = peekUpgradeEntry(root, DeepNullUpgradeType.ENDER.slot());
        UUID existing = EnderUpgradeItem.getChannel(installedCard);
        if (existing == null || !mayUse(channels.channel(existing), installedCard)) {
            existing = EnderChannels.parseUuid(root.getStringOr(ENDER_CHANNEL_TAG, ""));
        }
        if (existing != null && channels.channel(existing) != null) {
            return existing;
        }

        EnderChannels.Channel channel = channels.create(nullFluidOnly, nullItem.tier(), level.dimension(), dock.getBlockPos());
        CompoundTag storage = new CompoundTag();
        if (hasList(root, ITEMS_TAG)) {
            storage.put(ITEMS_TAG, root.getListOrEmpty(ITEMS_TAG).copy());
            root.remove(ITEMS_TAG);
        } else if (hasCompound(root, ITEMS_TAG)) {
            storage.put(ITEMS_TAG, root.getCompoundOrEmpty(ITEMS_TAG).getListOrEmpty("Items").copy());
            root.remove(ITEMS_TAG);
        }
        if (hasList(root, FLUIDS_TAG)) {
            storage.put(FLUIDS_TAG, root.getListOrEmpty(FLUIDS_TAG).copy());
            root.remove(FLUIDS_TAG);
        }
        if (hasList(root, CHEMICALS_TAG)) {
            storage.put(CHEMICALS_TAG, root.getListOrEmpty(CHEMICALS_TAG).copy());
            root.remove(CHEMICALS_TAG);
        }
        root.remove(ENDER_MIRROR_ITEMS_TAG);
        root.remove(ENDER_MIRROR_FLUIDS_TAG);
        root.remove(ENDER_MIRROR_CHEMICALS_TAG);
        root.putString(ENDER_CHANNEL_TAG, channel.id().toString());
        channel.setStorage(storage);
        CustomData.update(DataComponents.CUSTOM_DATA, nullStack, customTag -> customTag.put(ROOT_TAG, root));
        dock.markStoredDeepNullChanged();
        return channel.id();
    }

    /** The stored item stacks of a channel, one per slot (counts can be past a stack). Used by the Null Controller's Card view. */
    public static NonNullList<ItemStack> channelItems(HolderLookup.Provider registries, EnderChannels.Channel channel) {
        NonNullList<ItemStack> stacks = NonNullList.withSize(channel.tier().slotCount(), ItemStack.EMPTY);
        readStoredItemList(registries, channel.storage().getListOrEmpty(ITEMS_TAG), stacks);
        return stacks;
    }

    /** Writes a channel's item stacks back, keeping its fluids and chemicals. */
    public static void setChannelItems(HolderLookup.Provider registries, EnderChannels.Channel channel, NonNullList<ItemStack> stacks) {
        CompoundTag storage = channel.storage().copy();
        ListTag list = writeStoredItemList(registries, stacks, storage.get(ITEMS_TAG));
        if (list.isEmpty()) {
            storage.remove(ITEMS_TAG);
        } else {
            storage.put(ITEMS_TAG, list);
        }
        channel.setStorage(storage);
    }

    /** True when the channel stores nothing at all (items, fluids and chemicals). */
    public static boolean channelEmpty(EnderChannels.Channel channel) {
        return isStorageEmpty(channel.storage());
    }

    /** Result of {@link #unlinkChannel}. */
    public enum UnlinkResult {
        UNLINKED_TO_ORIGINAL,
        UNLINKED_HERE,
        NOT_LINKED,
        TANKS_IN_THE_WAY
    }

    /**
     * Ends this Null's channel. Its items go to the channel's original Null if it is still docked where the
     * channel started, otherwise into this Null. Items that do not fit drop at the player. The channel is
     * deleted, so every card on it becomes blank.
     */
    public UnlinkResult unlinkChannel(@Nullable Player player) {
        HolderLookup.Provider registries = registriesSupplier.get();
        EnderChannels channels = EnderChannels.get();
        EnderChannels.Channel channel = resolveChannel(false);
        if (registries == null || channels == null || channel == null) {
            return UnlinkResult.NOT_LINKED;
        }
        UUID id = channel.id();
        CompoundTag contents = channel.storage().copy();
        DeepNullDockBlockEntity originDock = originDockHolding(channel);
        boolean isOriginal = originDock != null && originDock.getStoredDeepNull() == backingStack;
        boolean toOriginal = originDock != null && !isOriginal;
        CompoundTag targetRoot = toOriginal ? rootCopy(originDock.getStoredDeepNull()) : currentRoot();
        if (!tanksFree(registries, targetRoot, contents, initialTankCount(toOriginal ? originDock.getStoredDeepNull() : backingStack))) {
            return UnlinkResult.TANKS_IN_THE_WAY;
        }

        // Leave the channel first, so this Null shows its own storage again.
        ItemStack card = getEnderUpgradeStack();
        if (id.equals(EnderUpgradeItem.getChannel(card))) {
            EnderUpgradeItem.clearLink(card);
        }
        if (id.equals(originChannel)) {
            originChannel = null;
        }
        readPrimaryStorageFromRoot(registries, currentRoot());

        DeepNullInventory target;
        if (toOriginal) {
            ItemStack originStack = originDock.getStoredDeepNull();
            CustomData.update(DataComponents.CUSTOM_DATA, originStack, customTag -> {
                if (hasCompound(customTag, ROOT_TAG)) {
                    customTag.getCompoundOrEmpty(ROOT_TAG).remove(ENDER_CHANNEL_TAG);
                }
            });
            channels.remove(id);
            target = originDock.createInventory();
            if (target == null) {
                target = this;
                toOriginal = false;
            }
        } else {
            channels.remove(id);
            target = this;
        }
        List<ItemStack> leftovers = target.depositChannelContents(registries, contents);
        target.save();
        if (target != this) {
            save();
        }
        dropLeftovers(leftovers, player, toOriginal ? originDock : null);
        return toOriginal || isOriginal ? UnlinkResult.UNLINKED_TO_ORIGINAL : UnlinkResult.UNLINKED_HERE;
    }

    private CompoundTag currentRoot() {
        return rootCopy(backingStack);
    }

    private static CompoundTag rootCopy(ItemStack nullStack) {
        CompoundTag tag = nullStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return hasCompound(tag, ROOT_TAG) ? tag.getCompoundOrEmpty(ROOT_TAG).copy() : new CompoundTag();
    }

    private static int initialTankCount(ItemStack nullStack) {
        return nullStack.getItem() instanceof DeepNullItem item ? Math.max(item.tier().dampNullTankCount(), 1) : 1;
    }

    // Every non-empty tank in the channel needs an empty tank at the same index in the target's own storage.
    private static boolean tanksFree(HolderLookup.Provider registries, CompoundTag ownRoot, CompoundTag contents, int tankCount) {
        int size = Math.max(tankCount, Math.max(ownRoot.getListOrEmpty(FLUIDS_TAG).size(), contents.getListOrEmpty(FLUIDS_TAG).size()) + 64);
        NonNullList<FluidStack> incomingFluids = NonNullList.withSize(size, FluidStack.EMPTY);
        NonNullList<StoredChemical> incomingChemicals = NonNullList.withSize(size, StoredChemical.EMPTY);
        NonNullList<FluidStack> ownFluids = NonNullList.withSize(size, FluidStack.EMPTY);
        NonNullList<StoredChemical> ownChemicals = NonNullList.withSize(size, StoredChemical.EMPTY);
        readFluidList(registries, contents.getListOrEmpty(FLUIDS_TAG), incomingFluids);
        readChemicalList(contents.getListOrEmpty(CHEMICALS_TAG), incomingChemicals);
        readFluidList(registries, ownRoot.getListOrEmpty(FLUIDS_TAG), ownFluids);
        readChemicalList(ownRoot.getListOrEmpty(CHEMICALS_TAG), ownChemicals);
        for (int tank = 0; tank < size; tank++) {
            boolean incoming = !incomingFluids.get(tank).isEmpty() || !incomingChemicals.get(tank).isEmpty();
            boolean occupied = !ownFluids.get(tank).isEmpty() || !ownChemicals.get(tank).isEmpty();
            if (incoming && occupied) {
                return false;
            }
        }
        return true;
    }

    private static @Nullable DeepNullDockBlockEntity originDockHolding(EnderChannels.Channel channel) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || channel.originDimension() == null || channel.originPos() == null) {
            return null;
        }
        Level level = server.getLevel(channel.originDimension());
        if (level == null || !level.isLoaded(channel.originPos())
                || !(level.getBlockEntity(channel.originPos()) instanceof DeepNullDockBlockEntity dock)) {
            return null;
        }
        CompoundTag root = getRootTagView(dock.getStoredDeepNull());
        if (root == null || !channel.id().toString().equals(root.getStringOr(ENDER_CHANNEL_TAG, ""))) {
            return null;
        }
        return dock;
    }

    private List<ItemStack> depositChannelContents(HolderLookup.Provider registries, CompoundTag contents) {
        List<ItemStack> leftovers = new ArrayList<>();
        if (supportsFluidStorage()) {
            NonNullList<FluidStack> fluids = NonNullList.withSize(fluidStacks.size(), FluidStack.EMPTY);
            NonNullList<StoredChemical> chemicals = NonNullList.withSize(chemicalStacks.size(), StoredChemical.EMPTY);
            readFluidList(registries, contents.getListOrEmpty(FLUIDS_TAG), fluids);
            readChemicalList(contents.getListOrEmpty(CHEMICALS_TAG), chemicals);
            for (int tank = 0; tank < fluids.size(); tank++) {
                if (!fluids.get(tank).isEmpty()) {
                    fluidStacks.set(tank, fluids.get(tank));
                }
                if (!chemicals.get(tank).isEmpty()) {
                    chemicalStacks.set(tank, chemicals.get(tank));
                }
            }
        }
        if (!fluidOnly) {
            NonNullList<ItemStack> incoming = NonNullList.withSize(tier.slotCount(), ItemStack.EMPTY);
            readStoredItemList(registries, contents.getListOrEmpty(ITEMS_TAG), incoming);
            for (ItemStack stack : incoming) {
                ItemStack remaining = stack.copy();
                for (int slot = 0; slot < getSlots() && !remaining.isEmpty(); slot++) {
                    remaining = insertStoredStack(slot, remaining);
                }
                if (!remaining.isEmpty()) {
                    mergeOverflowStack(leftovers, remaining);
                }
            }
        }
        return leftovers;
    }

    // Places a stack straight into a slot, ignoring filters and locks: these items already belonged here.
    private ItemStack insertStoredStack(int slot, ItemStack stack) {
        ItemStack existing = stacks.get(slot);
        int limit = getSlotLimit(slot);
        if (existing.isEmpty()) {
            int moved = Math.min(limit, stack.getCount());
            stacks.set(slot, stack.copyWithCount(moved));
            return stack.copyWithCount(stack.getCount() - moved);
        }
        if (!ItemStack.isSameItemSameComponents(existing, stack)) {
            return stack;
        }
        int moved = Math.min(limit - existing.getCount(), stack.getCount());
        if (moved <= 0) {
            return stack;
        }
        existing.grow(moved);
        return stack.copyWithCount(stack.getCount() - moved);
    }

    private static void dropLeftovers(List<ItemStack> leftovers, @Nullable Player player, @Nullable DeepNullDockBlockEntity dock) {
        for (ItemStack stack : leftovers) {
            if (stack.isEmpty()) {
                continue;
            }
            if (player != null) {
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
                }
            } else if (dock != null && dock.getLevel() != null) {
                ItemEntity entity = new ItemEntity(dock.getLevel(), dock.getBlockPos().getX() + 0.5D,
                        dock.getBlockPos().getY() + 1.0D, dock.getBlockPos().getZ() + 0.5D, stack);
                entity.setDefaultPickUpDelay();
                dock.getLevel().addFreshEntity(entity);
            } else {
                DeepNullReforged.LOGGER.warn("Unlinked Ender channel left {} with nowhere to go", stack);
            }
        }
    }

    private void sanitizeState() {
        migrateLegacyUpgradeSlots();
        for (int slot = 0; slot < getSlots(); slot++) {
            if (extractionModes[slot] == ItemExtractionMode.CUSTOM) {
                if (customExtractionAmounts[slot] <= 0) {
                    extractionModes[slot] = ItemExtractionMode.KEEP_NONE;
                    customExtractionAmounts[slot] = 0;
                } else {
                    customExtractionAmounts[slot] = Math.min(customExtractionAmounts[slot], getSlotLimit(slot));
                }
            } else {
                customExtractionAmounts[slot] = 0;
            }
            voidLimits[slot] = fluidOnly ? 0 : Math.max(0, Math.min(voidLimits[slot], getSlotLimit(slot)));
            if (!supportsTagMatching(slot)) {
                tagMatchingModes[slot] = false;
            }
        }
        for (int slot = 0; slot < upgradeHandler.getSlots(); slot++) {
            ItemStack upgradeStack = upgradeHandler.getStackInSlot(slot);
            DeepNullUpgradeType upgradeType = upgradeType(upgradeStack);
            if (upgradeType == null || upgradeType.slot() != slot || !supportsUpgrade(upgradeType)) {
                upgradeHandler.clearSlotSilently(slot);
            }
        }
        if (!hasInstalledUpgrade(DeepNullUpgradeType.FILTER)) {
            filter.clear();
        }
        if (!hasInstalledUpgrade(DeepNullUpgradeType.AUTO_SMELTING)) {
            clearAutoSmeltFilterStacks();
            autoSmeltFilterMode = DeepNullFilterMode.BLACKLIST;
        } else {
            autoSmeltFilterMode = normalizeAutoSmeltFilterMode(autoSmeltFilterMode);
        }
        if (!supportsFluidStorage()) {
            clearFluidStacks();
            clearChemicalStacks();
        } else {
            for (int slot = 0; slot < fluidStacks.size(); slot++) {
                FluidStack fluidStack = fluidStacks.get(slot);
                if (!fluidStack.isEmpty() && fluidStack.getAmount() > getFluidCapacity()) {
                    fluidStack.setAmount(getFluidCapacity());
                }
                StoredChemical chemicalStack = chemicalStacks.get(slot);
                if (!chemicalStack.isEmpty()) {
                    long clamped = Math.min(chemicalStack.amount(), getFluidCapacity());
                    chemicalStacks.set(slot, clamped <= 0L ? StoredChemical.EMPTY : chemicalStack.copyWithAmount(clamped));
                }
                if (!fluidStacks.get(slot).isEmpty() && !chemicalStacks.get(slot).isEmpty()) {
                    chemicalStacks.set(slot, StoredChemical.EMPTY);
                }
            }
        }
        stoneworksTargetStacks = Math.max(0, Math.min(MAX_STONEWORKS_AMOUNT, stoneworksTargetStacks));
        stoneworksCursor = Math.floorMod(stoneworksCursor, StoneworksMaterial.roundRobinOrder().length);
        frameColor = sanitizeStyleColor(frameColor);
        glassColor = sanitizeStyleColor(glassColor);
        if (!styleVariant.supports(fluidOnly)) {
            styleVariant = StyleGlassVariant.DEFAULT;
        }
        autoPickupEnabled = autoPickupEnabled && DeepNullConfig.isAutoPickupEnabled();
        autoFeedingEnabled = autoFeedingEnabled && hasInstalledUpgrade(DeepNullUpgradeType.AUTO_FEEDING) && DeepNullConfig.isAutoFeedingEnabled();
        autoSmeltingEnabled = autoSmeltingEnabled && hasInstalledUpgrade(DeepNullUpgradeType.AUTO_SMELTING) && DeepNullConfig.isAutoSmeltingEnabled();
        contentMode = fluidOnly ? DeepNullContentMode.FLUIDS : DeepNullContentMode.ITEMS;
        if (!hasInstalledEnergyUpgrade()) {
            storedEnergy = 0;
            chargingEnabled = false;
        } else {
            storedEnergy = Math.max(0, Math.min(storedEnergy, installedEnergyCapacity()));
        }
        if (fluidOnly) {
            if (selectedSlot < 0 && getFluidSlotCount() > 0) {
                selectedSlot = 0;
            } else if (selectedSlot >= getFluidSlotCount()) {
                selectedSlot = getFluidSlotCount() > 0 ? 0 : -1;
            }
        } else if (selectedSlot >= 0 && getStackInSlot(selectedSlot).isEmpty()) {
            selectedSlot = findFirstOccupiedSlot();
        }
    }

    private boolean passesFilter(ItemStack stack) {
        if (!supportsFiltering() || stack.isEmpty()) {
            return true;
        }

        return filter.stores(stack);
    }

    private boolean passesAutoSmeltFilter(ItemStack stack) {
        if (!supportsAutoSmeltFiltering() || stack.isEmpty()) {
            return true;
        }
        // An empty Whitelist smelts everything: a fresh Auto-Smelt upgrade works before it is set up.
        if (autoSmeltFilterStacks.stream().allMatch(ItemStack::isEmpty)) {
            return true;
        }
        return passesGhostSlotFilter(autoSmeltFilterStacks, normalizeAutoSmeltFilterMode(autoSmeltFilterMode), stack);
    }

    /** Whether Auto-Smelt would smelt {@code stack} under its filter (for tests and the filter screen). */
    public boolean autoSmeltFilterAllows(ItemStack stack) {
        return passesAutoSmeltFilter(stack);
    }

    private boolean passesGhostSlotFilter(NonNullList<ItemStack> configuredStacks, DeepNullFilterMode mode, ItemStack stack) {
        boolean matched = false;
        for (ItemStack filterStack : configuredStacks) {
            if (filterStack.isEmpty()) {
                continue;
            }
            if (matchesFilterStack(filterStack, stack)) {
                matched = true;
                break;
            }
        }
        return mode == DeepNullFilterMode.WHITELIST ? matched : !matched;
    }

    private boolean matchesFilterStack(ItemStack filterStack, ItemStack incomingStack) {
        if (filterStack.isEmpty() || incomingStack.isEmpty()) {
            return false;
        }
        return ItemStack.isSameItemSameComponents(filterStack, incomingStack) || ItemStack.isSameItem(filterStack, incomingStack);
    }

    private static int sanitizeStyleColor(int color) {
        return color & 0xFFFFFF;
    }

    /**
     * Stored energy read straight from a Null's data, for per-tick paths that must not rebuild the whole
     * inventory. Creative Nulls report {@link Integer#MAX_VALUE}.
     */
    public static int peekStoredEnergy(ItemStack stack) {
        if (stack.getItem() instanceof DeepNullItem item && item.tier().creative()) {
            return Integer.MAX_VALUE;
        }
        CompoundTag root = getRootTagView(stack);
        return root == null ? 0 : Math.max(0, root.getIntOr(ENERGY_TAG, 0));
    }

    /** Writes a Null's stored energy without touching the rest of its data. Creative Nulls are left alone. */
    public static void writeStoredEnergy(ItemStack stack, int energy) {
        if (stack.getItem() instanceof DeepNullItem item && item.tier().creative()) {
            return;
        }
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            CompoundTag root = hasCompound(tag, ROOT_TAG) ? tag.getCompoundOrEmpty(ROOT_TAG) : new CompoundTag();
            if (energy > 0) {
                root.putInt(ENERGY_TAG, energy);
            } else {
                root.remove(ENERGY_TAG);
            }
            tag.put(ROOT_TAG, root);
        });
    }

    /** The energy transfer rate of a Null's installed Energy or Deep Energy Upgrade, or 0 without one. */
    public static int peekEnergyTransferRate(ItemStack stack) {
        if (!(stack.getItem() instanceof DeepNullItem item)) {
            return 0;
        }
        if (peekHasAnyUpgrade(stack, DeepNullUpgradeType.DEEP_ENERGY)) {
            return item.tier().deepEnergyTransfer();
        }
        return peekHasAnyUpgrade(stack, DeepNullUpgradeType.ENERGY) ? item.tier().energyTransfer() : 0;
    }

    private static @Nullable CompoundTag getRootTagView(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null || customData.isEmpty()) {
            return null;
        }
        CompoundTag tag = customData.copyTag();
        return tag.getCompound(ROOT_TAG).orElse(null);
    }

    /** The item used up to give this Null its glass variant, kept so a style Reset can hand it back. */
    private static final String STYLE_MODIFIER_TAG = "DeepNullStyleModifier";

    public static void rememberStyleModifier(ItemStack nullStack, ItemStack modifier) {
        CustomData.update(DataComponents.CUSTOM_DATA, nullStack, tag -> {
            if (modifier.isEmpty()) {
                tag.remove(STYLE_MODIFIER_TAG);
            } else {
                storeItemValue(tag, STYLE_MODIFIER_TAG, modifier.copyWithCount(1));
            }
        });
    }

    /** Removes and returns the remembered style item, or EMPTY when none was kept (such as a Null styled before 4.3.0). */
    public static ItemStack takeStyleModifier(ItemStack nullStack) {
        CustomData data = nullStack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.copyTag().contains(STYLE_MODIFIER_TAG)) {
            return ItemStack.EMPTY;
        }
        ItemStack modifier = readItemValue(data.copyTag(), STYLE_MODIFIER_TAG);
        CustomData.update(DataComponents.CUSTOM_DATA, nullStack, tag -> tag.remove(STYLE_MODIFIER_TAG));
        return modifier;
    }

    /** The smithing template that unlocked this Null's trim, kept so a style Reset can hand it back. */
    private static final String TRIM_TEMPLATE_TAG = "DeepNullTrimTemplate";

    public static void rememberTrimTemplate(ItemStack nullStack, ItemStack template) {
        CustomData.update(DataComponents.CUSTOM_DATA, nullStack, tag -> {
            if (template.isEmpty()) {
                tag.remove(TRIM_TEMPLATE_TAG);
            } else {
                storeItemValue(tag, TRIM_TEMPLATE_TAG, template.copyWithCount(1));
            }
        });
    }

    /** Removes and returns the remembered trim template, or EMPTY when the Null has none. */
    public static ItemStack takeTrimTemplate(ItemStack nullStack) {
        CustomData data = nullStack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.copyTag().contains(TRIM_TEMPLATE_TAG)) {
            return ItemStack.EMPTY;
        }
        ItemStack template = readItemValue(data.copyTag(), TRIM_TEMPLATE_TAG);
        CustomData.update(DataComponents.CUSTOM_DATA, nullStack, tag -> tag.remove(TRIM_TEMPLATE_TAG));
        return template;
    }

    // Tints that turn the greyscale frame textures into the unstyled frame.png colours (measured per pixel: DeepNull
    // frame = greyscale x 0.355, DampNull = greyscale x (0.18, 0.228, 0.613)). White would make a styled Null's frame
    // light grey instead of its normal dark grey.
    public static final int DEFAULT_DEEPNULL_FRAME_COLOR = 0x5A5A5A;
    private static final int DEFAULT_DAMPNULL_FRAME_COLOR = 0x2E3A9C;

    private static int defaultFrameColor(DeepNullTier tier, boolean fluidOnly) {
        return fluidOnly ? DEFAULT_DAMPNULL_FRAME_COLOR : DEFAULT_DEEPNULL_FRAME_COLOR;
    }

    private static int addOnFrameColor(StyleableNull addOn, ItemStack stack) {
        return sanitizeStyleColor(addOn.styleFrameColor(stack));
    }

    private static int defaultGlassColor(DeepNullTier tier, boolean fluidOnly) {
        int tierId = Math.max(0, Math.min(tier.ordinalId(), DEFAULT_DEEPNULL_GLASS_COLORS.length - 1));
        return fluidOnly ? DEFAULT_DAMPNULL_GLASS_COLORS[tierId] : DEFAULT_DEEPNULL_GLASS_COLORS[tierId];
    }

    private int defaultFrameColor() {
        return defaultFrameColor(tier, fluidOnly);
    }

    private int defaultGlassColor() {
        return defaultGlassColor(tier, fluidOnly);
    }

    private boolean filterExplicitlyAllows(ItemStack stack) {
        return supportsFiltering() && !stack.isEmpty() && filter.explicitlyAllows(stack);
    }

    private boolean stackHasUpgrade(DeepNullUpgradeType type, ItemStack stack) {
        return stack.getItem() instanceof DeepNullUpgradeItem upgradeItem && upgradeItem.type() == type;
    }

    private static DeepNullUpgradeType upgradeType(ItemStack stack) {
        return stack.getItem() instanceof DeepNullUpgradeItem upgradeItem ? upgradeItem.type() : null;
    }

    private void migrateLegacyUpgradeSlots() {
        migrateLegacyUpgradeSlot(3, DeepNullUpgradeType.DEEP_ENERGY);
        migrateLegacyUpgradeSlot(9, DeepNullUpgradeType.OBSIDIAN_GENERATOR);
    }

    private void migrateLegacyUpgradeSlot(int legacySlot, DeepNullUpgradeType type) {
        if (legacySlot < 0 || legacySlot >= upgradeHandler.getSlots()) {
            return;
        }
        ItemStack legacyStack = upgradeHandler.getStackInSlot(legacySlot);
        if (!stackHasUpgrade(type, legacyStack)) {
            return;
        }

        int currentSlot = type.slot();
        ItemStack currentStack = upgradeHandler.getStackInSlot(currentSlot);
        if (currentStack.isEmpty()) {
            upgradeHandler.setStackInSlot(currentSlot, legacyStack);
        }
        upgradeHandler.clearSlotSilently(legacySlot);
    }

    public boolean containsFluidAmountAtLeast(Fluid fluid, int amount) {
        if (!supportsFluidStorage() || fluid == Fluids.EMPTY || amount <= 0) {
            return false;
        }
        long stored = 0L;
        for (FluidStack fluidStack : fluidStacks) {
            if (!fluidStack.isEmpty() && fluidStack.getFluid().isSame(fluid)) {
                stored += fluidStack.getAmount();
                if (stored >= amount) {
                    return true;
                }
            }
        }
        return false;
    }

    private @Nullable SmeltConversion resolveAutoSmelt(ItemStack stack) {
        if (!isAutoSmeltingEnabled() || stack.isEmpty()) {
            return null;
        }
        if (!passesAutoSmeltFilter(stack)) {
            return null;
        }
        if (isBlockedAutoSmeltInput(stack)) {
            return null;
        }

        ItemStack smeltResult = smeltResult(stack);
        if (smeltResult.isEmpty() || !containsSmeltSeed(stack, smeltResult)) {
            return null;
        }
        return new SmeltConversion(smeltResult.copyWithCount(1), smeltResult.getCount());
    }

    private @Nullable CompressionConversion resolveCompression(ItemStack stack) {
        if (stack.isEmpty() || !DeepNullConfig.isCompressionEnabled()) {
            return null;
        }

        if (hasAdvancedCompressionUpgrade()) {
            CompressionConversion advanced = compressionRecipeFor(stack, 3);
            if (advanced != null) {
                return advanced;
            }
        }
        if (hasBasicCompressionUpgrade()) {
            return compressionRecipeFor(stack, 2);
        }
        return null;
    }

    private @Nullable CompressionConversion compressionRecipeFor(ItemStack stack, int gridSize) {
        if (stack.getCount() < gridSize * gridSize) {
            return null;
        }

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return null;
        }

        CraftingInput input = CraftingInput.of(gridSize, gridSize, repeatedCraftingInputs(stack, gridSize * gridSize));
        RecipeHolder<CraftingRecipe> recipe = server.getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, input, server.overworld())
                .orElse(null);
        if (recipe == null) {
            return null;
        }
        if (!recipe.value().getRemainingItems(input).stream().allMatch(ItemStack::isEmpty)) {
            return null;
        }

        HolderLookup.Provider registries = registriesSupplier.get();
        HolderLookup.Provider resultRegistries = registries == null ? server.registryAccess() : registries;
        ItemStack result = recipe.value().assemble(input);
        if (result.isEmpty() || ItemStack.isSameItemSameComponents(result, stack) || !containsCompressionSeed(result)) {
            return null;
        }
        return new CompressionConversion(result.copyWithCount(result.getCount()), gridSize * gridSize);
    }

    private boolean isBlockedAutoSmeltInput(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem blockItem)) {
            return false;
        }

        Identifier itemKey = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String itemPath = itemKey.getPath().toLowerCase(Locale.ROOT);
        if (itemPath.contains("_ore") || itemPath.startsWith("ore_") || itemPath.endsWith("_ore")) {
            return true;
        }

        return Stream.concat(
                        stack.typeHolder().tags().map(TagKey::location),
                        blockItem.getBlock().builtInRegistryHolder().tags().map(TagKey::location)
                )
                .map(Identifier::getPath)
                .map(path -> path.toLowerCase(Locale.ROOT))
                .anyMatch(path -> path.equals("ores")
                        || path.startsWith("ores/")
                        || path.contains("/ores/")
                        || path.equals("ore")
                        || path.startsWith("ore/"));
    }

    private boolean containsSmeltSeed(ItemStack input, ItemStack output) {
        for (int slot = 0; slot < getSlots(); slot++) {
            ItemStack stored = getStackInSlot(slot);
            if (stored.isEmpty()) {
                continue;
            }
            if (ItemStack.isSameItemSameComponents(stored, input) || ItemStack.isSameItemSameComponents(stored, output)) {
                return true;
            }
            if (ItemStack.isSameItem(stored, input) || ItemStack.isSameItem(stored, output)) {
                return true;
            }
        }
        return false;
    }

    private boolean containsCompressionSeed(ItemStack output) {
        for (int slot = 0; slot < getSlots(); slot++) {
            ItemStack stored = getStackInSlot(slot);
            if (stored.isEmpty()) {
                continue;
            }
            if (ItemStack.isSameItemSameComponents(stored, output) || ItemStack.isSameItem(stored, output)) {
                return true;
            }
        }
        return false;
    }

    private boolean canRunStoneworksFor(StoneworksMaterial material, boolean hasWaterSupport) {
        ItemStack output = getStoneworksDisplayStack(material);
        if (!isStoneworksOutputAvailable(material, output, hasWaterSupport) || !canInsertStoneworksOutput(output)) {
            return false;
        }

        if (!isStoneworksMonitoring(material)) {
            return true;
        }

        return countStoredLike(output) < requiredStoneworksItems(material, hasWaterSupport);
    }

    private int runStoneworksFor(StoneworksMaterial material, boolean hasWaterSupport, int maxOperations) {
        int completed = 0;
        for (int operation = 0; operation < maxOperations; operation++) {
            if (!canRunStoneworksFor(material, hasWaterSupport)) {
                break;
            }
            DeepNullInventory simulationInventory = simulationCopy();
            if (!simulationInventory.tryRunStoneworksChain(material, hasWaterSupport, true)) {
                break;
            }
            if (!tryRunStoneworksChain(material, hasWaterSupport, false)) {
                break;
            }
            completed++;
        }
        return completed;
    }

    private boolean tryRunStoneworksChain(StoneworksMaterial target, boolean hasWaterSupport, boolean simulate) {
        ItemStack finalOutput = getStoneworksDisplayStack(target);
        if (!isStoneworksOutputAvailable(target, finalOutput, hasWaterSupport) || !canInsertStoneworksOutput(finalOutput)) {
            return false;
        }
        if (!insertStoneworksOutput(finalOutput.copyWithCount(1), true).isEmpty()) {
            return false;
        }

        ItemStack transientOutput = ItemStack.EMPTY;
        for (StoneworksMaterial stage : stoneworksStages(target)) {
            ItemStack input = stoneworksInput(stage);
            ItemStack output = getStoneworksDisplayStack(stage);
            if (!isStoneworksOutputAvailable(stage, output, hasWaterSupport)) {
                return false;
            }

            if (matchesStoneworksInput(transientOutput, input)) {
                transientOutput = ItemStack.EMPTY;
            } else if (!consumeMatchingItem(input, 1, simulate)) {
                return false;
            }

            transientOutput = output.copyWithCount(1);
        }
        return !transientOutput.isEmpty() && insertStoneworksOutput(transientOutput, simulate).isEmpty();
    }

    private StoneworksMaterial[] stoneworksStages(StoneworksMaterial target) {
        return switch (target) {
            case DIRT -> new StoneworksMaterial[]{StoneworksMaterial.DIRT};
            case GRAVEL -> new StoneworksMaterial[]{StoneworksMaterial.DIRT, StoneworksMaterial.GRAVEL};
            case SAND -> new StoneworksMaterial[]{StoneworksMaterial.DIRT, StoneworksMaterial.GRAVEL, StoneworksMaterial.SAND};
            case DUST -> new StoneworksMaterial[]{StoneworksMaterial.DIRT, StoneworksMaterial.GRAVEL, StoneworksMaterial.SAND, StoneworksMaterial.DUST};
            case CLAY -> new StoneworksMaterial[]{StoneworksMaterial.DIRT, StoneworksMaterial.CLAY};
            case GLASS -> new StoneworksMaterial[]{StoneworksMaterial.DIRT, StoneworksMaterial.GRAVEL, StoneworksMaterial.SAND, StoneworksMaterial.GLASS};
        };
    }

    private ItemStack stoneworksInput(StoneworksMaterial stage) {
        return switch (stage) {
            case DIRT -> new ItemStack(Items.COBBLESTONE);
            case GRAVEL, CLAY -> new ItemStack(Items.DIRT);
            case SAND -> new ItemStack(Items.GRAVEL);
            case DUST, GLASS -> new ItemStack(Items.SAND);
        };
    }

    private boolean matchesStoneworksInput(ItemStack transientOutput, ItemStack input) {
        if (transientOutput.isEmpty() || input.isEmpty()) {
            return false;
        }
        return ItemStack.isSameItemSameComponents(transientOutput, input) || ItemStack.isSameItem(transientOutput, input);
    }

    private boolean canInsertStoneworksOutput(ItemStack stack) {
        return !insertStoneworksOutput(stack.copyWithCount(1), true).isEmpty() ? false : true;
    }

    private ItemStack insertStoneworksOutput(ItemStack stack, boolean simulate) {
        if (fluidOnly || stack.isEmpty() || (supportsLocking() && locked)) {
            return stack;
        }
        return insertPreparedIntoFirstAvailableSlot(stack, simulate);
    }

    private boolean isStoneworksOutputAvailable(StoneworksMaterial material, ItemStack output, boolean hasWaterSupport) {
        if (output.isEmpty()) {
            return false;
        }
        if (material == StoneworksMaterial.CLAY && !hasWaterSupport) {
            return false;
        }
        if (material == StoneworksMaterial.GLASS && !hasAutoSmeltingUpgrade()) {
            return false;
        }
        return material != StoneworksMaterial.DUST || !output.isEmpty();
    }

    private int requiredStoneworksItems(StoneworksMaterial material, boolean hasWaterSupport) {
        ItemStack output = getStoneworksDisplayStack(material);
        if (!isStoneworksOutputAvailable(material, output, hasWaterSupport)) {
            return 0;
        }
        return isStoneworksMonitoring(material) ? stoneworksTargetStacks : 0;
    }

    private int countStoredLike(ItemStack sample) {
        if (sample.isEmpty()) {
            return 0;
        }
        int total = 0;
        for (int slot = 0; slot < getSlots(); slot++) {
            ItemStack stored = getStackInSlot(slot);
            if (stored.isEmpty()) {
                continue;
            }
            if (ItemStack.isSameItemSameComponents(stored, sample) || ItemStack.isSameItem(stored, sample)) {
                total += stored.getCount();
            }
        }
        return total;
    }

    private int countExtractableLike(ItemStack sample) {
        if (sample.isEmpty()) {
            return 0;
        }

        int total = 0;
        for (int slot = 0; slot < getSlots(); slot++) {
            ItemStack stored = getStackInSlot(slot);
            if (stored.isEmpty()) {
                continue;
            }
            if (ItemStack.isSameItemSameComponents(stored, sample) || ItemStack.isSameItem(stored, sample)) {
                total += getExtractableAmount(slot);
            }
        }
        return total;
    }

    private boolean consumeMatchingItem(ItemStack sample, int amount, boolean simulate) {
        int remaining = amount;
        for (int slot = 0; slot < getSlots() && remaining > 0; slot++) {
            ItemStack stored = getStackInSlot(slot);
            if (stored.isEmpty()) {
                continue;
            }
            if (!ItemStack.isSameItemSameComponents(stored, sample) && !ItemStack.isSameItem(stored, sample)) {
                continue;
            }
            ItemStack extracted = extractItem(slot, remaining, simulate);
            remaining -= extracted.getCount();
        }
        return remaining <= 0;
    }

    private ItemStack resolveGlassOutput() {
        ItemStack smeltResult = smeltResult(new ItemStack(Items.SAND));
        if (!smeltResult.isEmpty()) {
            return smeltResult;
        }
        return new ItemStack(Items.GLASS);
    }

    private ItemStack resolveDustOutput() {
        for (int slot = 0; slot < getSlots(); slot++) {
            ItemStack stored = getStackInSlot(slot);
            if (isDustCandidate(stored)) {
                return stored.copyWithCount(1);
            }
        }
        for (int slot = 0; slot < NullFilter.LIST_SIZE; slot++) {
            ItemStack allowed = filter.get(FilterList.ALLOWED, slot).item();
            if (isDustCandidate(allowed)) {
                return allowed.copyWithCount(1);
            }
        }
        for (var item : BuiltInRegistries.ITEM) {
            Identifier itemId = BuiltInRegistries.ITEM.getKey(item);
            if (isStoneworksDustCandidate(itemId, item)) {
                return new ItemStack(item);
            }
        }
        return ItemStack.EMPTY;
    }

    private boolean isDustCandidate(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return isStoneworksDustCandidate(itemId, stack.getItem());
    }

    static boolean isStoneworksDustCandidate(Identifier itemId, Item item) {
        return item instanceof BlockItem && itemId != null && itemId.getPath().equalsIgnoreCase("dust");
    }

    private ItemStack smeltResult(ItemStack stack) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return ItemStack.EMPTY;
        }

        RecipeHolder<SmeltingRecipe> recipe = server.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack.copyWithCount(1)), server.overworld())
                .orElse(null);
        if (recipe == null) {
            return ItemStack.EMPTY;
        }

        ItemStack result = recipe.value().assemble(new SingleRecipeInput(stack.copyWithCount(1)));
        return result.isEmpty() ? ItemStack.EMPTY : result.copy();
    }

    private void clearAutoSmeltFilterStacks() {
        for (int slot = 0; slot < autoSmeltFilterStacks.size(); slot++) {
            autoSmeltFilterStacks.set(slot, ItemStack.EMPTY);
        }
    }

    private DeepNullFilterMode normalizeAutoSmeltFilterMode(DeepNullFilterMode mode) {
        return mode == DeepNullFilterMode.WHITELIST ? DeepNullFilterMode.WHITELIST : DeepNullFilterMode.BLACKLIST;
    }

    private void clearFluidStacks() {
        for (int slot = 0; slot < fluidStacks.size(); slot++) {
            fluidStacks.set(slot, FluidStack.EMPTY);
        }
    }

    private void clearChemicalStacks() {
        for (int slot = 0; slot < chemicalStacks.size(); slot++) {
            chemicalStacks.set(slot, StoredChemical.EMPTY);
        }
    }

    private FluidStack displayedFluid(FluidStack storedFluid) {
        if (storedFluid.isEmpty()) {
            return FluidStack.EMPTY;
        }
        if (!tier.creative()) {
            return storedFluid.copy();
        }
        return storedFluid.copyWithAmount(CREATIVE_DISPLAY_FLUID);
    }

    private StoredChemical displayedChemical(StoredChemical storedChemical) {
        if (storedChemical.isEmpty() || !supportsChemicalStorage()) {
            return StoredChemical.EMPTY;
        }
        if (!tier.creative()) {
            return storedChemical.copy();
        }
        return storedChemical.copyWithAmount(CREATIVE_DISPLAY_FLUID);
    }

    private boolean isTankEmpty(int slot) {
        return fluidStacks.get(slot).isEmpty() && chemicalStacks.get(slot).isEmpty();
    }

    private void validateFilterSlot(int slot) {
        if (slot < 0 || slot >= FILTER_SLOT_COUNT) {
            throw new RuntimeException("Filter slot " + slot + " not in valid range - [0," + FILTER_SLOT_COUNT + ")");
        }
    }

    private int findFirstOccupiedSlot() {
        for (int slot = 0; slot < getSlots(); slot++) {
            if (!getStackInSlot(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    private int findNextOccupiedSlot(int current, boolean forward) {
        if (getSlots() == 0) {
            return -1;
        }

        if (current < 0) {
            return findFirstOccupiedSlot();
        }

        for (int offset = 1; offset <= getSlots(); offset++) {
            int slot = forward
                    ? (current + offset) % getSlots()
                    : Math.floorMod(current - offset, getSlots());
            if (!getStackInSlot(slot).isEmpty()) {
                return slot;
            }
        }

        return current;
    }

    private int findNextFluidSlot(int current, boolean forward) {
        if (!supportsFluidStorage() || getFluidSlotCount() == 0) {
            return -1;
        }
        List<Integer> selectable = new ArrayList<>();
        for (int slot = 0; slot < fluidStacks.size(); slot++) {
            if (!fluidStacks.get(slot).isEmpty() || !chemicalStacks.get(slot).isEmpty()) {
                selectable.add(slot);
            }
        }

        int emptySlot = current >= 0 && current < fluidStacks.size() && fluidStacks.get(current).isEmpty()
                ? current
                : findFirstEmptyFluidSlot();
        if (emptySlot >= 0 && !selectable.contains(emptySlot)) {
            selectable.add(emptySlot);
        }

        if (selectable.isEmpty()) {
            return -1;
        }
        if (current < 0) {
            return selectable.get(0);
        }

        int index = selectable.indexOf(current);
        if (index < 0) {
            return selectable.get(0);
        }
        int nextIndex = forward
                ? (index + 1) % selectable.size()
                : Math.floorMod(index - 1, selectable.size());
        return selectable.get(nextIndex);
    }

    private static void readBooleanModes(byte[] storedModes, boolean[] targetModes) {
        Arrays.fill(targetModes, false);
        for (int i = 0; i < Math.min(storedModes.length, targetModes.length); i++) {
            targetModes[i] = storedModes[i] != 0;
        }
    }

    private static void readIntModes(int[] storedModes, int[] targetModes) {
        Arrays.fill(targetModes, 0);
        for (int i = 0; i < Math.min(storedModes.length, targetModes.length); i++) {
            targetModes[i] = storedModes[i];
        }
    }

    /** Decodes one stored item for render and HUD peeks, using whichever registries are currently loaded. */
    private static ItemStack readItemValue(CompoundTag tag, String key) {
        HolderLookup.Provider registries = dev.deepdaddyttv.deepnullreforged.registry.ModCapabilities.currentRegistries();
        if (registries == null) {
            return ItemStack.EMPTY;
        }
        return tag.getCompound(key)
                .map(stackTag -> NbtCodecs.decodeItemStack(registries, stackTag))
                .orElse(ItemStack.EMPTY);
    }

    private static void storeItemValue(CompoundTag tag, String key, ItemStack stack) {
        HolderLookup.Provider registries = dev.deepdaddyttv.deepnullreforged.registry.ModCapabilities.currentRegistries();
        if (registries == null || stack.isEmpty()) {
            tag.remove(key);
            return;
        }
        tag.put(key, NbtCodecs.encodeItemStack(registries, stack));
    }

    private static FluidStack readFluidValue(CompoundTag tag, String key) {
        HolderLookup.Provider registries = dev.deepdaddyttv.deepnullreforged.registry.ModCapabilities.currentRegistries();
        return tag.getCompound(key)
                .map(stackTag -> FluidStack.parseOptional(registries, stackTag))
                .orElse(FluidStack.EMPTY);
    }

    private static void readItemList(HolderLookup.Provider registries, Tag storedList, NonNullList<ItemStack> targetStacks) {
        for (int i = 0; i < targetStacks.size(); i++) {
            targetStacks.set(i, ItemStack.EMPTY);
        }
        if (!(storedList instanceof net.minecraft.nbt.ListTag listTag)) {
            return;
        }
        for (int i = 0; i < listTag.size(); i++) {
            CompoundTag entry = listTag.getCompoundOrEmpty(i);
            int slot = entry.getIntOr(SLOT_TAG, -1);
            if (slot < 0 || slot >= targetStacks.size()) {
                continue;
            }
            targetStacks.set(slot, entry.getCompound(STACK_TAG)
                    .map(stackTag -> NbtCodecs.decodeItemStack(registries, stackTag))
                    .orElse(ItemStack.EMPTY));
        }
    }

    private static net.minecraft.nbt.ListTag writeItemList(HolderLookup.Provider registries, NonNullList<ItemStack> sourceStacks) {
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (int slot = 0; slot < sourceStacks.size(); slot++) {
            ItemStack stack = sourceStacks.get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            CompoundTag entry = new CompoundTag();
            entry.putInt(SLOT_TAG, slot);
            entry.put(STACK_TAG, NbtCodecs.encodeItemStack(registries, stack));
            list.add(entry);
        }
        return list;
    }

    private static void readStoredItemList(HolderLookup.Provider registries, Tag storedList, NonNullList<ItemStack> targetStacks) {
        for (int i = 0; i < targetStacks.size(); i++) {
            targetStacks.set(i, ItemStack.EMPTY);
        }
        if (!(storedList instanceof net.minecraft.nbt.ListTag listTag)) {
            return;
        }
        for (int i = 0; i < listTag.size(); i++) {
            CompoundTag entry = listTag.getCompoundOrEmpty(i);
            int slot = entry.getIntOr(SLOT_TAG, -1);
            if (slot < 0 || slot >= targetStacks.size()) {
                continue;
            }

            ItemStack stack = entry.getCompound(STACK_TAG)
                    .map(stackTag -> NbtCodecs.decodeItemStack(registries, stackTag))
                    .orElse(ItemStack.EMPTY);
            if (stack.isEmpty()) {
                continue;
            }

            int storedCount = entry.getIntOr(COUNT_TAG, stack.getCount());
            if (storedCount <= 0) {
                continue;
            }

            stack.setCount(storedCount);
            targetStacks.set(slot, stack);
        }
    }

    private static net.minecraft.nbt.ListTag writeStoredItemList(HolderLookup.Provider registries, NonNullList<ItemStack> sourceStacks,
                                                                 net.minecraft.nbt.@Nullable Tag previous) {
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        java.util.Map<Integer, CompoundTag> unreadable = unreadableEntries(previous, sourceStacks.size(),
                net.minecraft.core.registries.BuiltInRegistries.ITEM, "id");
        for (int slot = 0; slot < sourceStacks.size(); slot++) {
            ItemStack stack = sourceStacks.get(slot);
            if (stack.isEmpty()) {
                CompoundTag kept = unreadable.get(slot);
                if (kept != null) {
                    list.add(kept.copy());
                }
                continue;
            }

            CompoundTag entry = new CompoundTag();
            ItemStack storedStack = stack.copyWithCount(1);
            entry.putInt(SLOT_TAG, slot);
            entry.putInt(COUNT_TAG, stack.getCount());
            entry.put(STACK_TAG, NbtCodecs.encodeItemStack(registries, storedStack));
            list.add(entry);
        }
        return list;
    }

    /**
     * Stored entries whose item or fluid no longer exists, e.g. from a mod that was removed. They show as an empty slot but are
     * written back unchanged while that slot stays empty, so adding the mod again brings them back. Storing a new
     * item or fluid in the slot or tank replaces the entry. idKey is where the stack tag keeps its id ("id" for
     * items, "FluidName" for this line's fluid stacks).
     */
    private static java.util.Map<Integer, CompoundTag> unreadableEntries(net.minecraft.nbt.@Nullable Tag previous, int slots,
                                                                         net.minecraft.core.Registry<?> registry, String idKey) {
        if (!(previous instanceof ListTag listTag) || listTag.isEmpty()) {
            return java.util.Map.of();
        }
        java.util.Map<Integer, CompoundTag> kept = new java.util.HashMap<>();
        for (int i = 0; i < listTag.size(); i++) {
            CompoundTag entry = listTag.getCompoundOrEmpty(i);
            int slot = entry.getIntOr(SLOT_TAG, -1);
            if (slot < 0 || slot >= slots || !isUnreadableStoredEntry(entry, registry, idKey)) {
                continue;
            }
            kept.put(slot, entry);
        }
        return kept;
    }

    static boolean isUnreadableStoredEntry(CompoundTag entry, net.minecraft.core.Registry<?> registry, String idKey) {
        String id = entry.getCompoundOrEmpty(STACK_TAG).getStringOr(idKey, "");
        if (id.isEmpty()) {
            return false;
        }
        // Only an id the game doesn't know is kept. A registered item or fluid is never re-added, so a slot the player
        // just emptied can't get its old stack back, whatever the decoder does without registries.
        net.minecraft.resources.Identifier key = net.minecraft.resources.Identifier.tryParse(id);
        return key != null && !registry.containsKey(key);
    }

    private static void readFluidList(HolderLookup.Provider registries, Tag storedList, NonNullList<FluidStack> targetStacks) {
        for (int i = 0; i < targetStacks.size(); i++) {
            targetStacks.set(i, FluidStack.EMPTY);
        }
        if (!(storedList instanceof net.minecraft.nbt.ListTag listTag)) {
            return;
        }
        for (int i = 0; i < listTag.size(); i++) {
            CompoundTag entry = listTag.getCompoundOrEmpty(i);
            int slot = entry.getIntOr(SLOT_TAG, -1);
            if (slot < 0 || slot >= targetStacks.size()) {
                continue;
            }
            targetStacks.set(slot, entry.getCompound(STACK_TAG)
                    .map(stackTag -> FluidStack.parseOptional(registries, stackTag))
                    .orElse(FluidStack.EMPTY));
        }
    }

    private static net.minecraft.nbt.ListTag writeFluidList(HolderLookup.Provider registries, NonNullList<FluidStack> sourceStacks,
                                                            net.minecraft.nbt.@Nullable Tag previous) {
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        java.util.Map<Integer, CompoundTag> unreadable = unreadableEntries(previous, sourceStacks.size(),
                net.minecraft.core.registries.BuiltInRegistries.FLUID, "FluidName");
        for (int slot = 0; slot < sourceStacks.size(); slot++) {
            FluidStack stack = sourceStacks.get(slot);
            if (stack.isEmpty()) {
                CompoundTag kept = unreadable.get(slot);
                if (kept != null) {
                    list.add(kept.copy());
                }
                continue;
            }
            CompoundTag entry = new CompoundTag();
            entry.putInt(SLOT_TAG, slot);
            entry.put(STACK_TAG, stack.saveOptional(registries));
            list.add(entry);
        }
        return list;
    }

    private static void readChemicalList(Tag storedList, NonNullList<StoredChemical> targetStacks) {
        for (int i = 0; i < targetStacks.size(); i++) {
            targetStacks.set(i, StoredChemical.EMPTY);
        }
        if (!(storedList instanceof net.minecraft.nbt.ListTag listTag)) {
            return;
        }
        for (int i = 0; i < listTag.size(); i++) {
            CompoundTag entry = listTag.getCompoundOrEmpty(i);
            int slot = entry.getIntOr(SLOT_TAG, -1);
            if (slot < 0 || slot >= targetStacks.size()) {
                continue;
            }
            targetStacks.set(slot, entry.getCompound(STACK_TAG)
                    .map(StoredChemical::load)
                    .orElse(StoredChemical.EMPTY));
        }
    }

    private static boolean hasNumeric(CompoundTag tag, String key) {
        return tag.get(key) instanceof net.minecraft.nbt.NumericTag;
    }

    private static boolean hasCompound(CompoundTag tag, String key) {
        return tag.get(key) instanceof CompoundTag;
    }

    private static boolean hasList(CompoundTag tag, String key) {
        return tag.get(key) instanceof net.minecraft.nbt.ListTag;
    }

    private static boolean hasByteArray(CompoundTag tag, String key) {
        return tag.getByteArray(key).isPresent();
    }

    private static net.minecraft.nbt.ListTag writeChemicalList(NonNullList<StoredChemical> sourceStacks) {
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (int slot = 0; slot < sourceStacks.size(); slot++) {
            StoredChemical stack = sourceStacks.get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            CompoundTag entry = new CompoundTag();
            entry.putInt(SLOT_TAG, slot);
            entry.put(STACK_TAG, stack.save());
            list.add(entry);
        }
        return list;
    }

    private static <E extends Enum<E>> void readEnumModes(int[] storedModes, E[] targetModes, E[] validValues, E defaultValue) {
        Arrays.fill(targetModes, defaultValue);
        for (int i = 0; i < Math.min(storedModes.length, targetModes.length); i++) {
            int ordinal = storedModes[i];
            if (ordinal >= 0 && ordinal < validValues.length) {
                targetModes[i] = validValues[ordinal];
            }
        }
    }

    private static byte[] booleanModesAsBytes(boolean[] modes) {
        byte[] serialized = new byte[modes.length];
        for (int i = 0; i < modes.length; i++) {
            serialized[i] = (byte) (modes[i] ? 1 : 0);
        }
        return serialized;
    }

    private static ItemStack remainder(ItemStack original, int inserted) {
        if (inserted >= original.getCount()) {
            return ItemStack.EMPTY;
        }
        return original.copyWithCount(original.getCount() - inserted);
    }

    private static List<ItemStack> repeatedCraftingInputs(ItemStack stack, int count) {
        List<ItemStack> inputs = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            inputs.add(stack.copyWithCount(1));
        }
        return inputs;
    }

    private final class UpgradeItemHandler extends ItemStackHandler {
        private boolean mergeOnNextEnderChange;

        private UpgradeItemHandler() {
            super(DeepNullUpgradeType.values().length);
        }

        private void ensureSlotCount() {
            int expectedSize = DeepNullUpgradeType.values().length;
            if (stacks.size() == expectedSize) {
                return;
            }

            NonNullList<ItemStack> resized = NonNullList.withSize(expectedSize, ItemStack.EMPTY);
            for (int slot = 0; slot < Math.min(stacks.size(), expectedSize); slot++) {
                resized.set(slot, stacks.get(slot));
            }
            stacks = resized;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            DeepNullUpgradeType type = upgradeType(stack);
            if (type == null || type.slot() != slot || !supportsUpgrade(type)) {
                return false;
            }
            if (type == DeepNullUpgradeType.ENDER) {
                // A linked card goes back in even when Ender Upgrades are disabled, so its items can be reached.
                return EnderUpgradeItem.matchesNull(stack, tier, fluidOnly);
            }
            return !DisabledItems.isDisabled(type);
        }

        private void clearSlotSilently(int slot) {
            ensureSlotCount();
            stacks.set(slot, ItemStack.EMPTY);
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            boolean merge = shouldMergeLinkedEnder(slot, stack);
            boolean previous = mergeOnNextEnderChange;
            mergeOnNextEnderChange = previous || merge;
            try {
                super.setStackInSlot(slot, stack);
            } finally {
                mergeOnNextEnderChange = previous;
            }
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            boolean merge = !simulate && shouldMergeLinkedEnder(slot, stack);
            boolean previous = mergeOnNextEnderChange;
            mergeOnNextEnderChange = previous || merge;
            try {
                return super.insertItem(slot, stack, simulate);
            } finally {
                mergeOnNextEnderChange = previous;
            }
        }

        private boolean shouldMergeLinkedEnder(int slot, ItemStack stack) {
            return slot == DeepNullUpgradeType.ENDER.slot()
                    && getStackInSlot(slot).isEmpty()
                    && stack.getItem() instanceof EnderUpgradeItem
                    && EnderUpgradeItem.isLinked(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            super.onContentsChanged(slot);
            if (slot == DeepNullUpgradeType.ENDER.slot() && mergeOnNextEnderChange) {
                mergeOnNextEnderChange = false;
                mergeLinkedItemStorageOnEnderInstall();
            }
            save();
        }
    }

    // A linked card was just installed: move this Null's own items into the channel. Whatever does not fit
    // stays as this Null's own (hidden while the card is in, back when it comes out), so nothing is copied.
    private void mergeLinkedItemStorageOnEnderInstall() {
        if (fluidOnly) {
            return;
        }
        HolderLookup.Provider registries = registriesSupplier.get();
        EnderChannels.Channel channel = resolveChannel(true);
        if (registries == null || channel == null) {
            return;
        }

        CompoundTag own = currentRoot();
        NonNullList<ItemStack> ownItems = NonNullList.withSize(tier.slotCount(), ItemStack.EMPTY);
        if (hasList(own, ITEMS_TAG)) {
            readStoredItemList(registries, own.getListOrEmpty(ITEMS_TAG), ownItems);
        } else if (hasCompound(own, ITEMS_TAG)) {
            readStoredItemList(registries, own.getCompoundOrEmpty(ITEMS_TAG).getListOrEmpty("Items"), ownItems);
        }

        NonNullList<ItemStack> channelItems = NonNullList.withSize(tier.slotCount(), ItemStack.EMPTY);
        readStoredItemList(registries, channel.storage().getListOrEmpty(ITEMS_TAG), channelItems);
        DeepNullInventory scratch = scratchOver(channelItems);
        List<ItemStack> leftovers = new ArrayList<>();
        for (ItemStack sourceStack : ownItems) {
            ItemStack remaining = sourceStack.copy();
            for (int slot = 0; slot < scratch.getSlots() && !remaining.isEmpty(); slot++) {
                remaining = scratch.insertStoredStack(slot, remaining);
            }
            if (!remaining.isEmpty()) {
                leftovers.add(remaining);
            }
        }

        CompoundTag storage = channel.storage().copy();
        putOrRemoveList(storage, ITEMS_TAG, writeStoredItemList(registries, scratch.stacks, storage.get(ITEMS_TAG)));
        channel.setStorage(storage);

        NonNullList<ItemStack> remainingOwn = NonNullList.withSize(tier.slotCount(), ItemStack.EMPTY);
        for (int index = 0; index < leftovers.size() && index < remainingOwn.size(); index++) {
            remainingOwn.set(index, leftovers.get(index));
        }
        ListTag ownList = writeStoredItemList(registries, remainingOwn, own.get(ITEMS_TAG));
        CustomData.update(DataComponents.CUSTOM_DATA, backingStack, customTag -> {
            CompoundTag root = hasCompound(customTag, ROOT_TAG) ? customTag.getCompoundOrEmpty(ROOT_TAG) : new CompoundTag();
            root.put(ITEMS_TAG, ownList);
            customTag.put(ROOT_TAG, root);
        });
        overlayChannelStorage(registries, channel);
    }

    private DeepNullInventory scratchOver(NonNullList<ItemStack> contents) {
        DeepNullInventory scratch = new DeepNullInventory(tier, ItemStack.EMPTY, () -> null, null);
        for (int slot = 0; slot < contents.size() && slot < scratch.stacks.size(); slot++) {
            scratch.stacks.set(slot, contents.get(slot));
        }
        return scratch;
    }

    private static void mergeOverflowStack(List<ItemStack> overflow, ItemStack remainder) {
        for (ItemStack existing : overflow) {
            if (ItemStack.isSameItemSameComponents(existing, remainder)) {
                existing.grow(remainder.getCount());
                return;
            }
        }
        overflow.add(remainder.copy());
    }

    private int initialFluidSlotCount() {
        return fluidOnly ? tier.dampNullTankCount() : 0;
    }

    private record CompressionConversion(ItemStack outputSample, int inputPerCraft) {
        private int outputPerCraft() {
            return outputSample.getCount();
        }

        private ItemStack outputForInputs(int inputCount) {
            int crafts = inputCount / inputPerCraft;
            return crafts <= 0 ? ItemStack.EMPTY : outputSample.copyWithCount(crafts * outputPerCraft());
        }

        private int inputCountForProduced(int outputCount) {
            if (outputCount <= 0) {
                return 0;
            }
            return (outputCount / outputPerCraft()) * inputPerCraft;
        }
    }

    private record SmeltConversion(ItemStack outputSample, int outputPerInput) {
        private ItemStack outputForInputs(int inputCount) {
            long total = (long) inputCount * outputPerInput;
            return outputSample.copyWithCount((int) Math.min(Integer.MAX_VALUE, total));
        }
    }

    public record StyleRenderData(
            boolean hasColorOverrides,
            StyleGlassVariant styleVariant,
            int frameColor,
            int glassColor,
            NullTrimPattern trimPattern,
            int trimColor
    ) {
        public boolean hasCustomStyle() {
            return hasColorOverrides || styleVariant != StyleGlassVariant.DEFAULT;
        }
    }

}
