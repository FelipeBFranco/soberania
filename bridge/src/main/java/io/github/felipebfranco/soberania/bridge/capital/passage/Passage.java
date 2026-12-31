package io.github.felipebfranco.soberania.bridge.capital.passage;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.capital.CapitalData;
import io.github.felipebfranco.soberania.bridge.network.PassagePayload;
import io.github.felipebfranco.soberania.bridge.network.PassagePayload.Stage;
import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.storage.TensuraStorages;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The way back to the capital, from any world. A circle opens around whoever calls it, counts the seconds, takes the body apart like the
 * barrier does with monsters, and puts it back together in the middle of the plaza. Walking is allowed; any damage breaks it.
 */
@EventBusSubscriber(modid = SoberaniaBridge.MOD_ID)
public final class Passage {
    private static final float NORTH = 180;
    private static final double SEEN_FROM = 64;
    private static final int PURPLE = 0xB070FF, GOLD = 0xFFD36B;
    /** Keeps the plaza loaded while somebody is on the way. Renewed every second. */
    private static final TicketType<ChunkPos> LAND = TicketType.create("soberania_passagem", Comparator.comparingLong(ChunkPos::toLong), 3 * PassageRules.SECOND);
    private static final int LAND_AROUND = 5;
    /** Up from the middle of the plaza, in case something was built there. */
    private static final int HIGHEST = 12;

    private static final Map<UUID, Trip> TRIPS = new HashMap<>();

    private static final class Trip {
        final int lasts;
        final ResourceKey<Level> world;
        int age;
        double life, mostLife, spirit, mostSpirit;
        boolean hurt;

        Trip(int lasts, ServerPlayer player) {
            this.lasts = lasts;
            world = player.level().dimension();
            look(player);
        }

        void look(ServerPlayer player) {
            life = player.getHealth();
            mostLife = player.getMaxHealth();
            spirit = spiritOf(player);
            mostSpirit = mostSpiritOf(player);
        }

        PassagePayload stage(ServerPlayer player) {
            boolean dissolving = age >= lasts - PassageRules.DISSOLVES;
            return new PassagePayload(player.getId(), dissolving ? Stage.DISSOLVES : Stage.OPENS, dissolving ? age - lasts + PassageRules.DISSOLVES : age, lasts, player.position());
        }
    }

    private Passage() {}

    /** @return why not, or null when the circle is open */
    static @Nullable String open(ServerPlayer player) {
        if (!BridgeConfig.PASSAGE.get()) return "A passagem para o Império está fechada neste mundo.";
        CapitalData city = CapitalData.of(player.server);
        if (city.center() == null) return "Este mundo não tem capital.";
        if (!city.isBuilt()) return "A capital ainda está sendo erguida. Tente de novo daqui a pouco.";
        if (!player.isAlive() || player.isSpectator()) return "Você precisa de um corpo para fazer a passagem.";
        if (TRIPS.containsKey(player.getUUID())) return "O círculo já está aberto em volta de você.";
        Trip trip = new Trip(BridgeConfig.PASSAGE_SECONDS.get() * PassageRules.SECOND, player);
        TRIPS.put(player.getUUID(), trip);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, trip.stage(player));
        play(player, SoundEvents.BEACON_ACTIVATE, 0.8F, 1.5F);
        play(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.8F);
        return null;
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        if (TRIPS.isEmpty()) return;
        MinecraftServer server = event.getServer();
        for (Iterator<Map.Entry<UUID, Trip>> each = TRIPS.entrySet().iterator(); each.hasNext(); ) {
            Map.Entry<UUID, Trip> entry = each.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !follow(player, entry.getValue())) each.remove();
        }
    }

    /** Whether it goes on. */
    private static boolean follow(ServerPlayer player, Trip trip) {
        if (!player.isAlive()) return shatter(player, "Você caiu, e o círculo se desfez.");
        if (player.level().dimension() != trip.world) return shatter(player, "Você mudou de mundo, e o círculo ficou para trás. Chame de novo.");
        // Not everything that hurts goes through the game's own damage: Tensura takes life, and the life of the spirit, by itself.
        if (trip.hurt || PassageRules.isHurt(trip.life, trip.mostLife, player.getHealth(), player.getMaxHealth())
            || PassageRules.isHurt(trip.spirit, trip.mostSpirit, spiritOf(player), mostSpiritOf(player)))
            return shatter(player, "Você levou dano, e o círculo se quebrou. Chame de novo quando estiver a salvo.");
        trip.look(player);
        BlockPos center = CapitalData.of(player.server).center();
        if (center == null) return shatter(player, "Este mundo não tem mais capital.");
        if (trip.age % PassageRules.SECOND == 0) {
            ChunkPos land = new ChunkPos(center);
            player.server.overworld().getChunkSource().addRegionTicket(LAND, land, LAND_AROUND, land);
        }
        if (PassageRules.isCount(trip.age, trip.lasts)) count(player, trip);
        if (PassageRules.startsDissolving(trip.age, trip.lasts)) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, trip.stage(player));
            play(player, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 0.8F, 1.4F);
        }
        if (PassageRules.arrives(trip.age, trip.lasts)) return arrive(player, center);
        trip.age++;
        return true;
    }

    private static void count(ServerPlayer player, Trip trip) {
        int left = PassageRules.secondsLeft(trip.age, trip.lasts);
        player.displayClientMessage(Component.literal("O Império chama você: ").withStyle(style -> style.withColor(TextColor.fromRgb(PURPLE)))
            .append(Component.literal(String.valueOf(left)).withStyle(style -> style.withColor(TextColor.fromRgb(GOLD)).withBold(true)))
            .append(Component.literal("  ·  não leve dano").withStyle(ChatFormatting.GRAY)), true);
        // Each second a little higher than the one before.
        play(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.7F + 0.9F * trip.age / trip.lasts);
    }

    /** @return false: this trip is over, one way or another */
    private static boolean arrive(ServerPlayer player, BlockPos center) {
        ServerLevel capital = player.server.overworld();
        Vec3 spot = room(player, capital, center);
        var ask = EventHooks.onEntityTeleportCommand(player, spot.x, spot.y, spot.z);
        if (ask.isCanceled()) return shatter(player, "Alguma coisa neste lugar segura você. O círculo se desfez.");
        // Told before anybody moves: those who stay see the circle close, and those at the plaza already know that the body is not whole.
        PassagePayload arrival = new PassagePayload(player.getId(), Stage.ARRIVES, 0, PassageRules.REBUILDS, spot);
        Set<ServerPlayer> seers = new HashSet<>(capital.getPlayers(other -> other.distanceToSqr(spot) < SEEN_FROM * SEEN_FROM));
        seers.addAll(player.serverLevel().getPlayers(other -> other.distanceToSqr(player) < SEEN_FROM * SEEN_FROM));
        seers.add(player);
        for (ServerPlayer seer : seers) PacketDistributor.sendToPlayer(seer, arrival);
        play(player, SoundEvents.ENDERMAN_TELEPORT, 0.6F, 0.7F);
        player.teleportTo(capital, spot.x, spot.y, spot.z, NORTH, 0);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.displayClientMessage(Component.literal("Bem-vindo de volta ao Império.").withStyle(style -> style.withColor(TextColor.fromRgb(GOLD))), true);
        play(player, SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, 0.8F, 1.3F);
        play(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.6F);
        return false;
    }

    /** The middle of the plaza, or right above whatever is there: some of Tensura's races are taller than a door. */
    private static Vec3 room(ServerPlayer player, ServerLevel capital, BlockPos center) {
        Vec3 middle = Vec3.atBottomCenterOf(center);
        for (int up = 0; up <= HIGHEST; up++) {
            Vec3 spot = middle.add(0, up, 0);
            if (capital.noCollision(player, player.getDimensions(Pose.STANDING).makeBoundingBox(spot).deflate(1.0E-3))) return spot;
        }
        return middle;
    }

    /** @return false: this trip is over */
    private static boolean shatter(ServerPlayer player, String why) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new PassagePayload(player.getId(), Stage.BREAKS, 0, 0, player.position()));
        play(player, SoundEvents.GLASS_BREAK, 1, 0.8F);
        play(player, SoundEvents.BEACON_DEACTIVATE, 0.8F, 1.4F);
        player.displayClientMessage(Component.empty(), true);
        player.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), false);
        return false;
    }

    private static void play(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private static double spiritOf(ServerPlayer player) {
        return TensuraStorages.getExistenceFrom(player).getSpiritualHealth();
    }

    private static double mostSpiritOf(ServerPlayer player) {
        return player.getAttributeValue(TensuraAttributes.MAX_SPIRITUAL_HEALTH);
    }

    /** What the armor or the skills stopped altogether is no damage. What only the golden hearts took is. */
    @SubscribeEvent
    public static void onHurt(LivingDamageEvent.Post event) {
        if (TRIPS.isEmpty() || !(event.getEntity() instanceof ServerPlayer player)) return;
        Trip trip = TRIPS.get(player.getUUID());
        if (trip != null && (event.getNewDamage() > 0 || event.getReduction(DamageContainer.Reduction.ABSORPTION) > 0)) trip.hurt = true;
    }

    /** Whoever comes near in the middle of it. */
    @SubscribeEvent
    public static void onSeen(PlayerEvent.StartTracking event) {
        if (TRIPS.isEmpty() || !(event.getTarget() instanceof ServerPlayer traveler) || !(event.getEntity() instanceof ServerPlayer seer)) return;
        Trip trip = TRIPS.get(traveler.getUUID());
        if (trip != null) PacketDistributor.sendToPlayer(seer, trip.stage(traveler));
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        TRIPS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        TRIPS.clear();
    }
}
