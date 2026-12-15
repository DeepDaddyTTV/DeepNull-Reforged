package dev.deepdaddyttv.deepnullreforged.integration.ftbteams;

import dev.deepdaddyttv.deepnullreforged.compat.fml.ModList;

import java.util.UUID;

/** FTB Teams, when installed: players on the same team share "Members" access to a Null Controller. */
public final class FtbTeamsCompat {
    private static final boolean LOADED = ModList.get() != null && ModList.get().isLoaded("ftbteams");

    private FtbTeamsCompat() {
    }

    public static boolean sameTeam(UUID first, UUID second) {
        if (!LOADED) {
            return false;
        }
        try {
            return Bridge.sameTeam(first, second);
        } catch (LinkageError | RuntimeException error) {
            return false;
        }
    }

    /** Only loaded when FTB Teams is present. */
    private static final class Bridge {
        static boolean sameTeam(UUID first, UUID second) {
            var api = dev.ftb.mods.ftbteams.api.FTBTeamsAPI.api();
            return api != null && api.isManagerLoaded() && api.getManager().arePlayersInSameTeam(first, second);
        }
    }
}
