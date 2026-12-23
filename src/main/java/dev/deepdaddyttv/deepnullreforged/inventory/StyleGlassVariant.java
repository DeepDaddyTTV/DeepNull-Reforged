package dev.deepdaddyttv.deepnullreforged.inventory;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * Glass designs for a Null, picked by the item in the Style tab's style slot. Icon designs draw an outline on the
 * tinted glass; the rare ones replace the glass with a vanilla texture and name the Null.
 */
public enum StyleGlassVariant {
    DEFAULT("default"),
    CREEPER("creeper"),
    PICKAXE("pickaxe"),
    FISH("fish"),
    FISHING_ROD("fishing_rod"),
    SKULL("skull"),
    HEART("heart"),
    LIGHTNING("lightning"),
    GHAST("ghast"),
    SLIME("slime"),
    MOON("moon"),
    NOTE("note"),
    GEM("gem"),
    ANCHOR("anchor"),
    SUN("sun"),
    NETHER("nether", "NetherNull"),
    ENDER("ender", "EnderNull"),
    CAKE("cake", "CakeNull"),
    TERRA("terra", "TerraNull"),
    // Network Null: only exists with Refined Storage installed (controller frame, crafting grid glass).
    RS("rs", "RSNull", "refinedstorage");

    private final String id;
    private final @Nullable String rareName;
    private final @Nullable String requiredMod;

    StyleGlassVariant(String id) {
        this(id, null, null);
    }

    StyleGlassVariant(String id, @Nullable String rareName) {
        this(id, rareName, null);
    }

    StyleGlassVariant(String id, @Nullable String rareName, @Nullable String requiredMod) {
        this.id = id;
        this.rareName = rareName;
        this.requiredMod = requiredMod;
    }

    /** The mod this design needs (its textures come from it), or null. */
    public @Nullable String requiredMod() {
        return requiredMod;
    }

    /** Whether this design can show: its mod, if any, is installed. */
    public boolean available() {
        return requiredMod == null || net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(requiredMod);
    }

    public String id() {
        return id;
    }

    /** The name a rare design gives the Null, or null for ordinary designs. */
    public @Nullable String rareName() {
        return rareName;
    }

    /** Designs shown only on DeepNulls (DampNulls have their own fish designs). */
    public boolean deepNullOnly() {
        return this != DEFAULT && this != FISH && this != FISHING_ROD;
    }

    public boolean supports(boolean fluidOnly) {
        return this == DEFAULT
                || (fluidOnly && (this == FISH || this == FISHING_ROD))
                || (!fluidOnly && deepNullOnly());
    }

    public static boolean isSupportedModifier(ItemStack stack) {
        return !fromModifier(false, stack).equals(DEFAULT) || !fromModifier(true, stack).equals(DEFAULT);
    }

    public static StyleGlassVariant fromModifier(ItemStack nullStack, ItemStack modifier) {
        if (nullStack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.api.StyleableNull) {
            // An add-on's Null has its own glass.
            return DEFAULT;
        }
        return fromModifier(!nullStack.isEmpty() && nullStack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DampNullItem, modifier);
    }

    public static StyleGlassVariant fromModifier(boolean fluidOnly, ItemStack modifier) {
        if (modifier.isEmpty()) {
            return DEFAULT;
        }
        if (!fluidOnly) {
            if (modifier.is(Items.CREEPER_HEAD)) {
                return CREEPER;
            }
            if (modifier.is(ItemTags.PICKAXES)) {
                return PICKAXE;
            }
            if (modifier.is(Items.SKELETON_SKULL)) {
                return SKULL;
            }
            if (modifier.is(Items.GOLDEN_APPLE) || modifier.is(Items.ENCHANTED_GOLDEN_APPLE)) {
                return HEART;
            }
            if (Items.LIGHTNING_ROD.asList().stream().anyMatch(modifier::is)) {
                return LIGHTNING;
            }
            if (modifier.is(Items.GHAST_TEAR)) {
                return GHAST;
            }
            if (modifier.is(Items.SLIME_BALL)) {
                return SLIME;
            }
            if (modifier.is(Items.CLOCK)) {
                return MOON;
            }
            if (modifier.is(Items.NOTE_BLOCK)) {
                return NOTE;
            }
            if (modifier.is(Items.DIAMOND)) {
                return GEM;
            }
            if (modifier.is(Items.HEART_OF_THE_SEA)) {
                return ANCHOR;
            }
            if (modifier.is(Items.DAYLIGHT_DETECTOR)) {
                return SUN;
            }
            // NetherNull, EnderNull, CakeNull and TerraNull are loot only (rare_*_null) unless the server enables rare Null crafting.
            if (dev.deepdaddyttv.deepnullreforged.DeepNullConfig.enableRareNullCrafting()) {
                if (modifier.is(Items.FLINT_AND_STEEL)) {
                    return NETHER;
                }
                if (modifier.is(Items.DRAGON_EGG)) {
                    return ENDER;
                }
                if (modifier.is(Items.CAKE)) {
                    return CAKE;
                }
                if (modifier.is(Items.GRASS_BLOCK)) {
                    return TERRA;
                }
                var key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(modifier.getItem());
                if (RS.available() && key.getNamespace().equals("refinedstorage") && key.getPath().endsWith("controller")) {
                    return RS;
                }
            }
            return DEFAULT;
        }
        if (modifier.is(ItemTags.FISHES)) {
            return FISH;
        }
        if (modifier.is(Items.FISHING_ROD)) {
            return FISHING_ROD;
        }
        return DEFAULT;
    }

    /**
     * Rare designs mark the Null as legendary: its own item name (CakeNull, NetherNull, EnderNull, TerraNull; not italic) and Epic
     * rarity. Taking the design off removes both. A name the player gave it in an anvil is never touched. Also clears
     * the old 5.0.0-dev custom name a rare design used to write.
     */
    public static void applyRareMarks(net.minecraft.world.item.ItemStack stack, StyleGlassVariant before, StyleGlassVariant after) {
        var itemName = net.minecraft.core.component.DataComponents.ITEM_NAME;
        var customName = net.minecraft.core.component.DataComponents.CUSTOM_NAME;
        if (before != null && before.rareName() != null) {
            net.minecraft.network.chat.Component custom = stack.get(customName);
            if (custom != null && before.rareName().equals(custom.getString())) {
                stack.remove(customName);
            }
            restoreDefault(stack, itemName);
            restoreDefault(stack, net.minecraft.core.component.DataComponents.RARITY);
        }
        repairRemovedDefaults(stack);
        if (after != null && after.rareName() != null) {
            stack.set(itemName, net.minecraft.network.chat.Component.literal(after.rareName()));
            stack.set(net.minecraft.core.component.DataComponents.RARITY, net.minecraft.world.item.Rarity.EPIC);
        }
    }

    /**
     * Puts a component back to the item's own default. Removing a default component would store a "!" marker that
     * hides the default for good (a blank name and no rarity colour), so set the prototype value, which clears the patch.
     */
    private static <T> void restoreDefault(net.minecraft.world.item.ItemStack stack, net.minecraft.core.component.DataComponentType<T> type) {
        stack.set(type, stack.getPrototype().get(type));
    }

    /** The stack's own entry for a component: null if none, empty for a "!" removal marker. */
    public static java.util.@Nullable Optional<?> patchEntry(net.minecraft.world.item.ItemStack stack, net.minecraft.core.component.DataComponentType<?> type) {
        // 26.3+ patches have no entry view: split() gives the set values and the "!" removal markers.
        var split = stack.getComponentsPatch().split();
        if (split.removed().contains(type)) {
            return java.util.Optional.empty();
        }
        return split.added().has(type) ? java.util.Optional.ofNullable(split.added().get(type)) : null;
    }

    /** Clears "!item_name" / "!rarity" markers left on Nulls by older 5.0.0 builds. Returns true if it changed anything. */
    public static boolean repairRemovedDefaults(net.minecraft.world.item.ItemStack stack) {
        boolean changed = false;
        for (var type : java.util.List.<net.minecraft.core.component.DataComponentType<?>>of(
                net.minecraft.core.component.DataComponents.ITEM_NAME, net.minecraft.core.component.DataComponents.RARITY)) {
            java.util.Optional<?> entry = patchEntry(stack, type);
            if (entry != null && entry.isEmpty() && stack.getPrototype().has(type)) {
                restoreDefault(stack, type);
                changed = true;
            }
        }
        return changed;
    }

    public static StyleGlassVariant byId(String id) {
        for (StyleGlassVariant variant : values()) {
            if (variant.id.equals(id)) {
                return variant;
            }
        }
        return DEFAULT;
    }
}
