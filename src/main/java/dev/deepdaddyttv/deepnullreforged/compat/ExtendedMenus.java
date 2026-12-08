package dev.deepdaddyttv.deepnullreforged.compat;

import dev.deepdaddyttv.deepnullreforged.compat.network.StreamCodec;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Fabric API for 1.19.2 opens extended menus with a raw FriendlyByteBuf. These helpers keep the
 * newer typed opening data: a provider returns the data and a StreamCodec writes it.
 */
public final class ExtendedMenus {
    private ExtendedMenus() {
    }

    public static <T extends AbstractContainerMenu, D> ExtendedScreenHandlerType<T> type(
            MenuFactory<T, D> factory, StreamCodec<? super FriendlyByteBuf, D> codec) {
        return new ExtendedScreenHandlerType<>((containerId, inventory, buffer) ->
                factory.create(containerId, inventory, codec.decode(buffer)));
    }

    @FunctionalInterface
    public interface MenuFactory<T extends AbstractContainerMenu, D> {
        T create(int containerId, Inventory inventory, D data);
    }

    public interface Provider<D> extends ExtendedScreenHandlerFactory {
        D getScreenOpeningData(ServerPlayer player);

        StreamCodec<? super FriendlyByteBuf, D> openingDataCodec();

        @Override
        default void writeScreenOpeningData(ServerPlayer player, FriendlyByteBuf buffer) {
            openingDataCodec().encode(buffer, getScreenOpeningData(player));
        }
    }
}
