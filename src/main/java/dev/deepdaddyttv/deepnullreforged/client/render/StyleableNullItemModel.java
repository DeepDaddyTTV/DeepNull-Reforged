package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.NullTrimPattern;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;

/** Draws an add-on's {@link dev.deepdaddyttv.deepnullreforged.api.StyleableNull} with its colours and trim. */
public final class StyleableNullItemModel implements ItemModel {
    private final ItemModel normal;
    private final ItemModel styled;
    private final Map<NullTrimPattern, ItemModel> trims;

    private StyleableNullItemModel(ItemModel normal, ItemModel styled, Map<NullTrimPattern, ItemModel> trims) {
        this.normal = normal;
        this.styled = styled;
        this.trims = trims;
    }

    @Override
    public void update(ItemStackRenderState output, ItemStack item, ItemModelResolver resolver, ItemDisplayContext displayContext,
                       @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        output.appendModelIdentityElement(this);
        DeepNullInventory.StyleRenderData style = DeepNullInventory.readStyleRenderData(item);
        (style != null && style.hasColorOverrides() ? styled : normal).update(output, item, resolver, displayContext, level, owner, seed);
        ItemModel trim = style == null ? null : trims.get(style.trimPattern());
        if (trim != null) {
            trim.update(output, item, resolver, displayContext, level, owner, seed);
        }
    }

    /**
     * @param model  the normal look
     * @param styled the look once coloured: tint index 0 is the frame, 1 the greyscale glass
     */
    public record Unbaked(Identifier model, Identifier styled) implements ItemModel.Unbaked {
        public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("model").forGetter(Unbaked::model),
                Identifier.CODEC.fieldOf("styled").forGetter(Unbaked::styled)
        ).apply(instance, Unbaked::new));

        @Override
        public MapCodec<Unbaked> type() {
            return MAP_CODEC;
        }

        @Override
        public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
            return new StyleableNullItemModel(DeepNullItemModel.bakeModel(context, transformation, model, List.of()),
                    DeepNullItemModel.bakeModel(context, transformation, styled, DeepNullItemModel.TINTS),
                    DeepNullItemModel.bakeTrims(context, transformation));
        }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
            resolver.markDependency(model);
            resolver.markDependency(styled);
            DeepNullItemModel.trimModels().forEach(resolver::markDependency);
        }
    }
}
