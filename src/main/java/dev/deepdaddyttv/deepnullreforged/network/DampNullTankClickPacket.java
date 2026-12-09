package dev.deepdaddyttv.deepnullreforged.network;

import dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.FriendlyByteBuf;
import dev.deepdaddyttv.deepnullreforged.platform.network.NetworkEvent;

import java.util.function.Supplier;

/** A click on a DampNull tank while carrying a fluid container: pour it into that tank. */
public class DampNullTankClickPacket {
    final int containerId;
    final int tank;

    public DampNullTankClickPacket(int containerId, int tank) {
        this.containerId = containerId;
        this.tank = tank;
    }

    public static void encode(DampNullTankClickPacket message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.containerId);
        buffer.writeVarInt(message.tank);
    }

    public static DampNullTankClickPacket decode(FriendlyByteBuf buffer) {
        return new DampNullTankClickPacket(buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(final DampNullTankClickPacket message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && player.containerMenu instanceof DampNullMenu && player.containerMenu.containerId == message.containerId
                    && player.containerMenu.stillValid(player)) {
                ((DampNullMenu) player.containerMenu).depositCarried(message.tank);
            }
        });
        context.setPacketHandled(true);
    }
}
