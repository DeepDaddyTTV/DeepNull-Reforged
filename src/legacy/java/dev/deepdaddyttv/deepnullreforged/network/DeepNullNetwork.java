package dev.deepdaddyttv.deepnullreforged.network;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraftforge.fml.network.NetworkDirection;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;

import java.util.Optional;

public final class DeepNullNetwork {
    private static final String VERSION = "13";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            DeepNullReforged.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private DeepNullNetwork() {
    }

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, SelectSlotPacket.class, SelectSlotPacket::encode, SelectSlotPacket::decode,
                SelectSlotPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, HeldNullActionPacket.class, HeldNullActionPacket::encode, HeldNullActionPacket::decode,
                HeldNullActionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, MenuSlotActionPacket.class, MenuSlotActionPacket::encode, MenuSlotActionPacket::decode,
                MenuSlotActionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, NullWorkbenchStylePacket.class, NullWorkbenchStylePacket::encode, NullWorkbenchStylePacket::decode,
                NullWorkbenchStylePacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, OpenMenuViewPacket.class, OpenMenuViewPacket::encode, OpenMenuViewPacket::decode,
                OpenMenuViewPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, StorageActionPacket.class, StorageActionPacket::encode, StorageActionPacket::decode,
                StorageActionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, StorageActionResultPacket.class, StorageActionResultPacket::encode, StorageActionResultPacket::decode,
                StorageActionResultPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, ExtractionEditPacket.class, ExtractionEditPacket::encode, ExtractionEditPacket::decode,
                ExtractionEditPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, ExtractionEditResultPacket.class, ExtractionEditResultPacket::encode, ExtractionEditResultPacket::decode,
                ExtractionEditResultPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, EnderUnlinkPacket.class, EnderUnlinkPacket::encode, EnderUnlinkPacket::decode,
                EnderUnlinkPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, DampNullTankClickPacket.class, DampNullTankClickPacket::encode, DampNullTankClickPacket::decode,
                DampNullTankClickPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, DampNullTanksPacket.class, DampNullTanksPacket::encode, DampNullTanksPacket::decode,
                DampNullTanksPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, FilterEditPacket.class, FilterEditPacket::encode, FilterEditPacket::decode,
                FilterEditPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, StoneworksPacket.class, StoneworksPacket::encode, StoneworksPacket::decode,
                StoneworksPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, NullWorkbenchTransferPacket.class, NullWorkbenchTransferPacket::encode, NullWorkbenchTransferPacket::decode,
                NullWorkbenchTransferPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, CraftingTransferPacket.class, CraftingTransferPacket::encode, CraftingTransferPacket::decode,
                CraftingTransferPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id, ExtendedSlotPacket.class, ExtendedSlotPacket::encode, ExtendedSlotPacket::decode,
                ExtendedSlotPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
}
