package dev.deepdaddyttv.deepnullreforged.inventory;

import net.minecraft.network.chat.TranslatableComponent;
import dev.deepdaddyttv.deepnullreforged.compat.Stacks;

import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullUpgradeItem;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;
import org.jetbrains.annotations.Nullable;

/**
 * Installs an upgrade straight into a Null without opening the Upgrades screen: from the off-hand, or by
 * crouch right-clicking a dock. Uses the same rules as the Upgrades screen's slots.
 */
public final class UpgradeInstall {
    private UpgradeInstall() {
    }

    public static boolean isUpgrade(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof DeepNullUpgradeItem;
    }

    /** Installs one of {@code upgrade} into {@code nullStack}. The caller takes the item from the player. */
    public static boolean tryInstall(ItemStack nullStack, ItemStack upgrade, @Nullable RegistryAccess registries, boolean simulate) {
        if (!(nullStack.getItem() instanceof DeepNullItem nullItem) || !(upgrade.getItem() instanceof DeepNullUpgradeItem upgradeItem)) {
            return false;
        }
        DeepNullInventory inventory = new DeepNullInventory(nullItem.tier(), simulate ? nullStack.copy() : nullStack, registries, null);
        IItemHandlerModifiable handler = inventory.getUpgradeHandler();
        int slot = upgradeItem.type().slot();
        if (slot < 0 || slot >= handler.getSlots() || !handler.getStackInSlot(slot).isEmpty() || !handler.isItemValid(slot, upgrade)) {
            return false;
        }
        return handler.insertItem(slot, Stacks.copyWithCount(upgrade, 1), simulate).isEmpty();
    }

    public static void tell(Player player, Component message) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.displayClientMessage(message, true);
        }
    }

    public static MutableComponent installedMessage(ItemStack upgrade) {
        return new TranslatableComponent("upgrade." + ((DeepNullUpgradeItem) upgrade.getItem()).type().itemId() + ".installed");
    }
}
