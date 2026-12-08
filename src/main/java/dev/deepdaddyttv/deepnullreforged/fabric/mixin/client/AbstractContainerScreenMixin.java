package dev.deepdaddyttv.deepnullreforged.fabric.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.deepdaddyttv.deepnullreforged.client.DeepNullScreen;
import dev.deepdaddyttv.deepnullreforged.client.NullWorkbenchScreen;
import dev.deepdaddyttv.deepnullreforged.client.compat.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin {
    @Inject(method = "renderSlot", at = @At("HEAD"), cancellable = true)
    private void deepnullreforged$suppressStorageSlot(PoseStack poseStack, Slot slot, CallbackInfo ci) {
        if ((Object) this instanceof DeepNullScreen deepNullScreen && deepNullScreen.suppressesStorageSlotContents(slot)) {
            ci.cancel();
            return;
        }
        if ((Object) this instanceof NullWorkbenchScreen workbenchScreen && workbenchScreen.shouldSkipSlotRender(slot)) {
            ci.cancel();
        }
    }

    @Redirect(
            method = "renderSlot",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;renderGuiItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V"
            )
    )
    private void deepnullreforged$renderCompactStorageCounts(
            ItemRenderer instance,
            Font font,
            ItemStack itemStack,
            int x,
            int y,
            String countString,
            PoseStack poseStack,
            Slot slot
    ) {
        if (!((Object) this instanceof DeepNullScreen deepNullScreen) || !deepNullScreen.isStorageItemSlot(slot) || itemStack.isEmpty()) {
            instance.renderGuiItemDecorations(font, itemStack, x, y, countString);
            return;
        }

        instance.renderGuiItemDecorations(font, itemStack.copyWithCount(1), x, y, "");
        String overlay = deepNullScreen.compactSlotCountText(itemStack);
        if (overlay != null && !overlay.isEmpty()) {
            deepNullScreen.renderStorageCountOverlay(GuiGraphics.of(poseStack), slot, overlay);
        }
    }
}
