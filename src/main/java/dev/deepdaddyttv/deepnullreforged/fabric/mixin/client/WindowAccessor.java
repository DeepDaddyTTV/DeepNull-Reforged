package dev.deepdaddyttv.deepnullreforged.fabric.mixin.client;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the fullscreen fix hand a missed native resize to the normal render pass. */
@Mixin(Window.class)
public interface WindowAccessor {
    @Accessor("isResized")
    void deepnullreforged$setResized(boolean resized);
}
