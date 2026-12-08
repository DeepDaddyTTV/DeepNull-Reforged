package dev.deepdaddyttv.deepnullreforged.network;

import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import dev.deepdaddyttv.deepnullreforged.platform.network.NetworkEvent;

import java.util.function.Supplier;

public class SelectSlotPacket {
    private final int slot;
    private final InteractionHand hand;

    public SelectSlotPacket(int slot, InteractionHand hand) {
        this.slot = slot;
        this.hand = hand;
    }

    public static void encode(SelectSlotPacket message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.slot);
        buffer.writeBoolean(message.hand == InteractionHand.MAIN_HAND);
    }

    public static SelectSlotPacket decode(FriendlyByteBuf buffer) {
        return new SelectSlotPacket(buffer.readVarInt(), buffer.readBoolean() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
    }

    public static void handle(final SelectSlotPacket message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(new Runnable() {
            @Override
            public void run() {
                ServerPlayer player = context.getSender();
                if (player == null) return;
                ItemStack held = player.getItemInHand(message.hand);
                if (!(held.getItem() instanceof DeepNullItem)) return;
                DeepNullItem item = (DeepNullItem) held.getItem();
                int selected = Math.max(0, Math.min(item.getTier().slots() - 1, message.slot));
                held.getOrCreateTag().putInt(DeepNullItem.SELECTED_SLOT_TAG, selected);
            }
        });
        context.setPacketHandled(true);
    }
}
