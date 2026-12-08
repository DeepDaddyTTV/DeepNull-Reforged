package dev.deepdaddyttv.deepnullreforged.recipe;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The Null Workbench's Craft tab recipes: Nulls and panels from raw materials, and DampNulls from DeepNulls. */
public final class NullWorkbenchRecipes {
    private static final Item[] TIER_ITEMS = {
            Items.REDSTONE, Items.LAPIS_LAZULI, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.EMERALD
    };
    private static final Item[] TIER_DYES = {
            Items.RED_DYE, Items.BLUE_DYE, Items.WHITE_DYE, Items.YELLOW_DYE, Items.CYAN_DYE, Items.GREEN_DYE
    };
    private static List<CraftRecipe> recipes;

    private NullWorkbenchRecipes() {
    }

    public static List<CraftRecipe> all() {
        if (recipes == null) recipes = buildRecipes();
        return recipes;
    }

    private static List<CraftRecipe> buildRecipes() {
        List<CraftRecipe> list = new ArrayList<CraftRecipe>();
        for (DeepNullTier tier : DeepNullTier.values()) {
            if (tier.creative()) continue;
            Item tierItem = TIER_ITEMS[tier.id()];
            Item dye = TIER_DYES[tier.id()];
            list.add(new CraftRecipe(Arrays.asList(
                    new IngredientCount(new ItemStack(tierItem, 16)),
                    new IngredientCount(new ItemStack(Items.COAL_BLOCK, 10)),
                    new IngredientCount(new ItemStack(Items.GLASS)),
                    new IngredientCount(new ItemStack(dye))
            ), new ItemStack(ModContent.DEEP_NULLS[tier.id()].get())));
            list.add(new CraftRecipe(Arrays.asList(
                    new IngredientCount(new ItemStack(tierItem, 16)),
                    new IngredientCount(new ItemStack(Items.COAL_BLOCK, 10)),
                    new IngredientCount(new ItemStack(Items.GLASS_PANE)),
                    new IngredientCount(new ItemStack(dye))
            ), new ItemStack(ModContent.PANELS[tier.id()].get(), 5)));
            list.add(new CraftRecipe(Arrays.asList(
                    new IngredientCount(new ItemStack(ModContent.DEEP_NULLS[tier.id()].get())),
                    new IngredientCount(new ItemStack(ModContent.UPGRADES.get("fluid_upgrade").get()))
            ), new ItemStack(ModContent.DAMP_NULLS[tier.id()].get())));
        }
        return Collections.unmodifiableList(list);
    }

    public static final class IngredientCount {
        private final ItemStack stack;

        public IngredientCount(ItemStack stack) {
            this.stack = stack;
        }

        public ItemStack stack() {
            return stack;
        }

        public boolean matches(ItemStack other) {
            return !other.isEmpty() && other.getItem() == stack.getItem() && other.getCount() >= stack.getCount();
        }
    }

    public static final class CraftRecipe {
        private final List<IngredientCount> ingredients;
        private final ItemStack result;

        public CraftRecipe(List<IngredientCount> ingredients, ItemStack result) {
            this.ingredients = Collections.unmodifiableList(new ArrayList<IngredientCount>(ingredients));
            this.result = result;
        }

        public List<IngredientCount> ingredients() {
            return ingredients;
        }

        public ItemStack result() {
            return result;
        }
    }
}
