package dev.deepdaddyttv.deepnullreforged.network;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullFilterMenu;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

/** A ghost-slot or mode change from the open Filter screen. A slot of -1 means a mode change. */
public class FilterEditPacket {
    final int containerId;
    final int slot;
    final ItemStack stack;
    final int mode;

    public FilterEditPacket(int containerId, int slot, ItemStack stack, int mode) {
        this.containerId = containerId;
        this.slot = slot;
        this.stack = stack;
        this.mode = mode;
    }

    public static void encode(FilterEditPacket message, PacketBuffer buffer) {
        buffer.writeVarInt(message.containerId);
        buffer.writeVarInt(message.slot + 1);
        buffer.writeItem(message.stack);
        buffer.writeVarInt(message.mode);
    }

    public static FilterEditPacket decode(PacketBuffer buffer) {
        return new FilterEditPacket(buffer.readVarInt(), buffer.readVarInt() - 1, buffer.readItem(), buffer.readVarInt());
    }

    public static void handle(final FilterEditPacket message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayerEntity player = context.getSender();
            if (player == null || !(player.containerMenu instanceof DeepNullFilterMenu)
                    || player.containerMenu.containerId != message.containerId || !player.containerMenu.stillValid(player)) return;
            DeepNullFilterMenu menu = (DeepNullFilterMenu) player.containerMenu;
            if (message.slot < 0) menu.setMode(DeepNullFilterMode.byId(message.mode));
            else menu.setGhost(message.slot, message.stack);
        });
        context.setPacketHandled(true);
    }
}
