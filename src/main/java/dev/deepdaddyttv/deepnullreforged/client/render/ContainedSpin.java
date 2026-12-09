package dev.deepdaddyttv.deepnullreforged.client.render;

/** Spin angles for rendered Nulls. No client classes here, so GameTests can check the maths on a server. */
public final class ContainedSpin {
    private ContainedSpin() {
    }

    /** A docked Null turns upright around the vertical axis, one turn every 24 seconds; still, it faces 30 degrees round. */
    public static float dockedNullDegrees(long millis, boolean animateDockedNulls) {
        return animateDockedNulls ? (millis % 24_000L) * 0.015F : 30.0F;
    }
}
