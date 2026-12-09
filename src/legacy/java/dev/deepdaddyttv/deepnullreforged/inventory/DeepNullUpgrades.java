package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraftforge.fml.RegistryObject;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Upgrade rules shared by the Upgrades screen and the off-hand install: one upgrade per slot, by tier. */
public final class DeepNullUpgrades {
    private DeepNullUpgrades() {
    }

    @Nullable
    public static DeepNullUpgradeType typeOf(ItemStack upgrade) {
        return upgrade.getItem() instanceof DeepNullUpgradeItem
                ? DeepNullUpgradeType.byItemId(((DeepNullUpgradeItem) upgrade.getItem()).getUpgradeId()) : null;
    }

    public static ItemStack itemFor(DeepNullUpgradeType type) {
        RegistryObject<Item> item = ModContent.UPGRADES.get(type.itemId());
        return item == null ? ItemStack.EMPTY : new ItemStack(item.get());
    }

    public static boolean isFluidOnly(ItemStack nullStack) {
        return nullStack.getItem() instanceof DampNullItem;
    }

    @Nullable
    public static DeepNullTier tierOf(ItemStack nullStack) {
        if (nullStack.getItem() instanceof DeepNullItem) return ((DeepNullItem) nullStack.getItem()).getTier();
        if (nullStack.getItem() instanceof DampNullItem) return ((DampNullItem) nullStack.getItem()).getTier();
        return null;
    }

    /** The Chemical Upgrade stores Mekanism gases, so it is offered only with Mekanism installed. */
    public static boolean supports(DeepNullTier tier, boolean fluidOnly, DeepNullUpgradeType type) {
        if (type == DeepNullUpgradeType.GAS && !dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismSupport.isLoaded()) return false;
        return type.isSupportedBy(tier, fluidOnly);
    }

    public static boolean has(ItemStack nullStack, DeepNullUpgradeType type) {
        return DeepNullData.hasUpgrade(nullStack, type.itemId());
    }

    /** Deep Energy is a stronger Energy Upgrade in the same slot, so either one gives the Null energy storage. */
    public static boolean hasEnergy(ItemStack nullStack) {
        return has(nullStack, DeepNullUpgradeType.ENERGY) || has(nullStack, DeepNullUpgradeType.DEEP_ENERGY);
    }

    /** The upgrade a slot shows. A Null from before shared slots may hold both of a pair: the stronger one shows first. */
    @Nullable
    public static DeepNullUpgradeType installedAt(ItemStack nullStack, int slot) {
        DeepNullUpgradeType base = null;
        for (DeepNullUpgradeType type : DeepNullUpgradeType.values()) {
            if (type.slot() != slot || !has(nullStack, type)) continue;
            if (!type.isUpgradeScreenRepresentative()) return type;
            base = type;
        }
        return base;
    }

    public static boolean canInstall(ItemStack nullStack, DeepNullUpgradeType type) {
        DeepNullTier tier = tierOf(nullStack);
        return tier != null && supports(tier, isFluidOnly(nullStack), type) && installedAt(nullStack, type.slot()) == null;
    }

    public static boolean install(ItemStack nullStack, DeepNullUpgradeType type) {
        return canInstall(nullStack, type) && DeepNullData.addUpgrade(nullStack, type.itemId());
    }

    /** Installs this upgrade item. An Ender card brings its channel link with it. */
    public static boolean installStack(ItemStack nullStack, ItemStack upgrade) {
        DeepNullUpgradeType type = typeOf(upgrade);
        if (type == null || !install(nullStack, type)) return false;
        if (type == DeepNullUpgradeType.ENDER) EnderLink.onCardInstalled(nullStack, upgrade);
        return true;
    }

    /** Takes an installed upgrade out and returns its item; an Ender card keeps its channel link. */
    public static ItemStack uninstall(ItemStack nullStack, DeepNullUpgradeType type) {
        ItemStack item = itemFor(nullStack, type);
        if (!DeepNullData.removeUpgrade(nullStack, type.itemId())) return ItemStack.EMPTY;
        if (type == DeepNullUpgradeType.ENDER) EnderLink.onCardRemoved(nullStack);
        return item;
    }

    /** The item an installed upgrade shows as: an Ender card carries this Null's channel link. */
    public static ItemStack itemFor(ItemStack nullStack, DeepNullUpgradeType type) {
        ItemStack item = itemFor(type);
        return type == DeepNullUpgradeType.ENDER ? EnderLink.cardFor(nullStack, item) : item;
    }

    /** The Upgrades screen's slots for this Null, in main-line order. */
    public static List<DeepNullUpgradeType> visibleTypes(DeepNullTier tier, boolean fluidOnly) {
        List<DeepNullUpgradeType> types = new ArrayList<DeepNullUpgradeType>();
        for (DeepNullUpgradeType type : DeepNullUpgradeType.values()) {
            if (type.isUpgradeScreenRepresentative() && supports(tier, fluidOnly, type)) types.add(type);
        }
        return types;
    }
}
