package io.github.felipebfranco.soberania.bridge.npc;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The short lines some people have: one is drawn for each talk, and now and then somebody says one aloud to whoever is near. */
public final class Sayings {
    private static final int SECOND = 20;
    /** With nobody near, looks again after this long. */
    private static final int RETRY = 5 * SECOND;
    private static final int SHOWN = 6 * SECOND;
    private static final double NEAR = 8;

    private static final Map<UUID, String> TOLD = new HashMap<>();
    private static @Nullable String aloud;
    /** The server's tick count at which somebody may speak. */
    private static int next = -1;

    private Sayings() {}

    /** Any of them but the last one. */
    static String draw(RandomSource random, List<String> sayings, @Nullable String last) {
        int before = last == null ? -1 : sayings.indexOf(last);
        if (before < 0 || sayings.size() == 1) return sayings.get(random.nextInt(sayings.size()));
        int drawn = random.nextInt(sayings.size() - 1);
        return sayings.get(drawn < before ? drawn : drawn + 1);
    }

    static String tell(ServerPlayer player, List<String> sayings) {
        String drawn = draw(player.getRandom(), sayings, TOLD.get(player.getUUID()));
        TOLD.put(player.getUUID(), drawn);
        return drawn;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TOLD.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int now = server.getTickCount();
        if (next < 0) next = now + pause(server.overworld().getRandom());
        if (now < next) return;
        next = now + RETRY;
        if (!BridgeConfig.GUARDS_SPEAK.get()) return;
        RandomSource random = server.overworld().getRandom();
        List<SoberaniaNpc> near = new ArrayList<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator()) continue;
            near.addAll(player.serverLevel().getEntitiesOfClass(SoberaniaNpc.class, player.getBoundingBox().inflate(NEAR), npc -> npc.hasSayings() && npc.hasLineOfSight(player)));
        }
        if (near.isEmpty()) return;
        SoberaniaNpc speaker = near.get(random.nextInt(near.size()));
        aloud = draw(random, speaker.definition().sayings(), aloud);
        speaker.say(aloud, SHOWN);
        next = now + pause(random);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TOLD.clear();
        aloud = null;
        next = -1;
    }

    /** Around what the settings ask, so that it never sounds like a clock. */
    private static int pause(RandomSource random) {
        return (int) (BridgeConfig.GUARDS_PAUSE.get() * SECOND * (0.75F + 0.5F * random.nextFloat()));
    }
}
