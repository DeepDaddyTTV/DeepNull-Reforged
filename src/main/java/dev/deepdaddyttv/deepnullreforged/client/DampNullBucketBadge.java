package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.recipe.DampNullBucketStandIn;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/**
 * While Shift is held, a DampNull that can stand in for a bucket in crafting shows that bucket, half size, in its
 * bottom-right corner, so recipes that differ only by fluid are easy to tell apart.
 */
public final class DampNullBucketBadge {
    private DampNullBucketBadge() {
    }

    /** Drawn after the vanilla item decorations (GuiGraphicsExtractorMixin). */
    public static boolean render(GuiGraphicsExtractor graphics, Font font, ItemStack stack, int x, int y) {
        if (!(stack.getItem() instanceof DampNullItem)) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.hasShiftDown() || !DeepNullConfig.allowDampNullInRecipes()) {
            return false;
        }
        ItemStack bucket = DampNullBucketStandIn.bucketFor(stack);
        if (bucket.isEmpty()) {
            return false;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(x + 8, y + 8);
        graphics.pose().scale(0.5F, 0.5F);
        graphics.item(bucket, 0, 0);
        graphics.pose().popMatrix();
        return true;
    }
}
