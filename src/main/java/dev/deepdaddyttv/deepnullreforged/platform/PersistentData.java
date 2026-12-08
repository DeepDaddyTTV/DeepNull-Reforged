package dev.deepdaddyttv.deepnullreforged.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/** Mod data saved with the player, like Forge's persistent entity data. */
public final class PersistentData {
    private PersistentData() {
    }

    public interface Holder {
        CompoundTag deepnull$getPersistentData();
    }

    public static CompoundTag of(Player player) {
        return ((Holder) player).deepnull$getPersistentData();
    }
}
