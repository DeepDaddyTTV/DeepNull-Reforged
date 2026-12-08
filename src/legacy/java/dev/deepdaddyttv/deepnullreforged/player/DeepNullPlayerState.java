package dev.deepdaddyttv.deepnullreforged.player;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraftforge.common.util.Constants;

/** Per-player DeepNull state kept in Forge persistent data; survives death and dimension changes. */
public final class DeepNullPlayerState {
    private static final String ROOT_KEY = "DeepNullPlayerState";
    private static final String GLOBAL_AUTO_PICKUP_ENABLED_KEY = "GlobalAutoPickupEnabled";

    private DeepNullPlayerState() {
    }

    public static boolean isGlobalAutoPickupEnabled(PlayerEntity player) {
        CompoundNBT root = player.getPersistentData().getCompound(ROOT_KEY);
        return !root.contains(GLOBAL_AUTO_PICKUP_ENABLED_KEY, Constants.NBT.TAG_BYTE) || root.getBoolean(GLOBAL_AUTO_PICKUP_ENABLED_KEY);
    }

    public static void setGlobalAutoPickupEnabled(PlayerEntity player, boolean enabled) {
        CompoundNBT root = player.getPersistentData().getCompound(ROOT_KEY);
        root.putBoolean(GLOBAL_AUTO_PICKUP_ENABLED_KEY, enabled);
        player.getPersistentData().put(ROOT_KEY, root);
    }

    public static boolean toggleGlobalAutoPickup(PlayerEntity player) {
        boolean next = !isGlobalAutoPickupEnabled(player);
        setGlobalAutoPickupEnabled(player, next);
        return next;
    }

    public static void copyForClone(PlayerEntity original, PlayerEntity clone) {
        if (original.getPersistentData().contains(ROOT_KEY, Constants.NBT.TAG_COMPOUND)) {
            clone.getPersistentData().put(ROOT_KEY, original.getPersistentData().getCompound(ROOT_KEY).copy());
        }
    }
}
