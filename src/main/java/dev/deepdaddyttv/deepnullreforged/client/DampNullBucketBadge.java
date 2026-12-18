package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.recipe.DampNullBucketStandIn;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.IItemDecorator;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;

/**
 * While Shift is held, a DampNull that can stand in for a bucket in crafting shows that bucket, half size, in its
 * bottom-right corner, so recipes that differ only by fluid are easy to tell apart.
 */
public final class DampNullBucketBadge implements IItemDecorator {
    private DampNullBucketBadge() {
    }

    public static void register(RegisterItemDecorationsEvent event) {
        DampNullBucketBadge badge = new DampNullBucketBadge();
        for (var item : BuiltInRegistries.ITEM) {
            if (item instanceof DampNullItem) {
                event.register(item, badge);
            }
        }
    }

    @Override
    public boolean render(GuiGraphicsExtractor graphics, Font font, ItemStack stack, int x, int y) {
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
