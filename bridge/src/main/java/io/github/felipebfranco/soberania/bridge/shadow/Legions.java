package io.github.felipebfranco.soberania.bridge.shadow;

import io.github.felipebfranco.soberania.bridge.BridgeConfig;
import io.github.felipebfranco.soberania.bridge.SoberaniaBridge;
import io.github.felipebfranco.soberania.bridge.SoberaniaContent;
import io.github.felipebfranco.soberania.bridge.network.LegionPayload;
import io.github.felipebfranco.soberania.bridge.network.LegionRefusalPayload;
import io.github.felipebfranco.soberania.bridge.network.LegionStatePayload;
import io.github.felipebfranco.soberania.bridge.network.ShadowScenePayload;
import io.github.felipebfranco.soberania.bridge.shadow.Legion.Slot;
import io.github.felipebfranco.soberania.bridge.shadow.ShadowRules.Refusal;
import io.github.felipebfranco.soberania.bridge.vassal.VassalSoul;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.Skills;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.AbstractCollection;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/** The shadow legions at work: who is out, whom they fight, and what happens to each one. Everything here runs on the server. */
public final class Legions {
    /** Marks a shadow in its own data. One that is found with the mark and is not known here was left behind by a crash. */
    static final String MARK = "soberania_sombra";
    private static final ResourceLocation STRENGTH = ResourceLocation.fromNamespaceAndPath(SoberaniaBridge.MOD_ID, "sombra_maestria");

    static final int RISE_TICKS = 30;
    /** Between one shadow and the next when all are called. */
    private static final int STAGGER = 5;
    private static final double FOE_RANGE = 40;
    private static final int THINK_EVERY = 10;
    /** What a shadow left in the air or on the ground may still do harm for this long after the last one is gone. */
    private static final int AFTERMATH = 60 * ShadowRules.TICKS;
    /** What one screen may ask for in a second. */
    private static final int REQUESTS = 40;

    /** Every shadow out, by the id of its body. */
    private static final Map<UUID, RaisedShadow> RAISED = new HashMap<>();
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    /** Until this server tick there may be something of a shadow in the world. */
    private static int awakeUntil;
    private static boolean awake;

    /** Swallows whatever a shadow drops while it lives. */
    private static final Collection<ItemEntity> NOWHERE = new AbstractCollection<>() {
        @Override
        public boolean add(ItemEntity item) {
            return true;
        }

        @Override
        public Iterator<ItemEntity> iterator() {
            return Collections.emptyIterator();
        }

        @Override
        public int size() {
            return 0;
        }
    };

    /** A player with the skill, while online. */
    private static final class Session {
        final MinecraftServer server;
        final UUID id;
        final Legion legion;
        final RaisedShadow[] out = new RaisedShadow[ShadowRules.MAX_SLOTS];
        final FoeBook<LivingEntity> foes = new FoeBook<>();
        final ArrayDeque<Integer> called = new ArrayDeque<>();
        /** The slots left behind when the bearer jumped far away in the same world. They come out again beside the bearer. */
        final Set<Integer> behind = new TreeSet<>();
        int nextCall;
        int requests;
        @Nullable LegionStatePayload shown;

        Session(ServerPlayer player) {
            server = player.server;
            id = player.getUUID();
            legion = Legion.of(server, id);
        }

        @Nullable
        ServerPlayer player() {
            return server.getPlayerList().getPlayer(id);
        }
    }

    enum End { RECALLED, KILLED, SPENT, UNSEEN }

    private Legions() {}

    // Who has it.

    /** Null for who does not have it, or is still learning it. */
    @Nullable
    public static ManasSkillInstance skillOf(Player player) {
        Skills skills = SkillAPI.getSkillsFrom(player);
        ManasSkillInstance skill = skills == null ? null : skills.getSkill(SoberaniaContent.SHADOW_TAMER.getId()).orElse(null);
        return skill != null && skill.getMastery() >= 0 ? skill : null;
    }

    @Nullable
    private static Session session(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session != null && session.server == player.server) return session;
        if (skillOf(player) == null) return null;
        session = new Session(player);
        SESSIONS.put(player.getUUID(), session);
        return session;
    }

    static int slotsOf(ServerPlayer player) {
        ManasSkillInstance skill = skillOf(player);
        if (skill == null) return 0;
        IExistence existence = TensuraStorages.getExistenceFrom(player);
        boolean awakened = existence != null && (existence.isTrueDemonLord() || existence.isTrueHero());
        return ShadowRules.slots(skill.isMastered(player), awakened);
    }

    static float strengthOf(ServerPlayer player) {
        ManasSkillInstance skill = skillOf(player);
        return skill == null ? 1 : ShadowRules.strength(skill.getMastery(), skill.getMaxMastery());
    }

    static double costOf(Shadow shadow) {
        return ShadowRules.cost(shadow.ep(), shadow.life(), BridgeConfig.SHADOW_COST.get());
    }

    // Who is whose.

    /** Whether there is, or was a moment ago, any shadow in the world. While there is none, none of the rules has anything to say. */
    static boolean awake() {
        return awake;
    }

    /** The shadow itself, or the one behind an arrow, a blast or a summoned helper. */
    @Nullable
    static RaisedShadow behind(@Nullable Entity entity) {
        return entity == null || RAISED.isEmpty() ? null : ShadowTies.shadowBehind(entity);
    }

    /** The bearer of this very shadow, out or already taken from the world. */
    @Nullable
    static UUID markOf(Entity entity) {
        RaisedShadow raised = raised(entity);
        if (raised != null) return raised.owner;
        if (!(entity instanceof Mob) || !entity.isRemoved()) return null;
        CompoundTag mark = entity.getPersistentData().getCompound(MARK);
        return mark.hasUUID("dono") ? mark.getUUID("dono") : null;
    }

    @Nullable
    static ServerPlayer bearer(UUID id) {
        Session session = SESSIONS.get(id);
        return session == null ? null : session.player();
    }

    /** The player a shadow belongs to, or null for anything else. */
    @Nullable
    public static UUID ownerOf(@Nullable Entity entity) {
        RaisedShadow raised = behind(entity);
        return raised == null ? null : raised.owner;
    }

    /** The player a shadow belongs to if online, or whoever came in for anything else. */
    @Nullable
    public static Entity ownerOrSelf(@Nullable Entity entity) {
        RaisedShadow raised = behind(entity);
        if (raised == null) return entity;
        Session session = SESSIONS.get(raised.owner);
        ServerPlayer owner = session == null ? null : session.player();
        return owner == null ? entity : owner;
    }

    public static boolean isFriend(UUID player, @Nullable Entity other) {
        return ShadowTies.isFriend(player, other);
    }

    public static boolean isShadow(Entity entity) {
        return !RAISED.isEmpty() && RAISED.containsKey(entity.getUUID());
    }

    static boolean isAnyOut() {
        return !RAISED.isEmpty();
    }

    /** Every shadow out that this player walks through. */
    static Set<Integer> airTo(UUID player) {
        if (RAISED.isEmpty()) return Set.of();
        Set<Integer> air = new HashSet<>();
        Map<UUID, Boolean> friends = new HashMap<>();
        for (RaisedShadow raised : RAISED.values()) {
            if (friends.computeIfAbsent(raised.owner, owner -> owner.equals(player) || BridgeConfig.SHADOW_FRIENDS_PASS.get() && ShadowTies.areAllies(owner, player))) {
                air.add(raised.mob.getId());
            }
        }
        return air;
    }

    @Nullable
    static RaisedShadow raised(Entity entity) {
        return RAISED.isEmpty() ? null : RAISED.get(entity.getUUID());
    }

    static boolean isFoe(UUID owner, Entity other) {
        Session session = SESSIONS.get(owner);
        return session != null && session.foes.has(other.getUUID());
    }

    static boolean hasFoes(UUID owner) {
        Session session = SESSIONS.get(owner);
        return session != null && session.foes.size() > 0;
    }

    /** Whether one must leave the other alone because of a legion. Shadows, whoever is not their foe; and the friends of the bearer, the shadows. */
    public static boolean isTruce(Entity one, @Nullable Entity other) {
        if (!awake || other == null || one == other || one.level().isClientSide()) return false;
        RaisedShadow raised = raised(one);
        if (raised != null) return !isFoe(raised.owner, other);
        RaisedShadow prey = raised(other);
        return prey != null && !isFoe(prey.owner, one) && ShadowTies.isFriend(prey.owner, one);
    }

    /** Somebody hurt the bearer or one of the shadows, or was hurt by the bearer: all of them turn on it, at once. */
    static void quarrel(UUID owner, @Nullable Entity other) {
        Session session = SESSIONS.get(owner);
        if (session == null || !(other instanceof LivingEntity foe) || !foe.isAlive() || ShadowTies.isFriend(owner, foe)) return;
        if (session.foes.mark(foe.getUUID(), foe, session.server.getTickCount())) call(session);
    }

    /** Whoever has nothing better to do goes for the foe that just showed up. The bearer comes before any friend. */
    private static void call(Session session) {
        for (RaisedShadow raised : session.out) {
            if (raised != null && raised.risen && (raised.foe == null || session.foes.friendOf(raised.foe.getUUID()) != null)) {
                ShadowMind.aim(raised, nearestFoe(session, raised.mob), session.server.getTickCount());
            }
        }
    }

    /** A shadow hurt its foe: they are still at it, for whatever reason it began. */
    static void fightOn(UUID owner, Entity foe) {
        Session session = SESSIONS.get(owner);
        if (session != null) session.foes.renew(foe.getUUID(), session.server.getTickCount());
    }

    /** Somebody hurt this player: the shadows of everyone of the same group who is close by stand up for them. */
    static void defend(ServerPlayer friend, Entity striker) {
        int range = BridgeConfig.SHADOW_GUARD_RANGE.get();
        if (range <= 0 || SESSIONS.isEmpty()) return;
        for (Session session : SESSIONS.values()) {
            if (session.server != friend.server || session.id.equals(friend.getUUID())) continue;
            ServerPlayer bearer = session.player();
            if (bearer == null || !bearer.isAlive() || bearer.level() != friend.level() || bearer.distanceToSqr(friend) > (double) range * range) continue;
            // Between friends, or by the bearer's own hand, it is nobody's quarrel.
            if (!ShadowTies.isMate(session.id, friend.getUUID()) || ShadowTies.isFriend(session.id, striker)) continue;
            boolean news = markFor(session, friend.getUUID(), striker);
            for (LivingEntity sender : ShadowTies.sendersOf(striker)) news |= markFor(session, friend.getUUID(), sender);
            if (news) call(session);
        }
    }

    private static boolean markFor(Session session, UUID friend, Entity other) {
        return other instanceof LivingEntity foe && foe.isAlive() && !ShadowTies.isFriend(session.id, foe)
            && session.foes.markFor(friend, foe.getUUID(), foe, session.server.getTickCount());
    }

    /** Somebody hurt one of the shadows. Who only strikes back while they defend a friend still comes after the bearer's own foes. */
    static void strikeBack(UUID owner, Entity striker) {
        Session session = SESSIONS.get(owner);
        if (session == null) return;
        List<LivingEntity> senders = ShadowTies.sendersOf(striker);
        UUID friend = session.foes.friendOf(striker.getUUID());
        for (LivingEntity sender : senders) if (friend == null) friend = session.foes.friendOf(sender.getUUID());
        if (friend == null || session.foes.has(striker.getUUID()) && session.foes.friendOf(striker.getUUID()) == null) {
            quarrelWithAll(owner, striker);
            return;
        }
        markFor(session, friend, striker);
        for (LivingEntity sender : senders) markFor(session, friend, sender);
    }

    /** The same for whoever sent it: somebody else's creature does not go to fight on its own. */
    static void quarrelWithAll(UUID owner, Entity striker) {
        if (!SESSIONS.containsKey(owner)) return;
        quarrel(owner, striker);
        // A friend's creature that got out of hand has no friends to blame.
        if (!ShadowTies.isFriend(owner, striker)) for (LivingEntity sender : ShadowTies.sendersOf(striker)) quarrel(owner, sender);
    }

    // The collection.

    /** The bearer killed it, or one of the shadows did: its shadow joins the legion. */
    static void collect(ServerPlayer bearer, Mob victim) {
        Session session = session(bearer);
        if (session == null || !Shadow.accepts(victim) || wasSummoned(victim)) return;
        Shadow shadow = Shadow.capture(victim);
        if (shadow == null) return;
        boolean isNew = session.legion.known(shadow.type()) == null;
        if (!session.legion.add(shadow, BridgeConfig.SHADOW_TYPES.get()) || !isNew) return;
        bearer.displayClientMessage(text("nova", victim.getType().getDescription()).withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    /** Called by a skill and gone in a while: killing it over and over would cost nothing. */
    private static boolean wasSummoned(Mob victim) {
        IExistence existence = TensuraStorages.getExistenceFrom(victim);
        return existence != null && existence.getSummoner() != null;
    }

    /** For testing. */
    static boolean knows(ServerPlayer bearer, Mob creature) {
        Session session = session(bearer);
        return session != null && session.legion.known(Shadow.typeOf(creature)) != null;
    }

    /** For testing: as if the bearer had killed it. */
    static boolean addForTest(ServerPlayer bearer, Mob creature) {
        Session session = session(bearer);
        Shadow shadow = session == null || !Shadow.accepts(creature) ? null : Shadow.capture(creature);
        return shadow != null && session.legion.add(shadow, BridgeConfig.SHADOW_TYPES.get());
    }

    // What the bearer asks for. Each one answers why not, or null.

    static void open(ServerPlayer player) {
        Session session = session(player);
        if (session == null) return;
        send(session, player, true, true);
    }

    @Nullable
    static Component choose(ServerPlayer player, int slot) {
        Session session = session(player);
        if (session == null) return text("sem_habilidade");
        if (slot < 0 || slot >= slotsOf(player)) return text("recusa.fechado");
        session.legion.choose(slot);
        return null;
    }

    /** Puts a creature of the collection in a slot, or empties it. */
    @Nullable
    static Component assign(ServerPlayer player, int index, @Nullable ResourceLocation type) {
        Session session = session(player);
        if (session == null) return text("sem_habilidade");
        Legion legion = session.legion;
        Shadow shadow = legion.known(type);
        if (type != null && (shadow == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(type))) return text("recusa.desconhecida");
        if (type != null && BuiltInRegistries.ENTITY_TYPE.get(type).is(Shadow.REFUSED)) return text("recusa.proibida");
        int open = slotsOf(player);
        boolean valid = index >= 0 && index < open;
        Slot slot = legion.slot(valid ? index : 0);
        Refusal refusal = ShadowRules.refuse(index, open, slot.locked, slot.wait > 0, session.out[valid ? index : 0] != null,
            legion.lockOf(type) > 0, shadow != null && shadow.boss(), bossesOpen(legion, open));
        if (refusal != null) return refused(refusal, slot.wait, legion.lockOf(type));
        session.called.remove(index);
        slot.type = type;
        legion.setDirty();
        send(session, player, false, false);
        return null;
    }

    /** A boss left in a slot the bearer no longer has does not count. */
    private static boolean[] bossesOpen(Legion legion, int open) {
        boolean[] bosses = legion.bosses();
        for (int i = open; i < bosses.length; i++) bosses[i] = false;
        return bosses;
    }

    private static Component refused(Refusal refusal, int wait, int lock) {
        return switch (refusal) {
            case CLOSED -> text("recusa.fechado");
            case SLOT_LOCKED -> text("recusa.espaco_preso", ShadowRules.clock(wait));
            case SLOT_RESTING -> text("recusa.em_recarga", ShadowRules.clock(wait));
            case OUT -> text("recusa.em_campo");
            case CREATURE_LOCKED -> text("recusa.criatura_presa", ShadowRules.clock(lock));
            case SECOND_BOSS -> text("recusa.um_chefe");
        };
    }

    /** Why a slot cannot be called now, or null. */
    @Nullable
    private static Component whyNot(Session session, ServerPlayer player, int index) {
        if (index < 0 || index >= slotsOf(player)) return text("recusa.fechado");
        if (!player.isAlive() || player.isSpectator()) return text("recusa.agora_nao");
        Slot slot = session.legion.slot(index);
        if (session.out[index] != null) return text("recusa.ja_em_campo");
        if (slot.wait > 0) return refused(slot.locked ? Refusal.SLOT_LOCKED : Refusal.SLOT_RESTING, slot.wait, 0);
        if (slot.type == null) return text("recusa.vazio");
        Shadow shadow = session.legion.in(index);
        if (shadow == null) return text("recusa.desconhecida");
        if (BuiltInRegistries.ENTITY_TYPE.get(shadow.type()).is(Shadow.REFUSED)) return text("recusa.proibida");
        int lock = session.legion.lockOf(shadow.type());
        if (lock > 0) return refused(Refusal.CREATURE_LOCKED, 0, lock);
        if (shadow.boss()) {
            for (RaisedShadow other : session.out) if (other != null && other.shadow.boss()) return refused(Refusal.SECOND_BOSS, 0, 0);
        }
        return null;
    }

    static void summonChosen(ServerPlayer player) {
        Session session = session(player);
        if (session != null) tell(player, summon(player, session.legion.chosen()));
    }

    @Nullable
    static Component summon(ServerPlayer player, int index) {
        Session session = session(player);
        if (session == null) return text("sem_habilidade");
        Component why = whyNot(session, player, index);
        return why != null ? why : raise(session, player, index, SoberaniaContent.SHADOW_RISES.get(), false);
    }

    /** Calls everyone that can come, one after the other. */
    @Nullable
    static Component callAll(ServerPlayer player) {
        Session session = session(player);
        if (session == null) return text("sem_habilidade");
        session.called.clear();
        Component why = text("recusa.ninguem");
        for (int i = 0; i < slotsOf(player); i++) {
            Component no = whyNot(session, player, i);
            if (no == null) session.called.add(i);
            else if (session.legion.slot(i).type != null) why = no;
        }
        if (session.called.isEmpty()) return why;
        session.nextCall = session.server.getTickCount();
        return null;
    }

    static void summonAll(ServerPlayer player) {
        tell(player, callAll(player));
    }

    static void recallAll(ServerPlayer player) {
        if (recall(player) == 0) tell(player, text("recusa.ninguem_em_campo"));
    }

    static int recall(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        return session == null ? 0 : recall(session, End.RECALLED);
    }

    static boolean recall(ServerPlayer player, int index) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || index < 0 || index >= session.out.length || session.out[index] == null) return false;
        end(session, session.out[index], End.RECALLED, true);
        showState(session, player, true);
        return true;
    }

    private static int recall(Session session, End how) {
        session.called.clear();
        session.behind.clear();
        int count = 0;
        for (RaisedShadow raised : session.out) {
            if (raised != null) end(session, raised, how, count++ == 0);
        }
        ServerPlayer player = session.player();
        if (count > 0 && player != null) showState(session, player, true);
        return count;
    }

    /** One request from the screen. */
    public static void request(ServerPlayer player, int action, int index, @Nullable ResourceLocation type) {
        Session session = session(player);
        if (session == null || ++session.requests > REQUESTS) return;
        Component why = switch (action) {
            case LegionRequests.CHOOSE -> choose(player, index);
            case LegionRequests.ASSIGN -> assign(player, index, type);
            case LegionRequests.SUMMON -> summon(player, index);
            case LegionRequests.SUMMON_ALL -> callAll(player);
            case LegionRequests.RECALL -> recall(player, index) ? null : text("recusa.nao_esta_em_campo");
            case LegionRequests.RECALL_ALL -> recall(player) > 0 ? null : text("recusa.ninguem_em_campo");
            default -> null;
        };
        if (why != null) PacketDistributor.sendToPlayer(player, new LegionRefusalPayload(why));
        else showState(session, player, true);
    }

    // Coming and going.

    @Nullable
    private static Component raise(Session session, ServerPlayer player, int index, @Nullable SoundEvent rise, boolean free) {
        Shadow shadow = session.legion.in(index);
        if (shadow == null) return text("recusa.vazio");
        double cost = free ? 0 : costOf(shadow);
        IExistence energy = TensuraStorages.getExistenceFrom(player);
        if (!player.hasInfiniteMaterials() && (energy == null || energy.getMagicule() < cost)) return text("recusa.sem_magiculas", String.valueOf((long) cost));

        ServerLevel level = player.serverLevel();
        int now = session.server.getTickCount();
        RaisedShadow raised;
        try {
            if (!(BuiltInRegistries.ENTITY_TYPE.get(shadow.type()).create(level) instanceof Mob mob)) return text("recusa.desconhecida");
            Vec3 spot = ShadowMind.spotNear(player, mob, player.getRandom());
            CompoundTag look = shadow.look().copy();
            if (!look.isEmpty()) mob.load(look);
            mob.moveTo(spot.x, spot.y, spot.z, player.getYRot(), 0);
            mob.setYBodyRot(player.getYRot());
            mob.setYHeadRot(player.getYRot());

            CompoundTag mark = new CompoundTag();
            mark.putUUID("dono", session.id);
            mob.getPersistentData().put(MARK, mark);
            mob.setPersistenceRequired();
            mob.setAirSupply(mob.getMaxAirSupply());
            mob.setCanPickUpLoot(false);
            mob.captureDrops(NOWHERE);
            mob.setNoAi(true);
            raised = new RaisedShadow(session.id, index, shadow, mob, strengthOf(player), now + RISE_TICKS);
        } catch (RuntimeException | LinkageError e) {
            SoberaniaBridge.LOG.warn("The shadow of {} could not be made", shadow.type(), e);
            return text("recusa.nao_obedece");
        }

        Mob mob = raised.mob;
        RAISED.put(mob.getUUID(), raised);
        awake = true;
        // Before the body: whoever sees it appear already knows that it comes from below.
        ShadowScenePayload.send(level, mob, player, true);
        Ghosts.tell(session.server);
        boolean added;
        try {
            added = level.addFreshEntity(mob);
            if (added) strengthen(raised, session.legion.slot(index).life);
        } catch (RuntimeException | LinkageError e) {
            SoberaniaBridge.LOG.warn("The shadow of {} could not come out", shadow.type(), e);
            added = false;
        }
        if (!added) {
            RAISED.remove(mob.getUUID());
            if (!mob.isRemoved()) mob.discard();
            return text("recusa.nao_obedece");
        }
        session.out[index] = raised;
        // Paid only once it is really here.
        if (cost > 0) EnergyHelper.isOutOfEnergy(player, 0, cost);
        ManasSkillInstance skill = skillOf(player);
        if (skill != null && cost > 0) skill.addMasteryPoint(player);
        if (rise != null) sound(level, mob.position(), rise);
        showState(session, player, true);
        return null;
    }

    /** The strength it had, and what the bearer's mastery adds. After joining the world, when the other mods have already given it theirs. */
    private static void strengthen(RaisedShadow raised, float life) {
        Mob mob = raised.mob;
        Shadow shadow = raised.shadow;
        mob.getAttributes().load(shadow.attributes().copy());
        AttributeInstance health = mob.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) health.addOrReplacePermanentModifier(new AttributeModifier(STRENGTH, raised.strength - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        AttributeInstance helpers = mob.getAttribute(Attributes.SPAWN_REINFORCEMENTS_CHANCE);
        if (helpers != null) {
            helpers.removeModifiers();
            helpers.setBaseValue(0);
        }
        CompoundTag soul = shadow.soul();
        VassalSoul.teach(mob, soul, shadow.type().toString());
        IExistence existence = TensuraStorages.getExistenceFrom(mob);
        if (existence != null) {
            if (soul.contains("ep")) {
                existence.setEP(soul.getDouble("ep"));
                existence.setMagicule(soul.getDouble("magicule"));
                existence.setAura(soul.getDouble("aura"));
            }
            existence.setSummoner(raised.owner);
            existence.setSkippingEPDrop(true);
            existence.setNameable(false);
            existence.markDirty();
        }
        ShadowMind.tame(raised);
        hideBossBar(mob);
        mob.setHealth(Math.max(1, mob.getMaxHealth() * life));
    }

    private static void hideBossBar(Mob mob) {
        for (Field field : Shadow.bossBars(mob.getClass())) {
            try {
                field.setAccessible(true);
                if (field.get(mob) instanceof ServerBossEvent bar) bar.setVisible(false);
            } catch (ReflectiveOperationException | RuntimeException e) {
                SoberaniaBridge.LOG.debug("The boss bar of {} could not be hidden", mob.getType(), e);
            }
        }
    }

    /** One hit too many in a fight. */
    static void fall(RaisedShadow raised) {
        Session session = SESSIONS.get(raised.owner);
        if (session == null) {
            forget(raised);
            return;
        }
        end(session, raised, End.KILLED, true);
        ServerPlayer player = session.player();
        if (player == null) return;
        tell(player, text("caiu", raised.mob.getType().getDescription(), ShadowRules.clock(session.legion.slot(raised.slot).wait)).withStyle(ChatFormatting.GRAY));
        showState(session, player, true);
    }

    /** The only way out for a shadow: no death, so no drops, no experience and nothing left behind. */
    private static void end(Session session, RaisedShadow raised, End how, boolean loud) {
        Mob mob = raised.mob;
        if (RAISED.remove(mob.getUUID()) == null) return;
        session.out[raised.slot] = null;
        Slot slot = session.legion.slot(raised.slot);
        switch (how) {
            case KILLED -> {
                slot.life = 0;
                slot.wait = Math.max(1, ShadowRules.restTicks(raised.shadow.life(), BridgeConfig.SHADOW_REST.get()));
            }
            case SPENT -> lock(session, raised.slot, raised.shadow);
            case RECALLED, UNSEEN -> slot.life = lifeOf(mob);
        }
        session.legion.setDirty();
        ServerPlayer owner = session.player();
        if (how != End.UNSEEN && !mob.isRemoved() && mob.level() instanceof ServerLevel level) {
            ShadowScenePayload.send(level, mob, owner, false);
            if (loud) sound(level, mob.position(), (how == End.RECALLED ? SoberaniaContent.SHADOW_RETURNS : SoberaniaContent.SHADOW_DIES).get());
        }
        remove(mob);
    }

    private static float lifeOf(Mob mob) {
        // It may have been taken away with no life left, and comes back with the least.
        return Math.clamp(mob.getHealth() / Math.max(1, mob.getMaxHealth()), 0.01F, 1);
    }

    private static void lock(Session session, int index, Shadow shadow) {
        Slot slot = session.legion.slot(index);
        int ticks = ShadowRules.lockTicks(shadow.life(), BridgeConfig.SHADOW_REST.get());
        slot.life = 0;
        slot.wait = ticks;
        slot.locked = true;
        session.legion.lock(shadow.type(), ticks);
    }

    private static void remove(Mob mob) {
        if (mob.isRemoved()) return;
        // Slimes split when they go away without life.
        if (mob.getHealth() <= 0) mob.setHealth(1);
        mob.ejectPassengers();
        mob.stopRiding();
        mob.discard();
    }

    private static void forget(RaisedShadow raised) {
        RAISED.remove(raised.mob.getUUID());
        remove(raised.mob);
    }

    // The shield.

    /** Shares the pain among the living shadows, out or not. Returns what the bearer still feels. */
    static float shield(ServerPlayer bearer, float damage) {
        Session session = SESSIONS.get(bearer.getUUID());
        if (session == null || damage <= 0 || !Float.isFinite(damage)) return damage;
        Legion legion = session.legion;
        int open = slotsOf(bearer);
        float strength = strengthOf(bearer);
        float[] lives = new float[ShadowRules.MAX_SLOTS];
        float[] whole = new float[lives.length];
        for (int i = 0; i < open; i++) {
            Shadow shadow = legion.in(i);
            Slot slot = legion.slot(i);
            RaisedShadow raised = session.out[i];
            if (raised != null) {
                whole[i] = raised.mob.getMaxHealth();
                lives[i] = raised.mob.isAlive() ? raised.mob.getHealth() : 0;
            } else if (shadow != null && slot.wait == 0) {
                whole[i] = shadow.life() * strength;
                lives[i] = legion.lockOf(shadow.type()) > 0 ? 0 : whole[i] * slot.life;
            }
        }
        float[] taken = ShadowRules.share(damage, lives);
        boolean loud = true;
        for (int i = 0; i < open; i++) {
            if (taken[i] <= 0) continue;
            RaisedShadow raised = session.out[i];
            boolean dead = taken[i] >= lives[i];
            Shadow shadow = raised != null ? raised.shadow : legion.in(i);
            if (raised != null && !dead) {
                raised.mob.setHealth(lives[i] - taken[i]);
            } else if (raised != null) {
                end(session, raised, End.SPENT, loud);
            } else if (dead) {
                lock(session, i, shadow);
                if (loud) sound(bearer.serverLevel(), bearer.position(), SoberaniaContent.SHADOW_DIES.get());
            } else {
                legion.slot(i).life = (lives[i] - taken[i]) / whole[i];
            }
            if (dead) {
                loud = false;
                session.called.remove(i);
                Component name = BuiltInRegistries.ENTITY_TYPE.get(shadow.type()).getDescription();
                bearer.displayClientMessage(text("morreu_no_lugar", name, ShadowRules.clock(legion.slot(i).wait)).withStyle(ChatFormatting.DARK_PURPLE), false);
            }
        }
        legion.setDirty();
        return ShadowRules.felt(damage, taken);
    }

    // Time.

    static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        ShadowTies.stopActing();
        if (!RAISED.isEmpty()) awakeUntil = now + AFTERMATH;
        awake = now < awakeUntil;
        if (now % ShadowRules.TICKS == 0) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) everySecond(player);
            Ghosts.tell(server);
        }
        for (Session session : List.copyOf(SESSIONS.values())) {
            if (!session.called.isEmpty() && now >= session.nextCall) callNext(session, now);
            if (now % THINK_EVERY == 0) think(session, now);
            if (!session.behind.isEmpty()) regroup(session);
        }
        if (RAISED.isEmpty()) return;
        for (RaisedShadow raised : List.copyOf(RAISED.values())) {
            if (raised.mob.isRemoved()) continue;
            Session session = SESSIONS.get(raised.owner);
            if (raised.risen) {
                ShadowMind.restrain(raised);
                ServerPlayer owner = session == null ? null : session.player();
                if (owner != null) ShadowMind.catchUp(raised, owner);
            } else if (now >= raised.risenAt) {
                raised.risen = true;
                raised.mob.setNoAi(false);
                // Called in the middle of a fight, it goes straight to it.
                if (session != null) ShadowMind.aim(raised, nearestFoe(session, raised.mob), now);
            }
        }
    }

    private static void everySecond(ServerPlayer player) {
        Session session = session(player);
        if (session == null) return;
        if (skillOf(player) == null) {
            dismiss(player);
            return;
        }
        if (session.shown == null) send(session, player, false, false);
        session.requests = 0;
        int open = slotsOf(player);
        for (int i = open; i < session.out.length; i++) if (session.out[i] != null) end(session, session.out[i], End.RECALLED, true);
        boolean[] out = new boolean[session.out.length];
        for (int i = 0; i < out.length; i++) out[i] = session.out[i] != null;
        session.legion.pass(ShadowRules.TICKS, out);
    }

    private static void callNext(Session session, int now) {
        ServerPlayer player = session.player();
        int index = session.called.poll();
        if (player == null) {
            session.called.clear();
            return;
        }
        boolean first = now == session.nextCall && noneOut(session);
        Component why = whyNot(session, player, index);
        if (why == null) {
            SoundEvent rise = (session.called.isEmpty() ? SoberaniaContent.SHADOW_RISES : SoberaniaContent.LEGION_RISES).get();
            why = raise(session, player, index, first ? rise : null, false);
        }
        if (why != null) {
            // Without magicules for this one, a cheaper one may still come.
            tell(player, why);
        }
        session.nextCall = now + STAGGER;
    }

    /** Nobody is called again and nothing is paid: they never left, the bearer did. */
    private static void regroup(Session session) {
        ServerPlayer player = session.player();
        if (player == null || !player.isAlive() || skillOf(player) == null) {
            session.behind.clear();
            return;
        }
        if (!ShadowMind.isAwake(player, player.blockPosition())) return;
        for (int index : session.behind) {
            Slot slot = session.legion.slot(index);
            if (session.out[index] == null && index < slotsOf(player) && slot.wait == 0) raise(session, player, index, null, true);
        }
        session.behind.clear();
    }

    private static boolean noneOut(Session session) {
        for (RaisedShadow raised : session.out) if (raised != null) return false;
        return true;
    }

    /** Twice a second: whom to fight, who got lost, who is gone. */
    private static void think(Session session, int now) {
        ServerPlayer player = session.player();
        if (player == null) return;
        // Who joined the team or was tamed since then is no foe anymore.
        session.foes.forget(now, foe -> !foe.isAlive() || foe.isRemoved() || foe.level() != player.level() || ShadowTies.isFriend(session.id, foe));
        session.foes.leave(friend -> !ShadowTies.isMate(session.id, friend));
        for (RaisedShadow raised : session.out) {
            if (raised == null) continue;
            Mob mob = raised.mob;
            if (mob.isRemoved()) {
                Entity.RemovalReason reason = mob.getRemovalReason();
                // Blew itself up, or something erased it: that is dying. A chunk that went to sleep is not.
                if (reason != null && reason.shouldDestroy()) fall(raised);
                else {
                    end(session, raised, End.UNSEEN, false);
                    if (mob.level() == player.level()) session.behind.add(raised.slot);
                }
                continue;
            }
            if (!mob.isAlive()) {
                fall(raised);
                continue;
            }
            if (mob.level() != player.level()) {
                end(session, raised, End.UNSEEN, false);
                continue;
            }
            if (!raised.risen) continue;
            ShadowMind.aim(raised, nearestFoe(session, mob), now);
            ShadowMind.keepClose(raised, player);
            ShadowMind.breakFree(raised, player);
        }
        showState(session, player, false);
    }

    /** Who hurt a friend only has its turn when there is none of the bearer's own within reach. */
    @Nullable
    private static LivingEntity nearestFoe(Session session, Mob mob) {
        LivingEntity best = null, second = null;
        double nearest = FOE_RANGE * FOE_RANGE, next = nearest;
        for (LivingEntity foe : session.foes.all()) {
            double distance = foe.distanceToSqr(mob);
            boolean own = session.foes.friendOf(foe.getUUID()) == null;
            if (distance >= (own ? nearest : next) || !foe.isAlive() || !mob.canAttack(foe)) continue;
            if (own) {
                nearest = distance;
                best = foe;
            } else {
                next = distance;
                second = foe;
            }
        }
        return best != null ? best : second;
    }

    /** A shadow finished somebody off: the bearer learns from it. */
    static void learnFromKill(RaisedShadow raised) {
        Session session = SESSIONS.get(raised.owner);
        ServerPlayer player = session == null ? null : session.player();
        ManasSkillInstance skill = player == null ? null : skillOf(player);
        if (skill != null) skill.addMasteryPoint(player);
    }

    // Leaving.

    /** The bearer died, changed worlds or is gone: everyone goes back into the shadow. */
    static void hide(ServerPlayer player, boolean seen) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) return;
        session.foes.clear();
        recall(session, seen ? End.RECALLED : End.UNSEEN);
    }

    static void leave(ServerPlayer player) {
        hide(player, false);
        SESSIONS.remove(player.getUUID());
        Ghosts.forget(player.getUUID());
    }

    /** The skill is gone. The collection stays, in case it comes back. */
    static void dismiss(ServerPlayer player) {
        hide(player, true);
        if (SESSIONS.remove(player.getUUID()) != null) PacketDistributor.sendToPlayer(player, LegionPayload.NONE);
    }

    static void stop() {
        for (Session session : List.copyOf(SESSIONS.values())) recall(session, End.UNSEEN);
        List.copyOf(RAISED.values()).forEach(Legions::forget);
        SESSIONS.clear();
        RAISED.clear();
        ShadowTies.clear();
        Ghosts.clear();
        awake = false;
        awakeUntil = 0;
    }

    // What the player sees.

    private static void send(Session session, ServerPlayer player, boolean book, boolean show) {
        PacketDistributor.sendToPlayer(player, payload(session.legion, slotsOf(player), strengthOf(player), book, show));
        session.shown = null;
        showState(session, player, true);
    }

    private static LegionPayload payload(Legion legion, int open, float strength, boolean book, boolean show) {
        List<Optional<LegionPayload.Creature>> slots = new ArrayList<>();
        for (int i = 0; i < open; i++) slots.add(Optional.ofNullable(legion.in(i)).map(shadow -> view(legion, shadow, shadow.look())));
        Optional<List<LegionPayload.Creature>> creatures = !book ? Optional.empty() : Optional.of(legion.known().stream()
            .filter(shadow -> BuiltInRegistries.ENTITY_TYPE.containsKey(shadow.type())).map(shadow -> view(legion, shadow, new CompoundTag())).toList());
        return new LegionPayload(strength, slots, creatures, show);
    }

    private static LegionPayload.Creature view(Legion legion, Shadow shadow, CompoundTag look) {
        return new LegionPayload.Creature(shadow.type(), shadow.life(), shadow.blow(), shadow.ep(), shadow.boss(), (int) Math.min(Integer.MAX_VALUE, costOf(shadow)),
            ShadowRules.restTicks(shadow.life(), BridgeConfig.SHADOW_REST.get()), legion.lockOf(shadow.type()), shadow.kills(), look);
    }

    /** Only when something changed, and small changes of life can wait for the next time. */
    private static void showState(Session session, ServerPlayer player, boolean force) {
        LegionStatePayload state = stateOf(session, player);
        if (!force && session.shown != null && state.looksLike(session.shown)) return;
        session.shown = state;
        PacketDistributor.sendToPlayer(player, state);
    }

    private static LegionStatePayload stateOf(Session session, ServerPlayer player) {
        List<LegionStatePayload.Place> places = new ArrayList<>();
        for (int i = 0; i < slotsOf(player); i++) {
            Slot slot = session.legion.slot(i);
            RaisedShadow raised = session.out[i];
            byte state = raised != null ? LegionStatePayload.OUT : slot.locked ? LegionStatePayload.LOCKED : slot.wait > 0 ? LegionStatePayload.RESTING
                : slot.type == null ? LegionStatePayload.EMPTY : LegionStatePayload.INSIDE;
            places.add(new LegionStatePayload.Place(state, raised != null ? lifeOf(raised.mob) : slot.life, slot.wait));
        }
        return new LegionStatePayload(session.legion.chosen(), places);
    }

    /** The whole state in words, for the console. */
    static List<Component> describe(ServerPlayer player) {
        List<Component> lines = new ArrayList<>();
        Session session = session(player);
        if (session == null) {
            lines.add(Component.literal(player.getGameProfile().getName() + " não tem o Domador das Sombras."));
            return lines;
        }
        Legion legion = session.legion;
        ManasSkillInstance skill = skillOf(player);
        IExistence energy = TensuraStorages.getExistenceFrom(player);
        lines.add(Component.literal(String.format("%s: vida %.1f/%.1f, magículas %.0f, maestria %.0f/%d, força x%.2f, %d espaços, escolhido %d, %d criaturas na coleção, %d inimigos marcados",
            player.getGameProfile().getName(), player.getHealth(), player.getMaxHealth(), energy == null ? 0 : energy.getMagicule(),
            skill == null ? 0 : skill.getMastery(), skill == null ? 0 : skill.getMaxMastery(), strengthOf(player), slotsOf(player), legion.chosen() + 1,
            legion.known().size(), session.foes.size())));
        for (LivingEntity foe : session.foes.all()) {
            UUID friend = session.foes.friendOf(foe.getUUID());
            ServerPlayer mate = friend == null ? null : player.server.getPlayerList().getPlayer(friend);
            lines.add(Component.literal(String.format("inimigo: %s, a %.1f, uuid %s%s", foe.getName().getString(), foe.distanceTo(player), foe.getUUID(),
                friend == null ? "" : ", só por ferir " + (mate == null ? friend : mate.getGameProfile().getName()))));
        }
        for (int i = 0; i < slotsOf(player); i++) {
            Slot slot = legion.slot(i);
            Shadow shadow = legion.in(i);
            RaisedShadow raised = session.out[i];
            StringBuilder line = new StringBuilder("espaço ").append(i + 1).append(": ").append(slot.type == null ? "vazio" : slot.type);
            if (raised != null) {
                Mob mob = raised.mob;
                line.append(String.format(" | em campo, vida %.1f/%.1f, em %.0f %.0f %.0f, a %.1f do dono, alvo %s, uuid %s", mob.getHealth(), mob.getMaxHealth(),
                    mob.getX(), mob.getY(), mob.getZ(), mob.distanceTo(player), raised.foe == null ? "nenhum" : raised.foe.getType().toShortString(), mob.getUUID()));
            } else if (slot.wait > 0) {
                line.append(slot.locked ? " | PRESO, volta em " : " | em recarga, volta em ").append(ShadowRules.clock(slot.wait));
            } else if (shadow != null) {
                line.append(String.format(" | na sombra, vida %.1f/%.1f", shadow.life() * strengthOf(player) * slot.life, shadow.life() * strengthOf(player)));
            }
            if (shadow != null) line.append(String.format(" | golpe %.1f, EP %.0f, custo %.0f%s", shadow.blow() * strengthOf(player), shadow.ep(), costOf(shadow), shadow.boss() ? ", CHEFE" : ""));
            int lock = legion.lockOf(slot.type);
            if (lock > 0) line.append(", criatura presa por ").append(ShadowRules.clock(lock));
            lines.add(Component.literal(line.toString()));
        }
        return lines;
    }

    static Collection<Shadow> known(ServerPlayer player) {
        return Legion.of(player.server, player.getUUID()).known();
    }

    /** For testing: everyone is ready again. */
    static void reset(ServerPlayer player) {
        Session session = session(player);
        if (session == null) return;
        session.legion.reset();
        for (RaisedShadow raised : session.out) if (raised != null) raised.mob.setHealth(raised.mob.getMaxHealth());
        showState(session, player, true);
    }

    /** For testing: nobody is a foe anymore. */
    static void makePeace(ServerPlayer player) {
        Session session = session(player);
        if (session == null) return;
        session.foes.clear();
        for (RaisedShadow raised : session.out) if (raised != null) ShadowMind.aim(raised, null, session.server.getTickCount());
    }

    /** For testing: the thoughts of the next half second, now. */
    static void thinkNow(ServerPlayer player) {
        Session session = session(player);
        if (session != null) think(session, session.server.getTickCount());
    }

    /** The ones out that already stand on their feet. */
    static List<RaisedShadow> ready(ServerPlayer player) {
        Session session = session(player);
        List<RaisedShadow> ready = new ArrayList<>();
        if (session != null) for (RaisedShadow raised : session.out) if (raised != null && raised.risen && raised.mob.isAlive()) ready.add(raised);
        return ready;
    }

    /** For testing: one shadow dies as in a fight. */
    static boolean kill(ServerPlayer player, int index) {
        Session session = session(player);
        RaisedShadow raised = session == null || index < 0 || index >= session.out.length ? null : session.out[index];
        if (raised == null) return false;
        raised.mob.kill();
        return true;
    }

    static void refresh(ServerPlayer player) {
        Session session = session(player);
        if (session != null) send(session, player, false, false);
    }

    private static void tell(ServerPlayer player, @Nullable Component text) {
        if (text != null) player.displayClientMessage(text, true);
    }

    static MutableComponent text(String key, Object... args) {
        return Component.translatable("soberania_bridge.sombras." + key, args);
    }

    private static void sound(ServerLevel level, Vec3 where, SoundEvent sound) {
        level.playSound(null, where.x, where.y, where.z, sound, SoundSource.PLAYERS, 1, 1);
    }
}
