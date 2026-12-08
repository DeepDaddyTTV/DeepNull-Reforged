package dev.deepdaddyttv.deepnullreforged.registry;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.recipe.DampNullUpgradeRecipe;
import dev.deepdaddyttv.deepnullreforged.recipe.DeepNullUpgradeRecipe;
import dev.deepdaddyttv.deepnullreforged.recipe.SynchronizerClearRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleRecipeSerializer;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

public final class ModRecipeSerializers {
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, DeepNullReforged.MODID);

    public static final RegistryObject<RecipeSerializer<DeepNullUpgradeRecipe>> DEEP_NULL_UPGRADE = RECIPE_SERIALIZERS.register(
            "deepnull_upgrade",
            () -> new SimpleRecipeSerializer<>(DeepNullUpgradeRecipe::new)
    );

    public static final RegistryObject<RecipeSerializer<DampNullUpgradeRecipe>> DAMP_NULL_UPGRADE = RECIPE_SERIALIZERS.register(
            "dampnull_upgrade",
            () -> new SimpleRecipeSerializer<>(DampNullUpgradeRecipe::new)
    );

    public static final RegistryObject<RecipeSerializer<SynchronizerClearRecipe>> SYNCHRONIZER_CLEAR = RECIPE_SERIALIZERS.register(
            "synchronizer_clear",
            () -> new SimpleRecipeSerializer<>(SynchronizerClearRecipe::new)
    );

    private ModRecipeSerializers() {
    }
}
