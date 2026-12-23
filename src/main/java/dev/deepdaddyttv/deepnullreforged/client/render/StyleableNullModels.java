package dev.deepdaddyttv.deepnullreforged.client.render;

import dev.deepdaddyttv.deepnullreforged.api.StyleableNull;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.NullTrimPattern;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Draws add-ons' {@link StyleableNull} items with their colours and trim. The item's own model is the normal look; the one
 * named like it with "_styled" at the end is used once it has colours.
 */
public final class StyleableNullModels {
    private StyleableNullModels() {
    }

    public static Item[] items() {
        return BuiltInRegistries.ITEM.stream().filter(StyleableNull.class::isInstance).toArray(Item[]::new);
    }

    private static ModelResourceLocation styledModel(Item item) {
        return ModelResourceLocation.standalone(BuiltInRegistries.ITEM.getKey(item).withPath(path -> "item/" + path + "_styled"));
    }

    static void registerAdditional(ModelEvent.RegisterAdditional event) {
        for (Item item : items()) {
            event.register(styledModel(item));
        }
    }

    public static void wrap(ModelEvent.ModifyBakingResult event) {
        Map<ModelResourceLocation, BakedModel> models = event.getModels();
        BakedModel missing = models.get(net.minecraft.client.resources.model.ModelBakery.MISSING_MODEL_VARIANT);
        Map<NullTrimPattern, BakedModel> trims = new EnumMap<>(NullTrimPattern.class);
        for (NullTrimPattern pattern : NullTrimPattern.values()) {
            BakedModel trim = pattern == NullTrimPattern.NONE ? null : models.get(DeepNullItemRendering.trimModelLocation(pattern));
            if (trim != null && trim != missing) {
                trims.put(pattern, trim);
            }
        }
        for (Item item : items()) {
            BakedModel styled = models.get(styledModel(item));
            models.computeIfPresent(ModelResourceLocation.inventory(BuiltInRegistries.ITEM.getKey(item)),
                    (location, normal) -> new Styled(normal, styled == null || styled == missing ? normal : styled, trims));
        }
    }

    /** Placed in hand, slot or world by the normal model's display settings, whichever look it shows. */
    private static final class Styled extends BakedModelWrapper<BakedModel> {
        private final BakedModel styled;
        private final Map<NullTrimPattern, BakedModel> trims;

        private Styled(BakedModel normal, BakedModel styled, Map<NullTrimPattern, BakedModel> trims) {
            super(normal);
            this.styled = styled;
            this.trims = trims;
        }

        @Override
        public BakedModel applyTransform(net.minecraft.world.item.ItemDisplayContext context, com.mojang.blaze3d.vertex.PoseStack poseStack, boolean leftHand) {
            // The wrapped model would answer with itself, which has no colours or trim.
            originalModel.applyTransform(context, poseStack, leftHand);
            return this;
        }

        @Override
        public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
            DeepNullInventory.StyleRenderData style = DeepNullInventory.readStyleRenderData(stack);
            BakedModel look = style != null && style.hasColorOverrides() ? styled : originalModel;
            @Nullable BakedModel trim = style == null ? null : trims.get(style.trimPattern());
            List<BakedModel> passes = look.getRenderPasses(stack, fabulous);
            if (trim == null) {
                return passes;
            }
            List<BakedModel> withTrim = new java.util.ArrayList<>(passes);
            withTrim.addAll(trim.getRenderPasses(stack, fabulous));
            return withTrim;
        }
    }
}
