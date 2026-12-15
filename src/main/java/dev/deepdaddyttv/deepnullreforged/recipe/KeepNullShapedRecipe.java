package dev.deepdaddyttv.deepnullreforged.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModRecipeSerializers;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

/**
 * A shaped recipe that hands every Null in the grid back, untouched, like a bucket in a cake
 * recipe. The Null's contents and upgrades stay with it, so nothing is lost by crafting.
 */
public class KeepNullShapedRecipe extends ShapedRecipe {
    private final String recipeGroup;
    private final CraftingBookCategory recipeCategory;
    private final ShapedRecipePattern recipePattern;
    private final ItemStack recipeResult;
    private final boolean recipeShowNotification;

    public static final MapCodec<KeepNullShapedRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    Codec.STRING.optionalFieldOf("group", "").forGetter(o -> o.recipeGroup),
                    CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(o -> o.recipeCategory),
                    ShapedRecipePattern.MAP_CODEC.forGetter(o -> o.recipePattern),
                    ItemStack.STRICT_CODEC.fieldOf("result").forGetter(o -> o.recipeResult),
                    Codec.BOOL.optionalFieldOf("show_notification", true).forGetter(o -> o.recipeShowNotification)
            ).apply(i, KeepNullShapedRecipe::new)
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, KeepNullShapedRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, o -> o.recipeGroup,
            CraftingBookCategory.STREAM_CODEC, o -> o.recipeCategory,
            ShapedRecipePattern.STREAM_CODEC, o -> o.recipePattern,
            ItemStack.STREAM_CODEC, o -> o.recipeResult,
            ByteBufCodecs.BOOL, o -> o.recipeShowNotification,
            KeepNullShapedRecipe::new
    );

    public KeepNullShapedRecipe(String group, CraftingBookCategory category, ShapedRecipePattern pattern, ItemStack result,
                                boolean showNotification) {
        super(group, category, pattern, result, showNotification);
        this.recipeGroup = group;
        this.recipeCategory = category;
        this.recipePattern = pattern;
        this.recipeResult = result;
        this.recipeShowNotification = showNotification;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(input);
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.getItem() instanceof DeepNullItem) {
                remaining.set(slot, stack.copyWithCount(1));
            }
        }
        return remaining;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.KEEP_NULL_SHAPED.get();
    }
}
