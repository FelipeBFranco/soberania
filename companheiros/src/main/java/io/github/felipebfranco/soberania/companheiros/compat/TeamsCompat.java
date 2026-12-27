package io.github.felipebfranco.soberania.companheiros.compat;

import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;

import java.util.UUID;

/** Only touched when FTB Teams is installed. */
public final class TeamsCompat {
    private TeamsCompat() {}

    public static boolean sameTeam(UUID a, UUID b) {
        FTBTeamsAPI.API api = FTBTeamsAPI.api();
        return api.isManagerLoaded() && api.getManager().arePlayersInSameTeam(a, b);
    }
}
