package dev.deepdaddyttv.deepnullreforged.client.render;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.api.StyleableNull;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.NullTrimPattern;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Draws add-on {@link StyleableNull}s with their colours and trim. The item's own model is wrapped once baked, so an
 * add-on only supplies a second model with {@code _styled} at the end of its name.
 */
public final class StyleableNullRendering {
    private StyleableNullRendering() {
    }

    public static void initialize() {
        ModelLoadingPlugin.register(context -> {
            // Runs at every resource load, by when all mods have registered their items.
            Map<ModelResourceLocation, ResourceLocation> styledModels = new HashMap<>();
            for (Item item : BuiltInRegistries.ITEM) {
                if (item instanceof StyleableNull) {
                    ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
                    ResourceLocation styled = id.withPath("item/" + id.getPath() + "_styled");
                    styledModels.put(ModelResourceLocation.inventory(id), styled);
                    if (Minecraft.getInstance().getResourceManager().getResource(styled.withPath(path -> "models/" + path + ".json")).isPresent()) {
                        context.addModels(styled);
                    }
                }
            }
            context.modifyModelAfterBake().register((model, bake) -> {
                ResourceLocation styled = bake.topLevelId() == null ? null : styledModels.get(bake.topLevelId());
                return model == null || styled == null ? model : new StyleableModel(model, styled);
            });
        });
        // Other mods may register their items after this mod's client setup.
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            for (Item item : BuiltInRegistries.ITEM) {
                if (item instanceof StyleableNull) {
                    ColorProviderRegistry.ITEM.register(StyleableNullRendering::color, item);
                }
            }
        });
    }

    private static int color(ItemStack stack, int tintIndex) {
        DeepNullInventory.StyleRenderData style = DeepNullInventory.readStyleRenderData(stack);
        // An uncoloured item keeps its own model's look, also when that model has tint indexes.
        if (style == null || tintIndex < 2 && !style.hasColorOverrides()) {
            return -1;
        }
        return switch (tintIndex) {
            case 0 -> 0xFF000000 | style.frameColor();
            case 1 -> 0xFF000000 | style.glassColor();
            case 2 -> 0xFF000000 | style.trimColor();
            default -> -1;
        };
    }

    /** The item's own model, which hands out the styled or trimmed look for a stack that has one. */
    private static final class StyleableModel extends ForwardingBakedModel {
        private final ItemOverrides overrides;

        private StyleableModel(BakedModel model, ResourceLocation styledId) {
            wrapped = model;
            overrides = new StyleOverrides(model, styledId);
        }

        @Override
        public ItemOverrides getOverrides() {
            return overrides;
        }
    }

    private static final class StyleOverrides extends ItemOverrides {
        private final BakedModel normal;
        private final ResourceLocation styledId;
        private final Map<Look, BakedModel> looks = new HashMap<>();

        private StyleOverrides(BakedModel normal, ResourceLocation styledId) {
            super(null, null, List.of());
            this.normal = normal;
            this.styledId = styledId;
        }

        @Override
        public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
            BakedModel own = normal.getOverrides().resolve(normal, stack, level, entity, seed);
            BakedModel plain = own == null ? normal : own;
            DeepNullInventory.StyleRenderData style = DeepNullInventory.readStyleRenderData(stack);
            if (style == null) {
                return plain;
            }
            boolean coloured = style.hasColorOverrides();
            NullTrimPattern trim = style.trimPattern();
            return coloured || trim != NullTrimPattern.NONE
                    ? looks.computeIfAbsent(new Look(plain, coloured, trim), this::build) : plain;
        }

        private BakedModel build(Look look) {
            BakedModel styled = look.coloured() ? model(styledId) : null;
            BakedModel trim = look.trim() == NullTrimPattern.NONE ? null : model(DeepNullReforged.id("item/null_trim_" + look.trim().id()));
            return new StyledModel(styled == null ? look.plain() : styled, trim, look.plain().getTransforms());
        }

        private static @Nullable BakedModel model(ResourceLocation id) {
            var models = Minecraft.getInstance().getModelManager();
            BakedModel model = models.getModel(id);
            return model == models.getMissingModel() ? null : model;
        }
    }

    private record Look(BakedModel plain, boolean coloured, NullTrimPattern trim) {
    }

    /** A look with the trim, a slightly larger cube, drawn over it. */
    private static final class StyledModel extends ForwardingBakedModel {
        private final @Nullable BakedModel trim;
        private final ItemTransforms transforms;

        private StyledModel(BakedModel look, @Nullable BakedModel trim, ItemTransforms transforms) {
            wrapped = look;
            this.trim = trim;
            this.transforms = transforms;
        }

        @Override
        public ItemTransforms getTransforms() {
            return transforms;
        }

        @Override
        public ItemOverrides getOverrides() {
            return ItemOverrides.EMPTY;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            List<BakedQuad> quads = super.getQuads(state, side, random);
            if (trim == null) {
                return quads;
            }
            List<BakedQuad> all = new ArrayList<>(quads);
            all.addAll(trim.getQuads(state, side, random));
            return all;
        }

        @Override
        public boolean isVanillaAdapter() {
            return super.isVanillaAdapter() && (trim == null || trim.isVanillaAdapter());
        }

        @Override
        public void emitItemQuads(ItemStack stack, Supplier<RandomSource> randomSupplier, RenderContext context) {
            super.emitItemQuads(stack, randomSupplier, context);
            if (trim != null) {
                trim.emitItemQuads(stack, randomSupplier, context);
            }
        }
    }
}
