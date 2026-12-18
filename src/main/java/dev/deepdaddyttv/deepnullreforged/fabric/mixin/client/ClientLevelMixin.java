package dev.deepdaddyttv.deepnullreforged.fabric.mixin.client;

import dev.deepdaddyttv.deepnullreforged.client.BlockBreakParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** One particle grid for the Dock, Workbench and Controller when broken, instead of one per shape box. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @Inject(method = "addDestroyBlockEffect", at = @At("HEAD"), cancellable = true)
    private void deepnull$addDestroyBlockEffect(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (BlockBreakParticles.addDestroyEffects((ClientLevel) (Object) this, pos, state)) {
            ci.cancel();
        }
    }
}
