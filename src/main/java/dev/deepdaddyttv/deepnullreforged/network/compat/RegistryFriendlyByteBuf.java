package dev.deepdaddyttv.deepnullreforged.network.compat;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;

/**
 * 1.20.1 buffers carry no registry access; this keeps the newer payload signatures compiling unchanged.
 */
public class RegistryFriendlyByteBuf extends FriendlyByteBuf {
    public RegistryFriendlyByteBuf(ByteBuf source) {
        super(source);
    }

    public RegistryFriendlyByteBuf(ByteBuf source, RegistryAccess ignored) {
        super(source);
    }

    public static RegistryFriendlyByteBuf wrap(FriendlyByteBuf buffer) {
        return buffer instanceof RegistryFriendlyByteBuf registry ? registry : new RegistryFriendlyByteBuf(buffer);
    }
}
