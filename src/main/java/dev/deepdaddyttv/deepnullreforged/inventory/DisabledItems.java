package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Set;

/**
 * The DeepNull items a server or modpack has turned off with the {@code disabledItems} server option.
 *
 * <p>A disabled item can't be crafted or found in chests, and recipe viewers and the creative tab leave it out. A
 * disabled upgrade can't be installed, and one that is already installed does nothing until it is allowed again; it
 * stays in the Null with its settings. Nulls and blocks that already exist keep working, so nobody loses what is in
 * them. For the same reason a linked Ender card keeps working: its items live on the card's channel.
 */
public final class DisabledItems {
    private DisabledItems() {
    }

    public static boolean isDisabled(ItemStack stack) {
        return !stack.isEmpty() && isDisabled(stack.getItem());
    }

    public static boolean isDisabled(Item item) {
        Set<ResourceLocation> disabled = DeepNullConfig.disabledItems();
        return !disabled.isEmpty() && disabled.contains(BuiltInRegistries.ITEM.getKey(item));
    }

    public static boolean isDisabled(DeepNullUpgradeType type) {
        Set<ResourceLocation> disabled = DeepNullConfig.disabledItems();
        return !disabled.isEmpty() && disabled.contains(DeepNullReforged.id(type.itemId()));
    }

    /** One of each of this mod's items that is turned off, for recipe viewers to leave out. */
    public static List<ItemStack> stacks() {
        return DeepNullConfig.disabledItems().stream()
                .map(BuiltInRegistries.ITEM::get)
                .filter(item -> item != Items.AIR)
                .map(ItemStack::new)
                .toList();
    }

    /**
     * Whether an installed upgrade of this type stops working when it is disabled. An Ender card keeps its channel, or
     * the Null's items would seem to be gone.
     */
    static boolean switchesOff(DeepNullUpgradeType type) {
        return type != DeepNullUpgradeType.ENDER && isDisabled(type);
    }
}
