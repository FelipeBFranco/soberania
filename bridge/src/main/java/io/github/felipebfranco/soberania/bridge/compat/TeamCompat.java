package io.github.felipebfranco.soberania.bridge.compat;

import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import net.neoforged.fml.ModList;

import java.util.UUID;

/** Whether two players are in the same FTB team, online or not. */
public final class TeamCompat {
    private static final boolean LOADED = ModList.get().isLoaded("ftbteams");

    private TeamCompat() {}

    public static boolean sameTeam(UUID a, UUID b) {
        return a.equals(b) || LOADED && Teams.same(a, b);
    }

    /** Only touched when the mod is there. */
    private static final class Teams {
        static boolean same(UUID a, UUID b) {
            FTBTeamsAPI.API api = FTBTeamsAPI.api();
            return api.isManagerLoaded() && api.getManager().arePlayersInSameTeam(a, b);
        }
    }
}
