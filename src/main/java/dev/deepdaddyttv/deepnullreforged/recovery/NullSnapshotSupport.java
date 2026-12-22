package dev.deepdaddyttv.deepnullreforged.recovery;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class NullSnapshotSupport {
    private static final String INSTANCE_ID_TAG = "DeepNullInstanceId";
    private static final String LAST_SNAPSHOT_TICK_TAG = "DeepNullLastSnapshotTick";

    private NullSnapshotSupport() {
    }

    public static boolean isSupported(ItemStack stack) {
        return NullSnapshotType.fromStack(stack) != null;
    }

    public static UUID ensureInstanceId(ItemStack stack) {
        UUID existing = getInstanceId(stack);
        if (existing != null) {
            return existing;
        }
        UUID created = UUID.randomUUID();
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putUUID(INSTANCE_ID_TAG, created));
        return created;
    }

    public static UUID getInstanceId(ItemStack stack) {
        CompoundTag root = customTag(stack);
        return root.hasUUID(INSTANCE_ID_TAG) ? root.getUUID(INSTANCE_ID_TAG) : null;
    }

    public static void tickAutoSnapshot(ServerPlayer player, ItemStack stack) {
        NullSnapshotType type = NullSnapshotType.fromStack(stack);
        if (type == null) {
            return;
        }
        long now = player.serverLevel().getServer().overworld().getGameTime();
        long lastSnapshotTick = lastSnapshotTick(stack);
        if (now - lastSnapshotTick < DeepNullConfig.getNullSnapshotIntervalTicks()) {
            return;
        }
        forceSnapshot(player, stack);
    }

    public static SnapshotOutcome forceSnapshot(ServerPlayer player, ItemStack stack) {
        NullSnapshotType type = NullSnapshotType.fromStack(stack);
        if (type == null) {
            return SnapshotOutcome.unsupported();
        }
        UUID instanceId = ensureInstanceId(stack);
        long now = player.serverLevel().getServer().overworld().getGameTime();
        CompoundTag payload = payload(stack, type);
        NullSnapshotSavedData.SnapshotResult result = NullSnapshotSavedData.get(player.serverLevel()).store(instanceId, type, payload, now);
        updateLastSnapshotTick(stack, now);
        return new SnapshotOutcome(type, instanceId, result.stored(), result.historySize(), now, Component.empty());
    }

    public static RestoreOutcome restore(ServerPlayer player, ItemStack stack, boolean previous) {
        NullSnapshotType type = NullSnapshotType.fromStack(stack);
        if (type == null) {
            return RestoreOutcome.unsupported();
        }
        UUID instanceId = getInstanceId(stack);
        if (instanceId == null) {
            return RestoreOutcome.missing(type);
        }
        NullSnapshotSavedData data = NullSnapshotSavedData.get(player.serverLevel());
        Optional<NullSnapshotSavedData.Entry> entry = previous ? data.previous(instanceId) : data.latest(instanceId);
        if (entry.isEmpty()) {
            return RestoreOutcome.missing(type);
        }
        applyPayload(stack, entry.get().type(), entry.get().payload());
        updateLastSnapshotTick(stack, player.serverLevel().getServer().overworld().getGameTime());
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        return new RestoreOutcome(entry.get().type(), instanceId, entry.get().gameTime(), true);
    }

    public static List<NullSnapshotSavedData.Entry> snapshots(ServerPlayer player, ItemStack stack) {
        UUID instanceId = getInstanceId(stack);
        if (instanceId == null) {
            return List.of();
        }
        return NullSnapshotSavedData.get(player.serverLevel()).snapshots(instanceId);
    }

    private static CompoundTag payload(ItemStack stack, NullSnapshotType type) {
        CompoundTag customTag = customTag(stack);
        if (!customTag.contains(type.rootTag(), Tag.TAG_COMPOUND)) {
            return new CompoundTag();
        }
        return customTag.getCompound(type.rootTag()).copy();
    }

    private static void applyPayload(ItemStack stack, NullSnapshotType type, CompoundTag payload) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put(type.rootTag(), payload.copy()));
    }

    private static long lastSnapshotTick(ItemStack stack) {
        CompoundTag tag = customTag(stack);
        return tag.contains(LAST_SNAPSHOT_TICK_TAG, Tag.TAG_ANY_NUMERIC) ? tag.getLong(LAST_SNAPSHOT_TICK_TAG) : Long.MIN_VALUE / 4L;
    }

    private static void updateLastSnapshotTick(ItemStack stack, long tick) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putLong(LAST_SNAPSHOT_TICK_TAG, tick));
    }

    private static CompoundTag customTag(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public record SnapshotOutcome(
            NullSnapshotType type,
            UUID instanceId,
            boolean stored,
            int historySize,
            long gameTime,
            Component message
    ) {
        private static SnapshotOutcome unsupported() {
            return new SnapshotOutcome(null, null, false, 0, 0L, Component.literal("Held item does not support DeepNull snapshots."));
        }
    }

    public record RestoreOutcome(NullSnapshotType type, UUID instanceId, long restoredGameTime, boolean restored) {
        private static RestoreOutcome unsupported() {
            return new RestoreOutcome(null, null, 0L, false);
        }

        private static RestoreOutcome missing(NullSnapshotType type) {
            return new RestoreOutcome(type, null, 0L, false);
        }
    }
}
