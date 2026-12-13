package dev.deepdaddyttv.deepnullreforged.fabric.mixin.client;

import dev.deepdaddyttv.deepnullreforged.client.NullPlacementPreview;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * AE2 draws its cable and part placement preview only for a held part item. A Null that would place a cable
 * shows the same preview: AE2's outline hook sees the Null's selected item instead of the Null.
 * Applies only when AE2 is installed.
 */
@Pseudo
@Mixin(targets = "appeng.hooks.RenderBlockOutlineHook", remap = false)
public abstract class Ae2PlacementPreviewMixin {
    @Redirect(
            method = "replaceBlockOutline",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/player/LocalPlayer;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;",
                    remap = true),
            require = 0)
    private static ItemStack deepnullreforged$previewNullsSelectedItem(LocalPlayer player, InteractionHand hand) {
        return NullPlacementPreview.itemForPreview(player.getItemInHand(hand));
    }
}
