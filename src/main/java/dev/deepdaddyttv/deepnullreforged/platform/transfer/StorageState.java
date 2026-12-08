package dev.deepdaddyttv.deepnullreforged.platform.transfer;

import net.minecraft.nbt.CompoundTag;

/** Saves and restores the NBT that backs a handler, so Transfer API transactions can roll back. */
public interface StorageState {
    /** A copy of the backing state. Never null: the Transfer API rejects null snapshots. */
    CompoundTag capture();

    void restore(CompoundTag snapshot);

    void commit();
}
