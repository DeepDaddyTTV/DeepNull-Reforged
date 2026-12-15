package dev.deepdaddyttv.deepnullreforged.block;

import net.minecraft.core.Direction;

/**
 * A Docking Station's faces, named from the dock's point of view. Front is the face the Null sits on and Back is the
 * side the dock is mounted on. Top, Bottom, Left and Right are as seen when looking at the Front: up, down, left and
 * right for a wall dock; for a floor or ceiling dock, Top is the direction the player faced when placing it.
 */
public enum DockFace {
    FRONT, TOP, BOTTOM, LEFT, RIGHT, BACK;

    private static final DockFace[] VALUES = values();

    /** The world direction of this face for a dock facing {@code facing}, with {@code top} as a floor/ceiling dock's Top. */
    public Direction toDirection(Direction facing, Direction top) {
        if (facing.getAxis().isHorizontal()) {
            return switch (this) {
                case FRONT -> facing;
                case BACK -> facing.getOpposite();
                case TOP -> Direction.UP;
                case BOTTOM -> Direction.DOWN;
                case LEFT -> facing.getClockWise();
                case RIGHT -> facing.getCounterClockWise();
            };
        }
        Direction t = top.getAxis().isHorizontal() ? top : Direction.NORTH;
        boolean floor = facing == Direction.UP;
        return switch (this) {
            case FRONT -> facing;
            case BACK -> facing.getOpposite();
            case TOP -> t;
            case BOTTOM -> t.getOpposite();
            case LEFT -> floor ? t.getCounterClockWise() : t.getClockWise();
            case RIGHT -> floor ? t.getClockWise() : t.getCounterClockWise();
        };
    }

    /** The face pointing in world direction {@code direction}. */
    public static DockFace fromDirection(Direction direction, Direction facing, Direction top) {
        for (DockFace face : VALUES) {
            if (face.toDirection(facing, top) == direction) {
                return face;
            }
        }
        return FRONT;
    }

    public String translationKey() {
        return "dn.dock_side.face." + name().toLowerCase(java.util.Locale.ROOT);
    }

    public static DockFace byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : FRONT;
    }
}
