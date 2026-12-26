package dev.deepdaddyttv.deepnullreforged.controller;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The Null Controller's Card slot: an Ender card whose channel no Null needs any more. Its items can be taken out
 * into the player's inventory, or moved into one of the network's Nulls. Fluids and chemicals stay on the card.
 * A card whose channel ends up empty turns blank.
 */
public final class ControllerCards {
    /** One stored stack of the card's channel, as the screen shows it. */
    public record Entry(int slot, ItemStack item, int count) {
    }

    private ControllerCards() {
    }

    public static @Nullable EnderChannels.Channel channel(NullControllerBlockEntity controller) {
        ItemStack card = controller.getUpgrades().getStackInSlot(NullControllerBlockEntity.CARD_SLOT);
        UUID id = EnderUpgradeItem.getChannel(card);
        EnderChannels channels = EnderChannels.get();
        EnderChannels.Channel channel = id == null || channels == null ? null : channels.channel(id);
        return channel != null && channel.allows(EnderUpgradeItem.linkedBy(card)) ? channel : null;
    }

    public static List<Entry> contents(NullControllerBlockEntity controller) {
        EnderChannels.Channel channel = channel(controller);
        HolderLookup.Provider registries = registries(controller);
        List<Entry> entries = new ArrayList<>();
        if (channel == null || registries == null) {
            return entries;
        }
        NonNullList<ItemStack> stacks = DeepNullInventory.channelItems(registries, channel);
        for (int slot = 0; slot < stacks.size(); slot++) {
            ItemStack stack = stacks.get(slot);
            if (!stack.isEmpty()) {
                entries.add(new Entry(slot, stack.copyWithCount(1), stack.getCount()));
            }
        }
        return entries;
    }

    /** Takes one stack from a channel slot, or as much as the inventory holds when {@code fill}. Returns how many moved. */
    public static int take(ServerPlayer player, NullControllerBlockEntity controller, int slot, boolean fill) {
        EnderChannels.Channel channel = channel(controller);
        HolderLookup.Provider registries = registries(controller);
        if (channel == null || registries == null) {
            return 0;
        }
        NonNullList<ItemStack> stacks = DeepNullInventory.channelItems(registries, channel);
        if (slot < 0 || slot >= stacks.size() || stacks.get(slot).isEmpty()) {
            return 0;
        }
        int moved = give(player, stacks.get(slot), fill);
        if (moved > 0) {
            DeepNullInventory.setChannelItems(registries, channel, stacks);
            afterChange(controller, channel);
        }
        return moved;
    }

    /** Takes everything that fits into the player's inventory. */
    public static int takeAll(ServerPlayer player, NullControllerBlockEntity controller) {
        EnderChannels.Channel channel = channel(controller);
        HolderLookup.Provider registries = registries(controller);
        if (channel == null || registries == null) {
            return 0;
        }
        NonNullList<ItemStack> stacks = DeepNullInventory.channelItems(registries, channel);
        int moved = 0;
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                moved += give(player, stack, true);
            }
        }
        if (moved > 0) {
            DeepNullInventory.setChannelItems(registries, channel, stacks);
            afterChange(controller, channel);
        }
        return moved;
    }

    /** Moves everything that fits into the Null on one of the network's active docks. Leftovers stay on the card. */
    public static int moveInto(NullControllerBlockEntity controller, GlobalPos dockPos) {
        EnderChannels.Channel channel = channel(controller);
        HolderLookup.Provider registries = registries(controller);
        var member = controller.member(dockPos);
        DeepNullDockBlockEntity dock = controller.dockAt(dockPos);
        if (channel == null || registries == null || member.isEmpty() || dock == null
                || controller.stateOf(member.get()) != NullControllerBlockEntity.MemberState.ACTIVE) {
            return 0;
        }
        DeepNullInventory target = dock.createInventory();
        if (target == null || channel.id().equals(target.getEnderChannelId())) {
            return 0;
        }
        Storage<ItemVariant> handler = dock.getStoringItemHandler();
        NonNullList<ItemStack> stacks = DeepNullInventory.channelItems(registries, channel);
        int moved = 0;
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) {
                continue;
            }
            try (var tx = Transaction.openOuter()) {
                int inserted = (int) handler.insert(ItemVariant.of(stack), stack.getCount(), tx);
                tx.commit();
                stack.shrink(inserted);
                moved += inserted;
            }
        }
        if (moved > 0) {
            DeepNullInventory.setChannelItems(registries, channel, stacks);
            afterChange(controller, channel);
        }
        return moved;
    }

    private static int give(ServerPlayer player, ItemStack stored, boolean fill) {
        int moved = 0;
        do {
            int chunk = Math.min(stored.getMaxStackSize(), stored.getCount());
            ItemStack handed = stored.copyWithCount(chunk);
            player.getInventory().add(handed);
            int taken = chunk - handed.getCount();
            stored.shrink(taken);
            moved += taken;
            if (taken < chunk) {
                break;
            }
        } while (fill && !stored.isEmpty());
        if (moved > 0) {
            player.containerMenu.broadcastChanges();
        }
        return moved;
    }

    /** An emptied channel leaves the card blank. The channel itself stays for any Null still on it. */
    private static void afterChange(NullControllerBlockEntity controller, EnderChannels.Channel channel) {
        if (DeepNullInventory.channelEmpty(channel)) {
            ItemStack card = controller.getUpgrades().getStackInSlot(NullControllerBlockEntity.CARD_SLOT).copy();
            EnderUpgradeItem.clearLink(card);
            controller.getUpgrades().setStackInSlot(NullControllerBlockEntity.CARD_SLOT, card);
        }
        controller.setChanged();
    }

    private static @Nullable HolderLookup.Provider registries(NullControllerBlockEntity controller) {
        return controller.getLevel() == null ? null : controller.getLevel().registryAccess();
    }
}
