package dev.deepdaddyttv.deepnullreforged.block;

/**
 * What one side of a Docking Station does. Push sides are where the dock sends the docked Null's items, energy and
 * generator output on its own. Pull sides let the block there take from the docked Null (hoppers, pipes, storage
 * buses). Any side that is not Disabled accepts items and fluids put in; energy only comes in through Pull sides, so
 * a battery the dock pushes into can't hand the energy straight back. Disabled sides expose nothing at all.
 */
public enum DockSideMode {
    PULL(false, true),
    PUSH(true, false),
    PUSH_PULL(true, true),
    DISABLED(false, false);

    private static final DockSideMode[] VALUES = values();

    private final boolean pushes;
    private final boolean allowsExtract;

    DockSideMode(boolean pushes, boolean allowsExtract) {
        this.pushes = pushes;
        this.allowsExtract = allowsExtract;
    }

    /** The dock sends items, energy and generator output out of this side by itself. */
    public boolean pushes() {
        return pushes;
    }

    /** The block on this side may take from the docked Null. */
    public boolean allowsExtract() {
        return allowsExtract;
    }

    /** The block on this side may put items or fluids into the docked Null. */
    public boolean allowsInsert() {
        return this != DISABLED;
    }

    /** Energy may come in through this side. Pushing sides refuse it, so energy never bounces back and forth. */
    public boolean allowsEnergyIn() {
        return this == PULL;
    }

    public DockSideMode next() {
        return VALUES[(ordinal() + 1) % VALUES.length];
    }

    public DockSideMode previous() {
        return VALUES[(ordinal() + VALUES.length - 1) % VALUES.length];
    }

    public static DockSideMode byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : PULL;
    }
}
