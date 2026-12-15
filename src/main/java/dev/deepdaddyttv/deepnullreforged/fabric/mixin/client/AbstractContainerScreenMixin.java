package dev.deepdaddyttv.deepnullreforged.fabric.mixin.client;

import dev.deepdaddyttv.deepnullreforged.client.gui.ShimContainerScreen;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * NeoForge's renderSlotContents hook for Fabric: in DeepNull screens the slot item and its decorations are drawn by
 * the screen, which can hide them or swap the count for a compact one.
 */
@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin {
    @Redirect(method = "renderSlot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;renderItem(Lnet/minecraft/world/item/ItemStack;III)V"))
    private void deepnullreforged$deferItem(GuiGraphics instance, ItemStack stack, int x, int y, int seed) {
        if (!((Object) this instanceof ShimContainerScreen<?>)) {
            instance.renderItem(stack, x, y, seed);
        }
    }

    @Redirect(method = "renderSlot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;renderFakeItem(Lnet/minecraft/world/item/ItemStack;III)V"))
    private void deepnullreforged$deferFakeItem(GuiGraphics instance, ItemStack stack, int x, int y, int seed) {
        if (!((Object) this instanceof ShimContainerScreen<?>)) {
            instance.renderFakeItem(stack, x, y, seed);
        }
    }

    @Redirect(method = "renderSlot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V"))
    private void deepnullreforged$renderSlotContents(GuiGraphics instance, Font font, ItemStack stack, int x, int y, String countString,
                                                     GuiGraphics graphics, Slot slot) {
        if ((Object) this instanceof ShimContainerScreen<?> screen) {
            screen.deepnull$renderSlotContents(instance, stack, slot, countString);
        } else {
            instance.renderItemDecorations(font, stack, x, y, countString);
        }
    }
}
