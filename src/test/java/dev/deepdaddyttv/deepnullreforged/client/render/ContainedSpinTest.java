package dev.deepdaddyttv.deepnullreforged.client.render;

import net.minecraft.client.renderer.block.model.ItemTransforms.TransformType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A unit test rather than a GameTest: the render context type is client-only and can't load on the GameTest server. */
class ContainedSpinTest {
    private static final long MILLIS = 5_000L;

    @Test
    void dockedContentsHoldStillWhenDockAnimationIsOff() {
        assertEquals(0.0F, ContainedSpin.degrees(TransformType.NONE, MILLIS, false), "Docked contents don't spin with animation off");
    }

    @Test
    void dockedContentsSpinWhenDockAnimationIsOn() {
        assertTrue(ContainedSpin.degrees(TransformType.NONE, MILLIS, true) > 0.0F, "Docked contents spin with animation on");
    }

    @Test
    void heldNullsKeepSpinning() {
        assertTrue(ContainedSpin.degrees(TransformType.FIRST_PERSON_RIGHT_HAND, MILLIS, false) > 0.0F, "A held Null keeps spinning");
    }
}
