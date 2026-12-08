package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.compat.DeepNullChannel;
import dev.deepdaddyttv.deepnullreforged.compat.GameTestAsserts;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.network.ICustomPacket;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.simple.SimpleChannel;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.Optional;

/**
 * Checks the DeepNull channel the way Forge checks a received packet: the discriminator written for each direction
 * must point at a registration that accepts that direction, or the receiver drops the player with "Illegal packet".
 */
@GameTestHolder(DeepNullReforged.MODID)
@PrefixGameTestTemplate(false)
public final class NetworkChannelGameTests {
    private NetworkChannelGameTests() {
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void channel_accepts_packets_in_both_directions(GameTestHelper helper) throws ReflectiveOperationException {
        SimpleChannel channel = DeepNullChannel.channel().orElseThrow();
        var envelope = new DeepNullChannel.Envelope(new DeepNullPayloads.StorageActionRequestPayload(19, 441L, 2, 1, 3, 8));
        for (NetworkDirection direction : new NetworkDirection[]{NetworkDirection.PLAY_TO_SERVER, NetworkDirection.PLAY_TO_CLIENT}) {
            ICustomPacket<?> packet = (ICustomPacket<?>) channel.toVanillaPacket(envelope, direction);
            FriendlyByteBuf data = packet.getInternalData();
            short discriminator = data.readUnsignedByte();
            Optional<?> accepted = registeredDirection(channel, discriminator);
            GameTestAsserts.assertTrue(helper, accepted.isEmpty() || accepted.get() == direction,
                    "A " + direction + " DeepNull packet uses discriminator " + discriminator + ", which only accepts " + accepted);
        }
        helper.succeed();
    }

    /** The direction Forge's IndexedMessageCodec enforces for a discriminator (empty means any direction). */
    private static Optional<?> registeredDirection(SimpleChannel channel, short discriminator) throws ReflectiveOperationException {
        Object codec = field(SimpleChannel.class, "indexedCodec").get(channel);
        Map<?, ?> byIndex = (Map<?, ?>) field(codec.getClass(), "indicies").get(codec);
        Object handler = byIndex.get(discriminator);
        if (handler == null) {
            throw new IllegalStateException("No DeepNull registration for discriminator " + discriminator);
        }
        return (Optional<?>) field(handler.getClass(), "networkDirection").get(handler);
    }

    private static Field field(Class<?> owner, String name) throws NoSuchFieldException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}
