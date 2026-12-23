package dev.deepdaddyttv.deepnullreforged.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModRecipeSerializers;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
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
    private final String recipeGroup;
    private final CraftingBookCategory recipeCategory;
    private final ShapedRecipePattern recipePattern;
    private final ItemStack recipeResult;
    private final boolean recipeShowNotification;

    public static final MapCodec<NullUpgradeRecipe> MAP_CODEC = RecordCodecBuilder.<NullUpgradeRecipe>mapCodec(
            i -> i.group(
                    Codec.STRING.optionalFieldOf("group", "").forGetter(o -> o.recipeGroup),
                    CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(o -> o.recipeCategory),
                    ShapedRecipePattern.MAP_CODEC.forGetter(o -> o.recipePattern),
                    ItemStack.STRICT_CODEC.fieldOf("result").forGetter(o -> o.recipeResult),
                    Codec.BOOL.optionalFieldOf("show_notification", true).forGetter(o -> o.recipeShowNotification)
            ).apply(i, NullUpgradeRecipe::new)
    ).validate(recipe -> recipe.recipeResult.getItem() instanceof DeepNullItem && recipe.recipeResult.getCount() == 1
            ? DataResult.success(recipe)
            : DataResult.error(() -> "The result of a null_upgrade recipe must be one DeepNull or DampNull"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NullUpgradeRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, o -> o.recipeGroup,
            CraftingBookCategory.STREAM_CODEC, o -> o.recipeCategory,
            ShapedRecipePattern.STREAM_CODEC, o -> o.recipePattern,
            ItemStack.STREAM_CODEC, o -> o.recipeResult,
            ByteBufCodecs.BOOL, o -> o.recipeShowNotification,
            NullUpgradeRecipe::new
    );

    public NullUpgradeRecipe(String group, CraftingBookCategory category, ShapedRecipePattern pattern, ItemStack result,
                                boolean showNotification) {
        super(group, category, pattern, result, showNotification);
        this.recipeGroup = group;
        this.recipeCategory = category;
        this.recipePattern = pattern;
        this.recipeResult = result;
        this.recipeShowNotification = showNotification;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return super.matches(input, level) && !findSource(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack source = findSource(input);
        return source.isEmpty() ? ItemStack.EMPTY : upgrade(source, recipeResult);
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
        return canUpgrade(source, recipeResult.getItem()) ? source : ItemStack.EMPTY;
    }

    /** Whether everything in {@code source} fits in {@code result}: the same kind of Null, and not a lower tier. */
    public static boolean canUpgrade(ItemStack source, Item result) {
        return source.getItem() instanceof DeepNullItem from
                && result instanceof DeepNullItem to
                && from instanceof DampNullItem == to instanceof DampNullItem
                && from.tier().ordinalId() <= to.tier().ordinalId();
    }

    /** One {@code result}, with everything {@code source} had plus the components the recipe adds. */
    public static ItemStack upgrade(ItemStack source, ItemStack result) {
        ItemStack upgraded = source.transmuteCopy(result.getItem(), 1);
        upgraded.applyComponents(result.getComponentsPatch());
        return upgraded;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.NULL_UPGRADE.get();
    }
}
