package dev.deepdaddyttv.deepnullreforged.mixin;

import dev.deepdaddyttv.deepnullreforged.DeepNullEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Auto-pickup into carried Nulls, at the point where Forge fires its item pickup event. */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Shadow
    private int pickupDelay;

    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void deepnull$pickup(Player player, CallbackInfo ci) {
        if (player.level.isClientSide || pickupDelay > 0) return;
        if (DeepNullEvents.onPickup(player, (ItemEntity) (Object) this)) ci.cancel();
    }
}
