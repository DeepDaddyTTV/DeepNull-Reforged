package dev.deepdaddyttv.deepnullreforged.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModRecipeSerializers;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * A recipe for the Null Workbench's Craft tab, read from data packs: one to four ingredients, each with a count and
 * each filling one slot, in any order.
 */
public record NullWorkbenchRecipe(List<CountedIngredient> ingredients, ItemStack resultTemplate)
        implements Recipe<NullWorkbenchRecipe.Input> {
    public static final int MAX_INGREDIENTS = 4;

    public static final MapCodec<NullWorkbenchRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            CountedIngredient.CODEC.listOf(1, MAX_INGREDIENTS).fieldOf("ingredients").forGetter(NullWorkbenchRecipe::ingredients),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(NullWorkbenchRecipe::resultTemplate)
    ).apply(i, NullWorkbenchRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, NullWorkbenchRecipe> STREAM_CODEC = StreamCodec.composite(
            CountedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_INGREDIENTS)), NullWorkbenchRecipe::ingredients,
            ItemStack.STREAM_CODEC, NullWorkbenchRecipe::resultTemplate,
            NullWorkbenchRecipe::new
    );

    public ItemStack result() {
        return resultTemplate.copy();
    }

    public Item resultItem() {
        return resultTemplate.getItem();
    }

    /** How many items the recipe takes in all. When several recipes fit the grid, the biggest one wins. */
    public int totalCount() {
        return ingredients.stream().mapToInt(CountedIngredient::count).sum();
    }

    /** The grid slot each ingredient is taken from, or null when the grid doesn't fit this recipe. */
    public int @Nullable [] assignSlots(Input input) {
        if (input.filledSlots() != ingredients.size()) {
            return null;
        }
        int[] slots = new int[ingredients.size()];
        Arrays.fill(slots, -1);
        return assign(input, 0, slots, new boolean[input.size()]) ? slots : null;
    }

    private boolean assign(Input input, int index, int[] slots, boolean[] used) {
        if (index == ingredients.size()) {
            return true;
        }
        for (int slot = 0; slot < input.size(); slot++) {
            if (used[slot] || !ingredients.get(index).matches(input.getItem(slot))) {
                continue;
            }
            used[slot] = true;
            slots[index] = slot;
            if (assign(input, index + 1, slots, used)) {
                return true;
            }
            used[slot] = false;
        }
        return false;
    }

    @Override
    public boolean matches(Input input, Level level) {
        return !DisabledItems.isDisabled(resultItem()) && assignSlots(input) != null;
    }

    @Override
    public ItemStack assemble(Input input, HolderLookup.Provider registries) {
        return result();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return resultTemplate;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= ingredients.size();
    }

    /** Keeps these recipes out of the vanilla recipe book, which has no Null Workbench tab. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.NULL_WORKBENCH.get();
    }

    @Override
    public RecipeType<NullWorkbenchRecipe> getType() {
        return ModRecipeSerializers.NULL_WORKBENCH_TYPE.get();
    }

    public record CountedIngredient(Ingredient ingredient, int count) {
        public static final Codec<CountedIngredient> CODEC = RecordCodecBuilder.create(i -> i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(CountedIngredient::ingredient),
                ExtraCodecs.intRange(1, Item.ABSOLUTE_MAX_STACK_SIZE).optionalFieldOf("count", 1).forGetter(CountedIngredient::count)
        ).apply(i, CountedIngredient::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, CountedIngredient> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, CountedIngredient::ingredient,
                ByteBufCodecs.VAR_INT, CountedIngredient::count,
                CountedIngredient::new
        );

        /** One stack of {@code count} for each item this accepts, for recipe viewers. */
        public List<ItemStack> stacks() {
            return Arrays.stream(ingredient.getItems()).map(stack -> stack.copyWithCount(count)).toList();
        }

        public boolean matches(ItemStack stack) {
            return stack.getCount() >= count && accepts(stack);
        }

        /** The right item, however many there are. A linked Ender card is never used up: its items could get lost. */
        public boolean accepts(ItemStack stack) {
            return !stack.isEmpty() && !EnderUpgradeItem.isLinkedCard(stack) && ingredient.test(stack);
        }
    }

    /** The Craft tab's input slots. */
    public record Input(List<ItemStack> stacks) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return stacks.get(index);
        }

        @Override
        public int size() {
            return stacks.size();
        }

        int filledSlots() {
            return (int) stacks.stream().filter(stack -> !stack.isEmpty()).count();
        }
    }
}
