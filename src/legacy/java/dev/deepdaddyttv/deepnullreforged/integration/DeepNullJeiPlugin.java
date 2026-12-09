package dev.deepdaddyttv.deepnullreforged.integration;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.client.DampNullScreen;
import dev.deepdaddyttv.deepnullreforged.client.DeepNullScreen;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaRecipeCategoryUid;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.renderer.Rectangle2d;
import net.minecraft.inventory.container.PlayerContainer;
import net.minecraft.inventory.container.WorkbenchContainer;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.crafting.ICraftingRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.item.crafting.ShapedRecipe;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

@JeiPlugin
public class DeepNullJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return DeepNullReforged.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new NullWorkbenchRecipeCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(NullWorkbenchRecipes.all(), NullWorkbenchRecipeCategory.UID);
        registration.addRecipes(displayRecipes(), VanillaRecipeCategoryUid.CRAFTING);

        List<ItemStack> deepNulls = new ArrayList<ItemStack>();
        List<ItemStack> dampNulls = new ArrayList<ItemStack>();
        for (int i = 0; i < 7; i++) {
            deepNulls.add(new ItemStack(ModContent.DEEP_NULLS[i].get()));
            dampNulls.add(new ItemStack(ModContent.DAMP_NULLS[i].get()));
        }
        registration.addIngredientInfo(deepNulls, VanillaTypes.ITEM, new TranslationTextComponent("jei.deepnullreforged.desc"));
        // One page per tier with its slots and stack size (main line).
        for (int i = 0; i < 6; i++) {
            registration.addIngredientInfo(new ItemStack(ModContent.DEEP_NULLS[i].get()), VanillaTypes.ITEM,
                    new TranslationTextComponent("jei.deepnullreforged.desc" + i));
        }
        registration.addIngredientInfo(dampNulls, VanillaTypes.ITEM, new TranslationTextComponent("dn.fluid_empty_hint.desc"));
        registration.addIngredientInfo(new ItemStack(ModContent.DEEP_NULL_DOCK_ITEM.get()), VanillaTypes.ITEM,
                new TranslationTextComponent("jei.deepnull_dock.desc"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModContent.NULL_WORKBENCH_ITEM.get()), NullWorkbenchRecipeCategory.UID);
        // Carried Nulls feed crafting grids through the transfer button (main line).
        if (DeepNullConfig.enableJeiCraftingTransfer()) {
            for (int i = 0; i < 6; i++) {
                registration.addRecipeCatalyst(new ItemStack(ModContent.DEEP_NULLS[i].get()), VanillaRecipeCategoryUid.CRAFTING);
            }
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(DeepNullScreen.class, new IGuiContainerHandler<DeepNullScreen>() {
            @Override
            public List<Rectangle2d> getGuiExtraAreas(DeepNullScreen screen) {
                return screen.getJeiExclusionAreas();
            }
        });
        registration.addGuiContainerHandler(DampNullScreen.class, new IGuiContainerHandler<DampNullScreen>() {
            @Override
            public List<Rectangle2d> getGuiExtraAreas(DampNullScreen screen) {
                return screen.getJeiExclusionAreas();
            }
        });
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new NullWorkbenchRecipeTransferHandler(registration.getTransferHelper()), NullWorkbenchRecipeCategory.UID);
        // With the option off, JEI keeps its own transfer for crafting grids.
        if (DeepNullConfig.enableJeiCraftingTransfer()) {
            registration.addRecipeTransferHandler(new DeepNullCraftingTransferHandler<PlayerContainer>(registration.getTransferHelper(),
                    PlayerContainer.class), VanillaRecipeCategoryUid.CRAFTING);
            registration.addRecipeTransferHandler(new DeepNullCraftingTransferHandler<WorkbenchContainer>(registration.getTransferHelper(),
                    WorkbenchContainer.class), VanillaRecipeCategoryUid.CRAFTING);
        }
    }

    /**
     * Crafting pages for things JEI can't read from the recipe files (main line): Null tier upgrades, which keep the
     * Null's contents, and what the generator and Stoneworks upgrades make.
     */
    private static List<ICraftingRecipe> displayRecipes() {
        List<ICraftingRecipe> recipes = new ArrayList<ICraftingRecipe>();
        for (DeepNullTier tier : DeepNullTier.values()) {
            DeepNullTier next = tier.next();
            if (tier.creative() || next == tier || next.creative()) continue;
            Ingredient panel = Ingredient.of(ModContent.PANELS[next.id()].get());
            recipes.add(shaped("jei/deepnull_upgrade/" + tier.id(), new ItemStack(ModContent.DEEP_NULLS[next.id()].get()), 3, 3,
                    Ingredient.EMPTY, panel, Ingredient.EMPTY,
                    panel, Ingredient.of(ModContent.DEEP_NULLS[tier.id()].get()), panel,
                    Ingredient.EMPTY, panel, Ingredient.EMPTY));
            Ingredient bucket = Ingredient.of(Items.BUCKET);
            recipes.add(shaped("jei/dampnull_upgrade/" + tier.id(), new ItemStack(ModContent.DAMP_NULLS[next.id()].get()), 3, 3,
                    bucket, panel, bucket,
                    panel, Ingredient.of(ModContent.DAMP_NULLS[tier.id()].get()), panel,
                    bucket, panel, bucket));
        }

        Ingredient water = Ingredient.of(Items.WATER_BUCKET);
        Ingredient lava = Ingredient.of(Items.LAVA_BUCKET);
        Ingredient core = Ingredient.of(ModContent.UPGRADE_CORE.get());
        recipes.add(shaped("jei/stone_generator/cobblestone", new ItemStack(Items.COBBLESTONE), 2, 2,
                water, lava, Ingredient.of(upgrade("stone_generator_upgrade")), core));
        recipes.add(shaped("jei/obsidian_generator/obsidian", new ItemStack(Items.OBSIDIAN), 2, 2,
                water, lava, Ingredient.of(upgrade("obsidian_generator_upgrade")), core));

        Ingredient stoneworks = Ingredient.of(upgrade("stoneworks_upgrade"));
        recipes.add(shaped("jei/stoneworks/dirt", new ItemStack(Items.DIRT), 1, 2, stoneworks, Ingredient.of(Items.COBBLESTONE)));
        recipes.add(shaped("jei/stoneworks/gravel", new ItemStack(Items.GRAVEL), 1, 2, stoneworks, Ingredient.of(Items.DIRT)));
        recipes.add(shaped("jei/stoneworks/sand", new ItemStack(Items.SAND), 1, 2, stoneworks, Ingredient.of(Items.GRAVEL)));
        recipes.add(shaped("jei/stoneworks/clay", new ItemStack(Items.CLAY), 2, 2,
                stoneworks, water, Ingredient.of(Items.DIRT), Ingredient.EMPTY));
        recipes.add(shaped("jei/stoneworks/glass", new ItemStack(Items.GLASS), 2, 2,
                stoneworks, Ingredient.of(upgrade("auto_smelting_upgrade")), Ingredient.of(Items.SAND), Ingredient.EMPTY));
        for (Item item : ForgeRegistries.ITEMS) {
            ResourceLocation id = item.getRegistryName();
            if (item instanceof BlockItem && id != null && id.getPath().equalsIgnoreCase("dust")) {
                recipes.add(shaped("jei/stoneworks/dust_" + id.getNamespace(), new ItemStack(item), 1, 2, stoneworks, Ingredient.of(Items.SAND)));
            }
        }
        return recipes;
    }

    private static Item upgrade(String id) {
        return ModContent.UPGRADES.get(id).get();
    }

    private static ShapedRecipe shaped(String path, ItemStack result, int width, int height, Ingredient... ingredients) {
        NonNullList<Ingredient> list = NonNullList.withSize(width * height, Ingredient.EMPTY);
        for (int i = 0; i < ingredients.length && i < list.size(); i++) list.set(i, ingredients[i]);
        return new ShapedRecipe(DeepNullReforged.id(path), "", width, height, list, result);
    }
}
