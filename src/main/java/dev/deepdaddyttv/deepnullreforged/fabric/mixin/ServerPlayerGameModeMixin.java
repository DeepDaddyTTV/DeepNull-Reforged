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

/**
 * Fabric has an event for the start of a dig, but none for its end. A client that can't tell a dock refuses its player
 * has broken the dock by then, so it needs the dock sent again. Minecraft would also keep the dig waiting and finish it
 * by itself once the dock is shared, however far away the player is.
 */
@Mixin(ServerPlayerGameMode.class)
abstract class ServerPlayerGameModeMixin {
    @Shadow
    protected ServerLevel level;
    @Shadow
    @Final
    protected ServerPlayer player;
    @Shadow
    private boolean isDestroyingBlock;

    @Inject(method = "handleBlockBreakAction", at = @At("HEAD"), cancellable = true)
    private void deepnullreforged$endRefusedDig(BlockPos pos, ServerboundPlayerActionPacket.Action action, Direction direction, int maxBuildHeight, int sequence, CallbackInfo ci) {
        if (action == ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK && player.isWithinBlockInteractionRange(pos, 1.0D)
                && CommonEvents.refusesBreak(player, level, pos)) {
            isDestroyingBlock = false;
            level.destroyBlockProgress(player.getId(), pos, -1);
            ci.cancel();
        }
    }
}
