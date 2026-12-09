package dev.deepdaddyttv.deepnullreforged.menu;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.chat.Component;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.platform.Menus;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import javax.annotation.Nullable;

public class DeepNullMenuProvider implements MenuProvider {
    private final ItemStack stack;
    private final InteractionHand hand;
    private final DeepNullTier tier;

    public DeepNullMenuProvider(ItemStack stack, InteractionHand hand, DeepNullTier tier) {
        this.stack = stack;
        this.hand = hand;
        this.tier = tier;
    }

    @Override
    public Component getDisplayName() {
        return stack.getHoverName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        DeepNullItemHandler handler = ((DeepNullItem) stack.getItem()).createHandler(stack);
        return new DeepNullMenu(id, inventory, handler, hand, tier);
    }

    /** Opens the docked DeepNull's storage screen; the client finds the Null through the dock's position. */
    public static void openDock(ServerPlayer player, final DeepNullDockBlockEntity dock) {
        final ItemStack docked = dock.getNull();
        if (docked.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DampNullItem) {
            DampNullMenu.openDocked(player, dock);
            return;
        }
        if (!(docked.getItem() instanceof DeepNullItem)) return;
        final DeepNullTier tier = ((DeepNullItem) docked.getItem()).getTier();
        Menus.open(player, new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return new TranslatableComponent("block.deepnullreforged.deepnull_dock");
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player opener) {
                return DeepNullMenu.forDock(id, inventory, ((DeepNullItem) docked.getItem()).createHandler(docked), tier, dock.getBlockPos());
            }
        }, buffer -> {
            buffer.writeByte(DeepNullMenu.DOCK_SOURCE);
            buffer.writeByte(tier.id());
            buffer.writeBlockPos(dock.getBlockPos());
        });
    }
}
