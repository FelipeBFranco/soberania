package io.github.felipebfranco.soberania.companheiros.temple;

import io.github.felipebfranco.soberania.companheiros.CompanionConfig;
import io.github.felipebfranco.soberania.companheiros.CompanionContent;
import io.github.felipebfranco.soberania.companheiros.entity.SunBoss;
import io.github.felipebfranco.soberania.companheiros.fight.SunRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Remembers how the temple is and keeps its Okami: makes it when missing, wakes it, puts it back to rest. */
public class SunAltarEntity extends BlockEntity {
    private static final String READY_TAG = "ProntoEm", OWED_TAG = "SemOkami", ABSENT_TAG = "SemPremio", DUE_TAG = "Experiencia", RADIUS_TAG = "Raio";
    private static final double NEST = 6;

    /** Game time from which it accepts another fight. */
    private long readyAt;
    /** Who has beaten it and has not tamed theirs yet. */
    private final Set<UUID> owed = new LinkedHashSet<>();
    /** Fighters who were not online at the victory; they get what is theirs when they come back here. */
    private final Set<UUID> absent = new LinkedHashSet<>();
    /** Experience still to be given to each one. */
    private final Map<UUID, Integer> due = new HashMap<>();
    /** Not saved: the part of it that is in orbs on their way, and the value of each orb. */
    private final Map<UUID, Integer> flying = new HashMap<>(), orbs = new HashMap<>();
    /** Server thread only: the altars whose Okami is fighting. */
    private static final Set<SunAltarEntity> FIGHTS = new HashSet<>();

    /** Zero for the one in the config. */
    private int ownRadius;
    @Nullable
    private SunBoss boss;

    public SunAltarEntity(BlockPos pos, BlockState state) {
        super(CompanionContent.ALTAR_ENTITY.get(), pos, state);
    }

    // ---- the arena

    public Vec3 middle() {
        return Vec3.atBottomCenterOf(worldPosition);
    }

    public int radius() {
        return ownRadius > 0 ? ownRadius : CompanionConfig.ARENA_RADIUS.get();
    }

    public int height() {
        return CompanionConfig.ARENA_HEIGHT.get();
    }

    /** Inside the arena, or this far out of it. */
    public boolean covers(Vec3 spot, double margin) {
        Vec3 off = spot.subtract(middle());
        return off.horizontalDistance() <= radius() + margin && off.y > -4 - margin && off.y < height() + margin;
    }

    /** The living players in the arena. */
    public List<ServerPlayer> players() {
        return ((ServerLevel) level).getPlayers(player -> player.isAlive() && !player.isSpectator() && covers(player.position(), 0));
    }

    /** A spot at this distance from the altar, evenly spread. */
    public Vec3 somewhere(RandomSource random, double from, double to) {
        double turn = random.nextDouble() * Mth.TWO_PI, out = Math.sqrt(Mth.lerp(random.nextDouble(), from * from, to * to));
        return middle().add(Math.cos(turn) * out, 0, Math.sin(turn) * out);
    }

    /** Where it lies: beside the altar, on the first side with room for it. */
    public Vec3 nest(SunBoss boss) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int up : new int[] {0, 1, -1, 2, -2}) {
                Vec3 spot = middle().add(side.getStepX() * NEST, up, side.getStepZ() * NEST);
                if (!level.getBlockState(BlockPos.containing(spot).below()).blocksMotion()) continue;
                if (level.noCollision(boss.getType().getDimensions().makeBoundingBox(spot).deflate(0.01))) return spot;
            }
        }
        return middle().add(0, 1, 0);
    }

    // ---- its state

    public SunAltar.Status status() {
        return getBlockState().getValue(SunAltar.STATUS);
    }

    private void become(SunAltar.Status status) {
        if (status == SunAltar.Status.FIGHTING) FIGHTS.add(this);
        else FIGHTS.remove(this);
        if (status() != status) level.setBlockAndUpdate(worldPosition, getBlockState().setValue(SunAltar.STATUS, status));
        setChanged();
    }

    /** This block is in an arena with a fight going on. */
    static boolean sealed(LevelAccessor level, BlockPos pos) {
        if (FIGHTS.isEmpty() || level.isClientSide() || !CompanionConfig.ARENA_SEALED.get()) return false;
        for (SunAltarEntity altar : FIGHTS) if (altar.level == level && altar.covers(Vec3.atCenterOf(pos), 1)) return true;
        return false;
    }

    static void forgetFights() {
        FIGHTS.clear();
    }

    @Nullable
    public SunBoss boss() {
        return boss;
    }

    public Set<UUID> owed() {
        return Set.copyOf(owed);
    }

    /** Seconds until it accepts another fight. */
    public long wait(ServerLevel level) {
        return status() == SunAltar.Status.BEATEN ? Math.max(0, (readyAt - level.getGameTime() + 19) / 20) : 0;
    }

    void tick(ServerLevel level) {
        if (level.getGameTime() % SunRules.ORB_EVERY == 0 && !(absent.isEmpty() && due.isEmpty())) reward(level);
        if (level.getGameTime() % 10 != 0) return;
        // The fight is not saved: after a restart, or if the Okami was removed, it starts over.
        if (status() == SunAltar.Status.FIGHTING && (boss == null || boss.isRemoved())) become(SunAltar.Status.ASLEEP);
        if (status() == SunAltar.Status.BEATEN && level.getGameTime() >= readyAt) become(SunAltar.Status.ASLEEP);
        if (status() == SunAltar.Status.FIGHTING) return;
        if (status() == SunAltar.Status.BEATEN && owed.isEmpty()) {
            if (boss != null) boss.discard();
            boss = null;
            return;
        }
        SunBoss.Mode mode = status() == SunAltar.Status.BEATEN ? SunBoss.Mode.SERENE : SunBoss.Mode.SLEEPING;
        if (boss == null || boss.isRemoved()) make(level, mode);
        else if (boss.mode() != mode) boss.setMode(mode);
    }

    private void make(ServerLevel level, SunBoss.Mode mode) {
        SunBoss made = CompanionContent.BOSS.get().create(level);
        if (made == null) return;
        Vec3 nest = nest(made);
        if (!level.isPositionEntityTicking(BlockPos.containing(nest))) return;
        Vec3 way = middle().subtract(nest);
        made.moveTo(nest.x, nest.y, nest.z, (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90, 0);
        made.yBodyRot = made.yHeadRot = made.getYRot();
        made.bind(worldPosition, mode);
        boss = made;
        level.addFreshEntity(made);
    }

    /** One orb at a time for each fighter who is here; it leaves from the Okami, or from the altar if it is gone. */
    private void reward(ServerLevel level) {
        for (ServerPlayer player : players()) {
            UUID id = player.getUUID();
            if (absent.contains(id)) honor(player);
            int total = due.getOrDefault(id, 0), left = total - flying.getOrDefault(id, 0);
            if (left <= 0) continue;
            int value = Math.min(left, orbs.computeIfAbsent(id, it -> SunRules.orb(total)));
            Vec3 from = boss != null && !boss.isRemoved() ? boss.position().add(0, 1, 0) : middle().add(0, 1.2, 0);
            if (level.addFreshEntity(new SunOrb(this, id, value, from))) flying.merge(id, value, Integer::sum);
        }
    }

    private void honor(ServerPlayer player) {
        absent.remove(player.getUUID());
        int experience = SunPact.honor(player);
        if (experience > 0) due.merge(player.getUUID(), experience, Integer::sum);
        orbs.remove(player.getUUID());
        setChanged();
    }

    /** An orb got to its fighter. */
    void paid(UUID fighter, int value) {
        if (due.merge(fighter, -value, Integer::sum) <= 0) {
            due.remove(fighter);
            orbs.remove(fighter);
        }
        setChanged();
    }

    /** An orb is no longer in the air, whether it arrived or not. */
    void landed(UUID fighter, int value) {
        if (flying.merge(fighter, -value, Integer::sum) <= 0) flying.remove(fighter);
    }

    /** Experience still to be given, for the admin command. */
    public Map<UUID, Integer> due() {
        return Map.copyOf(due);
    }

    /** A player used it. */
    void touch(ServerPlayer player) {
        ServerLevel level = (ServerLevel) this.level;
        if (status() == SunAltar.Status.FIGHTING) return;
        if (absent.contains(player.getUUID())) {
            honor(player);
            return;
        }
        if (SunPact.giveAgain(player, this)) return;
        if (status() == SunAltar.Status.BEATEN) {
            long minutes = Math.max(1, (wait(level) + 59) / 60);
            player.displayClientMessage(Component.translatable("mensagem.soberania_companheiros.descansando", minutes), true);
            return;
        }
        challenge(level, player);
    }

    /** Wakes it up. False if it could not be made here. */
    public boolean challenge(ServerLevel level, @Nullable ServerPlayer by) {
        if (status() == SunAltar.Status.FIGHTING) return false;
        if (boss == null || boss.isRemoved()) make(level, SunBoss.Mode.SLEEPING);
        if (boss == null) return false;
        become(SunAltar.Status.FIGHTING);
        boss.wake(by);
        players().forEach(player -> player.displayClientMessage(Component.translatable("mensagem.soberania_companheiros.acordou"), true));
        return true;
    }

    /** Nobody was left to fight. */
    public void rest() {
        become(SunAltar.Status.ASLEEP);
        if (boss != null) boss.sleep();
    }

    public void won(Collection<UUID> fighters) {
        ServerLevel level = (ServerLevel) this.level;
        owed.addAll(fighters);
        readyAt = level.getGameTime() + CompanionConfig.BOSS_COOLDOWN.get() * 1200L;
        become(SunAltar.Status.BEATEN);
        if (boss != null) boss.surrender();
        for (UUID id : fighters) {
            if (level.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer player) honor(player);
            else absent.add(id);
        }
    }

    /** One of the fighters got their Okami. */
    void settle(UUID fighter) {
        owed.remove(fighter);
        setChanged();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        FIGHTS.remove(this);
        if (boss != null && level != null && !level.isClientSide) boss.discard();
        boss = null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong(READY_TAG, readyAt);
        if (ownRadius > 0) tag.putInt(RADIUS_TAG, ownRadius);
        tag.put(OWED_TAG, list(owed));
        tag.put(ABSENT_TAG, list(absent));
        CompoundTag experience = new CompoundTag();
        due.forEach((id, left) -> experience.putInt(id.toString(), left));
        tag.put(DUE_TAG, experience);
    }

    private static ListTag list(Set<UUID> ids) {
        ListTag list = new ListTag();
        ids.forEach(id -> list.add(NbtUtils.createUUID(id)));
        return list;
    }

    private static void read(CompoundTag tag, String key, Set<UUID> into) {
        into.clear();
        for (Tag id : tag.getList(key, Tag.TAG_INT_ARRAY)) into.add(NbtUtils.loadUUID(id));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readyAt = tag.getLong(READY_TAG);
        ownRadius = Mth.clamp(tag.getInt(RADIUS_TAG), 0, 64);
        read(tag, OWED_TAG, owed);
        read(tag, ABSENT_TAG, absent);
        due.clear();
        CompoundTag experience = tag.getCompound(DUE_TAG);
        for (String id : experience.getAllKeys()) due.put(UUID.fromString(id), experience.getInt(id));
    }
}
