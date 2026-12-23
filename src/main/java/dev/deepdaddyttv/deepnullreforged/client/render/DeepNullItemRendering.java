package dev.deepdaddyttv.deepnullreforged.client.render;

import com.mojang.serialization.MapCodec;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.resources.Identifier;
import net.minecraft.core.Registry;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class DeepNullItemRendering {
    private static boolean initialized;

    private DeepNullItemRendering() {
    }

    public static void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;

        registerItemModel(DeepNullReforged.id("selected_item"), DeepNullSelectedItemModel.Unbaked.MAP_CODEC);
        registerItemModel(DeepNullReforged.id("deep_null"), DeepNullItemModel.Unbaked.MAP_CODEC);
        registerItemModel(DeepNullReforged.id("styleable_null"), StyleableNullItemModel.Unbaked.MAP_CODEC);
        registerItemTint(DeepNullReforged.id("deep_null_frame"), FrameTintSource.MAP_CODEC);
        registerItemTint(DeepNullReforged.id("deep_null_glass"), GlassTintSource.MAP_CODEC);
    }

    // Minecraft 26.4 keeps item model and tint source types in client registries; Fabric delays freezing them.
    private static void registerItemModel(Identifier id, MapCodec<? extends ItemModel.Unbaked> codec) {
        Registry.register(BuiltInClientRegistries.ITEM_MODEL_TYPE, id, codec);
    }

    private static void registerItemTint(Identifier id, MapCodec<? extends ItemTintSource> codec) {
        Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, id, codec);
    }

    private static int resolveTint(ItemStack stack, boolean frame) {
        if (!(stack.getItem() instanceof DeepNullItem deepNullItem)) {
            return 0xFFFFFFFF;
        }

        DeepNullInventory.StyleRenderData style = DeepNullInventory.readStyleRenderData(
                stack,
                deepNullItem.tier(),
                stack.getItem() instanceof DampNullItem
        );
        if (!style.hasCustomStyle()) {
            return 0xFFFFFFFF;
        }

        int rgb = frame ? style.frameColor() : style.glassColor();
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    public record FrameTintSource() implements ItemTintSource {
        public static final MapCodec<FrameTintSource> MAP_CODEC = MapCodec.unit(new FrameTintSource());

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity) {
            return resolveTint(stack, true);
        }

        @Override
        public MapCodec<FrameTintSource> type() {
            return MAP_CODEC;
        }
    }

    public record GlassTintSource() implements ItemTintSource {
        public static final MapCodec<GlassTintSource> MAP_CODEC = MapCodec.unit(new GlassTintSource());

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity) {
            return resolveTint(stack, false);
        }

        @Override
        public MapCodec<GlassTintSource> type() {
            return MAP_CODEC;
        }
    }
}
