package dev.deepdaddyttv.deepnullreforged.fabric.mixin;

import dev.deepdaddyttv.deepnullreforged.event.CommonEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Minecraft 26.3 moved drop to LivingEntity; only the server player override marks tossed items.
@Mixin(ServerPlayer.class)
abstract class PlayerMixin {
    @Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At("RETURN"))
    private void deepnullreforged$markTossedItems(ItemStack itemStack, boolean thrownFromHand, net.minecraft.util.Prediction prediction, CallbackInfoReturnable<@Nullable ItemEntity> cir) {
        if (!thrownFromHand) {
            return;
        }

        ServerPlayer self = (ServerPlayer) (Object) this;
        if (self.level().isClientSide()) {
            return;
        }

        ItemEntity itemEntity = cir.getReturnValue();
        if (itemEntity != null) {
            CommonEvents.markPlayerTossedItem(self, itemEntity);
        }
    }
}
