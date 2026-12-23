package dev.deepdaddyttv.deepnullreforged.fabric.mixin;

import dev.deepdaddyttv.deepnullreforged.event.CommonEvents;
import dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class PlayerMixin implements DeepNullPlayerState.Holder {
    @Unique
    private boolean deepnullreforged$globalAutoPickupEnabled = true;

    @Override
    public boolean deepnullreforged$isGlobalAutoPickupEnabled() {
        return deepnullreforged$globalAutoPickupEnabled;
    }

    @Override
    public void deepnullreforged$setGlobalAutoPickupEnabled(boolean enabled) {
        deepnullreforged$globalAutoPickupEnabled = enabled;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void deepnullreforged$saveState(CompoundTag tag, CallbackInfo ci) {
        tag.putBoolean(DeepNullPlayerState.GLOBAL_AUTO_PICKUP_TAG, deepnullreforged$globalAutoPickupEnabled);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void deepnullreforged$loadState(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains(DeepNullPlayerState.GLOBAL_AUTO_PICKUP_TAG)) {
            deepnullreforged$globalAutoPickupEnabled = tag.getBoolean(DeepNullPlayerState.GLOBAL_AUTO_PICKUP_TAG);
        }
    }

    // Every throw ends up here. The drop key calls this overload directly, inventory screens go through the shorter one.
    @Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At("RETURN"))
    private void deepnullreforged$markTossedItems(ItemStack itemStack, boolean dropAround, boolean thrownByPlayer, CallbackInfoReturnable<@Nullable ItemEntity> cir) {
        if (!thrownByPlayer) {
            return;
        }

        Player self = (Player) (Object) this;
        if (self.getLevel().isClientSide()) {
            return;
        }

        ItemEntity itemEntity = cir.getReturnValue();
        if (itemEntity != null) {
            CommonEvents.markPlayerTossedItem(self, itemEntity);
        }
    }
}
