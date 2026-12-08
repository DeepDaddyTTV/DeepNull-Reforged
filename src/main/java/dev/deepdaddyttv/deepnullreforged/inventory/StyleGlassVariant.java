package dev.deepdaddyttv.deepnullreforged.inventory;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;

/** Glass patterns a Null can take in the Null Workbench's Style tab. */
public enum StyleGlassVariant {
    DEFAULT("default", 0.1F),
    CREEPER("creeper", 0.2F),
    PICKAXE("pickaxe", 0.3F),
    FISH("fish", 0.2F),
    FISHING_ROD("fishing_rod", 0.3F);

    private final String id;
    private final float modelValue;

    StyleGlassVariant(String id, float modelValue) {
        this.id = id;
        this.modelValue = modelValue;
    }

    public String id() {
        return id;
    }

    /** Value of the "deepnullreforged:style" item model predicate for a styled Null with this glass. */
    public float modelValue() {
        return modelValue;
    }

    public boolean supports(boolean fluidOnly) {
        return this == DEFAULT
                || (fluidOnly && (this == FISH || this == FISHING_ROD))
                || (!fluidOnly && (this == CREEPER || this == PICKAXE));
    }

    public static boolean isSupportedModifier(ItemStack stack) {
        return fromModifier(false, stack) != DEFAULT || fromModifier(true, stack) != DEFAULT;
    }

    public static StyleGlassVariant fromModifier(ItemStack nullStack, ItemStack modifier) {
        return fromModifier(DeepNullStyle.isDampNull(nullStack), modifier);
    }

    public static StyleGlassVariant fromModifier(boolean fluidOnly, ItemStack modifier) {
        if (modifier.isEmpty()) {
            return DEFAULT;
        }
        if (!fluidOnly) {
            if (modifier.getItem() == Items.CREEPER_HEAD) {
                return CREEPER;
            }
            if (modifier.getItem() instanceof PickaxeItem) {
                return PICKAXE;
            }
            return DEFAULT;
        }
        if (isFish(modifier)) {
            return FISH;
        }
        if (modifier.getItem() == Items.FISHING_ROD) {
            return FISHING_ROD;
        }
        return DEFAULT;
    }

    private static boolean isFish(ItemStack stack) {
        try {
            return ItemTags.FISHES.contains(stack.getItem());
        } catch (IllegalStateException unbound) {
            // Tags are bound once data loads; before that, use the vanilla contents of minecraft:fishes.
            return stack.getItem() == Items.COD || stack.getItem() == Items.COOKED_COD
                    || stack.getItem() == Items.SALMON || stack.getItem() == Items.COOKED_SALMON
                    || stack.getItem() == Items.PUFFERFISH || stack.getItem() == Items.TROPICAL_FISH;
        }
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
