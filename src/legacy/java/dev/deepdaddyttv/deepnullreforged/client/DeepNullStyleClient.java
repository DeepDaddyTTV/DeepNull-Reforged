package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullStyle;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraft.client.renderer.color.ItemColors;
import net.minecraft.item.Item;
import net.minecraft.item.ItemModelsProperties;
import net.minecraft.item.ItemStack;

/** Item models for styled Nulls: a predicate picks the styled model, and tints colour its frame and glass. */
public final class DeepNullStyleClient {
    private DeepNullStyleClient() {
    }

    private static Item[] nulls() {
        Item[] nulls = new Item[ModContent.DEEP_NULLS.length + ModContent.DAMP_NULLS.length];
        for (int i = 0; i < ModContent.DEEP_NULLS.length; i++) nulls[i] = ModContent.DEEP_NULLS[i].get();
        for (int i = 0; i < ModContent.DAMP_NULLS.length; i++) nulls[ModContent.DEEP_NULLS.length + i] = ModContent.DAMP_NULLS[i].get();
        return nulls;
    }

    public static void registerModelProperties() {
        for (Item item : nulls()) {
            ItemModelsProperties.register(item, DeepNullReforged.id("style"),
                    (stack, level, entity) -> DeepNullStyle.modelValue(stack));
        }
    }

    public static void registerColors(ItemColors colors) {
        colors.register(DeepNullStyleClient::tint, nulls());
    }

    private static int tint(ItemStack stack, int tintIndex) {
        if (!DeepNullStyle.hasCustomStyle(stack)) return 0xFFFFFF;
        return tintIndex == 0 ? DeepNullStyle.frameColor(stack) : tintIndex == 1 ? DeepNullStyle.glassColor(stack) : 0xFFFFFF;
    }
}
