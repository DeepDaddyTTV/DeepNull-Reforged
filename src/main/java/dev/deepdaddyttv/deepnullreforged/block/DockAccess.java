package dev.deepdaddyttv.deepnullreforged.block;

import dev.deepdaddyttv.deepnullreforged.integration.ftbteams.FtbTeamsCompat;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Who may use a docked Null: open its screen, take it out, change the dock or break it, and link it to their Null
 * Controller. Ender Upgrades they linked at the dock follow it too. Hoppers, pipes and Dock Sides don't ask.
 */
public enum DockAccess {
    /** Only the dock's owner. */
    OWNER,
    /** The dock's owner and the members of the owner's FTB team. */
    TEAM,
    /** Any player. */
    EVERYONE;

    /** Whether {@code user} may use a dock of {@code owner} on this setting. A dock with no owner is open to everyone. */
    public boolean allows(@Nullable UUID owner, @Nullable UUID user) {
        if (owner == null || this == EVERYONE) {
            return true;
        }
        if (user == null) {
            return false;
        }
        return owner.equals(user) || this == TEAM && FtbTeamsCompat.sameTeam(owner, user);
    }

    public static DockAccess byId(int id) {
        DockAccess[] values = values();
        return values[Math.floorMod(id, values.length)];
    }
}
