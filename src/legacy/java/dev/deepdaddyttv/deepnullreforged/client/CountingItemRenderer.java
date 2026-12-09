package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.ItemModelMesher;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import javax.annotation.Nullable;

/**
 * Draws DeepNull slot counts as compact 1.5K / 2M values, or full numbers with the showFullDeepNullCounts option
 * (main line count formatter). 1.16's slot drawing is private, so the screen swaps this renderer in while it draws;
 * models come from the game's own item renderer.
 */
final class CountingItemRenderer extends ItemRenderer {
    private static CountingItemRenderer instance;
    private final ItemRenderer delegate;

    private CountingItemRenderer(Minecraft minecraft) {
        super(minecraft.getTextureManager(), minecraft.getModelManager(), minecraft.getItemColors());
        this.delegate = minecraft.getItemRenderer();
    }

    static ItemRenderer get(Minecraft minecraft) {
        if (instance == null || instance.delegate != minecraft.getItemRenderer()) instance = new CountingItemRenderer(minecraft);
        return instance;
    }

    @Override
    public ItemModelMesher getItemModelShaper() {
        return delegate.getItemModelShaper();
    }

    @Override
    public IBakedModel getModel(ItemStack stack, @Nullable World world, @Nullable LivingEntity entity) {
        return delegate.getModel(stack, world, entity);
    }

    @Override
    public void renderGuiItemDecorations(FontRenderer font, ItemStack stack, int x, int y, @Nullable String text) {
        // Vanilla stacks never reach 1000, so only stored counts change.
        if (text == null && stack.getCount() >= 1000) text = countText(stack.getCount());
        super.renderGuiItemDecorations(font, stack, x, y, text);
    }

    static String countText(int count) {
        return DeepNullConfig.showFullDeepNullCounts() ? DeepNullCountFormatter.formatExact(count) : DeepNullCountFormatter.formatCompact(count);
    }
}
