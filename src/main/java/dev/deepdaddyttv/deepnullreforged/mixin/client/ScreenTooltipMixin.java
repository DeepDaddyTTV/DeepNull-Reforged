package dev.deepdaddyttv.deepnullreforged.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Wraps tooltips that would not fit beside the cursor, as Forge does, so long upgrade descriptions
 * stay on screen at large GUI scales instead of running off the left edge.
 */
@Mixin(Screen.class)
public abstract class ScreenTooltipMixin {
    @Shadow
    public int width;
    @Shadow
    protected Font font;

    @Shadow
    public abstract void renderTooltip(PoseStack poseStack, List<? extends FormattedCharSequence> lines, int x, int y);

    @Inject(method = "renderComponentTooltip", at = @At("HEAD"), cancellable = true)
    private void deepnull$wrapTooltip(PoseStack poseStack, List<Component> lines, int x, int y, CallbackInfo ci) {
        if (lines.isEmpty() || font == null) return;
        int widest = 0;
        for (Component line : lines) widest = Math.max(widest, font.width(line));
        boolean fitsRight = x + 12 + widest + 4 <= width;
        boolean fitsLeft = x - 16 - widest - 4 >= 0;
        if (fitsRight || fitsLeft) return;

        // Wrap to the wider side of the cursor, keeping the tooltip's 4 px border inside the window.
        int available = Math.max(x - 16 - 8, width - x - 12 - 8);
        int wrapWidth = Math.max(60, available);
        List<FormattedCharSequence> wrapped = new ArrayList<FormattedCharSequence>();
        for (Component line : lines) {
            List<FormattedCharSequence> parts = font.split(line, wrapWidth);
            if (parts.isEmpty()) wrapped.add(FormattedCharSequence.EMPTY);
            else wrapped.addAll(parts);
        }
        renderTooltip(poseStack, wrapped, x, y);
        ci.cancel();
    }
}
