package dev.deepdaddyttv.deepnullreforged.recipe;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModRecipeSerializers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;

/**
 * A shaped recipe that turns the Null in the grid into another one and keeps everything in it: contents, upgrades,
 * settings, style and name. It only matches one Null of the same kind (DeepNull or DampNull) whose tier isn't above the
 * result's, so a recipe that a data pack got wrong can't cut a Null's contents down.
 */
public class NullUpgradeRecipe extends ShapedRecipe {
    private final ItemStackTemplate resultTemplate;
    private final ShapedRecipePattern gridPattern;

    public static final MapCodec<NullUpgradeRecipe> MAP_CODEC = RecordCodecBuilder.<NullUpgradeRecipe>mapCodec(
            i -> i.group(
                    Recipe.CommonInfo.MAP_CODEC.forGetter(o -> o.commonInfo),
                    CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(o -> o.bookInfo),
                    ShapedRecipePattern.MAP_CODEC.forGetter(o -> o.gridPattern),
                    ItemStackTemplate.CODEC.fieldOf("result").forGetter(o -> o.resultTemplate)
            ).apply(i, NullUpgradeRecipe::new)
    ).validate(recipe -> recipe.resultTemplate.item().value() instanceof DeepNullItem && recipe.resultTemplate.count() == 1
            ? DataResult.success(recipe)
            : DataResult.error(() -> "The result of a null_upgrade recipe must be one DeepNull or DampNull"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NullUpgradeRecipe> STREAM_CODEC = StreamCodec.composite(
            Recipe.CommonInfo.STREAM_CODEC, o -> o.commonInfo,
            CraftingRecipe.CraftingBookInfo.STREAM_CODEC, o -> o.bookInfo,
            ShapedRecipePattern.STREAM_CODEC, o -> o.gridPattern,
            ItemStackTemplate.STREAM_CODEC, o -> o.resultTemplate,
            NullUpgradeRecipe::new
    );

    public NullUpgradeRecipe(Recipe.CommonInfo commonInfo, CraftingRecipe.CraftingBookInfo bookInfo,
                             ShapedRecipePattern pattern, ItemStackTemplate result) {
        super(commonInfo, bookInfo, pattern, result);
        this.resultTemplate = result;
        this.gridPattern = pattern;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return super.matches(input, level) && !findSource(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack source = findSource(input);
        return source.isEmpty() ? ItemStack.EMPTY : upgrade(source, resultTemplate);
    }

    private ItemStack findSource(CraftingInput input) {
        ItemStack source = ItemStack.EMPTY;
        for (ItemStack stack : input.items()) {
            if (stack.getItem() instanceof DeepNullItem) {
                if (!source.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                source = stack;
            }
        }
        return canUpgrade(source, resultTemplate.item().value()) ? source : ItemStack.EMPTY;
    }

    /** Whether everything in {@code source} fits in {@code result}: the same kind of Null, and not a lower tier. */
    public static boolean canUpgrade(ItemStack source, Item result) {
        return source.getItem() instanceof DeepNullItem from
                && result instanceof DeepNullItem to
                && from instanceof DampNullItem == to instanceof DampNullItem
                && from.tier().ordinalId() <= to.tier().ordinalId();
    }

    /** One {@code result}, with everything {@code source} had plus the components the recipe adds. */
    public static ItemStack upgrade(ItemStack source, ItemStackTemplate result) {
        ItemStack upgraded = source.transmuteCopy(result.item().value(), 1);
        upgraded.applyComponents(result.components());
        return upgraded;
    }

    @Override
    @SuppressWarnings("unchecked")
    public RecipeSerializer<ShapedRecipe> getSerializer() {
        return (RecipeSerializer<ShapedRecipe>) (RecipeSerializer<?>) ModRecipeSerializers.NULL_UPGRADE.get();
    }
}
