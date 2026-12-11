package dev.deepdaddyttv.deepnullreforged.fabric.mixin.client;

import dev.deepdaddyttv.deepnullreforged.client.ClientGameEvents;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void deepnullreforged$handleShiftScrollSelection(long window, double xOffset, double yOffset, CallbackInfo ci) {
        if (ClientGameEvents.handleShiftScrollSelection(minecraft.player, yOffset)) {
            ci.cancel();
        }
    }

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void deepnullreforged$handleInvertedDampNullUse(long window, MouseButtonInfo buttonInfo, int action, CallbackInfo ci) {
        if (ClientGameEvents.handleStorageMouseButton(buttonInfo.button(), action)) {
            ci.cancel();
            return;
        }
        if (buttonInfo.button() != InputConstants.MOUSE_BUTTON_RIGHT || action != InputConstants.PRESS) {
            return;
        }
        if (ClientGameEvents.handleInvertedDampNullUse()) {
            ci.cancel();
        }
    }
}
