package dev.deepdaddyttv.deepnullreforged.network;

import dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks;
import dev.deepdaddyttv.deepnullreforged.inventory.StoneworksMaterial;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.FriendlyByteBuf;
import dev.deepdaddyttv.deepnullreforged.platform.network.NetworkEvent;

import java.util.function.Supplier;

/** A change from the Stoneworks panel of the open DeepNull screen: the target amount, or a material's monitoring. */
public class StoneworksPacket {
    public static final int SET_AMOUNT = 0;
    public static final int TOGGLE_MONITORING = 1;

    final int containerId;
    final int action;
    final int value;

    public StoneworksPacket(int containerId, int action, int value) {
        this.containerId = containerId;
        this.action = action;
        this.value = value;
    }

    public static void encode(StoneworksPacket message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.containerId);
        buffer.writeVarInt(message.action);
        buffer.writeVarInt(message.value);
    }

    public static StoneworksPacket decode(FriendlyByteBuf buffer) {
        return new StoneworksPacket(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(final StoneworksPacket message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || !(player.containerMenu instanceof DeepNullMenu)
                    || player.containerMenu.containerId != message.containerId || !player.containerMenu.stillValid(player)) return;
            DeepNullMenu menu = (DeepNullMenu) player.containerMenu;
            ItemStack owner = menu.getHandler().getOwner();
            if (!Stoneworks.isInstalled(owner)) return;
            if (message.action == SET_AMOUNT) Stoneworks.setTargetAmount(owner, message.value);
            else if (message.action == TOGGLE_MONITORING) Stoneworks.toggleMonitoring(owner, StoneworksMaterial.byId(message.value));
            else return;
            menu.broadcastChanges();
        });
        context.setPacketHandled(true);
    }
}
