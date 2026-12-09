package dev.deepdaddyttv.deepnullreforged.client.render;

/**
 * How far the item or fluid shown inside a Null has turned. The dock draws its Null with the NONE display
 * transform; when docked Nulls are set not to animate, the contents hold still too. Takes a plain flag rather
 * than the 1.19.2 TransformType, which is client-only, so the server GameTests can check it.
 */
public final class ContainedSpin {
    private ContainedSpin() {
    }

    public static float degrees(boolean docked, long millis, boolean animateDockedNulls) {
        if (docked && !animateDockedNulls) {
            return 0.0F;
        }
        return (millis % 24_000L) * 0.015F;
    }
}
