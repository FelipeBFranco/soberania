package io.github.felipebfranco.soberania.bridge.compat;

import com.tensura_guild.data.GuildPartyWorldData;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.TeamRank;
import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.UUID;

/** Whether two players are on the same side, online or not. */
public final class TeamCompat {
    private static final boolean TEAMS = ModList.get().isLoaded("ftbteams");
    private static final boolean GUILD = ModList.get().isLoaded("tensura_guild");

    /** What ties one player to another. */
    public enum Bond {
        NONE("sem vínculo"), TEAM("mesmo time do FTB"), ALLY("aliado do time do FTB"), PARTY("mesmo grupo da guilda");

        public final String words;

        Bond(String words) {
            this.words = words;
        }
    }

    private TeamCompat() {}

    public static Bond bond(UUID a, UUID b) {
        if (TEAMS) {
            if (Teams.same(a, b)) return Bond.TEAM;
            if (Teams.allied(a, b) || Teams.allied(b, a)) return Bond.ALLY;
        }
        return GUILD && Guild.sameParty(a, b) ? Bond.PARTY : Bond.NONE;
    }

    /** Whether they play together, in the same team or in the same group of the guild. An allied team is another group. */
    public static boolean sameGroup(UUID a, UUID b) {
        return TEAMS && Teams.same(a, b) || GUILD && Guild.sameParty(a, b);
    }

    // Only touched when each mod is there.

    private static final class Teams {
        static boolean same(UUID a, UUID b) {
            FTBTeamsAPI.API api = FTBTeamsAPI.api();
            return api.isManagerLoaded() && api.getManager().arePlayersInSameTeam(a, b);
        }

        /** Whether the team of the first one made an ally of the second. Someone only invited is not one yet. */
        static boolean allied(UUID a, UUID b) {
            FTBTeamsAPI.API api = FTBTeamsAPI.api();
            return api.isManagerLoaded() && api.getManager().getTeamForPlayerID(a).filter(team -> team.getRankForPlayer(b) == TeamRank.ALLY).isPresent();
        }
    }

    /**
     * The Free Guild, whose name shows before the players' own, is one and the same for the whole server: everyone who signs up is in it,
     * so it says nothing about who is on whose side. The groups that its members make inside it do.
     */
    private static final class Guild {
        static boolean sameParty(UUID a, UUID b) {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server == null) return false;
            for (GuildPartyWorldData.SavedParty party : GuildPartyWorldData.get(server).parties()) {
                if (party.members().contains(a)) return party.members().contains(b);
            }
            return false;
        }
    }
}
