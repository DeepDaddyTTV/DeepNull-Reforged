package dev.deepdaddyttv.deepnullreforged.player;

import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.CompoundTag;
import dev.deepdaddyttv.deepnullreforged.platform.Constants;
import dev.deepdaddyttv.deepnullreforged.platform.PersistentData;

/** Per-player DeepNull state kept in the player's persistent data; survives death and dimension changes. */
public final class DeepNullPlayerState {
    private static final String ROOT_KEY = "DeepNullPlayerState";
    private static final String GLOBAL_AUTO_PICKUP_ENABLED_KEY = "GlobalAutoPickupEnabled";

    private DeepNullPlayerState() {
    }

    public static boolean isGlobalAutoPickupEnabled(Player player) {
        CompoundTag root = PersistentData.of(player).getCompound(ROOT_KEY);
        return !root.contains(GLOBAL_AUTO_PICKUP_ENABLED_KEY, Constants.NBT.TAG_BYTE) || root.getBoolean(GLOBAL_AUTO_PICKUP_ENABLED_KEY);
    }

    public static void setGlobalAutoPickupEnabled(Player player, boolean enabled) {
        CompoundTag root = PersistentData.of(player).getCompound(ROOT_KEY);
        root.putBoolean(GLOBAL_AUTO_PICKUP_ENABLED_KEY, enabled);
        PersistentData.of(player).put(ROOT_KEY, root);
    }

    public static boolean toggleGlobalAutoPickup(Player player) {
        boolean next = !isGlobalAutoPickupEnabled(player);
        setGlobalAutoPickupEnabled(player, next);
        return next;
    }

    public static void copyForClone(Player original, Player clone) {
        if (PersistentData.of(original).contains(ROOT_KEY, Constants.NBT.TAG_COMPOUND)) {
            PersistentData.of(clone).put(ROOT_KEY, PersistentData.of(original).getCompound(ROOT_KEY).copy());
        }
    }
}
