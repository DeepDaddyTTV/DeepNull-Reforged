package dev.deepdaddyttv.deepnullreforged.network;

import dev.deepdaddyttv.deepnullreforged.menu.DeepNullUpgradeMenu;
import dev.deepdaddyttv.deepnullreforged.platform.network.NetworkEvent;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Supplier;

/** Asks the server to Unlink the Ender channel of the Null open in the player's Upgrades screen (main line). */
public final class EnderUnlinkPacket {
    public static void encode(EnderUnlinkPacket message, FriendlyByteBuf buffer) {
    }

    public static EnderUnlinkPacket decode(FriendlyByteBuf buffer) {
        return new EnderUnlinkPacket();
    }

    public static void handle(final EnderUnlinkPacket message, Supplier<NetworkEvent.Context> contextSupplier) {
        final NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(new Runnable() {
            @Override
            public void run() {
                ServerPlayer player = context.getSender();
                if (player != null && player.containerMenu instanceof DeepNullUpgradeMenu
                        && player.containerMenu.stillValid(player)
                        && ((DeepNullUpgradeMenu) player.containerMenu).unlinkEnderChannel(player)) {
                    player.containerMenu.broadcastChanges();
                }
            }
        });
        context.setPacketHandled(true);
    }
}
