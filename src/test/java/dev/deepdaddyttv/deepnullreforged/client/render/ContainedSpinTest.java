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

    @Test
    void dockedNullTurnsSteadilyWithAnimationOn() {
        assertTrue(ContainedSpin.dockedNullDegrees(2_000L, true) > ContainedSpin.dockedNullDegrees(1_000L, true), "A docked Null turns steadily with animation on");
    }

    @Test
    void dockedNullHoldsStillWithAnimationOff() {
        assertEquals(ContainedSpin.dockedNullDegrees(2_000L, false), ContainedSpin.dockedNullDegrees(9_000L, false), "and holds still with it off");
    }
}
