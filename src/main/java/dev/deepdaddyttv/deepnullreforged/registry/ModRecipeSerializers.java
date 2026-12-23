package dev.deepdaddyttv.deepnullreforged.registry;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.recipe.KeepNullShapedRecipe;
import dev.deepdaddyttv.deepnullreforged.recipe.NullUpgradeRecipe;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipe;
import dev.deepdaddyttv.deepnullreforged.recipe.SynchronizerClearRecipe;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import dev.deepdaddyttv.deepnullreforged.compat.registries.DeferredHolder;
import dev.deepdaddyttv.deepnullreforged.compat.registries.DeferredRegister;

public final class ModRecipeSerializers {
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, DeepNullReforged.MODID);
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, DeepNullReforged.MODID);

    private static <T extends Recipe<?>> RecipeSerializer<T> unitSerializer(T recipe) {
        return new RecipeSerializer<>(MapCodec.unit(recipe), StreamCodec.unit(recipe));
    }

    /** A shaped recipe that keeps the Null's contents, used for the tier upgrades. */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<NullUpgradeRecipe>> NULL_UPGRADE = RECIPE_SERIALIZERS.register(
            "null_upgrade",
            () -> new RecipeSerializer<>(NullUpgradeRecipe.MAP_CODEC, NullUpgradeRecipe.STREAM_CODEC)
    );

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<NullWorkbenchRecipe>> NULL_WORKBENCH = RECIPE_SERIALIZERS.register(
            "null_workbench",
            () -> new RecipeSerializer<>(NullWorkbenchRecipe.MAP_CODEC, NullWorkbenchRecipe.STREAM_CODEC)
    );

    public static final DeferredHolder<RecipeType<?>, RecipeType<NullWorkbenchRecipe>> NULL_WORKBENCH_TYPE = RECIPE_TYPES.register(
            "null_workbench",
            () -> new RecipeType<>() {
                @Override
                public String toString() {
                    return DeepNullReforged.MODID + ":null_workbench";
                }
            }
    );

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SynchronizerClearRecipe>> SYNCHRONIZER_CLEAR = RECIPE_SERIALIZERS.register(
            "synchronizer_clear",
            () -> unitSerializer(SynchronizerClearRecipe.INSTANCE)
    );

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<KeepNullShapedRecipe>> KEEP_NULL_SHAPED = RECIPE_SERIALIZERS.register(
            "keep_null_shaped",
            () -> new RecipeSerializer<>(KeepNullShapedRecipe.MAP_CODEC, KeepNullShapedRecipe.STREAM_CODEC)
    );

    private ModRecipeSerializers() {
    }

    public static void register() {
        RECIPE_SERIALIZERS.register();
        RECIPE_TYPES.register();
        // Clients aren't sent recipes by default, and JEI only asks for vanilla's kinds. Recipe viewers need these too.
        RecipeSynchronization.synchronizeRecipeSerializer(NULL_WORKBENCH.get());
        RecipeSynchronization.synchronizeRecipeSerializer(NULL_UPGRADE.get());
        RecipeSynchronization.synchronizeRecipeSerializer(KEEP_NULL_SHAPED.get());
    }
}
