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

import dev.deepdaddyttv.deepnullreforged.client.NullWorkbenchScreen;
import me.shedaniel.math.Rectangle;
import java.util.ArrayList;
import java.util.List;

/** REI information pages and the Null Workbench's Craft tab recipes. Loaded only when REI is installed. */
public final class DeepNullReiPlugin implements REIPluginV0 {
    @Override
    public ResourceLocation getPluginIdentifier() {
        return DeepNullReforged.id("rei");
    }

    @Override
    public void registerPluginCategories(RecipeHelper recipeHelper) {
        recipeHelper.registerCategory(new NullWorkbenchReiCategory());
    }

    @Override
    public void registerRecipeDisplays(RecipeHelper recipeHelper) {
        for (NullWorkbenchReiCategory.Display display : NullWorkbenchReiCategory.displays()) recipeHelper.registerDisplay(display);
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
        recipeHelper.registerWorkingStations(NullWorkbenchReiCategory.ID,
                EntryStack.create(new ItemStack(ModContent.NULL_WORKBENCH_ITEM.get())));
        // The Craft tab's progress bar opens the recipe list.
        recipeHelper.registerContainerClickArea(new Rectangle(61, 93, 133, 26), NullWorkbenchScreen.class, NullWorkbenchReiCategory.ID);
        recipeHelper.registerAutoCraftingHandler(new NullWorkbenchReiTransferHandler());
        // Keep REI's overlay off the storage screens' tabs, side panels and shortcut rail.
        me.shedaniel.rei.api.BaseBoundsHandler bounds = me.shedaniel.rei.api.BaseBoundsHandler.getInstance();
        bounds.registerExclusionZones(dev.deepdaddyttv.deepnullreforged.client.DeepNullScreen.class, () -> zones(
                net.minecraft.client.Minecraft.getInstance().screen instanceof dev.deepdaddyttv.deepnullreforged.client.DeepNullScreen
                        ? ((dev.deepdaddyttv.deepnullreforged.client.DeepNullScreen) net.minecraft.client.Minecraft.getInstance().screen).getExclusionAreas()
                        : java.util.Collections.<net.minecraft.client.renderer.Rect2i>emptyList()));
        bounds.registerExclusionZones(dev.deepdaddyttv.deepnullreforged.client.DampNullScreen.class, () -> zones(
                net.minecraft.client.Minecraft.getInstance().screen instanceof dev.deepdaddyttv.deepnullreforged.client.DampNullScreen
                        ? ((dev.deepdaddyttv.deepnullreforged.client.DampNullScreen) net.minecraft.client.Minecraft.getInstance().screen).getExclusionAreas()
                        : java.util.Collections.<net.minecraft.client.renderer.Rect2i>emptyList()));
    }

    private static List<Rectangle> zones(List<net.minecraft.client.renderer.Rect2i> areas) {
        List<Rectangle> zones = new ArrayList<Rectangle>();
        for (net.minecraft.client.renderer.Rect2i area : areas) {
            zones.add(new Rectangle(area.getX(), area.getY(), area.getWidth(), area.getHeight()));
        }
        return zones;
    }
}
