package dev.deepdaddyttv.deepnullreforged.menu;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.text.ITextComponent;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.entity.player.ServerPlayerEntity;
import javax.annotation.Nullable;

public class DeepNullMenuProvider implements INamedContainerProvider {
    private final ItemStack stack;
    private final Hand hand;
    private final DeepNullTier tier;

    public DeepNullMenuProvider(ItemStack stack, Hand hand, DeepNullTier tier) {
        this.stack = stack;
        this.hand = hand;
        this.tier = tier;
    }

    @Override
    public ITextComponent getDisplayName() {
        return stack.getHoverName();
    }

    @Nullable
    @Override
    public Container createMenu(int id, PlayerInventory inventory, PlayerEntity player) {
        DeepNullItemHandler handler = ((DeepNullItem) stack.getItem()).createHandler(stack);
        return new DeepNullMenu(id, inventory, handler, hand, tier);
    }

    /** Opens the docked DeepNull's storage screen; the client finds the Null through the dock's position. */
    public static void openDock(ServerPlayerEntity player, final DeepNullDockBlockEntity dock) {
        final ItemStack docked = dock.getNull();
        if (docked.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DampNullItem) {
            DampNullMenu.openDocked(player, dock);
            return;
        }
        if (!(docked.getItem() instanceof DeepNullItem)) return;
        final DeepNullTier tier = ((DeepNullItem) docked.getItem()).getTier();
        net.minecraftforge.fml.network.NetworkHooks.openGui(player, new INamedContainerProvider() {
            @Override
            public ITextComponent getDisplayName() {
                return new TranslationTextComponent("block.deepnullreforged.deepnull_dock");
            }

            @Override
            public Container createMenu(int id, PlayerInventory inventory, PlayerEntity opener) {
                return DeepNullMenu.forDock(id, inventory, ((DeepNullItem) docked.getItem()).createHandler(docked), tier, dock.getBlockPos());
            }
        }, buffer -> {
            buffer.writeByte(DeepNullMenu.DOCK_SOURCE);
            buffer.writeByte(tier.id());
            buffer.writeBlockPos(dock.getBlockPos());
        });
    }
}
