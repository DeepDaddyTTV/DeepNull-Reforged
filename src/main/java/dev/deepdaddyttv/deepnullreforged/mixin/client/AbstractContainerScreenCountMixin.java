package dev.deepdaddyttv.deepnullreforged.mixin.client;

import dev.deepdaddyttv.deepnullreforged.client.DeepNullScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** DeepNull slot counts of 1000 or more draw compact (1.5K) or in full, per the showFullDeepNullCounts option. */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenCountMixin {
    @Redirect(method = "renderSlot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;renderGuiItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V"))
    private void deepnull$countText(ItemRenderer renderer, Font font, ItemStack stack, int x, int y, String text) {
        // Vanilla stacks never reach 1000, so only stored counts change.
        if ((Object) this instanceof DeepNullScreen && text == null && stack.getCount() >= 1000) {
            text = DeepNullScreen.countText(stack.getCount());
        }
        renderer.renderGuiItemDecorations(font, stack, x, y, text);
    }
}
