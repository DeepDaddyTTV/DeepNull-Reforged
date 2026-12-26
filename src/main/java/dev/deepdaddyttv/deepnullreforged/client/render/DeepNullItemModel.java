package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.NullTrimPattern;
import dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class DeepNullItemModel implements ItemModel {
    private static final Identifier ENDER_FRAME_MODEL = model("deep_null_ender_frame_styled_display");
    private static final List<Identifier> MODEL_DEPENDENCIES = createModelDependencies();
    /** Colours by tint index, for the styled models and the trims. */
    static final List<ItemTintSource> TINTS = List.of(new StyleTintSource(0), new StyleTintSource(1), new StyleTintSource(2),
            new StyleTintSource(3), new StyleTintSource(4), new StyleTintSource(5), new StyleTintSource(6));

    private final ItemModel[] deepNullBases;
    private final ItemModel[] dampNullBases;
    private final Map<StyleGlassVariant, ItemModel> deepNullStyles;
    private final Map<StyleGlassVariant, ItemModel> dampNullStyles;
    private final Map<NullTrimPattern, ItemModel> trims;

    private DeepNullItemModel(
            ItemModel[] deepNullBases,
            ItemModel[] dampNullBases,
            Map<StyleGlassVariant, ItemModel> deepNullStyles,
            Map<StyleGlassVariant, ItemModel> dampNullStyles,
            Map<NullTrimPattern, ItemModel> trims
    ) {
        this.trims = trims;
        this.deepNullBases = deepNullBases;
        this.dampNullBases = dampNullBases;
        this.deepNullStyles = deepNullStyles;
        this.dampNullStyles = dampNullStyles;
    }

    @Override
    public void update(
            ItemStackRenderState output,
            ItemStack item,
            ItemModelResolver resolver,
            ItemDisplayContext displayContext,
            @Nullable ClientLevel level,
            @Nullable ItemOwner owner,
            int seed
    ) {
        output.appendModelIdentityElement(this);
        if (!(item.getItem() instanceof DeepNullItem deepNullItem)) {
            return;
        }

        boolean fluidOnly = deepNullItem instanceof DampNullItem;
        DeepNullInventory.StyleRenderData style = DeepNullInventory.readStyleRenderData(item, deepNullItem.tier(), fluidOnly);
        ItemModel base = selectBase(deepNullItem.tier(), fluidOnly, style);
        DeepNullSelectedItemModel selected = DeepNullSelectedItemModel.instance();

        // The trim is a second, slightly larger cube drawn over the frame ring.
        ItemModel trim = trims.get(style.trimPattern());
        if (displayContext == ItemDisplayContext.GUI) {
            base.update(output, item, resolver, displayContext, level, owner, seed);
        } else if (displayContext.firstPerson()) {
            base.update(output, item, resolver, displayContext, level, owner, seed);
            selected.update(output, item, resolver, displayContext, level, owner, seed);
            base.update(output, item, resolver, displayContext, level, owner, seed);
        } else {
            selected.update(output, item, resolver, displayContext, level, owner, seed);
            base.update(output, item, resolver, displayContext, level, owner, seed);
        }
        if (trim != null) {
            trim.update(output, item, resolver, displayContext, level, owner, seed);
        }
    }

    private ItemModel selectBase(
            DeepNullTier tier,
            boolean fluidOnly,
            DeepNullInventory.StyleRenderData style
    ) {
        if (!style.hasCustomStyle()) {
            return (fluidOnly ? dampNullBases : deepNullBases)[tier.ordinalId()];
        }
        Map<StyleGlassVariant, ItemModel> styles = fluidOnly ? dampNullStyles : deepNullStyles;
        return styles.getOrDefault(style.styleVariant(), styles.get(StyleGlassVariant.DEFAULT));
    }

    private static List<Identifier> createModelDependencies() {
        List<Identifier> models = new ArrayList<>();
        for (DeepNullTier tier : DeepNullTier.values()) {
            models.add(model("deep_null_base_" + tier.ordinalId()));
            models.add(model("damp_null_base_" + tier.ordinalId()));
        }
        models.add(model("deep_null_styled_display"));
        for (StyleGlassVariant variant : StyleGlassVariant.values()) {
            if (variant.deepNullOnly() && variant.available()) {
                models.add(deepNullStyleModel(variant));
            }
        }
        models.add(ENDER_FRAME_MODEL);
        models.add(model("damp_null_styled_display"));
        models.add(model("damp_null_fish_styled_display"));
        models.add(model("damp_null_fishing_rod_styled_display"));
        models.addAll(trimModels());
        return List.copyOf(models);
    }

    private static Identifier model(String name) {
        return DeepNullReforged.id("item/" + name);
    }

    private static Identifier deepNullStyleModel(StyleGlassVariant variant) {
        return model("deep_null_" + variant.id() + "_styled_display");
    }

    private static Identifier trimModel(NullTrimPattern pattern) {
        return model("null_trim_" + pattern.id());
    }

    static List<Identifier> trimModels() {
        return Arrays.stream(NullTrimPattern.values()).filter(pattern -> pattern != NullTrimPattern.NONE).map(DeepNullItemModel::trimModel).toList();
    }

    static Map<NullTrimPattern, ItemModel> bakeTrims(ItemModel.BakingContext context, Matrix4fc transformation) {
        Map<NullTrimPattern, ItemModel> trims = new EnumMap<>(NullTrimPattern.class);
        for (NullTrimPattern pattern : NullTrimPattern.values()) {
            if (pattern != NullTrimPattern.NONE) {
                trims.put(pattern, bakeModel(context, transformation, trimModel(pattern), TINTS));
            }
        }
        return trims;
    }

    static ItemModel bakeModel(ItemModel.BakingContext context, Matrix4fc transformation, Identifier identifier, List<ItemTintSource> tints) {
        return new CuboidItemModelWrapper.Unbaked(identifier, Optional.empty(), tints).bake(context, transformation);
    }

    private record StyleTintSource(int tintIndex) implements ItemTintSource {
        private static final MapCodec<StyleTintSource> MAP_CODEC = Codec.intRange(0, 2)
                .fieldOf("tint_index")
                .xmap(StyleTintSource::new, StyleTintSource::tintIndex);

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity) {
            DeepNullInventory.StyleRenderData style = DeepNullInventory.readStyleRenderData(stack);
            if (style == null) {
                return 0xFFFFFFFF;
            }
            int rgb = switch (tintIndex) {
                case 0 -> style.frameColor();
                case 1 -> style.glassColor();
                // AE2 Null terminal screen layers, in AE2's default (Fluix) cable colours.
                case 3 -> 0x1B2344;
                case 4 -> 0x895CA8;
                case 5 -> 0xD7BBEC;
                // TerraNull grass, flowers' leaves and ferns: the plains grass colour, as on a grass block item.
                case 6 -> 0x91BD59;
                default -> style.trimColor();
            };
            return 0xFF000000 | (rgb & 0xFFFFFF);
        }

        @Override
        public MapCodec<? extends ItemTintSource> type() {
            return MAP_CODEC;
        }
    }

    public record Unbaked() implements ItemModel.Unbaked {
        public static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(new Unbaked());

        @Override
        public MapCodec<Unbaked> type() {
            return MAP_CODEC;
        }

        @Override
        public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
            ItemModel[] deepNullBases = new ItemModel[DeepNullTier.values().length];
            ItemModel[] dampNullBases = new ItemModel[DeepNullTier.values().length];
            for (DeepNullTier tier : DeepNullTier.values()) {
                deepNullBases[tier.ordinalId()] = bakeModel(context, transformation, model("deep_null_base_" + tier.ordinalId()), List.of());
                dampNullBases[tier.ordinalId()] = bakeModel(context, transformation, model("damp_null_base_" + tier.ordinalId()), List.of());
            }

            List<ItemTintSource> tints = TINTS;
            Map<StyleGlassVariant, ItemModel> deepNullStyles = new EnumMap<>(StyleGlassVariant.class);
            deepNullStyles.put(StyleGlassVariant.DEFAULT, bakeModel(context, transformation, model("deep_null_styled_display"), tints));
            for (StyleGlassVariant variant : StyleGlassVariant.values()) {
                if (variant.deepNullOnly() && variant.available()) {
                    deepNullStyles.put(variant, bakeModel(context, transformation, deepNullStyleModel(variant), tints));
                }
            }

            deepNullStyles.computeIfPresent(StyleGlassVariant.ENDER, (variant, still) -> EnderGlassItemModel.bake(still,
                    bakeModel(context, transformation, ENDER_FRAME_MODEL, tints), ENDER_FRAME_MODEL, context, transformation));

            Map<StyleGlassVariant, ItemModel> dampNullStyles = new EnumMap<>(StyleGlassVariant.class);
            dampNullStyles.put(StyleGlassVariant.DEFAULT, bakeModel(context, transformation, model("damp_null_styled_display"), tints));
            dampNullStyles.put(StyleGlassVariant.FISH, bakeModel(context, transformation, model("damp_null_fish_styled_display"), tints));
            dampNullStyles.put(StyleGlassVariant.FISHING_ROD, bakeModel(context, transformation, model("damp_null_fishing_rod_styled_display"), tints));

            Map<NullTrimPattern, ItemModel> trims = bakeTrims(context, transformation);

            return new DeepNullItemModel(deepNullBases, dampNullBases, deepNullStyles, dampNullStyles, trims);
        }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
            MODEL_DEPENDENCIES.forEach(resolver::markDependency);
        }
    }
}
