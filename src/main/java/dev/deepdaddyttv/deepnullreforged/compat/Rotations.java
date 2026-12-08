package dev.deepdaddyttv.deepnullreforged.compat;

import com.mojang.math.Quaternion;
import com.mojang.math.Vector3f;

/**
 * Rotation helpers matching the arbitrary-axis rotations used on newer versions.
 */
public final class Rotations {
    private Rotations() {
    }

    public static Quaternion axisDegrees(float x, float y, float z, float degrees) {
        Vector3f axis = new Vector3f(x, y, z);
        axis.normalize();
        return axis.rotationDegrees(degrees);
    }
}
