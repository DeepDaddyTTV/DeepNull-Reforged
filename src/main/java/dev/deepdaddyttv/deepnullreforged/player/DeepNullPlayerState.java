package dev.deepdaddyttv.deepnullreforged.player;

import net.minecraft.world.entity.player.Player;

/**
 * Per-player DeepNull settings. Fabric API for 1.19.2 has no data attachments, so the value lives
 * on the player (PlayerMixin) and is saved in the player's NBT.
 */
public final class DeepNullPlayerState {
    public static final String GLOBAL_AUTO_PICKUP_TAG = "deepnullreforged:global_auto_pickup_enabled";

    private DeepNullPlayerState() {
    }

    public static void initialize() {
    }

    public static boolean isGlobalAutoPickupEnabled(Player player) {
        return holder(player).deepnullreforged$isGlobalAutoPickupEnabled();
    }

    public static void setGlobalAutoPickupEnabled(Player player, boolean enabled) {
        holder(player).deepnullreforged$setGlobalAutoPickupEnabled(enabled);
    }

    public static boolean toggleGlobalAutoPickup(Player player) {
        boolean next = !isGlobalAutoPickupEnabled(player);
        setGlobalAutoPickupEnabled(player, next);
        return next;
    }

    public static void copyForClone(Player original, Player clone) {
        setGlobalAutoPickupEnabled(clone, isGlobalAutoPickupEnabled(original));
    }

    private static Holder holder(Player player) {
        return (Holder) player;
    }

    public interface Holder {
        boolean deepnullreforged$isGlobalAutoPickupEnabled();

        void deepnullreforged$setGlobalAutoPickupEnabled(boolean enabled);
    }
}
