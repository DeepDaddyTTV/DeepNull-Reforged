package dev.deepdaddyttv.deepnullreforged.network;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.platform.network.SimpleChannel;
import dev.deepdaddyttv.deepnullreforged.platform.network.SimpleChannel.Direction;

public final class DeepNullNetwork {
    public static final SimpleChannel CHANNEL = new SimpleChannel(DeepNullReforged.id("main"));

    private DeepNullNetwork() {
    }

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, SelectSlotPacket.class, SelectSlotPacket::encode, SelectSlotPacket::decode,
                SelectSlotPacket::handle, Direction.TO_SERVER);
        CHANNEL.registerMessage(id++, HeldNullActionPacket.class, HeldNullActionPacket::encode, HeldNullActionPacket::decode,
                HeldNullActionPacket::handle, Direction.TO_SERVER);
        CHANNEL.registerMessage(id++, MenuSlotActionPacket.class, MenuSlotActionPacket::encode, MenuSlotActionPacket::decode,
                MenuSlotActionPacket::handle, Direction.TO_SERVER);
        CHANNEL.registerMessage(id++, ExtendedSlotPacket.class, ExtendedSlotPacket::encode, ExtendedSlotPacket::decode,
                ExtendedSlotPacket::handle, Direction.TO_CLIENT);
        CHANNEL.registerMessage(id++, NullWorkbenchStylePacket.class, NullWorkbenchStylePacket::encode, NullWorkbenchStylePacket::decode,
                NullWorkbenchStylePacket::handle, Direction.TO_SERVER);
        CHANNEL.registerMessage(id, OpenMenuViewPacket.class, OpenMenuViewPacket::encode, OpenMenuViewPacket::decode,
                OpenMenuViewPacket::handle, Direction.TO_SERVER);
        CHANNEL.registerServerReceiver();
    }
}
