package dev.deepdaddyttv.deepnullreforged.fabric.mixin;

import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tells the advancement tab when a player completes an advancement (NeoForge's AdvancementEarnEvent). */
@Mixin(PlayerAdvancements.class)
abstract class PlayerAdvancementsMixin {
    @Shadow
    private ServerPlayer player;

    @Inject(method = "award", at = @At("HEAD"))
    private void deepnullreforged$rememberDone(AdvancementHolder holder, String criterion, CallbackInfoReturnable<Boolean> cir,
            @Share("wasDone") LocalBooleanRef wasDone) {
        wasDone.set(((PlayerAdvancements) (Object) this).getOrStartProgress(holder).isDone());
    }

    @Inject(method = "award", at = @At("RETURN"))
    private void deepnullreforged$advancementEarned(AdvancementHolder holder, String criterion, CallbackInfoReturnable<Boolean> cir,
            @Share("wasDone") LocalBooleanRef wasDone) {
        if (cir.getReturnValueZ() && !wasDone.get()
                && ((PlayerAdvancements) (Object) this).getOrStartProgress(holder).isDone()) {
            NullAdvancements.onAdvancementEarned(player, holder);
        }
    }
}
