package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullStyle;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.object.builder.v1.client.model.FabricModelPredicateProviderRegistry;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Item models for styled Nulls: a predicate picks the styled model, and tints colour its frame and glass. */
public final class DeepNullStyleClient {
    private DeepNullStyleClient() {
    }

    public static void register() {
        Item[] nulls = new Item[ModContent.DEEP_NULLS.length + ModContent.DAMP_NULLS.length];
        for (int i = 0; i < ModContent.DEEP_NULLS.length; i++) nulls[i] = ModContent.DEEP_NULLS[i].get();
        for (int i = 0; i < ModContent.DAMP_NULLS.length; i++) nulls[ModContent.DEEP_NULLS.length + i] = ModContent.DAMP_NULLS[i].get();
        for (Item item : nulls) {
            FabricModelPredicateProviderRegistry.register(item, DeepNullReforged.id("style"),
                    (stack, level, entity) -> DeepNullStyle.modelValue(stack));
        }
        ColorProviderRegistry.ITEM.register(DeepNullStyleClient::tint, nulls);
    }

    private static int tint(ItemStack stack, int tintIndex) {
        if (!DeepNullStyle.hasCustomStyle(stack)) return 0xFFFFFF;
        return tintIndex == 0 ? DeepNullStyle.frameColor(stack) : tintIndex == 1 ? DeepNullStyle.glassColor(stack) : 0xFFFFFF;
    }
}
