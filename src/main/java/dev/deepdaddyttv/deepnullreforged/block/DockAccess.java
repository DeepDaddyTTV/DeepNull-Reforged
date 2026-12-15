package dev.deepdaddyttv.deepnullreforged.block;

/** Who may list and use a docked Null through a Null Controller. */
public enum DockAccess {
    /** Only Controllers owned by the dock's owner. */
    OWNER,
    /** Controllers owned by the dock's owner or a member of the owner's FTB team. */
    TEAM,
    /** Any Controller. */
    EVERYONE;

    public static DockAccess byId(int id) {
        DockAccess[] values = values();
        return values[Math.floorMod(id, values.length)];
    }
}
