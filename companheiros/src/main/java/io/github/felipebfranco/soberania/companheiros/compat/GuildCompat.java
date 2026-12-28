package io.github.felipebfranco.soberania.companheiros.compat;

import com.tensura_guild.data.GuildPartyWorldData;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.UUID;

/** Only touched when the Tensura guild is installed. The guild itself is one for the whole server; only the groups inside it tie people. */
public final class GuildCompat {
    private GuildCompat() {}

    public static boolean sameParty(UUID a, UUID b) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return false;
        for (GuildPartyWorldData.SavedParty party : GuildPartyWorldData.get(server).parties()) {
            if (party.members().contains(a)) return party.members().contains(b);
        }
        return false;
    }
}
