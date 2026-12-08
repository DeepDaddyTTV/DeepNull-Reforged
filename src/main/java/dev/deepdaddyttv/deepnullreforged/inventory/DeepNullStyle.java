package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.platform.Constants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/** Frame colour, glass colour and glass pattern set in the Null Workbench's Style tab. */
public final class DeepNullStyle {
    public static final String FRAME_COLOR_TAG = "FrameColor";
    public static final String GLASS_COLOR_TAG = "GlassColor";
    public static final String STYLE_VARIANT_TAG = "StyleVariant";
    private static final int DEFAULT_STYLE_COLOR = 0xFFFFFF;
    private static final int[] DEFAULT_DEEPNULL_GLASS_COLORS = {
            0xC62121, 0x3A63CF, 0xEBEBEB, 0xEAE31C, 0x29AFCE, 0x0FDD74, 0x9718E4
    };
    private static final int[] DEFAULT_DAMPNULL_GLASS_COLORS = {
            0xC82A2A, 0x4269D1, 0xEBEBEB, 0xEBE428, 0x34B3D0, 0x1BDE7B, 0x9C24E5
    };

    private DeepNullStyle() {
    }

    public static boolean isNull(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() instanceof DeepNullItem || stack.getItem() instanceof DampNullItem);
    }

    public static boolean isDampNull(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof DampNullItem;
    }

    public static DeepNullTier tier(ItemStack stack) {
        if (stack.getItem() instanceof DeepNullItem) return ((DeepNullItem) stack.getItem()).getTier();
        if (stack.getItem() instanceof DampNullItem) return ((DampNullItem) stack.getItem()).getTier();
        return DeepNullTier.REDSTONE;
    }

    public static int defaultFrameColor(ItemStack stack) {
        return DEFAULT_STYLE_COLOR;
    }

    public static int defaultGlassColor(ItemStack stack) {
        int tierId = Math.max(0, Math.min(tier(stack).id(), DEFAULT_DEEPNULL_GLASS_COLORS.length - 1));
        return isDampNull(stack) ? DEFAULT_DAMPNULL_GLASS_COLORS[tierId] : DEFAULT_DEEPNULL_GLASS_COLORS[tierId];
    }

    public static int frameColor(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(FRAME_COLOR_TAG, Constants.NBT.TAG_ANY_NUMERIC)
                ? tag.getInt(FRAME_COLOR_TAG) & 0xFFFFFF
                : defaultFrameColor(stack);
    }

    public static int glassColor(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(GLASS_COLOR_TAG, Constants.NBT.TAG_ANY_NUMERIC)
                ? tag.getInt(GLASS_COLOR_TAG) & 0xFFFFFF
                : defaultGlassColor(stack);
    }

    public static StyleGlassVariant variant(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        StyleGlassVariant variant = tag == null ? StyleGlassVariant.DEFAULT : StyleGlassVariant.byId(tag.getString(STYLE_VARIANT_TAG));
        return variant.supports(isDampNull(stack)) ? variant : StyleGlassVariant.DEFAULT;
    }

    public static boolean hasColorOverrides(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && (tag.contains(FRAME_COLOR_TAG, Constants.NBT.TAG_ANY_NUMERIC)
                || tag.contains(GLASS_COLOR_TAG, Constants.NBT.TAG_ANY_NUMERIC));
    }

    public static boolean hasCustomStyle(ItemStack stack) {
        return hasColorOverrides(stack) || variant(stack) != StyleGlassVariant.DEFAULT;
    }

    /** Stores a style; colours equal to the tier defaults and the default glass are left out of the tag. */
    public static void setStyle(ItemStack stack, int frameColor, int glassColor, StyleGlassVariant variant) {
        int frame = frameColor & 0xFFFFFF;
        int glass = glassColor & 0xFFFFFF;
        StyleGlassVariant glassVariant = variant == null || !variant.supports(isDampNull(stack)) ? StyleGlassVariant.DEFAULT : variant;
        CompoundTag tag = stack.getOrCreateTag();
        if (frame != defaultFrameColor(stack)) tag.putInt(FRAME_COLOR_TAG, frame); else tag.remove(FRAME_COLOR_TAG);
        if (glass != defaultGlassColor(stack)) tag.putInt(GLASS_COLOR_TAG, glass); else tag.remove(GLASS_COLOR_TAG);
        if (glassVariant != StyleGlassVariant.DEFAULT) tag.putString(STYLE_VARIANT_TAG, glassVariant.id()); else tag.remove(STYLE_VARIANT_TAG);
        if (tag.isEmpty()) stack.setTag(null);
    }

    /** The item used up to give this Null its glass variant, kept so a style Reset can hand it back. */
    private static final String STYLE_MODIFIER_TAG = "DeepNullStyleModifier";

    public static void rememberStyleModifier(ItemStack nullStack, ItemStack modifier) {
        if (modifier.isEmpty()) {
            CompoundTag tag = nullStack.getTag();
            if (tag != null) {
                tag.remove(STYLE_MODIFIER_TAG);
                if (tag.isEmpty()) nullStack.setTag(null);
            }
            return;
        }
        ItemStack one = modifier.copy();
        one.setCount(1);
        nullStack.getOrCreateTag().put(STYLE_MODIFIER_TAG, one.save(new CompoundTag()));
    }

    /** Removes and returns the remembered style item, or EMPTY when none was kept (such as a Null styled before 4.3.0). */
    public static ItemStack takeStyleModifier(ItemStack nullStack) {
        CompoundTag tag = nullStack.getTag();
        if (tag == null || !tag.contains(STYLE_MODIFIER_TAG, 10)) return ItemStack.EMPTY;
        ItemStack modifier = ItemStack.of(tag.getCompound(STYLE_MODIFIER_TAG));
        tag.remove(STYLE_MODIFIER_TAG);
        if (tag.isEmpty()) nullStack.setTag(null);
        return modifier;
    }

    public static void resetStyle(ItemStack stack) {
        setStyle(stack, defaultFrameColor(stack), defaultGlassColor(stack), StyleGlassVariant.DEFAULT);
    }

    /** Item model predicate: 0 for the tier's own look, else the styled model for the glass pattern. */
    public static float modelValue(ItemStack stack) {
        return isNull(stack) && hasCustomStyle(stack) ? variant(stack).modelValue() : 0.0F;
    }
}
