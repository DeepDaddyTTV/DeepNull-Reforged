package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import dev.deepdaddyttv.deepnullreforged.platform.Constants;

public final class DeepNullData {
    private static final String UPGRADES = "DeepNullUpgrades";

    private DeepNullData() {
    }

    public static boolean hasUpgrade(ItemStack stack, String id) {
        CompoundTag tag = stack.getTag();
        if (tag == null) return false;
        ListTag upgrades = tag.getList(UPGRADES, Constants.NBT.TAG_STRING);
        for (int i = 0; i < upgrades.size(); i++) {
            if (id.equals(upgrades.getString(i))) return true;
        }
        return false;
    }

    public static boolean addUpgrade(ItemStack stack, String id) {
        if (hasUpgrade(stack, id)) return false;
        ListTag upgrades = stack.getOrCreateTag().getList(UPGRADES, Constants.NBT.TAG_STRING);
        upgrades.add(StringTag.valueOf(id));
        stack.getOrCreateTag().put(UPGRADES, upgrades);
        return true;
    }

    public static boolean removeUpgrade(ItemStack stack, String id) {
        CompoundTag tag = stack.getTag();
        if (tag == null) return false;
        ListTag upgrades = tag.getList(UPGRADES, Constants.NBT.TAG_STRING);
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
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(key, Constants.NBT.TAG_BYTE) ? tag.getBoolean(key) : fallback;
    }

    public static ListTag upgrades(ItemStack stack) {
        return stack.getOrCreateTag().getList(UPGRADES, Constants.NBT.TAG_STRING);
    }
}
