package io.github.felipebfranco.soberania.bridge.capital;

import dev.ftb.mods.ftbchunks.api.ChunkTeamData;
import dev.ftb.mods.ftbchunks.api.FTBChunksAPI;
import dev.ftb.mods.ftbchunks.api.FTBChunksProperties;
import dev.ftb.mods.ftblibrary.icon.Color4I;
import dev.ftb.mods.ftblibrary.math.ChunkDimPos;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import dev.ftb.mods.ftbteams.api.TeamManager;
import dev.ftb.mods.ftbteams.api.property.PrivacyMode;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.fml.ModList;

import java.util.UUID;

/** Claims the capital for a server team, so that FTB Chunks (and the Tensura bridge to it) keeps it standing. */
final class CapitalProtection {
    static final int MARGIN = 64;
    private static final UUID TEAM_ID = UUID.nameUUIDFromBytes("soberania:capital".getBytes(java.nio.charset.StandardCharsets.UTF_8));

    private CapitalProtection() {}

    /** Safe to call on every start: it only claims what is missing. */
    static boolean apply(MinecraftServer server) {
        BoundingBox area = CapitalData.of(server).area(MARGIN);
        if (area == null || !ModList.get().isLoaded("ftbchunks")) return false;
        try {
            Ftb.claim(server, area);
            return true;
        } catch (Exception | LinkageError e) {
            SoberaniaBridge.LOG.error("The capital could not be protected", e);
            return false;
        }
    }

    private static final class Ftb {
        static void claim(MinecraftServer server, BoundingBox area) throws Exception {
            CommandSourceStack source = server.createCommandSourceStack().withSuppressedOutput();
            TeamManager teams = FTBTeamsAPI.api().getManager();
            Team team = teams.getTeamByID(TEAM_ID).orElse(null);
            if (team == null) team = teams.createServerTeam(source, "Capital", "A capital de Soberania", Color4I.rgb(0xD4AF37), TEAM_ID);
            team.setProperty(FTBChunksProperties.ALLOW_PVP, false);
            team.setProperty(FTBChunksProperties.ALLOW_EXPLOSIONS, false);
            team.setProperty(FTBChunksProperties.ALLOW_MOB_GRIEFING, false);
            team.setProperty(FTBChunksProperties.ALLOW_ALL_FAKE_PLAYERS, false);
            team.setProperty(FTBChunksProperties.BLOCK_EDIT_MODE, PrivacyMode.PRIVATE);
            team.setProperty(FTBChunksProperties.NONLIVING_ENTITY_ATTACK_MODE, PrivacyMode.PRIVATE);
            // Doors and people are for everyone.
            team.setProperty(FTBChunksProperties.BLOCK_INTERACT_MODE, PrivacyMode.PUBLIC);
            team.setProperty(FTBChunksProperties.ENTITY_INTERACT_MODE, PrivacyMode.PUBLIC);
            team.setProperty(FTBChunksProperties.CLAIM_VISIBILITY, PrivacyMode.PUBLIC);
            team.markDirty();

            ChunkTeamData data = FTBChunksAPI.api().getManager().getOrCreateData(team);
            int width = (area.maxX() >> 4) - (area.minX() >> 4) + 1;
            int length = (area.maxZ() >> 4) - (area.minZ() >> 4) + 1;
            data.setExtraClaimChunks(width * length);
            int claimed = 0;
            int refused = 0;
            for (int x = area.minX() >> 4; x <= area.maxX() >> 4; x++) {
                for (int z = area.minZ() >> 4; z <= area.maxZ() >> 4; z++) {
                    ChunkDimPos pos = new ChunkDimPos(Level.OVERWORLD, x, z);
                    if (FTBChunksAPI.api().getManager().getChunk(pos) != null) continue;
                    if (data.claim(source, pos, false).isSuccess()) claimed++;
                    else refused++;
                }
            }
            SoberaniaBridge.LOG.info("Capital protection: {} chunks claimed now, {} refused, {} in total", claimed, refused, data.getClaimedChunks().size());
        }
    }
}
