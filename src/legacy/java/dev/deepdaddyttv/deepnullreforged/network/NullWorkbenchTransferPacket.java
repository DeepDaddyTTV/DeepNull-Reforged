package dev.deepdaddyttv.deepnullreforged.network;

import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes;
import dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchTransfer;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.function.Supplier;

/** JEI's transfer button on a Null Workbench page: fill the open Workbench's Craft inputs for this result. */
public class NullWorkbenchTransferPacket {
    final ResourceLocation resultItem;

    public NullWorkbenchTransferPacket(ResourceLocation resultItem) {
        this.resultItem = resultItem;
    }

    public static void encode(NullWorkbenchTransferPacket message, PacketBuffer buffer) {
        buffer.writeResourceLocation(message.resultItem);
    }

    public static NullWorkbenchTransferPacket decode(PacketBuffer buffer) {
        return new NullWorkbenchTransferPacket(buffer.readResourceLocation());
    }

    public static void handle(final NullWorkbenchTransferPacket message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayerEntity player = context.getSender();
            if (player == null || !(player.containerMenu instanceof NullWorkbenchMenu) || !player.containerMenu.stillValid(player)) return;
            NullWorkbenchRecipes.CraftRecipe recipe = NullWorkbenchTransfer.findRecipe(message.resultItem);
            if (recipe != null) NullWorkbenchTransfer.executeTransfer((NullWorkbenchMenu) player.containerMenu, player, recipe);
        });
        context.setPacketHandled(true);
    }
}
