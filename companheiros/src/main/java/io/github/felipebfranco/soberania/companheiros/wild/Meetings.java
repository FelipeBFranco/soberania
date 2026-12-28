package io.github.felipebfranco.soberania.companheiros.wild;

import io.github.felipebfranco.soberania.companheiros.CompanionConfig;
import io.github.felipebfranco.soberania.companheiros.CompanionContent;
import io.github.felipebfranco.soberania.companheiros.SoberaniaCompanheiros;
import io.github.felipebfranco.soberania.companheiros.entity.Companion;
import io.github.felipebfranco.soberania.companheiros.entity.Species;
import io.github.felipebfranco.soberania.companheiros.fight.PetRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Brings the wild companions to who is out exploring. The game itself only makes animals when the land is made, or while there are fewer
 * than ten around each player, which in a pack with dozens of animals is never; so in known land nobody would ever meet one.
 * Each player carries a clock that only runs while walking about on the surface. When it is over, the first of their biomes the player
 * gets to has one of them, some way ahead, calling once.
 */
public final class Meetings {
    /** Blocks that may be under the feet of a wild one: ground, not somebody's floor. */
    public static final TagKey<Block> GROUND = TagKey.create(Registries.BLOCK, SoberaniaCompanheiros.id("chao_de_encontro"));
    private static final String TAG = SoberaniaCompanheiros.MOD_ID, WALKED = "Explorado", GOAL = "Encontro", FOUND = "Encontros";
    private static final int EVERY = 100, TRIES = 6;
    private static final double LEAST_WALK = 8, NEAR = 34, FAR = 62, ALONE = 112, TOGETHER = 128;

    private Meetings() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || (player.tickCount + player.getId()) % EVERY != 0) return;
        if (!CompanionConfig.MEETINGS.get() || player.isSpectator() || !player.isAlive() || player.level().dimension() != Level.OVERWORLD) return;
        ServerLevel level = player.serverLevel();
        CompoundTag clock = clock(player);
        Vec3 last = new Vec3(clock.getDouble("X"), 0, clock.getDouble("Z")), here = new Vec3(player.getX(), 0, player.getZ()), way = here.subtract(last);
        clock.putDouble("X", here.x);
        clock.putDouble("Z", here.z);
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.getBlockX(), player.getBlockZ());
        // Far too much of a walk is a teleport.
        if (way.length() < LEAST_WALK || way.length() > 500 || player.getY() < ground - 6 || player.getY() > ground + 48) return;
        if (!clock.contains(GOAL)) restart(player);
        clock.putInt(WALKED, clock.getInt(WALKED) + EVERY);
        if (clock.getInt(WALKED) >= PetRules.goal(clock.getInt(GOAL), clock.getInt(FOUND), CompanionConfig.MEETING_FIRST.get())) meet(player, way);
    }

    /** Tries a few places ahead. Null if none will do: then it tries again as the player goes on. */
    @Nullable
    public static Companion meet(ServerPlayer player, Vec3 way) {
        ServerLevel level = player.serverLevel();
        RandomSource random = player.getRandom();
        double heading = way.horizontalDistanceSqr() < 1 ? random.nextDouble() * Mth.TWO_PI : Math.atan2(way.z, way.x);
        for (int i = 0; i < TRIES; i++) {
            double turn = heading + (random.nextDouble() - 0.5) * 2.2, away = NEAR + (FAR - NEAR) * random.nextDouble();
            BlockPos pos = spot(level, BlockPos.containing(player.getX() + Math.cos(turn) * away, 0, player.getZ() + Math.sin(turn) * away));
            if (pos == null) continue;
            Species species = draw(level.getBiome(pos), random);
            if (species == null) continue;
            // One at a time: whoever is still loose around here is the one to be found.
            if (!level.getEntitiesOfClass(Companion.class, new AABB(pos).inflate(ALONE), pet -> !pet.isTame()).isEmpty()) return null;
            Companion first = bring(level, species, pos);
            if (first == null) continue;
            if (random.nextFloat() < (species.ride() == null ? 0.3F : 0.15F)) {
                BlockPos beside = spot(level, pos.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2));
                if (beside != null) bring(level, species, beside);
            }
            // Friends that walk together meet it together.
            for (ServerPlayer each : level.players()) {
                if (each != player && each.distanceToSqr(player) >= TOGETHER * TOGETHER) continue;
                restart(each);
                clock(each).putInt(FOUND, clock(each).getInt(FOUND) + 1);
            }
            call(first, player);
            if (CompanionConfig.MEETING_WELCOME.get()) first.comeTo(player);
            return first;
        }
        return null;
    }

    /** Dry, open ground in a place that is alive now. */
    @Nullable
    private static BlockPos spot(ServerLevel level, BlockPos column) {
        if (!level.isPositionEntityTicking(column)) return null;
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        BlockState under = level.getBlockState(pos.below());
        if (!under.is(GROUND) || !under.isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP) || !level.getFluidState(pos).isEmpty()) return null;
        return level.noCollision(new AABB(pos).inflate(0.4, 0, 0.4).expandTowards(0, 1.2, 0).move(0, 0.01, 0)) ? pos : null;
    }

    /** One of those that live in this biome, the small ones more often. */
    @Nullable
    private static Species draw(Holder<Biome> biome, RandomSource random) {
        List<Species> pot = new ArrayList<>();
        for (Species species : Species.wild()) {
            if (!biome.is(species.home())) continue;
            for (int i = species.ride() == null ? CompanionConfig.MEETING_SMALL.get() : 1; i > 0; i--) pot.add(species);
        }
        return pot.isEmpty() ? null : pot.get(random.nextInt(pot.size()));
    }

    @Nullable
    private static Companion bring(ServerLevel level, Species species, BlockPos pos) {
        Companion pet = CompanionContent.type(species).get().create(level);
        if (pet == null) return null;
        pet.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        pet.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        pet.setAge(0);
        return level.addFreshEntity(pet) ? pet : null;
    }

    /** It calls, and who walks there is told from which side. */
    public static void call(Companion pet, Player to) {
        pet.level().playSound(null, pet.blockPosition(), voice(pet.species()), SoundSource.NEUTRAL, 4, pet.getVoicePitch());
        if (!CompanionConfig.MEETING_WELCOME.get()) return;
        for (Player each : pet.level().players()) {
            if (each != to && each.distanceToSqr(to) >= TOGETHER * TOGETHER) continue;
            each.displayClientMessage(Component.translatable("mensagem.soberania_companheiros.encontro." + PetRules.side(pet.getX() - each.getX(), pet.getZ() - each.getZ()), pet.getDisplayName()), true);
        }
    }

    private static SoundEvent voice(Species species) {
        return switch (species) {
            case LYCANROC, ARCANINE, OKAMI -> SoundEvents.WOLF_HOWL;
            case NINETALES, UMBREON -> SoundEvents.FOX_SCREECH;
            case ESPEON, LITTEN -> SoundEvents.CAT_STRAY_AMBIENT;
        };
    }

    private static void restart(ServerPlayer player) {
        CompoundTag clock = clock(player);
        clock.putInt(WALKED, 0);
        clock.putInt(GOAL, PetRules.untilMeeting(CompanionConfig.MEETING_LEAST.get(), CompanionConfig.MEETING_MOST.get(), player.getRandom().nextDouble()));
    }

    /** Kept through death and through leaving the server. */
    private static CompoundTag clock(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG)) data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag kept = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (!kept.contains(TAG)) kept.put(TAG, new CompoundTag());
        return kept.getCompound(TAG);
    }

    /** In words, for the command. */
    public static String state(ServerPlayer player) {
        CompoundTag clock = clock(player);
        StringBuilder homes = new StringBuilder();
        for (Species species : Species.wild()) if (player.level().getBiome(player.blockPosition()).is(species.home())) homes.append(' ').append(species.id());
        return player.getScoreboardName() + " explorou=" + clock.getInt(WALKED) / 20 + "s proximo_em=" + PetRules.goal(clock.getInt(GOAL), clock.getInt(FOUND), CompanionConfig.MEETING_FIRST.get()) / 20 + "s encontros=" + clock.getInt(FOUND)
            + " bioma=" + player.level().getBiome(player.blockPosition()).getRegisteredName() + " mora_aqui=" + (homes.isEmpty() ? " ninguem" : homes);
    }
}
