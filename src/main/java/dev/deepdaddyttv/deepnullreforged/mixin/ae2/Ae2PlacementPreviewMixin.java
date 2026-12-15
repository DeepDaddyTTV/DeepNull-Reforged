package dev.deepdaddyttv.deepnullreforged.mixin.ae2;

import dev.deepdaddyttv.deepnullreforged.client.NullPlacementPreview;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * AE2 draws its cable and part placement preview only for a part held in the hand. When the hand holds a DeepNull
 * whose selected slot is a part, the preview is drawn for that part, since right-clicking places it the same way.
 */
@Mixin(targets = "appeng.hooks.RenderBlockOutlineHook", remap = false)
public abstract class Ae2PlacementPreviewMixin {
    @Redirect(
            method = "replaceBlockOutline",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"),
            require = 0)
    private static ItemStack deepnullreforged$previewSelectedItem(LocalPlayer player, InteractionHand hand) {
        return NullPlacementPreview.itemToPreview(player.getItemInHand(hand));
    }
}
