package dev.deepdaddyttv.deepnullreforged.inventory;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.function.Supplier;

/**
 * A trim drawn over a Null's frame ring. Each pattern is unlocked by putting its vanilla smithing template in the
 * Workbench Style tab's Template slot. The template is kept in the Null and handed back on Reset.
 */
public enum NullTrimPattern {
    NONE("none", () -> Items.AIR),
    SENTRY("sentry", () -> Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE),
    RIB("rib", () -> Items.RIB_ARMOR_TRIM_SMITHING_TEMPLATE),
    COAST("coast", () -> Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE),
    BOLT("bolt", () -> Items.BOLT_ARMOR_TRIM_SMITHING_TEMPLATE),
    SILENCE("silence", () -> Items.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE);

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
            if (pattern != NONE && stack.is(pattern.template.get())) {
                return pattern;
            }
        }
        return NONE;
    }

    public static boolean isTemplate(ItemStack stack) {
        return fromTemplate(stack) != NONE;
    }
}
