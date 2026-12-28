package io.github.felipebfranco.soberania.bridge.shadow;

import io.github.felipebfranco.soberania.bridge.compat.TeamCompat;
import io.github.manasmods.tensura.util.SubordinateHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/** Whose is each thing in the world, as far as the legions care. */
final class ShadowTies {
    /** Someone or something, here or not. */
    private record One(UUID id, @Nullable Entity body) {
        @Override
        public boolean equals(Object other) {
            return other instanceof One one && one.id.equals(id);
        }

        @Override
        public int hashCode() {
            return id.hashCode();
        }
    }

    /** What the shadows threw, cast or left on the ground, and the bearer they did it for. Outlives a shadow that was called back. */
    private static final Map<Entity, UUID> MADE = new WeakHashMap<>();
    /** The shadow, or the thing made by one, having its turn in the world right now. Whatever has no author meanwhile is its doing. */
    @Nullable private static Entity acting;
    @Nullable private static UUID actingFor;
    /** Once it hit a foe in this turn, whatever shows up may be the foe's answer: a second form, a revenge. */
    private static boolean struck;

    /** For testing without a second player: this one answers for the creatures marked with the command, and is everyone's ally. */
    private static final UUID PRETEND_ALLY = new UUID(0x50BE7A41AL, 0xA11AD0L);
    private static final Set<UUID> PRETENDERS = new HashSet<>();

    private ShadowTies() {}

    static void clear() {
        MADE.clear();
        PRETENDERS.clear();
        stopActing();
    }

    // Whose turn it is.

    static void startActing(Entity entity) {
        actingFor = bearerOf(entity);
        acting = actingFor == null ? null : entity;
        struck = false;
    }

    static void stopActing() {
        acting = null;
        actingFor = null;
    }

    /** The bearer behind whatever is happening now to somebody else than the one doing it. */
    @Nullable
    static UUID actingOn(@Nullable Entity other) {
        return other == acting ? null : actingFor;
    }

    static void struck() {
        struck = true;
    }

    /** The bearer whose shadow brought this into the world just now, or null when it is anybody else's. */
    @Nullable
    static UUID bringerOf(Entity thing) {
        UUID bearer = legionOf(thing);
        return bearer != null || struck || !above(of(thing)).isEmpty() ? bearer : actingOn(thing);
    }

    static void made(Entity thing, UUID bearer) {
        MADE.put(thing, bearer);
    }

    /** The bearer of a shadow, or of a piece of one. */
    @Nullable
    static UUID bearerOf(Entity creature) {
        RaisedShadow raised = Legions.raised(creature);
        return raised != null ? raised.owner : MADE.isEmpty() ? null : MADE.get(creature);
    }

    // Whose it is.

    /** Everyone right above it. A creature may be tamed by one and be the subject of another. */
    private static List<One> above(One one) {
        if (!(one.body() instanceof Entity entity) || entity instanceof Player) return List.of();
        List<One> all = new ArrayList<>(2);
        if (entity instanceof PartEntity<?> part) add(all, part.getParent());
        if (entity instanceof TraceableEntity traceable) add(all, traceable.getOwner());
        if (entity instanceof OwnableEntity pet) add(all, entity, pet.getOwnerUUID());
        if (entity instanceof LivingEntity living) add(all, entity, SubordinateHelper.getSubordinateOwnerUUID(living));
        add(all, entity, Legions.markOf(entity));
        add(all, entity, MADE.get(entity));
        if (PRETENDERS.contains(entity.getUUID())) add(all, entity, PRETEND_ALLY);
        return all;
    }

    private static void add(List<One> all, @Nullable Entity master) {
        if (master != null) all.add(new One(master.getUUID(), master));
    }

    private static void add(List<One> all, Entity servant, @Nullable UUID master) {
        if (master != null) all.add(new One(master, servant.level() instanceof ServerLevel level ? level.getEntity(master) : null));
    }

    private static One of(Entity entity) {
        return new One(entity.getUUID(), entity);
    }

    /** The shadow itself, or the one behind an arrow, a blast or a summoned helper, while it is out. */
    @Nullable
    static RaisedShadow shadowBehind(Entity entity) {
        RaisedShadow raised = Legions.raised(entity);
        if (raised != null || entity instanceof Player) return raised;
        for (One one : Bonds.chain(of(entity), ShadowTies::above)) {
            raised = one.body() == null ? null : Legions.raised(one.body());
            if (raised != null) return raised;
        }
        return null;
    }

    /** The bearer whose legion this belongs to: a shadow, or anything done or left by one, even by one that is no longer out. */
    @Nullable
    static UUID legionOf(@Nullable Entity entity) {
        if (entity == null || entity instanceof Player) return null;
        for (One one : Bonds.chain(of(entity), ShadowTies::above)) {
            if (one.body() == null) continue;
            UUID bearer = Legions.markOf(one.body());
            if (bearer == null) bearer = MADE.get(one.body());
            if (bearer != null) return bearer;
        }
        return null;
    }

    /** The bearer whose legion is doing this harm, or null when it is anybody else's. */
    @Nullable
    static UUID legionBehind(DamageSource source, LivingEntity victim) {
        UUID bearer = legionOf(source.getEntity());
        if (bearer == null) bearer = legionOf(source.getDirectEntity());
        return bearer == null && source.getEntity() == null && source.getDirectEntity() == null ? actingOn(victim) : bearer;
    }

    /** The bearer, the allies, and everything that belongs to any of them. */
    static boolean isFriend(UUID bearer, @Nullable Entity other) {
        if (other == null) return false;
        return Bonds.reaches(of(other), ShadowTies::above, one -> areAllies(bearer, one.id())) || other instanceof LivingEntity living && ShadowGuests.isNeighbour(Legions.bearer(bearer), living);
    }

    static boolean areAllies(UUID a, UUID b) {
        return a.equals(b) || PRETEND_ALLY.equals(b) || PRETENDERS.contains(b) || TeamCompat.bond(a, b) != TeamCompat.Bond.NONE;
    }

    /** Somebody else that the shadows of this bearer stand up for. */
    static boolean isMate(UUID bearer, UUID other) {
        return !bearer.equals(other) && (PRETENDERS.contains(other) || TeamCompat.sameGroup(bearer, other));
    }

    /** The living ones that sent this one: an evoker for its vex, a player for the wolf. */
    static List<LivingEntity> sendersOf(Entity entity) {
        if (entity instanceof Player) return List.of();
        return Bonds.chain(of(entity), ShadowTies::above).stream().map(One::body).filter(body -> body != entity && body instanceof LivingEntity).map(LivingEntity.class::cast).toList();
    }

    // For testing.

    /** Says whether it is now one of the ally's creatures. */
    static boolean pretend(Entity entity) {
        if (PRETENDERS.remove(entity.getUUID())) return false;
        return PRETENDERS.add(entity.getUUID());
    }

    static void forget(Entity entity) {
        PRETENDERS.remove(entity.getUUID());
    }

    /** In words: whose it is, and what a shadow of this bearer may do about it. */
    static MutableComponent explain(UUID bearer, Entity other) {
        StringBuilder text = new StringBuilder(other.getName().getString()).append(": ");
        List<String> ties = new ArrayList<>();
        for (One one : Bonds.chain(of(other), ShadowTies::above)) {
            String name = one.body() == null ? PRETEND_ALLY.equals(one.id()) ? "aliado de mentira" : one.id().toString() : one.body().getName().getString();
            String how = one.id().equals(bearer) ? "o próprio portador" : PRETEND_ALLY.equals(one.id()) ? "aliado de teste" : TeamCompat.bond(bearer, one.id()).words;
            ties.add(name + " (" + how + ")");
        }
        text.append(String.join(" <- ", ties));
        if (other instanceof LivingEntity living && ShadowGuests.isNeighbour(Legions.bearer(bearer), living)) text.append(", morador de colônia amiga");
        boolean friend = isFriend(bearer, other), foe = Legions.isFoe(bearer, other);
        text.append(friend ? " | AMIGO: nunca é ferido" : foe ? " | INIMIGO marcado: as sombras atacam" : " | neutro: as sombras não tocam até haver briga");
        return Component.literal(text.toString());
    }
}
