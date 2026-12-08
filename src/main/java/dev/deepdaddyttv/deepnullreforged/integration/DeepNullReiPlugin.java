package dev.deepdaddyttv.deepnullreforged.integration;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import me.shedaniel.rei.api.BuiltinPlugin;
import me.shedaniel.rei.api.EntryStack;
import me.shedaniel.rei.api.RecipeHelper;
import me.shedaniel.rei.api.plugins.REIPluginV0;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** REI information pages and the Null Workbench crafting station. Loaded only when REI is installed. */
public final class DeepNullReiPlugin implements REIPluginV0 {
    @Override
    public ResourceLocation getPluginIdentifier() {
        return DeepNullReforged.id("rei");
    }

    @Override
    public void registerRecipeDisplays(RecipeHelper recipeHelper) {
        List<EntryStack> deepNulls = new ArrayList<EntryStack>();
        List<EntryStack> dampNulls = new ArrayList<EntryStack>();
        for (int i = 0; i < 7; i++) {
            deepNulls.add(EntryStack.create(new ItemStack(ModContent.DEEP_NULLS[i].get())));
            dampNulls.add(EntryStack.create(new ItemStack(ModContent.DAMP_NULLS[i].get())));
        }
        info(deepNulls, "jei.deepnullreforged.desc");
        info(dampNulls, "dn.fluid_empty_hint.desc");
        List<EntryStack> dock = new ArrayList<EntryStack>();
        dock.add(EntryStack.create(new ItemStack(ModContent.DEEP_NULL_DOCK_ITEM.get())));
        info(dock, "jei.deepnull_dock.desc");
    }

    private static void info(List<EntryStack> stacks, final String key) {
        BuiltinPlugin.getInstance().registerInformation(stacks, stacks.get(0).asFormattedText(), lines -> {
            lines.add(new TranslatableComponent(key));
            return lines;
        });
    }

    @Override
    public void registerOthers(RecipeHelper recipeHelper) {
        recipeHelper.registerWorkingStations(BuiltinPlugin.CRAFTING,
                EntryStack.create(new ItemStack(ModContent.NULL_WORKBENCH_ITEM.get())));
    }
}
