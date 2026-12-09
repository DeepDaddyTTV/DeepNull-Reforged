package dev.deepdaddyttv.deepnullreforged.block;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * Turns the dock from its floor pose (pointing UP) to the other five facings, the same way the blockstate
 * turns the model: DOWN is x=180, NORTH x=90, EAST x=90 y=90, SOUTH x=90 y=180, WEST x=90 y=270.
 */
public final class DockFacing {
    private DockFacing() {
    }

    public static Map<Direction, VoxelShape> shapes(VoxelShape up) {
        Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
        for (Direction facing : Direction.values()) {
            shapes.put(facing, turn(up, facing));
        }
        return shapes;
    }

    /** Where a point of the floor pose (block units, 0..1) ends up for {@code facing}. */
    public static double[] turnPoint(double x, double y, double z, Direction facing) {
        double cx = x - 0.5D;
        double cy = y - 0.5D;
        double cz = z - 0.5D;
        double[] out;
        switch (facing) {
            case DOWN: out = new double[]{cx, -cy, -cz}; break;
            case NORTH: out = new double[]{cx, cz, -cy}; break;
            case EAST: out = new double[]{cy, cz, cx}; break;
            case SOUTH: out = new double[]{-cx, cz, cy}; break;
            case WEST: out = new double[]{-cy, cz, -cx}; break;
            default: out = new double[]{cx, cy, cz}; break;
        }
        return new double[]{out[0] + 0.5D, out[1] + 0.5D, out[2] + 0.5D};
    }

    /**
     * The same turn as {@link #turnPoint}, about the block centre, as quaternion components {i, j, k, r} for the
     * renderer's pose. Plain math, so the server can check it too.
     */
    public static float[] rotation(Direction facing) {
        if (facing == Direction.UP) return new float[]{0.0F, 0.0F, 0.0F, 1.0F};
        if (facing == Direction.DOWN) return new float[]{1.0F, 0.0F, 0.0F, 0.0F};
        double yaw;
        switch (facing) {
            case EAST: yaw = -90.0D; break;
            case SOUTH: yaw = 180.0D; break;
            case WEST: yaw = 90.0D; break;
            default: yaw = 0.0D; break;
        }
        // Tip the cradle over to face north (-90 degrees round X), then turn it round Y to the wall's side.
        double half = Math.toRadians(yaw) / 2.0D, s = Math.sqrt(0.5D);
        float cy = (float) (Math.cos(half) * s), sy = (float) (Math.sin(half) * s);
        return new float[]{-cy, sy, sy, cy};
    }

    /** Applies {@link #rotation} to a vector, the way the renderer's pose does. */
    public static double[] rotate(float[] q, double x, double y, double z) {
        double qi = q[0], qj = q[1], qk = q[2], qr = q[3];
        // v' = v + 2r(u x v) + 2u x (u x v), with u the vector part.
        double tx = 2.0D * (qj * z - qk * y), ty = 2.0D * (qk * x - qi * z), tz = 2.0D * (qi * y - qj * x);
        return new double[]{x + qr * tx + (qj * tz - qk * ty), y + qr * ty + (qk * tx - qi * tz), z + qr * tz + (qi * ty - qj * tx)};
    }

    private static VoxelShape turn(VoxelShape up, Direction facing) {
        if (facing == Direction.UP) {
            return up;
        }
        VoxelShape[] result = {Shapes.empty()};
        up.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) -> {
            double[] a = turnPoint(minX, minY, minZ, facing);
            double[] b = turnPoint(maxX, maxY, maxZ, facing);
            result[0] = Shapes.or(result[0], Shapes.box(
                    Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.min(a[2], b[2]),
                    Math.max(a[0], b[0]), Math.max(a[1], b[1]), Math.max(a[2], b[2])));
        });
        return result[0].optimize();
    }
}
