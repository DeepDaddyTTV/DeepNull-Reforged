package dev.deepdaddyttv.deepnullreforged.mixin.client;

import dev.deepdaddyttv.deepnullreforged.client.ClientGameEvents;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shift+scroll selection in the held Null, before vanilla changes the hotbar slot. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Inject(method = "onScroll", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isSpectator()Z"), cancellable = true)
    private void deepnull$scroll(long window, double xOffset, double yOffset, CallbackInfo ci) {
        if (ClientGameEvents.onMouseScroll(yOffset)) ci.cancel();
    }
}
