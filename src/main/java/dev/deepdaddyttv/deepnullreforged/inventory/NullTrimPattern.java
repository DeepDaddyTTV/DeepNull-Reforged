package dev.deepdaddyttv.deepnullreforged.inventory;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SmithingTemplateItem;

import java.util.function.Supplier;

/**
 * A trim drawn over a Null's frame ring. Each pattern is unlocked by putting its vanilla smithing template in the
 * Workbench Style tab's Template slot. The template is kept in the Null and handed back on Reset.
 */
public enum NullTrimPattern {
    NONE("none", () -> Items.AIR),
    SENTRY("sentry", () -> Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE),
    DUNE("dune", () -> Items.DUNE_ARMOR_TRIM_SMITHING_TEMPLATE),
    COAST("coast", () -> Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE),
    WILD("wild", () -> Items.WILD_ARMOR_TRIM_SMITHING_TEMPLATE),
    WARD("ward", () -> Items.WARD_ARMOR_TRIM_SMITHING_TEMPLATE),
    EYE("eye", () -> Items.EYE_ARMOR_TRIM_SMITHING_TEMPLATE),
    VEX("vex", () -> Items.VEX_ARMOR_TRIM_SMITHING_TEMPLATE),
    TIDE("tide", () -> Items.TIDE_ARMOR_TRIM_SMITHING_TEMPLATE),
    SNOUT("snout", () -> Items.SNOUT_ARMOR_TRIM_SMITHING_TEMPLATE),
    RIB("rib", () -> Items.RIB_ARMOR_TRIM_SMITHING_TEMPLATE),
    SPIRE("spire", () -> Items.SPIRE_ARMOR_TRIM_SMITHING_TEMPLATE),
    WAYFINDER("wayfinder", () -> Items.WAYFINDER_ARMOR_TRIM_SMITHING_TEMPLATE),
    SHAPER("shaper", () -> Items.SHAPER_ARMOR_TRIM_SMITHING_TEMPLATE),
    SILENCE("silence", () -> Items.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE),
    RAISER("raiser", () -> Items.RAISER_ARMOR_TRIM_SMITHING_TEMPLATE),
    HOST("host", () -> Items.HOST_ARMOR_TRIM_SMITHING_TEMPLATE),
    FLOW("flow", () -> Items.FLOW_ARMOR_TRIM_SMITHING_TEMPLATE),
    BOLT("bolt", () -> Items.BOLT_ARMOR_TRIM_SMITHING_TEMPLATE),
    /** Any other smithing trim template, such as one from another mod: a plain outline. */
    GENERIC("generic", () -> Items.AIR);

    /** Gold, the trim colour a fresh trim starts with. */
    public static final int DEFAULT_COLOR = 0xE3BC3F;

    private final String id;
    private final Supplier<Item> template;

    NullTrimPattern(String id, Supplier<Item> template) {
        this.id = id;
        this.template = template;
    }

    public String id() {
        return id;
    }

    public static NullTrimPattern byId(String id) {
        for (NullTrimPattern pattern : values()) {
            if (pattern.id.equals(id)) {
                return pattern;
            }
        }
        return NONE;
    }

    /** The pattern this template unlocks, or NONE for anything that isn't one of the supported templates. */
    public static NullTrimPattern fromTemplate(ItemStack stack) {
        if (stack.isEmpty()) {
            return NONE;
        }
        for (NullTrimPattern pattern : values()) {
            if (pattern != NONE && pattern != GENERIC && stack.is(pattern.template.get())) {
                return pattern;
            }
        }
        return isOtherTrimTemplate(stack) ? GENERIC : NONE;
    }

    /**
     * A trim template this enum has no art for, usually from another mod. Minecraft has no tag for trim
     * templates, so this takes any smithing template whose id names a trim.
     */
    private static boolean isOtherTrimTemplate(ItemStack stack) {
        if (!(stack.getItem() instanceof SmithingTemplateItem) || stack.is(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)) {
            return false;
        }
        // Upgrade templates (Netherite, or modded ones such as AE2's) are smithing templates too; trims say so in their id.
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().contains("trim");
    }

    public static boolean isTemplate(ItemStack stack) {
        return fromTemplate(stack) != NONE;
    }
}
