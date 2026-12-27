package io.github.felipebfranco.soberania.bridge.capital;

import com.google.gson.Gson;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.network.CapitalSitePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * The floating signs that say what is where. They are neither blocks nor entities: the server only says where the city stands and each
 * player's game draws them, so there is nothing in the world to break, push, clean away or bring twice.
 * The places come from {@code tools/capital/letreiros.py}; the words, from the language files.
 */
public final class CapitalSigns {
    /** {@code tipo} and {@code cor} pick the look; see {@code client.SignScenes}. */
    public record Sign(String id, String tipo, String cor, double x, double y, double z) {
        public String title() {
            return "soberania_bridge.letreiro." + id;
        }

        public String line() {
            return title() + ".linha";
        }
    }

    private record File(int largura, int comprimento, List<Sign> letreiros) {}

    private static @Nullable File file;

    private CapitalSigns() {}

    private static File file() {
        if (file != null) return file;
        try (InputStream in = CapitalSigns.class.getResourceAsStream("/capital/letreiros.json")) {
            if (in == null) throw new IOException("missing letreiros.json");
            file = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), File.class);
        } catch (IOException | RuntimeException e) {
            SoberaniaBridge.LOG.error("The capital will have no signs", e);
            file = new File(0, 0, List.of());
        }
        return file;
    }

    /** In the plan's own coordinates. */
    public static List<Sign> all() {
        return file().letreiros;
    }

    /** Older and smaller cities have other streets, and no signs. */
    private static @Nullable BlockPos site(MinecraftServer server) {
        CapitalData data = CapitalData.of(server);
        BlockPos size = data.size();
        return data.isBuilt() && size != null && size.getX() == file().largura && size.getZ() == file().comprimento ? data.origin() : null;
    }

    static void show(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new CapitalSitePayload(site(player.server)));
    }

    static void showAll(MinecraftServer server) {
        server.getPlayerList().getPlayers().forEach(CapitalSigns::show);
    }
}
