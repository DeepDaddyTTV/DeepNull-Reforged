package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.recipe.DampNullBucketStandIn;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;

/**
 * While Shift is held, a DampNull that can stand in for a bucket in crafting shows that bucket, half size, in its
 * bottom-right corner, so recipes that differ only by fluid are easy to tell apart. Drawn from the GuiGraphics
 * item-decoration mixin (Fabric has no item decorator hook).
 */
public final class DampNullBucketBadge {
    private DampNullBucketBadge() {
    }

    public static void render(GuiGraphics graphics, ItemStack stack, int x, int y) {
        if (!(stack.getItem() instanceof DampNullItem) || !Screen.hasShiftDown() || !DeepNullConfig.allowDampNullInRecipes()) {
            return;
        }
        ItemStack bucket = DampNullBucketStandIn.bucketFor(stack);
        if (bucket.isEmpty()) {
            return;
        }
        graphics.pose().pushPose();
        // Above the stack and its count, which draw at z 150-200.
        graphics.pose().translate(x + 8, y + 8, 200.0F);
        graphics.pose().scale(0.5F, 0.5F, 0.5F);
        graphics.renderItem(bucket, 0, 0);
        graphics.pose().popPose();
    }
}
