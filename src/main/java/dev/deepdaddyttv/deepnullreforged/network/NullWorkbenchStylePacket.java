package dev.deepdaddyttv.deepnullreforged.network;

import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.platform.network.NetworkEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Supplier;

/** The Style tab's Apply and Reset buttons. */
public class NullWorkbenchStylePacket {
    private final BlockPos blockPos;
    private final int frameColor;
    private final int glassColor;
    private final boolean reset;

    public NullWorkbenchStylePacket(BlockPos blockPos, int frameColor, int glassColor, boolean reset) {
        this.blockPos = blockPos;
        this.frameColor = frameColor;
        this.glassColor = glassColor;
        this.reset = reset;
    }

    public static void encode(NullWorkbenchStylePacket message, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(message.blockPos);
        buffer.writeVarInt(message.frameColor);
        buffer.writeVarInt(message.glassColor);
        buffer.writeBoolean(message.reset);
    }

    public static NullWorkbenchStylePacket decode(FriendlyByteBuf buffer) {
        return new NullWorkbenchStylePacket(buffer.readBlockPos(), buffer.readVarInt(), buffer.readVarInt(), buffer.readBoolean());
    }

    public static void handle(final NullWorkbenchStylePacket message, Supplier<NetworkEvent.Context> contextSupplier) {
        final NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || !(player.containerMenu instanceof NullWorkbenchMenu)) return;
            NullWorkbenchMenu menu = (NullWorkbenchMenu) player.containerMenu;
            if (!menu.getBlockPos().equals(message.blockPos)) return;
            if (message.reset) {
                menu.resetStyleColors(player);
            } else {
                menu.applyStyleColors(message.frameColor, message.glassColor, player);
            }
            menu.broadcastChanges();
        });
        context.setPacketHandled(true);
    }
}
