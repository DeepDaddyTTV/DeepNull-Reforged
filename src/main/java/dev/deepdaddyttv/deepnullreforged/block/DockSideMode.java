package dev.deepdaddyttv.deepnullreforged.block;

/**
 * What one face of a Docking Station does. Every face that is not Blocked lets the block there put things in and
 * take things out (hoppers, pipes, storage buses). On top of that, Pull faces make the dock pull items, fluids and
 * energy in from the block there on its own, and Push faces make it push them out. Blocked faces expose nothing.
 */
public enum DockSideMode {
    NEUTRAL(false, false, 0xFF7A7A7A),
    PULL(false, true, 0xFF3F8EE6),
    PUSH(true, false, 0xFFE8892B),
    PUSH_PULL(true, true, 0xFF9B4FD6),
    BLOCKED(false, false, 0xFF3A3A3A);

    private static final DockSideMode[] VALUES = values();

    private final boolean pushes;
    private final boolean pulls;
    private final int color;

    DockSideMode(boolean pushes, boolean pulls, int color) {
        this.pushes = pushes;
        this.pulls = pulls;
        this.color = color;
    }

    /** The dock pushes out of this face by itself. */
    public boolean pushes() {
        return pushes;
    }

    /** The dock pulls in through this face by itself. */
    public boolean pulls() {
        return pulls;
    }

    /** The block on this face may put things in and take things out. */
    public boolean isOpen() {
        return this != BLOCKED;
    }

    /**
     * Energy may be put in through this face. Pushing faces refuse it, so a battery the dock pushes into can't hand
     * the energy straight back.
     */
    public boolean allowsEnergyIn() {
        return this == NEUTRAL || this == PULL;
    }

    /** The dock pulls energy in through this face. Push/Pull faces only push energy, so it never goes in a loop. */
    public boolean pullsEnergy() {
        return this == PULL;
    }

    /** The face's colour in the Dock Sides panel. */
    public int color() {
        return color;
    }

    public String translationKey() {
        return "dn.dock_side.mode." + name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Click order in the Dock Sides panel. Saved data uses the declaration order, so that order must not change. */
    public static final DockSideMode[] CYCLE = {PUSH, PULL, PUSH_PULL, NEUTRAL, BLOCKED};

    private int cycleIndex() {
        for (int i = 0; i < CYCLE.length; i++) {
            if (CYCLE[i] == this) {
                return i;
            }
        }
        return 0;
    }

    public DockSideMode next() {
        return CYCLE[(cycleIndex() + 1) % CYCLE.length];
    }

    public DockSideMode previous() {
        return CYCLE[(cycleIndex() + CYCLE.length - 1) % CYCLE.length];
    }

    public static DockSideMode byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : NEUTRAL;
    }
}
