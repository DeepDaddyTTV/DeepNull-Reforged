package dev.deepdaddyttv.deepnullreforged.block;

/**
 * Who may use a docked Null: open its screen, take it out, change the dock or break it, and link it to their Null
 * Controller. Hoppers, pipes and Dock Sides don't ask.
 */
public enum DockAccess {
    /** Only the dock's owner. */
    OWNER,
    /** The dock's owner and the members of the owner's FTB team. */
    TEAM,
    /** Any player. */
    EVERYONE;

    public static DockAccess byId(int id) {
        DockAccess[] values = values();
        return values[Math.floorMod(id, values.length)];
    }
}
