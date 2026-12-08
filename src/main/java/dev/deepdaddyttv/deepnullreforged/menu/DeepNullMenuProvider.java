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
}
