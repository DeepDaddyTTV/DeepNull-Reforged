package dev.deepdaddyttv.deepnullreforged.controller;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * One row of the controller screen: a linked dock (with its state) or a dock the last scan found that isn't linked.
 * {@code state} is a {@link NullControllerBlockEntity.MemberState} ordinal, or -1 for an unlinked dock.
 */
public record ControllerMemberView(BlockPos pos, String name, int state, int priority, boolean mayExtract, ItemStack icon) {
    public static final int UNLINKED = -1;

    public static final StreamCodec<RegistryFriendlyByteBuf, ControllerMemberView> STREAM_CODEC = StreamCodec.of(
            (buf, view) -> {
                buf.writeBlockPos(view.pos);
                buf.writeUtf(view.name, 64);
                buf.writeVarInt(view.state + 1);
                buf.writeVarInt(view.priority);
                buf.writeBoolean(view.mayExtract);
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, view.icon);
            },
            buf -> new ControllerMemberView(buf.readBlockPos(), buf.readUtf(64), buf.readVarInt() - 1, buf.readVarInt(),
                    buf.readBoolean(), ItemStack.OPTIONAL_STREAM_CODEC.decode(buf)));

    public static final StreamCodec<RegistryFriendlyByteBuf, java.util.List<ControllerMemberView>> LIST_CODEC =
            STREAM_CODEC.apply(ByteBufCodecs.list(512));

    public boolean linked() {
        return state != UNLINKED;
    }

    public boolean active() {
        return state == NullControllerBlockEntity.MemberState.ACTIVE.ordinal();
    }
}
