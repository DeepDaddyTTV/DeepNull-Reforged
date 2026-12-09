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
        double[] out = switch (facing) {
            case UP -> new double[]{cx, cy, cz};
            case DOWN -> new double[]{cx, -cy, -cz};
            case NORTH -> new double[]{cx, cz, -cy};
            case EAST -> new double[]{cy, cz, cx};
            case SOUTH -> new double[]{-cx, cz, cy};
            case WEST -> new double[]{-cy, cz, -cx};
        };
        return new double[]{out[0] + 0.5D, out[1] + 0.5D, out[2] + 0.5D};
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
