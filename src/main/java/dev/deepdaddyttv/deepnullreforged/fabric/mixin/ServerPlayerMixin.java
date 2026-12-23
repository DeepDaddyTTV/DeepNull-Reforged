package dev.deepdaddyttv.deepnullreforged.fabric.mixin;

import dev.deepdaddyttv.deepnullreforged.event.CommonEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every throw ends in this drop method: the drop key calls it directly, and screen throws reach it through Player. */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    @Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At("RETURN"))
    private void deepnullreforged$markTossedItems(ItemStack itemStack, boolean dropAround, boolean thrownFromHand, CallbackInfoReturnable<@Nullable ItemEntity> cir) {
        ItemEntity itemEntity = cir.getReturnValue();
        if (thrownFromHand && itemEntity != null) {
            CommonEvents.markPlayerTossedItem((ServerPlayer) (Object) this, itemEntity);
        }
    }
}
