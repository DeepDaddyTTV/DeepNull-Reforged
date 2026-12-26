package dev.deepdaddyttv.deepnullreforged.fabric.mixin;

import dev.deepdaddyttv.deepnullreforged.event.CommonEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayerGameMode.class)
abstract class ServerPlayerGameModeMixin {
    @Shadow
    protected ServerLevel level;
    @Shadow
    @Final
    protected ServerPlayer player;

    @Shadow
    private boolean isDestroyingBlock;

    // Fabric's attack event covers the start of a dig only. A client that can't tell a dock refuses it has broken the
    // dock by the end, so the dock and its Null must be sent again then. Minecraft would also keep the dig waiting and
    // finish it by itself once the dock is shared, however far away the player is.
    @Inject(method = "handleBlockBreakAction", at = @At("HEAD"), cancellable = true)
    private void deepnullreforged$endRefusedDig(BlockPos pos, ServerboundPlayerActionPacket.Action action, Direction face, int maxBuildHeight, int sequence, CallbackInfo ci) {
        if (action == ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK && player.canInteractWithBlock(pos, 1.0D)
                && CommonEvents.refuseBreaking(player, level, pos)) {
            isDestroyingBlock = false;
            level.destroyBlockProgress(player.getId(), pos, -1);
            ci.cancel();
        }
    }
}
