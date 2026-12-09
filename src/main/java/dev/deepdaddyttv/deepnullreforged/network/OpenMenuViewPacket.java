package dev.deepdaddyttv.deepnullreforged.network;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenuProvider;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullUpgradeMenu;
import dev.deepdaddyttv.deepnullreforged.platform.network.NetworkEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/** Switches an open Null screen between its storage view and its Upgrades view, for the same held or docked Null. */
public final class OpenMenuViewPacket {
    public static final int MAIN = 0;
    public static final int UPGRADES = 1;
    public static final int FILTER = 2;
    public static final int AUTO_SMELT_FILTER = 3;

    private final int view;

    public OpenMenuViewPacket(int view) {
        this.view = view;
    }

    public static void encode(OpenMenuViewPacket message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.view);
    }

    public static OpenMenuViewPacket decode(FriendlyByteBuf buffer) {
        return new OpenMenuViewPacket(buffer.readVarInt());
    }

    public static void handle(final OpenMenuViewPacket message, Supplier<NetworkEvent.Context> contextSupplier) {
        final NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(new Runnable() {
            @Override
            public void run() {
                ServerPlayer player = context.getSender();
                if (player != null) apply(player, message.view);
            }
        });
        context.setPacketHandled(true);
    }

    public static void apply(ServerPlayer player, int view) {
        AbstractContainerMenu open = player.containerMenu;
        // Closing a menu drops what the cursor holds, so the view only changes with an empty cursor.
        if (!player.inventory.getCarried().isEmpty() || !open.stillValid(player)) return;
        BlockPos dockPos;
        InteractionHand hand;
        if (open instanceof DeepNullMenu) {
            dockPos = ((DeepNullMenu) open).getDockPos();
            hand = ((DeepNullMenu) open).getHand();
        } else if (open instanceof dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu) {
            dockPos = ((dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu) open).getDockPos();
            hand = ((dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu) open).getHand();
        } else if (open instanceof dev.deepdaddyttv.deepnullreforged.menu.DeepNullFilterMenu) {
            dockPos = ((dev.deepdaddyttv.deepnullreforged.menu.DeepNullFilterMenu) open).getDockPos();
            hand = ((dev.deepdaddyttv.deepnullreforged.menu.DeepNullFilterMenu) open).getHand();
        } else if (open instanceof DeepNullUpgradeMenu) {
            dockPos = ((DeepNullUpgradeMenu) open).getDockPos();
            hand = ((DeepNullUpgradeMenu) open).getHand();
        } else {
            return;
        }

        DeepNullDockBlockEntity dock = dockPos == null ? null : dock(player, dockPos);
        if (dockPos != null && dock == null) return;
        if (view == FILTER || view == AUTO_SMELT_FILTER) {
            dev.deepdaddyttv.deepnullreforged.menu.DeepNullFilterMenu.open(player, hand, dock, view == AUTO_SMELT_FILTER);
        } else if (view == UPGRADES) {
            if (dock != null) DeepNullUpgradeMenu.openDocked(player, dock); else DeepNullUpgradeMenu.openHeld(player, hand);
        } else if (view == MAIN) {
            ItemStack target = dock != null ? dock.getNull() : player.getItemInHand(hand);
            if (target.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DampNullItem) {
                if (dock != null) dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu.openDocked(player, dock);
                else dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu.openHeld(player, hand);
            } else if (!(target.getItem() instanceof DeepNullItem)) {
                player.closeContainer();
            } else if (dock != null) {
                DeepNullMenuProvider.openDock(player, dock);
            } else {
                ((DeepNullItem) target.getItem()).openMenu(player, hand);
            }
        }
    }

    @Nullable
    private static DeepNullDockBlockEntity dock(ServerPlayer player, BlockPos pos) {
        BlockEntity tile = player.level.getBlockEntity(pos);
        return tile instanceof DeepNullDockBlockEntity ? (DeepNullDockBlockEntity) tile : null;
    }
}
