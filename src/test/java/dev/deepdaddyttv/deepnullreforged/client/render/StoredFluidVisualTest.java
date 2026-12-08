package dev.deepdaddyttv.deepnullreforged.client.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StoredFluidVisualTest {
    @Test
    void tintWithoutAlphaIsDrawnOpaque() {
        assertEquals(new StoredFluidVisual(null, 0xFF32709F), StoredFluidVisual.of(null, 0x32709F));
        assertEquals(new StoredFluidVisual(null, 0x8032709F), StoredFluidVisual.of(null, 0x8032709F));
    }
}
