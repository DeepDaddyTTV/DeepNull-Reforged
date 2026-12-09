package dev.deepdaddyttv.deepnullreforged.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageCountDepthTest {
    @Test
    void countsDrawAboveTheItemModelInASlot() {
        // AbstractContainerScreen.renderSlot sets the item renderer's blit offset to 100 on 1.19.2. The item model then
        // sits at 100 + 100, and a block model reaches 50 deeper; vanilla's stack count uses blit offset + 200.
        float blitOffset = 100.0F;
        float deepestModel = blitOffset + 100.0F + 50.0F;
        assertTrue(DeepNullScreen.storageCountDepth(blitOffset) > deepestModel);
        assertEquals(blitOffset + 200.0F, DeepNullScreen.storageCountDepth(blitOffset));
    }
}
