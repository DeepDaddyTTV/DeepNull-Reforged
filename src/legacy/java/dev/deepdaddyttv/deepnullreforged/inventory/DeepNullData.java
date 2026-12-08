package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.StringNBT;
import net.minecraftforge.common.util.Constants;

public final class DeepNullData {
    private static final String UPGRADES = "DeepNullUpgrades";

    private DeepNullData() {
    }

    public static boolean hasUpgrade(ItemStack stack, String id) {
        CompoundNBT tag = stack.getTag();
        if (tag == null) return false;
        ListNBT upgrades = tag.getList(UPGRADES, Constants.NBT.TAG_STRING);
        for (int i = 0; i < upgrades.size(); i++) {
            if (id.equals(upgrades.getString(i))) return true;
        }
        return false;
    }

    public static boolean addUpgrade(ItemStack stack, String id) {
        if (hasUpgrade(stack, id)) return false;
        ListNBT upgrades = stack.getOrCreateTag().getList(UPGRADES, Constants.NBT.TAG_STRING);
        upgrades.add(StringNBT.valueOf(id));
        stack.getOrCreateTag().put(UPGRADES, upgrades);
        return true;
    }

    public static boolean removeUpgrade(ItemStack stack, String id) {
        CompoundNBT tag = stack.getTag();
        if (tag == null) return false;
        ListNBT upgrades = tag.getList(UPGRADES, Constants.NBT.TAG_STRING);
        for (int i = 0; i < upgrades.size(); i++) {
            if (id.equals(upgrades.getString(i))) {
                upgrades.remove(i);
                if (upgrades.isEmpty()) tag.remove(UPGRADES); else tag.put(UPGRADES, upgrades);
                return true;
            }
        }
        return false;
    }

    public static final String AUTO_PICKUP = "AutoPickup";
    public static final String AUTO_FEEDING = "AutoFeeding";
    public static final String AUTO_SMELTING = "AutoSmelting";

    /** Per-Null auto-pickup; unset Nulls follow the common config default. */
    public static boolean isAutoPickupEnabled(ItemStack stack) {
        return flag(stack, AUTO_PICKUP, DeepNullConfig.defaultAutoPickupEnabled());
    }

    public static boolean isAutoFeedingEnabled(ItemStack stack) {
        return flag(stack, AUTO_FEEDING, DeepNullConfig.defaultAutoFeedingEnabled());
    }

    public static boolean isAutoSmeltingEnabled(ItemStack stack) {
        return flag(stack, AUTO_SMELTING, DeepNullConfig.defaultAutoSmeltingEnabled());
    }

    public static void setFlag(ItemStack stack, String key, boolean value) {
        stack.getOrCreateTag().putBoolean(key, value);
    }

    private static boolean flag(ItemStack stack, String key, boolean fallback) {
        CompoundNBT tag = stack.getTag();
        return tag != null && tag.contains(key, Constants.NBT.TAG_BYTE) ? tag.getBoolean(key) : fallback;
    }

    public static ListNBT upgrades(ItemStack stack) {
        return stack.getOrCreateTag().getList(UPGRADES, Constants.NBT.TAG_STRING);
    }
}
