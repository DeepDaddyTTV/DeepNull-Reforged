package dev.deepdaddyttv.deepnullreforged.network;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.inventory.NullCraftingTransfer;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.crafting.ICraftingRecipe;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.Optional;
import java.util.function.Supplier;

/** JEI's + button on a crafting page: fill the open crafting grid for this recipe from the inventory and carried Nulls. */
public class CraftingTransferPacket {
    final ResourceLocation recipeId;
    final boolean maxTransfer;

    public CraftingTransferPacket(ResourceLocation recipeId, boolean maxTransfer) {
        this.recipeId = recipeId;
        this.maxTransfer = maxTransfer;
    }

    public static void encode(CraftingTransferPacket message, PacketBuffer buffer) {
        buffer.writeResourceLocation(message.recipeId);
        buffer.writeBoolean(message.maxTransfer);
    }

    public static CraftingTransferPacket decode(PacketBuffer buffer) {
        return new CraftingTransferPacket(buffer.readResourceLocation(), buffer.readBoolean());
    }

    public static void handle(final CraftingTransferPacket message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayerEntity player = context.getSender();
            if (player == null || !DeepNullConfig.enableJeiCraftingTransfer() || !player.containerMenu.stillValid(player)) return;
            Optional<? extends IRecipe<?>> recipe = player.level.getRecipeManager().byKey(message.recipeId);
            if (!recipe.isPresent() || !(recipe.get() instanceof ICraftingRecipe)) return;
            NullCraftingTransfer.executeTransfer(player.containerMenu, player, (ICraftingRecipe) recipe.get(), message.maxTransfer);
        });
        context.setPacketHandled(true);
    }
}
