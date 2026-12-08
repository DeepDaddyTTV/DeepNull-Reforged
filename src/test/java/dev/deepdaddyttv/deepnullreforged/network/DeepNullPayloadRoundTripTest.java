package dev.deepdaddyttv.deepnullreforged.network;

import io.netty.buffer.Unpooled;
import dev.deepdaddyttv.deepnullreforged.compat.network.StreamCodec;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeepNullPayloadRoundTripTest {
    @Test
    void storageActionPacketsRoundTripEveryField() {
        DeepNullPayloads.StorageActionRequestPayload request = new DeepNullPayloads.StorageActionRequestPayload(19, 441L, 2, 1, 3, 8);
        DeepNullPayloads.StorageActionResultPayload result = new DeepNullPayloads.StorageActionResultPayload(19, 441L, 2, 1, 3, 8, true);

        assertEquals(request, roundTrip(DeepNullPayloads.StorageActionRequestPayload.STREAM_CODEC, request));
        assertEquals(result, roundTrip(DeepNullPayloads.StorageActionResultPayload.STREAM_CODEC, result));
    }

    @Test
    void extractionEditPacketsRoundTripEveryField() {
        DeepNullPayloads.ExtractionEditBeginPayload begin = new DeepNullPayloads.ExtractionEditBeginPayload(7, 22L, 4, true);
        DeepNullPayloads.ExtractionEditSetPayload set = new DeepNullPayloads.ExtractionEditSetPayload(7, 22L, 6, 37);
        DeepNullPayloads.ExtractionEditResultPayload result = new DeepNullPayloads.ExtractionEditResultPayload(7, 22L, 0, true, 6, 7);

        assertEquals(begin, roundTrip(DeepNullPayloads.ExtractionEditBeginPayload.STREAM_CODEC, begin));
        assertEquals(set, roundTrip(DeepNullPayloads.ExtractionEditSetPayload.STREAM_CODEC, set));
        assertEquals(result, roundTrip(DeepNullPayloads.ExtractionEditResultPayload.STREAM_CODEC, result));
    }

    private static <T> T roundTrip(StreamCodec<? super FriendlyByteBuf, T> codec, T value) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            codec.encode(buffer, value);
            return codec.decode(buffer);
        } finally {
            buffer.release();
        }
    }
}
